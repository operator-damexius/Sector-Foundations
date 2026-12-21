package data.scripts.campaign.intel;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.intel.BaseIntelPlugin;
import com.fs.starfarer.api.ui.SectorMapAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import data.scripts.campaign.FoundationsNetwork;
import java.awt.Color;
import java.util.Set;

public class FoundationsSupplyIntel extends BaseIntelPlugin {

    private MarketAPI market;

    public FoundationsSupplyIntel(MarketAPI market) {
        this.market = market;
    }

    /** Market this entry belongs to - used to avoid duplicate intel on every load. */
    public MarketAPI getMarket() { return market; }

    @Override
    protected String getName() { return "Foundations Network - " + market.getName(); }

    @Override
    public String getIcon() { return Global.getSettings().getCommoditySpec("supplies").getIconName(); }

    @Override
    public Set<String> getIntelTags(SectorMapAPI map) {
        Set<String> tags = super.getIntelTags(map);
        tags.add("Foundations");
        tags.add("Colony");
        return tags;
    }

    @Override
    public void createIntelInfo(TooltipMakerAPI info, com.fs.starfarer.api.campaign.comm.IntelInfoPlugin.ListInfoMode mode) {
        Color h = Misc.getHighlightColor();
        Color g = Misc.getGrayColor();
        info.addPara(getName(), 0f, h, market.getName());
        int count = FoundationsNetwork.getCountEmpireWide();
        info.addPara("Linked facilities (empire-wide): %s", 3f, g, h, "" + count);
    }

    @Override
    public void createSmallDescription(TooltipMakerAPI info, float width, float height) {
        info.addPara("The Foundations network links %s industries empire-wide.", 10f, Misc.getHighlightColor(),
                "" + FoundationsNetwork.getCountEmpireWide());
        info.addPara("Bonuses: 2+ +2%% access per extra, 3+ +5%% income, 5+ +2 stability. Shunt pollution via Coronal Portal.", 10f);
        info.addPara("Check LunaLib System tab to tune network and income cap.", 10f, Misc.getGrayColor());
    }

    @Override
    public String getSortString() { return "Foundations Network"; }
}
