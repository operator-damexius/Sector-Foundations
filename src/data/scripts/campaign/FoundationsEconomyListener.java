package data.scripts.campaign;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.campaign.listeners.EconomyTickListener;

public class FoundationsEconomyListener implements EconomyTickListener {

    @Override
    public void reportEconomyTick(int iterIndex) {
        if (Global.getSector() == null || Global.getSector().getEconomy() == null) return;
        // Empire-wide count: bonus based on total linked Foundations industries across player's empire
        int count = FoundationsNetwork.getCountEmpireWide();
        for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
            if (market == null || !market.isPlayerOwned()) continue;
            if (count >= 2) {
                FoundationsNetwork.apply(market);
            } else if (market.getMemoryWithoutUpdate().contains(FoundationsNetwork.MEM_KEY)) {
                FoundationsNetwork.unapply(market);
            }
        }
    }

    @Override
    public void reportEconomyMonthEnd() {
        // Ensure network cleaned on month end as well
        reportEconomyTick(0);
    }
}
