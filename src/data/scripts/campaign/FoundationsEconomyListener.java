package data.scripts.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.listeners.EconomyTickListener;

public class FoundationsEconomyListener implements EconomyTickListener {

    @Override
    public void reportEconomyTick(int iterIndex) {
        if (Global.getSector() == null || Global.getSector().getEconomy() == null) return;
        FoundationsNetwork.applyToAllMarkets();
    }

    @Override
    public void reportEconomyMonthEnd() {
        // Ensure network cleaned on month end as well
        reportEconomyTick(0);
    }
}
