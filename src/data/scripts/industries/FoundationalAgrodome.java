package data.scripts.industries;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseIndustry;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.impl.campaign.ids.Conditions;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.Pair;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.campaign.FoundationsNetwork;
import data.scripts.util.CoreDescUtil;
import data.scripts.campaign.conditions.AlienLife;
import java.awt.Color;
import lunalib.lunaSettings.LunaSettings;

public class FoundationalAgrodome extends BaseIndustry {

    public static final String MOD_ID = SectorFoundationsPlugin.MOD_ID;
    public static final String SETTING_ID_AGRO_BONUS = "foundations_agro_bonus";

    @Override
    public void apply() {
        super.apply(true);
        if (market == null) return;
        // Vanilla BaseIndustry.apply(true) already applies the AI-core upkeep discount.
        int size = market.getSize();
        float energyRatio = PowerGen.getProductionMultiplier(market);
        int food = (int) (size * energyRatio);

        if (market.hasCondition(Conditions.FARMLAND_POOR)) food = (int) ((size - 1) * energyRatio);
        else if (market.hasCondition(Conditions.FARMLAND_ADEQUATE)) food = (int) (size * energyRatio);
        else if (market.hasCondition(Conditions.FARMLAND_RICH)) food = (int) ((size + 2) * energyRatio);
        else if (market.hasCondition(Conditions.FARMLAND_BOUNTIFUL)) food = (int) ((size + 3) * energyRatio);

        int baseBonus = 1;
        if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
            Integer setting = LunaSettings.getInt(MOD_ID, SETTING_ID_AGRO_BONUS);
            if (setting != null) baseBonus = setting;
        }
        food += baseBonus;

        String aiCoreId = getAICoreId();
        if ("alpha_core".equals(aiCoreId)) {
            food += 2;
        } else if ("beta_core".equals(aiCoreId)) {
            food += 1;
        }
        if (isImproved()) food += 2;

        demand(Commodities.HEAVY_MACHINERY, size);
        demand(PowerGen.ENERGY_COMMODITY_ID, PowerGen.ENERGY_PER_INDUSTRY);
        supply(Commodities.FOOD, food);

        Pair<String, Integer> deficit = getMaxDeficit(Commodities.HEAVY_MACHINERY);
        applyDeficitToProduction(1, deficit, Commodities.FOOD);

        applyAlienLifeLogic();

        if (!isFunctional()) supply.clear();

        // System: Foundations Network synergy
        if (market != null) FoundationsNetwork.apply(market);
    }

    private void applyAlienLifeLogic() {
        if (market == null) return;
        boolean enabled = data.scripts.api.FoundationsConditionsAPI.isAlienLifeEnabled();
        if (enabled && isFunctional()) {
            data.scripts.api.FoundationsConditionsAPI.seedAlienLife(market);
        } else {
            data.scripts.api.FoundationsConditionsAPI.removeAlienLife(market);
        }
    }

    @Override
    public void unapply() {
        super.unapply();
        data.scripts.api.FoundationsConditionsAPI.removeAlienLife(market);
        if (market != null) FoundationsNetwork.unapply(market);
    }

    @Override
    public boolean canImprove() { return true; }

    @Override
    public void addImproveDesc(TooltipMakerAPI info, ImprovementDescriptionMode mode) {
        float opad = 10f;
        Color highlight = Misc.getHighlightColor();
        if (mode == ImprovementDescriptionMode.INDUSTRY_TOOLTIP) {
            info.addPara("Production increased by %s.", 0f, highlight, "2");
        } else {
            info.addPara("Increases production by %s.", 0f, highlight, "2");
        }
        info.addSpacer(opad);
        super.addImproveDesc(info, mode);
    }

    @Override
    public boolean wantsToUseSpecialItem(SpecialItemData data) {
        if (this.special != null) return false;
        return "foundations_biospores".equals(data.getId());
    }

    @Override
    protected void addAlphaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        CoreDescUtil.addAlpha(tooltip, aiCoreId, "2 units", mode);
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
                tooltip.addPara("Improvement: Production increased by %s.", 10f, Misc.getStoryOptionColor(), "2 units");
            }
            // API: show power + network status vanilla-style
            data.scripts.api.FoundationsTooltipAPI.addPowerStatus(tooltip, market, isFunctional());
            data.scripts.api.FoundationsTooltipAPI.addNetworkStatus(tooltip, market);
        }
    }

    @Override
    public boolean isAvailableToBuild() { if (market == null) return false; return market.hasCondition(Conditions.HABITABLE) ||
               market.hasCondition(Conditions.FARMLAND_POOR) ||
               market.hasCondition(Conditions.FARMLAND_ADEQUATE) ||
               market.hasCondition(Conditions.FARMLAND_RICH) ||
               market.hasCondition(Conditions.FARMLAND_BOUNTIFUL);
    }

    @Override
    public String getUnavailableReason() { return "Requires a habitable world or farmland."; }
}