package data.scripts.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.util.LunaCache;

public class FoundationsNetwork {

    public static final String MOD_ID = "foundations_network";
    public static final String MEM_KEY = "$foundations_network_applied";

    // API: other mods can register their industries to join the network
    private static final java.util.Set<String> REGISTERED = new java.util.HashSet<>();

    /** API - Call this to make your industry count for Foundations network bonus */
    public static void registerNetworkIndustry(String industryId) {
        if (industryId != null) REGISTERED.add(industryId);
    }
    public static java.util.Set<String> getRegistered() { return new java.util.HashSet<>(REGISTERED); }

    public static boolean isFoundationsIndustry(String id) {
        if (id == null) return false;
        // Use Registry API as source of truth (fallback to startsWith for legacy)
        try { return data.scripts.api.FoundationsRegistryAPI.isNetworkMember(id); } catch (Exception e) {}
        return REGISTERED.contains(id);
    }

    public static int getCount(MarketAPI market) {
        if (market == null) return 0;
        int count = 0;
        for (Industry ind : market.getIndustries()) {
            if (ind.getId() != null && isFoundationsIndustry(ind.getId()) && ind.isFunctional()) {
                count++;
            }
        }
        return count;
    }

    /** Empire-wide count: all functional Foundations industries across all player-owned markets. */
    public static int getCountEmpireWide() {
        if (Global.getSector() == null || Global.getSector().getEconomy() == null) return 0;
        int count = 0;
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (market == null || !market.isPlayerOwned()) continue;
            for (Industry ind : market.getIndustries()) {
                if (ind.getId() != null && isFoundationsIndustry(ind.getId()) && ind.isFunctional()) {
                    count++;
                }
            }
        }
        return count;
    }

    public static void apply(MarketAPI market) {
        if (market == null) return;
        // Luna toggle via cache
        Boolean enabled = LunaCache.getBoolean(SectorFoundationsPlugin.MOD_ID, "foundations_network_enabled");
        if (enabled != null && !enabled) {
            market.getAccessibilityMod().unmodifyFlat(MOD_ID);
            market.getStability().unmodifyFlat(MOD_ID);
            market.getIncomeMult().unmodifyPercent(MOD_ID);
            return;
        }
        // Empire-wide count: bonus based on total linked Foundations industries across player's empire
        int count = getCountEmpireWide();
        // Clean previous
        market.getAccessibilityMod().unmodifyFlat(MOD_ID);
        market.getStability().unmodifyFlat(MOD_ID);
        market.getIncomeMult().unmodifyPercent(MOD_ID);

        // Formulas live in FoundationsEconomyAPI (single source - do not duplicate here)
        float accessBonus = data.scripts.api.FoundationsEconomyAPI.getAccessBonusForCount(count);
        float incomeBonus = data.scripts.api.FoundationsEconomyAPI.getIncomeBonusPercentForCount(count);
        float stabilityBonus = data.scripts.api.FoundationsEconomyAPI.getStabilityBonusForCount(count);

        if (count >= data.scripts.api.FoundationsEconomyAPI.ACCESS_MIN) {
            market.getAccessibilityMod().modifyFlat(MOD_ID, accessBonus, "Foundations network - " + count + " linked facilities");

            // +5% income per extra beyond 2 (3->5%, 5->15%)
            if (count >= data.scripts.api.FoundationsEconomyAPI.INCOME_MIN) {
                market.getIncomeMult().modifyPercent(MOD_ID, incomeBonus, "Foundations network efficiency");
            }
            // +1 stability at 3+, +2 at 5
            if (stabilityBonus > 0) {
                market.getStability().modifyFlat(MOD_ID, stabilityBonus, "Foundations network stability");
            }
            market.getMemoryWithoutUpdate().set(MEM_KEY, true);
        } else {
            market.getMemoryWithoutUpdate().unset(MEM_KEY);
        }
        // Event API: fire network transitions
        try { data.scripts.api.FoundationsEventAPI.checkNetworkTransition(market); } catch (Exception ignored) {}
    }

    public static void unapply(MarketAPI market) {
        if (market == null) return;
        // Only unapply if no foundations industries remain functional empire-wide
        int count = getCountEmpireWide();
        if (count <= 1) {
            market.getAccessibilityMod().unmodifyFlat(MOD_ID);
            market.getStability().unmodifyFlat(MOD_ID);
            market.getIncomeMult().unmodifyPercent(MOD_ID);
            market.getMemoryWithoutUpdate().unset(MEM_KEY);
        } else {
            // Re-apply with reduced count
            apply(market);
        }
    }
}
