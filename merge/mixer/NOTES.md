# Industrial Mixer (`machine_mixer`) port notes

Slice root: `port-1.20.1`. Package: `com.hbm.port.machine.mixer`.
Original sources: `com.hbm.tileentity.machine.TileEntityMachineMixer`,
`com.hbm.blocks.machine.MachineMixer`, `com.hbm.inventory.container.ContainerMixer`,
`com.hbm.inventory.gui.GUIMixer`, `com.hbm.inventory.recipes.MixerRecipes`.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/mixer/`):

- `MixerLayout.java` - dimensions `{2,0,0,0,0,0}`, offset 0, the 3-cell column, the six
  `TilePortShapes.mixer` connections, placement space check.
- `MixerBlock.java` - dummyable core, invisible shells, placement/dismantle, menu opening.
- `MixerPartBlock.java` / `MixerPartEntity.java` - the two invisible shells; the top shell is
  the only port cell and carries the `IFluidProxy` / `IEnergyProxy` block entity.
- `MixerEntity.java` - 5 slots, 3 tanks (16,000 / 16,000 / 24,000 mB), 10,000 HE buffer,
  original tick/process/upgrade logic, NBT, ports, fluid and power networks, menu provider.
- `MixerMenu.java` / `MixerScreen.java` - original 176 x 204 layout and gauges.
- `MixerRecipe.java` / `MixerRecipes.java` - `hbm:mixer` recipe type, serializer, lookup and
  the skip list.
- `MixerRegistration.java` - blocks, item, block entities, menu, recipe type/serializer.
- `MixerClient.java` - client screen binding.
- `MixerGameTests.java` - 13 contract tests.

Resources:

- `assets/hbm/blockstates/machine_mixer.json`, `machine_mixer_part.json`
- `assets/hbm/models/block/machine_mixer.json`, `assets/hbm/models/item/machine_mixer.json`
- `assets/hbm/textures/gui/processing/gui_mixer.png` (copied from the original mod resources)
- `data/hbm/loot_tables/blocks/machine_mixer.json`
- `data/hbm/recipes/mixer/fracksol.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json`: appended `hbm:machine_mixer` and
  `hbm:machine_mixer_part`
- `merge/mixer/lang_<code>.json`: `block.hbm.machine_mixer`, `tile.machine_mixer.name`,
  `container.machineMixer`, `container.hbm.machineMixer`, `hbmfluid.fracksol` for all ten
  locales; `it_IT` and `fr_FR` had no original entries and use the en_US fallback. Generated
  from the original `.lang` files as UTF-8 by `merge/mixer/make_lang.py`.

Fluid changes (`com.hbm.port.api.fluid`):

- `HbmFluids.FRACKSOL`, id 17, colour `0x798A6B`, room temperature, `EnumSymbol.ACID` flag,
  traits `FT_Corrosive(15)`, `FT_Poison(false, 0)`, `LIQUID`, `VISCOUS` - the original
  `Fluids.FRACKSOL` constructor and trait table.
- `HbmFluid` gained an `acid` flag (`isAcid()` / `withAcid()`). The original `EnumSymbol` also
  carries pressure/flammability/reactivity bits; no ported consumer exists for those yet.
- No other fluid was added. `SULFURIC_ACID` is deliberately absent: its only mixer recipe needs
  `PEROXIDE` (also absent) and no ported machine produces it, so the acid route of FRACKSOL and
  the NITRIC_ACID recipe stay skipped.

Registration: `MixerRegistration.register(IEventBus)` is the explicit entry point, but
`HbmPort.java` must not be edited by this slice, so the call is attached to the already wired
`ChemicalPlantRegistration.register(...)`. The idempotent guard makes a later direct call from
`HbmPort` a no-op.

## Values transferred

- Block: `ModBlocks.machine_mixer`, Material.iron, hardness 5, resistance 30,
  `block_steel` texture, dimensions `{2,0,0,0,0,0}`, offset 0, pickaxe tag, own loot table.
- Block entity: slots `0` battery, `1` solid input, `2` fluid ID, `3/4` upgrades; tanks
  `16000/16000/24000`; `maxPower = 10_000`; base `consumption = 50`.
- Process: `canProcess` conforms `tanks[0]/[1]` to the selected recipe, checks their fills,
  then power, output space and the solid input, and sets `processTime = recipe.processTime`.
  Active tick: `progress++`, `power -= consumption`, `processTime -= processTime*speed/4`,
  `processTime /= overdrive+1`, clamp to 1, complete at `progress >= processTime`.
  Consumption: `50 + speed*150`, then `x -= x*power*0.25`, then `x *= overdrive*3+1`.
  Upgrade caps from `getValidUpgrades`: SPEED 3, POWER 3, OVERDRIVE 6.
- Ports: `TilePortShapes.mixer`, order east, west, south, north, down (core) and up (top
  shell). Only the top shell is a proxy cell, matching `makeExtra` on the port list.
- GUI: 176 x 204, power bar (12,18,16,52), progress bar (71,31,52,44), input gauges
  (52/61,18,7,52), output gauge (126,18,16,52), selector (71,17,12,12), title
  `container.hbm.machineMixer`, inventory labels at 122/180.
- NBT: `power`, `progress`, `processTime`, `recipe`, items via `ContainerHelper`, tanks under
  the original prefixes `"0"`, `"1"`, `"2"` (`<prefix>`, `_max`, `_type`, `_p`).

## Recipes

Ported: **1 entry**, `data/hbm/recipes/mixer/fracksol.json`:

- `hbm:mixer/fracksol`: `WATER 1000 mB + PETROLEUM 100 mB + dustSulfur x1 -> FRACKSOL 1000 mB`,
  duration 20 ticks, no per-tick power field (machine draws 50 HE/t).

Skipped: **49 entries** across **39 output fluids**. Missing ids per entry:

| # | Entry | Missing ids |
|---|-------|-------------|
| 1 | COOLANT | COOLANT, KNO dust exists |
| 2 | CRYOGEL | COOLANT, `powder_ice` |
| 3 | NITAN | KEROSENE, MERCURY, `powder_nitan_mix`, NITAN |
| 4 | FRACKSOL (SULFURIC_ACID route) | SULFURIC_ACID |
| 5 | ENDERJUICE | XPJUICE, ENDERJUICE |
| 6 | SALIENT | SEEDSLURRY, BLOOD, SALIENT |
| 7 | COLLOID | `ModItems.dust` (`hbm:dust`), COLLOID |
| 8 | PHOSGENE | UNSATURATEDS, CHLORINE, PHOSGENE |
| 9 | MUSTARDGAS | REFORMGAS, CHLORINE, MUSTARDGAS |
| 10 | IONGEL | `pellet_charged`, IONGEL |
| 11 | EGG | RADIOSOLVENT, EGG |
| 12 | FISHOIL | FISHOIL |
| 13 | SUNFLOWEROIL | SUNFLOWEROIL |
| 14 | FULLERENE | RADIOSOLVENT, soot `powder_ash`, FULLERENE |
| 15-18 | SOLVENT x4 | SOLVENT, NAPHTHA_CRACK/NAPHTHA_DS/NAPHTHA_COKER, AROMATICS |
| 19 | SULFURIC_ACID | PEROXIDE, SULFURIC_ACID |
| 20 | NITRIC_ACID | SULFURIC_ACID |
| 21 | RADIOSOLVENT | REFORMGAS, CHLORINE, RADIOSOLVENT |
| 22 | SCHRABIDIC | SAS3, PEROXIDE, `pellet_charged`, SCHRABIDIC |
| 23 | PETROIL | RECLAIMED, LUBRICANT, PETROIL |
| 24-26 | LUBRICANT x3 | LUBRICANT, HEATINGOIL/UNSATURATEDS/FISHOIL/SUNFLOWEROIL, ETHANOL |
| 27-28 | BIOFUEL x2 | BIOFUEL, FISHOIL/SUNFLOWEROIL, WOODOIL |
| 29-30 | NITROGLYCERIN x2 | NITROGLYCERIN, FISHOIL |
| 31 | THORIUM_SALT | CHLORINE, THORIUM_SALT |
| 32 | SYNGAS | COALOIL, SYNGAS |
| 33-34 | OXYHYDROGEN x2 | OXYHYDROGEN, AIR |
| 35-37 | PETROIL_LEADED / GASOLINE_LEADED / COALGAS_LEADED | the output fluids, `fuel_additive` |
| 38-40 | DIESEL_REFORM / DIESEL_CRACK_REFORM / KEROSENE_REFORM | the outputs, REFORMATE, DIESEL_CRACK, KEROSENE |
| 41-42 | CHLOROCALCITE_SOLUTION / CHLOROCALCITE_MIX | the outputs, CHLOROCALCITE dust |
| 43 | PHEROMONE_M | PHEROMONE, BLOOD, `pill_herbal` |
| 44 | BAUXITE_SOLUTION | LYE, `stone_resource` |
| 45 | LYE | wood ash subtype, LYE |
| 46-47 | ALUMINA x2 | ALUMINA, SODIUM_ALUMINATE |
| 48 | PERFLUOROMETHYL | PERFLUOROMETHYL, UNSATURATEDS |
| 49 | BITUMEN | BITUMEN, `ANY_TAR` group |

The exact lists live in `MixerRecipes.SKIPPED_ENTRIES` (49) and
`MixerRecipes.SKIPPED_OUTPUTS` (39) and are asserted by `skippedRecipesAreAbsent`.

## Deviations

- `Library.chargeTEFromItems` is not ported (no `IBatteryItem` API), so slot 0 is a plain inert
  battery slot, exactly like the chemical plant and assembly machine ports. Power must come from
  the power network or test code.
- `TilePort` / `setupAllPorts` / `updatePortPIFIFO` are replaced by the passive proxy model used
  by the other ported multiblocks: the core implements the fluid/power interfaces directly and
  the top shell forwards nodespace lookups to it. A duct touching the core's five core-level
  faces subscribes the machine; a duct touching the top cell resolves through `MixerPartEntity`.
- `networkPackNT` is replaced by `ContainerData`; the client animation (`rotation`,
  `prevRotation`), `getRenderBoundingBox`, the upgrade info provider, `IFluidCopiable`,
  `IControlReceiver` (replaced by `clickMenuButton` -> `MixerEntity.cycleRecipe`) and the
  `IUpgradeInfoProvider` tooltip panel are not ported because those systems/items do not exist
  in this slice or are client-only renderers.
- `UpgradeManagerNT.checkSlots` is replaced by reading the two upgrade slots directly and
  capping SPEED/POWER/OVERDRIVE at 3/3/6. The original mutex flags only apply to the LM_* types,
  which the mixer does not accept, so this is equivalent.
- The fluid ID slot uses `ItemFluidIdentifier.getPrimary(...)`. Like the original
  `FluidTank.setType`, an identifier whose primary is NONE retypes the output tank to NONE and
  voids it.
- `recipeIndex` is kept within `[0, count)` by `cycleRecipe`; the original increments without a
  bound and reduces with `%` in `canProcess`. No observable difference.
- `MixerRecipes` sorts by recipe id instead of relying on the recipe manager's map order, to
  keep the array index deterministic; with one entry this matches the original array.
- The block keeps a `FACING` state because the other ported machines do, but the 1 x 3 x 1
  geometry and the port set are rotation-invariant, so it affects nothing.
- The `empty` game test template is only 3 x 3 x 3; relative `(0,0,0)` is the structure block
  itself, so the tests use the actual volume corner `(0,1,0)` as the core and the two free
  cells `(1,1,0)` / `(2,1,0)` for duct+barrel or cable+provider.

## Tests

13 new tests in `MixerGameTests`:

1. `blocksKeepOriginalPropertiesAndLoot` - hardness 5, resistance 30, pickaxe tag, loot table,
   description key, self drop.
2. `buildsAndDismantlesMultiblock` - dimensions/offset, 3 cells, six literal ports, placement
   via the BlockItem, shell states, single proxy cell, obstruction refusal, dismantle from a
   shell and from the core, rebuild.
3. `portedRecipeKeepsOriginalValues` - id, output, duration, both fluids, sulfur dust, recipe
   type `hbm:mixer`.
4. `fracksolRecipeCompletesWithOriginalEnergy` - 19 ticks / progress 19, completion on tick 20,
   exact 1000 mB FRACKSOL, exact 1000 HE, inputs consumed, consumption 50.
5. `insufficientPowerStopsProcessing` - 49 HE idle, 50 HE starts, power loss resets progress.
6. `insufficientInputStopsProcessing` - 999 mB water, 99 mB petroleum, missing sulfur.
7. `fullOutputStopsProcessing` - 23,001 mB blocks, 23,000 completes to 24,000.
8. `savesAndLoadsOriginalKeys` - `power/progress/processTime/recipe`, tank prefixes `0..2`,
   items and tanks round-trip.
9. `portsConnectThroughFluidNodespace` - top proxy resolves to the core, FRACKSOL flows out of
   the east port into a barrel.
10. `portsAcceptPowerFromCables` - 10,000 HE flows in through the east port.
11. `fracksolTraitsMatchTheOriginal` - id 17, colour, temperature, ACID flag, exact four traits
   and their values.
12. `skippedRecipesAreAbsent` - 1 loaded recipe, 49/39 skip-list sizes, no skipped output has a
    recipe, skipped ids absent, skipped fluids still unported.
13. `menuKeepsOriginalSlotsAndValues` - 41 slots at the original coordinates, power/progress/
    tank data, title key, quick-move into upgrades/solid input, dirt rejected.

Verification from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
[02:37:11] [Server thread/INFO] [minecraft/GameTestServer]: All 444 required tests passed :)
BUILD SUCCESSFUL in 1m
```

The full log tail is in `merge/mixer/TEST_OUTPUT.txt` (444 = the 431 pre-existing tests plus
these 13).
