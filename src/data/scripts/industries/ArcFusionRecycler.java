package data.scripts.industries;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.Industry;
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

public class ArcFusionRecycler extends BaseIndustry {

    public static final String MOD_ID = SectorFoundationsPlugin.MOD_ID;
    public static final String SETTING_ID_POLLUTION = "foundations_pollution";

    @Override
    public void apply() {
        super.apply(true);
        if (market == null) return;
        // Vanilla BaseIndustry.apply(true) already applies the AI-core upkeep discount.
        int size = market.getSize();

        float energyRatio = PowerGen.getProductionMultiplier(market);

        int metalOutput = (int) ((size + 1) * energyRatio);
        int supplyOutput = (int) ((size - 1) * energyRatio);
        int fuelOutput = (int) (Math.max(0, size - 2) * energyRatio);

        String aiCoreId = getAICoreId();
        if ("alpha_core".equals(aiCoreId)) {
            metalOutput += 1;
            supplyOutput += 1;
            fuelOutput += 1;
        } else if ("beta_core".equals(aiCoreId)) {
            metalOutput += 1;
        }

        if (isImproved()) {
            metalOutput += 1;
            supplyOutput += 1;
            fuelOutput += 1;
        }

        demand(Commodities.HEAVY_MACHINERY, size);
        demand(PowerGen.ENERGY_COMMODITY_ID, PowerGen.ENERGY_PER_INDUSTRY);
        supply(Commodities.METALS, metalOutput);
        supply(Commodities.SUPPLIES, supplyOutput);
        supply(Commodities.FUEL, fuelOutput);

        Pair<String, Integer> deficit = getMaxDeficit(Commodities.HEAVY_MACHINERY);
        applyDeficitToProduction(1, deficit, Commodities.METALS, Commodities.SUPPLIES, Commodities.FUEL);

        // Pollution via Conditions API (refcounted - shared with other polluters)
        data.scripts.api.FoundationsConditionsAPI.refreshPollutionSource(market, "foundations_recycler", isFunctional());

        if (!isFunctional()) {
            supply.clear();
        }

        if (market != null) FoundationsNetwork.apply(market);
    }

    @Override
    public void unapply() {
        super.unapply();
        data.scripts.api.FoundationsConditionsAPI.clearPollutionSource(market, "foundations_recycler");
        if (market != null) FoundationsNetwork.unapply(market);
    }

    @Override
    public boolean canImprove() {
        return true;
    }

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
        return "foundations_matter_converter".equals(data.getId());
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
        }
    }

    @Override
    protected void addRightAfterDescriptionSection(TooltipMakerAPI tooltip, IndustryTooltipMode mode) {
        if (isFunctional() && market.hasCondition(Conditions.HABITABLE)) {
            boolean pollutionEnabled = true;
            if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
                 Boolean setting = LunaSettings.getBoolean(MOD_ID, SETTING_ID_POLLUTION);
                 if (setting != null) pollutionEnabled = setting;
            }

            if (!pollutionEnabled) {
                 tooltip.addPara("Pollution protocols disabled by administrative override.", 10f, Misc.getPositiveHighlightColor(), "disabled");
            } else {
                if (data.scripts.api.FoundationsConditionsAPI.hasCoronalPortal(market)) {
                    tooltip.addPara("Coronal Portal shunts toxic byproducts into hyperspace. Pollution neutralized.", 10f, Misc.getPositiveHighlightColor(), "neutralized");
                } else {
                    tooltip.addPara("Generates pollution.", 10f, Misc.getNegativeHighlightColor(), "pollution");
                }
            }
        }
    }

    @Override
    public boolean isAvailableToBuild() { if (market == null) return false; return market.getSize() >= 3; }

    @Override
    public String getUnavailableReason() { return "Requires a colony of size 3 or greater to support this massive complex."; }
}