package data.scripts.hullmods;

import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;

public class FoundationsQuantumPower extends BaseHullMod {

    // Base bonuses (applied at frigate scale = 1.0)
    public static float BASE_WEAPON_ROF_MULT = 2f;
    public static float BASE_MAX_SPEED_BOOST = 75f;
    public static float BASE_ACCELERATION_BOOST = 100f;
    public static float BASE_DECELERATION_BOOST = 75f;
    public static float BASE_FLUX_DISSIPATION_BOOST = 15f; // percent

    // Scaling factors by hull size (capital ships get reduced bonuses)
    private static float getScaleFactor(HullSize hullSize) {
        if (hullSize == HullSize.FRIGATE) return 1f;
        if (hullSize == HullSize.DESTROYER) return 0.75f;
        if (hullSize == HullSize.CRUISER) return 0.5f;
        return 0.25f; // default for CAPITAL and any other size
    }

    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        float scale = getScaleFactor(hullSize);
        // Quantum power: weapons shoot faster (size-scaled)
        float weaponRofMult = 1f + (BASE_WEAPON_ROF_MULT - 1f) * scale; // bonus multiplier: weapons faster, never slower
        stats.getEnergyRoFMult().modifyMult(id, weaponRofMult);
        stats.getBallisticRoFMult().modifyMult(id, weaponRofMult);
        stats.getMissileRoFMult().modifyMult(id, weaponRofMult);
        // Quantum power: engine more powerful (size-scaled)
        float maxSpeedBoost = BASE_MAX_SPEED_BOOST * scale;
        stats.getMaxSpeed().modifyFlat(id, maxSpeedBoost);
        stats.getAcceleration().modifyFlat(id, BASE_ACCELERATION_BOOST * scale);
        stats.getDeceleration().modifyFlat(id, BASE_DECELERATION_BOOST * scale);
        // Quantum power: improved flux dissipation (size-scaled, percent)
        stats.getFluxDissipation().modifyPercent(id, BASE_FLUX_DISSIPATION_BOOST * scale);
    }

    public String getDescriptionParam(int index, HullSize hullSize) {
        float scale = getScaleFactor(hullSize);
        float weaponRofMult = 1f + (BASE_WEAPON_ROF_MULT - 1f) * scale; // bonus multiplier: weapons faster, never slower
        // Quantum power: weapons shoot faster (size-scaled)
        if (index == 0) return "" + (int) ((weaponRofMult - 1f) * 100) + "%";
        if (index == 1) return "+" + (int) (BASE_MAX_SPEED_BOOST * scale) + " su/s";
        if (index == 2) return "+" + (int) (BASE_FLUX_DISSIPATION_BOOST * scale) + "% flux dissip.";
        if (index == 3) return "+" + BASE_MAX_SPEED_BOOST + " su/s (base)";
        return null;
    }
}