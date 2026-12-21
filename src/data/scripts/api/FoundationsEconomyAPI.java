package data.scripts.api;

import com.fs.starfarer.api.campaign.econ.MarketAPI;
import data.scripts.campaign.FoundationsNetwork;
import data.scripts.util.FoundationsLog;
import data.scripts.util.LunaCache;

/**
 * ECONOMY API - read-only colony economy queries + network bonus formulas.
 * Single source of truth for the Foundations network numbers: both the
 * in-game applier ({@link FoundationsNetwork}) and other mods use these.
 *
 * <p>Thresholds: 2+ linked = access, 3+ = income + 1 stability, 5+ = 2 stability.
 *
 * <p>Usage from another mod (guard with isModEnabled):
 * <pre>
 * if (Global.getSettings().getModManager().isModEnabled("sector_foundations")) {
 *     int n = FoundationsEconomyAPI.getLinkedCount(market);
 *     float incomePct = FoundationsEconomyAPI.getIncomeBonusPercent(market);
 * }
 * </pre>
 */
public class FoundationsEconomyAPI {

    public static final int ACCESS_MIN = 2;
    public static final int INCOME_MIN = 3;
    public static final int STABILITY_ONE = 3;
    public static final int STABILITY_TWO = 5;
    public static final float INCOME_PERCENT_PER_EXTRA = 5f;
    public static final float DEFAULT_ACCESS_PER_EXTRA = 0.02f;

    /** Luna-tunable access increment per linked facility beyond the first. */
    public static float getAccessPerExtra() {
        try {
            Float val = LunaCache.getFloat(data.scripts.SectorFoundationsPlugin.MOD_ID, "foundations_network_access");
            if (val != null) return val;
        } catch (Exception e) {
            FoundationsLog.warnOnce("economy.accessPerExtra", "Failed to read network access setting; using default.", e);
        }
        return DEFAULT_ACCESS_PER_EXTRA;
    }

    /** Functional linked-facility count on this market. */
    public static int getLinkedCount(MarketAPI market) {
        try {
            return FoundationsNetwork.getCount(market);
        } catch (Exception e) {
            FoundationsLog.warnOnce("economy.linkedCount", "Failed to count linked facilities.", e);
            return 0;
        }
    }

    /** True while the network bonus is active (2+ linked). */
    public static boolean isNetworkActive(MarketAPI market) {
        return getLinkedCount(market) >= ACCESS_MIN;
    }

    // ---- Pure formulas (count in, bonus out) ----

    public static float getAccessBonusForCount(int count) {
        if (count < ACCESS_MIN) return 0f;
        return (count - 1) * getAccessPerExtra();
    }

    /** Income bonus in percent (5% per extra beyond 2). */
    public static float getIncomeBonusPercentForCount(int count) {
        if (count < INCOME_MIN) return 0f;
        return (count - 2) * INCOME_PERCENT_PER_EXTRA;
    }

    public static float getStabilityBonusForCount(int count) {
        if (count >= STABILITY_TWO) return 2f;
        if (count >= STABILITY_ONE) return 1f;
        return 0f;
    }

    // ---- Market conveniences ----

    public static float getAccessBonus(MarketAPI market) {
        return getAccessBonusForCount(getLinkedCount(market));
    }

    public static float getIncomeBonusPercent(MarketAPI market) {
        return getIncomeBonusPercentForCount(getLinkedCount(market));
    }

    public static float getStabilityBonus(MarketAPI market) {
        return getStabilityBonusForCount(getLinkedCount(market));
    }

    /** Base monthly income from a Subspace Transaction Node on this market (before caps/AI cores). */
    public static float getNodeIncome(MarketAPI market) {
        if (market == null) return 0f;
        try {
            com.fs.starfarer.api.campaign.econ.Industry node = market.getIndustry("foundations_subspace_node");
            if (node == null || !node.isFunctional()) return 0f;
            float base = 20000f;
            try {
                Float s = lunalib.lunaSettings.LunaSettings.getFloat(
                        data.scripts.SectorFoundationsPlugin.MOD_ID, "foundations_subspace_income");
                if (s != null) base = s;
            } catch (Exception e) {
                FoundationsLog.warnOnce("economy.nodeIncomeSetting", "Failed to read subspace income setting; using default.", e);
            }
            return base * (market.getSize() / 2f);
        } catch (Exception e) {
            FoundationsLog.warnOnce("economy.nodeIncome", "Failed to compute subspace node income.", e);
            return 0f;
        }
    }

    /** Total industry upkeep on this market (modified values summed). */
    public static float getColonyUpkeepTotal(MarketAPI market) {
        float total = 0f;
        if (market == null) return total;
        try {
            for (com.fs.starfarer.api.campaign.econ.Industry ind : market.getIndustries()) {
                if (ind == null) continue;
                try {
                    total += ind.getUpkeep().getModifiedValue();
                } catch (Exception e) {
                    FoundationsLog.warnOnce("economy.upkeepIndustry", "Failed to read industry upkeep.", e);
                }
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("economy.upkeepTotal", "Failed to total colony upkeep.", e);
        }
        return total;
    }

    /** Power balance (supplied - demanded) across the Foundations energy grid. */
    public static int getPowerBalance(MarketAPI market) {
        if (market == null) return 0;
        int supply = data.scripts.industries.PowerGen.getTotalEnergySupply(market);
        int demand = data.scripts.industries.PowerGen.getTotalEnergyDemand(market);
        return supply - demand;
    }
}
