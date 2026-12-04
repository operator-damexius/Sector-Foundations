# Sector Foundations

**Version 1.4.4** for Starsector `0.98a`
**Jar:** `jars/Sector_Foundations.jar`

Foundational high-tech infrastructure: **8 industries** (incl. **Foundations Forge** `industries/FoundationsForge.java:1`, **Foundations Bastion** `industries/FoundationsBastion.java:1`, **PowerGen** `industries/PowerGen.java:1`), 8 special items, 1 submarket, 1 condition, full LunaLib/Network synergy.

## Features
- **Arc Fusion Recycler** `industries.csv:2` â€” `metals + supplies + fuel`, pollution shunt via `Coronal Portal`, `Matter Converter` item.
- **Fundamental Purification Plant** `industries/FundamentalPurifier.java:24` â€” ore abundance scaling (`+2 ultrarich`), `Plasma Core` item.
- **Foundational Agrodome** `industries/FoundationalAgrodome.java:26` â€” food by farmland + `Biospores` `+5`, seeds `Alien Life` `AlienLife.java:14` (`+1 stability/+5% income`).
- **Subspace Transaction Node** `industries/SubspaceTransactionNode.java:38` â€” flat `15000*size/3` capped `35000` (`LunaSettings.csv:26`), `Quantum Router` +20% accessibility, `Foundations Industrial Market` `submarkets/FoundationsSubmarketPlugin.java:86`.
- **Catalytic Biomass Reactor** â€” volatiles/organs, `Genesis Core` `+2`.
- **Foundations Forge** `industries/FoundationsForge.java:1` â€” `size 4+` heavy line `supplies + heavy_machinery`, accepts `matter_converter`/`nanoforges`, pollution/networked.
- **PowerGen** â€” manage boost levels from a functional generator's industry menu to increase grid power and powered base production at the cost of upkeep. Boost values and demand scaling are adjustable in LunaLib. See [Energy Grid](docs/EnergyGrid.md).

All industries participate in **Foundations Network** `campaign/FoundationsNetwork.java:1` (`2+ +2% access` per extra, `3+ +5% income` & `+1 stab`, `5-6 â†’ +2 stab`).

## Ships
- **Storm** `data/hulls/ship_data.csv:3` â€” `foundations_storm` frigate, High Tech, `drone_strike` system. Quantum storage (cargo `20000`, fuel `20000`), quantum speed (top speed `300`, accel `350`, max burn `16`), both `foundations_storm_Attack` and `foundations_storm_Starting` variants carry the `foundations_quantum_power` hullmod. Tagged `rare_bp, hist1t, merc, ind`.

## Hullmods
- **Foundations Quantum Power** `data/hullmods/hull_mods.csv:2` â€” `foundations_quantum_power`. Weapons fire 2Ã— faster (energy/ballistic/missile RoF mult `2f`); engine more powerful (+75 su/s max speed, +100 acceleration, +75 deceleration). Script: `data.scripts.hullmods.FoundationsQuantumPower`.

## Crafting (Forge industry terminal)
Click the Foundations Forge in the colony screen â†’ `Open Tech Foundry` (Remnant artifacts, API-extensible via `FoundationsRecipeAPI`) or `Open Domain Foundry` (vanilla Domain items). The 900x560 terminal shows each item's icon, function, provenance and colour-coded requirements, with hover tooltips. Luna-tunable costs, null-safe, starter `foundations_biospores` granted `SectorFoundationsPlugin` `onNewGameAfterProcGen`. No hotbar abilities (old ones auto-removed on load).

## LunaLib Settings (`data/config/LunaSettings.csv:1`)
General/System: pollution, alien life, restock, network. Balance: agro/purifier/subspace cap. Crafting: 5Ã— enable + costs. System: network toggle/access.

## Installation
1. Enable in launcher (requires LunaLib). Optional: LazyLib, MagicLib, Nexerelin, GraphicsLib.
2. Check `enabled_mods.json` includes `sector_foundations`.
3. Restart â€” verify `1.4.4` in mod list, then click a functional Forge for the foundry terminal.

## Changes
Full audit in [CHANGELOG.md](CHANGELOG.md). Forge `FoundationsForge.java:1`, Bastion `FoundationsBastion.java:1`, PowerGen `PowerGen.java:1`, Intel `FoundationsSupplyIntel.java:1`, FleetFactory `FoundationsFleetFactory.java:1`, API `src/data/scripts/api/` (Registry/Recipe/Network/Event/Tooltip/RecipeCondition). Hullmods (Shielded Dome, Network Uplink) and weapon (`foundations_arc`) are included from Batch 11. Bar event and MagicLib bounties were removed in Build 13.

**Known issue:** `mod_info.json` `versionURL` points to a GitHub raw URL that currently returns 404. Version checker will log an error on launch until the file is hosted or the URL is removed.

## Codex
`data/strings/descriptions.csv:1` covers 8 industries `INDUSTRY`, `AlienLife` `PLANET`, 7 items `RESOURCE`. `special_items.csv:2` tiered `60k-250k` `1000` stack `codex_unlockable`.

## For Modders (API)
```java
// 1. Guard everything:
if (Global.getSettings().getModManager().isModEnabled("sector_foundations")) {
    // 2. Register industry (power cost, network member):
    data.scripts.api.FoundationsRegistryAPI.register("my_industry", 1, true);
    // 3. Add Foundry recipe (with optional condition gate):
    data.scripts.api.FoundationsRecipe r = new data.scripts.api.FoundationsRecipe(
        "my_item", "My Item", "metals", 100, "heavy_machinery", 10);
    r.condition = market -> market != null && market.getSize() >= 4; // example: size 4+ only
    data.scripts.api.FoundationsRecipeAPI.addRecipe(r);
    // 4. Query Node income:
    float income = data.scripts.api.FoundationsEconomyAPI.getNodeIncome(market);
    // 5. Listen for network/brownout events:
    data.scripts.api.FoundationsEventAPI.addListener(e -> { /* e.type, e.market */ });
    // 6. Version check: data.scripts.api.FoundationsAPI.getVersion() // "1.4.4"
}
```
APIs in `src/data/scripts/api/`: `FoundationsAPI` (version), `FoundationsRegistryAPI`, `FoundationsRecipeAPI`, `FoundationsRecipeCondition` (recipe gate), `FoundationsNetworkAPI`, `FoundationsEventAPI`, `FoundationsTooltipAPI`, `FoundationsSupportAPI` (ground/fleet support), `FoundationsEconomyAPI` (network income/access/stability formulas + upkeep/power queries + node income), `FoundationsConditionsAPI` (pollution refcount + alien life).

Full add-on guide: [docs/ModderReference.md](docs/ModderReference.md).

GUI reference: Starsector GUI system tutorial - moved out of mod root; not included here.

## Testing
See `CHANGELOG.md` Testing Checklist â€” habitable pollution shunt, network 5x, purifier ore bonus, drop groups `rare_tech_low`.
