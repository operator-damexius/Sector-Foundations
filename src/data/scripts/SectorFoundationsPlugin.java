package data.scripts;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.comm.IntelInfoPlugin;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.impl.campaign.econ.impl.ItemEffectsRepo;
import data.scripts.campaign.FoundationsEconomyListener;
import data.scripts.campaign.FoundationsFoundryOptionProvider;
import data.scripts.campaign.FoundationsNetwork;
import com.fs.starfarer.api.util.Misc;
import data.scripts.items.BastionCoreItemEffect;
import data.scripts.items.BiosporesItemEffect;
import data.scripts.items.ConverterItemEffect;
import data.scripts.items.ForgeMatrixItemEffect;
import data.scripts.items.GenesisCoreItemEffect;
import data.scripts.items.OverloadCoreItemEffect;
import data.scripts.items.MetalworksItemEffect;
import data.scripts.items.RouterItemEffect;

public class SectorFoundationsPlugin extends BaseModPlugin {

    public static final String MOD_ID = "sector_foundations";

    @Override
    public void onApplicationLoad() {
        if (!lunalib.lunaRefit.LunaRefitManager.hasButtonOfClass(data.scripts.ui.HybridComputerRefitButton.class)) {
            lunalib.lunaRefit.LunaRefitManager.addRefitButton(new data.scripts.ui.HybridComputerRefitButton());
        }
        data.scripts.api.FoundationsRecipeAPI.initDefaults();
        // Registry: ensure defaults registered (static block does it, but explicit for clarity)
        data.scripts.api.FoundationsRegistryAPI.getAll(); // init
        ItemEffectsRepo.ITEM_EFFECTS.put("foundations_biospores", new BiosporesItemEffect("foundations_biospores"));
        ItemEffectsRepo.ITEM_EFFECTS.put("foundations_plasma_core", new MetalworksItemEffect("foundations_plasma_core"));
        ItemEffectsRepo.ITEM_EFFECTS.put("foundations_quantum_router", new RouterItemEffect("foundations_quantum_router"));
        ItemEffectsRepo.ITEM_EFFECTS.put("foundations_matter_converter", new ConverterItemEffect("foundations_matter_converter"));
        ItemEffectsRepo.ITEM_EFFECTS.put("foundations_genesis_core", new GenesisCoreItemEffect("foundations_genesis_core"));
        ItemEffectsRepo.ITEM_EFFECTS.put("foundations_bastion_core", new BastionCoreItemEffect("foundations_bastion_core"));
        ItemEffectsRepo.ITEM_EFFECTS.put("foundations_forge_matrix", new ForgeMatrixItemEffect("foundations_forge_matrix"));
        ItemEffectsRepo.ITEM_EFFECTS.put("foundations_overload_core", new OverloadCoreItemEffect("foundations_overload_core"));
    }

    @Override
    public void onGameLoad(boolean newGame) {
        data.scripts.api.FoundationsEventAPI.resetTransitions();
        if (Global.getSector().getEconomy() != null) {
            for (MarketAPI market : Global.getSector().getEconomy().getMarketsCopy()) {
                if (market != null) data.scripts.industries.FoundationsBastion.restoreLegacyConditions(market);
            }
        }
        // Event API: vanilla intel popup when NETWORK_5 (full city) or BROWNOUT
        // Guarded by a sector-memory flag (not a static) so it survives save loads correctly.
        if (!Global.getSector().getMemoryWithoutUpdate().getBoolean("$foundations_event_listener_added")) {
            try { data.scripts.api.FoundationsEventAPI.addListener(event -> {
                if (event.type == data.scripts.api.FoundationsEventAPI.Type.NETWORK_5 && event.market != null && event.market.isPlayerOwned()) {
                    Global.getSector().getCampaignUI().addMessage("Foundations network at full strength on " + event.market.getName() + " (5 linked) - Colony is a shining example for mankind.", Misc.getPositiveHighlightColor());
                    // Optional: add intel (once per market - the event can refire after a load)
                    try {
                        boolean exists = false;
                        for (IntelInfoPlugin entry : Global.getSector().getIntelManager().getIntel(data.scripts.campaign.intel.FoundationsSupplyIntel.class)) {
                            if (entry instanceof data.scripts.campaign.intel.FoundationsSupplyIntel
                                    && ((data.scripts.campaign.intel.FoundationsSupplyIntel) entry).getMarket() == event.market) {
                                exists = true;
                                break;
                            }
                        }
                        if (!exists) {
                            Global.getSector().getIntelManager().addIntel(new data.scripts.campaign.intel.FoundationsSupplyIntel(event.market));
                        }
                    } catch (Exception e) {
                        Global.getLogger(getClass()).warn("Failed to add Foundations supply intel.", e);
                    }
                }
            });
                Global.getSector().getMemoryWithoutUpdate().set("$foundations_event_listener_added", true);
            } catch (Exception e) {
                Global.getLogger(getClass()).warn("Failed to register the Foundations event listener.", e);
            }
        }
        // Persistent Intel entry documenting the Foundations Network (added once per save)
        try {
            if (!Global.getSector().getIntelManager().hasIntelOfClass(data.scripts.campaign.intel.FoundationsNetworkIntel.class)) {
                Global.getSector().getIntelManager().addIntel(new data.scripts.campaign.intel.FoundationsNetworkIntel(), true);
            }
        } catch (Exception e) {
            Global.getLogger(getClass()).warn("Failed to register the Foundations network intel.", e);
        }
        // Migration: remove old hotbar craft abilities (foundry moved into the Forge industry terminal)
        String[] oldAbilities = {
            "foundations_craft_biospores",
            "foundations_craft_plasma_core",
            "foundations_craft_quantum_router",
            "foundations_craft_matter_converter",
            "foundations_craft_genesis",
            "foundations_craft_foundations_tech",
            "foundations_craft_domain_foundry"
        };
        try {
            java.util.Set<String> abs = Global.getSector().getCharacterData().getAbilities();
            for (String oldId : oldAbilities) abs.remove(oldId);
        } catch (Exception e) {
            Global.getLogger(getClass()).warn("Failed to remove legacy Foundations craft abilities.", e);
        }

        // System: ensure network bonus persists across external market changes (console, deciv, etc.)
        if (!Global.getSector().getListenerManager().hasListenerOfClass(FoundationsEconomyListener.class)) {
            Global.getSector().getListenerManager().addListener(new FoundationsEconomyListener(), true);
        }
        // Industry terminal: Forge foundry options (Tech + Domain) in the colony screen
        if (!Global.getSector().getListenerManager().hasListenerOfClass(FoundationsFoundryOptionProvider.class)) {
            Global.getSector().getListenerManager().addListener(new FoundationsFoundryOptionProvider(), true);
        }
        // Save migration: refresh network for pre-1.4.1 saves (cost/pollution/network changes)
        try {
            String curVer = data.scripts.api.FoundationsAPI.VERSION;
            String saved = Global.getSector().getMemoryWithoutUpdate().getString("$foundations_version");
            if (!curVer.equals(saved)) {
                if (Global.getSector().getEconomy() != null) {
                    for (MarketAPI m : Global.getSector().getEconomy().getMarketsCopy()) {
                        // Only player-owned colonies receive the network bonus
                        if (m != null && m.isPlayerOwned()) FoundationsNetwork.apply(m);
                    }
                }
                Global.getSector().getMemoryWithoutUpdate().set("$foundations_version", curVer);
            }
        } catch (Exception e) {
            Global.getLogger(getClass()).warn("Failed to refresh Foundations network data for this save.", e);
        }
        // Migration: existing saves get the Foundations Cache now that it can actually spawn.
        spawnFoundationsCache();
    }

    @Override
    public void onNewGameAfterEconomyLoad() {
        if (Global.getSector() != null && !Global.getSector().getListenerManager().hasListenerOfClass(FoundationsEconomyListener.class)) {
            Global.getSector().getListenerManager().addListener(new FoundationsEconomyListener(), true);
        }
        if (Global.getSector() != null && !Global.getSector().getListenerManager().hasListenerOfClass(FoundationsFoundryOptionProvider.class)) {
            Global.getSector().getListenerManager().addListener(new FoundationsFoundryOptionProvider(), true);
        }
    }

    @Override
    public void onNewGameAfterProcGen() {
        // Integration: starter package - give new players one Biospore to showcase Foundations (Nexerelin-safe)
        try {
            if (Global.getSector() != null && Global.getSector().getPlayerFleet() != null
                    && Global.getSector().getPlayerFleet().getCargo() != null) {
                // Avoid duplicating if proc-gen re-runs
                if (!Global.getSector().getMemoryWithoutUpdate().getBoolean("$foundations_starter_given")) {
                    Global.getSector().getPlayerFleet().getCargo().addSpecial(new SpecialItemData("foundations_biospores", null), 1);
                    Global.getSector().getMemoryWithoutUpdate().set("$foundations_starter_given", true);
                }
            }
        } catch (Exception e) {
            Global.getLogger(getClass()).warn("Failed to grant the Foundations starter biospores.", e);
        }

        // Procgen: seed one Foundations Cache derelict in a random derelict system
        spawnFoundationsCache();
    }

    /**
     * Places a single salvageable Foundations Cache in a derelict/ruins system.
     * Guarded by sector memory so it runs once per save. Also called on load so
     * existing saves get the cache after the entity-type fix.
     */
    private void spawnFoundationsCache() {
        try {
            if (Global.getSector() == null || Global.getSector().getMemoryWithoutUpdate().getBoolean("$foundations_cache_spawned")) return;
            for (com.fs.starfarer.api.campaign.StarSystemAPI sys : Global.getSector().getStarSystems()) {
                if (sys.hasTag("theme_derelict") || sys.hasTag("theme_ruins")) {
                    com.fs.starfarer.api.campaign.SectorEntityToken star = sys.getStar();
                    if (star == null && !sys.getPlanets().isEmpty()) star = sys.getPlanets().get(0);
                    if (star == null) continue;
                    // cargo_pod_special is a vanilla salvageable entity type; the old
                    // "derelict_cache" id does not exist and silently failed to spawn.
                    com.fs.starfarer.api.campaign.SectorEntityToken cache = sys.addCustomEntity(
                            "foundations_cache_" + sys.getId(), "Foundations Cache", "cargo_pod_special", "neutral");
                    if (cache == null) continue;
                    cache.setCircularOrbitPointingDown(star, (float)(30 + Math.random()*30), 400f + (float)(Math.random()*200), 90f);
                    com.fs.starfarer.api.campaign.CargoAPI cargo = cache.getCargo();
                    if (cargo != null) {
                        cargo.addSpecial(new SpecialItemData("foundations_plasma_core", null), 1);
                        cargo.addSpecial(new SpecialItemData("foundations_quantum_router", null), 1);
                        cargo.addCommodity("metals", 200);
                    }
                    cache.getMemoryWithoutUpdate().set("$foundations_cache", true);
                    Global.getSector().getMemoryWithoutUpdate().set("$foundations_cache_spawned", true);
                    break;
                }
            }
        } catch (Exception e) {
            Global.getLogger(getClass()).warn("Failed to spawn the Foundations cache.", e);
        }
    }

    @Override
    public void onNewGameAfterTimePass() {
        // Nexerelin / MagicLib compatibility: log presence without hard dependency
        if (Global.getSettings().getModManager().isModEnabled("nexerelin")) {
            Global.getLogger(this.getClass()).info("Sector Foundations: Nexerelin detected - colony expenses and market filters compatible.");
        }
        if (Global.getSettings().getModManager().isModEnabled("MagicLib")) {
            Global.getLogger(this.getClass()).info("Sector Foundations: MagicLib detected - bounties will consider Foundations markets.");
        }
    }
}