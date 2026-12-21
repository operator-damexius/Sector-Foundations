package data.scripts.api;

import com.fs.starfarer.api.campaign.econ.MarketAPI;
import data.scripts.util.FoundationsLog;
import java.util.ArrayList;
import java.util.List;

/**
 * EVENT API - Let other mods react to your city events
 * Vanilla-style: simple enum + listener, no heavy framework
 *
 * Events:
 *   NETWORK_2/3/5 - when network hits thresholds (+access/stability)
 *   POWERGEN_ENERGY_BUILT/REMOVED - when PowerGen tier is built/removed
 *
 * Usage for other mods:
 *   FoundationsEventAPI.addListener(event -> {
 *       if (event.type == FoundationsEventAPI.Type.NETWORK_5) {
 *           Global.getSector().getCampaignUI().addMessage("City fully linked!");
 *       }
 *   });
 *
 * For you: fire events in FoundationsNetwork.apply() and PowerGen.apply()
 */
public class FoundationsEventAPI {

    public enum Type {
        NETWORK_2,      // 2 linked -> +access
        NETWORK_3,      // 3 linked -> +1 stability
        NETWORK_5,      // 5 linked -> +2 stability
        NETWORK_LOST,   // dropped below 2
        POWERGEN_ENERGY_BUILT,
        POWERGEN_ENERGY_REMOVED
    }

    public static class Event {
        public final Type type;
        public final MarketAPI market;
        public final int networkCount;
        public final int powerSupplied;
        public final int powerDemanded;
        public Event(Type type, MarketAPI market, int count, int sup, int dem) {
            this.type = type; this.market = market; this.networkCount = count;
            this.powerSupplied = sup; this.powerDemanded = dem;
        }
    }

    public interface Listener {
        void onEvent(Event event);
    }

    private static final List<Listener> LISTENERS = new ArrayList<>();
    // memory to avoid firing same event every frame
    private static final java.util.Map<String, Type> LAST_NETWORK = new java.util.HashMap<>();

    public static void addListener(Listener l) { if (l != null) LISTENERS.add(l); }
    public static void removeListener(Listener l) { LISTENERS.remove(l); }

    /** Forget remembered network states (called on game load so a previous save's state can't suppress events). */
    public static void resetTransitions() { LAST_NETWORK.clear(); }

    public static void fire(Type type, MarketAPI market) {
        int count = 0;
        try {
            count = data.scripts.campaign.FoundationsNetwork.getCount(market);
        } catch (Exception ex) {
            FoundationsLog.warnOnce("event.count", "Failed to count network facilities for event.", ex);
        }
        Event e = new Event(type, market, count, 0, 0);
        for (Listener l : new ArrayList<>(LISTENERS)) {
            try { l.onEvent(e); } catch (Exception ex) {
                FoundationsLog.warn("Foundations event listener threw an exception.", ex);
            }
        }
    }

    // Helpers to fire only on transition - call from apply()
    public static void checkNetworkTransition(MarketAPI market) {
        if (market == null) return;
        String key = market.getId();
        int count = data.scripts.campaign.FoundationsNetwork.getCountEmpireWide();
        Type cur;
        if (count >= 5) cur = Type.NETWORK_5;
        else if (count >= 3) cur = Type.NETWORK_3;
        else if (count >= 2) cur = Type.NETWORK_2;
        else cur = Type.NETWORK_LOST;
        Type last = LAST_NETWORK.get(key);
        if (last != cur) {
            LAST_NETWORK.put(key, cur);
            fire(cur, market);
        }
    }
}
