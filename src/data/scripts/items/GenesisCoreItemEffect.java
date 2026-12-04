package data.scripts.items;

import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.InstallableIndustryItemPlugin.InstallableItemDescriptionMode;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseInstallableItemEffect;
import com.fs.starfarer.api.impl.campaign.ids.Commodities;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class GenesisCoreItemEffect extends BaseInstallableItemEffect {

    public GenesisCoreItemEffect(String id) {
        super(id);
    }

    @Override
    public void apply(Industry industry) {
        if (industry == null) return;
        if (industry.getSupply(Commodities.ORGANICS) != null) {
            industry.getSupply(Commodities.ORGANICS).getQuantity().modifyFlat(id, 2, Misc.ucFirst(spec.getName().toLowerCase()));
        }
        if (industry.getSupply(Commodities.ORGANS) != null) {
            industry.getSupply(Commodities.ORGANS).getQuantity().modifyFlat(id, 2, Misc.ucFirst(spec.getName().toLowerCase()));
        }
        if (industry.getSupply(Commodities.VOLATILES) != null) {
            industry.getSupply(Commodities.VOLATILES).getQuantity().modifyFlat(id, 1, Misc.ucFirst(spec.getName().toLowerCase()));
        }
    }

    @Override
    public void unapply(Industry industry) {
        if (industry == null) return;
        if (industry.getSupply(Commodities.ORGANICS) != null) industry.getSupply(Commodities.ORGANICS).getQuantity().unmodifyFlat(id);
        if (industry.getSupply(Commodities.ORGANS) != null) industry.getSupply(Commodities.ORGANS).getQuantity().unmodifyFlat(id);
        if (industry.getSupply(Commodities.VOLATILES) != null) industry.getSupply(Commodities.VOLATILES).getQuantity().unmodifyFlat(id);
    }

    @Override
    public void addItemDescription(Industry industry, TooltipMakerAPI text, SpecialItemData data, InstallableItemDescriptionMode mode) {
        text.addPara("Increases organics and organs production by %s.", 10f, Misc.getHighlightColor(), "2");
        text.addPara("Increases volatiles demand by %s.", 3f, Misc.getNegativeHighlightColor(), "1");
    }
}