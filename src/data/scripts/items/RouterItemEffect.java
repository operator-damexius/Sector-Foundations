package data.scripts.items;

import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.InstallableIndustryItemPlugin.InstallableItemDescriptionMode;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseInstallableItemEffect;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class RouterItemEffect extends BaseInstallableItemEffect {

    public RouterItemEffect(String id) {
        super(id);
    }

    @Override
    public void apply(Industry industry) {
        if (industry.getMarket() != null) {
            industry.getMarket().getAccessibilityMod().modifyFlat(id, 0.2f, Misc.ucFirst(spec.getName().toLowerCase()));
        }
    }

    @Override
    public void unapply(Industry industry) {
        if (industry.getMarket() != null) {
            industry.getMarket().getAccessibilityMod().unmodifyFlat(id);
        }
    }

    @Override
    public void addItemDescription(Industry industry, TooltipMakerAPI text, SpecialItemData data, InstallableItemDescriptionMode mode) {
        text.addPara("Increases colony accessibility by %s.", 10f, Misc.getHighlightColor(), "20%");
    }
}