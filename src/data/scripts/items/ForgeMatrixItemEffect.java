package data.scripts.items;

import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.InstallableIndustryItemPlugin.InstallableItemDescriptionMode;
import com.fs.starfarer.api.impl.campaign.econ.impl.BaseInstallableItemEffect;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import java.util.Collections;
import java.util.Set;

public class ForgeMatrixItemEffect extends BaseInstallableItemEffect {
    public ForgeMatrixItemEffect(String id) { super(id); }
    @Override public void apply(Industry industry) {
        // Effect handled in FoundationsForge.apply() - +3 prod
    }
    @Override public void unapply(Industry industry) {}
    @Override public void addItemDescription(Industry industry, TooltipMakerAPI text, SpecialItemData data, InstallableItemDescriptionMode mode) {
        text.addPara("Pristine nano-lattice - +%s production & efficiency in Forge.", 10f, Misc.getHighlightColor(), "3");
    }
    @Override public Set<String> getConditionsRelatedToRequirements(Industry industry) { return Collections.emptySet(); }
}
