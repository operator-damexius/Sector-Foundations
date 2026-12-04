package data.scripts.items;

import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.InstallableIndustryItemPlugin.InstallableItemDescriptionMode;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseInstallableItemEffect;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class ConverterItemEffect extends BaseInstallableItemEffect {

    public ConverterItemEffect(String id) {
        super(id);
    }

    @Override
    public void apply(Industry industry) {
        // Adds +3 to every commodity produced by the industry
        industry.getSupplyBonus().modifyFlat(id, 3f, Misc.ucFirst(spec.getName().toLowerCase()));
    }

    @Override
    public void unapply(Industry industry) {
        industry.getSupplyBonus().unmodifyFlat(id);
    }

    @Override
    public void addItemDescription(Industry industry, TooltipMakerAPI text, SpecialItemData data, InstallableItemDescriptionMode mode) {
        text.addPara("Increases all production by %s.", 10f, Misc.getHighlightColor(), "3 units");
    }
}