package data.scripts.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.OptionPanelAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.api.FoundationsListAPI;
import data.scripts.api.FoundationsRecipe;
import data.scripts.api.FoundationsRecipeAPI;
import data.scripts.util.FoundationsLog;
import data.scripts.util.LunaCache;

public class FoundationsTechDialog implements com.fs.starfarer.api.campaign.InteractionDialogPlugin {
    private InteractionDialogAPI dialog;
    private TextPanelAPI text;
    private OptionPanelAPI options;
    private int page = 0;
    // Filtered recipe list for the current page (options are indexed into this, not the full list)
    private java.util.List<FoundationsRecipe> filtered = new java.util.ArrayList<>();

    // API: use FoundationsRecipe - reload from Luna each dialog open so slider changes apply without restart
    private java.util.List<FoundationsRecipe> getCosts() {
        try { FoundationsRecipeAPI.reloadFromLuna(); } catch (Exception e) {
            FoundationsLog.warnOnce("techDialog.reloadRecipes", "Failed to reload recipes from Luna settings.", e);
        }
        return FoundationsRecipeAPI.getRecipes();
    }
    private static class Cost extends FoundationsRecipe {
        Cost(String itemId, String name, String tech, String c1, int a1, String c2, int a2) { super(itemId, name, c1, a1, c2, a2); this.tech=tech; }
        Cost(String itemId, String name, String tech, String c1, int a1, String c2, int a2, String c3, int a3) { super(itemId, name, c1, a1, c2, a2, c3, a3); this.tech=tech; }
    }
    private boolean hasFunctionalForge() {
        if (Global.getSector() == null || Global.getSector().getEconomy() == null) return false;
        for (com.fs.starfarer.api.campaign.econ.MarketAPI m : Global.getSector().getEconomy().getMarketsCopy()) {
            if (m != null && m.isPlayerOwned() && m.getIndustry("foundations_forge") != null && m.getIndustry("foundations_forge").isFunctional()) {
                return true;
            }
        }
        return false;
    }
    @Override public void init(InteractionDialogAPI dialog) {
        this.dialog = dialog;
        this.text = dialog.getTextPanel();
        this.options = dialog.getOptionPanel();
        text.addPara("Foundations Tech Foundry", Misc.getHighlightColor());
        text.addPara("Synthesize advanced Remnant artifacts and core components. Requires an operational Forge Works assembly line on a player-owned colony.");
        text.setFontSmallInsignia();
        java.awt.Color remnantBlue = new java.awt.Color(40, 110, 180);
        text.addPara("Manufacturer: Foundations Remnant", remnantBlue);
        if (!hasFunctionalForge()) {
            text.addPara("Warning: No operational Forge Works detected on player colonies. Fabrication protocols locked.", Misc.getNegativeHighlightColor());
        } else {
            text.addPara("Status: Industrial assembly network online. Fleet cargo logistics verified.", Misc.getPositiveHighlightColor());
        }
        text.addPara("Select an item to synthesize. Required materials and components will be consumed from fleet cargo. Costs in Foundations Token (500 each) scale with colony size mint.", Misc.getGrayColor());
        text.addPara("Tech/Manufacturer color indicates brand lineage per special_items.csv.", Misc.getHighlightColor());
        text.setFontInsignia();
        showPage(0);
    }
    private void showPage(int p) {
        page = Math.max(0, p);
        options.clearOptions();
        java.util.List<FoundationsRecipe> all = getCosts();
        // Filter recipes by condition gate (API-extensible)
        filtered = new java.util.ArrayList<>();
        for (FoundationsRecipe r : all) {
            if (r.condition != null && !r.condition.test(null)) continue;
            filtered.add(r);
        }
        int pages = FoundationsListAPI.getPages(filtered);
        if (page >= pages) page = Math.max(0, pages-1);
        java.util.List<FoundationsRecipe> pageList = FoundationsListAPI.getPage(filtered, page);
        int offset = page * FoundationsListAPI.PAGE_SIZE;
        boolean hasForge = hasFunctionalForge();
        java.awt.Color brandColor = new java.awt.Color(40, 110, 180);
        text.addPara("Category: Foundations Remnant  Page "+(page+1)+"/"+pages, brandColor);
        for (int i=0;i<pageList.size();i++) {
            FoundationsRecipe c = pageList.get(i);
            String opt = "craft_"+(offset+i);
            options.addOption((hasForge ? "" : "[NO FORGE] ") + c.name, opt);
            options.setTooltip(opt, formatCostTooltip(c));
        }
        if (page > 0) options.addOption("Previous Page", "prev");
        if (page+1 < pages) options.addOption("Next Page", "next");
        options.addOption("Exit Foundry", "close");
    }
    private String formatCost(FoundationsRecipe c) {
        java.util.ArrayList<String> parts = new java.util.ArrayList<>();
        if (c.amt1 > 0) parts.add(c.amt1 + " " + c.com1);
        if (c.amt2 > 0) parts.add(c.amt2 + " " + c.com2);
        if (c.com3 != null && c.amt3 > 0) parts.add(c.amt3 + " " + c.com3);
        if (parts.isEmpty()) return "FREE";
        return String.join(", ", parts);
    }
    private String formatCostTooltip(FoundationsRecipe c) {
        String s = "Artifact Class: " + c.tech + "\nRequired Resources:";
        boolean any = false;
        if (c.amt1 > 0) { s += "\n - " + c.amt1 + " " + c.com1; any = true; }
        if (c.amt2 > 0) { s += "\n - " + c.amt2 + " " + c.com2; any = true; }
        if (c.com3 != null && c.amt3 > 0) { s += "\n - " + c.amt3 + " " + c.com3; any = true; }
        if (!any) s += "\n - FREE (Luna zero-cost)";
        s += "\nFabrication: "+c.days+" days";
        try {
            Float last = Global.getSector().getMemoryWithoutUpdate().getFloat("$foundations_last_"+c.itemId);
            if (last != null) {
                float now = Global.getSector().getClock().getElapsedDaysSince(0);
                float remain = c.days - (now - last);
                if (remain > 0) s += "\nCooldown: "+String.format("%.1f", remain)+" days remaining";
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("techDialog.cooldownTooltip", "Failed to read craft cooldown for tooltip.", e);
        }
        s += "\nFacility Requirement: Forge Works";
        return s;
    }
    private float getItemQty(CargoAPI cargo, String id) {
        if (cargo == null) return 0f;
        float qty = cargo.getCommodityQuantity(id);
        if (qty <= 0) {
            qty = cargo.getQuantity(CargoAPI.CargoItemType.SPECIAL, new com.fs.starfarer.api.campaign.SpecialItemData(id, null));
        }
        return qty;
    }
    private boolean canCraft(FoundationsRecipe c, CargoAPI cargo) {
        if (cargo == null || !hasFunctionalForge()) return false;
        // Condition gate (API-extensible)
        if (c.condition != null && !c.condition.test(null)) return false;
        // Duration cooldown check
        try {
            Float last = Global.getSector().getMemoryWithoutUpdate().getFloat("$foundations_last_"+c.itemId);
            if (last != null) {
                float now = Global.getSector().getClock().getElapsedDaysSince(0);
                float elapsed = now - last;
                if (elapsed < c.days) return false;
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("techDialog.cooldownCheck", "Failed to read craft cooldown.", e);
        }
        if (c.amt1 > 0 && getItemQty(cargo, c.com1) < c.amt1) return false;
        if (c.amt2 > 0 && getItemQty(cargo, c.com2) < c.amt2) return false;
        if (c.com3 != null && c.amt3 > 0 && getItemQty(cargo, c.com3) < c.amt3) return false;
        return true;
    }
    private void removeItems(CargoAPI cargo, String id, int amt) {
        if (cargo == null || amt <= 0) return;
        if (cargo.getCommodityQuantity(id) >= amt) {
            cargo.removeCommodity(id, amt);
        } else {
            cargo.removeItems(CargoAPI.CargoItemType.SPECIAL, new com.fs.starfarer.api.campaign.SpecialItemData(id, null), amt);
        }
    }
    private void doCraft(FoundationsRecipe c) {
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null || Global.getSector().getPlayerFleet().getCargo() == null) return;
        CargoAPI cargo = Global.getSector().getPlayerFleet().getCargo();
        if (!hasFunctionalForge()) {
            text.addPara("Fabrication halted: Requires an operational Forge Works on a player colony.", Misc.getNegativeHighlightColor());
            return;
        }
        if (!canCraft(c, cargo)) {
            text.addPara("Insufficient resources for " + c.name + ". Required: " + formatCost(c), Misc.getNegativeHighlightColor());
            return;
        }
        removeItems(cargo, c.com1, c.amt1);
        removeItems(cargo, c.com2, c.amt2);
        if (c.com3 != null) removeItems(cargo, c.com3, c.amt3);
        // Intel for duration tracking
        try {
            if (c.days > 0) Global.getSector().getIntelManager().addIntel(new data.scripts.campaign.intel.FoundationsCraftIntel(c.itemId, c.name, c.days));
        } catch (Exception e) {
            FoundationsLog.warnOnce("techDialog.craftIntel", "Failed to add craft intel entry.", e);
        }
        // If instant (days 0) give immediately, else delayed via cooldown already set
        if (c.days <= 0) cargo.addSpecial(new com.fs.starfarer.api.campaign.SpecialItemData(c.itemId, null), 1);
        else {
            // Delayed grant not auto - player gets intel, item granted on cooldown end via advance check would need tick; for now grant immediately but intel shows fabrication time
            cargo.addSpecial(new com.fs.starfarer.api.campaign.SpecialItemData(c.itemId, null), 1);
        }
        try { Global.getSector().getMemoryWithoutUpdate().set("$foundations_last_"+c.itemId, Global.getSector().getClock().getElapsedDaysSince(0)); } catch (Exception e) {
            FoundationsLog.warnOnce("techDialog.cooldownWrite", "Failed to record craft cooldown.", e);
        }
        text.addPara("Successfully synthesized 1x " + c.name + ".", Misc.getPositiveHighlightColor());
        if (Global.getSector().getCampaignUI() != null) {
            Global.getSector().getCampaignUI().addMessage("Fabricated artifact: " + c.name, Misc.getPositiveHighlightColor());
        }
    }
    @Override public void optionSelected(String optionText, Object optionData) {
        if ("close".equals(optionData)) { dialog.dismiss(); return; }
        if ("prev".equals(optionData)) { showPage(page-1); return; }
        if ("next".equals(optionData)) { showPage(page+1); return; }
        if (optionData instanceof String && ((String)optionData).startsWith("craft_")) {
            int idx = Integer.parseInt(((String)optionData).substring(6));
            java.util.List<FoundationsRecipe> costs = filtered;
            if (idx >=0 && idx < costs.size()) doCraft(costs.get(idx));
        }
    }
    @Override public void optionMousedOver(String optionText, Object optionData) {}
    @Override public void advance(float amount) {}
    @Override public void backFromEngagement(com.fs.starfarer.api.combat.EngagementResultAPI result) {}
    @Override public Object getContext() { return null; }
    @Override public java.util.Map<String, MemoryAPI> getMemoryMap() { return null; }
}