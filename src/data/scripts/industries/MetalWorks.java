package data.scripts.industries;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.CommodityOnMarketAPI;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseIndustry;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.impl.campaign.ids.Conditions;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.Pair;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.campaign.FoundationsNetwork;
import data.scripts.util.CoreDescUtil;
import java.awt.Color;
import lunalib.lunaSettings.LunaSettings;

public class MetalWorks extends BaseIndustry {

    public static final String MOD_ID = SectorFoundationsPlugin.MOD_ID;
    public static final String SETTING_ID_METALWORKS_METALS = "foundations_purifier_metals";
    public static final String SETTING_ID_METALWORKS_RARE = "foundations_purifier_rare";
    public static final String SETTING_ID_POLLUTION = "foundations_pollution";

    @Override
    public void apply() {
        super.apply(true);
        if (market == null) return;
        // Vanilla BaseIndustry.apply(true) already applies the AI-core upkeep discount.
        int size = market.getSize();
        float energyRatio = PowerGen.getProductionMultiplier(market);

        demand(Commodities.HEAVY_MACHINERY, size);
        demand(Commodities.ORE, size + 2);
        demand(Commodities.RARE_ORE, size);
        demand(PowerGen.ENERGY_COMMODITY_ID, PowerGen.ENERGY_PER_INDUSTRY);

        int baseMetalsBonus = 1;
        int baseRareBonus = -1;

        if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
            Integer mSetting = LunaSettings.getInt(MOD_ID, SETTING_ID_METALWORKS_METALS);
            if (mSetting != null) baseMetalsBonus = mSetting;

            Integer rSetting = LunaSettings.getInt(MOD_ID, SETTING_ID_METALWORKS_RARE);
            if (rSetting != null) baseRareBonus = rSetting;
        }

        int oreBonus = getOreBonus();
        int rareBonus = getRareOreBonus();

        int metalsSupply = (int) ((size + baseMetalsBonus + oreBonus) * energyRatio);
        int rareMetalsSupply = (int) ((size + baseRareBonus + rareBonus) * energyRatio);

        String aiCoreId = getAICoreId();
        if ("alpha_core".equals(aiCoreId)) {
            metalsSupply += 1;
            rareMetalsSupply += 1;
        } else if ("beta_core".equals(aiCoreId)) {
            metalsSupply += 1;
        }

        if (isImproved()) {
            metalsSupply += 1;
            rareMetalsSupply += 1;
        }

        supply(Commodities.METALS, metalsSupply);
        supply(Commodities.RARE_METALS, rareMetalsSupply);

        Pair<String, Integer> deficit = getMaxDeficit(Commodities.HEAVY_MACHINERY, Commodities.ORE);
        applyDeficitToProduction(1, deficit, Commodities.METALS);

        deficit = getMaxDeficit(Commodities.HEAVY_MACHINERY, Commodities.RARE_ORE);
        applyDeficitToProduction(1, deficit, Commodities.RARE_METALS);

        if (!isFunctional()) supply.clear();

        // Pollution via Conditions API (refcounted - shared with other polluters)
        data.scripts.api.FoundationsConditionsAPI.refreshPollutionSource(market, "foundations_purifier", isFunctional());

        if (market != null) FoundationsNetwork.apply(market);
    }

    @Override
    public void unapply() {
        super.unapply();
        data.scripts.api.FoundationsConditionsAPI.clearPollutionSource(market, "foundations_purifier");
        if (market != null) FoundationsNetwork.unapply(market);
    }

    @Override
    public boolean canImprove() { return true; }

    @Override
    public void addImproveDesc(TooltipMakerAPI info, ImprovementDescriptionMode mode) {
        float opad = 10f;
        Color highlight = Misc.getHighlightColor();
        if (mode == ImprovementDescriptionMode.INDUSTRY_TOOLTIP) {
            info.addPara("Production increased by %s.", 0f, highlight, "1");
        } else {
            info.addPara("Increases production by %s.", 0f, highlight, "1");
        }
        info.addSpacer(opad);
        super.addImproveDesc(info, mode);
    }

    @Override
    public boolean wantsToUseSpecialItem(SpecialItemData data) {
        if (this.special != null) return false;
        return "foundations_plasma_core".equals(data.getId());
    }

        @Override
    protected void addAlphaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        CoreDescUtil.addAlpha(tooltip, aiCoreId, "1 unit", mode);
    }

        @Override
    protected void addBetaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        CoreDescUtil.addBeta(tooltip, aiCoreId, "1 unit", mode);
    }

        @Override
    protected void addGammaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        CoreDescUtil.addGamma(tooltip, aiCoreId, mode);
    }

    @Override
    protected void addPostDemandSection(TooltipMakerAPI tooltip, boolean hasDemand, IndustryTooltipMode mode) {
        if (mode != IndustryTooltipMode.NORMAL || isFunctional()) {
            if (isImproved()) {
                tooltip.addPara("Improvement: Production increased by %s.", 10f, Misc.getStoryOptionColor(), "1 unit");
            }
            data.scripts.api.FoundationsTooltipAPI.addPowerStatus(tooltip, market, isFunctional());
            data.scripts.api.FoundationsTooltipAPI.addNetworkStatus(tooltip, market);
            if (isFunctional()) {
                int oreB = getOreBonus();
                int rareB = getRareOreBonus();
                if (oreB != 0 || rareB != 0) {
                    String txt = "";
                    if (oreB > 0) txt += "+" + oreB + " metals from ore abundance ";
                    else if (oreB < 0) txt += oreB + " metals from ore scarcity ";
                    if (rareB > 0) txt += "+" + rareB + " transplutonics";
                    else if (rareB < 0) txt += rareB + " transplutonics";
                    if (!txt.isEmpty()) tooltip.addPara(txt.trim(), 10f, Misc.getHighlightColor());
                }
            }
        }
    }

    private int getOreBonus() {
        if (market == null) return 0;
        if (market.hasCondition(Conditions.ORE_ULTRARICH)) return 2;
        if (market.hasCondition(Conditions.ORE_RICH)) return 1;
        if (market.hasCondition(Conditions.ORE_ABUNDANT)) return 1;
        if (market.hasCondition(Conditions.ORE_SPARSE)) return -1;
        return 0;
    }

    private int getRareOreBonus() {
        if (market == null) return 0;
        if (market.hasCondition(Conditions.RARE_ORE_ULTRARICH)) return 2;
        if (market.hasCondition(Conditions.RARE_ORE_RICH)) return 1;
        if (market.hasCondition(Conditions.RARE_ORE_ABUNDANT)) return 1;
        if (market.hasCondition(Conditions.RARE_ORE_SPARSE)) return -1;
        return 0;
    }

    @Override
    protected void addRightAfterDescriptionSection(TooltipMakerAPI tooltip, IndustryTooltipMode mode) {
        if (isFunctional() && market != null && market.hasCondition(Conditions.HABITABLE)) {
            boolean pollutionEnabled = true;
            if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
                Boolean setting = lunalib.lunaSettings.LunaSettings.getBoolean(MOD_ID, SETTING_ID_POLLUTION);
                if (setting != null) pollutionEnabled = setting;
            }
            if (!pollutionEnabled) {
                tooltip.addPara("Pollution protocols disabled by administrative override.", 10f, Misc.getPositiveHighlightColor(), "disabled");
            } else {
                if (data.scripts.api.FoundationsConditionsAPI.hasCoronalPortal(market)) {
                    tooltip.addPara("Coronal Portal shunts purification byproducts into hyperspace. Pollution neutralized.", 10f, Misc.getPositiveHighlightColor(), "neutralized");
                } else {
                    tooltip.addPara("Generates pollution.", 10f, Misc.getNegativeHighlightColor(), "pollution");
                }
            }
        }
    }

    @Override
    public boolean isAvailableToBuild() { return true; }
    @Override
    public boolean isDemandLegal(CommodityOnMarketAPI com) { return true; }
    @Override
    public boolean isSupplyLegal(CommodityOnMarketAPI com) { return true; }
}