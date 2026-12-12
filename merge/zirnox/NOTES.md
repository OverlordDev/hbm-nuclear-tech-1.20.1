# ZIRNOX reactor port (`machine_zirnox`)

Port of `com.hbm.tileentity.machine.TileEntityReactorZirnox`,
`com.hbm.blocks.machine.ReactorZirnox`, `ContainerReactorZirnox` and `GUIReactorZirnox`
from the 1.7.10 tree, built on the already-ported ZIRNOX rod family
(`com.hbm.port.material.zirnox`). Everything is in
`C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-zirnox`.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/`):

- `api/fluid/HbmFluids.java` (modified): appended `CARBONDIOXIDE` (id 26) and
  `SUPERHOTSTEAM` (id 27) with the original colours, temperatures and traits.
- `machine/zirnox/ZirnoxLayout.java`: dimensions, offset, 83-cell volume, the five
  `getAllPorts` cells and placement checks.
- `machine/zirnox/ZirnoxBlock.java`: core block, placement/dismantling, redstone scan.
- `machine/zirnox/ZirnoxPartBlock.java`: invisible shell, core offsets, port flag.
- `machine/zirnox/ZirnoxPortEntity.java`: `IFluidProxy` at the five port cells.
- `machine/zirnox/ZirnoxEntity.java`: tanks, 28 slots, burn/heat/steam/pressure,
  redstone, controls, meltdown, NBT, fluid/container interfaces.
- `machine/zirnox/ZirnoxMenu.java`: `ContainerReactorZirnox` slots, `ContainerData`,
  control/vent buttons, quick move.
- `machine/zirnox/ZirnoxScreen.java`: `GUIReactorZirnox` layout.
- `machine/zirnox/ZirnoxClient.java`: screen registration.
- `machine/zirnox/ZirnoxRegistration.java`: blocks, item, block entities, menu,
  `register(IEventBus)` entry point.
- `machine/zirnox/ZirnoxModEvents.java`: `FMLConstructModEvent` self-registration, so
  `HbmPort.java` is not edited.
- `machine/zirnox/ZirnoxGameTests.java`: nine game tests.

Resources (`port-1.20.1/src/main/resources/`):

- `assets/hbm/blockstates/machine_zirnox.json`, `machine_zirnox_part.json`
- `assets/hbm/models/block/machine_zirnox.json`, `models/item/machine_zirnox.json`
- `assets/hbm/textures/gui/reactors/gui_zirnox.png` (copied from the original mod)
- `data/hbm/loot_tables/blocks/machine_zirnox.json`
- `data/hbm/structures/zirnox_layout.nbt` (12 x 6 x 12 all-air template, the same
  footprint convention as `turbine_layout`)
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (modified: core and part added)

Merge fragments:

- `merge/zirnox/lang_<locale>.json` for `de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`,
  `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`. Keys: `block.hbm.machine_zirnox`,
  `container.hbm.reactorZirnox`, `hbmfluid.carbondioxide`, `hbmfluid.superhotsteam`
  and the four original `desc.gui.zirnox.*` tooltip keys. Values are the original
  locale entries; locales without an entry use the en_US value (`fr_FR` has none,
  `de_DE` only has the block/fluid entries).
- `merge/zirnox/TEST_OUTPUT.txt`: tail of the final combined run.

## Transferred values

Multiblock and block:

- `getDimensions()` `{1, 0, 2, 2, 2, 2}`, `getOffset()` 2.
- `getAllDimensions()` extras `{4,-2,1,1,1,1}`, `{4,-2,0,0,2,-2}`,
  `{4,-2,0,0,-2,2}`: 5 x 5 base, 3 x 3 tower at y+2..y+4, one three-high arm at each
  lateral side. 83 unique blocks.
- `getAllPorts()` five cells: lateral faces at y+1 and y+3 on both sides, plus the
  tower top at y+4. `TileEntityReactorZirnox.getPorts()` in the original returns only
  the four lateral cells, so the top cell is a proxy but `canConnect(..., UP)` is
  false.
- Hardness 5.0, resistance 100.0, `block_steel` texture, iron material, pickaxe +
  loot table.

Tanks and slots:

- `new FluidTank(Fluids.SUPERHOTSTEAM, 8000)`, `new FluidTank(Fluids.CARBONDIOXIDE,
  16000)`, `new FluidTank(Fluids.WATER, 32000)`.
- `super(28)`: **24** rod slots (0-23), filled CO2 container in slot 24, emptied
  container out slot 25. The task text says "12 fuel slots"; the 1.7.10 source has 24,
  and the GUI confirms 24 rod slots (7 alternating rows). The port keeps 24.
- `maxHeat = 100000`, `maxPressure = 100000`.

Fuel behaviour:

- Neighbour table copied index for index from `getNeighbouringSlots`.
- A fuel rod iterates `neighbourCount + 1` times per tick: each iteration adds the
  rod's `heat` and one life point. A breeding rod iterates `neighbourCount` times and
  adds its (zero) heat. Depletion/breeding triggers when `life > maxLife`, and the
  slot becomes the `ZirnoxFuels` output item (natural uranium -> depleted natural
  uranium, TH232 -> fresh thorium fuel rod, LITHIUM -> tritium rod, etc.).
- Rod values come from the already-merged `ZirnoxFuels.ALL` table; e.g. natural
  uranium 250,000 ticks / 30 heat, uranium 200,000 / 50, TH232 20,000 / 0 / breeding,
  thorium 200,000 / 40, lithium 20,000 / 0 / breeding.

Heat, pressure and steam:

- `pressure = CO2 * 2 + (int) (heat * CO2 / CO2max)`.
- While `0 < heat < 100000`: if water > 0, CO2 > 0 and steam has room,
  `cycle = (int) (((heat - 10256) / 100000) * min(CO2 / 14000, 1) * 25 * 7.5)`,
  `water -= cycle`, `steam += cycle`, `output = cycle`, then
  `heat -= (int) (heat * pressure / 1,000,000)`. Otherwise `heat -= 10`.
- CO2 is not consumed by the loop in the original; it is the heat-transfer medium.
  The only CO2 consumption is the vent control (1,000 mB per press).
- Meltdown at `pressure > 100000 || heat > 100000`: rods cleared, multiblock removed,
  vanilla explosion power 12 at the core (the `zirnox_destroyed` shell, debris entity,
  waste placement, achievement and radMark are out of scope).

Controls:

- The original has **no control rods or control-rod slider** in this revision. The
  GUI's control is an on/off switch (`isOn`), and redstone forces it on; a falling
  redstone edge switches it off. There is no separate reactivity slider to port.
- Vent button removes 1,000 mB CO2.
- NBT keys: `heat`, `pressure`, `isOn`, `redstonePowered`, tank prefixes `steam`,
  `carbondioxide`, `water` (with the usual `_max`, `_type`, `_p`), and the item list.

GUI:

- 230 x 251 `textures/gui/reactors/gui_zirnox.png`.
- 24 rod slots at the original alternating coordinates, fluid IO at (154, 122) and
  (172, 122), player inventory at (35, 169)/(35, 227).
- Steam/water horizontal bars, CO2 dial, temperature and pressure dials, activity
  overlays over the rod slots, control switch at (157, 26), vent wheel at (189, 103).
- `ContainerData` has 15 entries; heat, pressure and the three fills are split into
  low/high 16-bit words because 1.20 syncs data as shorts.
- Menu title: `container.hbm.reactorZirnox`.

Fluids:

- `CARBONDIOXIDE`: 0x404040, room temperature, GASEOUS,
  `FT_Polluting().release(POISON, POISON_MINOR)` (POISON_MINOR =
  `POISON_PER_SECOND * 0.001`).
- `SUPERHOTSTEAM`: 0xE7B7B7, 450 K, GASEOUS, UNSIPHONABLE. The original later adds
  `FT_Coolable(HOTSTEAM, 1, 10, 18)`; HOTSTEAM is not ported, so this step is omitted
  like the other steps with missing target fluids.

## Deviations / omissions

- No crafting recipe: the original ZIRNOX recipe needs unported ingredients and is
  explicitly out of this slice.
- The TESR (`zirnox.obj`) is not ported; only the core cube is visible, the 82 shell
  cells are invisible parts, like the other ported multiblocks.
- Tilt check, satellite ray-scan reports, redstone-over-radio, OpenComputers and
  EnergyControl hooks, the debris entity, `zirnox_destroyed`, waste blocks,
  achievement/radMark and the custom sound are omitted. Meltdown still removes the
  multiblock and creates the power-12 explosion.
- The GUI dials are drawn as coloured bars/one-pixel needle lines instead of the
  original fluid textures and triangle needles. The original info-panel sprites are
  replaced by coloured squares with the original `desc.gui.zirnox.*` tooltip text.
- Rod slots in the menu reject anything that is not a `ZirnoxRodItem`, matching the
  tile's original `isItemValidForSlot`; the original plain `Slot` would have accepted
  any item through the GUI. Hopper access (`canPlaceItemThroughFace`) allows only
  fuel rods and extracts non-rods, exactly like `getAccessibleSlotsFromSide` /
  `isItemValidForSlot` / `canExtractItem`.
- Adding the two fluids automatically adds their universal tank/lead tank/barrel
  container NBT variants through the existing `FluidContainerRegistry`; no new item
  or block id is registered beyond `machine_zirnox` and `machine_zirnox_part`.
- The top `getAllPorts` cell has a proxy entity for fidelity but refuses UP in
  `canConnect`, because the original `TileEntityReactorZirnox.getPorts()` does not
  include it.
- Only the dedicated-server game test run was performed; the GUI/texture/model were
  not visually inspected in a client.

## Tests

`ZirnoxGameTests` (template `zirnox_layout`) covers:

1. `buildsAndDismantlesMultiblock` — dimensions/offset/extras, 83 cells, five ports
   with proxies, dismantle from a part and from the core.
2. `naturalUraniumBurnsForOriginalLifeAndAddsThirtyHeat` — 250,000 max life, 30 heat
   per tick, 1,000 driven ticks, the combined 30 heat + 18 mB steam / 18,988 heat
   result, still a rod at life == maxLife, depleted at life > maxLife.
3. `steamAndCoolingMatchTheOriginalFormulas` — pressure 52,000, 18 mB steam/water
   from 20,000 heat, 18,960 heat after the pressure cooling, half CO2 gives 10 mB and
   pressure 26,000, the 10,256 threshold (no steam, heat 9,823), full steam tank
   fallback -10 heat with no water use, and unchanged CO2.
4. `co2VentControlSwitchAndRedstoneMatchTheOriginal` — two 1,000 mB vents, on/off
   switch, redstone forcing on and locking the switch, falling edge off, no burn while
   off.
5. `breedingProducesThoriumFuelAndTritium` — TH232 next to one fuel rod, TH232 ->
   fresh thorium fuel at life 20,001, lithium -> tritium.
6. `nbtRoundTripKeepsTanksHeatAndRodLife` — heat/pressure/state/tanks/types/rod life.
7. `sidePortsSubscribeOnceAndTopExtraDoesNotConnect` — a three-duct WATER net on the
   two lateral ports subscribes the core once as receiver and once as provider, a
   1,000 mB WATER test provider next to the duct net is delivered into the reactor
   tank through the ports, and a top duct subscribes nothing.
8. `menuKeepsOriginalSlotsAndButtons` — 62 slots, rod/fluid/player coordinates,
   take-only output, rod slot filtering, control and vent buttons, tank data.
9. `co2ContainerSlotFillsTheTank` — a 1,000 mB CO2 universal tank fills the CO2 tank
   and leaves the empty tank in slot 25.

Final verification (from `port-1.20.1`, `run/world` deleted):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: **522 GAME TESTS COMPLETE**, **All 522 required tests passed :)**,
**BUILD SUCCESSFUL**. That is the 513 pre-existing tests plus the nine ZIRNOX tests;
the ZIRNOX rod tests from the previous slice are part of the 513.
