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
import java.awt.Color;
import lunalib.lunaSettings.LunaSettings;

public class ForgeWorks extends BaseIndustry {

    public static final String MOD_ID = SectorFoundationsPlugin.MOD_ID;
    public static final String SETTING_ID_POLLUTION = "foundations_pollution";

    @Override
    public void apply() {
        super.apply(true);
        if (market == null) return;
        // Vanilla BaseIndustry.apply(true) already applies the AI-core upkeep discount.
        int size = market.getSize();
        float energyRatio = PowerGen.getProductionMultiplier(market);
        int heavyMachinery = (int) (Math.max(0, size - 1) * energyRatio);
        int supplies = (int) ((size + 1) * energyRatio);

        String aiCoreId = getAICoreId();
        if ("alpha_core".equals(aiCoreId)) {
            heavyMachinery += 1;
            supplies += 1;
        } else if ("beta_core".equals(aiCoreId)) {
            heavyMachinery += 1;
        }
        if (isImproved()) {
            heavyMachinery += 1;
            supplies += 1;
        }

        // Forge Matrix / Pristine pattern: +3 production when special installed (vanilla pristine)
        if (special != null && ("foundations_forge_matrix".equals(special.getId()) || "pristine_nanoforge".equals(special.getId()))) {
            heavyMachinery += 3;
            supplies += 3;
        } else if (special != null && "corrupted_nanoforge".equals(special.getId())) {
            heavyMachinery += 1;
            supplies += 1;
        }
        demand(Commodities.METALS, size);
        demand(Commodities.RARE_METALS, Math.max(1, size - 2));
        demand(PowerGen.ENERGY_COMMODITY_ID, PowerGen.ENERGY_PER_INDUSTRY);
        supply(Commodities.HEAVY_MACHINERY, heavyMachinery);
        supply(Commodities.SUPPLIES, supplies);
        // Foundations Token - minted daily scaled by size + output (rare coin, only here)
        if (isFunctional()) {
            Integer base = data.scripts.util.LunaCache.getInt(MOD_ID, "foundations_token_per_day_base");
            int baseRate = base != null ? base : 5;
            int tokenRate = Math.max(1, (int) ((baseRate + size / 2 + (isImproved() ? 1 : 0) + (special != null ? 1 : 0)) * energyRatio));
            // PowerGen is always-on bonus power - no token penalty
            supply("foundations_token", tokenRate);
            // Daily mint notification - shows once per day
            int gameDay = (int) Global.getSector().getClock().getElapsedDaysSince(0);
            Integer lastMintDay = (Integer) market.getMemoryWithoutUpdate().get("$foundry_tokens_minted_day");
            if (lastMintDay == null || lastMintDay != gameDay) {
                Global.getSector().getCampaignUI().addMessage("Foundry minted " + tokenRate + " Foundations token" + (tokenRate != 1 ? "s" : "") + " today.", Misc.getPositiveHighlightColor());
                market.getMemoryWithoutUpdate().set("$foundry_tokens_minted_day", gameDay);
            }
        }

        Pair<String, Integer> deficit = getMaxDeficit(Commodities.METALS, Commodities.RARE_METALS);
        applyDeficitToProduction(1, deficit, Commodities.HEAVY_MACHINERY, Commodities.SUPPLIES);

        // Pollution via Conditions API (refcounted - shared with other polluters)
        data.scripts.api.FoundationsConditionsAPI.refreshPollutionSource(market, "foundations_forge", isFunctional());
        if (!isFunctional()) {
            supply.clear();
        }
        if (market != null) FoundationsNetwork.apply(market);
    }

    @Override
    public void unapply() {
        super.unapply();
        data.scripts.api.FoundationsConditionsAPI.clearPollutionSource(market, "foundations_forge");
        if (market != null) FoundationsNetwork.unapply(market);
    }

    @Override
    public boolean canImprove() { return true; }

    @Override
    public void addImproveDesc(TooltipMakerAPI info, ImprovementDescriptionMode mode) {
        Color hl = Misc.getHighlightColor();
        if (mode == ImprovementDescriptionMode.INDUSTRY_TOOLTIP) info.addPara("Production increased by %s.", 0f, hl, "1");
        else info.addPara("Increases production by %s.", 0f, hl, "1");
        info.addSpacer(10f);
        super.addImproveDesc(info, mode);
    }

    @Override
    public boolean wantsToUseSpecialItem(SpecialItemData data) {
        if (this.special != null) return false;
        // Universal: Forge (heavyindustry) can host any Foundations special + vanilla domain specials - heavyindustry + orbitalworks universal
        String id = data.getId();
        return id.startsWith("foundations_") || "pristine_nanoforge".equals(id) || "corrupted_nanoforge".equals(id) || "synchrotron".equals(id) || "catalytic_core".equals(id) || "soil_nanites".equals(id) || "biofactory_embryo".equals(id) || "fullerene_spool".equals(id) || "plasma_dynamo".equals(id) || "orbital_fusion_lamp".equals(id) || "mantle_bore".equals(id) || "drone_replicator".equals(id) || "dealmaker_holosuite".equals(id) || "cryoarithmetic_engine".equals(id) || "coronal_portal".equals(id);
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
            if (isImproved()) tooltip.addPara("Improvement: Production increased by %s.", 10f, Misc.getStoryOptionColor(), "1 unit");
        }
    }

    @Override
    protected void addRightAfterDescriptionSection(TooltipMakerAPI tooltip, IndustryTooltipMode mode) {
        // API: vanilla-style power status (one line, change FoundationsTooltipAPI.java to update all)
        data.scripts.api.FoundationsTooltipAPI.addPowerStatus(tooltip, market, isFunctional());
        if (isFunctional() && market != null && market.hasCondition(Conditions.HABITABLE)) {
            Boolean setting = LunaSettings.getBoolean(MOD_ID, SETTING_ID_POLLUTION);
            boolean enabled = setting == null ? true : setting;
            if (!enabled) tooltip.addPara("Pollution protocols disabled.", 10f, Misc.getPositiveHighlightColor(), "disabled");
            else {
                if (data.scripts.api.FoundationsConditionsAPI.hasCoronalPortal(market)) tooltip.addPara("Coronal Portal shunts forge exhaust. Pollution neutralized.", 10f, Misc.getPositiveHighlightColor(), "neutralized");
                else tooltip.addPara("Generates pollution.", 10f, Misc.getNegativeHighlightColor(), "pollution");
            }
        }
    }

    @Override
    public boolean isAvailableToBuild() { if (market == null) return false; return market.getSize() >= 4; }
    @Override
    public String getUnavailableReason() { return "Requires colony size 4+ to house the forge."; }

    @Override
    public String getCurrentImage() { return super.getCurrentImage(); }

    @Override
    protected void addPostDescriptionSection(TooltipMakerAPI tooltip, IndustryTooltipMode mode) {
        super.addPostDescriptionSection(tooltip, mode);
        if (market != null && market.isPlayerOwned() && isFunctional()) {
            tooltip.addPara("Foundry terminal: use the industry options to open the %s or %s.", 10f, Misc.getHighlightColor(), "Tech Foundry", "Domain Foundry");
            tooltip.addPara("Costs tunable via LunaLib > Crafting. Requires Forge functional.", 5f, Misc.getGrayColor());
        }
    }

    @Override
    public boolean showWhenUnavailable() { return true; }
}
