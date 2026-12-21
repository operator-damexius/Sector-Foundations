package data.scripts.util;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.CommoditySpecAPI;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.Industry.AICoreDescriptionMode;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import java.awt.Color;

/**
 * Shared AI-core tooltip helper (vanilla style) for Foundations industries.
 * - Uses the real AICoreDescriptionMode enum (not string matching).
 * - Null-safe core icon (falls back to the core tier when none installed).
 * - Central upkeep helper: every "Reduces upkeep by 25%" claim below is backed
 *   by applyCoreUpkeep()/unapplyCoreUpkeep() calls in each industry.
 */
public class CoreDescUtil {

    public static final String UPKEEP_MOD_ID = "foundations_ai_core";
    public static final float UPKEEP_MULT = 0.75f; // -25% upkeep with any AI core

    /** Call at the top of apply(): grants -25% upkeep while a core is installed. */
    public static void applyCoreUpkeep(Industry ind) {
        if (ind == null) return;
        try {
            String core = ind.getAICoreId();
            if ("alpha_core".equals(core) || "beta_core".equals(core) || "gamma_core".equals(core)) {
                ind.getUpkeep().modifyMult(UPKEEP_MOD_ID, UPKEEP_MULT, "AI core");
            } else {
                ind.getUpkeep().unmodifyMult(UPKEEP_MOD_ID);
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("coreDesc.applyUpkeep", "Failed to apply AI core upkeep modifier.", e);
        }
    }

    /** Call in unapply(): removes the upkeep modifier. */
    public static void unapplyCoreUpkeep(Industry ind) {
        if (ind == null) return;
        try {
            ind.getUpkeep().unmodifyMult(UPKEEP_MOD_ID);
        } catch (Exception e) {
            FoundationsLog.warnOnce("coreDesc.unapplyUpkeep", "Failed to remove AI core upkeep modifier.", e);
        }
    }

    private static String iconFor(String aiCoreId, String fallback) {
        return aiCoreId != null ? aiCoreId : fallback;
    }

    private static void showWithIcon(TooltipMakerAPI tooltip, String coreId, String text, float opad, Color hl, String[] highlights) {
        try {
            CommoditySpecAPI spec = Global.getSettings().getCommoditySpec(coreId);
            if (spec != null) {
                TooltipMakerAPI img = tooltip.beginImageWithText(spec.getIconName(), 48);
                img.addPara(text, 0f, hl, highlights);
                tooltip.addImageWithText(opad);
                return;
            }
        } catch (Exception e) {
            FoundationsLog.warnOnce("coreDesc.icon", "Failed to load AI core icon; falling back to text.", e);
        }
        tooltip.addPara(text, opad, hl, highlights);
    }

    private static String prefix(String tier, AICoreDescriptionMode mode) {
        if (mode == AICoreDescriptionMode.MANAGE_CORE_DIALOG_LIST || mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            return tier + "-level AI core. ";
        }
        return tier + "-level AI core currently assigned. ";
    }

    public static void addAlpha(TooltipMakerAPI tooltip, String aiCoreId, String productionText, AICoreDescriptionMode mode) {
        float opad = 10f;
        Color hl = Misc.getHighlightColor();
        String text = prefix("Alpha", mode) + "Increases production by %s. Reduces upkeep by %s.";
        if (mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            showWithIcon(tooltip, iconFor(aiCoreId, "alpha_core"), text, opad, hl, new String[]{productionText, "25%"});
            return;
        }
        tooltip.addPara(text, opad, hl, productionText, "25%");
    }

    public static void addBeta(TooltipMakerAPI tooltip, String aiCoreId, String productionText, AICoreDescriptionMode mode) {
        float opad = 10f;
        Color hl = Misc.getHighlightColor();
        String text = prefix("Beta", mode) + "Increases production by %s. Reduces upkeep by %s.";
        if (mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            showWithIcon(tooltip, iconFor(aiCoreId, "beta_core"), text, opad, hl, new String[]{productionText, "25%"});
            return;
        }
        tooltip.addPara(text, opad, hl, productionText, "25%");
    }

    public static void addGamma(TooltipMakerAPI tooltip, String aiCoreId, AICoreDescriptionMode mode) {
        addUpkeepOnly(tooltip, aiCoreId, "Gamma", mode);
    }

    /** Upkeep-only line with proper tier name (e.g. PowerGen light). */
    public static void addUpkeepOnly(TooltipMakerAPI tooltip, String aiCoreId, String tier, AICoreDescriptionMode mode) {
        float opad = 10f;
        Color hl = Misc.getHighlightColor();
        String text = prefix(tier, mode) + "Reduces upkeep by %s.";
        if (mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            showWithIcon(tooltip, iconFor(aiCoreId, tier.toLowerCase() + "_core"), text, opad, hl, new String[]{"25%"});
            return;
        }
        tooltip.addPara(text, opad, hl, "25%");
    }

    /**
     * Custom-effect variant (e.g. PowerGen "+1 power"): vanilla icon + text.
     * effectText must contain one %s highlight (the bonus), upkeep line appended.
     */
    public static void addCustom(TooltipMakerAPI tooltip, String aiCoreId, String fallbackCore,
                                 String tier, String effectText, String bonus, AICoreDescriptionMode mode) {
        float opad = 10f;
        Color hl = Misc.getHighlightColor();
        String text = prefix(tier, mode) + effectText + " Reduces upkeep by %s.";
        if (mode == AICoreDescriptionMode.INDUSTRY_TOOLTIP) {
            showWithIcon(tooltip, iconFor(aiCoreId, fallbackCore), text, opad, hl, new String[]{bonus, "25%"});
            return;
        }
        tooltip.addPara(text, opad, hl, bonus, "25%");
    }
}
