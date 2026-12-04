package data.scripts.campaign.intel;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.ui.SectorMapAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import java.awt.Color;
import java.util.Set;

public class FoundationsCraftIntel extends BaseIntelPlugin {
    private String itemName;
    private String itemId;
    private int days;
    private float endDay;

    public FoundationsCraftIntel(String itemId, String itemName, int days) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.days = days;
        try { this.endDay = Global.getSector().getClock().getElapsedDaysSince(0) + days; } catch (Exception e) { this.endDay = 999999f; }
        if (days <= 0) endDay = Global.getSector().getClock().getElapsedDaysSince(0);
    }

    @Override protected String getName() { return "Foundations Fabrication: " + itemName; }
    @Override public String getIcon() {
        try { return Global.getSettings().getSpecialItemSpec(itemId) != null ? Global.getSettings().getSpecialItemSpec(itemId).getIconName() : "graphics/icons/cargo/foundations_token.png"; } catch (Exception e) { return "graphics/icons/cargo/foundations_token.png"; }
    }
    @Override public Set<String> getIntelTags(SectorMapAPI map) {
        Set<String> t = super.getIntelTags(map);
        t.add("Foundations"); t.add("Crafting"); return t;
    }
    @Override public void createIntelInfo(TooltipMakerAPI info, ListInfoMode mode) {
        Color h = Misc.getHighlightColor(); Color g = Misc.getGrayColor();
        info.addPara(getName(), 0f, h, itemName);
        float now = Global.getSector().getClock().getElapsedDaysSince(0);
        float remain = Math.max(0, endDay - now);
        if (remain > 0.1f) info.addPara("Re-craft ready in: %.1f days", 3f, g, h, String.format("%.1f", remain));
        else info.addPara("Cooldown complete - ready to craft again", 3f, Misc.getPositiveHighlightColor());
    }
    @Override public void createSmallDescription(TooltipMakerAPI info, float width, float height) {
        info.addPara("Foundations Forge synthesized %s for Foundations Token. Re-craft cooldown: %s days.", 10f, Misc.getHighlightColor(), itemName, ""+days);
        float now = Global.getSector().getClock().getElapsedDaysSince(0);
        float remain = Math.max(0, endDay - now);
        if (remain > 0.1f) info.addPara("Time remaining: %.1f days. Token minted daily via Forge (5/day base + size/2).", 10f, Misc.getGrayColor());
        else info.addPara("Fabrication complete.", 10f, Misc.getPositiveHighlightColor());
        info.addPara("Tech/Manufacturer: Foundations Remnant per special_items.csv.", 10f, new Color(40,110,180));
    }
    @Override public String getSortString() { return "Foundations Craft"; }
    @Override public boolean isDone() {
        try { return Global.getSector().getClock().getElapsedDaysSince(0) >= endDay; } catch (Exception e) { return false; }
    }
    @Override public boolean shouldRemoveIntel() { return isDone(); }
}
