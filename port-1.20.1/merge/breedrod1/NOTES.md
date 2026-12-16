# breedrod1 — RBMK/breeding rod family audit and completion

Slice: audit_gaps2 §B row 2 (`rod_*`, 72 ids reported missing from port lang/model) and §G slice 3.
Worktree base: `709f5d253` (port-1.20.1).

## Result in one paragraph

The 72-id row is 1 real item plus 71 stale language-only names. The 1.7.10 original registers
`ModItems.rod`, `ModItems.rod_dual` and `ModItems.rod_quad` as metadata items
(`ItemBreedingRod`, enum `BreedingRodType`, 17 values) plus three empty rods, 22 ZIRNOX rods and
`ModItems.rod_of_discord` (`ItemDiscord`). The port already had all 51 flattened breeding-rod
variants, the three empty rods and the 22 ZIRNOX rods. The only real missing item among the 72
audit ids is `rod_of_discord`; the other 71 old-format `item.rod_*.name` strings are legacy lang
keys with no Java declaration, no registration, no texture and no recipe in 1.7.10 (there is no
`ItemReactorRod` class either). This slice ports `rod_of_discord`, adds the three missing original
`RodRecipes` unload recipes for `WASTE`, fixes the three prototype-bomb quad rods to be real
`BreedingRodItem`s (stack 64, original empty-rod crafting remainder), adds the original 42
breeding-rod RADIATION entries to the port hazard registry, and proves the whole family with nine
GameTests. No fabricated items or textures were invented for the 71 legacy lang strings.

## Original evidence

- `src/main/java/com/hbm/items/ModItems.java` lines 2924-2943 (breeding rods, empty rods, ZIRNOX
  rods) and 3724 (`rod_of_discord = new ItemDiscord()...setMaxStackSize(1)...setFull3D()`).
- `src/main/java/com/hbm/items/machine/ItemBreedingRod.java`: `BreedingRodType` declaration order is
  `LITHIUM, TRITIUM, CO, CO60, TH232, THF, U235, NP237, U238, PU238, PU239, RGP, WASTE, LEAD,
  URANIUM, RA226, AC227`; `ItemEnumMulti(BreedingRodType.class, true, true)`.
- `src/main/java/com/hbm/items/tool/ItemDiscord.java`: ray trace 100 blocks, teleport to hit face
  with `dir.offsetY` then `- 1`, enderman teleport sound before/after, 32 portal particles,
  `fallDistance = 0`, exact 8-line yellow/red italic tooltip.
- `src/main/java/com/hbm/crafting/RodRecipes.java`: 105 breeding-rod recipes (empty rods 6,
  lithium 6, tritium 3, lead 6, 14 billet families × 6). No `ReactorRecipes` class exists in the
  original; the breeding reactor table is `com.hbm.inventory.recipes.BreederRecipes` (10
  `setRecipe` rows × 3 sizes = 30), already complete in the port as `BreederRecipes`.
- `src/main/java/com/hbm/hazard/HazardRegistry.java` lines 348-361 and 578-582: 14
  `registerBreedingRodRadiation` calls (42 item registrations); LITHIUM, CO and LEAD are not
  registered; single uses `base`, dual `base * rod_dual` (`rod_dual = 0.5 * 2 = 1.0`), quad
  `base * rod_quad` (`0.5 * 4 = 2.0`).
- `en_US.lang` contains 178 `item.rod*.name` keys: 51 metadata-form (`item.rod.<type>.name`,
  `item.rod_dual.<type>.name`, `item.rod_quad.<type>.name`) and 127 flat-form names. 56 flat names
  are real items/aliases (30 old-format names that coincide with the 51 flattened rod ids, 3
  empties, 22 ZIRNOX, `rod_of_discord`); the remaining 71 are orphan legacy lang strings.

### The 71 orphan legacy lang keys (deliberately absent, verified not items)

`rod_australium, rod_balefire, rod_balefire_blazing, rod_coolant, rod_daffergon, rod_dual_balefire,
rod_dual_balefire_blazing, rod_dual_coolant, rod_dual_mox_fuel, rod_dual_mox_fuel_depleted,
rod_dual_neptunium, rod_dual_plutonium, rod_dual_plutonium_fuel,
rod_dual_plutonium_fuel_depleted, rod_dual_polonium, rod_dual_pu240, rod_dual_schrabidium,
rod_dual_schrabidium_fuel, rod_dual_schrabidium_fuel_depleted, rod_dual_solinium,
rod_dual_thorium_fuel, rod_dual_thorium_fuel_depleted, rod_dual_u233, rod_dual_uranium_fuel,
rod_dual_uranium_fuel_depleted, rod_dual_water, rod_euphemium, rod_mox_fuel,
rod_mox_fuel_depleted, rod_neptunium, rod_plutonium, rod_plutonium_fuel,
rod_plutonium_fuel_depleted, rod_polonium, rod_pu240, rod_quad_balefire,
rod_quad_balefire_blazing, rod_quad_coolant, rod_quad_euphemium, rod_quad_mox_fuel,
rod_quad_mox_fuel_depleted, rod_quad_neptunium, rod_quad_plutonium, rod_quad_plutonium_fuel,
rod_quad_plutonium_fuel_depleted, rod_quad_polonium, rod_quad_pu240, rod_quad_schrabidium,
rod_quad_schrabidium_fuel, rod_quad_schrabidium_fuel_depleted, rod_quad_solinium,
rod_quad_thorium_fuel, rod_quad_thorium_fuel_depleted, rod_quad_u233, rod_quad_uranium_fuel,
rod_quad_uranium_fuel_depleted, rod_quad_water, rod_reiium, rod_schrabidium,
rod_schrabidium_fuel, rod_schrabidium_fuel_depleted, rod_solinium, rod_thorium_fuel,
rod_thorium_fuel_depleted, rod_u233, rod_unobtainium, rod_uranium_fuel,
rod_uranium_fuel_depleted, rod_verticium, rod_water, rod_weidanium`.

Evidence: none is present in `ModItems.java` (quoted-name check), no file exists under
`assets/hbm/textures/items/<key>.png`, no 1.7.10 `ItemReactorRod` class exists, and the actual
1.7.10 rod item is the metadata `ItemBreedingRod` whose subtypes are the 51 flat port ids already
present. Adding these 71 strings as invented items would have no original texture, value or recipe.
The audit row's 72 ids therefore equal these 71 legacy lang strings plus the real `rod_of_discord`.

## Rod variant table (51 ports of the 17 × 3 `ItemBreedingRod` values)

All 51 are `BreedingRodItem` with stack 64, original type/size, empty-rod crafting remainder, and
byte-identical original metadata texture (`rod.<t>.png` / `rod_dual.<t>.png` / `rod_quad.<t>.png`
copied to `textures/item/rod_<t>.png`, etc.) and generated item model.

| Type | Single id | Dual id | Quad id | Billet / material | Base hazard | Recipes (load / unload per size) |
|---|---|---|---|---:|---|
| LITHIUM | `rod_lithium` | `rod_dual_lithium` | `rod_quad_lithium` | `lithium` ingot | 0 | load `rod_<size>_lithium_from_lithium`, unload `lithium_from_rod_<size>_lithium` (1/2/4) |
| TRITIUM | `rod_tritium` | `rod_dual_tritium` | `rod_quad_tritium` | output only | 0.001 | no load; unload `cell_tritium_from_rod_<size>_tritium` with 1/2/4 `cell_empty` -> 1/2/4 cells |
| CO | `rod_co` | `rod_dual_co` | `rod_quad_co` | `billet_cobalt` | 30.0 | load `rod_<size>_co_from_billet`, unload `billet_cobalt_from_rod_<size>_co` |
| CO60 | `rod_co60` | `rod_dual_co60` | `rod_quad_co60` | `billet_co60` | 30.0 | load/unload as above |
| TH232 | `rod_th232` | `rod_dual_th232` | `rod_quad_th232` | `billet_th232` | 0.1 | load/unload |
| THF | `rod_thf` | `rod_dual_thf` | `rod_quad_thf` | `billet_thorium_fuel` | 1.75 | load/unload |
| U235 | `rod_u235` | `rod_dual_u235` | `rod_quad_u235` | `billet_u235` | 1.0 | load/unload |
| NP237 | `rod_np237` | `rod_dual_np237` | `rod_quad_np237` | `billet_neptunium` | 2.5 | load/unload |
| U238 | `rod_u238` | `rod_dual_u238` | `rod_quad_u238` | `billet_u238` | 0.25 | load/unload |
| PU238 | `rod_pu238` | `rod_dual_pu238` | `rod_quad_pu238` | `billet_pu238` | 10.0 | load/unload |
| PU239 | `rod_pu239` | `rod_dual_pu239` | `rod_quad_pu239` | `billet_pu239` | 5.0 | load/unload |
| RGP | `rod_rgp` | `rod_dual_rgp` | `rod_quad_rgp` | `billet_pu_mix` | 6.25 | load/unload |
| WASTE | `rod_waste` | `rod_dual_waste` | `rod_quad_waste` | `billet_nuclear_waste` | 15.0 | load `rod_<size>_waste_from_billet` (existing); unload added by this slice (3 recipes) |
| LEAD | `rod_lead` | `rod_dual_lead` | `rod_quad_lead` | 6 nuggets / ingot+3 nuggets / 2 ingots+6 nuggets | 0 | load `rod_<size>_lead_from_lead`; unload `lead_from_rod_<size>_lead` -> 6/12/24 `nugget_lead` |
| URANIUM | `rod_uranium` | `rod_dual_uranium` | `rod_quad_uranium` | `billet_uranium` | 0.35 | load/unload |
| RA226 | `rod_ra226` | `rod_dual_ra226` | `rod_quad_ra226` | `billet_ra226` | 7.5 | load/unload |
| AC227 | `rod_ac227` | `rod_dual_ac227` | `rod_quad_ac227` | `billet_actinium` | 30.0 | load/unload |

Hazard values: single = base, dual = base × 1.0, quad = base × 2.0 (42 nonzero item variants);
LITHIUM/CO/LEAD and the three empty rods are 0 (matching the original registration list).

`rod_quad_lead`, `rod_quad_uranium` and `rod_quad_np237` are registered once by
`NukeBomb2Registration` (used by the prototype bomb) and previously were plain `Item` stack 1
without remainder. They are now `BreedingRodItem` with `Size.QUAD`, stack 64 and the
`rod_quad_empty` remainder; `NukeBomb2GameTests` updated its three expected stack values from 1 to
64 (documented change; no other NukeBomb values changed).

## New item: `rod_of_discord`

| Item id | Original class/values | Port class | Assets / lang |
|---|---|---|---|
| `rod_of_discord` | `ItemDiscord`, stack 1, consumable tab, `setFull3D`, texture `rod_of_discord` | `com.hbm.port.item.breedrod.DiscordRodItem`; stack 1, COMMON, `TOOLS_AND_UTILITIES` creative tab (consumable tab has no 1.20.1 equivalent), handheld model | texture `assets/hbm/textures/item/rod_of_discord.png` byte-identical (384 bytes, SHA-256 `f13ad89ac3765bf9ca31a5cf6fb1afa5e091b7918c6cfd37cd638074f1b99a6b`); model `assets/hbm/models/item/rod_of_discord.json` parent `minecraft:item/handheld`; lang fragments `merge/breedrod1/lang_<code>.json` for all 10 locales, key `item.hbm.rod_of_discord` only |

Translations (fragments): de_de `Rute der Zwietracht`, en_us `Rod of Discord`, fr_fr `Rod of Discord`
(original fr_FR.lang has no key; English fallback), it_it `Rod of Discord`, ja_jp `不和の棒`, pl_pl
`Rod of Discord`, pt_br `Vara da Discórdia`, ru_ru `Жезл раздора`, uk_ua `Жезл розбрату`, zh_cn
`混沌传送杖`. Existing lang JSONs were not edited; merge the 10 fragments at integration.

Behaviour: `use` ray-traces 100 blocks with `Player.pick(100, 1, false)` (block outline, no fluids;
the 1.7.10 `Library.rayTrace(player, 100, 1)` equivalent), stops riding, plays
`SoundEvents.ENDERMAN_TELEPORT` at old and new positions, teleports to
`hit + faceDirection` with the original `y - 1` offset, resets `fallDistance`, emits 32 portal
particles, and returns the original stack-success result. Tooltip keeps the exact eight hardcoded
lines/colour/italic formatting. No crafting-table recipe is added: the original recipe is
`MagicRecipes` (`ender_pearl + blaze_rod + nugget_euphemium`), which is a `book_of_` book-GUI
recipe; `book_of_`, `MagicRecipes`, `ContainerBook` and `GUIBook` are unported, so it stays
blocked. Bobmazon special offer 53 ("The Nut Bucket kit") remains skipped because
`canned_conserve` and `pipe_lead` are still unported; its skip reason was updated to drop the now
ported `rod_of_discord`.

## Recipe / count updates

- **New recipe JSONs (3)** in `src/main/resources/data/hbm/recipes/`:
  - `billet_nuclear_waste_from_rod_single_waste.json`: shapeless `rod_waste` -> 1 `billet_nuclear_waste`
  - `billet_nuclear_waste_from_rod_dual_waste.json`: shapeless `rod_dual_waste` -> 2 `billet_nuclear_waste`
  - `billet_nuclear_waste_from_rod_quad_waste.json`: shapeless `rod_quad_waste` -> 4 `billet_nuclear_waste`
- **Breeding rod recipe table**: 102 existing + 3 new = **105** recipes verified row-by-row
  (6 empty-rod recipes, 6 lithium, 3 tritium, 6 lead, 14 billet families × 6). The `rod_empty`
  shaped recipe is `SSS / L L / SSS` with 6 steel plates + 2 lead plates -> 16.
- **Breeder recipe table**: unchanged **30** rows (10 `setRecipe` rows × 3 sizes; dual flux ×2,
  quad flux ×3). The original 11th `BreederRecipes` row
  `meteorite_sword_etched -> meteorite_sword_bred` (flux 1000) remains omitted because both
  meteorite sword items are unported (documented in `BreederRecipes.java` and tested).
- **Item ids**: 76 existing `rod_*` ids (51 breeding rods + 3 empty + 22 ZIRNOX) + 1 new
  `rod_of_discord` = **77** registered `hbm:rod_*` items; no duplicate ids.
- **Hazard values**: 42 newly wired nonzero item hazards (14 types × 3 sizes); no previously
  registered hazard changed.
- **Test expectation changes**: `NukeBomb2GameTests` three `rod_quad_*` stack expectations 1 -> 64;
  `WasteGameTests.skippedWasteRecipesStayAbsent` crafting-recipe count 69 -> 72 (the three new
  `billet_nuclear_waste_from_rod_*_waste` recipes produce `billet_nuclear_waste`, which belongs to
  `WasteRegistration.allItems()`, so the existing exact-count sanity check now sees 72). No other
  count assertion changed.
- **Bobmazon skip reason**: special source index 53 reason text updated (offer still skipped;
  counts unchanged at 26 standard + 29 special skipped).

## Registration / merge notes

- New package `com.hbm.port.item.breedrod`: `DiscordRodItem.java`, `BreedRodRegistration.java`,
  `BreedRodGameTests.java`. `BreedRodRegistration` self-registers from `FMLConstructModEvent` via
  `@Mod.EventBusSubscriber` in this isolated worktree and also exposes guarded
  `register(IEventBus)`; `HbmPort.java` was **not** edited. A merge can either rely on the
  self-registration or add `BreedRodRegistration.register(modBus)` in `HbmPort` (guard makes it
  harmless).
- `ReactorLegacyRegistration`/`BreedingRodItem` in place: `BreedingRodItem` now implements
  `hasCraftingRemainingItem`/`getCraftingRemainingItem` lazily by size (covers the three
  NukeBomb2-registered items too); `HbmPort` needs no change for existing rod registration.
- `NukeBomb2Registration` modified in place for the three quad rod items; `HazardRegistry`
  modified in place for rod radiation; `BobmazonOffers` reason text updated.
- Lang merge: add the single new key `item.hbm.rod_of_discord` from each
  `merge/breedrod1/lang_<code>.json` into `assets/hbm/lang/<code>.json` (the existing 76 rod keys
  are already in all 10 locale files).

## Still blocked / untouched

- **71 legacy lang-only rod names** remain unregistered by design (no original item, class,
  texture, model or recipe; see list and evidence above).
- **`rod_of_discord` MagicRecipes book recipe** remains blocked on unported `book_of_` /
  `MagicRecipes` / `ContainerBook` / `GUIBook`.
- **Bobmazon special offer 53** remains blocked on unported `canned_conserve` and `pipe_lead`.
- **Breeder sword row** `meteorite_sword_etched -> meteorite_sword_bred` (flux 1000) remains blocked
  on the unported meteorite sword chain.
- **RBMK pellet/recycling and Silex 255 skipped rows** are owned by the concurrent pellet slice and
  were not touched (`SilexRecipes`, Silex tests and `rbmk_pellet_*` items untouched).
- **ZIRNOX rods (22)** already existed and remain untouched; **RBMK fuel rods** remain owned by
  their slices.
- **Client visuals/audio**: static assets and tooltip logic tested server-side; actual handheld
  rendering, particle/sound playback not client-verified (dedicated-server GameTest limit).

## Files (current line counts)

Java (new):
- `src/main/java/com/hbm/port/item/breedrod/DiscordRodItem.java` — 88 lines
- `src/main/java/com/hbm/port/item/breedrod/BreedRodRegistration.java` — 72 lines
- `src/main/java/com/hbm/port/item/breedrod/BreedRodGameTests.java` — 722 lines (9 tests, batch `breedrod1`)

Java (modified):
- `src/main/java/com/hbm/port/machine/reactorlegacy/BreedingRodItem.java` — 69 lines
- `src/main/java/com/hbm/port/block/bomb/nuke/NukeBomb2Registration.java` — 338 lines
- `src/main/java/com/hbm/port/block/bomb/nuke/NukeBomb2GameTests.java` — 1029 lines (3 stack values 1 -> 64)
- `src/main/java/com/hbm/port/radiation/source/HazardRegistry.java` — 309 lines (rod constants/helper)
- `src/main/java/com/hbm/port/item/bobmazon/BobmazonOffers.java` — 214 lines (skip reason only)
- `src/main/java/com/hbm/port/material/waste/WasteGameTests.java` — 447 lines (72 count update)

Assets/data:
- `src/main/resources/assets/hbm/textures/item/rod_of_discord.png` (byte-identical original)
- `src/main/resources/assets/hbm/models/item/rod_of_discord.json`
- `src/main/resources/data/hbm/recipes/billet_nuclear_waste_from_rod_{single,dual,quad}_waste.json` (3 new)
- `merge/breedrod1/lang_<10 locales>.json`
- `merge/breedrod1/NOTES.md`, `merge/breedrod1/TEST_OUTPUT.txt` (after verification)

## Verification

Deleted `run/world`, then from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Final clean-world run (full log `merge/breedrod1/TEST_OUTPUT.txt`):

```
2546 tests are now running!
Running test batch 'breedrod1:1' (9 tests)...
========= 2546 GAME TESTS COMPLETE ======================
All 2546 required tests passed :)
BUILD SUCCESSFUL in 11m 15s
```

That is 2537 pre-existing tests plus the 9 new `breedrod1` tests. Two earlier development runs were
red and drove fixes: run 1 caught the three-recipe `count` default, the `L L` two-lead pattern, the
PowerShell-encoded non-ASCII lang fragments and a brittle world-ray teleport test (replaced by a
controlled `Player.pick` hit), plus the stale `WasteGameTests` 69 count; run 2 had only the two
listed lighting timing flakes (`tritiumpowerdelay`, `spotlightinvertedpower`) and the old ray test
before the controlled-hit rewrite. Final run is clean with no flakes. No existing test was weakened:
the only expectation edits are the documented NukeBomb2 stack 1 -> 64 and waste recipe count 69 ->
72. `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals, Silex and RBMK pellet
files/tests are unmodified; no commits were made and no temporary helper scripts remain.
