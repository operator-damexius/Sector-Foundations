package data.scripts.api;

import data.scripts.industries.PowerGen;
import data.scripts.util.FoundationsLog;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * REGISTRY API - Single source of truth for "what is a Foundations industry?"
 * Replaces hardcoded startsWith("foundations_") checks across 7 files.
 *
 * Why: Before: FoundationsNetwork.java counted only ids starting with foundations_ .
 *       To add a new industry you had to edit 3 files.
 * Now: Register once -> power, network, tooltip, pollution all auto-recognize it.
 *
 * Usage:
 *   // In SectorFoundationsPlugin.onApplicationLoad():
 *   FoundationsRegistryAPI.register( "my_addon_industry", 1, true); // 1 power, joins network
  *   FoundationsRegistryAPI.register("my_allied_industry", 1, false); // power only, not counted for network bonuses
 *
 *   // Check:
 *   if (FoundationsRegistryAPI.isFoundationsIndustry("foundations_forge")) -> true
 *   FoundationsRegistryAPI.getPowerCost("foundations_bastion") -> 2
 */
public class FoundationsRegistryAPI {

    private static final Set<String> FOUNDATIONS_IDS = new HashSet<>();
    private static final Map<String, Integer> POWER_COST = new HashMap<>();
    private static final Map<String, Boolean> NETWORK_MEMBER = new HashMap<>();

    static {
        // Built-ins: 9 industries + PowerGen tiers (Nexus doesn't need power)
        register("foundations_recycler", 1, true);
        register("foundations_purifier", 1, true);
        register("foundations_agrodome", 1, true);
        register("foundations_subspace_node", 1, true);
        register("foundations_catalytic_reactor", 1, true);
        register("foundations_forge", 1, true);
        register("foundations_bastion", 2, true); // fortress costs 2 power
        register(PowerGen.ID_LIGHT, 0, true); // generator, not consumer
        register(PowerGen.ID_MEDIUM, 0, true); // generator, not consumer
        register(PowerGen.ID_HEAVY, 0, true); // generator, not consumer
    }

    /** Register an industry as Foundations type */
    public static void register(String industryId, int powerCost, boolean isNetworkMember) {
        if (industryId == null) return;
        FOUNDATIONS_IDS.add(industryId);
        POWER_COST.put(industryId, powerCost);
        NETWORK_MEMBER.put(industryId, isNetworkMember);
        // Also register to old Network sets for backward compat
        try { data.scripts.campaign.FoundationsNetwork.registerNetworkIndustry(industryId); } catch (Exception e) {
            FoundationsLog.warnOnce("registry.networkRegister", "Failed to register network industry " + industryId + ".", e);
        }
    }

    public static boolean isFoundationsIndustry(String id) {
        if (id == null) return false;
        return FOUNDATIONS_IDS.contains(id) || id.startsWith("foundations_");
    }

    public static int getPowerCost(String id) {
        Integer v = POWER_COST.get(id);
        return v == null ? 1 : v; // default 1 power
    }

    public static boolean isNetworkMember(String id) {
        Boolean v = NETWORK_MEMBER.get(id);
        if (v != null) return v;
        return isFoundationsIndustry(id);
    }

    public static Set<String> getAll() { return new HashSet<>(FOUNDATIONS_IDS); }
}
