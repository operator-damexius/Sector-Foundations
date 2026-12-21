# Sector Foundations

**Version 1.4.5** for Starsector `0.98a`
**Jar:** `jars/Sector_Foundations.jar`

Foundational high-tech infrastructure: **8 industries** (incl. **Forge Works** `industries/ForgeWorks.java:1`, **Foundations Bastion** `industries/FoundationsBastion.java:1`, **PowerGen** `industries/PowerGen.java:1`), 8 special items, 1 submarket, 1 condition, full LunaLib/Network synergy.

## Features
- **Arc Fusion Recycler** `industries.csv:2` â€” `metals + supplies + fuel`, pollution shunt via `Coronal Portal`, `Matter Converter` item.
- **Metalworks** `industries/MetalWorks.java:24` â€” ore abundance scaling (`+2 ultrarich`), `Plasma Core` item.
- **Foundational Agrodome** `industries/FoundationalAgrodome.java:26` â€” food by farmland + `Biospores` `+5`, seeds `Alien Life` `AlienLife.java:14` (`+1 stability/+5% income`).
- **Subspace Transaction Node** `industries/SubspaceTransactionNode.java:38` â€” flat `15000*size/3` capped `35000` (`LunaSettings.csv:26`), `Quantum Router` +20% accessibility.
- **Catalytic Biomass Reactor** â€” volatiles/organs, `Genesis Core` `+2`.
- **Forge Works** `industries/ForgeWorks.java:1` â€” `size 4+` heavy line `supplies + heavy_machinery`, accepts `matter_converter`/`nanoforges`, pollution/networked.
- **Bastion Security Terminal** â€” open it from a functional player-owned Bastion. Security levels 0-3 add up to +3 stability; power levels 0-3 increase ground defense and fleet support by up to 75%. Each level adds 25% of Bastion base upkeep. Power is independent of PowerGen. The terminal can eliminate existing Pather cells; new cells may later form. Vanilla improvements remain separate.
- **PowerGen** â€” manage boost levels from a functional generator's industry menu to increase grid power and powered base production at the cost of upkeep. Boost values and demand scaling are adjustable in LunaLib. See [Energy Grid](docs/EnergyGrid.md).

All industries participate in **Foundations Network** `campaign/FoundationsNetwork.java:1` (`2+ +2% access` per extra, `3+ +5% income` & `+1 stab`, `5-6 â†’ +2 stab`).

## Ships
- **Storm** `data/hulls/ship_data.csv:3` â€” `foundations_storm` frigate, High Tech, `drone_strike` system. Quantum storage (cargo `20000`, fuel `20000`), quantum speed (top speed `300`, accel `350`, max burn `16`), with the `foundations_quantum_power` Block Box hullmod built in. Tagged `rare_bp, hist1t, merc, ind`.
- **Herald** `data/hulls/ship_data.csv:4` â€” `foundations_herald` battlecarrier with Hybrid Rangefinder Computer built in, and Resonance Cascade with Shrouded-inspired crimson and cloud effects. Cascade charges for 2 seconds and regenerates one charge per 20 seconds at base rate; the AI uses it aggressively against eligible enemies within 4000 su. GraphicsLib is required.

## Hullmods
- **Block Box** `data/hullmods/hull_mods.csv:2` â€” `foundations_quantum_power`. Size-scaled weapon package: up to 2Ã— rate of fire, +25% projectile speed, -25% recoil, +35% autofire accuracy, and +75/+100/+75 su/s maximum speed/acceleration/deceleration. Script: `data.scripts.hullmods.BlockBox`.
- **Hybrid Rangefinder Computer** â€” Herald-only. Includes the Block Box bonuses and +1000 base range for all weapons, +50% projectile and missile speed, missile acceleration, weapon turn rate, and autofire target leading. In Refit, open **Additional Options** near the ordnance points display and select **Hybrid Computer**. Choose one extra profile: Range (+500 base range, the default), Firepower (+50% weapon rate of fire), or Mobility (+50 top speed and +50% acceleration/deceleration). Profiles are saved with the ship variant. Missile flight time still limits actual reach.

## Crafting (Forge industry terminal)
Click the Forge Works in the colony screen â†’ `Open Tech Foundry` (Remnant artifacts, API-extensible via `FoundationsRecipeAPI`) or `Open Domain Foundry` (vanilla Domain items). Select an item and press **A** or click Fabricate; unavailable recipes cannot be fabricated. The 900x560 terminal shows each item's icon, function, provenance and colour-coded requirements, with hover tooltips. Luna-tunable costs, null-safe, starter `foundations_biospores` granted `SectorFoundationsPlugin` `onNewGameAfterProcGen`. No hotbar abilities (old ones auto-removed on load).

## LunaLib Settings (`data/config/LunaSettings.csv:1`)
General/System: pollution, alien life, restock, network. Balance: agro/metalworks/subspace cap. Crafting: 5Ã— enable + costs. System: network toggle/access.

## Installation
1. Enable in launcher (requires LunaLib, NativeUI and GraphicsLib). Optional: LazyLib, MagicLib, Nexerelin.
2. Check `enabled_mods.json` includes `sector_foundations`.
3. Restart â€” verify `1.4.5` in mod list, then click a functional Forge for the foundry terminal.

## Changes
Full audit in [CHANGELOG.md](CHANGELOG.md). Forge `ForgeWorks.java:1`, Bastion `FoundationsBastion.java:1`, PowerGen `PowerGen.java:1`, Intel `FoundationsSupplyIntel.java:1`, API `src/data/scripts/api/` (Registry/Recipe/Network/Event/Tooltip/RecipeCondition). Bar event and MagicLib bounties were removed in Build 13.

## Codex
`data/strings/descriptions.csv:1` covers 8 industries `INDUSTRY`, `AlienLife` `PLANET`, 8 items `RESOURCE`. `special_items.csv:2` tiered `60k-250k` `1000` stack `codex_unlockable`.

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
    // 6. Version check: data.scripts.api.FoundationsAPI.getVersion() // "1.4.5"
}
```
APIs in `src/data/scripts/api/`: `FoundationsAPI` (version), `FoundationsRegistryAPI`, `FoundationsRecipeAPI`, `FoundationsRecipeCondition` (recipe gate), `FoundationsNetworkAPI`, `FoundationsEventAPI`, `FoundationsTooltipAPI`, `FoundationsSupportAPI` (ground/fleet support), `FoundationsEconomyAPI` (network income/access/stability formulas + upkeep/power queries + node income), `FoundationsConditionsAPI` (pollution refcount + alien life).

Full add-on guide: [docs/ModderReference.md](docs/ModderReference.md).

GUI reference: Starsector GUI system tutorial - moved out of mod root; not included here.

## Testing
See `CHANGELOG.md` Testing Checklist â€” habitable pollution shunt, network 5x, metalworks ore bonus, drop groups `rare_tech_low`.
