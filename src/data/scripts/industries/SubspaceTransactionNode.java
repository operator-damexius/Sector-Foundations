package data.scripts.industries;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.CommoditySpecAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseIndustry;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.impl.campaign.intel.events.ht.HyperspaceTopographyEventIntel;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.campaign.FoundationsNetwork;
import data.scripts.util.CoreDescUtil;
import java.awt.Color;
import lunalib.lunaSettings.LunaSettings;

public class SubspaceTransactionNode extends BaseIndustry {

    public static final String MOD_ID = SectorFoundationsPlugin.MOD_ID;
    public static final String SETTING_ID_INCOME = "foundations_subspace_income";
    public static final String SETTING_ID_INCOME_MAX = "foundations_subspace_max";
    public static final float DEFAULT_BASE_INCOME = 20000f;
    public static final float DEFAULT_INCOME_CAP = 35000f;
    public static final float BASE_ACCESSIBILITY = 0.1f;

    @Override
    public void apply() {
        super.apply(true);
        if (market == null) return;

        // Vanilla BaseIndustry.apply(true) already applies the AI-core upkeep discount.

        float energyRatio = PowerGen.getProductionMultiplier(market);
        demand(PowerGen.ENERGY_COMMODITY_ID, PowerGen.ENERGY_PER_INDUSTRY);

        if (isFunctional()) {
            // Clear previous income mods before re-applying to avoid stale scaling
            getIncome().unmodifyFlat(getModId());
            getIncome().unmodifyMult(getModId());
            getIncome().unmodifyMult(getModId() + "_improve");

            float baseIncome = getBaseIncomeSetting() * energyRatio;
            float scaledIncome = baseIncome * (market.getSize() / 2f);
            scaledIncome = Math.min(scaledIncome, getIncomeCapSetting());
            getIncome().modifyFlat(getModId(), scaledIncome, "Subspace Network Transfers");

            String aiCoreId = getAICoreId();
            if ("alpha_core".equals(aiCoreId)) {
                getIncome().modifyMult(getModId(), 1.25f, "Subspace Alpha Core");
            } else if ("beta_core".equals(aiCoreId)) {
                getIncome().modifyMult(getModId(), 1.10f, "Subspace Beta Core");
            }

            if (isImproved()) {
                getIncome().modifyMult(getModId() + "_improve", 1.10f, "Subspace Network Improvement");
            }

            // Waystation-style bonuses: colony accessibility + slipstream signal range
            market.getAccessibilityMod().modifyFlat(getModId(), BASE_ACCESSIBILITY, getNameForModifier());
            market.getStats().getDynamic().getMod("slipstream_reveal_range_ly_mod")
                .modifyFlat(getModId(), HyperspaceTopographyEventIntel.WAYSTATION_BONUS, getNameForModifier());

            FoundationsNetwork.apply(market);
        } else {
            getIncome().unmodifyFlat(getModId());
            getIncome().unmodifyMult(getModId());
            getIncome().unmodifyMult(getModId() + "_improve");
            market.getAccessibilityMod().unmodifyFlat(getModId());
            market.getStats().getDynamic().getMod("slipstream_reveal_range_ly_mod").unmodifyFlat(getModId());
            FoundationsNetwork.unapply(market);
        }
    }

    /** Configured base income (Luna setting or default); shared with the economy API. */
    public static float getBaseIncomeSetting() {
        float baseIncome = DEFAULT_BASE_INCOME;
        if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
            Float setting = LunaSettings.getFloat(MOD_ID, SETTING_ID_INCOME);
            if (setting != null) baseIncome = setting;
        }
        return baseIncome;
    }

    private static float getIncomeCapSetting() {
        float cap = DEFAULT_INCOME_CAP;
        if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
            Float setting = LunaSettings.getFloat(MOD_ID, SETTING_ID_INCOME_MAX);
            if (setting != null) cap = setting;
        }
        return cap;
    }

    @Override
    public void unapply() {
        super.unapply();
        if (market == null) return;
        getIncome().unmodifyFlat(getModId());
        getIncome().unmodifyMult(getModId());
        getIncome().unmodifyMult(getModId() + "_improve");
        market.getAccessibilityMod().unmodifyFlat(getModId());
        market.getStats().getDynamic().getMod("slipstream_reveal_range_ly_mod").unmodifyFlat(getModId());
        FoundationsNetwork.unapply(market);
    }

    @Override
    public boolean canImprove() { return true; }

    @Override
    public void addImproveDesc(TooltipMakerAPI info, ImprovementDescriptionMode mode) {
        float opad = 10f;
        Color highlight = Misc.getHighlightColor();
        if (mode == ImprovementDescriptionMode.INDUSTRY_TOOLTIP) {
            info.addPara("Network income increased by %s.", 0f, highlight, "10%");
        } else {
            info.addPara("Increases network income by %s.", 0f, highlight, "10%");
        }
        info.addSpacer(opad);
        super.addImproveDesc(info, mode);
    }

    @Override
    public boolean wantsToUseSpecialItem(SpecialItemData data) {
        if (this.special != null) return false;
        return "foundations_quantum_router".equals(data.getId());
    }

    @Override
    protected void addAlphaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        float opad = 10f;
        Color highlight = Misc.getHighlightColor();

        String pre = "Alpha-level AI core currently assigned. ";
        if (mode == AICoreDescriptionMode.MANAGE_CORE_DIALOG_LIST || mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            pre = "Alpha-level AI core. ";
        }

        if (mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            CommoditySpecAPI coreSpec = Global.getSettings().getCommoditySpec(aiCoreId);
            TooltipMakerAPI text = tooltip.beginImageWithText(coreSpec.getIconName(), 48);
            text.addPara(pre + "Increases network income by %s. Reduces upkeep by %s.", 0f, highlight, "25%", "25%");
            tooltip.addImageWithText(opad);
            return;
        }

        tooltip.addPara(pre + "Increases network income by %s. Reduces upkeep by %s.", opad, highlight, "25%", "25%");
    }

    @Override
    protected void addBetaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        float opad = 10f;
        Color highlight = Misc.getHighlightColor();

        String pre = "Beta-level AI core currently assigned. ";
        if (mode == AICoreDescriptionMode.MANAGE_CORE_DIALOG_LIST || mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            pre = "Beta-level AI core. ";
        }

        if (mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            CommoditySpecAPI coreSpec = Global.getSettings().getCommoditySpec(aiCoreId);
            TooltipMakerAPI text = tooltip.beginImageWithText(coreSpec.getIconName(), 48);
            text.addPara(pre + "Increases network income by %s. Reduces upkeep by %s.", 0f, highlight, "10%", "25%");
            tooltip.addImageWithText(opad);
            return;
        }

        tooltip.addPara(pre + "Increases network income by %s. Reduces upkeep by %s.", opad, highlight, "10%", "25%");
    }

    @Override
    protected void addGammaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        float opad = 10f;
        Color highlight = Misc.getHighlightColor();

        String pre = "Gamma-level AI core currently assigned. ";
        if (mode == AICoreDescriptionMode.MANAGE_CORE_DIALOG_LIST || mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            pre = "Gamma-level AI core. ";
        }

        if (mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            CommoditySpecAPI coreSpec = Global.getSettings().getCommoditySpec(aiCoreId);
            TooltipMakerAPI text = tooltip.beginImageWithText(coreSpec.getIconName(), 48);
            text.addPara(pre + "Reduces upkeep by %s.", 0f, highlight, "25%");
            tooltip.addImageWithText(opad);
            return;
        }

        tooltip.addPara(pre + "Reduces upkeep by %s.", opad, highlight, "25%");
    }

    @Override
    protected void addPostDemandSection(TooltipMakerAPI tooltip, boolean hasDemand, IndustryTooltipMode mode) {
        if (mode != IndustryTooltipMode.NORMAL || isFunctional()) {
            if (isImproved()) {
                tooltip.addPara("Improvement: Network income increased by %s.", 10f, Misc.getStoryOptionColor(), "10%");
            }
            data.scripts.api.FoundationsTooltipAPI.addPowerStatus(tooltip, market, isFunctional());
            data.scripts.api.FoundationsTooltipAPI.addNetworkStatus(tooltip, market);
            float scaledIncome = Math.min(getBaseIncomeSetting() * PowerGen.getProductionMultiplier(market) * (market.getSize() / 2f), getIncomeCapSetting());
            String capNote = scaledIncome >= getIncomeCapSetting() ? " (capped)" : "";
            tooltip.addPara("Subspace transfers: %s credits per month. Scales with colony size" + capNote + ".", 10f, Misc.getHighlightColor(), Misc.getWithDGS(scaledIncome));
        }
    }

    @Override
    public boolean isAvailableToBuild() { if (market == null) return false; return market.getSize() >= 3; }

    @Override
    public String getUnavailableReason() { return "Requires a colony of size 3 or greater to anchor the subspace array."; }
}
