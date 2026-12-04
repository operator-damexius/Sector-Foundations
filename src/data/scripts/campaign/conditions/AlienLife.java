package data.scripts.campaign.conditions;

import com.fs.starfarer.api.impl.campaign.econ.BaseMarketConditionPlugin;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class AlienLife extends BaseMarketConditionPlugin {

    public static final String CONDITION_ID = "foundations_alien_life";

    @Override
    public void apply(String id) {
        // Use static CONDITION_ID for stability to avoid duplicate stacking on reload
        market.getStability().modifyFlat(CONDITION_ID, 1f, "Engineered alien biosphere");
        market.getIncomeMult().modifyPercent(CONDITION_ID, 5f, "Engineered alien biosphere");
        // Also apply accessibility if via network? handled by FoundationsNetwork
    }

    @Override
    public void unapply(String id) {
        market.getStability().unmodifyFlat(CONDITION_ID);
        market.getIncomeMult().unmodifyPercent(CONDITION_ID);
    }

    @Override
    public String getName() {
        return "Alien Life";
    }

    @Override
    public boolean hasCustomTooltip() { return true; }

    @Override
    protected void createTooltipAfterDescription(TooltipMakerAPI tooltip, boolean expanded) {
        tooltip.addPara("Stability %s, income %s.", 10f, Misc.getHighlightColor(), "+1", "+5%");
        tooltip.addPara("Applied by the Foundational Agrodome. Toggle in LunaLib.", 10f, Misc.getGrayColor());
        tooltip.addPara("Part of Foundations Network synergy (2+ industries). See Intel.", 10f, Misc.getGrayColor());
    }
}
