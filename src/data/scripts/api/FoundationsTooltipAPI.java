package data.scripts.api;

import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.SectorFoundationsPlugin;
import data.scripts.campaign.FoundationsNetwork;
import data.scripts.industries.PowerGen;
import java.awt.Color;

/**
 * TOOLTIP API - One place to control ALL UI for Sector Foundations
 * Vanilla-style: gray for info, highlight for numbers, no CAPS shouting
 *
 * Why this API? Before: Forge, Bastion, Agrodome each had copy-pasted brownout text.
 * Now: Change here once -> all 7 industries update.
 *
 * Usage in any industry:
 *   FoundationsTooltipAPI.addPowerStatus(tooltip, market, isFunctional());
 *   FoundationsTooltipAPI.addNetworkStatus(tooltip, market);
 *
 * <p>Usage from another mod (no hard dependency — guard with isModEnabled):
 * <pre>
 * if (Global.getSettings().getModManager().isModEnabled("sector_foundations")) {
 *     FoundationsTooltipAPI.addNetworkStatus(tooltip, market);
 * }
 * </pre>
 */
public class FoundationsTooltipAPI {

    // Vanilla colors (use these to look vanilla)
    private static final Color POS = Misc.getPositiveHighlightColor();
    private static final Color NEG = Misc.getNegativeHighlightColor();
    private static final Color HL = Misc.getHighlightColor();
    private static final Color GRAY = Misc.getGrayColor();

    /** Call at top of addRightAfterDescriptionSection */
    public static void addPowerStatus(TooltipMakerAPI tooltip, MarketAPI market, boolean isFunctional) {
        if (market == null || tooltip == null) return;
        boolean hasPowerGen = PowerGen.getPowerGenIndustry(market) != null;
        // Check Energy Grid Tooltip setting
        Boolean showEnergyGridSetting = data.scripts.util.LunaCache.getBoolean(SectorFoundationsPlugin.MOD_ID, "foundations_energy_toggle");
        boolean showEnergyGrid = showEnergyGridSetting == null || showEnergyGridSetting;
        if (!isFunctional) {
            tooltip.addPara("Requires PowerGen for full efficiency.", 10f, GRAY, "PowerGen");
            return;
        }
        if (!hasPowerGen) {
            tooltip.addPara("No PowerGen. Production at baseline.", 10f, NEG, "no power");
        } else {
            // If setting is disabled, skip energy grid details
            if (!showEnergyGrid) {
                tooltip.addPara("Energy grid: operational (tooltip disabled in settings).", 10f, GRAY, "disabled");
                return;
            }
            int supply = PowerGen.getTotalEnergySupply(market);
            int demand = PowerGen.getTotalEnergyDemand(market);
            float ratio = PowerGen.getEnergyRatio(market);
            String pct = Math.round(ratio * 100f) + "%";
            tooltip.addPara("Energy grid: %s supplied / %s demanded by Foundations industry.", 10f, HL, "" + supply, "" + demand);
            int diff = supply - demand;
            String diffText = diff > 0 ? "+" + diff + " surplus" : diff < 0 ? "" + diff + " deficit" : "balanced";
            tooltip.addPara("Energy grid: %s of demand met. %s.", 10f, ratio >= 1f ? POS : (ratio > 0f ? HL : NEG), pct, diffText);
            int boost = PowerGen.getBoostLevel(market);
            if (boost > 0) {
                tooltip.addPara("PowerGen boost: level %s, +%s%% base production before power shortages.",
                        5f, HL, "" + boost, Misc.getWithDGS(boost * PowerGen.getBoostProductionPercent()));
            }
        }
    }

    /** Bastion-specific operational status. */
    public static void addBastionPowerStatus(TooltipMakerAPI tooltip, MarketAPI market, boolean isFunctional) {
        if (market == null || tooltip == null) return;
        if (!isFunctional) {
            tooltip.addPara("Bastion is disrupted and cannot provide its defensive bonuses.", 10f, NEG);
        } else {
            tooltip.addPara("Fortress operational. Defensive bonuses do not require PowerGen.", 10f, POS);
        }
    }

    /** Network bonus tooltip - call in industries that are part of network */
    public static void addNetworkStatus(TooltipMakerAPI tooltip, MarketAPI market) {
        if (market == null || tooltip == null) return;
        int count = FoundationsNetwork.getCountEmpireWide();
        if (count >= 2) {
            String bonus = count + " linked facilities";
            if (count >= 5) bonus += " (+2 stability, +15% income, +" + String.format("%.2f", (count-1)*0.02f) + " access)";
            else if (count >= 3) bonus += " (+1 stability, +" + (count-2)*5 + "% income)";
            else bonus += " (+" + String.format("%.2f", (count-1)*0.02f) + " access)";
            tooltip.addPara("Foundations network: %s.", 10f, HL, bonus);
        } else if (count == 1) {
            tooltip.addPara("Foundations network: %s linked facility. Build one more for bonus.", 10f, GRAY, "1");
        } else {
            tooltip.addPara("Foundations network: No linked facilities.", 10f, GRAY);
        }
    }

    /** Helper for pollution line - vanilla style */
    public static void addPollutionLine(TooltipMakerAPI tooltip, MarketAPI market, boolean isFunctional, boolean hasPollution) {
        if (!isFunctional || market == null) return;
        if (!market.hasCondition("habitable")) return;
        if (hasPollution) {
            tooltip.addPara("Generates pollution.", 10f, NEG, "pollution");
        } else {
            tooltip.addPara("Pollution protocols: %s.", 10f, POS, "nominal");
        }
    }
}
