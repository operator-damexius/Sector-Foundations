package data.scripts.ui;

import com.fs.starfarer.api.campaign.CustomDialogDelegate;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;

/**
 * CustomDialogDelegate hosting the NativeUI-based Foundations fabrication
 * terminal (Tech / Domain) inside a vanilla Starsector dialog.
 */
public class FoundationsNativeCraftTerminalDelegate implements CustomDialogDelegate {

    private final MarketAPI market;
    private final FoundationsNativeCraftPanel.Mode mode;
    private FoundationsNativeCraftPanel panel;

    public FoundationsNativeCraftTerminalDelegate(MarketAPI market, FoundationsNativeCraftPanel.Mode mode) {
        this.market = market;
        this.mode = mode;
    }

    @Override
    public void createCustomDialog(CustomPanelAPI dialogPanel, CustomDialogDelegate.CustomDialogCallback callback) {
        // The vanilla dialog already creates a CustomPanelAPI using the plugin
        // returned by getCustomPanelPlugin(). That plugin owns the NativeUI panel's
        // render/advance/input lifecycle. Attaching the same panel to dialogPanel
        // here would wrap it a second time ("UIElement already wrapped; detach first")
        // and render it twice. Do not attach; just make sure the panel exists in case
        // a different vanilla UI calls createCustomDialog before getCustomPanelPlugin.
        if (panel == null) {
            panel = new FoundationsNativeCraftPanel(market, mode);
            panel.init();
        }
    }

    @Override
    public CustomUIPanelPlugin getCustomPanelPlugin() {
        // One panel instance, shared with the plugin that drives it.
        if (panel == null) {
            panel = new FoundationsNativeCraftPanel(market, mode);
            panel.init();
        }
        return new FoundationsNativeCraftPanelPlugin(panel);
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
}