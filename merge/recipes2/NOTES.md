# Second recipe audit (`merge/recipes2`)

Port of the remaining crafting-table, anvil and assembly-machine recipes of the 1.7.10 mod whose
output **and every ingredient** exist in the 1.20.1 port. Source of truth is
`src/main/java/com/hbm/main/CraftingManager.java` (+ `crafting/*.java`),
`com/hbm/inventory/recipes/anvil/AnvilRecipes.java` and
`com/hbm/inventory/recipes/AssemblyMachineRecipes.java`. Counts, patterns, tiers, durations,
power, pools and groups are copied from the original; nothing was invented or substituted.

- Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-recipes2`
- Project: `port-1.20.1`
- New crafting data: `port-1.20.1/src/main/resources/data/hbm/recipes/`
- New assembly data: `port-1.20.1/src/main/resources/data/hbm/recipes/assembly/`
- Tests: `com.hbm.port.recipe.RecipeAudit2GameTests` (4 game tests)

## Result

| Item | Count |
|---|---|
| Crafting-table recipe JSONs added | 9 |
| Assembly recipe JSONs added | 2 |
| Anvil construction recipes added | 2 |
| Anvil smithing recipes added | 0 |
| Lang keys added | 0 |
| Game tests before | 314 |
| Game tests after | 318 (all passed) |

Verification (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

```
========= 318 GAME TESTS COMPLETE ======================
All 318 required tests passed :)
====================================================
BUILD SUCCESSFUL in 48s
```

Full tail in `merge/recipes2/TEST_OUTPUT.txt`.

## Ported crafting-table recipes (9)

| # | Result | Count | JSON file | Original (`CraftingManager`) | Ingredients |
|---|---|---|---|---|---|
| 1 | `hbm:canister_empty` | 2 | `canister_empty.json` | L135 `S / AA / AA` | `S`=STEEL.plate -> `forge:plates/steel` (1), `A`=AL.plate -> `forge:plates/aluminum` (4) |
| 2 | `hbm:gas_empty` | 2 | `gas_empty.json` | L136 `S / AA / AA` | `S`=CU.plate -> `forge:plates/copper` (1), `A`=STEEL.plate -> `forge:plates/steel` (4) |
| 3 | `hbm:fluid_duct` | 8 | `fluid_duct_from_iron_plate.json` | L566 `IAI / "   " / IAI` (meta 1) | `I`=IRON.plate -> `forge:plates/iron` (4), `A`=AL.plate -> `forge:plates/aluminum` (2) |
| 4 | `hbm:solar_mirror` | 3 | `solar_mirror.json` | L295 `AAA / " B " / SSS` | `A`=AL.plate (3), `B`=`hbm:steel_beam` (1), `S`=STEEL.ingot (3) |
| 5 | `hbm:upgrade_template` | 1 | `upgrade_template.json` | L307 `WIW / PCP / WIW` | `W`=CU.wireFine -> `forge:wires/fine/copper` (4), `I`=IRON.plate (2), `P`=`hbm:plate_polymer` (2), `C`=ANALOG circuit -> `hbm:circuit_analog` (1) |
| 6 | `hbm:fluid_identifier` | 1 | `fluid_identifier.json` | L844 `D / C / P` | `D`="dye" -> `forge:dyes` (1), `C`=VACUUM_TUBE -> `hbm:circuit_vacuum_tube` (1), `P`=IRON.plate (1) |
| 7 | `hbm:fluid_tank_empty` | 8 | `fluid_tank_empty.json` | L584 `121 / 1G1 / 121` | `1`=AL.plate (6), `2`=IRON.plate (2), `G`=paneGlass -> `forge:glass_panes` (1) |
| 8 | `hbm:fluid_tank_lead_empty` | 4 | `fluid_tank_lead_empty.json` | L585 `LUL / LTL / LUL` | `L`=PB.plate (8), `U`=U238.billet -> `hbm:billet_u238` (1), `T`=`hbm:fluid_tank_empty` (1) |
| 9 | `hbm:fluid_barrel_empty` | 2 | `fluid_barrel_empty.json` | L586 `121 / 1G1 / 121` | `1`=STEEL.plate (6), `2`=AL.plate (2), `G`=paneGlass (1) |

Notes:

- The three `fluid_duct` recipes (L565 steel, L566 iron, L567 colored) all return `hbm:fluid_duct`
  because the port has no block metadata; the original variants differ only in the pipe texture.
  The pre-existing `RecipePortGameTests` assertion "exactly two duct recipes" was therefore changed
  to three in this slice.
- `fluid_identifier` is the port id of the original `fluid_identifier_multi`; the original output
  metadata (`OreDictionary.WILDCARD_VALUE`) only existed to make the NEI handler show every fluid,
  which the port's NBT identifier does not need.
- The five container recipes were previously not expressible because the container items did not
  exist yet; the container slice added them, not this one.

## Ported assembly-machine recipes (2)

| # | Result | Count | JSON file | Original (`AssemblyMachineRecipes`) | Inputs (count) | Duration / power | Pool / group |
|---|---|---|---|---|---|---|---|
| 1 | `hbm:plate_gold` | 1 | `assembly/plate_gold.json` | L68 `ass.plategold` | `forge:ingots/gold` (1) | 60 / 100 | `alt.plates` / `autoswitch.plates` |
| 2 | `hbm:plate_bismuth` | 1 | `assembly/plate_bismuth.json` | L87-88 `ass.platebismuth` | `hbm:nugget_bismuth` (2), `hbm:billet_u238` (2), `forge:dusts/niobium` (1) | 200 / 100 | none / none |

## Ported anvil construction recipes (2)

| # | Output | Count | Original (`AnvilRecipes`) | Ingredients (count) | Tier | Overlay |
|---|---|---|---|---|---|---|
| 1 | `hbm:plate_gold` | 1 | L143-150 material loop | `forge:ingots/gold` (1) | 3 | SMITHING |
| 2 | `hbm:plate_bismuth` | 1 | L530-532 | `hbm:nugget_bismuth` (2), `hbm:billet_u238` (2), `forge:dusts/niobium` (1) | 4 | CONSTRUCTION |

Notes:

- The material loop in the original runs over `Mats.orderedList` and adds an ingot -> plate recipe
  for every material with both an `ingot<Mat>` and a `plate<Mat>` ore dictionary entry.
  `OreDictManager` registers `GOLD.plate(plate_gold)`, and the port now ships `hbm:plate_gold`
  behind `forge:plates/gold`, so gold joins the six materials that were already ported.
  `plateBismuth` has **no** ore dictionary entry in 1.7.10 (only the dedicated construction recipe),
  so the loop must not add bismuth; it is added only once, from L530-532.
- No smithing entry could be added. The port already has the only smithing output that exists
  (steel anvil); all other original outputs (`anvil_desh`, `anvil_saturnite`, ...) and the
  `AnvilSmithingHotRecipe`/`AnvilSmithingMold`/cyanide/rename classes remain unported.

## Skipped crafting-table recipes (output ported, ingredient missing)

| Original | Result | Missing id(s) |
|---|---|---|
| L232 | `hbm:machine_electric_furnace` | `forge:plates/cast_copper` (`CU.plateCast()`); beryllium ingot, coils and furnace exist |
| L294 | `hbm:machine_solar_boiler` | `hbm:shell` / `forge:shells/steel` (`STEEL.shell()`); steel ingots and `forge:dyes/black` exist |
| L125 | `hbm:circuit_controller_chassis` | `hbm:crt_display`, `forge:ingots/any_plastic` |
| L308 | `hbm:upgrade_template` | `forge:ingots/any_plastic` (the port has only `hbm:plate_polymer`) |
| L427 | `hbm:brick_compound` | `forge:bolts/steel`, `forge:tar` |
| L335, L336 | `hbm:blades_steel`, `hbm:blades_titanium` (repair) | 1.20.1 JSON cannot express "any damaged item" (`OreDictionary.WILDCARD_VALUE`) |
| L639-646 | `hbm:fluid_duct` fluid conversions | per-fluid metadata / NBT identifiers; the port duct stores the fluid in NBT |
| L713 | `hbm:upgrade_nullifier` | `hbm:powder_fire` (upgrade_template now exists) |
| L714-717 | `hbm:upgrade_smelter`, `upgrade_shredder`, `upgrade_centrifuge`, `upgrade_crystallizer` | `hbm:machine_transformer`, `hbm:centrifuge_element`, `forge:ingots/any_plastic`, filled peroxide barrel |
| L718 | `hbm:upgrade_screm` | `hbm:crystal_xen` |
| L719 | `hbm:upgrade_gc_speed` | `forge:ingots/rubber`, `hbm:coil_gold` |
| L721-723 | `hbm:upgrade_stack` 0/1/2 | `hbm:part_generic` (`PISTON_PNEUMATIC`/`HYDRAULIC`/`ELECTRIC`) |
| L724-726 | `hbm:upgrade_ejector` 0/1/2 | output not ported (`hbm:upgrade_ejector`) |
| L932 | `hbm:upgrade_5g` | output not ported |
| L943-950 | `hbm:ore_uranium` (LBSM) | `hbm:ore_uranium_scorched`, `hbm:ore_nether_uranium_scorched`, `hbm:ore_sellafield_uranium_scorched` + config gate |
| L952-958 | `hbm:plate_*` 2x2 (LBSM) | config gate `GeneralConfig.enableLBSM = false`; see deviations |

## Ported outputs that still have no crafting-table recipe

These are not craftable at a crafting table in 1.7.10 either; they come from other systems or are
blocked in that system. No fallback recipe was added.

| Output | Original acquisition | Port status |
|---|---|---|
| `hbm:machine_condenser` | no table recipe (L835 blocked by `CU.plateCast()`); no anvil recipe at all | absent |
| `hbm:machine_solar_boiler` | table L294, blocked by `STEEL.shell()` | absent |
| `hbm:machine_shredder`, `hbm:machine_assembly_machine` | assembly `ass.shredder`/`ass.assembler` | ported |
| `hbm:machine_centrifuge` | assembly `ass.centrifuge` | blocked: `hbm:centrifuge_element`, `forge:ingots/any_plastic` |
| `hbm:machine_industrial_turbine` | assembly `ass.iturbine` | blocked: `hbm:turbine_titanium`, `forge:ingots/rubber` |
| `hbm:machine_fluidtank` | assembly `ass.tank` | blocked: `hbm:shell` |
| `hbm:machine_pumpjack` | assembly `ass.pumpjack` | blocked: `forge:plates/dura`, `forge:plates/welded/steel`, `forge:pipes/steel`, `hbm:motor_desh`, `hbm:drill_titanium` |
| `hbm:ore_oil`, `hbm:ore_oil_empty`, `hbm:ore_oil_sand`, `hbm:oil_pipe` | world generation / placed by the pumpjack | no recipe by design |
| `hbm:oil_tar` | ore drop / centrifuge | no table recipe |
| `hbm:anvil_steel` | anvil smithing (ported) | ported |
| `hbm:plate_*` material plates | assembly (`ass.plate*`) / anvil loop | ported |
| `hbm:upgrade_speed_*`, `upgrade_effect_*`, `upgrade_power_*`, `upgrade_overdrive_*` | soldering station / precision assembly / assembly | different recipe system, outside this slice |
| circuits other than vacuum tube/numitron/capacitor/tantalum capacitor/PCB | assembly / precision assembly / soldering | different recipe system |

## Skipped anvil recipes

Compared with the first anvil audit (32 construction, 2 smithing) the only newly expressible entries
were the two above (34 construction now). Still absent:

- 13 stamp entries for `stamp_*_wire`, `stamp_*_circuit`, `stamp_desh_*`; outputs unported.
- 13 ammo/mold construction entries; `hbm:mold`, `hbm:mold_base`, `forge:ingots/gunmetal`,
  `forge:ingots/weaponsteel` unported.
- 20 siren entries; `hbm:siren_track` unported.
- All remaining fixed construction entries (machines, barrels, RBMK, deco recycling) — every one
  names an unported output or ingredient; the full list is in `merge/anvil2/NOTES.md` and still
  applies (only `plate_bismuth` and the gold material-loop entry moved out of it).
- All other smithing entries (16 anvil upgrades, 18 hot recipes, `wings_murk`, `flask_infusion`,
  `ingot_gunmetal`, 17 mold entries, cyanide and rename). The `AnvilSmithingHotRecipe`,
  `AnvilSmithingMold`, `AnvilSmithingCyanideRecipe` and `AnvilSmithingRenameRecipe` classes are not
  ported; adding them would be a new smithing mechanism, not a recipe transfer.

## Skipped assembly recipes (output ported)

| Original | Result | Missing id(s) |
|---|---|---|
| L127 | `hbm:circuit_chip` (`ass.chip`) | `forge:wires/fine/gold` |
| L129 | `hbm:circuit_chip_bismoid` | `forge:nuggets/any_bismoid` |
| L131 | `hbm:circuit_chip_quantum` | `forge:ingots/any_hardplastic`, `forge:wires/dense/bscco`, `hbm:pellet_charged` |
| L133 | `hbm:circuit_atomic_clock` | `forge:ingots/any_plastic`, `forge:dusts/sr` |
| L137 | `hbm:circuit_analog` (`ass.analogAlt`) | `forge:ingots/any_plastic` |
| L139 | `hbm:circuit_basic` (`ass.factorioChip`) | `forge:ingots/rubber` |
| L141 | `hbm:circuit_atomic_clock` (`ass.atomicClockAlt`) | `forge:ingots/any_plastic`, `forge:dusts/cs137` |
| L279 | `hbm:machine_centrifuge` | `hbm:centrifuge_element`, `forge:ingots/any_plastic` |
| L301 | `hbm:machine_pumpjack` | `forge:plates/dura`, `forge:plates/welded/steel`, `forge:pipes/steel`, `hbm:motor_desh`, `hbm:drill_titanium` |
| L434 | `hbm:machine_industrial_turbine` | `hbm:turbine_titanium`, `forge:ingots/rubber` |
| L472 | `hbm:machine_fluidtank` | `hbm:shell` |
| L631-636 | `hbm:upgrade_overdrive_1..3` | `forge:ingots/bigmt`, `forge:ingots/any_hardplastic`, `hbm:ingot_cft`, `forge:ingots/any_bismoidbronze` |
| L1130 | `hbm:fluid_pack_empty` (`ass.emptypackage`) | `forge:ingots/any_plastic` (titanium plate exists) |
| plate recipes for schrabidium/combine steel/gunmetal/weaponsteel/saturnite/dura | — | those plate items are not ported |

All other assembly recipes have unported outputs and were not considered.

## Deviations / port conventions

1. **Fluid duct metadata.** The port has one `hbm:fluid_duct` item; the three original
   `fluid_duct_neo` metadata variants collapse onto it. The existing test that asserted two duct
   recipes was updated to three (a genuine change in the ported set, not a loosened check).
2. **Gold plate anvil entry.** The port writes the material loop out explicitly; gold was missing
   because `plate_gold` did not exist. It is now added with the loop's tier (3) and SMITHING overlay.
   The gold plate is not duplicated by the bismuth-style dedicated recipe because 1.7.10 has no
   `plateBismuth` ore dictionary entry and no corresponding entry for gold.
3. **Bismuth recipe split.** `hbm:plate_bismuth` exists twice in the original: the assembly recipe
   `ass.platebismuth` (L87) and the anvil construction entry (L530). Both are ported; neither is a
   duplicate of the anvil material loop.
4. **LBSM recipes.** `GeneralConfig.enableLBSM` defaults to `false`, so the 2x2 plate recipes
   (L952-958) and the scorched-ore washing recipes (L943-950) are not part of the default game and
   stay skipped. The port already contains `plate_iron_from_ingots.json` from that same LBSM block
   (ported by an earlier slice to unlock the iron recipes). That pre-existing file was left
   untouched; this slice did not add the remaining six LBSM plate variants, to keep the default
   configuration faithful.
5. **Assembly test counts.** The port's `AssemblyRecipes.available` exposes pooled + unpooled
   recipes, so adding `plate_gold` (pooled) and `plate_bismuth` (unpooled) changes:
   `all()` 8 -> 10, `available(POOL_PLATES)` 8 -> 10, sorted copper index 3 -> 4,
   backwards cycle from copper `plate_aluminium` -> `plate_bismuth`.
6. **Anvil construction count.** 32 -> 34. The existing `AnvilRecipePortGameTests` constant and the
   expected list were updated in this slice.
7. **Assembly skipped-recipe probe.** `AssemblyDataGameTests` used `plate_gold` as a documented
   absent recipe. It is now ported, so the probe uses `machine_pumpjack` (still blocked by missing
   DURA plate/welded steel/steel pipe/motor_desh/drill_titanium) instead.
8. **No lang changes.** Every new result already has a translation key in all 10 locales
   (`canister_empty`, `gas_empty`, `fluid_identifier`, `fluid_tank_*`, `fluid_barrel_empty`,
   `solar_mirror`, `upgrade_template`, `plate_gold`, `plate_bismuth`, `machine_solar_boiler`).
9. **No new tags or items.** `forge:dyes`, `forge:glass_panes`, `forge:ingots/gold` are Forge
   defaults; the remaining tags already shipped with the port. Billets use the direct item
   (`hbm:billet_u238`) because the port has no `forge:billets/*` tags, matching the existing
   cobalt armor recipes that use `hbm:billet_cobalt` directly.

## Tests

New file `port-1.20.1/src/main/java/com/hbm/port/recipe/RecipeAudit2GameTests.java` (4 tests):

1. `portedCraftingRecipesMatchTheOriginal` - every new crafting JSON loads, is a crafting recipe,
   returns the exact result/count and has only resolvable ingredients.
2. `portedCraftingRecipesCraftInThreeByThreeGrid` - each pattern is placed in a real 3x3
   `TransientCraftingContainer`, `matches`/`assemble` succeed and `RecipeManager.getRecipeFor`
   selects a recipe with the same result.
3. `portedAssemblyRecipesMatchTheOriginal` - the two assembly JSONs load with the original duration,
   power, pool/group and input counts, accept exactly their ingredients and reject dirt.
4. `portedAnvilRecipeMatchesTheOriginal` - the bismuth plate construction entry exists with tier 4,
   CONSTRUCTION overlay, chance 1.0 and the three original ingredients.

Existing tests updated:

- `RecipePortGameTests.skippedMachineRecipesStayAbsent`: fluid duct count 2 -> 3.
- `AnvilRecipePortGameTests`: `TOTAL_CONSTRUCTION` 32 -> 34, plus gold plate and bismuth plate in
  `SINGLE_OUTPUT`.
- `AssemblyDataGameTests`: recipe count 8 -> 10, pool count 8 -> 10, skipped probe
  `plate_gold` -> `machine_pumpjack`.
- `AssemblyGameTests`: recipe count 8 -> 10, menu recipe index 3 -> 4 (twice), backwards cycle
  expectation `plate_aluminium` -> `plate_bismuth`.

`MaterialGameTests.java` was not touched.
