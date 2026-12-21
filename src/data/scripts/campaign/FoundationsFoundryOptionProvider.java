package data.scripts.campaign;

import data.scripts.ui.FoundationsNativeCraftPanel;
import data.scripts.ui.FoundationsNativeCraftTerminalDelegate;
import data.scripts.ui.PowerGenManagementDialog;
import data.scripts.ui.BastionSecurityDialog;
import data.scripts.industries.FoundationsBastion;
import data.scripts.industries.PowerGen;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.econ.Industry;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.listeners.BaseIndustryOptionProvider;
import com.fs.starfarer.api.campaign.listeners.DialogCreatorUI;
import com.fs.starfarer.api.campaign.listeners.IndustryOptionProvider.IndustryOptionData;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import java.util.ArrayList;
import java.util.List;

/**
 * Industry terminal for the Forge Works (vanilla IndustryOptionProvider).
 * Click the Forge in the colony screen to open the Tech Foundry (Remnant
 * artifacts, API-extensible via FoundationsRecipeAPI) or the Domain Foundry
 * (vanilla Domain items). Replaces the old hotbar abilities.
 */
public class FoundationsFoundryOptionProvider extends BaseIndustryOptionProvider {

    public static final String TECH_ID = "foundations_open_tech";
    public static final String DOMAIN_ID = "foundations_open_domain";
    public static final String GRID_ID = "foundations_manage_powergen";
    public static final String BASTION_ID = "foundations_manage_bastion";

    @Override
    public List<IndustryOptionData> getIndustryOptions(Industry ind) {
        if (ind == null) return null;
        MarketAPI market = ind.getMarket();
        if (market == null || !market.isPlayerOwned() || !ind.isFunctional()) return null;
        List<IndustryOptionData> out = new ArrayList<>();
        if ("foundations_forge".equals(ind.getId())) {
            out.add(new IndustryOptionData("Open Tech Foundry", TECH_ID, ind, this));
            out.add(new IndustryOptionData("Open Domain Foundry", DOMAIN_ID, ind, this));
        } else if (PowerGen.isPowerGenId(ind.getId())) {
            out.add(new IndustryOptionData("Manage PowerGen Grid", GRID_ID, ind, this));
        } else if (FoundationsBastion.INDUSTRY_ID.equals(ind.getId())) {
            out.add(new IndustryOptionData("Open Bastion Security Terminal", BASTION_ID, ind, this));
        }
        return out.isEmpty() ? null : out;
    }

    @Override
    public void createTooltip(IndustryOptionData data, TooltipMakerAPI tooltip, float width) {
        if (data == null || tooltip == null) return;
        if (TECH_ID.equals(data.id)) {
            tooltip.addPara("Open the Tech Foundry: fabricate Foundations Remnant artifacts using Foundations Tokens and cargo materials.", 0f);
        } else if (DOMAIN_ID.equals(data.id)) {
            tooltip.addPara("Open the Domain Foundry: replicate known Domain artifacts using stockpiled commodities (costs tunable in LunaLib).", 0f);
        } else if (GRID_ID.equals(data.id)) {
            tooltip.addPara("Adjust PowerGen boost levels to increase grid power and production at the cost of upkeep.", 0f);
        } else if (BASTION_ID.equals(data.id)) {
            tooltip.addPara("Adjust Bastion security and power or eliminate local Pather cells.", 0f);
        }
    }

    @Override
    public void optionSelected(IndustryOptionData data, DialogCreatorUI ui) {
        if (data == null || data.ind == null || ui == null) return;
        MarketAPI market = data.ind.getMarket();
        SectorEntityToken entity = market != null ? market.getPrimaryEntity() : null;
        if (entity == null && Global.getSector() != null && Global.getSector().getPlayerFleet() != null) {
            entity = Global.getSector().getPlayerFleet();
        }
        if (entity == null) return;
        if (TECH_ID.equals(data.id)) {
            ui.showDialog(FoundationsNativeCraftPanel.PANEL_W, FoundationsNativeCraftPanel.PANEL_H,
                    new FoundationsNativeCraftTerminalDelegate(market, FoundationsNativeCraftPanel.Mode.TECH));
        } else if (DOMAIN_ID.equals(data.id)) {
            ui.showDialog(FoundationsNativeCraftPanel.PANEL_W, FoundationsNativeCraftPanel.PANEL_H,
                    new FoundationsNativeCraftTerminalDelegate(market, FoundationsNativeCraftPanel.Mode.DOMAIN));
        } else if (GRID_ID.equals(data.id)) {
            ui.showDialog(PowerGenManagementDialog.WIDTH, PowerGenManagementDialog.HEIGHT,
                    new PowerGenManagementDialog(market));
        } else if (BASTION_ID.equals(data.id)) {
            ui.showDialog(BastionSecurityDialog.WIDTH, BastionSecurityDialog.HEIGHT,
                    new BastionSecurityDialog(market));
        }
    }
}