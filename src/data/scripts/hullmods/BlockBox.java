package data.scripts.hullmods;

import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipVariantAPI;

public class BlockBox extends BaseHullMod {

    // Base bonuses (applied at frigate scale = 1.0)
    public static float BASE_WEAPON_ROF_MULT = 2f;
    public static float BASE_MAX_SPEED_BOOST = 75f;
    public static float BASE_ACCELERATION_BOOST = 100f;
    public static float BASE_DECELERATION_BOOST = 75f;
    public static float BASE_FLUX_DISSIPATION_BOOST = 15f; // percent
    public static float BASE_PROJECTILE_SPEED_BOOST = 25f; // percent
    public static float BASE_RECOIL_REDUCTION = 25f; // percent
    public static float BASE_AUTOFIRE_ACCURACY_BOOST = 35f; // percent

    // Scaling factors by hull size (capital ships get reduced bonuses)
    static float getScaleFactor(HullSize hullSize) {
        if (hullSize == HullSize.FRIGATE) return 1f;
        if (hullSize == HullSize.DESTROYER) return 0.75f;
        if (hullSize == HullSize.CRUISER) return 0.5f;
        return 0.25f; // default for CAPITAL and any other size
    }

    @Override
    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        ShipVariantAPI variant = stats.getVariant();
        if (variant != null && variant.getHullSpec() != null
                && ("foundations_herald".equals(variant.getHullSpec().getHullId())
                || "foundations_herald".equals(variant.getHullSpec().getBaseHullId()))
                && variant.hasHullMod("foundations_hybrid_rangefinder")) {
            return;
        }
        applyBonuses(hullSize, stats, id);
    }

    public static void applyBonuses(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        float scale = getScaleFactor(hullSize);
        // Block Box: weapons shoot faster (size-scaled)
        float weaponRofMult = 1f + (BASE_WEAPON_ROF_MULT - 1f) * scale; // bonus multiplier: weapons faster, never slower
        stats.getEnergyRoFMult().modifyMult(id, weaponRofMult);
        stats.getBallisticRoFMult().modifyMult(id, weaponRofMult);
        stats.getMissileRoFMult().modifyMult(id, weaponRofMult);

        float accuracyScale = BASE_RECOIL_REDUCTION * scale / 100f;
        float recoilMult = 1f - accuracyScale;
        stats.getProjectileSpeedMult().modifyPercent(id, BASE_PROJECTILE_SPEED_BOOST * scale);
        stats.getMaxRecoilMult().modifyMult(id, recoilMult);
        stats.getRecoilPerShotMult().modifyMult(id, recoilMult);
        stats.getRecoilDecayMult().modifyMult(id, 1f + accuracyScale);
        stats.getAutofireAimAccuracy().modifyPercent(id, BASE_AUTOFIRE_ACCURACY_BOOST * scale);

        // Block Box: engine more powerful (size-scaled)
        float maxSpeedBoost = BASE_MAX_SPEED_BOOST * scale;
        stats.getMaxSpeed().modifyFlat(id, maxSpeedBoost);
        stats.getAcceleration().modifyFlat(id, BASE_ACCELERATION_BOOST * scale);
        stats.getDeceleration().modifyFlat(id, BASE_DECELERATION_BOOST * scale);
        // Block Box: improved flux dissipation (size-scaled, percent)
        stats.getFluxDissipation().modifyPercent(id, BASE_FLUX_DISSIPATION_BOOST * scale);
    }

    @Override
    public String getDescriptionParam(int index, HullSize hullSize) {
        float scale = getScaleFactor(hullSize);
        float weaponRofMult = 1f + (BASE_WEAPON_ROF_MULT - 1f) * scale; // bonus multiplier: weapons faster, never slower
        if (index == 0) return "" + (int) ((weaponRofMult - 1f) * 100) + "%";
        if (index == 1) return "" + (int) (BASE_PROJECTILE_SPEED_BOOST * scale) + "%";
        if (index == 2) return "" + (int) (BASE_RECOIL_REDUCTION * scale) + "%";
        if (index == 3) return "" + (int) (BASE_AUTOFIRE_ACCURACY_BOOST * scale) + "%";
        if (index == 4) return "" + (int) (BASE_MAX_SPEED_BOOST * scale) + " su/s";
        if (index == 5) return "" + (int) (BASE_FLUX_DISSIPATION_BOOST * scale) + "%";
        return null;
    }
}