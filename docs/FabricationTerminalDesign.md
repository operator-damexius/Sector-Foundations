# Fabrication Terminal — UI design notes

Subject: a diegetic, high-tech Remnant/Domain fabrication console inside a
Starsector colony screen. The audience is a player managing an economy; the
primary job is to let them inspect an artifact and decide whether to fabricate
it. The visual language should read as a lab instrument, not a web dashboard.

## Design tokens

- Base: deep naval blue-black `#08131c` (translucent over the game background)
- Surface: `#0d202b`, recessed bay `#061018`
- Rules: cyan `#3ca6b8` at low alpha, bright cyan `#7fe3ef` for the active edge
- Accent: amber `#e8b45c` for cost/warning, green `#7fdba0` for "can fabricate"
- Text: pale cyan `#cfe9ee` (primary), `#7e9da6` (secondary), `#52727c` (meta)

Fonts are constrained to Starsector's own faces: `INSIGNIA_LARGE` for the
header, `ORBITRON_12` for section labels and item names, `DEFAULT_SMALL` for
body copy. No web fonts.

## Layout

Two-column, asymmetric, 40 / 60:

```
+----------------------------------------------------------------------+
| FOUNDRY / FABRICATION TERMINAL              TOKENS  0000       [x]   |
+--------------------------------------+--------------------------------+
| CATALOGUE                            | SPECIMEN                       |
| [icon] Artifact name      tech tag   | [large icon]  Name             |
| [icon] Artifact name      tech tag   | Provenance / lore (wrapped)    |
| [icon] Artifact name      tech tag   | Function (wrapped)             |
| ...scrollable...                     | --------------------------------|
|                                      | REQUIREMENTS                   |
|                                      | commodity  have / need         |
|                                      | lead time / gate               |
|                                      |              [ FABRICATE ]     |
+--------------------------------------+--------------------------------+
| Click an entry to inspect. Costs are removed from your cargo.          |
+----------------------------------------------------------------------+
```

Spacing is a 4px scale: 4 / 8 / 12 / 16 / 24. One primary action
(Fabricate). The large specimen icon is the single memorable element; the
catalogue stays quiet. Density is compact, matching the game's own UI.

## Content rules

- Name, icon and lore come from the item's own spec (`special_items.csv` desc),
  not from a hardcoded duplicate.
- Requirements show each commodity with the player's current amount and the
  required amount, coloured by affordability.
- The status line states why an item cannot be fabricated instead of failing
  silently.
- Tech/Domain mode is stated in the header so the two lists are never confused.
