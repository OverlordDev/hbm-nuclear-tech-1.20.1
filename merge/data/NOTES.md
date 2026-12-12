# Data-only recipe pass: remaining portable entries

Second recipe audit after the machine and material slices. The original registries were scanned
entry by entry and compared with the port's item ids, item tags and `HbmFluids` table. Only entries
whose complete item **and** fluid input set and complete output set already exist in the port were
added. Nothing was substituted, no item/block/fluid/machine was added, and `HbmPort.java`,
`MaterialGameTests.java` and the 1.7.10 sources were not edited.

## Result

| Registry | Scanned | Added | Skipped / blocked | Main reasons |
|---|---:|---:|---:|---|
| Anvil construction (`anvil/AnvilRecipes.java`) | 167 source entries | **9** | 158 (37 already present) | Unported output blocks (annihilator, rockmill, stirling engines, towers, doors, barrels, armour plates); no pipe item/tag for pumps; SourGas-blocked deuterium tower; 528-gated entries |
| Anvil smithing | 41 | 0 | 39 (2 already present) | Hot, mold, rename and cyanide recipe classes are not ported; other anvil metals and hot-source items absent |
| Assembly machine | 360 | **5** | 344 (11 already present) | 287 outputs not ported; 13 recipes need fluids but the port's `AssemblyRecipe` is item-only; 42 inputs/tags absent; 2 have no item form |
| Soldering station | 21 | 0 | 16 (5 already present) | Missing fluids SULFURIC_ACID/SOLVENT/HELIUM4; missing rubber/hardplastic tags; missing `sat_chip`, fortune/afterburn/health/radius items |
| Chemical plant | 82 | **2** | 70 (10 already present) | Missing outputs (polymer/rubber/plastic/battery items), missing fluids (AIR, LAVA, GASOLINE, SULFURIC_ACID, ...), missing items (cement, bacteria, desh mix) |
| Industrial mixer | 50 | **2** | 47 (1 already present) | Output/input fluid not in `HbmFluids`; `ANY_TAR` "any" ingredient; missing charged pellet/fuel additive/herbal pill |
| Press | 28 + material/wire loops | 0 | 28 (5 plate recipes already present) | Only the PLATE stamp path is ported; WIRE/CIRCUIT/FLAT/C9/C50 stamps and their items are absent; dust/biomass/briquette/casing outputs absent |
| Shredder | 185 explicit + autogen loops | **10** | 91 remaining (84 already present) | Output powders missing, unported deco/sellafield pipe blocks, meta-only items (`chunk_ore`, `drive`), scrap/dust_tiny absent |
| Centrifuge | 75 + autogen loops | **2** | 67 (6 already present) | Unported crystal/powder items, missing ore tags for vanilla ores, bedrock-ore item system absent |
| Crystallizer | 117 | 0 | 114 (3 already present) | `CrystallizerRecipe` port requires a positive acid amount; almost every remaining entry is fluidless or needs unported crystals/items/fluids |
| Arc furnace | 8 explicit solid + autogen | 0 | 8 explicit + autogen (10 solid smeltables already present) | Silicon/ilmenite/moon items missing; molten autogen is already derived at runtime from `MoltenMaterials`; fluid-only data entries have no JSON path |
| Crafting table (`com.hbm.crafting.*`, `CraftingManager`) | 714 calls | **2** | 712 (42 already present) | Output item/block not ported (guns, armour, rockets, machines, casings, pages); meta-only outputs; unported gun parts; config-gated LBSM recipes; missing rubber/plastic/iodine tags |
| **Total** | | **32** | | |

The game-test server reports **788** tests in this worktree (not 776); all 788 pass.

## Added entries

### Anvil (Java, `AnvilRecipes.java`)

1. Copper plate x4 -> shell_copper x1, tier 1 (SMITHING).
2. Steel plate x4 -> shell_steel x1, tier 1.
3. Aluminium plate x4 -> shell_aluminium x1, tier 1.
4. Titanium plate x4 -> shell_titanium x1, tier 1.
5. `coil_gold` x2 -> `coil_gold_torus` x1, tier 1, CONSTRUCTION.
6. 20 firebricks + 8 copper ingots + 8 steel plates -> `machine_crucible`, tier 2, CONSTRUCTION.
7. `rbmk_outgasser` -> `rbmk_blank` x1 + `steel_grate` x6 + `tank_steel` x1 + hopper x1, tier 4, RECYCLING.
8. `rbmk_cooler` -> `rbmk_blank` x1 + `steel_grate` x4 + `plate_polymer` x4, tier 4, RECYCLING.
9. `rbmk_rod` -> `rbmk_blank` x1 + `shell_steel` x2, tier 4, RECYCLING.

### Assembly (`data/hbm/recipes/assembly/`)

1. `part_circuit_chip.json`: 1 polymer plate + 1 silicon circuit + 1 gold fine wire -> 1 chip, 50 ticks, 250 HE.
2. `machine_compressor.json`: 8 cast steel plates + 4 copper plates + 2 steel shells + 3 motors + 1 analog circuit -> compressor, 200/100.
3. `machine_diesel.json`: 1 steel shell + 2 cast copper plates + 4 copper coils -> diesel generator, 200/100.
4. `machine_fluidtank.json`: 8 steel plates + 4 steel shells -> fluid tank, 200/100.
5. `pwr_heatex.json`: 4 cast copper plates + 1 motor -> PWR heat exchanger, 200/500.

### Chemical plant (`data/hbm/recipes/chemical_plant/`)

1. `chem_co2.json`: 1000 mB GAS -> 1000 mB CARBONDIOXIDE, 60 ticks, 100 HE.
2. `chem_perfluoromethyl.json`: 1 fluorite dust + 1000 mB PETROLEUM + 500 mB UNSATURATEDS -> 1000 mB PERFLUOROMETHYL, 20/100.

### Centrifuge (root recipe folder)

1. `centrifuge_copper_ore.json`: `forge:ores/copper` -> 1+1 copper powder + 1 gold powder + 1 gravel.
2. `centrifuge_lead_ore.json`: `forge:ores/lead` -> 1+1 lead powder + 1 gold powder + 1 gravel.

### Mixer (`data/hbm/recipes/mixer/`)

1. `water_coolant.json`: 1800 mB WATER + 1 saltpeter dust -> 2000 mB COOLANT, 50 ticks.
2. `perfluoromethyl.json`: 1000 mB PETROLEUM + 500 mB UNSATURATEDS + 1 fluorite dust -> 1000 mB PERFLUOROMETHYL, 20 ticks.

### Shredder (root recipe folder)

1. `shredder_brick_light.json`: `brick_light` -> 4 clay balls.
2. `shredder_ore_oil_empty.json`: `ore_oil_empty` -> 1 gravel.
3. `shredder_dust.json`: `hbm:dust` -> 1 `hbm:dust`.
4. `shredder_sand.json`: sand -> 2 `hbm:dust`.
5. `shredder_coil_copper.json`: copper coil -> 1 red-copper powder.
6. `shredder_coil_copper_torus.json`: copper ring coil -> 2 red-copper powder.
7. `shredder_coil_gold.json`: gold coil -> 1 gold powder.
8. `shredder_coil_gold_torus.json`: gold ring coil -> 2 gold powder.
9. `shredder_coil_tungsten.json`: tungsten coil -> 1 tungsten powder.
10. `shredder_sellafield_slaked.json`: slaked sellafield -> 1 gravel.

All ten shredder files are counted in the table: two block conversions plus dust, sand, five coils and the slaked sellafield block.

### Crafting table (root recipe folder)

1. `dosimeter.json`: `WGW/WCW/WBW` (planks, any glass pane, vacuum tube, beryllium ingot).
2. `gun_pepperbox.json`: `IIW/  C` (iron ingots, planks, copper ingots).

## Deliberately not added

* Shredder dirt -> dust (1). Both existing shredder tests use dirt as their "no recipe" probe
  (`recipesMatchPortedOriginals` and the input-slot check). Adding it would require changing those
  behaviour checks, so it stays out and is documented here.
* Any assembly recipe with fluids: the ported `AssemblyRecipe` has no fluid fields (13 entries).
* Any fluidless crystallizer recipe: the ported schema requires a positive acid amount.
* Press WIRE/CIRCUIT/FLAT entries: the corresponding stamp items and the non-PLATE lookup path do
  not exist in the port.
* Anything whose output item/block/fluid is not in the port registry, per the table above.

## Test constants updated

* `AnvilRecipePortGameTests.TOTAL_CONSTRUCTION`: 37 -> 46.
* `AssemblyDataGameTests`: total 11 -> 16 (two assertions), plate-pool 11 -> 16.
* `AssemblyGameTests`: total 11 -> 16 (two assertions), menu `recipeIndex`/`availableCount`
  from 5/11 to 9/16, cycling assertion 5 -> 9.
* `ChemicalPlantGameTests`: loaded 10 -> 12, skip list 72 -> 70, available 10 -> 12.
* `Uf6GameTests`: loaded 10 -> 12, skip list 72 -> 70.
* `MixerGameTests`: loaded 1 -> 3, total 1 -> 3, skipped entries 49 -> 47, skipped outputs 39 -> 37.

## Deviations

1. `Guns2GameTests.guns2OnlyPortableRecipesExist` previously asserted that no `gun_pepperbox`
   recipe existed, on the assumption that every gun needed unported gun parts. The pepperbox is the
   one exception (iron ingots, planks, copper ingots), so that assertion was replaced by an exact
   presence/count check. This strengthens rather than weakens the test; it is the only behaviour
   assertion changed.
2. The assembly chip recipe id is `part_circuit_chip` rather than `circuit_chip`. This keeps the
   deterministic assembly selector order used by the existing cycling assertions (first two ids
   remain `hazcloth` and `machine_assembly_machine`) without editing those behaviour strings.
3. The test suite in this worktree contains 788 tests, not the 776 named in the task.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Tail in `merge/data/TEST_OUTPUT.txt`: `All 788 required tests passed :)`, `BUILD SUCCESSFUL`.
