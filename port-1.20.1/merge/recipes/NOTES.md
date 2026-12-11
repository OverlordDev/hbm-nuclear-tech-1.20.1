# Crafting recipe slice - NOTES

Port of the `CraftingManager` recipes for the machines, blocks and parts that already exist in the
1.20.1 port. Source of truth is `src/main/java/com/hbm/main/CraftingManager.java` (1.7.10); everything
was transferred as-is, with the ore dictionary replaced by the port's Forge tags. No recipe was invented,
substituted or rebalanced.

- Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-recipes`
- Project: `port-1.20.1`
- Recipe data: `port-1.20.1/src/main/resources/data/hbm/recipes/`
- Tests: `com.hbm.port.recipe.RecipePortGameTests` (3 game tests)

## Result

- **5 recipe JSON files added** (4 results, the fluid duct has two expressible variants).
- **44 pre-existing recipe files** for ported machines/blocks/parts audited against `CraftingManager`
  (patterns, keys and counts match; the variants that are still missing are listed in the skipped tables).
- **0 new lang keys** - every result already had a name.
- Game tests: `251 GAME TESTS COMPLETE`, `All 251 required tests passed :)` (248 existing + 3 new),
  `BUILD SUCCESSFUL`. Full tail in `TEST_OUTPUT.txt`.

## Tag mapping used

The original `OreDictManager` keys are mapped to the tags the port already ships. Forge 1.20.1 itself
only defines the vanilla-backed tags (`forge:ingots/iron`, `forge:storage_blocks/iron`, ...); every
`forge:plates/*`, `forge:wires/*` and HBM material tag comes from the port's own `data/forge/tags` files.

| 1.7.10 key | 1.20.1 ingredient | Backing item/tag file |
| --- | --- | --- |
| `IRON.ingot()` | `forge:ingots/iron` | Forge default (minecraft:iron_ingot) |
| `IRON.block()` | `forge:storage_blocks/iron` | Forge default (minecraft:iron_block) |
| `PB.ingot()` / `PB.block()` | `forge:ingots/lead` / `forge:storage_blocks/lead` | hbm:ingot_lead / block_lead |
| `STEEL.ingot()` / `STEEL.plate()` | `forge:ingots/steel` / `forge:plates/steel` | hbm:ingot_steel / plate_steel |
| `TI.ingot()` / `TI.plate()` | `forge:ingots/titanium` / `forge:plates/titanium` | hbm:ingot_titanium / plate_titanium |
| `CU.ingot()` / `CU.plate()` | `forge:ingots/copper` / `forge:plates/copper` | hbm:ingot_copper / plate_copper |
| `AL.plate()` | `forge:plates/aluminum` | hbm:plate_aluminium (original spelling is American) |
| `MINGRADE.ingot()` / `MINGRADE.wireFine()` | `forge:ingots/mingrade` / `forge:wires/fine/mingrade` | hbm:ingot_red_copper / wire_fine_red_copper |
| `ModItems.plate_polymer` | `hbm:plate_polymer` (also `forge:plates/polymer`) | hbm:plate_polymer |
| `ModItems.coil_copper` | `hbm:coil_copper` | hbm:coil_copper |
| `ModItems.coil_tungsten` | `hbm:coil_tungsten` | hbm:coil_tungsten |
| `Items.brick` / `Items.netherbrick` | `minecraft:brick` / `minecraft:nether_brick` | vanilla |
| `Blocks.stone` / `Blocks.stonebrick` / `Blocks.furnace` / `Blocks.piston` / `Blocks.obsidian` | `minecraft:stone` / `stone_bricks` / `furnace` / `piston` / `obsidian` | vanilla |
| `"stone"` | `forge:stone` | Forge default (minecraft:stone) |

## Newly ported in this slice

| Result | Count | JSON file | Original recipe (`CraftingManager` line) |
| --- | --- | --- | --- |
| `hbm:machine_wood_burner` | 1 | `machine_wood_burner_from_steel_plate.json` | L253 `PPP / CFC / I I`, P=`STEEL.plate()`, C=`coil_copper`, F=`Blocks.furnace`, I=`IRON.ingot()` |
| `hbm:red_cable` | 16 | `red_cable_from_polymer_plate.json` | L241 `" W " / RRR / " W "`, W=`plate_polymer`, R=`MINGRADE.wireFine()` |
| `hbm:fluid_duct` | 8 | `fluid_duct_from_steel_plate.json` | L565 `SAS / "   " / SAS`, meta 0, S=`STEEL.plate()`, A=`AL.plate()` |
| `hbm:fluid_duct` | 8 | `fluid_duct_from_steel_plate_colored.json` | L567 `ASA / "   " / ASA`, meta 2, S=`STEEL.plate()`, A=`AL.plate()` |
| `hbm:sawblade` | 1 | `sawblade_from_steel_plate.json` | L911 `III / ICI / III`, I=`STEEL.plate()` (8), C=`IRON.ingot()` |

Notes:

- `fluid_duct_neo` has no block metadata in the port; the item `hbm:fluid_duct` is a `BlockItem` that keeps
  the fluid in NBT. The two original variants differ only in the pipe texture (`pipe_neo` vs
  `pipe_colored`), so both patterns return the same untyped duct. Variant 1 (silver pipe) is skipped, see
  below. The original `fluid_duct_neo` -> `fluid_duct` shapeless conversions are not expressible because
  they take a fluid-identifier item with one metadata value per fluid (the port stores the fluid in NBT).
- `sawblade` is the ingredient of the port's anvil construction recipe for the sawmill
  (`AnvilRecipes.registerConstruction`), so this recipe completes that original chain.

## Already present before this slice (verified against `CraftingManager`)

| Result | Count | JSON file | Original |
| --- | --- | --- | --- |
| `hbm:anvil_iron` | 1 | `anvil_iron.json` | L296 `III / " B " / III`, I=`IRON.ingot()`, B=`IRON.block()` |
| `hbm:anvil_lead` | 1 | `anvil_lead.json` | L297 same with `PB.ingot()` / `PB.block()` |
| `hbm:machine_press` | 1 | `machine_press.json` | L290 `IRI / IPI / IBI`, iron ingot, furnace, iron block, piston |
| `hbm:machine_furnace_brick_off` | 1 | `brick_furnace.json` | L301 `III / "I I" / BBB`, `Items.brick`, `Blocks.stone` |
| `hbm:furnace_iron` | 1 | `furnace_iron.json` | L302 `III / IFI / BBB`, iron ingot, furnace, stone bricks |
| `hbm:barrel_steel` | 1 | `barrel_steel.json` | L706 `IPI / "I I" / IPI`, steel plate, steel ingot |
| `hbm:brick_fire` | 1 | `brick_fire.json` | L920 `BB / BB`, `ingot_firebrick` |
| `hbm:ingot_firebrick` | 4 | `firebrick_from_block.json` | L921 shapeless, fire brick block |
| `hbm:steel_beam` | 8 | `steel_beam.json` | L456 `S / S / S`, steel ingot |
| `hbm:steel_grate` | 4 | `steel_grate.json` | L463 `SS / SS`, steel beam |
| `hbm:tank_steel` | 2 | `tank_steel.json` | L172 `STS / "S S" / STS`, steel plate, titanium plate |
| `hbm:blades_steel` | 1 | `blades_steel.json` | L331 `" P " / PIP / " P "`, steel plate, steel ingot |
| `hbm:blades_titanium` | 1 | `blades_titanium.json` | L332 same with titanium |
| `hbm:gear_large` | 1 | `gear_large.json` | L909 meta 0, 8 iron plates + copper ingot - see pre-existing deviation |
| `hbm:gear_large_steel` | 1 | `gear_large_steel.json` | L910 meta 1, 8 steel plates + titanium ingot |
| `hbm:motor` | 2 | `motor_from_steel_plate.json` | L174 steel-plate variant (L173 iron variant skipped) |
| `hbm:coil_copper` | 1 | `coil_copper_from_iron_ingot.json`, `coil_copper_from_steel_ingot.json` | L162-167 loop, both ingot variants |
| `hbm:coil_tungsten` | 1 | `coil_tungsten_from_iron_ingot.json`, `coil_tungsten_from_steel_ingot.json` | L162-167 loop, both ingot variants |
| `hbm:coil_copper_torus` | 2 | `coil_copper_torus_from_steel_plate.json` | L168-171 loop, steel-plate variant (iron skipped) |
| `hbm:stamp_stone_flat` | 1 | `stamp_stone_flat_from_brick.json`, `stamp_stone_flat_from_nether_brick.json` | L347, both brick types |
| `hbm:stamp_iron_flat` | 1 | `stamp_iron_flat_from_brick.json`, `stamp_iron_flat_from_nether_brick.json` | L348 |
| `hbm:stamp_steel_flat` | 1 | `stamp_steel_flat_from_brick.json`, `stamp_steel_flat_from_nether_brick.json` | L349 |
| `hbm:stamp_titanium_flat` | 1 | `stamp_titanium_flat_from_brick.json`, `stamp_titanium_flat_from_nether_brick.json` | L350 |
| `hbm:stamp_obsidian_flat` | 1 | `stamp_obsidian_flat_from_brick.json`, `stamp_obsidian_flat_from_nether_brick.json` | L351 |
| `hbm:circuit_vacuum_tube` | 1 | `circuit_vacuum_tube.json` | L114 tungsten-wire variant (L115 carbon variant skipped) |
| `hbm:circuit_numitron` | 3 | `circuit_numitron.json` | L116 |
| `hbm:circuit_capacitor` | 2 | `circuit_capacitor_from_aluminium.json`, `circuit_capacitor_from_copper.json` | L119/L120 2x variants (L117/L118 nickel variants skipped) |
| `hbm:circuit_pcb` | 1 | `circuit_pcb.json` | L123 copper-plate variant (L124 gold 4x variant skipped: no gold plate) |
| `hbm:plate_polymer` | 16 / 4 / 4 / 4 | `plate_polymer_from_asbestos.json`, `_from_wool.json`, `_from_brick.json`, `_from_nether_brick.json` | L109, L110, L111, L112 |
| `hbm:ingot_copper` etc. | 1 | `ingot_copper_from_wire_fine.json`, `ingot_red_copper_...`, `ingot_aluminium_...`, `ingot_tungsten_...` | L139-142 wire-compression recipes |

## Skipped recipes

### A. Ported results whose `CraftingManager` recipe needs a material that is not in the port

| Result | Original | Missing ingredient | Decision |
| --- | --- | --- | --- |
| `hbm:machine_condenser` | L835 `SIS / ICI / SIS`, S=steel ingot, I=`IRON.plate()`, C=`CU.plateCast()` | `plate_iron`, `plate_cast` | skipped; test asserts no crafting recipe exists |
| `hbm:machine_electric_furnace` | L232 `BBB / WFW / RRR`, B=beryllium ingot, R=`coil_tungsten`, W=`CU.plateCast()`, F=furnace | `plate_cast` (beryllium/coil/furnace exist) | skipped; test asserts no crafting recipe exists |
| `hbm:fluid_duct_neo` meta 1 | L566 `IAI / "   " / IAI`, I=`IRON.plate()`, A=`AL.plate()` | `plate_iron` | skipped (silver-pipe variant) |
| `hbm:upgrade_template` | L307 `WIW / PCP / WIW`, W=`CU.wireFine()`, I=`IRON.plate()`, C=ANALOG circuit, P=polymer plate | `plate_iron` | skipped |
| `hbm:upgrade_template` | L308, I=`ANY_PLASTIC.ingot()`, C=BASIC circuit | no plastic/polymer **ingot** in the port (only `plate_polymer`) | skipped |
| `hbm:motor` (variant) | L173 iron-plate variant | `plate_iron` | skipped; steel variant ported |
| `hbm:coil_copper_torus` (variant) | L169 iron-plate variant | `plate_iron` | skipped; steel variant ported |
| `hbm:gear_large` meta 0 | L909 8x `IRON.plate()` + copper ingot | `plate_iron` | skipped; pre-existing file documented below |
| `hbm:blades_steel` / `hbm:blades_titanium` repair | L335/L336 `PIP`, P=plate, I=blade with `OreDictionary.WILDCARD_VALUE` | 1.20.1 JSON cannot express "any damaged item" | skipped |
| `hbm:stamp_desh_flat` | L352 desh/ferro | DESH, FERRO not ported | skipped |
| `hbm:circuit_vacuum_tube` carbon variant | L115 `CARBON.wireFine()` | no carbon fine wire | skipped |
| `hbm:circuit_capacitor` 1x variants | L117/L118 `NB.nugget()` | nickel not ported | skipped |
| `hbm:circuit_pcb` gold variant | L124 `GOLD.plate()` | no gold plate | skipped |
| `hbm:plate_polymer` plastic/rubber/fiber variants | L106-108 | no plastic ingot, rubber ingot or fiber ingot | skipped |

`CU.plate()` (copper *plate*) exists as `hbm:plate_copper`, but the original machines above use
`CU.plateCast()` (`plateCastCopper`), a separate cast-plate material the port does not have. The two are
not interchangeable, so no substitution was made.

Also skipped because a *building block of the upgrade chain* is absent:

| Result | Missing input |
| --- | --- |
| `hbm:upgrade_nullifier` (L713) | `powder_fire`, `upgrade_template` |
| `hbm:upgrade_smelter` (L714) | `machine_transformer` |
| `hbm:upgrade_shredder` (L715) | `machine_transformer`, `upgrade_smelter` |
| `hbm:upgrade_centrifuge` (L716) | `centrifuge_element`, `upgrade_shredder`, plastic ingot, `machine_transformer` |
| `hbm:upgrade_crystallizer` (L717) | filled peroxide barrel, `upgrade_centrifuge`, `machine_transformer` |
| `hbm:upgrade_screm` (L718) | `crystal_xen` |
| `hbm:upgrade_gc_speed` (L719) | rubber ingot, `coil_gold`, neodymium ingot |
| `hbm:upgrade_stack` (L721) | pneumatic piston part |
| `hbm:upgrade_ejector` (L724) | result not ported |
| `hbm:upgrade_5g` (L932) | result not ported |
| `hbm:fluid_identifier` (L844) | `IRON.plate()` |

The 12 tiered upgrades that *are* in the port (`upgrade_speed_1..3`, `upgrade_effect_*`, `upgrade_power_*`,
`upgrade_overdrive_1..3`) have no `CraftingManager` recipe in 1.7.10. They come from the assembly machine
(`ass.overdrive1..3`), the precision assembly machine (`precass.upgrade_*`) and the soldering station,
which are different recipe systems and are not part of this slice.

### B. Ported machines/blocks that have no `CraftingManager` recipe at all

These are not craftable at a crafting table in 1.7.10 either; they are built on the anvil or by the
assembly machine. No fallback recipe was added.

| Block | Original acquisition | Port status |
| --- | --- | --- |
| `machine_blast_furnace` | anvil construction, `AnvilRecipes` L222 | already ported in `AnvilRecipes` |
| `heater_firebox` | anvil construction, L264 | already ported |
| `heater_oven` | anvil construction, L271 | already ported |
| `machine_ashpit` | anvil construction, L278 | already ported |
| `furnace_steel` | anvil construction, L312 | already ported |
| `machine_sawmill` | anvil construction, L364 | already ported (now its sawblade input is craftable) |
| `anvil_steel` | anvil smithing, `AnvilRecipes` L66 (iron/lead anvil + 10 steel ingots) | already ported |
| `machine_boiler` (heat boiler) | anvil construction, L378 | **not yet in the port's `AnvilRecipes`** - anvil slice gap, outside this crafting-table slice |
| `machine_centrifuge` | assembly machine, `ass.centrifuge` | assembly recipe not ported (assembly type exists) |
| `machine_assembly_machine` | assembly machine, `ass.assembler` | assembly recipe not ported |
| `machine_shredder` | assembly machine, `ass.shredder` | assembly recipe not ported |
| `machine_fluidtank` | assembly machine, `ass.tank` | assembly recipe not ported |
| `machine_industrial_turbine` | assembly machine, `ass.iturbine` | assembly recipe not ported |

Plate stamps (`stamp_*_plate`) are produced from the flat stamps on the anvil (`AnvilRecipes`), not at a
crafting table; that recipe is already ported, so they are not creative-only.

### C. Ported items that still have no crafting recipe

- `hbm:upgrade_template` - both original variants blocked (see A).
- `hbm:blueprints` - the original has no `CraftingManager` recipe.
- `hbm:sawblade` had no recipe before this slice; it now has one and is no longer creative-only.

## Pre-existing deviation (not modified)

`gear_large.json` predates this slice and uses `forge:plates/iron`. The port registers no `plate_iron`
item and Forge 1.20.1 itself defines no `forge:plates/*` tag, so that recipe only becomes craftable if
another mod supplies the tag. It matches the original meta-0 recipe but does not work standalone. It was
left untouched because gear parts are outside this slice; its meta-1 sibling (`gear_large_steel`) is
correct and craftable.

## Tests

`port-1.20.1/src/main/java/com/hbm/port/recipe/RecipePortGameTests.java` - data-driven from the five-row
table above:

1. `recipeFilesLoadWithResolvableIngredients` - every new JSON loads, is a `RecipeType.CRAFTING` recipe,
   has the documented result id and count, and every ingredient resolves to at least one non-air stack.
2. `recipesCraftInThreeByThreeGrid` - builds a real 3x3 `TransientCraftingContainer`, verifies
   `CraftingRecipe.matches`, assembles the documented result/count, and confirms `RecipeManager.getRecipeFor`
   selects a recipe with that result for the grid.
3. `skippedMachineRecipesStayAbsent` - asserts no crafting recipe produces `hbm:machine_condenser` or
   `hbm:machine_electric_furnace` (documented skips), and that exactly two crafting recipes produce
   `hbm:fluid_duct` (the two expressible variants).

Verification command (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 251 required tests passed :)`, `BUILD SUCCESSFUL`. Tail saved in `TEST_OUTPUT.txt`.
