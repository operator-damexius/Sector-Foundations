package data.scripts.items;

import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.InstallableIndustryItemPlugin.InstallableItemDescriptionMode;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseInstallableItemEffect;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class OverloadCoreItemEffect extends BaseInstallableItemEffect {

    public OverloadCoreItemEffect(String id) { super(id); }

    @Override
    public void apply(Industry industry) {
        if (industry == null) return;
        // +1 production, +25% upkeep
        industry.getSupplyBonus().modifyFlat(id, 1f, Misc.ucFirst(spec.getName().toLowerCase()));
        industry.getUpkeep().modifyMult(id, 1.25f, "Overload Core");
    }

    @Override
    public void unapply(Industry industry) {
        if (industry == null) return;
        industry.getSupplyBonus().unmodifyFlat(id);
        industry.getUpkeep().unmodifyMult(id);
    }

    @Override
    public void addItemDescription(Industry industry, TooltipMakerAPI text, SpecialItemData data, InstallableItemDescriptionMode mode) {
        text.addPara("Increases production by %s and upkeep by %s%%.", 10f, Misc.getHighlightColor(), "1", "25");
    }


}
