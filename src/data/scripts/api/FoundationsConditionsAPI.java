package data.scripts.api;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.ids.Conditions;
import data.scripts.util.FoundationsLog;
import java.util.HashSet;
import java.util.Set;

/**
 * CONDITIONS API - planet-condition registry (pollution refcount + alien life).
 * Single source of truth for "should this market have pollution?".
 * Replaces per-industry POLLUTION_FLAG + isAnyOtherPolluterActive() copies:
 * sources are refcounted, so any number of polluters (including other mods')
 * coexist without stepping on each other.
 *
 * <p>Usage from another mod (guard with isModEnabled):
 * <pre>
 * if (Global.getSettings().getModManager().isModEnabled("sector_foundations")) {
 *     FoundationsConditionsAPI.registerPolluter("my_smoky_industry");
 *     // in apply():   FoundationsConditionsAPI.refreshPollutionSource(market, "my_smoky_industry", isFunctional());
 *     // in unapply(): FoundationsConditionsAPI.clearPollutionSource(market, "my_smoky_industry");
 * }
 * </pre>
 */
public class FoundationsConditionsAPI {

    public static final String MOD_ID = "sector_foundations";
    public static final String SETTING_POLLUTION = "foundations_pollution";
    public static final String SETTING_ALIEN_LIFE = "foundations_enable_alien_life";
    /** Vanilla installs the Hypershunt Tap special item in the population industry. */
    public static final String PORTAL_ITEM_ID = "coronal_portal";
    @Deprecated public static final String PORTAL_INDUSTRY_ID = PORTAL_ITEM_ID;
    private static final String SOURCES_KEY = "$foundations_pollution_sources";
    private static final String ALIEN_FLAG = "$foundations_alien_life_applied";

    private static final Set<String> POLLUTERS = new HashSet<>();

    static {
        registerPolluter("foundations_recycler");
        registerPolluter("foundations_catalytic_reactor");
        registerPolluter("foundations_purifier");
        registerPolluter("foundations_forge");
    }

    /** Register an industry id as a pollution source type. */
    public static void registerPolluter(String industryId) {
        if (industryId != null) POLLUTERS.add(industryId);
    }

    public static boolean isPolluter(String industryId) {
        return industryId != null && POLLUTERS.contains(industryId);
    }

    /** Luna toggle (default true when LunaLib absent or setting null). */
    public static boolean isPollutionEnabled() {
        try {
            if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
                Boolean s = lunalib.lunaSettings.LunaSettings.getBoolean(MOD_ID, SETTING_POLLUTION);
                if (s != null) return s;
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.pollutionSetting", "Failed to read pollution setting; defaulting to enabled.", e);
        }
        return true;
    }

    public static boolean isAlienLifeEnabled() {
        try {
            if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
                Boolean s = lunalib.lunaSettings.LunaSettings.getBoolean(MOD_ID, SETTING_ALIEN_LIFE);
                if (s != null) return s;
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.alienLifeSetting", "Failed to read alien life setting; defaulting to enabled.", e);
        }
        return true;
    }

    public static boolean isHabitable(MarketAPI market) {
        if (market == null) return false;
        try {
            return market.hasCondition(Conditions.HABITABLE);
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.isHabitable", "Failed to check habitable condition.", e);
            return false;
        }
    }

    /** True when a Hypershunt Tap is installed in the colony's population industry. */
    public static boolean hasCoronalPortal(MarketAPI market) {
        if (market == null) return false;
        try {
            com.fs.starfarer.api.campaign.econ.Industry population = market.getIndustry("population");
            if (population == null) return false;
            com.fs.starfarer.api.campaign.SpecialItemData data = population.getSpecialItem();
            return data != null && PORTAL_ITEM_ID.equals(data.getId());
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.hasCoronalPortal", "Failed to check for Coronal Portal.", e);
            return false;
        }
    }

    /** True while a functional Coronal Portal shunts exhaust (no pollution). */
    public static boolean isShunted(MarketAPI market) {
        return hasCoronalPortal(market);
    }

    @SuppressWarnings("unchecked")
    private static Set<String> getSources(MarketAPI market) {
        try {
            Object o = market.getMemoryWithoutUpdate().get(SOURCES_KEY);
            if (o instanceof Set) return (Set<String>) o;
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.getSources", "Failed to read pollution sources from market memory.", e);
        }
        return new HashSet<>();
    }

    private static void setSources(MarketAPI market, Set<String> sources) {
        try {
            market.getMemoryWithoutUpdate().set(SOURCES_KEY, sources);
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.setSources", "Failed to write pollution sources to market memory.", e);
        }
    }

    /**
     * Call from apply(): marks this source active/inactive, then adds or
     * removes the pollution condition as the refcount dictates.
     */
    public static void refreshPollutionSource(MarketAPI market, String sourceId, boolean active) {
        if (market == null || sourceId == null) return;
        Set<String> sources = new HashSet<>(getSources(market));
        if (active) sources.add(sourceId);
        else sources.remove(sourceId);
        setSources(market, sources);
        refreshPollutionCondition(market);
    }

    /** Call from unapply(): drops this source, then refreshes the condition. */
    public static void clearPollutionSource(MarketAPI market, String sourceId) {
        if (market == null || sourceId == null) return;
        Set<String> sources = new HashSet<>(getSources(market));
        sources.remove(sourceId);
        setSources(market, sources);
        refreshPollutionCondition(market);
    }

    /** Live source ids still active on this market (copy). */
    public static Set<String> getPollutionSources(MarketAPI market) {
        if (market == null) return new HashSet<>();
        return new HashSet<>(getSources(market));
    }

    /** True if any registered polluter is currently functional and unshunted. */
    public static boolean hasActivePolluters(MarketAPI market) {
        if (market == null) return false;
        try {
            for (com.fs.starfarer.api.campaign.econ.Industry ind : market.getIndustries()) {
                if (ind == null || !ind.isFunctional()) continue;
                if (isPolluter(ind.getId()) && !getSources(market).isEmpty()) return true;
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.hasActivePolluters", "Failed to scan industries for active polluters.", e);
        }
        return !getSources(market).isEmpty();
    }

    private static void refreshPollutionCondition(MarketAPI market) {
        if (market == null) return;
        try {
            boolean shouldPollute = isPollutionEnabled() && isHabitable(market)
                    && !isShunted(market) && !getSources(market).isEmpty();
            if (shouldPollute) {
                if (!market.hasCondition(Conditions.POLLUTION)) market.addCondition(Conditions.POLLUTION);
            } else if (getSources(market).isEmpty() && market.hasCondition(Conditions.POLLUTION)) {
                // Only remove when WE have no sources left (never touch foreign pollution)
                market.removeCondition(Conditions.POLLUTION);
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.refreshPollution", "Failed to refresh pollution condition.", e);
        }
    }

    // ---- Alien life ----

    public static boolean hasAlienLife(MarketAPI market) {
        if (market == null) return false;
        try {
            return market.hasCondition(data.scripts.campaign.conditions.AlienLife.CONDITION_ID);
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.hasAlienLife", "Failed to check alien life condition.", e);
            return false;
        }
    }

    /** Seed alien life (Agrodome calls this when functional + enabled). */
    public static void seedAlienLife(MarketAPI market) {
        if (market == null) return;
        try {
            if (!market.hasCondition(data.scripts.campaign.conditions.AlienLife.CONDITION_ID)) {
                market.addCondition(data.scripts.campaign.conditions.AlienLife.CONDITION_ID);
            }
            market.getMemoryWithoutUpdate().set(ALIEN_FLAG, true);
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.seedAlienLife", "Failed to seed alien life condition.", e);
        }
    }

    /** Remove alien life previously seeded through this API. */
    public static void removeAlienLife(MarketAPI market) {
        if (market == null) return;
        try {
            if (market.getMemoryWithoutUpdate().getBoolean(ALIEN_FLAG)) {
                if (market.hasCondition(data.scripts.campaign.conditions.AlienLife.CONDITION_ID)) {
                    market.removeCondition(data.scripts.campaign.conditions.AlienLife.CONDITION_ID);
                }
                market.getMemoryWithoutUpdate().unset(ALIEN_FLAG);
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("conditions.removeAlienLife", "Failed to remove alien life condition.", e);
        }
    }
}
