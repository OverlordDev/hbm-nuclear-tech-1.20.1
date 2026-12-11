# Oil refinery port (`machine_refinery`) — notes

Source: `com.hbm.blocks.machine.MachineRefinery`, `com.hbm.tileentity.machine.oil.TileEntityMachineRefinery`,
`com.hbm.inventory.container.ContainerMachineRefinery`, `com.hbm.inventory.gui.GUIMachineRefinery`,
`com.hbm.inventory.recipes.RefineryRecipes`, `com.hbm.inventory.fluid.Fluids` (HOTOIL/HEAVYOIL/
NAPHTHA/LIGHTOIL/PETROLEUM entries, lines 272–285 and the `setupCustom` pass at 642–648).

Port package: `com.hbm.port.machine.oil` (Java 17, Forge 47.4.29, MC 1.20.1).

## Files

New:

- `RefineryRegistration.java` — blocks, items, block entities, menu, `hbm:refinery` recipe
  serializer/type, creative tab entry, `register(IEventBus)`.
- `RefineryBlock.java` — core block (`machine_refinery`), placement offset, part filling,
  dismantling.
- `RefineryPartBlock.java` — invisible 80-cell shell, 4 port cells carry a block entity.
- `RefineryPartEntity.java` — `IFluidProxy` + `IEnergyProxy` corner proxies.
- `RefineryLayout.java` — `{8, 0, 1, 1, 1, 1}`, offset 1, 81 cells, the eight
  `TilePortShapes.refinery` port definitions on four corner cells.
- `RefineryEntity.java` — tanks, energy, tick/`refine()`, NBT, ports, inventory, menu provider.
- `RefineryMenu.java` — `ContainerMachineRefinery` slots (13 + 36), `ContainerData` sync.
- `RefineryScreen.java` — `GUIMachineRefinery` layout (182 x 240, `gui_refinery.png`).
- `RefineryRecipe.java` / `RefineryRecipes.java` — `hbm:refinery` recipe and fluid-key lookup.
- `RefineryGameTests.java` — 13 game tests.

Resources:

- `assets/hbm/blockstates/machine_refinery.json`, `machine_refinery_part.json`
- `assets/hbm/models/block/machine_refinery.json`, `assets/hbm/models/item/machine_refinery.json`
- `assets/hbm/textures/block/machine_refinery.png` (copied from the original)
- `assets/hbm/textures/gui/processing/gui_refinery.png` (copied from the original, 256 x 256)
- `data/hbm/loot_tables/blocks/machine_refinery.json`
- `data/hbm/recipes/refinery/hotoil_to_fractions.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` — added `hbm:machine_refinery` and
  `hbm:machine_refinery_part`

Modified (five small, documented edits):

- `api/fluid/HbmFluids.java` — five new fluid types, their traits, OIL→HOTOIL heating step and
  HOTOIL→OIL cooling step.
- `api/fluid/trait/FluidTraitGameTests.java` — two assertions that encoded the temporary
  "HOTOIL is not ported" limitation now assert the real original OIL heating step (see below).
- `machine/oil/OilClientSetup.java` — registers `RefineryScreen` for the menu.
- `machine/oil/OilRegistration.java` — chains `RefineryRegistration.register(modBus)` so
  `HbmPort.java` stays untouched (the task forbids editing it).
- `data/minecraft/tags/blocks/mineable/pickaxe.json` — the two tag entries.

`HbmPort.java`, `MaterialGameTests.java`, the original sources and the existing lang JSONs are
untouched.

## Values transferred

### Fluids (`HbmFluids`, ids appended after DIESEL, never renumbered)

| id | fluid | colour | temp | traits |
|----|-------|--------|------|--------|
| 9 | HOTOIL | `0x300900` | 350 | LIQUID, VISCOUS, P_OIL, FT_Coolable(OIL, 1, 1, 10, HEATEXCHANGER 1.0) |
| 10 | HEAVYOIL | `0x141312` | 20 | FT_Flammable(50 000), FT_Combustible(LOW, 25 000), LIQUID, VISCOUS, P_OIL |
| 11 | NAPHTHA | `0x595744` | 20 | FT_Flammable(125 000), FT_Combustible(MEDIUM, 200 000), LIQUID, VISCOUS, P_FUEL |
| 12 | LIGHTOIL | `0x8C7451` | 20 | FT_Flammable(200 000), FT_Combustible(MEDIUM, 500 000), LIQUID, P_FUEL |
| 13 | PETROLEUM | `0x7CB7C9` | 20 | FT_Flammable(25 000), GASEOUS, P_GAS |

`P_OIL`/`P_FUEL`/`P_GAS` are the existing shared trait singletons (`SOOT` 0.004/0.001/0.0002 per
tick, `POISON` 0.00005 per tick), so the pollution values are the original ones.

`LIGHT OIL` keeps `LIQUID` **without** `VISCOUS` and `PETROLEUM` keeps `GASEOUS` — that is the
original table, not an omission.

The original `.addContainers(new CD_Canister(...))` colours are container-item data; the port's
fluid container layer derives its own sprites from the fluid id, so those calls have no equivalent
and were not invented.

OIL's `FT_Heatable` step `10 TU / 1 mB -> HOTOIL / 1 mB` (original `Fluids.setupCustom`, line 642)
is now enabled, because its target exists and without it the refinery cannot be fed in survival.
HOTOIL's reverse heat-exchanger step (line 647) is enabled for the same reason. Two assertions in
`FluidTraitGameTests` were written against the *old* state ("OIL reports a heating step although
HOTOIL is not ported", "OIL is boilable although HOTOIL is not ported"); they now assert the
original step values, and one extra boiler assertion flipped. No test method was added, removed or
disabled there.

### Block

- `MachineRefinery`: `Material.iron`, hardness **5**, resistance **20**, texture
  `hbm:machine_refinery`, dimensions `{8, 0, 1, 1, 1, 1}`, offset **1**.
- 3 x 9 x 3 = **81** cells: core at the bottom centre, 8 blocks of tower above, 3 x 3 footprint.
  All dummy cells are invisible (`RenderShape.INVISIBLE`), the core renders the cube.
- Ports: `TilePortShapes.refinery(x, y, z)` — the four corners of the base layer, each with its two
  outward directions, 8 definitions. The original `getAllPorts` table is rotated by the facing, but
  the corner set is invariant under those rotations and `getPorts()` never used the facing, so the
  port cells/directions are the same for every facing. Only those four cells have a proxy block
  entity (`TileEntityProxyCombo(false, true, true).fluid().power().inventory()`).
- Loot: `machine_refinery` drops itself (loot table `hbm:blocks/machine_refinery`); the part has no
  loot table. Both are in `mineable/pickaxe` and `requiresCorrectToolForDrops()`.

### Block entity

- `power` long, `maxPower` **1 000**; `sulfur` int, `maxSulfur` **10**; `isOn` synced flag.
- Tanks: HOTOIL **64 000**, HEAVYOIL/NAPHTHA/LIGHTOIL/PETROLEUM **24 000** each (indices 0..4).
- `super(13)` slots, original indices:
  0 battery, 1/2 input canister in/out, 3/4 heavy in/out, 5/6 naphtha in/out, 7/8 light in/out,
  9/10 petroleum in/out, 11 sulfur out, 12 fluid ID.
- Tick order is the original: `tanks[0].setType(12, slots)` (fluid identifier), `loadTank(1, 2)`,
  `refine()`, then `unloadTank` for 3/4, 5/6, 7/8, 9/10.
- `refine()`: look the recipe up by the **input tank type**; no recipe → all four output tanks are
  retyped `NONE` (which voids them); otherwise the four output types are forced to the recipe
  fractions every tick. Then `power < 5` or `input < 100 mB` returns, then a full output tank
  returns (checked as `fill + amount > max`), else one operation: `-100 mB` input, `+50/+25/+15/+10`
  mB output, `sulfur++`, at 10 insert one solid item into slot 11 (`sulfur -= 10`), `power -= 5`.
  One operation per tick, no progress timer — the original has none and its GUI has no progress bar.
- Fluid ports: receiving `{tanks[0]}`, sending `{tanks[1..4]}`; `canConnect` refuses only the
  bottom side (`dir != UNKNOWN && dir != DOWN`). Provider/receiver speeds use the interface default
  1 000 000 000 because the original only lowered them to 0 when exploded.
- Inventory access: `getSlotsForFace` is `{11}`, `canPlaceItem`/`canPlaceItemThroughFace` are
  `false`, `canTakeItemThroughFace(11)` is `true` (`slot_access`, `isItemValidForSlot`,
  `canInsertItem`, `canExtractItem`). Plain containers in the GUI still accept manual input, like
  1.7.10 `Slot` (which ignores `isItemValidForSlot`).
- NBT: `power`, `input`, `heavy`, `naphtha`, `light`, `petroleum` (each with the `HbmFluidTank`
  `_max`/`_type`/`_p` suffixes), `sulfur`, plus the 13 items. `isLoaded` clearing on chunk unload and
  removal mirrors the other oil machines.

### Recipe

`hbm:refinery` (Forge recipe type + serializer), JSON in `data/hbm/recipes/refinery/`:

- `input`: `{ "fluid": "HOTOIL" }` — the original consumes exactly 100 mB and cannot be configured
  ("Inputs always assume 100mB, input ammount cannot be changed").
- `outputs`: exactly four `{ "fluid", "amount" }` fractions.
- `solid`: optional item (the original sulfur stack).

Ported: **1** recipe — HOTOIL → HEAVYOIL 50 / NAPHTHA 25 / LIGHTOIL 15 / PETROLEUM 10, solid
sulfur. 1 000 mB therefore yields 500 / 250 / 150 / 100 mB over ten operations and 50 HE.

Skipped: **3** recipes — `HOTCRACKOIL`, `HOTOIL_DS`, `HOTCRACKOIL_DS`. Their inputs and outputs
(`NAPHTHA_CRACK`, `LIGHTOIL_CRACK`, `AROMATICS`, `UNSATURATEDS`, `NAPHTHA_DS`, `LIGHTOIL_DS` and the
`oil_tar` CRACK/PARAFFIN subtypes) are not ported fluids/items, so porting them would invent
recipe data with no producible fluids. They are listed here for the next stage.

## Deviations

1. **Input fluid is HOTOIL, not OIL.** The original recipe key and tank 0 are HOTOIL
   (`RefineryRecipes.registerDefaults` puts `Fluids.HOTOIL`); plain OIL has no refinery recipe. The
   requirement text said "OIL 1000 mB → 500/250/150/100", which is the same *chain* one heater step
   earlier. To keep the machine reachable, OIL's original boiler step to HOTOIL was enabled (see
   above); a dedicated game test also asserts that plain OIL is *not* refined.
2. **Battery slot is inert.** The port has no `IBatteryItem` API, so `Library.chargeTEFromItems` is
   not called (same as the pumpjack, liquefactor and solidifier). Power comes from the network.
3. **Ports are passive proxies.** `TilePort`/`setupAllPorts`/`updatePortPIFIFO` are replaced by the
   four corner part entities that the nodespaces resolve to the core. `canConnect` is still applied,
   so the bottom side refuses connections like the original.
4. **GUI sync uses `ContainerData`** instead of `networkPackNT`; power and the five fills are split
   into low/high 16-bit words because 1.20 syncs menu data as shorts. Tank *types* are synced by id,
   `isOn` by a boolean, `sulfur` not at all (the original never synced it either).
5. **Overpressure/fire/repair not ported.** `IOverpressurable`, `IRepairable`, `IFluidCopiable`, the
   `exploded`/`onFire` NBT keys, the `hasExploded` gate around the tick, the fire particle/pollution
   branch and the water-extinguish explosion have no port system to hook into. Consequently the
   `getProviderSpeed`/`getReceiverSpeed` overrides that returned 0 when exploded are not needed.
6. **Pollution emissions not ported.** `PollutionHandler.incrementPollution(SOOT, 5/70 per second)`
   and `checkTilt(CONFIG)` have no 1.20 counterpart in this stage.
7. **Audio omitted** (`hbm:block.boiler` loop, `AudioWrapper`) — the port has no audio wrapper yet.
8. **No item capability.** `WorldlyContainer` is implemented so the original slot-access rules are
   present, but the oil machines do not register an `IItemHandler` capability yet, so hoppers/other
   mods cannot reach slot 11. This matches the pumpjack/liquefactor/solidifier in this slice.
9. **Screen rendering.** Background texture, pipe sprites, gauge rectangles, title position and the
   player-inventory label are the original ones; the gauges are filled with the tank fluid colour
   instead of the fluid atlas, like the other ported screens. There is no progress bar (the original
   has none). Pipes are tinted from the four output tank types (equivalent to the original's recipe
   lookup) and untinted while the input tank is empty.
10. **Model.** The original has no TESR; the port uses a `cube_all` model with
    `hbm:block/machine_refinery` and a 4-variant blockstate for the facing property.

## Wiring

`HbmPort` is not edited. `OilRegistration.register(modBus)` already runs from `HbmPort`, and it now
calls `RefineryRegistration.register(modBus)`; both are idempotent, so a later direct call from
`HbmPort` is harmless.

## Tests

13 new game tests (`RefineryGameTests`), 376 total:

1. `blocksKeepOriginalPropertiesAndLoot`
2. `fractionsKeepOriginalValues`
3. `buildsAndDismantlesMultiblock`
4. `refineryRecipeKeepsOriginalFractions`
5. `hotOilRefinesIntoFractions`
6. `plainOilDoesNotRefine`
7. `insufficientPowerStopsRefining`
8. `insufficientInputStopsRefining`
9. `fullOutputStopsRefining`
10. `savesAndLoadsOriginalKeys`
11. `portsConnectThroughFluidNodespace`
12. `portsAcceptPowerFromCables`
13. `menuKeepsOriginalSlotsAndValues`

They drive `RefineryEntity.tick()` directly, so the one-operation-per-tick behaviour, the exact
50/25/15/10 fractions, the 5 HE cost, the sulfur every ten operations and every stop condition are
deterministic.

Command (from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 376 required tests passed :)` and `BUILD SUCCESSFUL`; the tail is in
`TEST_OUTPUT.txt`.
