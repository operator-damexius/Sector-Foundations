package data.scripts.industries;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.CommoditySpecAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseIndustry;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.util.Pair;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.campaign.FoundationsNetwork;
import data.scripts.util.CoreDescUtil;
import java.awt.Color;
import lunalib.lunaSettings.LunaSettings;

/**
 * POWERGEN - Power grid industry (bonus/multiplier style, like Heavy Industry).
 * Three tiers via vanilla CSV upgrade/downgrade columns:
 *   Light Generator (base) -> Medium Generator -> Heavy Generator
 * Tier ids below are PLACEHOLDERS; change them here (and in industries.csv / settings.json).
 *
 * Energy system: this industry SUPPLIES the `foundations_energy` commodity.
 * Every other Foundations industry on the market DEMANDS ENERGY_PER_INDUSTRY units of it;
 * colony production is scaled by the energy supply/demand ratio (0.0 - 1.0).
 * PowerGen itself is a generator - it never demands energy.
 */
public class PowerGen extends BaseIndustry {

    public static final String ID_PREFIX = "foundations_powergen_";
    public static final String ID_LIGHT = ID_PREFIX + "light";
    public static final String ID_MEDIUM = ID_PREFIX + "medium";
    public static final String ID_HEAVY = ID_PREFIX + "heavy";

    public static final String MOD_ID = SectorFoundationsPlugin.MOD_ID;
    public static final String ENERGY_COMMODITY_ID = "foundations_energy";
    public static final int ENERGY_PER_INDUSTRY = 4;
    private static final String BOOST_LEVEL_KEY = "$foundations_powergen_boost_level";
    private static final String BOOST_UPKEEP_ID = "foundations_powergen_boost";

    @Override
    public void apply() {
        super.apply(true);
        if (market == null) return;
        // Vanilla BaseIndustry.apply(true) already applies the AI-core upkeep discount.

        // Base power by tier (from CSV upkeep/cost, but power scales with tier)
        int power = computePower(this, market);

        int level = isFunctional() ? getBoostLevel(market) : 0;
        if (level > 0) {
            getUpkeep().modifyPercent(BOOST_UPKEEP_ID, level * getBoostUpkeepPercent(), "PowerGen boost");
        } else {
            getUpkeep().unmodifyPercent(BOOST_UPKEEP_ID);
        }
        supply(ENERGY_COMMODITY_ID, power);

        // --- NETWORK: Re-apply network bonus ---
        if (market != null) FoundationsNetwork.apply(market);
    }

    /** Returns base power for the given industry tier ID. */
    private static int getBasePower(String industryId) {
        if (ID_HEAVY.equals(industryId)) return 10;
        if (ID_MEDIUM.equals(industryId)) return 6;
        return 3; // generator and fallback
    }

    /** Computes supplied power for a PowerGen tier industry on the given market. */
    private static int computePower(Industry ind, MarketAPI market) {
        int power = getBasePower(ind.getId() != null ? ind.getId() : "");
        int size = market.getSize();
        if (size >= 5) power += 1;
        if (size >= 7) power += 1;
        if (ind.isImproved()) power += 1;
        if ("alpha_core".equals(ind.getAICoreId())) power += 2;
        boolean isStation = market.hasIndustry("foundations_bastion")
                || market.getMemoryWithoutUpdate().getBoolean("$isStationMarket")
                || market.hasCondition("orbital_station");
        if (isStation && size >= 4) power += 1;
        if (ind.getSpecialItem() != null) {
            String sid = ind.getSpecialItem().getId();
            if ("plasma_dynamo".equals(sid) || "orbital_fusion_lamp".equals(sid)
                    || "fullerene_spool".equals(sid)) {
                power += 1;
            }
            if ("foundations_overload_core".equals(sid)) {
                power += 2;
            }
        }
        if (ind.isFunctional()) power += getBoostLevel(market) * getBoostPowerPerLevel();
        return power;
    }

    public static int getMaxBoostLevel() {
        Integer value = LunaSettings.getInt(MOD_ID, "foundations_boost_max_level");
        return value == null ? 3 : Math.max(1, Math.min(5, value));
    }

    public static int getBoostPowerPerLevel() {
        Integer value = LunaSettings.getInt(MOD_ID, "foundations_boost_power");
        return value == null ? 2 : Math.max(0, value);
    }

    public static float getBoostProductionPercent() {
        Float value = LunaSettings.getFloat(MOD_ID, "foundations_boost_production");
        return value == null ? 10f : Math.max(0f, value);
    }

    public static float getBoostUpkeepPercent() {
        Float value = LunaSettings.getFloat(MOD_ID, "foundations_boost_upkeep");
        return value == null ? 25f : Math.max(0f, value);
    }

    public static int getSelectedBoostLevel(MarketAPI market) {
        if (market == null) return 0;
        int saved = market.getMemoryWithoutUpdate().getInt(BOOST_LEVEL_KEY);
        int level = Math.max(0, Math.min(getMaxBoostLevel(), saved));
        if (level != saved) market.getMemoryWithoutUpdate().set(BOOST_LEVEL_KEY, level);
        return level;
    }

    /** Boosts are active only on player-owned markets with a functional generator. */
    public static int getBoostLevel(MarketAPI market) {
        if (market == null || !market.isPlayerOwned()) return 0;
        for (Industry ind : market.getIndustries()) {
            if (ind != null && isPowerGenId(ind.getId()) && ind.isFunctional()) {
                return getSelectedBoostLevel(market);
            }
        }
        return 0;
    }

    public static void setBoostLevel(MarketAPI market, int level) {
        if (market == null || !market.isPlayerOwned()) {
            throw new IllegalStateException("PowerGen boost requires a player-owned colony.");
        }
        boolean functional = false;
        for (Industry ind : market.getIndustries()) {
            if (ind != null && isPowerGenId(ind.getId()) && ind.isFunctional()) {
                functional = true;
                break;
            }
        }
        if (!functional) throw new IllegalStateException("PowerGen boost requires a functional generator.");
        if (level < 0 || level > getMaxBoostLevel()) {
            throw new IllegalArgumentException("Invalid PowerGen boost level: " + level);
        }
        market.getMemoryWithoutUpdate().set(BOOST_LEVEL_KEY, level);
        market.reapplyIndustries();
    }

    /** Returns total energy supplied by all PowerGen tiers on this market. */
    public static int getTotalEnergySupply(MarketAPI market) {
        if (market == null) return 0;
        int total = 0;
        for (Industry ind : market.getIndustries()) {
            if (ind == null || !ind.isFunctional()) continue;
            String id = ind.getId();
            if (id == null || !isPowerGenId(id)) continue;
            int power = computePower(ind, market);
            total += power;
        }
        return total;
    }

    /** Returns total energy demanded by all Foundations industries on this market, scaled by colony size. */
    public static int getTotalEnergyDemand(MarketAPI market) {
        if (market == null) return 0;
        int count = 0;
        for (Industry ind : market.getIndustries()) {
            if (ind == null || !ind.isFunctional()) continue;
            String id = ind.getId();
            if (id == null || isPowerGenId(id)) continue; // PowerGen supplies, doesn't demand
            if (data.scripts.api.FoundationsRegistryAPI.isFoundationsIndustry(id)) {
                count++;
            }
        }
        // Scale demand by colony size: size 5 = baseline (4 per industry);
        // smaller colonies have less demand, larger colonies have more.
        // Formula: 4 * (size / 5), modified by LunaLib settings.
        float scale = market.getSize() / 5f;
        // Apply LunaLib demand scale setting (1.0 = vanilla behavior)
        Float configuredScale = LunaSettings.getFloat(MOD_ID, "foundations_energy_demand_scale");
        scale *= configuredScale != null ? configuredScale : 1f;
        int baseDemand = count * ENERGY_PER_INDUSTRY;
        int scaledDemand = Math.max(count, Math.round(baseDemand * scale));
        return scaledDemand;
    }

    /** Cached energy balance per market, invalidated on industry changes. */
    private static final java.util.Map<String, Long> energyCacheTime = new java.util.HashMap<>();
    private static final java.util.Map<String, Integer> energyCacheSupply = new java.util.HashMap<>();
    private static final java.util.Map<String, Integer> energyCacheDemand = new java.util.HashMap<>();
    private static final long ENERGY_CACHE_TTL_MS = 500;

    private static void invalidateEnergyCache(MarketAPI market) {
        if (market == null) return;
        energyCacheTime.remove(market.getId());
        energyCacheSupply.remove(market.getId());
        energyCacheDemand.remove(market.getId());
    }

    /** Returns energy ratio (0.0 to 1.0) - fraction of demand met by supply. */
    public static float getEnergyRatio(MarketAPI market) {
        if (market == null) return 1f;
        long now = System.currentTimeMillis();
        String id = market.getId();
        Long cachedTime = energyCacheTime.get(id);
        if (cachedTime != null && now - cachedTime < ENERGY_CACHE_TTL_MS) {
            int supply = energyCacheSupply.getOrDefault(id, 0);
            int demand = energyCacheDemand.getOrDefault(id, 0);
            if (demand <= 0) return 1f;
            return Math.min(1f, (float) supply / (float) demand);
        }
        int supply = getTotalEnergySupply(market);
        int demand = getTotalEnergyDemand(market);
        energyCacheTime.put(id, now);
        energyCacheSupply.put(id, supply);
        energyCacheDemand.put(id, demand);
        if (demand <= 0) return 1f;
        return Math.min(1f, (float) supply / (float) demand);
    }

    /** Power availability multiplied by the active production boost. */
    public static float getProductionMultiplier(MarketAPI market) {
        return getEnergyRatio(market) * (1f + getBoostLevel(market) * getBoostProductionPercent() / 100f);
    }

    /** True if the given ID is any PowerGen tier. */
    public static boolean isPowerGenId(String id) {
        return id != null && id.startsWith(ID_PREFIX);
    }

    /** Returns the PowerGen industry on this market, if any. */
    public static Industry getPowerGenIndustry(MarketAPI market) {
        if (market == null) return null;
        for (Industry ind : market.getIndustries()) {
            if (ind != null && isPowerGenId(ind.getId())) {
                return ind;
            }
        }
        return null;
    }

    @Override
    public void unapply() {
        getUpkeep().unmodifyPercent(BOOST_UPKEEP_ID);
        super.unapply();
        if (market != null) {
            FoundationsNetwork.unapply(market);
        }
    }

    // -----------------------------------------------------------------------
    // BUILD RESTRICTIONS - No "one per colony" limit, build anywhere size 3+
    // -----------------------------------------------------------------------

    @Override
    public boolean isAvailableToBuild() {
        if (market == null) return false;
        return market.getSize() >= 3;
    }

    @Override
    public String getUnavailableReason() {
        return "Requires colony size 3+ to build PowerGen energy.";
    }

    @Override
    public boolean showWhenUnavailable() { return true; }

    // -----------------------------------------------------------------------
    // SPECIAL ITEMS
    // -----------------------------------------------------------------------

    @Override
    public boolean wantsToUseSpecialItem(SpecialItemData data) {
        if (this.special != null) return false;
        String id = data.getId();
        return "plasma_dynamo".equals(id)
                || "orbital_fusion_lamp".equals(id)
                || "fullerene_spool".equals(id)
                || "foundations_overload_core".equals(id);
    }

    public static String getInstalledItemBonusId(MarketAPI market) {
        if (market == null) return null;
        for (Industry ind : market.getIndustries()) {
            if (ind != null && isPowerGenId(ind.getId())
                    && ind.getSpecialItem() != null) {
                String sid = ind.getSpecialItem().getId();
                if ("plasma_dynamo".equals(sid) || "orbital_fusion_lamp".equals(sid)
                        || "fullerene_spool".equals(sid) || "foundations_overload_core".equals(sid)) {
                    return sid;
                }
            }
        }
        return null;
    }

    // -----------------------------------------------------------------------
    // TOOLTIP
    // -----------------------------------------------------------------------

    @Override
    protected void addRightAfterDescriptionSection(TooltipMakerAPI tooltip, IndustryTooltipMode mode) {
        Color hl = Misc.getHighlightColor();
        Color pos = Misc.getPositiveHighlightColor();

        boolean functional = isFunctional();
        int power = 0;
        if (market != null && functional) {
            power = computePower(this, market);
        }

        tooltip.addSpacer(10f);

        // Tier name line
        String industryId = getId() != null ? getId() : "";
        String tierName = getTierName(industryId);
        tooltip.addPara("%s", 0f, hl, tierName);

        // Installed special item line
        String itemBonus = getInstalledItemBonusId(market);
        if (itemBonus != null) {
            String itemName;
            String itemBonusText;
            if ("plasma_dynamo".equals(itemBonus)) {
                itemName = "Plasma Dynamo";
                itemBonusText = "+1";
            } else if ("orbital_fusion_lamp".equals(itemBonus)) {
                itemName = "Fusion Lamp";
                itemBonusText = "+1";
            } else if ("fullerene_spool".equals(itemBonus)) {
                itemName = "Fullerene Spool";
                itemBonusText = "+1";
            } else if ("foundations_overload_core".equals(itemBonus)) {
                itemName = "Overload Core";
                itemBonusText = "+2 power, +50% upkeep";
            } else {
                itemName = itemBonus;
                itemBonusText = "+1";
            }
            tooltip.addPara("%s installed: %s.", 0f, hl, itemName, itemBonusText);
        }

        // Grid supply line
        tooltip.addPara("Supplies %s units of energy to the colony grid.", 0f, hl, "" + power);
        tooltip.addPara("Total grid demand: %s units, scaled by colony size and settings.",
                0f, hl, "" + getTotalEnergyDemand(market));
        float ratio = getEnergyRatio(market);
        String ratioText = Math.round(ratio * 100f) + "%";
        Color ratioColor = ratio >= 1f ? pos : (ratio > 0f ? hl : Misc.getNegativeHighlightColor());
        tooltip.addPara("Energy grid: %s of demand met.", 0f, ratioColor, ratioText);
        int boost = getBoostLevel(market);
        if (boost > 0) {
            tooltip.addPara("PowerGen boost: level %s, +%s%% base production, +%s%% base upkeep.",
                    5f, hl, "" + boost, Misc.getWithDGS(boost * getBoostProductionPercent()),
                    Misc.getWithDGS(boost * getBoostUpkeepPercent()));
        }
        if (market != null && market.isPlayerOwned() && functional) {
            tooltip.addPara("Use industry options to manage the PowerGen boost.", 5f, Misc.getGrayColor());
        }
    }

    /** Returns the display name for a PowerGen tier ID. */
    private static String getTierName(String industryId) {
        if (ID_HEAVY.equals(industryId)) return "Heavy Generator";
        if (ID_MEDIUM.equals(industryId)) return "Medium Generator";
        return "Light Generator";
    }

    @Override
    public boolean canImprove() { return true; }

    @Override
    public void addImproveDesc(TooltipMakerAPI info, ImprovementDescriptionMode mode) {
        if (mode == ImprovementDescriptionMode.INDUSTRY_TOOLTIP) {
            info.addPara("Power output increased by %s.", 0f, Misc.getHighlightColor(), "1");
        } else {
            info.addPara("Increases power output by %s.", 0f, Misc.getHighlightColor(), "1");
        }
        info.addSpacer(10f);
        super.addImproveDesc(info, mode);
    }

    @Override
    protected void addAlphaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        CoreDescUtil.addCustom(tooltip, aiCoreId, "alpha_core", "Alpha",
                "Increases power output by %s.", "+2", mode);
    }

    @Override
    protected void addBetaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        CoreDescUtil.addUpkeepOnly(tooltip, aiCoreId, "Beta", mode);
    }

    @Override
    protected void addGammaCoreDescription(TooltipMakerAPI tooltip, AICoreDescriptionMode mode) {
        CoreDescUtil.addGamma(tooltip, aiCoreId, mode);
    }
}
