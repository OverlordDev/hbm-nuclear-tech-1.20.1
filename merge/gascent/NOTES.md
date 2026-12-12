# Gas Centrifuge port (`machine_gascent`)

Port of `com.hbm.tileentity.machine.TileEntityMachineGasCent`,
`com.hbm.inventory.recipes.GasCentrifugeRecipes`, `com.hbm.blocks.machine.MachineGasCent`,
`com.hbm.inventory.container.ContainerMachineGasCent` and
`com.hbm.inventory.gui.GUIMachineGasCent` from the 1.7.10 tree, built on the already-ported
UF6/PUF6 fluids, `HbmFluidTank`, the typed UNINOS fluid network and the UNINOS power network.
Everything is in `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-gascent`.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/gascent/`):

- `GasCentrifugeRecipes.java`: the original `PseudoFluidType` table, `fluidConversions` and the
  original NEI display table.
- `PseudoFluidTank.java`: the original inner pseudo tank (fill/max/type, unclamped fill, the
  `<prefix>`/`<prefix>_max`/`<prefix>_type` NBT triple).
- `GasCentLayout.java`: dimensions `{3,0,0,0,0,0}`, offset 0, the 4-cell column, the six port
  directions at the core and the four `getAllPorts` highlight cells.
- `GasCentBlock.java`: core block, placement/dismantling, GUI opening.
- `GasCentPartBlock.java`: invisible column parts (DY 1..3) with the original tower bounding box.
- `GasCentPartEntity.java`: `IFluidProxy` + `IEnergyProxy`, the 1.20 form of
  `TileEntityProxyCombo(false, true, true)`.
- `GasCentEntity.java`: tanks, seven slots, power, progress, enrichment, conversion, ten-tick
  cascade, LEUF6 terminal conversion, NBT, network sync, fluid/power participation.
- `GasCentMenu.java`: `ContainerMachineGasCent` slots, `ContainerData`, quick move.
- `GasCentScreen.java`: `GUIMachineGasCent` layout, gauges and tooltips.
- `GasCentRegistration.java`: block, part, item, `upgrade_gc_speed`, block entities, menu,
  `register(IEventBus)`.
- `GasCentModEvents.java`: `FMLConstructModEvent` self-registration, so `HbmPort.java` is not
  edited.
- `GasCentGameTests.java`: eight game tests.

Resources (`port-1.20.1/src/main/resources/`):

- `assets/hbm/blockstates/machine_gascent.json`, `machine_gascent_part.json`
- `assets/hbm/models/block/machine_gascent.json` (`block_steel`), `machine_gascent_part.json`
- `assets/hbm/models/item/machine_gascent.json`, `upgrade_gc_speed.json`
- `assets/hbm/textures/gui/processing/gui_centrifuge_gas.png` (copied from the original mod)
- `assets/hbm/textures/item/upgrade_gc_speed.png` (copied from the original mod)
- `data/hbm/loot_tables/blocks/machine_gascent.json`
- `data/hbm/structures/gascent_layout.nbt` (9 x 7 x 9 all-air template)
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (modified: `hbm:machine_gascent` appended)

Merge fragments (`merge/gascent/`):

- `lang_de_de.json`, `lang_en_us.json`, `lang_fr_fr.json`, `lang_it_it.json`, `lang_ja_jp.json`,
  `lang_pl_pl.json`, `lang_pt_br.json`, `lang_ru_ru.json`, `lang_uk_ua.json`,
  `lang_zh_cn.json`. Keys: `block.hbm.machine_gascent`, `container.hbm.machineGasCent`, the eight
  `hbmpseudofluid.*` names, the two `desc.gui.gasCent.*` panels and
  `item.hbm.upgrade_gc_speed`. Values are the original locale entries; `fr_FR` has none of them and
  `de_DE` only the block, container and item entries, so those keys use the en_US values.
- `TEST_OUTPUT.txt`: tail of the final combined run (570 tests, BUILD SUCCESSFUL).
- `NOTES.md`: this file.

## Transferred values

Machine (`TileEntityMachineGasCent`):

- `maxPower = 100,000`, `processingSpeed = 150`; with `upgrade_gc_speed` the speed is
  `processingSpeed - 70 = 80`.
- Power per processing tick: 200, or 300 with the upgrade. A tick is charged after `progress++`;
  if the subtraction underflows, power becomes 0, progress becomes 0 and the batch is lost, exactly
  like the original. `isProgressing` stays true for that tick.
- `tank`: `FluidTank(Fluids.UF6, 2000)` -> `HbmFluidTank(HbmFluids.UF6, 2000)`, pressure 0.
- `inputTank`: `PseudoFluidTank(PseudoFluidType.NUF6, 8000)`.
- `outputTank`: `PseudoFluidTank(PseudoFluidType.LEUF6, 8000)`.
- Slots `super(7)`: 0-3 output (`canExtractItem i < 4`, `slots_io = {0,1,2,3}`), 4 battery,
  5 fluid identifier, 6 upgrade.
- `updateEntity` order: battery charge (inert), `setTankType(5)`, `attemptConversion` when the
  input type is a value of `fluidConversions`, the `canEnrich`/`enrich` block, then the ten-tick
  cascade block.
- `canEnrich`: `power > 0`, `inputTank.fill >= consumed`, `outputTank.fill + produced <= max`,
  high-speed types need the upgrade, non-null non-empty output array and an output-fit check over
  slots 0-3.
- `enrich`: `progress = 0`, `inputTank.fill -= consumed`, `outputTank.fill += produced`, item
  outputs inserted into slots 0-3 (existing matching stacks first, then empty slots).
- `attemptConversion`: moves `min(input space, tank fill)` from the UF6 tank into the pseudo input,
  only while the input type is one of the `fluidConversions` values (`NUF6` or `PF6` in this
  port).
- `attemptTransfer` (original): the tile on the side opposite the facing direction must be another
  gas centrifuge with the same `tank.getTankType()`; if its input type differs from this output
  type and this output type is not `NONE`, its input is retyped to this output type and its output
  to that type's `outputFluid` (both voided by the type change); then the output fill is poured in
  up to its input space. Returns true whenever the two tank types match, even when nothing moved.
- LEUF6 terminal step: when no cascade happened, the input is `LEUF6`, the output tank holds at
  least 600 mB and the two converted stacks fit, 600 mB are removed and six `nugget_uranium_fuel`
  plus one `fluorite` are inserted.
- `setTankType(5)`: a fluid identifier whose primary type differs from the current tank type is
  looked up in `fluidConversions`; a hit sets the input to that pseudo type, the output to its
  `outputFluid` and the real tank to the fluid. A miss leaves everything unchanged.
- Ports: `getPorts()` is `TilePortShapes.around(core)`, i.e. all six directions at the core; the
  three parts proxy the fluid and power networks, exactly like the original
  `TileEntityProxyCombo(false, true, true)` dummies.
- NBT: `power` long, `progress` short, `tank`/`inputTank`/`outputTank` with the original prefixes.
- `isLoaded`: true while ticking, false after `setRemoved()`/`onChunkUnloaded()`; the networks prune
  it.

Block (`MachineGasCent`):

- `getDimensions()` `{3,0,0,0,0,0}`, `getOffset()` 0: a 1 x 4 x 1 column, core at the clicked
  block, three invisible parts above.
- Hardness 5, resistance 10, `block_steel` texture, no TESR in the original; the core renders as
  the steel cube, the three parts are invisible.
- `getAllPorts()` keeps the original four horizontal highlight cells at relative `(0,0,0)`; the
  original `maxY = 0.999` item-bounce guard has no 1.20 equivalent and is not ported.
- The part bounding box keeps the original `(-0.4375, 1, -0.4375) .. (0.4375, 4, 0.4375)` tower
  footprint.

Pseudo fluids (`GasCentrifugeRecipes.PseudoFluidType`, every original constant and value):

| type | consumed | produced | output type | high speed | item outputs (original ids) |
|---|---|---|---|---|---|
| `NONE` | 0 | 0 | – | no | `null` |
| `HEUF6` | 300 | 0 | `NONE` | yes | 2 x `nugget_u238`, 1 x `nugget_u235`, 1 x `fluorite` |
| `MEUF6` | 200 | 100 | `HEUF6` | no | 1 x `nugget_u238` |
| `LEUF6` | 300 | 200 | `MEUF6` | no | 1 x `nugget_u238`, 1 x `fluorite` |
| `NUF6` | 400 | 300 | `LEUF6` | no | 1 x `nugget_u238` |
| `PF6` | 300 | 0 | `NONE` | no | 1 x `nugget_pu238`, 2 x `nugget_pu_mix`, 1 x `fluorite` |
| `MUD_HEAVY` | 500 | 0 | `NONE` | no | 1 x `powder_iron`, 1 x `dust`, 1 x `nuclear_waste_tiny` |
| `MUD` | 1,000 | 500 | `MUD_HEAVY` | no | 1 x `powder_lead`, 1 x `dust` |

Conversions (`fluidConversions`): `UF6 -> NUF6`, `PUF6 -> PF6`. The original also maps
`WATZ -> MUD`; `WATZ` is not ported, so that entry is omitted while `MUD`/`MUD_HEAVY` keep their
values.

Timing: one batch takes 150 ticks and 30,000 HE (200/tick), or 80 ticks and 24,000 HE with the
upgrade. The UF6 tank holds 2,000 mB, the pseudo tanks 8,000 mB each.

The original NEI display table (`gasCent`) is ported as
`GasCentrifugeRecipes.displayRecipes()`: 1,200 UF6 -> 11 x U238 + 1 x U235 + 4 x fluorite
(high-speed, 4 centrifuges), 1,200 UF6 -> 6 x U238 + 6 x uranium fuel + 4 x fluorite
(2 centrifuges), 900 PUF6 -> 3 x Pu238 + 6 x Pu mix + 3 x fluorite (1 centrifuge). The chain
arithmetic matches these rows: three NUF6 + three LEUF6 batches turn 1,200 UF6 into 600 MEUF6,
which converts to 6 uranium fuel nuggets, and the by-products add up to the displayed 6 U238 and
4 fluorite; the four-stage high-speed chain adds up to 11 U238, 1 U235 and 4 fluorite.

GUI (`ContainerMachineGasCent` / `GUIMachineGasCent`):

- 206 x 204 `textures/gui/processing/gui_centrifuge_gas.png`.
- Output 2 x 2 at (71, 53), (89, 53), (71, 71), (89, 71), take-only.
- Battery (182, 71), fluid identifier (91, 15), upgrade (69, 15).
- Player rows (8, 122), hotbar (8, 180).
- Power bar (182, 17) 16 x 52, progress bar (70, 35) 36 x 13, input pseudo columns at x 16/32 and
  output columns at x 138/154, each 6 x 52, tinted with the UF6 tank's colour.
- Tooltip boxes: input (15, 15) 24 x 55, output (137, 15) 25 x 55, power (182, 17) 16 x 52, the two
  left info panels at (-12, 16) and (-12, 32) with `desc.gui.gasCent.enrichment` and
  `desc.gui.gasCent.output`, split on `$`.
- Global title key `container.hbm.machineGasCent` (the original used
  `container.gasCentrifuge`; the merge key is the one requested by the task).

## Deviations

- The battery slot is present but inert: `IBatteryItem`, `battery_creative` and
  `Library.chargeTEFromItems` are not ported. Automation cannot insert anything, matching the
  original `isItemValidForSlot = false`; extraction is limited to slots 0-3.
- The original cascade gate is `worldObj.getTotalWorldTime() % 10 == 0`. The port uses a ten-tick
  counter because game tests drive `tick()` directly and the level clock does not advance inside a
  test. The cadence (one attempt per ten machine ticks), direction, type rules and payload are
  unchanged.
- `WATZ` is not a ported fluid, so `WATZ -> MUD` is absent and the fourth NEI display row is
  omitted. `MUD`/`MUD_HEAVY` themselves are complete.
- `powder_iron` is not ported; `MUD_HEAVY.getOutput()` therefore resolves to `dust` and
  `nuclear_waste_tiny` only. `getOutputDefinitions()` still returns the original three ids.
- `upgrade_gc_speed` is registered as a plain `Item` with `stacksTo(1)` and checked by identity,
  like the original `item == ModItems.upgrade_gc_speed`. `ItemMachineUpgrade`'s tooltip and
  upgrade-info provider are not ported, and the item is not used by any other ported machine.
- The original `isItemValidForSlot` is the base `false`; to keep the GUI usable, the identifier and
  upgrade slots accept their own items in the menu, and `canPlaceItem` mirrors that. The original
  filled those slots only through its container transfer rules.
- `PseudoFluidTank.setFill` does not clamp, like the original; `setTankType` compares by identity
  instead of `equals` (same result for the singleton types, no NPE), and the `types` map is a
  `LinkedHashMap` for stable ids instead of a `HashMap`.
- `PseudoFluidType` carries an added numeric `id` (declaration order) for the menu sync; the
  original identified types by name only. NBT and network payloads still use the original names.
- The GUI draws the title (the original `GUIMachineGasCent` draws only `container.inventory`) and
  paints the pseudo columns with the real tank colour instead of its texture; the port's
  `HbmFluid` has no texture.
- Audio (`AudioWrapper`/`block.centrifugeOperate`), the EnergyControl `provideExtraInfo` hook,
  achievement firing, `SlotCraftingOutput` achievement hooks and the 1.7.10 `maxY` placement guard
  are out of scope.
- The energy port is a plain `IEnergyReceiver`; the original's `setPower`/`transferPower` semantics
  are unchanged.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Final tail (`merge/gascent/TEST_OUTPUT.txt`):

```
========= 570 GAME TESTS COMPLETE ======================
All 570 required tests passed :)
====================================================
BUILD SUCCESSFUL in 1m 9s
```

The eight new tests are in `GasCentGameTests`: column placement/dismantling and proxies, the
UF6 batch at 150/200 and 80/300, the three stop conditions and the power underflow, the cascade
plus the LEUF6 terminal conversion, NBT, fluid+energy ports through the core and a part, the menu
slots and the complete pseudo-fluid/display table. The remaining 562 tests are the pre-existing
suite and still pass.
