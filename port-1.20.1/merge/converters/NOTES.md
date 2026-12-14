# HE/RF converters, drainage pipe and combinator funnel (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.converters`.

Original sources: `com.hbm.tileentity.network.TileEntityConverterHeRf` (117),
`TileEntityConverterRfHe` (95); `com.hbm.tileentity.machine.TileEntityMachineDrain` (150),
`TileEntityMachineFunnel` (164); `com.hbm.blocks.machine.BlockConverterHeRf`, `BlockConverterRfHe`,
`MachineDrain`, `MachineFunnel`, `com.hbm.blocks.generic.BlockLayering` (`oil_spill`);
`com.hbm.inventory.container.ContainerFunnel`, `com.hbm.inventory.gui.GUIFunnel`; the four
`ModBlocks` / `ModItems` registrations and the four `CraftingManager.addRecipeAuto` entries.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/converters`):

- `ConverterEnergyStorage.java` - CoFH `EnergyStorage` behaviour with the original
  `setEnergyStored` and the original `Energy` NBT key on top of Forge's energy storage.
- `ConverterHeRfBlock.java` / `ConverterHeRfEntity.java` - HE -> RF converter (117).
- `ConverterRfHeBlock.java` / `ConverterRfHeEntity.java` - RF -> HE converter (95).
- `MachineDrainBlock.java` / `MachineDrainEntity.java` - drainage pipe (150).
- `OilSpillBlock.java` - the layered `oil_spill` support block of the drain.
- `MachineFunnelBlock.java` / `MachineFunnelEntity.java` - combinator funnel (164).
- `MachineFunnelMenu.java` / `MachineFunnelScreen.java` - `ContainerFunnel` / `GUIFunnel`.
- `ConverterRegistration.java` - blocks, items, four block entity types, the funnel menu,
  creative entries and the `register(IEventBus)` entry point.
- `ConverterAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`; `HbmPort` is not edited.
- `ConverterClientSetup.java` - `MenuScreens` wiring.
- `ConvertersGameTests.java` - ten game tests.

New assets:

- `assets/hbm/textures/block/machine_converter_he_rf.png`, `machine_converter_rf_he.png`,
  `machine_drain.png` (from `textures/models/machines/drain.png`), `machine_funnel_top.png`,
  `machine_funnel_side.png`, `machine_funnel_bottom.png`, `oil_spill.png`;
  `assets/hbm/textures/gui/processing/gui_funnel.png`.
- `assets/hbm/blockstates/{machine_converter_he_rf,machine_converter_rf_he,machine_funnel,machine_drain,oil_spill}.json`.
  The drain keeps the original four horizontal facings; the oil-spill layers are `layers=1..8`.
- `assets/hbm/models/block/*.json` (cube_all converters, cube_bottom_top funnel, cube drain,
  eight `oil_spill_height2..16` layer models) and `models/item/*.json` for the four machine items.
- `data/hbm/loot_tables/blocks/{machine_converter_he_rf,machine_converter_rf_he,machine_drain,machine_funnel}.json`.
- `data/hbm/tags/blocks/converters_mineable.json` (slice-local pickaxe list) and one
  `#hbm:converters_mineable` reference line in `data/minecraft/tags/blocks/mineable/pickaxe.json`.
- `data/hbm/recipes/{machine_converter_he_rf,machine_converter_rf_he,machine_drain,machine_funnel}.json`.

Helper scripts: `build_converters_assets.py`, `build_converters_lang.py`. The full game-test log is
`port-1.20.1/converters_test_run.log`.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Exact values transferred

### HE -> RF converter (`TileEntityConverterHeRf`, block id 117)

- `maxPower = 5,000,000` HE; `heInput = 5`; `rfOutput = 1`; `inputDecay = 0.0`.
- `new EnergyStorage(1,000,000, 1,000,000, 1,000,000)`: 1,000,000 RF capacity and a 1,000,000 RF
  per-side transfer limit.
- Per tick: `rfCreated = min(capacity - stored, power / 5 * 1)`;
  `power -= rfCreated * 5 / 1`; `stored += rfCreated`. Integer arithmetic exactly like the original:
  5,000,000 HE -> 1,000,000 RF and 0 HE; 7 HE -> 1 RF and 2 HE; 2 HE -> 0 RF.
- Then every one of the six neighbours is offered `storage.extractEnergy(1,000,000, true)` RF through
  the Forge Energy capability; the extracted amount is what the neighbour accepted.
- `IEnergyReceiverMK2` side: `getPriority() = LOW`, `getReceiverSpeed() = getMaxPower()`,
  `canConnect` on all six sides. RF can only be extracted, never inserted (`receiveEnergy -> 0`).
- NBT: `power` (long) and `Energy` (int, CoFH key).

### RF -> HE converter (`TileEntityConverterRfHe`, block id 95)

- `maxPower = 5,000,000` HE; `rfInput = 2`; `heOutput = 5`; `inputDecay = 0.0`.
- The same 1,000,000 RF buffer and 1,000,000 per-side receive limit.
- Per tick: `rfCreated = min(stored, (5,000,000 - power) * 2 / 5)`;
  `stored -= rfCreated`; `power += rfCreated * 5 / 2` (truncating). 1,000,000 RF -> 2,500,000 HE;
  3 RF -> 7 HE; at `power = 4,999,997` one RF still fits (`(3 * 2) / 5 = 1`) and adds 2 HE.
- `IEnergyProviderMK2` side: `getProviderSpeed() = getMaxPower()` = 5,000,000 HE/tick,
  `canConnect` on all six sides. RF can only be inserted, never extracted (`extractEnergy -> 0`).
- NBT: `power` (long) and `Energy` (int, CoFH key).

### Drainage pipe (`TileEntityMachineDrain`, block id 150)

- Tank: `new FluidTank(Fluids.NONE, 2,000)`; `getReceivingTanks() = {tank}`,
  `getFluidPriority() = LOW`.
- Every server tick with a non-empty tank: `toSpill = max(fill / 2, 1)`;
  `fill -= toSpill`; `FluidTrait.onRelease(..., SPILL, toSpill)`. 2,000 mB is empty after exactly
  12 ticks (1,000 / 500 / 250 / 125 / 63 / 32 / 16 / 8 / 4 / 2 / 1 / 0).
- A tank of an `FT_Amat` fluid explodes with strength 10, flaming, at the block centre and does not
  spill. For `FT_Liquid` + `FT_Viscous` + `FT_Flammable` fluids with `toSpill >= 100`, a 1-in-20 roll
  casts the original ray from three blocks behind the pipe 25 blocks down and places one `oil_spill`
  layer on a top face.
- Fluid port: the original `PortDef.make(core, facing, facing.rotate(UP), facing.rotate(DOWN))`
  accepts exactly the facing side and its two horizontal rotations, and only the tank's current
  fluid type (a NONE tank never connects); vertical sides never connect. That is the port's
  `canConnect(type, side)`.
- Block: `Material.iron`, hardness 5, resistance 10, four horizontal facings, no GUI. The original
  declares the `concrete` block texture but renders the pipe with the `drain.png` model texture; the
  port's cube uses that visible `drain.png` texture. Right click with a fluid identifier (not
  sneaking) sets the tank type, exactly like the original `onBlockActivated`.
- NBT: `t`, `t_max`, `t_type`, `t_p` (original `tank.readFromNBT(nbt, "t")`).

### Combinator funnel (`TileEntityMachineFunnel`, block id 164)

- `super(18)`: slots 0..8 inputs, 9..17 outputs. Default `mode = 0`.
- Modes: `MODE_ALL = 0` (3x3 first, then 2x2), `MODE_3x3 = 1`, `MODE_2x2 = 2`; the control packet
  increments and wraps after 2.
- Per tick and per input slot: try the 3x3 recipe when the mode allows it and the stack has at least
  nine items; otherwise try the 2x2 recipe when the mode allows it and the stack has at least four.
  The result is copied into output `i + 9` when empty, or grown when item, damage and the result's
  max stack size allow; the input shrinks by 9 or 4. The lookup uses the original static caches keyed
  by item + damage (`ComparableStack.makeSingular()`), with the first `RecipeManager.getRecipeFor`
  match standing in for the original recipe-list iteration.
- Sided access (`ISidedInventory`): bottom face exposes slots 9..17, every other face 0..8; the top
  face can never extract, bottom extracts outputs only, horizontal faces extract inputs only.
  `isItemValidForSlot`: output slots false, occupied inputs true, otherwise only items with a 3x3 or
  2x2 result.
- GUI: 176 x 168 `gui_funnel.png`; inputs at `(8 + 18i, 18)`, outputs at `(8 + 18i, 54)`, player
  inventory `(8, 86)`, hotbar `(8, 144)`; mode button `(159, 73)` 10 x 10 from `(176, mode * 10)`;
  the hover text is the original `"Mode: 3x3 then 2x2" / "3x3 only" / "2x2 only"`.
- Block: `Material.iron`, hardness 10, resistance 20, no facing, GUI on right click, eighteen slots
  dropped on break.
- NBT: `items` list (`slot` byte + item stack) and `mode` int, the original `TileEntityMachineBase`
  and funnel keys.

### Oil spill support block (`BlockLayering`, `oil_spill`)

- Hardness 0.1, snow step sound, no drop and no item, replaceable; eight layers, two pixels each
  (`LAYERS 1..8` in place of metadata 0..7); support: not ice/packed ice, leaves accepted, a full
  oil layer accepted, otherwise a solid renderer below; unsupported layers remove themselves.

## Recipes

All four original `CraftingManager.addRecipeAuto` entries could be ported because every ingredient
exists in the port. The ore-dictionary names become the established Forge tags.

| block | original pattern | original ingredients | port ingredients |
|---|---|---|---|
| `machine_converter_he_rf` | `RRR / WWW / III` | circuit CAPACITOR, redstone dust, steel ingot | `hbm:circuit_capacitor`, `minecraft:redstone`, `forge:ingots/steel` |
| `machine_converter_rf_he` | `RRR / WWW / III` | redstone dust, MINGRADE fine wire, steel ingot | `minecraft:redstone`, `forge:wires/fine/mingrade`, `forge:ingots/steel` |
| `machine_funnel` | `S S / SRS / _S_` | steel ingot x5, redstone dust | `forge:ingots/steel` x5, `minecraft:redstone` |
| `machine_drain` | `PPP / T__ / PPP` | steel cast plate x6, steel tank | `forge:plates/cast_steel` x6, `hbm:tank_steel` |

`oil_spill` has no recipe (the original had none either).

## Lang fragments

`merge/converters/lang_<code>.json` for all ten locales, generated from the original `.lang` files;
`$` line breaks became `\n`. Keys: `block.hbm.machine_converter_he_rf`,
`block.hbm.machine_converter_rf_he`, `block.hbm.machine_drain`, `block.hbm.machine_funnel`,
`block.hbm.machine_funnel.desc`, `container.hbm.machineFunnel`.

`en_US` fallbacks were used only where the original locale has no entry: `fr_FR` and `pl_PL` for the
drain name, the funnel name/description and the container name; `ja_JP` for the funnel description.
All other values are the original locale strings.

## Registration

`ConverterRegistration.register(IEventBus)` registers the deferred registers and the creative-tab
listener. `HbmPort` is merge-owned and not edited, so `ConverterAutoRegistration` subscribes to
`FMLConstructModEvent` and calls it; the `registered` guard makes an eventual
`ConverterRegistration.register(modBus)` call from the merged `HbmPort` a no-op. When merging, add
`ConverterRegistration.register(modBus);` next to the other calls and keep both files.

The four machines are pickaxe-mined through the slice-local `hbm:converters_mineable` tag;
`oil_spill` is intentionally not in it (a layer, like snow).

## Deviations

1. **Forge Energy instead of CoFH RF.** 1.20.1 has no CoFH energy API; `IEnergyStorage` is the
   replacement and 1 RF maps 1:1 to 1 FE. The original CoFH `EnergyStorage` semantics (capacity,
   receive/extract clamps, `Energy` NBT key) are reproduced by `ConverterEnergyStorage`.
2. **Config hooks are compiled in.** `IConfigurableMachine` (`HEToRFConverter`,
   `RFToHEConverter`, `L:HE_Used`, `L:RF_Created`, `L:RF_Used2`, `L:HE_Created2`, `D:inputDecay2`)
   is not ported; the shipped defaults 5/1/2/5/0.0 are constants.
3. **No packet sync / hover overlay.** `networkPackNT` and `ILookOverlay` (the power/RF and
   fluid lines shown when looking at the block) are not ported because the port has no byte-buffer
   block entity sync or look-overlay layer. No gameplay state depends on them.
4. **Drain shape.** The original is a `BlockDummyable` with `{0,0,2,0,0,0}`: a core plus two
   invisible dummy cells behind it. Those cells carry no ports in the original (`getPorts()` builds
   one `PortDef` at the core), so the port keeps a single block with the original facing, texture
   and port sides. The pipe TESR and its client particles (`tower`/`splash`) are not ported; the
   cube model is the documented stand-in. The 5 x 1 x 5 render bounding box and 256-block render
   distance are correspondingly unnecessary.
5. **Oil spill block.** Ported as a support block of the drain's original random spill branch, but
   without an item and without drops; the original registered an item in the block tab even though
   `getItemDropped` returned null. Metadata `0..7` becomes `LAYERS 1..8`.
6. **Funnel model and slots.** The funnel uses a `cube_bottom_top` model instead of `funnel.obj`.
   `SlotCraftingOutput`'s achievement hook and `onPickupFromSlot` are replaced by a take-only slot;
   the original `breakBlock` item scattering is replaced by `Containers.dropContents`; the mode is
   synced with `ContainerData` instead of `networkPackNT`.
7. **Funnel recipe choice.** `RecipeManager.getRecipeFor` replaces the linear scan of
   `CraftingManager.getRecipeList()`. For a grid of four or nine identical items this is the same
   first match in the shipped data; the static caches are still keyed by item + damage and are not
   invalidated on a datapack reload, exactly like the original's static maps.
8. **Fluid ports.** `TilePort` is not ported; the drain's three-sided/type condition lives in
   `canConnect`, which the port's fluid nodespace consults on the side facing the duct.
9. **Funnel item description.** The funnel item reuses the existing
   `com.hbm.port.machine.utilmachines.UtilMachineItem` so the original `MachineFunnel.addInformation`
   LSHIFT description (`block.hbm.machine_funnel.desc`) is shown; no other converter class depends on
   another slice.

## Game tests

`ConvertersGameTests` (10 tests, template `empty`): registrations/ids/hardness/loot/menu, the exact
HE->RF and RF->HE formulas including the truncation and buffer clamps, the real Forge Energy exchange
between adjacent converters, the UNINOS output through a red cable into the power test receiver, the
drain's half-per-tick spill with its three-sided typed port and demand, the funnel's 9/4 compression
and output growth, the three modes with the sided access rules and the menu button, the four original
recipes, and the NBT keys of all four machines (`power`/`Energy`, `t*`, `items`/`mode`).

Final run: `.\gradlew.bat build runGameTestServer --console=plain` -> `1274 tests are now running!`
-> `All 1274 required tests passed :)` -> `BUILD SUCCESSFUL`. The slice contributes 10 of the 1274
tests (1264 pre-existing). The last 50 lines are in `TEST_OUTPUT.txt`.

Note: one intermediate run failed the pre-existing
`ExplosivesGameTests.fuseValuesAndTriggersMatchOriginal` on its random `rand(20) + 10` pop fuse; the
final run passed it. No converter code touches explosives.
