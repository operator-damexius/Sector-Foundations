package data.scripts.hullmods;

import com.fs.starfarer.api.combat.BaseHullMod;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ShipAPI.HullSize;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.combat.listeners.WeaponBaseRangeModifier;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class HybridRangefinder extends BaseHullMod {

    private static final String HERALD_HULL_ID = "foundations_herald";
    private static final float RANGE_BONUS = 1000f;
    private static final float PERFORMANCE_BONUS = 50f;
    private static final float PROFILE_RANGE_BONUS = 500f;
    private static final String BLOCK_BOX_ID = "foundations_quantum_power";

    public enum Profile {
        RANGE("Range", "foundations_computer_range"),
        FIREPOWER("Firepower", "foundations_computer_firepower"),
        MOBILITY("Mobility", "foundations_computer_mobility");

        public final String label;
        public final String tag;
        Profile(String label, String tag) {
            this.label = label;
            this.tag = tag;
        }
    }

    public static Profile getProfile(ShipVariantAPI variant) {
        if (variant != null) {
            for (Profile profile : Profile.values()) {
                if (variant.hasTag(profile.tag)) return profile;
            }
        }
        return Profile.RANGE;
    }

    public static void setProfile(ShipVariantAPI variant, Profile selected) {
        if (variant == null || selected == null) throw new IllegalArgumentException("A ship variant and profile are required.");
        for (Profile profile : Profile.values()) variant.removeTag(profile.tag);
        variant.addTag(selected.tag);
    }

    @Override
    public void applyEffectsBeforeShipCreation(HullSize hullSize, MutableShipStatsAPI stats, String id) {
        BlockBox.applyBonuses(hullSize, stats, BLOCK_BOX_ID);
        stats.getProjectileSpeedMult().modifyPercent(id, PERFORMANCE_BONUS);
        stats.getMissileMaxSpeedBonus().modifyPercent(id, PERFORMANCE_BONUS);
        stats.getMissileAccelerationBonus().modifyPercent(id, PERFORMANCE_BONUS);
        stats.getWeaponTurnRateBonus().modifyPercent(id, PERFORMANCE_BONUS);
        stats.getAutofireAimAccuracy().modifyFlat(id, PERFORMANCE_BONUS / 100f);
        String profileId = id + "_profile";
        Profile profile = getProfile(stats.getVariant());
        if (profile == Profile.FIREPOWER) {
            stats.getEnergyRoFMult().modifyMult(profileId, 1.5f);
            stats.getBallisticRoFMult().modifyMult(profileId, 1.5f);
            stats.getMissileRoFMult().modifyMult(profileId, 1.5f);
        } else {
            stats.getEnergyRoFMult().unmodifyMult(profileId);
            stats.getBallisticRoFMult().unmodifyMult(profileId);
            stats.getMissileRoFMult().unmodifyMult(profileId);
        }
        if (profile == Profile.MOBILITY) {
            stats.getMaxSpeed().modifyFlat(profileId, 50f);
            stats.getAcceleration().modifyPercent(profileId, 50f);
            stats.getDeceleration().modifyPercent(profileId, 50f);
        } else {
            stats.getMaxSpeed().unmodifyFlat(profileId);
            stats.getAcceleration().unmodifyPercent(profileId);
            stats.getDeceleration().unmodifyPercent(profileId);
        }
    }

    @Override
    public void applyEffectsAfterShipCreation(ShipAPI ship, String id) {
        if (isApplicableToShip(ship) && !ship.hasListenerOfClass(RangeModifier.class)) {
            ship.addListener(new RangeModifier());
        }
    }

    @Override
    public boolean isApplicableToShip(ShipAPI ship) {
        return ship != null && ship.getHullSpec() != null
                && (HERALD_HULL_ID.equals(ship.getHullSpec().getHullId())
                || HERALD_HULL_ID.equals(ship.getHullSpec().getBaseHullId()));
    }

    @Override
    public String getUnapplicableReason(ShipAPI ship) {
        return isApplicableToShip(ship) ? null : "Only available on the Herald";
    }

    @Override
    public boolean shouldAddDescriptionToTooltip(HullSize hullSize, ShipAPI ship, boolean isForModSpec) {
        return false;
    }

    @Override
    public void addPostDescriptionSection(TooltipMakerAPI tooltip, HullSize hullSize,
                                          ShipAPI ship, float width, boolean isForModSpec) {
        Profile profile = getProfile(ship != null ? ship.getVariant() : null);
        String range = "+" + (int) (RANGE_BONUS + (profile == Profile.RANGE ? PROFILE_RANGE_BONUS : 0f));
        String bonus = "+" + (int) PERFORMANCE_BONUS + "%";
        float opad = 10f;
        tooltip.addPara("Enhances the Herald's targeting systems, extending weapon base range and improving projectile performance and targeting.",
                opad, Misc.getHighlightColor(), "base range", "projectile performance", "targeting");
        tooltip.addPara("Applies to all weapons, including point-defense weapons and missiles, with no range cap.", opad);

        tooltip.addSectionHeading("Weapon range", Alignment.MID, opad);
        tooltip.addPara("Increases the base range of weapons of all sizes.", opad);
        float labelWidth = 120f;
        float columnWidth = (int) ((width - labelWidth - 12f) / 3f);
        tooltip.beginTable(Misc.getBasePlayerColor(), Misc.getDarkPlayerColor(), Misc.getBrightPlayerColor(),
                20f, true, true, new Object[] {
                    "Weapon", labelWidth, "Small", columnWidth, "Medium", columnWidth, "Large", columnWidth
                });
        tooltip.addRow(Alignment.MID, Misc.getHighlightColor(), "All types",
                Alignment.MID, Misc.getHighlightColor(), range,
                Alignment.MID, Misc.getHighlightColor(), range,
                Alignment.MID, Misc.getHighlightColor(), range);
        tooltip.addTable("", 0, opad);

        tooltip.addSectionHeading("Performance and targeting", Alignment.MID, opad + 7f);
        tooltip.beginTable(Misc.getBasePlayerColor(), Misc.getDarkPlayerColor(), Misc.getBrightPlayerColor(),
                20f, true, true, new Object[] {"Effect", width - 112f, "Bonus", 100f});
        tooltip.addRow(Alignment.MID, Misc.getTextColor(), "Projectile speed",
                Alignment.MID, Misc.getHighlightColor(), bonus);
        tooltip.addRow(Alignment.MID, Misc.getTextColor(), "Missile speed and acceleration",
                Alignment.MID, Misc.getHighlightColor(), bonus);
        tooltip.addRow(Alignment.MID, Misc.getTextColor(), "Weapon turn rate",
                Alignment.MID, Misc.getHighlightColor(), bonus);
        tooltip.addRow(Alignment.MID, Misc.getTextColor(), "Autofire target leading",
                Alignment.MID, Misc.getHighlightColor(), bonus);
        tooltip.addTable("", 0, opad);

        tooltip.addSectionHeading("Integrated Block Box", Alignment.MID, opad + 7f);
        float scale = BlockBox.getScaleFactor(hullSize);
        tooltip.beginTable(Misc.getBasePlayerColor(), Misc.getDarkPlayerColor(), Misc.getBrightPlayerColor(),
                17f, true, true, new Object[] {"Size-scaled effect", width - 112f, "Bonus", 100f});
        addBonusRow(tooltip, "Weapon rate of fire", "+" + formatBonus((BlockBox.BASE_WEAPON_ROF_MULT - 1f) * 100f * scale) + "%");
        addBonusRow(tooltip, "Projectile speed", "+" + formatBonus(BlockBox.BASE_PROJECTILE_SPEED_BOOST * scale) + "%");
        addBonusRow(tooltip, "Maximum recoil and recoil per shot", "-" + formatBonus(BlockBox.BASE_RECOIL_REDUCTION * scale) + "%");
        addBonusRow(tooltip, "Recoil recovery", "+" + formatBonus(BlockBox.BASE_RECOIL_REDUCTION * scale) + "%");
        addBonusRow(tooltip, "Autofire accuracy", "+" + formatBonus(BlockBox.BASE_AUTOFIRE_ACCURACY_BOOST * scale) + "%");
        addBonusRow(tooltip, "Maximum speed", "+" + formatBonus(BlockBox.BASE_MAX_SPEED_BOOST * scale) + " su/s");
        addBonusRow(tooltip, "Acceleration", "+" + formatBonus(BlockBox.BASE_ACCELERATION_BOOST * scale));
        addBonusRow(tooltip, "Deceleration", "+" + formatBonus(BlockBox.BASE_DECELERATION_BOOST * scale));
        addBonusRow(tooltip, "Flux dissipation", "+" + formatBonus(BlockBox.BASE_FLUX_DISSIPATION_BOOST * scale) + "%");
        tooltip.addTable("", 0, opad);

        tooltip.addSectionHeading("Computer profile", Alignment.MID, opad + 7f);
        tooltip.addPara("Selected: %s. In Refit, open Additional Options near the ordnance points display and select Hybrid Computer.", opad,
                Misc.getHighlightColor(), profile.label);
        tooltip.addPara("Range: +500 base weapon range. Firepower: +50% weapon rate of fire. Mobility: +50 top speed and +50% acceleration and deceleration.", opad);

        tooltip.addSectionHeading("Interactions with other modifiers", Alignment.MID, opad + 7f);
        tooltip.addPara("Because this bonus increases base range, percentage range modifiers also increase the bonus. Missile reach still depends on flight time.",
                opad);
    }

    @Override
    public float getTooltipWidth() {
        return 412f;
    }

    private static void addBonusRow(TooltipMakerAPI tooltip, String effect, String bonus) {
        tooltip.addRow(Alignment.MID, Misc.getTextColor(), effect,
                Alignment.MID, Misc.getHighlightColor(), bonus);
    }

    private static String formatBonus(float value) {
        return value == (int) value ? Integer.toString((int) value) : Float.toString(value);
    }

    public static class RangeModifier implements WeaponBaseRangeModifier {
        @Override
        public float getWeaponBaseRangePercentMod(ShipAPI ship, WeaponAPI weapon) {
            return 0f;
        }

        @Override
        public float getWeaponBaseRangeMultMod(ShipAPI ship, WeaponAPI weapon) {
            return 1f;
        }

        @Override
        public float getWeaponBaseRangeFlatMod(ShipAPI ship, WeaponAPI weapon) {
            if (weapon == null) return 0f;
            ShipVariantAPI variant = ship != null ? ship.getVariant() : null;
            return RANGE_BONUS + (getProfile(variant) == Profile.RANGE ? PROFILE_RANGE_BONUS : 0f);
        }
    }
}
