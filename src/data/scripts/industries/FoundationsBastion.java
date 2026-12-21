package data.scripts.industries;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.combat.MutableStat;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin;
import com.fs.starfarer.api.impl.campaign.econ.impl.OrbitalStation;
import com.fs.starfarer.api.impl.campaign.ids.Conditions;
import com.fs.starfarer.api.impl.campaign.ids.Stats;
import com.fs.starfarer.api.impl.campaign.intel.bases.LuddicPathCellsIntel;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.campaign.FoundationsNetwork;

public class FoundationsBastion extends OrbitalStation {

    public static final String MOD_ID = SectorFoundationsPlugin.MOD_ID;
    public static final String INDUSTRY_ID = "foundations_bastion";
    public static final int MAX_LEVEL = 3;
    private static final String SECURITY_KEY = "$foundations_bastion_security";
    private static final String POWER_KEY = "$foundations_bastion_power";
    private static final String SECURITY_MOD = "foundations_bastion_security";
    private static final String UPKEEP_MOD = "foundations_bastion_terminal";

    @Override
    public void apply() {
        // OrbitalStation.apply() performs the vanilla station setup (stability, income/upkeep, crew/supplies).
        super.apply();
        boolean functional = isFunctional();
        // PowerGen is always-on bonus power - Bastion always at full strength
        // Bastion does not draw from the energy grid; its output is unaffected by supply.
        // 5x ground defense + chameleon field
        // Mults come from FoundationsSupportAPI (single source - other mods can register too)
        // Scale by colony size: size 5 = 5x baseline; larger colonies get more, smaller get less
        float scale = 1f;
        if (market != null) {
            int size = market.getSize();
            // size 3→0.8x, size 5→1.0x (baseline), size 8→1.4x
            scale = Math.max(0.8f, Math.min(1.4f, 1f + (size - 5) * 0.15f));
        }
        if (market != null) {
            restoreLegacyConditions(market);
            int power = functional ? getPowerLevel(market) : 0;
            float powerMult = 1f + power * 0.25f;
            float apiGround = data.scripts.api.FoundationsSupportAPI.getGroundDefenseMult(market) * scale * powerMult;
            float apiFleet = data.scripts.api.FoundationsSupportAPI.getFleetSupportMult(market) * scale * powerMult;
            applyTerminalModifiers(market, getUpkeep(), functional);
            // Bastion always at full strength - no brownouts
            com.fs.starfarer.api.combat.StatBonus mod = market.getStats().getDynamic().getMod(Stats.GROUND_DEFENSES_MOD);
            if (mod != null) mod.modifyMult(getModId(), apiGround, "Bastion chameleon field");
            com.fs.starfarer.api.combat.StatBonus fleetMod = market.getStats().getDynamic().getMod(Stats.FLEET_GROUND_SUPPORT);
            if (fleetMod != null) fleetMod.modifyMult(getModId(), apiFleet, "Bastion chameleon support");
            // Drone Replicator / Bastion Core: +25% ground defense & faster fighter replacement (vanilla Drone Replicator pattern)
            com.fs.starfarer.api.combat.StatBonus droneMod = market.getStats().getDynamic().getMod(Stats.GROUND_DEFENSES_MOD);
            if (functional && hasDroneCore()) {
                if (droneMod != null) droneMod.modifyMult(getModId() + "_drone", 1.25f, "Drone/Bastion Core (Bastion)");
            } else {
                if (droneMod != null) droneMod.unmodifyMult(getModId() + "_drone");
            }
            if (functional) {
                market.getMemoryWithoutUpdate().set("$foundations_chameleon_active", true);
            } else {
                market.getMemoryWithoutUpdate().unset("$foundations_chameleon_active");
            }
        }
        applyStationCombatBonuses();
        // Network synergy
        if (market != null) FoundationsNetwork.apply(market);
    }

    @Override
    public void unapply() {
        super.unapply();
        if (market != null) {
            com.fs.starfarer.api.combat.StatBonus gdMod = market.getStats().getDynamic().getMod(Stats.GROUND_DEFENSES_MOD);
            if (gdMod != null) {
                gdMod.unmodifyMult(getModId());
                gdMod.unmodifyMult(getModId() + "_drone");
            }
            com.fs.starfarer.api.combat.StatBonus fleetMod = market.getStats().getDynamic().getMod(Stats.FLEET_GROUND_SUPPORT);
            if (fleetMod != null) fleetMod.unmodifyMult(getModId());
            market.getStability().unmodifyFlat(SECURITY_MOD);
            getUpkeep().unmodifyPercent(UPKEEP_MOD);
            market.getMemoryWithoutUpdate().unset("$foundations_chameleon_active");
            restoreLegacyConditions(market);
            FoundationsNetwork.unapply(market);
        }
        if (stationFleet != null && stationFleet.getFlagship() != null) {
            stationFleet.getFlagship().getStats().getFighterRefitTimeMult().unmodifyMult(getModId() + "_drone");
        }
    }

    public static void restoreLegacyConditions(MarketAPI market) {
        if (market.getMemoryWithoutUpdate().getBoolean("$pather_cells_removed_by_bastion")) {
            LuddicPathCellsIntel intel = getActiveCells(market);
            if (!market.hasCondition(Conditions.PATHER_CELLS) && intel != null) {
                market.addCondition(Conditions.PATHER_CELLS, intel);
            } else if (!market.hasCondition(Conditions.PATHER_CELLS) && intel == null) {
                Global.getLogger(FoundationsBastion.class).warn("Cannot restore legacy Bastion Pather cells: no cell intel on " + market.getName());
            }
            market.getMemoryWithoutUpdate().unset("$pather_cells_removed_by_bastion");
        }
        if (market.getMemoryWithoutUpdate().getBoolean("$luddic_majority_suppressed")) {
            if (!market.hasCondition("luddic_majority")) market.addCondition("luddic_majority");
            market.getMemoryWithoutUpdate().unset("$luddic_majority_suppressed");
        }
    }

    public static int getSecurityLevel(MarketAPI market) {
        return Math.max(0, Math.min(MAX_LEVEL, market.getMemoryWithoutUpdate().getInt(SECURITY_KEY)));
    }

    public static int getPowerLevel(MarketAPI market) {
        return Math.max(0, Math.min(MAX_LEVEL, market.getMemoryWithoutUpdate().getInt(POWER_KEY)));
    }

    private static void applyTerminalModifiers(MarketAPI market, MutableStat upkeep, boolean functional) {
        int security = functional ? getSecurityLevel(market) : 0;
        int power = functional ? getPowerLevel(market) : 0;
        if (security > 0) {
            market.getStability().modifyFlat(SECURITY_MOD, security, "Bastion security");
        } else {
            market.getStability().unmodifyFlat(SECURITY_MOD);
        }
        if (security + power > 0) {
            upkeep.modifyPercent(UPKEEP_MOD, (security + power) * 25f, "Bastion terminal");
        } else {
            upkeep.unmodifyPercent(UPKEEP_MOD);
        }
    }

    private static void requireFunctionalBastion(MarketAPI market) {
        Industry bastion = market == null ? null : market.getIndustry(INDUSTRY_ID);
        if (market == null || !market.isPlayerOwned() || bastion == null || !bastion.isFunctional()) {
            throw new IllegalStateException("A functional Bastion on a player-owned colony is required.");
        }
    }

    public static void setTerminalLevel(MarketAPI market, boolean security, int level) {
        requireFunctionalBastion(market);
        if (level < 0 || level > MAX_LEVEL) throw new IllegalArgumentException("Invalid Bastion level: " + level);
        market.getMemoryWithoutUpdate().set(security ? SECURITY_KEY : POWER_KEY, level);
        market.reapplyIndustries();
    }

    private static LuddicPathCellsIntel getActiveCells(MarketAPI market) {
        if (market == null) return null;
        for (IntelInfoPlugin entry : Global.getSector().getIntelManager().getIntel(LuddicPathCellsIntel.class)) {
            LuddicPathCellsIntel intel = (LuddicPathCellsIntel) entry;
            if (intel.getMarket() == market && !intel.isEnding() && !intel.isEnded()) return intel;
        }
        return null;
    }

    public static boolean hasActiveCells(MarketAPI market) {
        return getActiveCells(market) != null;
    }

    public static void eliminateCells(MarketAPI market) {
        requireFunctionalBastion(market);
        LuddicPathCellsIntel intel = getActiveCells(market);
        if (intel == null) {
            throw new IllegalStateException("No active Pather cell intel is available for this colony.");
        }
        intel.endImmediately();
    }
    private boolean hasDroneCore() {
        return special != null && ("drone_replicator".equals(special.getId()) || "foundations_bastion_core".equals(special.getId()));
    }

    @Override
    protected void matchStationAndCommanderToCurrentIndustry() {
        super.matchStationAndCommanderToCurrentIndustry();
        if (stationFleet != null && stationFleet.getFlagship() != null) {
            // Swap to Bastion variant: 16 station modules (WS0001-WS0010 + WS0022-WS0027) + 9 built-ins (WS0011-WS0016 + WS0019-WS0021)
            // Case-sensitive id must be lowercase to match data/variants/foundations_bastion_standard.variant:2 - avoids local4 NPE
            ShipVariantAPI variant = Global.getSettings().getVariant("foundations_bastion_standard");
            if (variant != null) {
                stationFleet.getFlagship().setVariant(variant, false, false);
            } else {
                Global.getLogger(getClass()).warn("Missing station variant: foundations_bastion_standard");
            }
            // Pure shield via ship_data OMNI 360 0.08/0.15 + shield_always_on + hardened, de-emphasize armor
            stationFleet.getFlagship().getStats().getArmorBonus().modifyMult("bastion_pure_shield", 0.7f);
            // Aggressive + calculative: commander personality aggressive
            if (stationFleet.getCommander() != null) {
                stationFleet.getCommander().setPersonality("aggressive");
            }
            applyStationCombatBonuses();
        }
    }

    private void applyStationCombatBonuses() {
        if (stationFleet == null || stationFleet.getFlagship() == null) return;
        com.fs.starfarer.api.combat.MutableStat refit = stationFleet.getFlagship().getStats().getFighterRefitTimeMult();
        if (market != null && isFunctional() && hasDroneCore()) {
            refit.modifyMult(getModId() + "_drone", 0.6f);
        } else {
            refit.unmodifyMult(getModId() + "_drone");
        }
        applyImproveModifiers();
    }

    @Override
    public boolean canImprove() { return true; }

    @Override
    public void addImproveDesc(TooltipMakerAPI info, ImprovementDescriptionMode mode) {
        info.addPara("Station shield efficiency improved by %s and fighter replacement +%s.", 0f, Misc.getHighlightColor(), "15%", "25%");
        info.addSpacer(10f);
        super.addImproveDesc(info, mode);
    }

    @Override
    protected void applyImproveModifiers() {
        boolean on = Boolean.TRUE.equals(improved);
        if (stationFleet != null && stationFleet.getFlagship() != null) {
            com.fs.starfarer.api.combat.MutableStat shield = stationFleet.getFlagship().getStats().getShieldDamageTakenMult();
            com.fs.starfarer.api.combat.MutableStat refit = stationFleet.getFlagship().getStats().getFighterRefitTimeMult();
            if (on) {
                shield.modifyMult("bastion_improve", 0.85f);
                refit.modifyMult("bastion_improve", 0.75f);
            } else {
                shield.unmodifyMult("bastion_improve");
                refit.unmodifyMult("bastion_improve");
            }
        }
    }

    @Override
    public boolean isAvailableToBuild() {
        // Buildable on any market/condition per user request - no size or habitable gate
        return market != null;
    }

    @Override
    public String getUnavailableReason() {
        return null; // Always available when market exists (see isAvailableToBuild)
    }

    @Override
    public boolean wantsToUseSpecialItem(com.fs.starfarer.api.campaign.SpecialItemData data) {
        if (this.special != null) return false;
        String id = data.getId();
        return "foundations_bastion_core".equals(id) || "drone_replicator".equals(id) || "pristine_nanoforge".equals(id) || "corrupted_nanoforge".equals(id);
    }

    @Override
    protected int getBaseStabilityMod() { return 2; } // Bastion gives +2 stability pure shield bastion

    @Override
    protected void addPostDemandSection(TooltipMakerAPI tooltip, boolean hasDemand, IndustryTooltipMode mode) {
        super.addPostDemandSection(tooltip, hasDemand, mode);
        // API: vanilla-style bastion power status
        data.scripts.api.FoundationsTooltipAPI.addBastionPowerStatus(tooltip, market, isFunctional());
        if (isFunctional()) {
            tooltip.addPara("Sixteen station modules ring the core under an omni shield. Networked with other Foundations works.", 10f, Misc.getHighlightColor(), "Sixteen");
            // Show effective ground defense mult, scaled by colony size (same formula as apply())
            int size = market.getSize();
            float scale = Math.max(0.8f, Math.min(1.4f, 1f + (size - 5) * 0.15f)); // size 3→0.8x, size 5→1.0x baseline, size 8→1.4x
            float powerMult = 1f + getPowerLevel(market) * 0.25f;
            float ground = data.scripts.api.FoundationsSupportAPI.getGroundDefenseMult(market) * scale * powerMult;
            float fleet = data.scripts.api.FoundationsSupportAPI.getFleetSupportMult(market) * scale * powerMult;
            if (hasDroneCore()) {
                ground *= 1.25f;
            }
            tooltip.addPara("Chameleon field: %s ground defense and %s fleet support. Use the Bastion terminal to manage security and eliminate Pather cells.", 10f, Misc.getPositiveHighlightColor(), formatMultiplier(ground), formatMultiplier(fleet));
        }
    }

    private static String formatMultiplier(float value) {
        return (value == Math.floor(value)) ? ((int) value + "x") : (value + "x");
    }
}
