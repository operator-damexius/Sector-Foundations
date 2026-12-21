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
import data.scripts.industries.FoundationsBastion;
import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.util.RenderUtils;

public class BastionSecurityDialog implements CustomDialogDelegate {
    public static final float WIDTH = 680f;
    public static final float HEIGHT = 430f;
    private final SecurityPanel panel;

    public BastionSecurityDialog(MarketAPI market) {
        panel = new SecurityPanel(market);
    }

    @Override public void createCustomDialog(CustomPanelAPI dialogPanel, CustomDialogCallback callback) {}
    @Override public boolean hasCancelButton() { return false; }
    @Override public String getConfirmText() { return "Close"; }
    @Override public String getCancelText() { return null; }
    @Override public void customDialogConfirm() {}
    @Override public void customDialogCancel() {}

    @Override
    public CustomUIPanelPlugin getCustomPanelPlugin() {
        return new CustomUIPanelPlugin() {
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
    }

    private static final class SecurityPanel extends UIContainer implements UIBuildableAPI {
        private static final Color SURFACE = new Color(8, 20, 29, 240);
        private static final Color RULE = new Color(60, 166, 184, 120);
        private static final Color CYAN = new Color(127, 227, 239);
        private static final Color DIM = new Color(126, 157, 166);
        private static final Color AMBER = new Color(232, 180, 92);
        private final MarketAPI market;

        SecurityPanel(MarketAPI market) {
            super(WIDTH, HEIGHT);
            this.market = market;
            buildUI();
        }

        @Override public void renderBelowImpl(float alpha) {
            super.renderBelowImpl(alpha);
            RenderUtils.drawQuad(getX(), getY(), getWidth(), getHeight(), SURFACE, alpha, false);
            RenderUtils.drawFramedBorder(getX(), getY(), getWidth(), getHeight(), 2f, RULE, alpha);
        }

        private void label(String text, String font, Color color, float x, float y, float width) {
            LabelAPI label = settings.createLabel(text, font);
            label.setColor(color);
            label.autoSizeToWidth(width);
            add(label).inTL(x, y);
        }

        private void levelButton(String text, float x, float y, boolean enabled, boolean security, int level) {
            Button button = new Button(125f, 30f, text, Fonts.ORBITRON_12, b -> changeLevel(security, level));
            button.setEnabled(enabled);
            add(button).inTL(x, y);
        }

        @Override public void buildUI() {
            clearChildren();
            int security = FoundationsBastion.getSecurityLevel(market);
            int power = FoundationsBastion.getPowerLevel(market);
            boolean cells = FoundationsBastion.hasActiveCells(market);
            label("BASTION  /  SECURITY CONTROL", Fonts.ORBITRON_20AA, CYAN, 16, 8, 640);
            label("Manage defenses on " + market.getName() + ".", Fonts.DEFAULT_SMALL, DIM, 16, 38, 640);
            label("SECURITY  " + security + " / " + FoundationsBastion.MAX_LEVEL, Fonts.ORBITRON_12, CYAN, 16, 72, 300);
            label("Colony stability: +" + security, Fonts.DEFAULT_SMALL, Color.WHITE, 16, 97, 300);
            label("Bastion upkeep: +" + (security * 25) + "%", Fonts.DEFAULT_SMALL, AMBER, 16, 119, 300);
            levelButton("DECREASE", 16, 148, security > 0, true, security - 1);
            levelButton("INCREASE", 151, 148, security < FoundationsBastion.MAX_LEVEL, true, security + 1);

            label("POWER  " + power + " / " + FoundationsBastion.MAX_LEVEL, Fonts.ORBITRON_12, CYAN, 350, 72, 300);
            label("Ground defense and fleet support: +" + (power * 25) + "%", Fonts.DEFAULT_SMALL, Color.WHITE, 350, 97, 310);
            label("Bastion upkeep: +" + (power * 25) + "%", Fonts.DEFAULT_SMALL, AMBER, 350, 119, 300);
            levelButton("DECREASE", 350, 148, power > 0, false, power - 1);
            levelButton("INCREASE", 485, 148, power < FoundationsBastion.MAX_LEVEL, false, power + 1);

            label("PATHER CELLS", Fonts.ORBITRON_12, CYAN, 16, 210, 300);
            label(cells ? "Cell intel detected on this colony." : "No active cell intel detected.",
                    Fonts.DEFAULT_SMALL, cells ? AMBER : DIM, 16, 236, 640);
            label("Eliminates the current cell. New cells may form later.", Fonts.DEFAULT_SMALL, DIM, 16, 260, 640);
            Button purge = new Button(220f, 30f, "ELIMINATE CELL", Fonts.ORBITRON_12, b -> eliminate());
            purge.setEnabled(cells);
            add(purge).inTL(16, 290);
            label("Each level adds 25% of base Bastion upkeep. Power does not consume PowerGen supply.",
                    Fonts.DEFAULT_SMALL, DIM, 16, 354, 640);
        }

        private void changeLevel(boolean security, int level) {
            try {
                FoundationsBastion.setTerminalLevel(market, security, level);
                buildUI();
            } catch (IllegalArgumentException | IllegalStateException e) {
                reportError(e);
            }
        }

        private void eliminate() {
            try {
                FoundationsBastion.eliminateCells(market);
                Global.getSector().getCampaignUI().addMessage("Bastion security eliminated the Pather cells on " + market.getName() + ".", Misc.getPositiveHighlightColor());
                buildUI();
            } catch (IllegalStateException e) {
                reportError(e);
            }
        }

        private void reportError(RuntimeException e) {
            Global.getLogger(getClass()).warn("Bastion terminal action failed.", e);
            Global.getSector().getCampaignUI().addMessage(e.getMessage(), Misc.getNegativeHighlightColor());
            buildUI();
        }
    }
}
