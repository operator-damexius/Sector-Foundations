package data.scripts.campaign.intel;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.ui.SectorMapAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.api.FoundationsEconomyAPI;
import data.scripts.campaign.FoundationsNetwork;
import data.scripts.util.FoundationsLog;
import java.awt.Color;
import java.util.Set;

/**
 * Persistent Intel entry that documents the Foundations Network.
 *
 * <p>Added once per save by {@link data.scripts.SectorFoundationsPlugin} and kept
 * up to date live: it lists the empire-wide linked-facility count, the bonuses
 * currently granted, and which player markets host Foundations industries.
 * This is the "See Intel" entry referenced by the Alien Life condition tooltip.
 */
public class FoundationsNetworkIntel extends BaseIntelPlugin {

    public static final String INTEL_TAG = "Foundations";

    @Override
    protected String getName() {
        return "Foundations Network";
    }

    @Override
    public String getIcon() {
        try {
            return Global.getSettings().getCommoditySpec("foundations_token").getIconName();
        } catch (Exception e) {
            return "graphics/icons/cargo/foundations_token.png";
        }
    }

    @Override
    public Set<String> getIntelTags(SectorMapAPI map) {
        Set<String> tags = super.getIntelTags(map);
        tags.add(INTEL_TAG);
        tags.add("Colony");
        return tags;
    }

    @Override
    public void createIntelInfo(TooltipMakerAPI info, ListInfoMode mode) {
        Color h = Misc.getHighlightColor();
        Color g = Misc.getGrayColor();
        info.addPara(getName(), 0f, h);
        info.addPara("Linked facilities (empire-wide): %s", 3f, g, h, "" + FoundationsNetwork.getCountEmpireWide());
    }

    @Override
    public void createSmallDescription(TooltipMakerAPI info, float width, float height) {
        Color h = Misc.getHighlightColor();
        Color g = Misc.getGrayColor();
        int count = FoundationsNetwork.getCountEmpireWide();

        info.addPara("The Foundations Network links functional Foundations industries across your colonies. "
                + "The count is empire-wide, so every linked facility strengthens every Foundations market you own.",
                10f);
        info.addPara("Linked facilities: %s", 10f, g, h, "" + count);

        float access = FoundationsEconomyAPI.getAccessBonusForCount(count) * 100f;
        float income = FoundationsEconomyAPI.getIncomeBonusPercentForCount(count);
        float stability = FoundationsEconomyAPI.getStabilityBonusForCount(count);
        info.addPara("Current bonuses: %s accessibility, %s income, %s stability.",
                10f, h,
                "+" + trim(access) + "%", "+" + trim(income) + "%", "+" + trim(stability));

        info.addPara("Thresholds: 2+ linked grants accessibility, 3+ adds income and 1 stability, "
                + "5+ raises stability to 2.", 10f, g);
        info.addPara("Bonuses are applied per market by the network. Heavy Foundations industries shunt "
                + "pollution through a Coronal Portal.", 10f, g);

        appendMarkets(info, h, g);

        info.addPara("Tune the network and its bonuses in the LunaLib System tab.", 10f, g);
    }

    private void appendMarkets(TooltipMakerAPI info, Color h, Color g) {
        if (Global.getSector() == null || Global.getSector().getEconomy() == null) return;
        boolean any = false;
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (market == null || !market.isPlayerOwned()) continue;
            int linked = 0;
            try {
                for (Industry ind : market.getIndustries()) {
                    if (ind != null && ind.getId() != null
                            && FoundationsNetwork.isFoundationsIndustry(ind.getId())
                            && ind.isFunctional()) {
                        linked++;
                    }
                }
            } catch (Exception e) {
                FoundationsLog.warnOnce("networkIntel.marketScan", "Failed to scan industries for network intel.", e);
            }
            if (linked <= 0) continue;
            if (!any) {
                info.addPara("Foundations markets:", 10f, h);
                any = true;
            }
            info.addPara("  %s - %s linked", 3f, g, h, market.getName(), "" + linked);
        }
        if (!any) {
            info.addPara("No Foundations industries are currently functional.", 10f, g);
        }
    }

    private static String trim(float value) {
        if (value == Math.round(value)) return "" + (int) value;
        return String.format("%.1f", value);
    }

    @Override
    public String getSortString() {
        return "Foundations Network";
    }
}
