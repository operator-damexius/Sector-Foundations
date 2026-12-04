package data.scripts.ui;

import java.util.List;

import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.PositionAPI;

/**
 * Adapter that hosts a {@link FoundationsNativeCraftPanel} inside the vanilla
 * Starsector dialog UI via the CustomUIPanelPlugin API.
 */
public final class FoundationsNativeCraftPanelPlugin implements CustomUIPanelPlugin {

    private final FoundationsNativeCraftPanel panel;

    public FoundationsNativeCraftPanelPlugin(FoundationsNativeCraftPanel panel) {
        this.panel = panel;
    }

    @Override
    public void positionChanged(PositionAPI pos) {
        if (pos == null) return;
        // Copy coordinates into the panel's own PositionAPI. Using setPos() here
        // would replace the object that the panel's children are parented to,
        // leaving all child elements anchored at 0,0 instead of the dialog.
        panel.getPosition().setLocation(pos.getX(), pos.getY());
        panel.getPosition().setSize(pos.getWidth(), pos.getHeight());
    }

    @Override
    public void renderBelow(float alpha) {
        // The panel draws its own surface in renderImpl (via renderBelowImpl);
        // calling it here too would paint the background twice.
    }

    @Override
    public void render(float alpha) { panel.render(alpha); }

    @Override
    public void advance(float delta) { panel.advance(delta); }

    @Override
    public void processInput(List<InputEventAPI> events) { panel.processInput(events); }

    @Override
    public void buttonPressed(Object id) {}
}