package data.scripts.ui;

import static wfg.native_ui.util.Globals.settings;

import java.awt.Color;
import java.util.List;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.combat.ShipHullSpecAPI;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import data.scripts.hullmods.HybridRangefinder;
import data.scripts.hullmods.HybridRangefinder.Profile;
import lunalib.lunaRefit.BaseRefitButton;
import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.util.RenderUtils;

public class HybridComputerRefitButton extends BaseRefitButton {
    private static final float WIDTH = 600f;
    private static final float HEIGHT = 300f;

    @Override public String getButtonName(FleetMemberAPI member, ShipVariantAPI variant) { return "Hybrid Computer"; }
    @Override public String getIconName(FleetMemberAPI member, ShipVariantAPI variant) { return "graphics/hullmods/ballistic_rangefinder.png"; }
    @Override public float getPanelWidth(FleetMemberAPI member, ShipVariantAPI variant) { return WIDTH; }
    @Override public float getPanelHeight(FleetMemberAPI member, ShipVariantAPI variant) { return HEIGHT; }
    @Override public boolean hasPanel(FleetMemberAPI member, ShipVariantAPI variant, MarketAPI market) { return true; }
    @Override public boolean hasTooltip(FleetMemberAPI member, ShipVariantAPI variant, MarketAPI market) { return true; }

    @Override
    public boolean shouldShow(FleetMemberAPI member, ShipVariantAPI variant, MarketAPI market) {
        if (member == null || variant == null || variant.getHullSpec() == null) return false;
        ShipHullSpecAPI hull = variant.getHullSpec();
        return ("foundations_herald".equals(hull.getHullId()) || "foundations_herald".equals(hull.getBaseHullId()))
                && variant.hasHullMod("foundations_hybrid_rangefinder");
    }

    @Override
    public void addTooltip(TooltipMakerAPI tooltip, FleetMemberAPI member, ShipVariantAPI variant, MarketAPI market) {
        tooltip.addPara("Select this ship's computer profile. Current profile: " + HybridRangefinder.getProfile(variant).label + ".", 0f);
    }

    @Override
    public void initPanel(CustomPanelAPI background, FleetMemberAPI member, ShipVariantAPI variant, MarketAPI market) {
        ComputerPanel panel = new ComputerPanel(variant);
        CustomUIPanelPlugin plugin = new CustomUIPanelPlugin() {
            @Override public void positionChanged(PositionAPI pos) {
                if (pos == null) return;
                panel.getPosition().setLocation(pos.getX(), pos.getY());
                panel.getPosition().setSize(pos.getWidth(), pos.getHeight());
            }
            @Override public void renderBelow(float alpha) {}
            @Override public void render(float alpha) { panel.render(alpha); }
            @Override public void advance(float delta) { panel.advance(delta); }
            @Override public void processInput(List<InputEventAPI> events) { panel.processInput(events); }
            @Override public void buttonPressed(Object id) {}
        };
        CustomPanelAPI child = Global.getSettings().createCustom(WIDTH, HEIGHT, plugin);
        background.addComponent(child).inTL(0f, 0f);
    }

    private final class ComputerPanel extends UIContainer implements UIBuildableAPI {
        private final ShipVariantAPI variant;
        private final Color cyan = new Color(127, 227, 239);
        private final Color muted = new Color(126, 157, 166);

        ComputerPanel(ShipVariantAPI variant) {
            super(WIDTH, HEIGHT);
            this.variant = variant;
            buildUI();
        }

        @Override public void renderBelowImpl(float alpha) {
            super.renderBelowImpl(alpha);
            RenderUtils.drawQuad(getX(), getY(), getWidth(), getHeight(), new Color(8, 20, 29, 240), alpha, false);
            RenderUtils.drawFramedBorder(getX(), getY(), getWidth(), getHeight(), 2f, new Color(60, 166, 184, 120), alpha);
        }

        private void label(String text, String font, Color color, float x, float y, float width) {
            LabelAPI label = settings.createLabel(text, font);
            label.setColor(color);
            label.autoSizeToWidth(width);
            add(label).inTL(x, y);
        }

        private void choice(Profile profile, String description, float y) {
            Button button = new Button(150f, 30f, profile.label.toUpperCase(java.util.Locale.ROOT), Fonts.ORBITRON_12, b -> select(profile));
            button.setEnabled(HybridRangefinder.getProfile(variant) != profile);
            add(button).inTL(18, y);
            label(description, Fonts.DEFAULT_SMALL, Color.WHITE, 180, y + 7, 400);
        }

        @Override public void buildUI() {
            clearChildren();
            label("HYBRID RANGEFINDER COMPUTER", Fonts.ORBITRON_20AA, cyan, 18, 12, 560);
            label("Current profile: " + HybridRangefinder.getProfile(variant).label, Fonts.DEFAULT_SMALL, muted, 18, 47, 560);
            label("Choose one additional bonus. All integrated bonuses remain active.", Fonts.DEFAULT_SMALL, muted, 18, 70, 560);
            choice(Profile.RANGE, "+500 base weapon range", 104);
            choice(Profile.FIREPOWER, "+50% weapon rate of fire", 150);
            choice(Profile.MOBILITY, "+50 top speed; +50% acceleration and deceleration", 196);
            label("Profile is saved with this ship's variant.", Fonts.DEFAULT_SMALL, muted, 18, 258, 560);
        }

        private void select(Profile profile) {
            if (HybridRangefinder.getProfile(variant) == profile) return;
            HybridRangefinder.setProfile(variant, profile);
            refreshVariant();
            refreshButtonList();
            closePanel();
        }
    }
}
