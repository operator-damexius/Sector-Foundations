package data.scripts.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.util.FoundationsLog;
import data.scripts.util.LunaCache;

public class FoundationsNetwork {

    public static final String MOD_ID = "foundations_network";
    public static final String MEM_KEY = "$foundations_network_applied";

    // API: other mods can register their industries to join the network
    private static final java.util.Set<String> REGISTERED = new java.util.HashSet<>();

    /** Cached empire-wide count, invalidated on each apply/unapply cycle. */
    private static Integer cachedEmpireCount = null;
    private static long cacheTime = 0L;
    private static final long CACHE_TTL_MS = 500;

    /** Per-tick guard: prevents redundant full-market recalculations within one economy tick. */
    private static long lastApplyTick = -1L;

    /** Invalidates the empire-wide count cache. Call when industries change. */
    public static void invalidateEmpireCache() {
        cachedEmpireCount = null;
        cacheTime = 0L;
    }

    /** Returns true if a full recalculation should run this tick (once per tick max). */
    private static boolean shouldApplyThisTick() {
        long now = System.currentTimeMillis();
        if (now - lastApplyTick < CACHE_TTL_MS) return false;
        lastApplyTick = now;
        return true;
    }

    /** API - Call this to make your industry count for Foundations network bonus */
    public static void registerNetworkIndustry(String industryId) {
        if (industryId != null) REGISTERED.add(industryId);
    }
    public static java.util.Set<String> getRegistered() { return new java.util.HashSet<>(REGISTERED); }

    public static boolean isFoundationsIndustry(String id) {
        if (id == null) return false;
        // Use Registry API as source of truth (fallback to startsWith for legacy)
        try { return data.scripts.api.FoundationsRegistryAPI.isNetworkMember(id); } catch (Exception e) {
            FoundationsLog.warnOnce("network.isMember", "Registry lookup failed for industry " + id + "; falling back to local set.", e);
        }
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
        long now = System.currentTimeMillis();
        if (cachedEmpireCount != null && now - cacheTime < CACHE_TTL_MS) return cachedEmpireCount;
        int count = 0;
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (market == null || !market.isPlayerOwned()) continue;
            for (Industry ind : market.getIndustries()) {
                if (ind.getId() != null && isFoundationsIndustry(ind.getId()) && ind.isFunctional()) {
                    count++;
                }
            }
        }
        cachedEmpireCount = count;
        cacheTime = now;
        return count;
    }

    public static void apply(MarketAPI market) {
        if (market == null) return;
        applyToAllMarkets();
    }

    /** Re-applies network bonuses to every player-owned market based on the current empire-wide count. */
    public static void applyToAllMarkets() {
        if (Global.getSector() == null || Global.getSector().getEconomy() == null) return;
        if (!shouldApplyThisTick()) return;
        invalidateEmpireCache();
        // Luna toggle via cache
        Boolean enabled = LunaCache.getBoolean(SectorFoundationsPlugin.MOD_ID, "foundations_network_enabled");
        // Empire-wide count: bonus based on total linked Foundations industries across player's empire
        int count = getCountEmpireWide();
        // Formulas live in FoundationsEconomyAPI (single source - do not duplicate here)
        float accessBonus = data.scripts.api.FoundationsEconomyAPI.getAccessBonusForCount(count);
        float incomeBonus = data.scripts.api.FoundationsEconomyAPI.getIncomeBonusPercentForCount(count);
        float stabilityBonus = data.scripts.api.FoundationsEconomyAPI.getStabilityBonusForCount(count);

        for (MarketAPI m : Global.getSector().getEconomy().getMarketsCopy()) {
            if (m == null || !m.isPlayerOwned()) continue;
            if (enabled != null && !enabled) {
                m.getAccessibilityMod().unmodifyFlat(MOD_ID);
                m.getStability().unmodifyFlat(MOD_ID);
                m.getIncomeMult().unmodifyPercent(MOD_ID);
                m.getMemoryWithoutUpdate().unset(MEM_KEY);
                continue;
            }
            // Clean previous
            m.getAccessibilityMod().unmodifyFlat(MOD_ID);
            m.getStability().unmodifyFlat(MOD_ID);
            m.getIncomeMult().unmodifyPercent(MOD_ID);

            if (count >= data.scripts.api.FoundationsEconomyAPI.ACCESS_MIN) {
                m.getAccessibilityMod().modifyFlat(MOD_ID, accessBonus, "Foundations network - " + count + " linked facilities");

                // +5% income per extra beyond 2 (3->5%, 5->15%)
                if (count >= data.scripts.api.FoundationsEconomyAPI.INCOME_MIN) {
                    m.getIncomeMult().modifyPercent(MOD_ID, incomeBonus, "Foundations network efficiency");
                }
                // +1 stability at 3+, +2 at 5
                if (stabilityBonus > 0) {
                    m.getStability().modifyFlat(MOD_ID, stabilityBonus, "Foundations network stability");
                }
                m.getMemoryWithoutUpdate().set(MEM_KEY, true);
            } else {
                m.getMemoryWithoutUpdate().unset(MEM_KEY);
            }
            // Event API: fire network transitions
            try { data.scripts.api.FoundationsEventAPI.checkNetworkTransition(m); } catch (Exception e) {
                FoundationsLog.warnOnce("network.transitionCheck", "Failed to check network transition.", e);
            }
        }
    }

    public static void unapply(MarketAPI market) {
        if (market == null) return;
        // Only unapply if no foundations industries remain functional empire-wide
        int count = getCountEmpireWide();
        if (count <= 1) {
            for (MarketAPI m : Global.getSector().getEconomy().getMarketsCopy()) {
                if (m == null || !m.isPlayerOwned()) continue;
                m.getAccessibilityMod().unmodifyFlat(MOD_ID);
                m.getStability().unmodifyFlat(MOD_ID);
                m.getIncomeMult().unmodifyPercent(MOD_ID);
                m.getMemoryWithoutUpdate().unset(MEM_KEY);
            }
        } else {
            // Re-apply with reduced count to all markets
            applyToAllMarkets();
        }
    }
}
