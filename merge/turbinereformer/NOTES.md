# Large steam turbine + catalytic reformer slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.turbinereformer`.

Original sources: `com.hbm.blocks.machine.MachineLargeTurbine`,
`com.hbm.tileentity.machine.TileEntityMachineLargeTurbine`,
`com.hbm.blocks.machine.MachineCatalyticReformer`,
`com.hbm.tileentity.machine.oil.TileEntityMachineCatalyticReformer`,
`com.hbm.inventory.recipes.ReformingRecipes`,
`com.hbm.inventory.container.ContainerMachineLargeTurbine`,
`com.hbm.inventory.container.ContainerMachineCatalyticReformer`,
`com.hbm.inventory.gui.GUIMachineLargeTurbine`,
`com.hbm.inventory.gui.GUIMachineCatalyticReformer`, plus the `ModBlocks.machine_large_turbine` /
`ModBlocks.machine_catalytic_reformer` registrations and the `ModItems.catalytic_converter` item.

## Files

New Java (`port-1.20.1/src/main/java/com/hbm/port/machine/turbinereformer`):

- `LargeTurbineBlock.java` / `LargeTurbinePartBlock.java` / `LargeTurbinePartEntity.java` - core
  block, the 29 invisible shells and the three port proxies.
- `LargeTurbineLayout.java` - dimensions, 5 x 3 x 2 footprint, port table and placement check.
- `LargeTurbineEntity.java` - steam tank pair, 5% buffer decay, the whole-operation conversion,
  the rotor animation arithmetic, NBT and sync.
- `LargeTurbineMenu.java` / `LargeTurbineScreen.java` - the seven original slots and the
  176 x 168 GUI.
- `ReformerBlock.java` / `ReformerPartBlock.java` / `ReformerPartEntity.java` - core block, the 84
  shells and the six port proxies.
- `ReformerLayout.java` - the three-box 85-cell footprint, tile port table, block port table.
- `ReformerEntity.java` - four tanks, eleven slots, the reform operation, NBT.
- `ReformerMenu.java` / `ReformerScreen.java` - the eleven original slots and the 176 x 238 GUI.
- `ReformingRecipe.java` / `ReformingRecipes.java` - `hbm:reforming` recipe type and lookup.
- `TurbineReformerRegistration.java` - blocks, items, block entities, menus, recipe type/serializer,
  creative entries and the `register(IEventBus)` entry point.
- `TurbineReformerAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `TurbineReformerClientSetup.java` - `MenuScreens` wiring.
- `TurbineReformerGameTests.java` - 13 game tests.

New assets:

- `assets/hbm/blockstates/machine_{large_turbine,catalytic_reformer}.json` (facing variants) and
  `*_part.json` (air).
- `assets/hbm/models/block/machine_large_turbine.json` = cube_all `hbm:block/machine_large_turbine`
  (the original `machine_large_turbine` texture, copied from `textures/blocks/`);
  `models/block/machine_catalytic_reformer.json` = cube_all `hbm:block/block_steel` (the original
  `setBlockTextureName(MODID + ":block_steel")`); `models/item` parents.
- `textures/block/machine_large_turbine.png`, `textures/gui/generators/gui_turbine_large.png`,
  `textures/gui/processing/gui_catalytic_reformer.png` copied from the 1.7.10 assets.
- `data/hbm/loot_tables/blocks/machine_{large_turbine,catalytic_reformer}.json`.
- `data/hbm/tags/blocks/turbinereformer_mineable.json` (slice-local pickaxe list) and one reference
  line `#hbm:turbinereformer_mineable` appended to
  `data/minecraft/tags/blocks/mineable/pickaxe.json`, exactly the way the earlier slices do it.
- `data/hbm/recipes/reforming/*.json` - the nine original entries.
- `data/hbm/structures/turbinereformer_layout.nbt` - 17 x 20 x 17 all-air template.

Edited port files (minimal, documented):

- `data/minecraft/tags/blocks/mineable/pickaxe.json` - one `#hbm:turbinereformer_mineable` line.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Exact values transferred

### Large turbine (`TileEntityMachineLargeTurbine`)

- `maxPower = 100,000,000`; `inputTankSize = 512,000` (STEAM); `outputTankSize = 10,240,000`
  (SPENTSTEAM); `efficiency = 1.0`; `super(7)`.
- Slots: 0 fluid identifier, 1 empty canister out, 2 input canister in, 3 emptied input canister,
  4 battery (inert), 5 output canister in, 6 filled output canister.
- Every tick: `power *= 0.95`, then one whole-operation pass of the STEAM `FT_Coolable` step
  (`100 mB -> 1 mB SPENTSTEAM, 200 HE`, TURBINE efficiency 1.0). `inputOps = fill / 100`,
  `outputOps = (outMax - outFill) / 1`, `cap = ceil((fill / 100) / 5F)`,
  `ops = min(inputOps, min(outputOps, cap))`.
- `operational = ops > 0` only inside the coolable branch (the original never clears it); a
  non-coolable input voids the output tank type and fill.
- `info[0..2] = consumed mB, produced mB, generated HE` of the tick.
- Rotor animation (client): `lastRotor = rotor; rotor += fanAcceleration; if (rotor >= 360)
  rotor -= 360, lastRotor -= 360;` then `fanAcceleration += 0.075F + audioDesync` (clamped 0..15)
  while `shouldTurn`, else `-= 0.1F` (clamped 0..15). `audioDesync = Random.nextFloat() * 0.05F`
  from the constructor. `turbineSpeed = fanAcceleration / 15F`.
- NBT: `water` (input tank), `steam` (output tank), `power`, plus the seven items. The original
  names the input tank "water" even on the turbine; the port keeps those keys.

### Catalytic reformer (`TileEntityMachineCatalyticReformer`)

- `maxPower = 1,000,000`; `super(11)`.
- Tanks: NAPHTHA 64,000 in; REFORMATE, PETROLEUM, HYDROGEN 24,000 each.
- Slots: 0 battery (inert), 1 input canister in, 2 out, 3 reformate in, 4 out, 5 gas in, 6 out,
  7 hydrogen in, 8 out, 9 fluid identifier, 10 catalytic converter.
- `reform()`: look up the input type; no recipe -> all three output tanks become `NONE`
  (and are voided). With a recipe the three output tanks are retyped first. The operation runs
  only when `power >= 20,000`, input `>= 100 mB`, slot 10 holds `catalytic_converter`, and all
  three outputs have room (`fill + amount <= max`). It then consumes 100 mB, adds the three
  amounts and subtracts 20,000 HE.
- `canConnect(dir)` and `canConnect(type, dir)`: every side except `DOWN`.
- NBT: `power`, `input`, `o1`, `o2`, `o3`, plus the eleven items.

### Reforming recipes (all nine, all fluids ported)

| id | input (100 mB) | output 1 | output 2 | output 3 |
|---|---|---|---|---|
| `heatingoil` | HEATINGOIL | NAPHTHA 50 | PETROLEUM 15 | HYDROGEN 10 |
| `naphtha` | NAPHTHA | REFORMATE 50 | PETROLEUM 15 | HYDROGEN 10 |
| `naphtha_crack` | NAPHTHA_CRACK | REFORMATE 50 | AROMATICS 10 | HYDROGEN 5 |
| `naphtha_coker` | NAPHTHA_COKER | REFORMATE 50 | REFORMGAS 10 | HYDROGEN 5 |
| `lightoil` | LIGHTOIL | AROMATICS 50 | REFORMGAS 10 | HYDROGEN 15 |
| `lightoil_crack` | LIGHTOIL_CRACK | AROMATICS 50 | REFORMGAS 5 | HYDROGEN 20 |
| `petroleum` | PETROLEUM | UNSATURATEDS 85 | REFORMGAS 10 | HYDROGEN 5 |
| `sourgas` | SOURGAS | SULFURIC_ACID 75 | PETROLEUM 10 | HYDROGEN 15 |
| `cholesterol` | CHOLESTEROL | ESTRADIOL 50 | REFORMGAS 35 | HYDROGEN 15 |

Nothing was skipped: every input and output fluid exists in the port's fluid table with the same
ids and traits the 1.7.10 registry gives them.

### Multiblocks, ports

- Turbine: `{1, 0, 3, 1, 1, 1}`, offset 1, 5 x 3 x 2 = 30 cells. Tile port table
  (`getPorts()`): front cell and both lateral cells of the core layer, all facing outwards.
  Block `makeExtra` table: those three plus the far rear cell. The port gives a block entity to
  the three tile cells and leaves the rear cell a plain shell, because the 1.7.10 tile never
  created a UNINOS node on the rear cell.
- Reformer: `{2, 0, 1, 1, 2, 2}`, offset 1, plus the two `MultiblockHandlerXR` boxes
  `{3, -3, 1, 0, -1, 2}` and `{6, -3, 1, 1, 2, 0}` anchored to the clicked cell: 85 cells.
  Tile port table (`getPorts()`): the four diagonal cells of the front/back faces and the two
  lateral cells of the core layer. Block `getAllPorts` table: two lateral cells plus
  `(0,0,±1)`, `(2,0,1)`, `(-2,0,-1)` - a genuinely different set that only overlaps in the two
  lateral cells. The port uses the tile table for the six proxies, since those were the cells that
  carried the network nodes; `ReformerLayout.blockConnectors` keeps the block table for reference
  and tests.
- Both machines: hardness 5, resistance 10, metal sound, pickaxe tag, loot table; parts are
  invisible, have no loot and no occlusion.

## Game tests

`TurbineReformerGameTests` (13): registration and block values; turbine multiblock 30 cells with
the three port proxies and both port tables; exact STEAM conversion (500 -> 400/1/200 HE and the
full-tank 1024-operation cap); the 5% buffer decay; empty/non-coolable input; HOTSTEAM's
1 -> 10 / 2 HE step; the rotor acceleration/deceleration caps; turbine NBT keys; reformer
multiblock 85 cells with six port proxies; one exact NAPHTHA operation; all nine recipes; the
power/catalyst/space gates; the no-input voiding; reformer NBT keys.

### Verification

`.\gradlew.bat build runGameTestServer --console=plain` with `run/world` deleted first:

```
========= 1266 GAME TESTS COMPLETE ======================
All 1266 required tests passed :)
====================================================
BUILD SUCCESSFUL
```

That is the 1253 pre-existing tests plus the 13 tests of this slice. The tail is saved in
`TEST_OUTPUT.txt`. One note for future runs: the pre-existing
`nuclearmissilespawnsthemissileradiusnuke` test is timing-sensitive (it looks for the MK5
explosion entity two ticks after impact) and failed in two intermediate runs while all 13 slice
tests passed; the final run above is green. No slice code touches the missile or nuke systems.

### Deviations / omissions

- No TESR, no rotor rendering, no audio loop and no audio volume/pitch shaping. The rotor state and
  its exact arithmetic are ported for a future renderer; the GUI does not show RPM because the
  original GUI does not either.
- `Library.chargeItemsFromTE` / `Library.chargeTEFromItems` are omitted because the port has no
  `IBatteryItem` API; the battery slots are inert (same as the refinery).
- `networkPackNT` is replaced by `ContainerData` for the GUI and, on the turbine, a block update
  every 50 ticks so the client animation learns `operational`.
- `TilePort`/`setupAllPorts` are replaced by the passive port proxies and the nodespace neighbour
  scan.
- OpenComputers, `IFluidCopiable`, `IInfoProviderEC`, `IPersistentNBT` (the reformer's dropped-item
  tank persistence and its tank tooltip), `IPersistentInfoProvider`, `getRenderBoundingBox` and
  `getMaxRenderDistanceSquared` are not ported.
- The fluid identifier slot only retypes the tank; it is not moved into the empty-canister output
  slot as the 1.7.10 `FluidTank.setType(in, out, slots)` overload does (same as the refinery).
- The reformer's GUI draws the intended 52 px power gauge; the original draws 54 px into a 52 px
  sprite, overshooting its own texture by two pixels.
- The turbine's original creative tab is `null` (the block is `@Deprecated`); it is exposed in the
  functional-blocks tab here so the machine is reachable.
- `catalytic_converter` already existed as a `MissingItems2Registration` placeholder with the
  original stack size of one; this slice looks it up instead of registering the id twice. Its
  texture and model were already present.
- No crafting recipes for either block: 1.7.10 only had assembly-machine entries, and those need
  unported assembly content. The `catalytic_converter` recipe (`ANY_HARDPLASTIC` + `CO` dust +
  `ANY_BISMOID`) also needs unported materials, so all three stay creative-only.
- Fluid gauges are filled with the tank colour instead of the fluid atlas, the port-wide screen
  convention.
