package data.scripts.api;

import com.fs.starfarer.api.campaign.econ.MarketAPI;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.util.FoundationsLog;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SUPPORT API - military ground/fleet support registry (vanilla stat pattern).
 * Single source of truth for "how much defense does this market's
 * Foundations network provide?" Other mods can register their own
 * support structures and query totals.
 *
 * <p>Usage from another mod (guard with isModEnabled):
 * <pre>
 * if (Global.getSettings().getModManager().isModEnabled("sector_foundations")) {
 *     // My bunker adds 2x ground defense, 1.5x fleet support when functional:
 *     FoundationsSupportAPI.register("my_bunker_industry", 2.0f, 1.5f);
 *     // Query:
 *     float gd = FoundationsSupportAPI.getGroundDefenseMult(market);
 * }
 * </pre>
 * Mults stack multiplicatively, vanilla style (like Stats.GROUND_DEFENSES_MOD).
 */
public class FoundationsSupportAPI {

    private static final Map<String, Float> GROUND_DEF = new HashMap<>();
    private static final Map<String, Float> FLEET_SUPPORT = new HashMap<>();

    static {
        // Built-in: Bastion chameleon field (5x/5x, halved on brownout by the industry itself)
        // Also ensure Registry knows this is a network member
        FoundationsRegistryAPI.register("foundations_bastion", 2, true);
        register("foundations_bastion", 5f, 5f);
    }

    /** Live Luna value for Bastion ground mult (default 5). */
    public static float getBastionGroundMult() {
        try {
            Double v = lunalib.lunaSettings.LunaSettings.getDouble(
                    SectorFoundationsPlugin.MOD_ID, "foundations_bastion_ground_mult");
            if (v != null) return Math.max(1f, v.floatValue());
        } catch (Exception e) {
            FoundationsLog.warnOnce("support.bastionGroundMult", "Failed to read Bastion ground mult setting; using default.", e);
        }
        return 5f;
    }

    /** Live Luna value for Bastion fleet mult (default 5). */
    public static float getBastionFleetMult() {
        try {
            Double v = lunalib.lunaSettings.LunaSettings.getDouble(
                    SectorFoundationsPlugin.MOD_ID, "foundations_bastion_fleet_mult");
            if (v != null) return Math.max(1f, v.floatValue());
        } catch (Exception e) {
            FoundationsLog.warnOnce("support.bastionFleetMult", "Failed to read Bastion fleet mult setting; using default.", e);
        }
        return 5f;
    }

    /** Register an industry as a support provider. Mults must be >= 1. */
    public static void register(String industryId, float groundDefenseMult, float fleetSupportMult) {
        if (industryId == null) return;
        if (groundDefenseMult < 1f) groundDefenseMult = 1f;
        if (fleetSupportMult < 1f) fleetSupportMult = 1f;
        GROUND_DEF.put(industryId, groundDefenseMult);
        FLEET_SUPPORT.put(industryId, fleetSupportMult);
    }

    /** Combined ground-defense mult from all functional registered industries (1 = none). */
    public static float getGroundDefenseMult(MarketAPI market) {
        float mult = 1f;
        if (market == null) return mult;
        try {
            for (com.fs.starfarer.api.campaign.econ.Industry ind : market.getIndustries()) {
                if (ind == null || !ind.isFunctional()) continue;
                Float m = GROUND_DEF.get(ind.getId());
                if ("foundations_bastion".equals(ind.getId())) m = getBastionGroundMult();
                if (m != null) mult *= m;
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("support.groundDefense", "Failed to compute ground defense mult.", e);
        }
        return mult;
    }

    /** Combined fleet-ground-support mult from all functional registered industries (1 = none). */
    public static float getFleetSupportMult(MarketAPI market) {
        float mult = 1f;
        if (market == null) return mult;
        try {
            for (com.fs.starfarer.api.campaign.econ.Industry ind : market.getIndustries()) {
                if (ind == null || !ind.isFunctional()) continue;
                Float m = FLEET_SUPPORT.get(ind.getId());
                if ("foundations_bastion".equals(ind.getId())) m = getBastionFleetMult();
                if (m != null) mult *= m;
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("support.fleetSupport", "Failed to compute fleet support mult.", e);
        }
        return mult;
    }

    /** Industry ids on this market currently contributing support. */
    public static List<String> getContributors(MarketAPI market) {
        List<String> out = new ArrayList<>();
        if (market == null) return out;
        try {
            for (com.fs.starfarer.api.campaign.econ.Industry ind : market.getIndustries()) {
                if (ind == null || !ind.isFunctional()) continue;
                if (GROUND_DEF.containsKey(ind.getId())) out.add(ind.getId());
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("support.contributors", "Failed to list support contributors.", e);
        }
        return out;
    }

    /** True while a Bastion chameleon field is active on this market. */
    public static boolean isChameleonActive(MarketAPI market) {
        if (market == null) return false;
        try {
            return market.getMemoryWithoutUpdate().getBoolean("$foundations_chameleon_active");
        } catch (Exception e) {
            FoundationsLog.warnOnce("support.chameleonActive", "Failed to check chameleon field state.", e);
            return false;
        }
    }

    /** True if the Bastion on this market has a drone/bastion core socketed. */
    public static boolean isBastionCoreInstalled(MarketAPI market) {
        if (market == null) return false;
        try {
            com.fs.starfarer.api.campaign.econ.Industry b = market.getIndustry("foundations_bastion");
            if (b == null || b.getSpecialItem() == null) return false;
            String sid = b.getSpecialItem().getId();
            return "drone_replicator".equals(sid) || "foundations_bastion_core".equals(sid);
        } catch (Exception e) {
            FoundationsLog.warnOnce("support.bastionCoreInstalled", "Failed to check Bastion core installation.", e);
            return false;
        }
    }
}
