package data.scripts.industries;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.ShipVariantAPI;
import com.fs.starfarer.api.impl.campaign.econ.impl.OrbitalStation;
import com.fs.starfarer.api.impl.campaign.ids.Stats;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.campaign.FoundationsNetwork;

public class FoundationsBastion extends OrbitalStation {

    public static final String MOD_ID = SectorFoundationsPlugin.MOD_ID;

    @Override
    public void apply() {
        // OrbitalStation.apply() performs the vanilla station setup (stability, income/upkeep, crew/supplies).
        super.apply();
        boolean functional = isFunctional();
        // PowerGen is always-on bonus power - Bastion always at full strength
        // Bastion does not draw from the energy grid; its output is unaffected by supply.
        // 5x ground defense + chameleon anti-Luddic spy field - actively purges Pather cells
        // Mults come from FoundationsSupportAPI (single source - other mods can register too)
        // Scale by colony size: size 5 = 5x baseline; larger colonies get more, smaller get less
        float scale = 1f;
        if (market != null) {
            int size = market.getSize();
            // size 3→0.8x, size 5→1.0x (baseline), size 8→1.4x
            scale = Math.max(0.8f, Math.min(1.4f, 1f + (size - 5) * 0.15f));
        }
        if (market != null) {
            float apiGround = data.scripts.api.FoundationsSupportAPI.getGroundDefenseMult(market) * scale;
            float apiFleet = data.scripts.api.FoundationsSupportAPI.getFleetSupportMult(market) * scale;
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
                // Chameleon: Luddic infiltration resistance - suppress these conditions while operational.
                if (market.hasCondition("pather_cells")) {
                    market.removeCondition("pather_cells");
                    market.getMemoryWithoutUpdate().set("$pather_cells_removed_by_bastion", true);
                }
                if (market.hasCondition("luddic_majority")) {
                    market.removeCondition("luddic_majority");
                    market.getMemoryWithoutUpdate().set("$luddic_majority_suppressed", true);
                }
                market.getMemoryWithoutUpdate().set("$foundations_chameleon_active", true);
            } else {
                restoreSuppressedConditions();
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
            market.getMemoryWithoutUpdate().unset("$foundations_chameleon_active");
            restoreSuppressedConditions();
            FoundationsNetwork.unapply(market);
        }
        if (stationFleet != null && stationFleet.getFlagship() != null) {
            stationFleet.getFlagship().getStats().getFighterRefitTimeMult().unmodifyMult(getModId() + "_drone");
        }
    }

    private void restoreSuppressedConditions() {
        if (market == null) return;
        if (market.getMemoryWithoutUpdate().getBoolean("$pather_cells_removed_by_bastion")) {
            if (!market.hasCondition("pather_cells")) market.addCondition("pather_cells");
            market.getMemoryWithoutUpdate().unset("$pather_cells_removed_by_bastion");
        }
        if (market.getMemoryWithoutUpdate().getBoolean("$luddic_majority_suppressed")) {
            if (!market.hasCondition("luddic_majority")) market.addCondition("luddic_majority");
            market.getMemoryWithoutUpdate().unset("$luddic_majority_suppressed");
        }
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
            float ground = data.scripts.api.FoundationsSupportAPI.getGroundDefenseMult(market) * scale;
            float fleet = data.scripts.api.FoundationsSupportAPI.getFleetSupportMult(market) * scale;
            if (hasDroneCore()) {
                ground *= 1.25f;
            }
            tooltip.addPara("Chameleon field: %s ground defense and %s fleet support. Luddic infiltrators disrupted - Pather cells cannot establish.", 10f, Misc.getPositiveHighlightColor(), formatMultiplier(ground), formatMultiplier(fleet));
        }
    }

    private static String formatMultiplier(float value) {
        return (value == Math.floor(value)) ? ((int) value + "x") : (value + "x");
    }
}
