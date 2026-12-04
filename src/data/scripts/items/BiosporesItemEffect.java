package data.scripts.items;

import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.InstallableIndustryItemPlugin.InstallableItemDescriptionMode;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseInstallableItemEffect;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class BiosporesItemEffect extends BaseInstallableItemEffect {

    public BiosporesItemEffect(String id) {
        super(id);
    }

    @Override
    public void apply(Industry industry) {
        if (industry.getSupply("food") != null) {
            industry.getSupply("food").getQuantity().modifyFlat(id, 5f, Misc.ucFirst(spec.getName().toLowerCase()));
        } else {
            industry.getSupplyBonus().modifyFlat(id, 5, Misc.ucFirst(spec.getName().toLowerCase()));
        }
    }

    @Override
    public void unapply(Industry industry) {
        if (industry.getSupply("food") != null) {
            industry.getSupply("food").getQuantity().unmodifyFlat(id);
        }
        industry.getSupplyBonus().unmodifyFlat(id);
    }

    @Override
    public void addItemDescription(Industry industry, TooltipMakerAPI text, SpecialItemData data, InstallableItemDescriptionMode mode) {
        text.addPara("Increases food production by %s units.", 10f, Misc.getHighlightColor(), "5");
    }
}