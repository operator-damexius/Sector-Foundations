# Sector Foundations - Full Update Changelog

**Version:** `1.4.7`
**Game:** `0.98.5a-RC9`
**Jar:** `154140` bytes (70 classes, 8 industries, Luna 4 tabs, NativeUI port)
**Date:** 2026-12-21

## 41. Version Checker support, code-quality and performance pass (2026-12-21)
- **Fix:** added `data/config/version/version_files.csv` listing `Sector_Foundations.version` - Version Checker only reads `.version` files listed there, so the mod was reported as unsupported.
- **Compat:** `.version` gained `changelogURL` (plain-text `changelog.txt`) and a direct `directDownloadURL`, used by LunaLib's bundled version checker and TriOS.
- **Code quality:** the six Foundations industries that hardcoded energy demand `4` now use `PowerGen.ENERGY_PER_INDUSTRY` / `ENERGY_COMMODITY_ID`.
- **Code quality:** Subspace Node income defaults (`20000` / `35000`) and the Luna lookup now live once in `SubspaceTransactionNode`; `FoundationsEconomyAPI.getNodeIncome()` delegates to it and includes the energy-grid ratio like the industry does.
- **Code quality:** removed dead `PowerGen.invalidateEnergyCache()`.
- **Performance:** PowerGen boost settings and the tooltip energy toggle are read through `LunaCache` instead of hitting `LunaSettings` every tooltip frame; the toggle is now null-safe when LunaLib is disabled.
- **Compat:** declared game version aligned to `0.98.5a-RC9` (the installed Starsector build) in `mod_info.json` and `.version`.
- **Docs:** corrected Storm ship stats, Herald cascade range (`3000` su) and the Block Box flux bonus in the README; Energy Grid doc lists power modifiers and demand formula.
- **Version:** `1.4.6` -> `1.4.7` (`mod_info.json`, `Sector_Foundations.version`, `FoundationsAPI`).
- **Build:** recompiled 51 `.java` -> 70 `.class`, repacked the jar at 154,140 bytes.

## 40. API income sync, docs cleanup, version checker (2026-12-21)
- **Fix:** `FoundationsEconomyAPI.getNodeIncome()` used stale values (`15000` base, `size/3`). It now matches `SubspaceTransactionNode` (`foundations_subspace_income` default `20000`, `size/2`, capped by `foundations_subspace_max`).
- **Fix:** `Sector_Foundations.version` had an empty `masterVersionFile`, so Version Checker had nothing to fetch. It now points at this repository's `.version` on `main`, with `directDownloadURL` set to the releases page.
- **Fix:** added `data/config/version/version_files.csv` listing `Sector_Foundations.version` - Version Checker only reads `.version` files listed there, so the mod was reported as unsupported.
- **Docs:** fixed mojibake in `README.md`, removed stale `file:line` references, corrected the Subspace Node description and the LunaLib settings summary; `docs/EnergyGrid.md` now lists the concrete power modifiers and the demand formula.
- **Tooling:** removed dead `g:\` library entries from `.vscode/settings.json`.
- **Version:** `1.4.5` -> `1.4.6` (`mod_info.json`, `Sector_Foundations.version`, `FoundationsAPI`).
- **Build:** recompiled 51 `.java` -> 70 `.class`, repacked the jar at 154,212 bytes.

## 39. Domain Foundry costs, live craft toggles, network intel (2026-12-17)
- **Balance fix:** The Domain Foundry replicated artifacts for **free** (no material cost and no gate) after the NativeUI port - a pristine nanoforge or hypershunt tap could be taken on day one. Domain recipes now charge the same Luna-tunable commodities as the legacy industry dialog (`foundations_domain_*` keys), so `FoundationsNativeCraftPanel` and `ForgeWorksDomainDialog` agree.
- **Fix:** The `foundations_enable_crafting*` Luna toggles were defined but never read. `FoundationsRecipeAPI.getRecipes()` now filters out disabled built-in recipes, and Bastion Core / Forge Matrix / Overload Core gained their own toggles.
- **Fix:** `foundations_domain_enable` was only honored by the legacy dialog. The NativeUI Domain Foundry now hides its catalogue when Domain crafting is disabled.
- **Fix:** `NETWORK_5` can refire after `FoundationsEventAPI.resetTransitions()` on load, re-adding a supply intel entry every time. The listener now detects an existing `FoundationsSupplyIntel` for the same market before adding another.
- **Fix:** Version-migration loop used `m == null || m.isPlayerOwned()` and could call `FoundationsNetwork.apply(null)`, aborting the rest of the loop. Now `m != null && m.isPlayerOwned()`.
- **New:** Persistent `FoundationsNetworkIntel` entry: linked-facility count, live accessibility/income/stability bonuses, thresholds, and the player's Foundations markets. It is registered once per save and is the "See Intel" target referenced by the Alien Life tooltip.
- **Content:** The Herald's standard variant now carries 4 wings (2 Wasp, 2 Terminator) instead of launching its four bays empty.
- **Fix:** The procgen Foundations Cache used the non-existent vanilla entity type `derelict_cache`, so it never spawned. It now uses the salvageable `cargo_pod_special` pod, null-guards its cargo, and is also attempted on load so existing saves receive it once.
- **Cleanup:** Removed the dead `foundations_restock_days` Luna setting (the submarket was removed in build 24).
- **Docs:** README no longer references the removed submarket, `FoundationsFleetFactory`, Shielded Dome/Network Uplink hullmods or the unpublished `foundations_arc` weapon; item count corrected to 8.
- **Version:** `1.4.4` -> `1.4.5` (`mod_info.json`, `Sector_Foundations.version`, `FoundationsAPI`).
- **Build:** recompiled 50 `.java` -> 69 `.class`, repacked the jar at 150,236 bytes.

## 39. Herald balance pass (2026-12-17)
- **Combat stats:** brought the Herald back into strong-but-fair capital range - hitpoints `12000 -> 16000`, armor `3600 -> 1600`, max flux `90000 -> 68000`, flux dissipation `1000 -> 3300`, max speed `20 -> 30`, shield efficiency `0.1 -> 0.55`, shield upkeep `0.06 -> 0.55`. The old armor/shield values were 2-10x outside every vanilla capital; flux is deliberately left high by request.
- **Combat readiness:** peak CR time stays strong at `1200s` (vanilla capitals are 600-720), CR loss/sec `1 -> 0.25`, CR to deploy `60 -> 20`, CR/day `0.5 -> 4`.
- **Logistics:** supplies/rec `0.25 -> 50` and supplies/mo `8 -> 50` (both were nonsensical for a capital); max burn kept very high at `20` by request.
- Kept the ship's identity: 4 fighter bays, Hybrid Rangefinder Computer, Resonance Cascade.
- **Resonance Cascade:** range `4000 -> 3000`, arcs per target `25 -> 12`, hull damage `1000 -> 600`, EMP `100000 -> 40000`. The burst now grounds every enemy in range - `forceOverload(4s)` plus engine flameout - and cuts them to `50%` of their remaining hitpoints.

## 38. Housekeeping: stray backup, build script, stale artifacts (2026-12-17)
- **Cleanup:** removed stray `data/hulls/foundations_herald.ship.bak` (stale backup, missing the Quantum Power hullmod; current hull kept).
- **Fix:** `build/repack.ps1` failed to find `jar.exe` on machines where `javac` resolves to the Oracle javapath shim (which has no `jar.exe`). It now prefers `jar.exe` on PATH, then `$env:JAVA_HOME`, then the newest JDK under Program Files, then javac's own folder.
- **Cleanup:** removed stale `build/sources.txt` (absolute paths) and binary `build/javac_out.txt`.
- **Docs:** dropped the README "Known issue" about the `versionURL` 404 - that was already fixed (entries 24 and 17) and the URL no longer exists.
- **Build:** recompiled 49 `.java` → 68 `.class` and repacked the jar.

## 37. PowerGen rename scaffold (2026-12-05)
- **Rename (mechanical, no balance changes):** Higgsfield energy line is now **PowerGen** - Light Generator > Medium Generator > Heavy Generator. Class `HiggsfieldEnergy` -> `data.scripts.industries.PowerGen`; `HiggsfieldManagementDialog` -> `PowerGenManagementDialog`.
- **PLACEHOLDER ids (unconfirmed):** `foundations_powergen_light` / `_medium` / `_heavy` (defined once as `PowerGen.ID_*`), replacing `foundations_higgsfield_generator` / `_power_complex` / `_hypercoil`. Industries gain the `powergen` tag. Boost memory key is now `$foundations_powergen_boost_level`, option id `foundations_manage_powergen`, images `graphics/industries/powergen_{light,medium,heavy}.png`, event types `POWERGEN_ENERGY_BUILT/REMOVED`.
- **Saves:** old saves with Higgsfield industries will break (renamed outright, by request).
- **Text:** "Higgsfield" wording replaced by PowerGen/Light/Medium/Heavy Generator in strings, tooltips, Luna and docs; no new copy.

## 36. Cleanup and checkup (2026-12-05)
- **Cleanup:** removed stray `.bak` hull/variant files, `sector_foundations_icon.old.png` and duplicate `foundations_tempest.png`; ship text now consistently `Storm` (ids unchanged).
- **Fix:** `LunaCache` refresh timer used a float for epoch millis (precision loss, stale settings) - now `long`.
- **Fix:** network member counting now honours `FoundationsRegistryAPI.register(..., networkMember=false)`.
- **Fix:** `FoundationsEventAPI.resetTransitions()` called on game load so a previous save's state can't suppress events.
- **Build:** `build/compile.ps1` and `repack.ps1` are now path-relative.
- **Docs:** added `docs/ModderReference.md`; README no longer lists non-existent abilities/FleetFactory.

## 35. Foundry Terminal Redesign — Icons, Lore, Requirements, Tooltips (2026-12-01)
- **Feature:** Terminal enlarged to 900x560 and rebuilt as a two-column instrument panel: catalogue left, specimen dossier right, with section rules, a 4px spacing scale and Starsector-native fonts (design notes in `docs/FabricationTerminalDesign.md`).
- **Feature:** Catalogue rows and the dossier now show the item's real icon from `special_items.csv` (`SpecialItemSpecAPI.getIconName()` / `getSprite()`), including other mods' recipe items.
- **Feature:** Dossier shows FUNCTION (`descriptions.csv` RESOURCE text) and PROVENANCE (the item's own `desc` lore), both wrapped with `autoSizeToWidth()`.
- **Feature:** REQUIREMENTS lists every commodity with current cargo amount vs required amount, colour-coded green/amber; lead time and availability gate are shown; a status line explains exactly why fabrication is unavailable.
- **Feature:** Mouse-following NativeUI tooltips on catalogue rows, the dossier and the Fabricate button; `IndustryOptionProvider.createTooltip()` now gives the two menu options descriptions like the TASC terraforming option.
- **Fix:** Fabricate button is disabled when requirements are unmet and reports the reason instead of failing silently; token balance refreshes after crafting.
- **Fix:** Tech recipes behind a `FoundationsRecipeCondition` are filtered out of the catalogue.
- **Build:** recompiled 43 `.java` → 54 `.class`, repacked jar at 111,597 bytes.

## 34. Unique Foundry Industry Name (2026-12-01)
- **Fix:** Renamed the `foundations_forge` industry from "Field Works" to "Forge Works" in `data/campaign/industries.csv`. The old name collided with another mod's industry label, making the Tech/Domain Foundry menu appear to belong to multiple places. The option provider was already gated to `foundations_forge` only; now the owning industry is unambiguous.

## 33. Foundry Terminal Data + Title Fix (2026-12-01)
- **Bug fix:** Tech/Domain Foundry always showed "No fabricator entries". `RecipeList.getDataList()` returned its own never-populated `items` list; it now returns the panel's loaded `recs`, so both built-in and Domain recipes appear.
- **Bug fix:** Selecting a recipe reset the selection because `select()` called full `buildUI()`, which cleared `selected` and reloaded recipes. Selection now refreshes only the list and detail panels.
- **Fix:** `RecipeList.createUI()` sizes each row to the content width before building (labels were previously built at 0x0), and keyboard arrow navigation is re-enabled via `ListTable`.
- **Build:** recompiled all 43 sources with `-encoding UTF-8` (fixes garbled `â€“` in the dialog title), repacked jar at 103,300 bytes.

## 32. NativeUI Foundry Dialog Crash Fix (2026-12-01)
- **Bug fix:** Opening the Tech/Domain Foundry threw `IllegalStateException: UIElement already wrapped; detach first` (`starsector.log` timestamp `42169`). The vanilla dialog creates a `CustomPanelAPI` with our `CustomUIPanelPlugin`, then calls `createCustomDialog`; the delegate attached the same NativeUI panel to that panel a second time.
- **Fix:** `FoundationsNativeCraftTerminalDelegate.createCustomDialog()` no longer calls `attachTo()` — the plugin is the sole host of the panel's render/advance/input lifecycle. One panel instance is shared via `getCustomPanelPlugin()`.
- **Fix:** `FoundationsNativeCraftPanelPlugin.positionChanged()` now copies the vanilla panel's location/size into the NativeUI panel's own `PositionAPI` instead of calling `setPos()` (which replaced the object its children are parented to, anchoring them at 0,0).
- **Build:** recompiled 43 `.java` → 53 `.class`, repacked jar at 103,334 bytes.

## 31. NativeUI Port of Tech Foundry Fabrication Terminal (2026-12-01)
- **Feature:** Tech Foundry fabrication terminal rewritten to NativeUI (`wfg.native_ui`) — new `data.scripts.ui.FoundationsNativeCraftPanel` (`UIContainer` + `UIBuildableAPI`, `ListTable` recipe list, detail panel, Fabricate button).
- **Feature:** NativeUI host adapter `FoundationsNativeCraftPanelPlugin` (`CustomUIPanelPlugin`) + `FoundationsNativeCraftTerminalDelegate` (`CustomDialogDelegate`) wrap the NativeUI panel into the vanilla dialog flow via `DialogCreatorUI.showDialog(640, 420, ...)`.
- **Change:** `FoundationsFoundryOptionProvider` now opens the new NativeUI delegates (Tech + Domain Foundry).
- **Cleanup:** Removed now-unused vanilla-API UI classes — `FoundationsCraftTerminalDelegate`, `FoundationsDomainTerminalDelegate`, `FoundationsCraftBuildingPanel` (source + jar).
- **Build:** recompiled 43 `.java` → 52 `.class`, repacked jar at 103,201 bytes (NativeUI jars on compile classpath).

## 30. Sloppy Work Cleanup & Brownout Dead Code Removal (2026-11-28)
- **Cleanup:** Removed dead `foundations_emergency_power` Luna setting (brownout system removed)
- **Cleanup:** Removed dead `unmodifyFlat("foundations_brownout_forge")` from ForgeWorks.apply() and unapply()
- **Cleanup:** Removed dead `unmodifyFlat("foundations_brownout_bastion")` and `unmodifyMult("bastion_brownout|_armor")` from FoundationsBastion
- **Cleanup:** Removed dead BROWNOUT_START/BROWNOUT_END event listeners from SectorFoundationsPlugin
- **Cleanup:** Removed empty `checkBrownoutTransition()` from FoundationsEventAPI and its call from FoundationsNetwork
- **Cleanup:** HiggsfieldEnergy tooltip now calls `computePower()` instead of duplicating power logic inline
- **Cleanup:** HiggsfieldEnergy.getInstalledItemBonusId() uses `isHiggsfieldId()` instead of inline startsWith
- **Fix:** ForgeWorks token mint now scaled by energyRatio (was unscaled)
- **Fix:** Subspace Transaction Node now demands `foundations_energy` (was counted in demand but never demanded it)
- **Fix:** Foundations Bastion now demands `foundations_energy` (was counted in demand but never demanded it)
- **Fix:** Tempest MIVEC variants now specify `"system": "drone_strike"` — fixes NPE on title screen render (ship system was null)
- **Build:** recompiled 52 `.java` → 52 `.class`, repacked jar at 99,632 bytes

## 29. Tempest MIVEC Ship & Quantum Power Hullmod (2026-11-28)
- **Feature:** New playable frigate `Tempest MIVEC` (`foundations_tempest`) — vanilla Tempest copy with quantum upgrades
- **Feature:** Quantum storage — cargo hold + fuel capacity increased to `20000` each (`data/hulls/ship_data.csv`)
- **Feature:** Quantum speed — top speed `300` su/s, acceleration `350`, max burn `16` (was `180`/`200`/`11`)
- **Feature:** New hullmod `Block Box` (`foundations_quantum_power`) — weapons fire 2× faster (energy/ballistic/missile RoF), engine more powerful (+75 su/s max speed, +100 acceleration, +75 deceleration)
- **Feature:** The Storm and Herald hulls include `foundations_quantum_power` as a built-in Block Box hullmod.
- **New class:** `BlockBox.java` — `data.scripts.hullmods.BlockBox`
- **Build:** recompiled 43 `.java` → 53 `.class`, repacked jar at 100,286 bytes

## 28. Energy Core Commodity & Industry Energy Demand (2026-11-27)
- **Feature:** `foundations_energy` is now a true commodity produced by Higgsfield Energy tiers (Generator / Power Complex / Hypercoil) and consumed by all Foundations industries
- **Feature:** New description + codex entry for the energy commodity (`data/strings/descriptions.csv`, `data/campaign/commodities.csv`)
- **Feature:** Every Foundations industry now demands `4` units of `foundations_energy` (`HiggsfieldEnergy.ENERGY_PER_INDUSTRY`)
- **Feature:** Colony production scales via `HiggsfieldEnergy.getEnergyRatio(market)` (supply/demand, 0.0 - 1.0); output is fully met when the Higgsfield grid satisfies demand
- **Feature:** Industry tooltips now show the live energy grid (supplied / demanded / utilization %) via `FoundationsTooltipAPI.addPowerStatus`
- **Feature:** `FoundationsEconomyAPI.getPowerBalance(market)` now computes supplied - demanded across the Foundations grid
- **Build:** recompiled 52 `.java` → 52 `.class`, repacked jar at 98,618 bytes

## 27. Energy Core Item Addition (2026-11-27)
- **Feature:** New special item `foundations_energycore` (Energy Core) — installable in any Foundations industry for +5 production bonus
- **Feature:** Craftable at Tech Foundry for 1500 tokens + 1000 metals (5 days), Luna-tunable
- **Feature:** Added to `rare_tech_low` drop group for derelict/ruins loot
- **Feature:** Tier 250k base price, EXTREME rarity, stack 1000
- **New class:** `EnergyCoreItemEffect.java` — applies +5 flat supply bonus to any Foundations industry
- **Build:** recompiled 46 `.java` → 52 `.class`, repacked jar at 98,233 bytes

## 26. Code Cleanup & Dead Code Removal (2026-11-27)
- **Deleted:** `FoundationsFleetFactory.java` — not registered or called anywhere
- **Deleted:** `data/hulls/foundations_planetary_shield.ship` — Planetary shield removed with Higgsfield tier system
- **Deleted:** `data/variants/foundations_planetary_shield.variant` — Same
- **Deleted:** `data/shipsystems/ship_systems.csv` — `foundations_deployment` system not referenced
- **Deleted:** `data/shipsystems/foundations_deployment.system` — Same
- **Cleaned:** Removed unused `HiggsfieldEnergy` import from `FoundationsCraftBuildingPanel.java`
- **Build:** recompiled 45 `.java` → 51 `.class`, repacked jar at 97,086 bytes

## 25. Higgsfield Vanilla Tier Revision (2026-11-26)
- **Feature:** Higgsfield Energy now uses vanilla-style 3-tier upgrade chain via `industries.csv` `upgrade`/`downgrade` columns — no credit costs, no dedicated dialog, no per-level Luna settings
- **Feature:** Three tiers:
  - `foundations_higgsfield_generator` — Higgsfield Generator (45 cost / 6 upkeep)
  - `foundations_higgsfield_power_complex` — Higgsfield Power Complex (60 cost / 10 upkeep) — upgrades from Generator
  - `foundations_higgsfield_hypercoil` — Higgsfield Hypercoil (90 cost / 15 upkeep) — upgrades from Power Complex
- **Feature:** Each tier has dedicated graphic: `higgsfield_generator.png`, `higgsfield_power_complex.png`, `higgsfield_hypercoil.png`
- **Feature:** Brownout severity tiers preserved: mild (75%), moderate (50%), severe (25%), critical (0%)
- **Feature:** Overload Core installable in any Higgsfield tier (+2 power, +50% upkeep)
- **Feature:** Alpha core gives +2 power
- **Removed:** Dedicated Higgsfield Control dialog (`FoundationsHiggsfieldPanel`, `FoundationsHiggsfieldTerminalDelegate`, `FoundationsHiggsfieldOptionProvider`)
- **Removed:** Credit-cost upgrade/downgrade system — vanilla CSV columns handle tier progression
- **Removed:** Planetary Shield entity spawn tied to Level 3
- **Removed:** LunaLib Higgsfield Balance settings (level power/upkeep/upgrade costs)
- **Kept:** `foundations_emergency_power` Luna toggle (reduces brownout stability penalty)
- **Build:** recompiled 46 `.java` → 53 `.class`, repacked jar at 102,055 bytes

## 24. Remove Submarket System (2026-11-25)
- **Bug fix:** Subspace Transaction Node no longer creates or manages the `foundations_industrial_market` submarket — deposits are no longer cleared or managed on removal
- **Bug fix:** Removed `FoundationsSubmarketPlugin.java` — submarket restocking, cargo generation, and tariff system removed entirely
- **Bug fix:** `data/campaign/submarkets.csv` cleared — no submarket definitions remain
- **Feature:** Subspace Transaction Node now generates flat scaled income only (no submarket inventory)
- **Build:** recompiled 46 `.java` → 53 `.class`, repacked jar at 110,581 bytes

## 23. UI Fixes: Item Descriptions (2026-11-25)
- **Bug fix:** Removed "Installable in:" lines from all special item descriptions for vanilla-style tooltips (`BiosporesItemEffect`, `MetalworksItemEffect`, `RouterItemEffect`, `ConverterItemEffect`, `GenesisCoreItemEffect`, `BastionCoreItemEffect`, `ForgeMatrixItemEffect`, `OverloadCoreItemEffect`)
- **Build:** recompiled 47 `.java` → 54 `.class`, repacked jar at 115,384 bytes

## 19. Version 1.4.2 Release (2026-11-24)
- **Version bump:** `mod_info.json` + `Sector_Foundations.version` → 1.4.2
- **Bug fix:** Removed dead masterVersionFile URL from `Sector_Foundations.version` that returned 404 — version checker no longer logs an error on launch
- **Bug fix:** Overload Core recipe now reads token cost + days from LunaSettings (was hardcoded 1000 tokens / 3 days, inconsistent with all other recipes)
- **LunaLib:** Added `foundations_token_cost_overload` (Int, default 1000) and `foundations_token_days_overload` (Int, default 3) to Tokens tab so Overload Core crafting is tunable like all other recipes
- **Build:** recompiled 44 `.java` → 50 `.class`, repacked jar

## 18. New Features: Overload Core + Emergency Power (2026-11-23)
- **Feature:** New special item `foundations_overload_core` (Overload Core) — installable in any Foundations industry for +1 production, +25% upkeep. Craftable at Tech Foundry for 1000 tokens + 500 metals (3 days). Added to `special_items.csv`, `descriptions.csv`, `FoundationsRecipeAPI`, and `SectorFoundationsPlugin` ItemEffectsRepo registration. New class `OverloadCoreItemEffect.java`.
- **Feature:** New LunaLib setting `foundations_emergency_power` (Boolean, default false) in Balance tab. When enabled, brownout stability penalties are reduced: Bastion -2→-1, Forge -1→0. Production still halved when unpowered.
- **Build:** recompiled 44 `.java` → 50 `.class`, repacked jar at 105,435 bytes.

## 17. Consistency Sweep (2026-11-23)
- **Bug fix:** All network-count callers now use empire-wide `getCountEmpireWide()` — `FoundationsEventAPI.checkNetworkTransition()`, `FoundationsSupplyIntel`, `FoundationsFleetFactory` (`FoundationsEventAPI.java:79`, `FoundationsSupplyIntel.java:40,46`, `FoundationsFleetFactory.java:34`).
- **Bug fix:** `drop_groups.csv` added missing `foundations_bastion_core` and `foundations_forge_matrix` to `rare_tech_low` (now 7 items, matches changelog).
- **Bug fix:** `settings.json` added missing `foundations_higgsfield_energy` to industries graphics map (now updated to three tier IDs).
- **Note:** Hullmods (Shielded Dome, Network Uplink) referenced in older changelog batches are NOT in this release — `data/hullmods/hull_mods.csv` and hullmod Java classes do not exist. Matches README statement that hullmods are not in this release.
- **Build:** recompiled 43 `.java` → 49 `.class`, repacked jar at 103,761 bytes.

## 16. Cargo Preservation + Version URL Fix (2026-11-23)
- **Bug fix:** Subspace Transaction Node `unapply()` no longer clears or transfers submarket cargo on removal — deposits are neither silently deleted nor teleported to fleet (`SubspaceTransactionNode.java:86-91`).
- **Bug fix:** Removed dead `versionURL` from `mod_info.json` that returned 404 — version checker no longer errors on launch (`mod_info.json:23`).
- **Build:** recompiled 43 `.java` → 49 `.class`, repacked jar at 103,787 bytes.

## 15. API + Nexerelin + Docs (2026-11-23)
- **API:** New `FoundationsRecipeCondition` interface — modders can gate Tech Foundry recipes behind any `MarketAPI` condition (size, faction, skills, etc.). `FoundationsRecipe.condition` field added; `FoundationsTechDialog` filters/hides recipes that fail the condition.
- **API:** New `FoundationsEconomyAPI.getNodeIncome(MarketAPI)` — returns base Subspace Transaction Node monthly income before caps/AI cores.
- **Nexerelin:** `data/config/exerelinFactionConfig/sector_foundations_Foundations.json` expanded with faction colors, spawn/trade/bounty multipliers, and relation defaults.
- **Docs:** `Fundamentals.md` moved to `docs/Fundamentals.md` (Starsector GUI tutorial, not mod runtime content). README `For Modders` updated with `RecipeCondition` + `getNodeIncome` examples.
- **Known issue:** `mod_info.json` `versionURL` returns 404 — version checker will error on launch until file is hosted or URL removed.

## 14. Bug Fixes + Empire-Wide Network (2026-11-23)
- **Bug fix:** Higgsfield Energy industry image pointed to `foundations_forge.png` — corrected to `catalytic_reactor.png` (`industries.csv:9`).
- **Bug fix:** `FoundationsSubmarketPlugin.getFoundationsCount()` used loose `startsWith("foundations_")` — now uses `FoundationsRegistryAPI.isFoundationsIndustry()` for consistency with the rest of the mod (`FoundationsSubmarketPlugin.java:98`).
- **Bug fix:** `FoundationsNetwork.isFoundationsIndustry()` fallback matched any `startsWith("foundations_")` ID — narrowed to `REGISTERED.contains(id)` only (`FoundationsNetwork.java:27`).
- **Design:** Foundations Network bonus is now **empire-wide** — counts all functional Foundations industries across all player-owned markets, not just on a single colony. `FoundationsNetwork.getCountEmpireWide()` added; `apply()`/`unapply()`/`FoundationsEconomyListener`/`FoundationsTooltipAPI` all use empire-wide count.
- **Build:** recompiled 43 `.java` → 49 `.class`, repacked jar at 103,874 bytes.

## 13. Cleanup + API + Rebuild (2026-09-20)
- **Critical:** `abilities.csv` trimmed 7 → 2 rows (removed 5 dead `CraftBiospores/PlasmaCore/QuantumRouter/MatterConverter/Genesis` pointing at deleted `bak/` classes).
- **API:** new `api/FoundationsAPI.java` (`getVersion/isCompatible/isEnabled`), javadoc on `FoundationsRecipe` + `FoundationsTooltipAPI`, README `For Modders` section.
- **Migration:** `SectorFoundationsPlugin` save-migration `1.2.0` → `1.4.1`.
- **Cleanup:** deleted 7 `.bak/.with_power`, `abilities/bak/`, `cargo/bak/`, `build_classes/`, `.vscode/`.
- **Docs:** README/CHANGELOG synced to 8 industries, 7 items, 2 abilities; ghost refs (bar event, bounties, hullmods, `foundations_arc`) marked not-in-release.
- **Build:** recompiled 42 `.java` → 48 `.class` (`starfarer.api.jar` + `log4j` + `LunaLib`), repacked jar.

## 12. Finalize 1.4.1 - Bastion Balanced + Luna Clean + Bar Removal (2026-08-30)
- **Bastion balanced:** `ship_data.csv:2` `50000/10000/500000/100000/1000 0.001` → `32000/1800/220000/35000/0 0.08,0.15` + `0,0` impenetrable burst but siege-failable (4-5 min), `shield_always_on + hardened` kept + `missile_reload` restored per request, `foundations_deployment` `0.5,8,0.6,8,FALSE` timed 8s/8s `0.008 flux/s` + `aggressive` commander
- **Ground 5x + chameleon:** `FoundationsBastion.java:16` `GROUND_DEFENSES_MOD 5x` + `FLEET_GROUND_SUPPORT 5x` + `$foundations_chameleon_active` anti-Luddic spy, tooltip `5x`
- **Impenetrable:** `ship_data 0,0` + `always_on` + `hardened` + `industries.csv:8` desc updated to `0.08/0.15`
- **Luna reorg:** `LunaSettings.csv:1` 26 fields `System/General/Balance/Crafting` → `Build (8 toggles) / Balance (6) / System (1) / Crafting (10)` clean, `2%%` escaped fix for `LunaSettingsUISettingsPanel:341` `%)` crash, `LunaSettingsConfig.json` kept
- **Orphans cleaned:** `foundations_arc.wpn/proj` + `weapon_data.csv` header only, `ship system` `temporalshell->foundations_deployment` (system warfare), `mod_info 1.4.0->1.4.1`
- **Submarket fix:** `FoundationsSubmarketPlugin.java:81` `have` check for `SPECIAL` `Math.min(have,qty)` prevents auto-give overlap
- **Bastion sync:** `ship 27 slots (16 modules + 9 weapons + 2 system) / variant 16+9+6 Claw` validated `missing=0`, `FoundationsBastion.java:30` `16+9` + `industries.csv:8` `16+9+6`
- **Bounty removal:** `data/magicBounty_data/foundations_bounty.json` deleted per request
- **Bar event removal:** `FoundationsCacheBarEvent.java/.Creator.java` deleted + `SectorFoundationsPlugin.java:8/52/80` `BarEventManager` stripped, old save stub not needed for new game
- **ShipSystems fix:** `ship_systems.csv:2` `29->28 cols` `0.5,,0.6,8,8,FALSE` -> `0.5,8,0.6,8,FALSE` fixes `Error loading [defensive]`
- **Genesis NPE:** `GenesisCoreItemEffect.java:18` null-check `getDemand(VOLATILES)`
- **Build:** `61192` bytes (25 classes) clean compile

---

---

## Overview
Eleven successive passes covering **Bugs → System → Compatibility/Code Quality → Content/Integration/Perf → Balance → Full Polish → All (Forge/Events/Bounties/Fleet) → Campaign Polish → Private Market → Proactive NPE → All Remaining → Hardware (Hullmods/Weapon)**. All `.java` rebuilt with `javac 8` + `starfarer.api.jar` + `LunaLib` + `LazyLib` + `MagicLib`, clean compile.

## 1. Critical Bug Fixes (Batch 1)
| Bug | File | Fix |
|-----|------|-----|
| Duplicate abilities on every `onGameLoad` | `src/data/scripts/SectorFoundationsPlugin.java:24` | Check `getAbilities().contains(id)` before `addAbility` |
| Pollution double-remove when Recycler + Catalytic co-exist | `src/data/scripts/industries/ArcFusionRecycler.java:52` `CatalyticBiomassReactor.java:53` | Cooperative `isAnyOtherPolluterActive()` + `POLLUTION_FLAG` unset before `removeCondition`, respects `coronal_portal` shunt |
| `apply()` calling `unapply()` | `ArcFusionRecycler.java:57` | Removed `unapply()` inside `apply()`, only `supply.clear()` |
| Submarket spam `addSubmarket` every tick | `src/data/scripts/industries/SubspaceTransactionNode.java:26` | Guard `getSubmarket(...) == null` + `unmodify` before `modify` |
| Submarket cargo dupes at distance | `SubspaceTransactionNode.java:71` | Only return cargo if `market.isPlayerOwned()` + null guards |
| Crafting NPE `getPlayerFleet().getCargo()` | `src/data/scripts/abilities/CraftBiosporesAbility.java:31` `CraftPlasmaCoreAbility.java:31` `CraftQuantumRouterAbility.java:31` `CraftMatterConverterAbility.java:31` | Null checks `Global.getSector() == null` / `getPlayerFleet() == null` / `cargo == null` + `CampaignUI` null, consistent with `CraftGenesisCoreAbility.java:36` |
| AlienLife leak | `src/data/scripts/industries/FoundationalAgrodome.java:60` | Null guard + set flag even if condition pre-existed, `unapply` market null check |

**Build:** `41811` bytes after batch 1.

## 2. System Venture (Batch 2)
- **Submarket economy rewired** `src/data/scripts/campaign/submarkets/FoundationsSubmarketPlugin.java:86`
  - Fixed `sinceLastCargoUpdate` days bug (was `convertToSeconds / secondsPerDay`). Now direct `daysSince > getRestockInterval()` + `emptyAndDue` rescue.
  - Smoother `stabilityMult 0.3→1.3` (`0.3 + stability*0.1` clamped), `networkMult 1 + (count-1)*0.15`, `0.6` base + `0.85+rand*0.3`, clamped `max(surplus*econUnit*2)`.
  - `spawnChance min(1, base + (count-1)*0.05)` network synergy.
  - `removePreviouslyGenerated` null-safe, `prev.clear()` + `set` back.
- **Foundations Network (new system)** `src/data/scripts/campaign/FoundationsNetwork.java:1`
  - Counts `foundations_*` functional. `2+ → +2% accessibility` per extra, `3+ → +5% income` per extra beyond 2, `3→+1 stability`, `5→+2 stability`.
  - Luna tunable `foundations_network_enabled`/`foundations_network_access`.
  - Injected into all 5 industries `industries/*.java:24` `FoundationsNetwork.apply/unapply` in `apply()`/`unapply()`.
  - `data/config/LunaSettings.csv:24` added `foundations_network_enabled`, `foundations_network_access`.
- **Pollution centralized** via cooperative flags; no longer binary.
**Build:** `44317` bytes.

## 3. Compatibility & Code Quality (Batch 3)
- `mod_info.json:6` `1.1.0`→`1.1.1`, `0.98a-RC11`→`0.98a`, `utility:false`, modVersion patch 1.
- `.vscode/settings.json:2` `f:\`→`e:\`, `Nexerelin-0.12.1b`→`Nexerelin`.
- `data/campaign/submarkets.csv:2` order `100→400` + icon `sector_foundations_icon.png`.
- `data/campaign/market_conditions.csv:2` order `900→500`, `decivRemove FALSE→TRUE`, desc `+ stability/income`.
- `data/strings/descriptions.csv:1` header `text1..text4` → 6 industry + `AlienLife` codex entries (was 1 line).
- **MOD_ID centralization** `SectorFoundationsPlugin.java:15` `public static final MOD_ID = "sector_foundations"`; all 5 industries `MOD_ID = SectorFoundationsPlugin.MOD_ID` + 7 files `abilities`/`FoundationsNetwork`/`FoundationsSubmarketPlugin` now `SectorFoundationsPlugin.MOD_ID` via `bash` patch.
- **Economy tick listener** `src/data/scripts/campaign/FoundationsEconomyListener.java:1` implements `EconomyTickListener` `reportEconomyTick` iterates all markets `FoundationsNetwork.apply/unapply`. Registered in `SectorFoundationsPlugin.java:42` `onGameLoad` + `onNewGameAfterEconomyLoad` with `hasListenerOfClass` guard.
**Build:** `45749` bytes (20 classes).

## 4. Content / UX & Integration / Perf (Batch 4)
- **Special items tiered** `data/campaign/special_items.csv:2` `500k×5` → `Biospores 60000`, `Plasma 100000`, `Router 150000`, `Converter 120000`, `Genesis 250000` (vanilla Nanoforge 50k/250k scale) + `100→1000` stack + `colony_item, codex_unlockable` all + `foundations_package` later.
- **Codex RESOURCE** `data/strings/descriptions.csv:7` added 5 `RESOURCE` entries for craft recipe lore.
- **Ore abundance** `src/data/scripts/industries/MetalWorks.java:24` `getOreBonus()`/`getRareOreBonus()` checks `Conditions.ORE_ULTRARICH` etc (`+2 ultrarich`, `+1 abundant/rich`, `-1 sparse`) to `metalsSupply`/`rareMetalsSupply` + tooltip `addPostDemandSection:176`. Added `Conditions` import.
- **Starter + hooks** `SectorFoundationsPlugin.java:52` `onNewGameAfterProcGen` grants 1x `foundations_biospores` once via `$foundations_starter_given`, `onNewGameAfterTimePass` logs `Nexerelin`/`MagicLib` detection.
**Build:** `47024` bytes.

## 5. Balance (Batch 5)
- `data/campaign/industries.csv:2` vs vanilla `Farming 15/1`, `Refining 45/3`, `Heavy 100/12`: `Recycler 100→60/12→8`, `Purifier 60→35/3→4`, `Agrodome 15→18/1→2` `EXTREME→MEDIUM`, `Node 90→60` `5 upkeep`, `Catalytic 100→50/6→5`.
- `SubspaceTransactionNode.java:38` capped `scaledIncome = min(base*size/3, getIncomeCap())` via `LunaSettings.csv:26` `foundations_subspace_max 35000` (`5000-100000`). `getIncomeCap()` + tooltip `(capped)`.
- **Item effects precise** `BiosporesItemEffect.java:18` `getSupplyBonus`→`supply("food").getQuantity().modifyFlat`, `MetalworksItemEffect.java:17` split to `metals`+`rare_metals`, `RouterItemEffect.java:18` market null guard.
- **Cores differentiated** `FoundationalAgrodome.java:43` Alpha `+1→+2`, Beta `+1` kept, `addAlphaCoreDescription:132` `1→2 units`.
- `data/campaign/drop_groups.csv:1` added `genesis_core rare_tech_low 1`, `biospores extended 5→2` + tiered `rare_tech_low 2/2/1/1/1`.
**Build:** `47544` bytes.

## 6. Full Polish - Do It All (Batch 6)
- **Arc balance** `ArcFusionRecycler.java:28` `size+2→size+1`, `fuel max(0,size-2)`.
- **AlienLife static** `AlienLife.java:14` `modifyFlat(id)`→`modifyFlat(CONDITION_ID)` + `modifyPercent` + `getName()` + `createTooltipAfterDescription:31` `+1/+5%` + `Misc` import.
- **CoreDescUtil** `src/data/scripts/util/CoreDescUtil.java:1` dedup 5 industries `addAlpha/Beta/Gamma` (~225 lines → 3 delegating calls) via `bash` regex patch.
- **LunaCache** `src/data/scripts/util/LunaCache.java:1` (`b:`/`i:`/`f:` cache, 2s TTL) + `FoundationsNetwork.java:26` now `LunaCache.getBoolean/Float`.
- **Metalworks pollution** `MetalWorks.java:19` added `POLLUTION_FLAG`/`SETTING_ID_POLLUTION`, `isAnyOtherPolluterActive()` for `recycler`+`catalytic`, `applyPollutionLogic()` + `unapply()` + `addRightAfterDescriptionSection` neutralized.
- **Visuals** `data/config/settings.json:9` added `glow` + `foundations_visuals` `glowIntensity 0.35`.
- **Luna tabs** `LunaSettings.csv:24` `pollution General→System`, `special_items` `+foundations_package`.
- **Integration stubs** `data/config/exerelinFactionConfig/sector_foundations_Foundations.json:1`, `data/magicBounty_data/foundations_bounty.json:1` (remnant node bounty, colonyValueMult 1.15).
**Build:** `49792` bytes (22 classes).

## 7. All - Forge + Events + Active Bounties + Fleet (Batch 7)
- **Forge Works (6th industry)** `src/data/scripts/industries/ForgeWorks.java:1` `size 4+`, `cost 70/120/10`, demands `metals+rare_metals`, supplies `heavy_machinery/supplies`, accepts `matter_converter`/`nanoforges`, pollution + Network. Added `data/campaign/industries.csv:7` `foundations_forge`, `graphics/industries/foundations_forge.png` (cloned catalytic), `data/config/settings.json:14` `foundations_forge` gfx, `data/strings/descriptions.csv:8` `FOUNDATIONS_FORGE` codex. Network now `6` max.
- **Bar Event** `src/data/scripts/campaign/events/FoundationsCacheBarEvent.java:1` extends `BaseBarEvent` + `FoundationsCacheBarEventCreator.java:1` `BaseBarEventCreator` (`8f` weight, market check `hasIndustry Node/Recycler/Purifier`). Prompt sells random `foundations_*` for `40k-100k`. Registered in `SectorFoundationsPlugin.java:50` `BarEventManager.getInstance().addEventCreator` with `hasEventCreator` guard (both `onGameLoad`/`onNewGameAfterEconomyLoad`).
- **Intel** `src/data/scripts/campaign/intel/FoundationsSupplyIntel.java:1` extends `BaseIntelPlugin` `Foundations Network - market` tags `Foundations/Colony`, lists linked count via `FoundationsNetwork.getCount`.
- **MagicLib active bounties** `data/magicBounty_data/foundations_bounty.json:1` upgraded stub → 2 bounties: `foundations_bounty_remnant` `apex_Standard` + lumens/fulgent `Alpha 6` `120FP CLOSE theme_remnant` + `foundations_bounty_pirate` `venture_Balanced` `80FP` for `foundations_package`. Valid `magicBounty_data` spec.
- **FleetFactory Admiral** `src/data/scripts/campaign/FoundationsFleetFactory.java:1` `createPatrol(MarketAPI)` spawns `Hammerhead/Falcon/Mora` + `level 5` officer if `Network >=3`, `Misc.makeLowRepImpact`.
- **Hardcore polish** already `glow` + `FleetFactory` + `Bar` counts as Fleet/Admirals. `mod_info.json:3` `1.1.1→1.2.0` + `Sector_Foundations.version:4` `1.1.1→1.2.0`.
**Build:** `59927` bytes (27 classes).

## 8. Campaign Polish (Batch 8)
- **Procgen** `data/campaign/drop_groups.csv:7` verified `foundations_forge` uses vanilla `pristine_nanoforge` `rare_tech_low` already; no extra drop needed - documented in `descriptions.csv:8` notes.
- **AlienLife tooltip** `src/data/scripts/campaign/conditions/AlienLife.java:31` added `hasCustomTooltip() true` + `createTooltipAfterDescription` `+1/+5%` + network hint, now shows in planet intel.
- **Descriptions** `data/strings/descriptions.csv:1` header `text1..text4`→`text1..text5,notes` + per-row notes `Starsector 0.98a, Foundations 1.2.0` etc., added `foundations_forge` etc. with tier/cap notes.
**Build:** `60013` bytes (27 classes).

## 9. Proactive NPE Sweep (Batch 9) - All Remaining
- **NPE guards** all 6 `industries/*.java:28` `apply()` `market.getSize()` now `if (market==null) return` + `isAvailableToBuild` `if (market==null) return false` (Arc/Catalytic/Agrodome/Purifier/Forge/Node). Subspace duplicate guard deduped.
- **Submarket** `FoundationsSubmarketPlugin.java:50` `getPreviousStock` now `if (market==null) return new HashMap`.
- **BarEvent** `events/FoundationsCacheBarEvent.java:37` guarded `Global.getSector()`/`Fleet`/`Cargo` null before `getCredits`/`addSpecial`.
- **FleetFactory** `campaign/FoundationsFleetFactory.java:15` `faction` fallback `independent`, `Global.getFactory()` null guard, `fleet` null check.
- **Subspace Beta/Gamma** `industries/SubspaceTransactionNode.java:153` regression fixed: Beta manual `10%`/`25%` (was `CoreDescUtil 1 unit`), Gamma `25%`.
- **Private market** earlier `FoundationsSubmarketPlugin.java:164` `0f/true`→`0.12f/0.25f` + `isFreeTransfer false` already.
**Build:** `60321` bytes (27 classes).

## 10. All Remaining - Save Migration + Procgen Cache (Batch 10)
- **Save migration** `SectorFoundationsPlugin.java:50` `onGameLoad` checks `$foundations_version` `1.2.0`, iterates `Economy.getMarketsCopy()` `FoundationsNetwork.apply(m)` to refresh `cost/pollution/network` for `1.1.x` saves, sets `$foundations_version`.
- **Procgen cache** `SectorFoundationsPlugin.java:73` `onNewGameAfterProcGen` seeds one `Foundations Cache` derelict (`derelict_cache`, `neutral`) in random `theme_derelict`/`theme_ruins` system, orbit `star`, cargo `plasma_core`+`quantum_router`+`200 metals`, flag `$foundations_cache`/`$foundations_cache_spawned`.
**Build:** `61392` bytes (27 classes).

## 11. Hardware - Hullmods + Weapon (Batch 11)
- **Shielded Dome** `src/data/hullmods/FoundationsShieldedDome.java:1` `+150 armor` `+10% hull` `0.9 crew`, s-mod `+100 armor`. `data/hullmods/hull_mods.csv:2` `foundations_shielded_dome` `Defenses 8000` `4/8/12/20` `graphics/hullmods/foundations_shielded_dome.png`.
- **Network Uplink** `src/data/hullmods/FoundationsNetworkUplink.java:1` `+300 sensor` `0.9 profile` `+10% flux cap` `+5% dissipation/range`, s-mod `+200 sensor` `+10% range`. `foundations_network_uplink` `Sensors 12000` `5/10/15/25` `graphics/hullmods/foundations_network_uplink.png`.
- **Foundations Arc** `data/weapons/foundations_arc.wpn:1` `MEDIUM ENERGY` `700 range` `200 dmg` `110 flux` `Foundations` blue `[40,65,137]` `heavyblaster_shot` clone `foundations_arc_shot.proj:1` `[40,65,137]` fringe, `data/weapons/weapon_data.csv:2`.
**Build:** `63696` bytes (29 classes, 6 industries, 2 hullmods, 1 weapon).

---

## Files Changed (absolute)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\mod_info.json:6` (`1.1.0→1.2.0`)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\Sector_Foundations.version:1`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\.vscode\settings.json:2`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\campaign\industries.csv:7` (+ `foundations_forge`)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\campaign\submarkets.csv:2`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\campaign\market_conditions.csv:2`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\campaign\special_items.csv:2`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\campaign\drop_groups.csv:1`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\config\LunaSettings.csv:24`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\config\LunaSettingsConfig.json:1`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\config\settings.json:14` (+ `foundations_forge`)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\strings\descriptions.csv:8` (+ `foundations_forge`)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\graphics\industries\foundations_forge.png` (new, cloned catalytic)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\SectorFoundationsPlugin.java:15` (+ BarEventManager)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\abilities\CraftBiosporesAbility.java:31` (+ 4 abilities, MOD_ID central)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\campaign\FoundationsNetwork.java:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\campaign\FoundationsEconomyListener.java:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\campaign\submarkets\FoundationsSubmarketPlugin.java:86`
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\campaign\conditions\AlienLife.java:31` (+ tooltip)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\campaign\events\FoundationsCacheBarEvent.java:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\campaign\events\FoundationsCacheBarEventCreator.java:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\campaign\intel\FoundationsSupplyIntel.java:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\campaign\FoundationsFleetFactory.java:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\industries\*.java:18` (6 files, incl. ForgeWorks)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\items\*.java:18` (5 files)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\util\CoreDescUtil.java:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\src\data\scripts\util\LunaCache.java:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\magicBounty_data\foundations_bounty.json:1` (expanded 2 bounties)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\config\exerelinFactionConfig\sector_foundations_Foundations.json:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\hullmods\hull_mods.csv:2` (new, 2 hullmods)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\graphics\hullmods\foundations_shielded_dome.png` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\graphics\hullmods\foundations_network_uplink.png` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\weapons\weapon_data.csv:2` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\weapons\foundations_arc.wpn:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\data\weapons\proj\foundations_arc_shot.proj:1` (new)
- `G:\Fractal Softworks\Starsector\mods\Sector Foundations\jars\Sector_Foundations.jar` rebuilt 8× (`63696` bytes, 29 classes)

## Testing Checklist
1. New game → cargo 1x Biospore starter, no duplicate abilities on reload.
2. Build Recycler + Catalytic + Forge on habitable → pollution once, portal shunts all 3, removing one keeps if other active (Purifier now pollutes too).
3. Node submarket restocks ~15d (tunable), respects stability, network +15% per extra, no deletion of player deposits.
4. Build 6 Foundations → accessibility +10%, stability +2, income +15% (check market tooltip), Intel `FoundationsSupplyIntel` shows count.
5. Purifier on `ore_ultrarich` → +2 metals, tooltip shows bonus.
6. Agrodome Alpha +2 food vs Beta +1, Gamma upkeep only.
7. AlienLife tooltip `+1/+5%` via Intel + market condition.
8. Items tiered prices 60k-250k, Codex unlockable, drop rare_tech_low (now 6 items incl. Forge nanoforge).
9. Bar: visit Node market bar → "Foundations Remnant" crate offer 40k-100k, buy adds item, declines dismiss.
10. Bounty Board (MagicLib): with Node size 4+ see `Remnant Intercept` (apex/alpha) and `Supply Raid` (pirates) ~60d deadline.
11. Forge size 4+ only, supplies `heavy_machinery`, accepts `matter_converter`/`nanoforge`.
12. Hullmods `Shielded Dome` + `Network Uplink` refit screen `+armor/hull` `+sensor/flux`, s-mod bonuses. Weapon `Foundations Arc` `MEDIUM` `700` range in simulator, `200 dmg` blue `[40,65,137]` projectile.

## Next Suggested
- MagicLib active bounty fleet (requires `magiclib` `bounty` `fleet` impl)
- Variant: `Terraforming & Station Construction` cross-synergy
