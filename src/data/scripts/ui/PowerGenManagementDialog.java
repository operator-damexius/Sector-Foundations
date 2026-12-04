package data.scripts.ui;

import static wfg.native_ui.util.Globals.settings;

import java.awt.Color;
import java.util.List;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomDialogDelegate;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.util.Misc;

import data.scripts.industries.PowerGen;
import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.util.RenderUtils;

public class PowerGenManagementDialog implements CustomDialogDelegate {
    public static final float WIDTH = 680f;
    public static final float HEIGHT = 370f;

    private final GridPanel panel;

    public PowerGenManagementDialog(MarketAPI market) {
        panel = new GridPanel(market);
    }

    @Override
    public void createCustomDialog(CustomPanelAPI dialogPanel, CustomDialogCallback callback) {}

    @Override
    public CustomUIPanelPlugin getCustomPanelPlugin() {
        return new CustomUIPanelPlugin() {
            @Override
            public void positionChanged(PositionAPI pos) {
                if (pos == null) return;
                panel.getPosition().setLocation(pos.getX(), pos.getY());
                panel.getPosition().setSize(pos.getWidth(), pos.getHeight());
            }

            @Override
            public void renderBelow(float alpha) {}

            @Override
            public void render(float alpha) { panel.render(alpha); }

            @Override
            public void advance(float delta) { panel.advance(delta); }

            @Override
            public void processInput(List<InputEventAPI> events) { panel.processInput(events); }

            @Override
            public void buttonPressed(Object id) {}
        };
    }

    @Override
    public boolean hasCancelButton() { return false; }

    @Override
    public String getConfirmText() { return "Close"; }

    @Override
    public String getCancelText() { return null; }

    @Override
    public void customDialogConfirm() {}

    @Override
    public void customDialogCancel() {}

    private static final class GridPanel extends UIContainer implements UIBuildableAPI {
        private static final Color SURFACE = new Color(8, 20, 29, 240);
        private static final Color CARD = new Color(12, 32, 44, 235);
        private static final Color RULE = new Color(60, 166, 184, 120);
        private static final Color CYAN = new Color(127, 227, 239);
        private static final Color AMBER = new Color(232, 180, 92);
        private static final Color DIM = new Color(126, 157, 166);

        private final MarketAPI market;

        GridPanel(MarketAPI market) {
            super(WIDTH, HEIGHT);
            this.market = market;
            buildUI();
        }

        @Override
        public void renderBelowImpl(float alpha) {
            super.renderBelowImpl(alpha);
            RenderUtils.drawQuad(getX(), getY(), getWidth(), getHeight(), SURFACE, alpha, false);
            RenderUtils.drawFramedBorder(getX(), getY(), getWidth(), getHeight(), 2f, RULE, alpha);
            drawCard(getX() + 12, getY() + getHeight() - 180, 310, 116, alpha);
            drawCard(getX() + 330, getY() + getHeight() - 180, 338, 116, alpha);
        }

        private void drawCard(float x, float y, float width, float height, float alpha) {
            RenderUtils.drawQuad(x, y, width, height, CARD, alpha, false);
            RenderUtils.drawFramedBorder(x, y, width, height, 1f, RULE, alpha);
        }

        private void label(String text, String font, Color color, float x, float y, float width) {
            LabelAPI label = settings.createLabel(text, font);
            label.setColor(color);
            label.autoSizeToWidth(width);
            add(label).inTL(x, y);
        }

        @Override
        public void buildUI() {
            clearChildren();
            int level = PowerGen.getSelectedBoostLevel(market);
            int max = PowerGen.getMaxBoostLevel();
            int supply = PowerGen.getTotalEnergySupply(market);
            int demand = PowerGen.getTotalEnergyDemand(market);
            int ratio = Math.round(PowerGen.getEnergyRatio(market) * 100f);

            label("POWERGEN  /  GRID CONTROL", Fonts.ORBITRON_20AA, CYAN, 16, 8, 500);
            label("Adjust grid output and production at the cost of generator upkeep.",
                    Fonts.DEFAULT_SMALL, DIM, 16, 38, 640);

            label("GRID STATUS", Fonts.ORBITRON_12, CYAN, 24, 76, 280);
            label("Power supply: " + supply + "    Demand: " + demand,
                    Fonts.DEFAULT_SMALL, Color.WHITE, 24, 101, 280);
            label("Demand met: " + ratio + "%", Fonts.DEFAULT_SMALL,
                    ratio >= 100 ? Misc.getPositiveHighlightColor() : AMBER, 24, 126, 280);

            label("BOOST LEVEL  " + level + " / " + max, Fonts.ORBITRON_12, CYAN, 342, 76, 310);
            label("Power: +" + (level * PowerGen.getBoostPowerPerLevel()) + " per generator",
                    Fonts.DEFAULT_SMALL, Color.WHITE, 342, 101, 310);
            label("Base production: +" + Misc.getWithDGS(level * PowerGen.getBoostProductionPercent()) + "%",
                    Fonts.DEFAULT_SMALL, Color.WHITE, 342, 126, 310);
            label("Base upkeep: +" + Misc.getWithDGS(level * PowerGen.getBoostUpkeepPercent()) + "%",
                    Fonts.DEFAULT_SMALL, AMBER, 342, 151, 310);

            label("Boost applies to powered base output after grid shortages. Commodity output is rounded down; most core and improvement bonuses are separate.",
                    Fonts.DEFAULT_SMALL, DIM, 16, 197, 648);
            label("Subspace income remains subject to its normal cap. Bastion defenses are unaffected.",
                    Fonts.DEFAULT_SMALL, DIM, 16, 232, 648);

            Button down = new Button(180f, 30f, "DECREASE BOOST", Fonts.ORBITRON_12, button -> changeLevel(-1));
            down.setEnabled(level > 0);
            add(down).inTL(16, 275);
            Button up = new Button(180f, 30f, "INCREASE BOOST", Fonts.ORBITRON_12, button -> changeLevel(1));
            up.setEnabled(level < max);
            add(up).inTL(208, 275);

            label("Boost strength, upkeep, maximum level and demand scale: LunaLib > Balance.",
                    Fonts.DEFAULT_SMALL, DIM, 16, 330, 648);
        }

        private void changeLevel(int delta) {
            try {
                PowerGen.setBoostLevel(market, PowerGen.getSelectedBoostLevel(market) + delta);
                buildUI();
            } catch (IllegalArgumentException | IllegalStateException e) {
                Global.getLogger(getClass()).warn("Unable to change PowerGen boost.", e);
                Global.getSector().getCampaignUI().addMessage(e.getMessage(), Misc.getNegativeHighlightColor());
                buildUI();
            }
        }
    }
}
