# Sector Foundations - Modder Reference

How to build add-ons that integrate with Sector Foundations (`sector_foundations`, v1.4.7, Starsector 0.98.5a-RC9).
All API classes live in `data.scripts.api` inside `jars/Sector_Foundations.jar`.

## 1. Setup

**`mod_info.json` of your add-on** - declare the dependency so Foundations loads first and its classes are visible to your jar:

```json
"dependencies": [
    { "id": "sector_foundations", "name": "Sector Foundations" }
]
```

**Compile classpath** - add `mods/Sector Foundations/jars/Sector_Foundations.jar` (compile-only; do not bundle it).
Foundations itself requires `lunalib` and `wfg_native_ui`.

**Soft dependency** - if Foundations is optional for you, keep every Foundations reference in a separate class and only touch it after the guard:

```java
if (data.scripts.api.FoundationsAPI.isEnabled()                 // mod enabled?
        && data.scripts.api.FoundationsAPI.isCompatible("1.4.0")) { // note: see caveat below
    MyFoundationsHook.init();                                   // class that references Foundations APIs
}
```

> `isCompatible(v)` returns true when `v` is at least major.minor *or a higher major*; it compares the string you pass to the installed constants, so it is a loose check. Prefer reading `FoundationsAPI.VERSION` / `MAJOR` / `MINOR` yourself.

**When to register** - do all registrations in your `ModPlugin.onApplicationLoad()`. Registries are static and rebuilt every launch; registering in `onGameLoad` can add duplicates (`FoundationsRecipeAPI.addRecipe` does not de-duplicate).

## 2. API entry points

| Class | Purpose |
|---|---|
| `FoundationsAPI` | `isEnabled()`, `getVersion()`, `VERSION/MAJOR/MINOR/PATCH`, `MOD_ID` |
| `FoundationsRegistryAPI` | `register(id, powerCost, networkMember)`, `isFoundationsIndustry`, `getPowerCost`, `isNetworkMember`, `getAll` |
| `FoundationsRecipeAPI` / `FoundationsRecipe` / `FoundationsRecipeCondition` | Add Tech Foundry recipes (+ optional availability gate) |
| `FoundationsNetworkAPI` | Legacy helpers (`registerNetworkIndustry`) - prefer the Registry |
| `FoundationsEventAPI` | `addListener` / `removeListener` for network + PowerGen events |
| `FoundationsEconomyAPI` | Read network access/income/stability bonuses, node income, upkeep, power balance |
| `FoundationsConditionsAPI` | Refcounted pollution sources, `registerPolluter`, alien life helpers, Coronal Portal check |
| `FoundationsSupportAPI` | Ground-defence / fleet-support multipliers (`register(id, groundMult, fleetMult)`) |
| `FoundationsTooltipAPI` | Reusable tooltip lines (`addPowerStatus`, `addNetworkStatus`, `addPollutionLine`) |

## 3. Registering industries

Define the industry itself the normal vanilla way in your own mod (`data/campaign/industries.csv` + an `Industry` class + `settings.json` `graphics.industries` entry), then tell Foundations about it:

```java
@Override
public void onApplicationLoad() {
    // 1 power demanded, counts toward the Foundations network bonus
    FoundationsRegistryAPI.register("mymod_deep_forge", 1, true);
    // 2 power, but NOT counted for network bonuses
    FoundationsRegistryAPI.register("mymod_relay", 2, false);
    // Optional: make it a pollution source (refcounted) and a bastion-style support contributor
    FoundationsConditionsAPI.registerPolluter("mymod_deep_forge");
    FoundationsSupportAPI.register("mymod_garrison", 1.5f, 1.25f);
}
```

Notes:
- Any industry id starting with `foundations_` is treated as a Foundations industry automatically.
- Network bonuses (see `docs/EnergyGrid.md` for power) scale with the number of functional network members across **player-owned** markets: access from 2, income from 3, stability from 3 and 5.
- From your `Industry.apply()` call `FoundationsNetwork.apply(market)` / from `unapply()` call `FoundationsNetwork.unapply(market)` (as the built-in industries do), and use `FoundationsConditionsAPI.refreshPollutionSource(market, id, isFunctional())` / `clearPollutionSource(market, id)` for pollution.

## 4. Recipes and items

Items are ordinary special items: add rows to your `data/campaign/special_items.csv`, a `ItemEffectsRepo.ITEM_EFFECTS.put(id, effect)` in `onApplicationLoad`, then expose a recipe:

```java
FoundationsRecipe r = new FoundationsRecipe(
        "mymod_item",            // special item id
        "My Cool Item",          // display name
        "foundations_token", 300,// cost 1
        "metals", 200);          // cost 2 (null, 0 if unused); 8-arg ctor adds a 3rd cost
r.days = 4;                      // lead time shown in the terminal
r.tech = "My Faction Tech";      // grouping label
r.condition = market -> market != null && market.getSize() >= 5; // optional gate
FoundationsRecipeAPI.addRecipe(r);
```

- `foundations_token` is the Forge's own currency, minted daily by the Forge Works.
- Costs are removed from the player fleet cargo when fabricating; one item is added per craft.
- Built-in recipes can be re-read from LunaLib with `FoundationsRecipeAPI.reloadFromLuna()`.
- Custom recipes show up in the Forge's **Open Tech Foundry** terminal.

## 5. Events

```java
FoundationsEventAPI.addListener(new FoundationsEventAPI.Listener() {
    public void onEvent(FoundationsEventAPI.Event e) {
        // e.type: NETWORK_2 | NETWORK_3 | NETWORK_5 | NETWORK_LOST
        //         POWERGEN_ENERGY_BUILT | POWERGEN_ENERGY_REMOVED
        // e.market, e.networkCount
    }
});
```

Listeners are static and not saved with the game - add them in `onApplicationLoad` (or guard `onGameLoad` with a static flag, as Foundations does). Exceptions thrown by a listener are swallowed.

## 6. LunaLib settings

Foundations reads its settings through LunaLib (`LunaSettings.getInt/getFloat/getBoolean("sector_foundations", key)`), always with a null-safe default. Defaults and ranges live in `data/config/LunaSettings.csv`
(columns `fieldID,fieldName,fieldType,defaultValue,secondaryValue,fieldDescription,minValue,maxValue,tab`).
Useful keys for add-ons: `foundations_network_enabled`, `foundations_network_access`, `foundations_pollution`, `foundations_energy_toggle`, `foundations_energy_demand_scale`, `foundations_token_per_day_base`, `foundations_token_cost_*`, `foundations_token_days_*`.

Read them defensively (the value is `null` if the key is missing):

```java
Boolean on = LunaSettings.getBoolean("sector_foundations", "foundations_network_enabled");
boolean enabled = on == null || on;
```

For your **own** settings, ship your own `data/config/LunaSettings.csv` with your mod id and a `LunaSettingsConfig.json` (icon) - see the LunaLib repo below.

## 7. Save-compatibility tips

- Foundations registers persistent listeners (`FoundationsEconomyListener`, `FoundationsFoundryOptionProvider`); do not rename/remove these classes.
- Market memory keys used: `$foundations_network_applied`, `$foundations_pollution_sources`, `$foundations_alien_life_applied`, `$foundations_powergen_boost_level`, `$foundations_version` (sector).
- Your own industries/items referencing Foundations ids will break saves if Foundations is removed; keep that dependency declared as required.

## 8. Public resources (verified to exist)

- LunaLib (settings, source for `LunaSettings`) - https://github.com/Lukas22041/LunaLib
- MagicLib (shared utilities, bounties, etc.) - https://github.com/MagicLibStarsector/MagicLib
- Nexerelin (large open-source reference mod; faction config under `data/config/exerelinFactionConfig`) - https://github.com/Histidine91/Nexerelin
- Starsector IntelliJ mod template (project layout/build) - https://github.com/wispborne/Starsector-IntelliJ-Template
- Gradle/Kotlin mod template - https://github.com/wispborne/starsector-mod-template

Patterns worth reading there: `IndustryOptionProvider` listeners (used by the Forge terminal), `ItemEffectsRepo` item registration, and `EconomyTickListener` registration through `getListenerManager().addListener(..., true)`.
