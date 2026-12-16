# recipeunblock1 - compressor, crucible, rotary furnace and other expressible recipe rows

Worktree `wt-recipeunblock1`, project `port-1.20.1`, base commit `5d881269b`. No commit made.
Originals read completely: `inventory/recipes/CompressorRecipes.java`, `CrucibleRecipes.java`,
`RotaryFurnaceRecipes.java`, `PressRecipes.java`, `anvil/AnvilRecipes.java`,
`CombinationRecipes.java`, `main/CraftingManager.java` (drone recipes), `inventory/recipes/anvil`
callers in slice-local recipe holders, plus `merge/audit_gaps2/REPORT.md` and the
`anvil2`, `drone2`, `oreproc2`, `exotic1`, `recipes2b`, `utilmachines`, `pipes1`, `deco6`,
`ammopress` notes. `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals,
`SilexRecipes`/its tests and unrelated tests were not edited.

No new items, blocks, models or textures were introduced, so there are no lang fragments
(`merge/recipeunblock1/lang_*.json` is intentionally absent) and no byte-copied assets. All new
resources are data-pack JSON (11 rotary recipes, 1 drone recipe, 2 Forge tags).

## Files

Modified Java (diff lines added/removed):

| File | +/- | Change |
|---|---:|---|
| `machine/fluidutil/CompressorRecipes.java` | +11/-17 | 4 recipes moved from `SKIPPED` into `RECIPES`; `SKIPPED` empty |
| `machine/foundry/CrucibleRecipes.java` | +50/-14 | 7 recipes added; `SKIPPED` empty |
| `machine/workshop/RotaryMaterial.java` | +5/-1 | `ALUMINIUM` (1300, Aluminum, 0xD0B8EB), `TITANIUM` (2200, Titanium, 0xA99E79) |
| `machine/workshop/RotaryFurnaceRecipe.java` | +6/-3 | allows empty item inputs when a fluid input exists (fluid-only aluminium row) |
| `machine/workshop/RotaryFurnaceRecipes.java` | +5/-4 | javadoc updated for 13 non-overlapping recipes |
| `machine/press/PressRecipes.java` | +37/-8 | 3 FLAT + 8 PLATE recipes; docs updated (32 ported / 16 blocked) |
| `machine/anvil/AnvilRecipes.java` | +116/-0 | 35 appended construction/recycling rows incl. 20 siren tracks |
| `block/deco2/PropRecycling.java` | +4/-0 | `radiorec`, `tape_recorder` recycling (PropRecycling rows 6 -> 8) |
| `block/machines7/Machines7Registration.java` | +7/-0 | `sirenTrackIds()` in original metadata 1..20 order |
| `machine/utilmachines/CombinationRecipes.java` | +13/-5 | 3 non-crude oil tar entries; docs updated |

Modified tests (count updates and exact-value checks):

| File | +/- | Change |
|---|---:|---|
| `machine/fluidutil/FluidUtilGameTests.java` | +30/-5 | compressor table 1/4 -> 5/0, all five values asserted |
| `machine/foundry/FoundryGameTests.java` | +1/-1 | crucible accounting 6/7/3 -> 13/0/3 |
| `machine/workshop/WorkshopGameTests.java` | +83/-26 | rotary count 2 -> 13, all 13 rows + tag matching asserted, old absent list replaced |
| `machine/press/PressStampGameTests.java` | +5/-5 | press total 21 -> 32, FLAT 4 -> 7, PLATE 5 -> 13; docs |
| `machine/anvil/AnvilRecipePortGameTests.java` | +2/-2 | `TOTAL_CONSTRUCTION` 123 -> 158 |
| `item/oreproc2/OreProc2GameTests.java` | +2/-2 | anvil construction count 123 -> 158 |
| `item/partsauto/PartsAutoGameTests.java` | +2/-2 | anvil construction count 123 -> 158 |
| `item/pipes/PipesGameTests.java` | +2/-2 | anvil construction count 123 -> 158 |
| `item/recipes2/Recipes2bGameTests.java` | +4/-4 | combination 47 -> 50; anvil 123 -> 158 |
| `machine/bedrock/Bedrock1GameTests.java` | +2/-2 | combination 47 -> 50 |
| `machine/utilmachines/UtilMachinesGameTests.java` | +2/-2 | combination 47 -> 50 |
| `block/deco2/Deco2PropsGameTests.java` | +1/-1 | PropRecycling appended rows 6 -> 8 |

New files:

- `src/main/java/com/hbm/port/recipe/RecipeUnblock1GameTests.java` (799 lines, 12 tests in batch `recipeunblock1`).
- `src/main/resources/data/hbm/recipes/rotary_furnace/*.json` (11 new files: 21-33 lines each; total 13 in dir).
- `src/main/resources/data/hbm/recipes/drone_patrol.json` (26 lines).
- `src/main/resources/data/forge/tags/items/gems/coke.json` (8 lines: `coke_coal`, `coke_lignite`, `coke_petroleum`).
- `src/main/resources/data/forge/tags/items/ingots/hardplastic.json` (7 lines: `ingot_pc`, `ingot_pvc`).
- `merge/recipeunblock1/NOTES.md` (this file), `merge/recipeunblock1/TEST_OUTPUT.txt` (443 lines).

`HbmPort.java` needs no change: no registries/events were added. The new tag and recipe JSONs are
data-pack resources; the two new `RotaryMaterial` enum constants and recipe rows are read at
runtime through the existing `WorkshopRegistration` recipe type/serializer and existing
`AnvilRecipes`/`CombinationRecipes`/`PressRecipes` tables. No merge call is required.

## 1. Compressor (`CompressorRecipes`, Java table)

All five original entries now in `RECIPES` keyed by `(input type, input pressure)`;
`SKIPPED` is empty. One new-port row was already present (PETROLEUM@0).

| Key | Input mB | Output | Output mB | Output pressure | Duration |
|---|---:|---|---:|---:|---:|
| PETROLEUM@0 (existing) | 2,000 | PETROLEUM | 2,000 | 1 | 20 |
| PETROLEUM@1 (added) | 2,000 | LPG | 1,000 | 0 | 20 |
| BLOOD@3 (added) | 1,000 | HEAVYOIL | 250 | 0 | 200 |
| PERFLUOROMETHYL@0 (added) | 1,000 | PERFLUOROMETHYL | 1,000 | 1 | 50 |
| PERFLUOROMETHYL@1 (added) | 1,000 | PERFLUOROMETHYL_COLD | 1,000 | 0 | 50 |

## 2. Crucible (`CrucibleRecipes`, Java table)

`ALL` 6 -> 13, `SKIPPED` 7 -> 0, `GT6_ONLY` stays 3 (`steelWrought`, `steelPig`, `steelMeteoric`).
All seven added rows use existing `MoltenMaterials` entries (`HEMATITE`, `MALACHITE`, `CADMIUM`,
`ARSENIC`, `STRONTIUM`, `CALCIUM`, `MAGTUNG`, `MUD`, `CDALLOY`, `ABRONZE`, `CMB`, `BSCCO`,
`SCHRABIDIUM`) and existing items (`stone_resource_hematite`, `stone_resource_malachite`,
`ingot_cdalloy`, `ingot_arsenic_bronze`, `ingot_combine_steel`, `ingot_magnetized_tungsten`,
`ingot_bscco`). Quantities: `n = NUGGET.q(1) = 8`, `i = INGOT.q(1) = 72`. Rows appended after the
six pre-existing rows so existing indices do not move.

| Name | Freq | Icon | Inputs (material x quanta) | Outputs |
|---|---:|---|---|---|
| `crucible.hematite` | 6 | `stone_resource_hematite` | HEMATITE 144, FLUX 16 | IRON 72, SLAG 24 |
| `crucible.malachite` | 6 | `stone_resource_malachite` | MALACHITE 144, FLUX 16 | COPPER 72, SLAG 24 |
| `crucible.cdalloy` | 9 | `ingot_cdalloy` | STEEL 64, CADMIUM 8 | CDALLOY 72 |
| `crucible.abronze` | 9 | `ingot_arsenic_bronze` | COPPER 64, ARSENIC 8, FLUX 24 | ABRONZE 72, SLAG 24 |
| `crucible.cmb` | 3 | `ingot_combine_steel` | MAGTUNG 48, MUD 24 | CMB 72 |
| `crucible.magtung` | 3 | `ingot_magnetized_tungsten` | TUNGSTEN 72, SCHRABIDIUM 8 | MAGTUNG 72 |
| `crucible.bscco` | 3 | `ingot_bscco` | BISMUTH 16, STRONTIUM 16, CALCIUM 16, COPPER 24 | BSCCO 72 |

## 3. Rotary furnace (`RotaryFurnaceRecipes`, data-pack JSON)

Original source has **13** recipe registrations (not 14/12 as the audit estimate); port 2 -> 13.
`RotaryMaterial` gained `ALUMINIUM(1300, "Aluminum", "Aluminum", 0xD0B8EB)` and
`TITANIUM(2200, "Titanium", "Titanium", 0xA99E79)` with the original `Mats` ids/colours.
`RotaryFurnaceRecipe` now permits `inputs: []` when a fluid input is present (needed by the
original fluid-only aluminium row); it still rejects a recipe with neither item nor fluid input.
No network serializer change was needed (the existing length-prefixed ingredient list already
handles zero items).

| File (`data/hbm/recipes/rotary_furnace/`) | Output | Dur | Steam/tick | Fluid in | Inputs (count) |
|---|---|---:|---:|---|---|
| `steel_from_iron.json` (existing) | Steel 72 | 100 | 100 | - | `forge:ingots/iron` 1, `forge:gems/coal` 1 |
| `steel_from_coke.json` | Steel 72 | 100 | 100 | - | `forge:ingots/iron` 1, `forge:gems/coke` 1 |
| `steel_from_fragments_and_coal.json` | Steel 144 | 200 | 25 | - | `bedrock_ore_fragment_iron` 9, `forge:gems/coal` 1 |
| `steel_from_fragments_and_coke.json` | Steel 144 | 200 | 25 | - | `bedrock_ore_fragment_iron` 9, `forge:gems/coke` 1 |
| `steel_from_fragments_coke_and_flux.json` | Steel 288 | 400 | 25 | - | `bedrock_ore_fragment_iron` 9, `forge:gems/coke` 1, `powder_flux` 1 |
| `desh_from_lightoil.json` | WorkersAlloy (Desh) 72 | 100 | 200 | LIGHTOIL 100 | `powder_desh_ready` 1 |
| `gunmetal_from_copper.json` (existing) | GunMetal 288 | 200 | 100 | - | `ingot_copper` 3, `ingot_aluminium` 1 |
| `weaponsteel_from_gas_coker.json` | WeaponSteel 72 | 200 | 400 | GAS_COKER 100 | `forge:ingots/steel` 1, `powder_flux` 2 |
| `saturnite_from_reformgas.json` | Saturnite 144 | 200 | 400 | REFORMGAS 250 | `powder_dura_steel` 4, `forge:dusts/copper` 1 |
| `saturnite_from_reformgas_and_borax.json` | Saturnite 288 | 200 | 300 | REFORMGAS 250 | `powder_dura_steel` 4, `forge:dusts/copper` 1, `powder_borax` 1 |
| `aluminium_from_sodium_aluminate.json` | Aluminum 144 | 100 | 400 | SODIUM_ALUMINATE 150 | none (fluid-only) |
| `aluminium_from_sodium_aluminate_and_flux.json` | Aluminum 216 | 40 | 200 | SODIUM_ALUMINATE 150 | `powder_flux` 2 |
| `titanium_from_tetrachloride.json` | Titanium 288 | 40 | 100 | TITANIUM_TETRACHLORIDE 1,000 | `powder_flux` 1 |

`ANY_COKE.gem()` is the new `forge:gems/coke` tag (all three coke items); `IRON.fragment()` is the
existing flattened `bedrock_ore_fragment_iron` item; `DURA.dust()` is `powder_dura_steel`; other
dusts/ingots keep their existing Forge tags. No rotary recipe stays skipped.

## 4. Press (`PressRecipes`, Java table)

Counts: total **21 -> 32** (FLAT 4 -> 7, PLATE 5 -> 13, WIRE 11 unchanged, CIRCUIT 1 unchanged,
C9/C50/PRINTING all 0). The original PLATE loop had 13 materials (not the 5 previously ported) and
the original FLAT table had 11 rows (4 dust + biomass + coke + meteorite sword + resin + 3
briquettes). Added rows:

| Stamp | Input | Output | Count |
|---|---|---|---:|
| FLAT | `hbm:biomass` | `hbm:biomass_compressed` | 1 |
| FLAT | `forge:gems/coke` (any of 3 coke items) | `hbm:ingot_graphite` | 1 |
| FLAT | `minecraft:jungle_log` (old `Blocks.log` meta 3) | `hbm:ball_resin` | 1 |
| PLATE | `forge:ingots/iron` | `hbm:plate_iron` | 1 |
| PLATE | `forge:ingots/gold` | `hbm:plate_gold` | 1 |
| PLATE | `forge:ingots/durasteel` | `hbm:plate_dura_steel` | 1 |
| PLATE | `hbm:ingot_combine_steel` | `hbm:plate_combine_steel` | 1 |
| PLATE | `hbm:ingot_gunmetal` | `hbm:plate_gunmetal` | 1 |
| PLATE | `hbm:ingot_weaponsteel` | `hbm:plate_weaponsteel` | 1 |
| PLATE | `forge:ingots/saturnite` | `hbm:plate_saturnite` | 1 |
| PLATE | `hbm:ingot_schrabidium` | `hbm:plate_schrabidium` | 1 |

Still skipped 16 original rows: FLAT `meteorite_sword_reforged -> meteorite_sword_hardened`
(input item not registered) and 3 FLAT briquette rows (`briquette` item not registered); 4 C9/C50
casing rows (`casing` item not registered); 8 PRINTING rows (`page_of_*` items not registered).
Ammo/printing stamps remain unregistered.

## 5. Anvil (`AnvilRecipes`, Java table) + PropRecycling

`AnvilRecipes.getConstruction()` **123 -> 158** (+35 appended after every earlier row, preserving
earlier packet indices). `availableRecipes()` = 158 construction + 8 PropRecycling = 166.
All values below are exact original lines (143-150, 187-189, 388-394, 481-488, 498-505, 513-518,
543-545, 553-559, 626-630, 803-818, 918-922, 969-974).

| Original row | Output / inputs | Tier | Overlay |
|---|---|---:|---|
| Plate loop x6 | `ingot_dura_steel` (tag) -> `plate_dura_steel`; `ingot_combine_steel` -> `plate_combine_steel`; `ingot_gunmetal` -> `plate_gunmetal`; `ingot_schrabidium` -> `plate_schrabidium`; `ingot_weaponsteel` -> `plate_weaponsteel`; `forge:ingots/saturnite` -> `plate_saturnite` | 3 | SMITHING |
| 187-189 | `ingot_dineutronium` x4 + `depth_brick` x1 -> `depth_dnt` x1 | 1916169 | CONSTRUCTION |
| 388-394 | `forge:plates/cast_steel` x4, `forge:ingots/tungsten` x8, `machine_transformer` x1, `arc_electrode` x2 -> `machine_arc_welder` x1 | 2 | CONSTRUCTION |
| 481-488 | `hbm:machines3_concrete` x8, `forge:ingots/steel` x8, `plate_polymer` x12, `coil_copper` x8 -> `substation` x2 | 2 | CONSTRUCTION |
| 498-505 | `forge:plates/steel` x16, `hbm:machines3_concrete` x64, `steel_grate` x4, `filter_coal` x4 -> `chimney_industrial` x1 | 3 | CONSTRUCTION |
| 513-518 | `tank_steel` x1, `forge:plates/lead` x2, `nuclear_waste_vitrified` x10 -> `vitrified_barrel` x1 | 3 | CONSTRUCTION |
| 543-545 | `plate_weaponsteel` x4, `ingot_starmetal` x1, `forge:wires/fine/magnetizedtungsten` x8 -> `plate_armor_lunar` x1 | 4 | CONSTRUCTION |
| 553-559 | `missile_doomsday_rusted` x1, `forge:ingots/hardplastic` x8, `forge:plates/welded/aluminum` x2, `billet_pu239` x3 -> `missile_doomsday` x1 | 5 | CONSTRUCTION |
| 969-974 | `vitrified_barrel` x1 -> `tank_steel` x1, `plate_lead` x2, `nuclear_waste_vitrified` x10 | 3 | RECYCLING |
| 918-922 | `rbmk_storage` x1 -> `rbmk_blank` x1, `crate_steel` x2 | 4 | RECYCLING |
| 626-630 x20 | `forge:plates/steel` x1 + `plate_polymer` x1 -> each `siren_track_*` (metadata 1..20 order: hatch, atuopilot, ams_siren, blast_door, apc_loop, klaxon, klaxon_a, klaxon_b, siren, classic, bank_alarm, beep_siren, container_alarm, sweep_siren, strider_siren, air_raid, nostromo_siren, eas_alarm, apc_pass, razortrain) | 2 | CONSTRUCTION |
| 803-811 (PropRecycling) | `radiorec` -> `plate_steel` x4, `wire_fine_copper` x1, `circuit_vacuum_tube` x1 @0.5, `ingot_polymer` x1 @0.25 | 2 | RECYCLING |
| 812-818 (PropRecycling) | `tape_recorder` -> `ingot_steel` x1, `ingot_tungsten` x1 @0.25 | 2 | RECYCLING |

New tag `forge:ingots/hardplastic` = `ingot_pc` + `ingot_pvc` (original `ANY_HARDPLASTIC.ingot()`).
`hbm:machines3_concrete` was already the port translation of `ANY_CONCRETE.any()` (Wiring2 pylon).

Already ported elsewhere (verified, no duplicate added): `deco_asbestos`/`pole_top`/
`pole_satellite_receiver` recycling (Deco6 `appendRecipes`), `deco_computer`/4 `deco_crt`/
`filing_cabinet` recycling (PropRecycling), pile rods + RBMK `moderator`/`control_mod`/
`rod_reasim_mod`/`rod_mod` (PileRegistration), fluid duct box/exhaust loop (DuctsRegistration),
red cable box loop + large red pylon (Wiring2Registration), stirling/steel stirling/steam engine
construction+recycling (EngineRecipes), thresher (Machines3), cooling towers (Machines5),
`platemetal` deco block, electric heater, deuterium extractor, fusion heater/hatch recycling,
all 18 stamp conversions, shell/pipe loops, `chunk_rare` recycling, `bat9000` recycling, all
ingot->plate and wire loop rows that had port tags/items of those earlier slices.

Still absent anvil rows with exact reasons:
- `yellow_barrel` construction/recycling: `yellow_barrel` block is not registered.
- Open demon core: `demon_core_open` item is not registered (only `demon_core_closed`).
- `wings_limp`: item not registered.
- `plate_armor_fau`: `ingot_meteorite_forged` item not registered.
- Deuterium tower construction: original uses `Fluids.SOURGAS.getDict(1_000)` x8, a fluid-dict
  crafting ingredient that vanilla 1.20.1 `Ingredient` cannot express (no custom anvil recipe type).
- Toaster recycling x3: original outputs include `ModItems.fusion_core` (`fusion_core` item is not
  registered), so the rows stay out; `deco_toaster*` blocks themselves exist.
- Ammo stamps x4 (`stamp_9`, `stamp_50`, `stamp_desh_9`, `stamp_desh_50` absent) and molds
  16, 17, 22-28 (`ItemMold` has only ids 0,1,2,3,4,8,9,10,11,12,13,19,20,21).

## 6. Combination oven (`CombinationRecipes`, Java table)

Count **47 -> 50**. Added exact rows (no fluid, output count 1):
`oil_tar_crack -> coke_petroleum`; `oil_tar_coal -> coke_coal`; `oil_tar_wood -> coke_coal`
(crude `oil_tar -> coke_petroleum` already existed). Remaining skipped: 3 briquette entries
(`briquette` item absent): coal briquette -> coke_coal + 150 COALCREOSOTE, lignite briquette ->
coke_lignite + 100 COALCREOSOTE, wood briquette -> charcoal + 500 WOODOIL.

## 7. Drone (`CraftingManager` 884-891)

Added `data/hbm/recipes/drone_patrol.json`: shaped `" P " / "HCH" / " B "` with
P=`forge:ingots/plastic`, H=`hbm:pipes_steel`, C=`hbm:circuit_vacuum_tube`, B=`hbm:shell_steel`,
result 2 `hbm:drone`. The two original express recipes (lines 886 and 888, `TI.plateWelded()` +
`Fluids.KEROSENE.getDict(1_000)`) remain skipped: fluid-dictionary crafting ingredient cannot be
expressed in vanilla 1.20.1 crafting JSON. Existing `drone.json`, chunk-loading upgrade and
downgrade recipes unchanged.

## 8. Other skip lists audited (no changes)

- PUREX: `SKIPPED_NAMES` = 2 (`purex.watznaqadah`, `purex.watznaqadria`), both dead external
  naquadria ore-dict entries (original conditional; HBM defines no naquadria item); 50 loaded.
- Cyclotron: 2 skipped `dustPhosphorus` rows dead in original (no `powder_phosphorus` item/source);
  40 loaded.
- SILEX: deliberately untouched (39 enumerated loaded, 255 RBMK pellet rows + `ore_tikite` blocked;
  another worktree handles RBMK pellets).
- Arc welder: 30 JSONs; 9 special missile rows still blocked because `missile_anti_ballistic`,
  `_bhole`, `_emp`, `_emp_strong`, `_micro`, `_schrabidium`, `_shuttle`, `_stealth`, `_taint`
  items are not registered.
- Arc furnace: 76 JSONs; 6 dead liquid rows remain absent by design.
- Assembly 547/544, precision assembler 0 skips, chemical plant 82/0, mixer 50/0, plasma forge 51
  names complete, exposure chamber 4, electrolyser metal 36, shredder 135, pyro oven 70, coker 33,
  cracking 12, fraction 19, refinery 4, solidifier 47, liquefactor 34, soldering 27 (rtty_card
  external OpenComputers) unchanged; no newly unblocked rows found.
- Centrifuge 149 / crystallizer 283 unchanged: skipped blocks/items (`ore_tikite`,
  `ore_nether_fire`, `oreRareEarth`, `scrap_plastic`, `chemical_dye_*`, `circuit_star_piece`,
  meteorite-sword chain, certus-quartz external) still absent; white-phosphorus/cinnabar rows are
  dead in original.
- Ammo press 13/92 unchanged: remaining rows need absent `casing` subtypes, fluid-dict ingredients
  or absent `ammo_ct_hook`/`ammo_ct_mortar` outputs.
- Bobmazon skipped lists rechecked: `gun_kit_1`, `matchstick`, `vending_machine:1`,
  `ammo_container`, kits, loot crates/books, spawn items, `ingot_chainsteel`, `ntm_dirt`, etc.
  remain absent; no new expressible offer.

## 9. Tests and verification

New `RecipeUnblock1GameTests` (12 tests, `@GameTest(..., batch = "recipeunblock1")`):
1. `compressorAllFiveRecipesMatchOriginal` - 5/0 count, all five exact values, wrong keys absent.
2. `compressorRunsEveryNewRecipeInMachine` - real compressor runs LPG, BLOOD->HEAVYOIL,
   PERFLUOROMETHYL@0->@1, PERFLUOROMETHYL@1->COLD with exact fills/pressures/power.
3. `crucibleAllThirteenRecipesMatchOriginal` - 13/0/3 count, all seven new rows' freq/icon/quanta,
   GT6-only names absent.
4. `crucibleConvertsCdAlloyInMachine` - real crucible converts 64 steel + 8 cadmium into 72 CdAlloy.
5. `rotaryAllThirteenRecipesMatchOriginal` - 13 loaded, every row's output/dur/steam/fluid/counts,
   all tag members accepted and dirt rejected, new RotaryMaterial ids/colours, tags.
6. `rotaryRunsFragmentRecipeInMachine` - 9 fragments + coal -> 144 Steel in 200-206 ticks, 25
   steam/tick consumed, spent steam returned.
7. `rotaryRunsFluidOnlyAluminiumRecipe` - 150 mB SODIUM_ALUMINATE -> 144 Aluminum (100 duration,
   completes on 101st tick boundary like existing steel test), fluid consumed.
8. `pressRecipesAndCountsMatchOriginal` - 32 total (7/13/11/1), all 11 new rows exact, wrong
   inputs rejected, blocked blocker items absent.
9. `anvilAddedRecipesMatchOriginal` - 158 construction; 6 plates + depth DNT + arc welder +
   substation + chimney + vitrified barrel + lunar plate + doomsday missile + 2 recycling rows +
   20 siren tracks + 2 PropRecycling rows with exact tiers/overlays/ingredients/outputs/chances.
10. `anvilStillBlockedRowsStayAbsent` - blocked items/molds/toaster/fau/tower/yellow barrel absent.
11. `combinationTarRecipesMatchOriginal` - 50 entries, 3 new tar rows plus crude, briquette absent.
12. `droneBasePatrolRecipeCraftsTwoDrones` - real 3x3 craft yields 2 drones from polymer or
    bakelite, rejects iron ingot.

Verification: deleted `run/world`, ran `.\\gradlew.bat build runGameTestServer --console=plain`.
First run caught `filter_coal` being looked up in the wrong missing-item map (runtime NPE) plus
one test double-prefix and 100-vs-101 FP boundary; fixed. Final run: **All 2534 required tests
passed**, BUILD SUCCESSFUL, batch `recipeunblock1:1` (12 tests) included; full log in
`merge/recipeunblock1/TEST_OUTPUT.txt`. No flake rerun was needed on the final run.

## Deviations / notes

- Audit estimate "rotary furnace 14 original / 12 missing" is off by one: original
  `RotaryFurnaceRecipes.java` registers 13 recipes (11 missing), all 13 now loaded.
- Audit estimate "4 briquettes" for press: original `PressRecipes` has 3 briquette FLAT rows
  (coal, lignite, wood); the fourth `EnumBriquetteType` value is not used by PressRecipes.
- The audit's Anvil line listed several rows as still deferred that earlier slices had already
  added through `AnvilRecipes.Available` machine appends (`PropRecycling`, `Deco6Registration`,
  `DuctsRegistration`, `Wiring2Registration`, `PileRegistration`, `EngineRecipes`,
  `Machines3Registration`, `Machines5Registration`); those were verified, not duplicated.
- `depth_dnt`, arc welder, substation, chimney industrial, lunar plate, doomsday missile, RBMK
  storage recycling, vitrified barrel rows and siren tracks were expressible once current items
  and the `forge:ingots/hardplastic`/`hbm:machines3_concrete` translations existed; `depth_dnt`
  uses the original `DNT` frame's `ingot_dineutronium` (not a nonexistent `ingot_dnt`) and keeps
  the original odd tier `1916169`.
- `forge:gems/coke` and `forge:ingots/hardplastic` are new tags following the existing
  `forge:ingots/plastic` convention (drops the original "Any" prefix); `forge:gems/coal` remains
  coal-only, so coal and coke press/rotary rows do not cross-match.
- No new lang keys or item/block assets; no `merge/recipeunblock1/lang_*.json` fragments.
