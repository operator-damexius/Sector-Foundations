package data.scripts.items;

import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.InstallableIndustryItemPlugin.InstallableItemDescriptionMode;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseInstallableItemEffect;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

public class MetalworksItemEffect extends BaseInstallableItemEffect {

    public MetalworksItemEffect(String id) {
        super(id);
    }

    @Override
    public void apply(Industry industry) {
        // Precise: +3 to both metals and transplutonics, respects deficits per commodity
        if (industry.getSupply("metals") != null) {
            industry.getSupply("metals").getQuantity().modifyFlat(id, 3f, Misc.ucFirst(spec.getName().toLowerCase()));
        }
        if (industry.getSupply("rare_metals") != null) {
            industry.getSupply("rare_metals").getQuantity().modifyFlat(id, 3f, Misc.ucFirst(spec.getName().toLowerCase()));
        }
        // Fallback for any other supply
        if (industry.getSupply("metals") == null && industry.getSupply("rare_metals") == null) {
            industry.getSupplyBonus().modifyFlat(id, 3, Misc.ucFirst(spec.getName().toLowerCase()));
        }
    }

    @Override
    public void unapply(Industry industry) {
        if (industry.getSupply("metals") != null) industry.getSupply("metals").getQuantity().unmodifyFlat(id);
        if (industry.getSupply("rare_metals") != null) industry.getSupply("rare_metals").getQuantity().unmodifyFlat(id);
        industry.getSupplyBonus().unmodifyFlat(id);
    }

    @Override
    public void addItemDescription(Industry industry, TooltipMakerAPI text, SpecialItemData data, InstallableItemDescriptionMode mode) {
        text.addPara("Increases refinery output by %s units of metals and transplutonics.", 10f, Misc.getHighlightColor(), "3");
    }
}