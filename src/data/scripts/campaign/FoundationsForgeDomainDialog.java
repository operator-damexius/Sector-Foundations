package data.scripts.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.OptionPanelAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.api.FoundationsListAPI;
import data.scripts.util.LunaCache;
import java.awt.Color;

public class FoundationsForgeDomainDialog implements com.fs.starfarer.api.campaign.InteractionDialogPlugin {

    private InteractionDialogAPI dialog;
    private TextPanelAPI text;
    private OptionPanelAPI options;
    private MarketAPI market;
    private int page = 0;
    private static final int PAGE_SIZE = 9;

    private static class Cost {
        String itemId, name;
        String com1; int amt1; String com2; int amt2; String com3; int amt3;
        Cost(String itemId, String name, String c1, int a1, String c2, int a2) { this(itemId,name,c1,a1,c2,a2,null,0); }
        Cost(String itemId, String name, String c1, int a1, String c2, int a2, String c3, int a3) { this.itemId=itemId; this.name=name; this.com1=c1; this.amt1=a1; this.com2=c2; this.amt2=a2; this.com3=c3; this.amt3=a3; }
    }

    private int getInt(String id, int def) { Integer v = LunaCache.getInt(SectorFoundationsPlugin.MOD_ID, id); return v != null ? v : def; }
    private Cost[] getCosts() {
        return new Cost[] {
            new Cost("pristine_nanoforge", "Pristine Nanoforge", "metals", getInt("foundations_domain_pristine_metals",1000), "heavy_machinery", getInt("foundations_domain_pristine_machinery",200), "rare_metals", getInt("foundations_domain_pristine_rare",50)),
            new Cost("corrupted_nanoforge", "Corrupted Nanoforge", "metals", getInt("foundations_domain_corrupted_metals",600), "heavy_machinery", getInt("foundations_domain_corrupted_machinery",100)),
            new Cost("synchrotron", "Synchrotron Core", "metals", getInt("foundations_domain_synchrotron_metals",800), "heavy_machinery", getInt("foundations_domain_synchrotron_machinery",150), "rare_metals", getInt("foundations_domain_synchrotron_rare",30)),
            new Cost("fullerene_spool", "Fullerene Spool", "metals", getInt("foundations_domain_fullerene_metals",400), "volatiles", getInt("foundations_domain_fullerene_volatiles",80)),
            new Cost("dealmaker_holosuite", "Dealmaker Holosuite", "metals", getInt("foundations_domain_dealmaker_metals",500), "rare_metals", getInt("foundations_domain_dealmaker_rare",40)),
            new Cost("cryoarithmetic_engine", "Cryoarithmetic Engine", "metals", getInt("foundations_domain_cryo_metals",600), "rare_metals", getInt("foundations_domain_cryo_rare",60)),
            new Cost("coronal_portal", "Coronal Hypershunt Tap", "metals", getInt("foundations_domain_coronal_metals",1200), "rare_metals", getInt("foundations_domain_coronal_rare",100)),
            new Cost("orbital_fusion_lamp", "Orbital Fusion Lamp", "metals", getInt("foundations_domain_fusion_lamp_metals",700), "rare_metals", getInt("foundations_domain_fusion_lamp_rare",40)),
            new Cost("mantle_bore", "Autonomous Mantle Bore", "metals", getInt("foundations_domain_mantle_bore_metals",500), "heavy_machinery", getInt("foundations_domain_mantle_bore_machinery",120)),
            new Cost("catalytic_core", "Catalytic Core", "metals", getInt("foundations_domain_catalytic_core_metals",600), "rare_metals", getInt("foundations_domain_catalytic_core_rare",35)),
            new Cost("soil_nanites", "Soil Nanites", "metals", getInt("foundations_domain_soil_nanites_metals",400), "organics", getInt("foundations_domain_soil_nanites_volatiles",80)),
            new Cost("biofactory_embryo", "Biofactory Embryo", "metals", getInt("foundations_domain_biofactory_metals",600), "rare_metals", getInt("foundations_domain_biofactory_rare",50)),
            new Cost("plasma_dynamo", "Plasma Dynamo", "metals", getInt("foundations_domain_plasma_dynamo_metals",500), "volatiles", getInt("foundations_domain_plasma_dynamo_volatiles",100)),
            new Cost("drone_replicator", "Combat Drone Replicator", "metals", getInt("foundations_domain_drone_replicator_metals",400), "heavy_machinery", getInt("foundations_domain_drone_replicator_machinery",80)),
        };
    }

    @Override public void init(InteractionDialogAPI dialog) {
        this.dialog = dialog;
        this.text = dialog.getTextPanel();
        this.options = dialog.getOptionPanel();
        this.market = dialog.getInteractionTarget() != null ? dialog.getInteractionTarget().getMarket() : null;
        if (market == null) market = Global.getSector().getPlayerFleet() != null ? Global.getSector().getPlayerFleet().getMarket() : null;

        text.addPara("Domain Foundry", Misc.getHighlightColor());
        text.addPara("Fabricate standard Domain colony artifacts using stockpiled fleet commodities.", Misc.getGrayColor());
        text.addPara("Requires an operational Foundations Forge on the current market.", Misc.getGrayColor());
        if (market != null) {
            text.setFontSmallInsignia();
            text.addPara("Current Market: " + market.getName(), Misc.getHighlightColor());
            text.setFontInsignia();
        }
        text.setFontSmallInsignia();
        text.addPara("Select an artifact to fabricate. Required commodities will be consumed from fleet cargo.", Misc.getGrayColor());
        text.setFontInsignia();

        Boolean domEnabled = LunaCache.getBoolean(SectorFoundationsPlugin.MOD_ID,"foundations_domain_enable");
        if (domEnabled != null && !domEnabled) {
            text.addPara("Domain artifact fabrication is currently disabled in LunaLib settings.", Misc.getNegativeHighlightColor());
            options.clearOptions();
            options.addOption("Exit Foundry", "close");
            return;
        }
        showPage(0);
    }

    private void showPage(int p) {
        page = Math.max(0, p);
        options.clearOptions();
        Cost[] costs = getCosts();
        java.util.List<Cost> all = java.util.Arrays.asList(costs);
        int pages = FoundationsListAPI.getPages(all);
        if (page >= pages) page = Math.max(0, pages-1);
        java.util.List<Cost> pageList = FoundationsListAPI.getPage(all, page);
        int offset = page * FoundationsListAPI.PAGE_SIZE;
        text.addPara("Page "+(page+1)+"/"+pages, Misc.getGrayColor());
        for (int i=0;i<pageList.size();i++) {
            Cost c = pageList.get(i);
            String opt = "craft_"+(offset+i);
            options.addOption(c.name, opt);
            options.setTooltip(opt, formatCostTooltip(c));
        }
        if (page > 0) options.addOption("Previous Page", "prev");
        if (page+1 < pages) options.addOption("Next Page", "next");
        options.addOption("Exit Foundry", "close");
    }

    private String formatCost(Cost c) {
        String s = c.amt1 + " " + c.com1;
        if (c.com2 != null) s += ", " + c.amt2 + " " + c.com2;
        if (c.com3 != null) s += ", " + c.amt3 + " " + c.com3;
        return s;
    }

    private String formatCostTooltip(Cost c) {
        String s = c.amt1 + " " + c.com1;
        if (c.com2 != null) s += "\n" + c.amt2 + " " + c.com2;
        if (c.com3 != null) s += "\n" + c.amt3 + " " + c.com3;
        return s;
    }

    private boolean canCraft(Cost c, CargoAPI cargo) {
        if (cargo == null) return false;
        if (cargo.getCommodityQuantity(c.com1) < c.amt1) return false;
        if (c.com2 != null && cargo.getCommodityQuantity(c.com2) < c.amt2) return false;
        if (c.com3 != null && cargo.getCommodityQuantity(c.com3) < c.amt3) return false;
        return true;
    }

    private void doCraft(Cost c) {
        if (Global.getSector() == null || Global.getSector().getPlayerFleet() == null || Global.getSector().getPlayerFleet().getCargo() == null) return;
        CargoAPI cargo = Global.getSector().getPlayerFleet().getCargo();
        if (!canCraft(c, cargo)) {
            text.addPara("Insufficient commodities for " + c.name + ". Need: " + formatCost(c), Misc.getNegativeHighlightColor());
            return;
        }
        cargo.removeCommodity(c.com1, c.amt1);
        if (c.com2 != null) cargo.removeCommodity(c.com2, c.amt2);
        if (c.com3 != null) cargo.removeCommodity(c.com3, c.amt3);
        // Domain specials are SpecialItemData with null params
        cargo.addSpecial(new com.fs.starfarer.api.campaign.SpecialItemData(c.itemId, null), 1);
        text.addPara("Crafted 1x " + c.name + "!", Misc.getPositiveHighlightColor());
        if (Global.getSector().getCampaignUI() != null) {
            Global.getSector().getCampaignUI().addMessage("Domain artifact crafted: " + c.name, Misc.getPositiveHighlightColor());
        }
    }

    @Override public void optionSelected(String optionText, Object optionData) {
        if ("close".equals(optionData)) { dialog.dismiss(); return; }
        if ("prev".equals(optionData)) { showPage(page-1); return; }
        if ("next".equals(optionData)) { showPage(page+1); return; }
        if (optionData instanceof String && ((String)optionData).startsWith("craft_")) {
            int idx = Integer.parseInt(((String)optionData).substring(6));
            Cost[] costs = getCosts();
            if (idx >=0 && idx < costs.length) {
                // Check Forge functional
                if (market != null) {
                    com.fs.starfarer.api.campaign.econ.Industry forge = market.getIndustry("foundations_forge");
                    if (forge == null || !forge.isFunctional()) {
                        text.addPara("Foundations Forge not functional on " + (market!=null?market.getName():"this market") + ". Build and ensure functional.", Misc.getNegativeHighlightColor());
                        return;
                    }
                }
                doCraft(costs[idx]);
            }
        }
    }
    @Override public void optionMousedOver(String optionText, Object optionData) {}
    @Override public void advance(float amount) {}
    @Override public void backFromEngagement(com.fs.starfarer.api.combat.EngagementResultAPI result) {}
    @Override public Object getContext() { return null; }
    @Override public java.util.Map<String, MemoryAPI> getMemoryMap() { return null; }
}
