# Wood-burning generator port (`machine_wood_burner`)

Original: `com.hbm.blocks.machine.MachineWoodBurner`, `com.hbm.tileentity.machine.TileEntityMachineWoodBurner`,
`com.hbm.inventory.container.ContainerMachineWoodBurner`, `com.hbm.inventory.gui.GUIMachineWoodBurner`,
`com.hbm.render.tileentity.RenderWoodBurner`, `ModuleBurnTime`, `wood_burner.obj`.

Port package: `com.hbm.port.machine.woodburner`.

## Files

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/woodburner/`):

| File | Port of |
| --- | --- |
| `WoodBurnerBlock.java` | `MachineWoodBurner` (placement, parts, dismantle, opening the GUI) |
| `WoodBurnerPartBlock.java` | the eight invisible dummies (1.7.10 metadata 0-5 dummies and 6-11 ports) |
| `WoodBurnerPartEntity.java` | `TileEntityProxyCombo().inventory()` dummy proxies |
| `WoodBurnerLayout.java` | `getDimensions()` `{1, 0, 1, 0, 1, 0}`, offset 0, `getAllPorts` |
| `WoodBurnerEntity.java` | `TileEntityMachineWoodBurner`, solid fuel path |
| `WoodBurnerItem.java` | block item placing the core on the clicked block + `ITooltipProvider` description |
| `WoodBurnerMenu.java` | `ContainerMachineWoodBurner` + the ON/OFF container button |
| `WoodBurnerScreen.java` | `GUIMachineWoodBurner` |
| `WoodBurnerClient.java` | screen registration |
| `WoodBurnerRegistration.java` | block/item/BE/menu registration, creative tab, client setup |
| `WoodBurnerGameTests.java` | 10 game tests |

Resources:

* `assets/hbm/blockstates/machine_wood_burner.json`, `machine_wood_burner_part.json`
* `assets/hbm/models/block/machine_wood_burner.json` (`forge:obj`), `models/machines/wood_burner.obj` + `.mtl`
* `assets/hbm/models/item/machine_wood_burner.json`
* `assets/hbm/textures/models/machines/wood_burner.png` (original model texture)
* `assets/hbm/textures/gui/generators/gui_wood_burner_alt.png` (original GUI texture)
* `data/hbm/loot_tables/blocks/machine_wood_burner.json`

Merge helpers: `merge/woodburner/gen_obj.py`, `gen_lang.py`, `lang_<code>.json` x10,
`TEST_OUTPUT.txt`, this file.

## Behaviour

* Multiblock: the clicked block becomes the core; eight invisible parts fill the 3 x 1 x 3
  volume around it. The two `getAllPorts` positions are the back-middle part and its clockwise
  neighbour (facing NORTH -> south-middle and south-east), matching `rotatePorts` exactly. They
  are flagged with the `port` block state property. Breaking any part (or the core) dismantles
  everything, drops exactly one machine item and the inventory once (`destroyBlock(core, true)`
  behind a recursion guard).
* Tick, in the original order:
  * `powerGen = 0`.
  * If `burnTime <= 0` and slot 0 has a fuel with `burnModule.getBurnTime > 0`: add the burn
    time to the wood/coal/misc ash counter, run the 2000-unit `processAsh` loops (fill the ash
    slot or grow a matching stack), set `maxBurnTime = burnTime = burn`, consume one fuel and
    put back its crafting remainder. **No power on the load tick.**
  * Else if `power < maxPower && isOn`: `burnTime--; powerGen += 100`.
  * Else (including full power): nothing. The original has no full-power burn branch, so the
    burn time is paused as well.
  * `power += powerGen`, clamped to `100_000`.
* `isOn` defaults to false. Fuel is loaded while off (the original branch does not check
  `isOn`), but no burn time is consumed and no power is generated until toggled on.
* `burnModule` is exactly `new ModuleBurnTime().setLogTimeMod(4).setWoodTimeMod(2)`; heat
  modifiers stay at 1. Base burn times come from the 1.20 fuel registry (`ForgeHooks`).
* Ash types use `FireboxEntity.getAshFromFuel`; ash items are the existing `HbmPort.ASH_WOOD`,
  `ASH_COAL`, `ASH_MISC`.
* Slots (original coordinates): 0 fuel `(26,18)`, 1 ash take-only `(26,54)`, 2 fluid ID
  `(98,54)` inert, 3 fluid container `(98,18)` inert, 4 fluid output `(98,36)` take-only inert,
  5 battery `(143,54)` inert. Player inventory rows at y 104 and hotbar at y 162. The four inert
  slots reject every item (`mayPlace` false) because there is no fluid tank and no
  `IBatteryItem` in the port yet. Shift-click only moves fuel into slot 0, everything else is
  rejected, mirroring the original ranges where the target slots existed.
* GUI: `gui_wood_burner_alt.png`, 176 x 186; power bar `(143, 18..52)`, burn bar `(17, 18..70)`,
  ON/OFF overlay `(53, 17)`, title at y 6, "Inventory" label at y 92, original slot layout.
  Hovering shows `power / 100,000 HE`, `burnTime / 20 s`, green ON / red OFF, and the burn-time
  bonuses of the module when slot 0 is empty: the same texts as the original tooltip.
* ON/OFF: clicking the original button area calls `minecraft.gameMode.handleInventoryButtonClick`
  with button 0; `WoodBurnerMenu.clickMenuButton` toggles `isOn` server-side and marks the tile
  changed, the container-data slot then syncs it to the client.
* NBT: `power` (long), `burnTime`, `maxBurnTime`, `isOn`, plus the six-slot inventory (`Items`).
  The original does not save the ash counters or `powerGen`, so neither do we.
* `isLoaded()` is true while the block entity has a level, is not removed and its chunk has not
  been unloaded; `onChunkUnloaded`, `setRemoved` and `clearRemoved` maintain the flag.
* Energy: `IEnergyProvider` with `getMaxPower() = 100_000` and the default provider speed
  (`getMaxPower`). No Forge Energy capability is exposed.

## Registration

`HbmPort.java` is not edited, per the task. `WoodBurnerRegistration` is a
`@Mod.EventBusSubscriber(modid = "hbm", bus = MOD)` class that registers its deferred registers
from `FMLConstructModEvent`; `register(IEventBus)` is idempotent so the integrator can also add
`WoodBurnerRegistration.register(modBus);` to `HbmPort` without double registration.

## Object model

The original `RenderWoodBurner` applies `T(block centre) * R * T(-0.5)`, which is exactly the
transform of a 1.20 block model rotated around the block centre, so the vertices, UVs and
normals are copied unchanged; `merge/woodburner/gen_obj.py` only adds `mtllib wood_burner.mtl`
and `usemtl wood_burner` (the original has no material, and Forge's OBJ loader skips material-less
meshes). The MTL points `map_Kd` at the original `models/machines/wood_burner` texture. The
blockstate y rotations are the original `RenderWoodBurner` switch: south 0, east 90, north 180,
west 270 (the renderer has no extra fixed rotation, unlike the furnace/steel furnace renderers).

## Deviations / omitted original code

1. Liquid burning is not ported: the 16,000mB `WOODOIL` tank, `FT_Flammable` heat calculation,
   fluid identifier/container/output slots, the `liquidBurn` switch and its NBT key, the tank
   packet sync and the tank GUI overlay. Only the solid-fuel path is implemented, as specified.
2. Battery charging (`Library.chargeItemsFromTE` on slot 5) is omitted until `IBatteryItem`
   exists; slot 5 is inert. Fluid slots 2/3/4 are inert for the same reason.
3. Pollution (`SOOT_PER_SECOND`), the client smoke particle and the Energy Control info provider
   (`IInfoProviderEC`) are not ported.
4. The two extra ports of the original proxy inventory + power + fluid; the port has no
   power/fluid capability yet, so all eight parts proxy only the item capability. The `port`
   state property marks the two original positions for a later energy/fluid integration.
5. Cable/pipe discovery and `IEnergyConnector.canConnect` are not used: `PowerNet` is driven
   directly (the game test adds the burner as provider), matching the port's current energy API.
6. No crafting recipe: the original recipe is three steel plates, two `coil_copper`, a furnace
   and two iron ingots; `coil_copper` and the coil items are not ported. The block is creative
   only in `FUNCTIONAL_BLOCKS`; no substitute recipe was added.
7. Multiblock shape: the requested 3 x 1 x 3 volume with eight parts is implemented. For
   reference, the 1.7.10 `MultiblockHandlerXR` loops over `{1,0,1,0,1,0}` produce a 2 x 2 x 2
   volume with seven dummies (the eight-cell volume minus the core), and `getAllPorts` positions
   are inside that volume; the port follows the explicit task shape (eight parts) and keeps the
   original absolute port positions and the original model coordinates relative to the core.
8. The `BlockCrate` metal-list entry of the original is not ported (no crate system).

## Tests

`WoodBurnerGameTests` (all `template = "empty"`, ticks driven directly):

1. `placesCoreAndEightPartsForEveryFacing` - placement for all four facings, eight parts, exactly
   two port positions with proxied item capability, dismantling by breaking a port; obstructed
   placement is rejected.
2. `breakingAnyPartDismantlesAndDropsOneMachine` - one machine drop plus the inventory once.
3. `providerInterfaceAndLoadedState` - max power/speed, set/use power, loaded/removed/unloaded.
4. `loadTickConsumesFuelWithoutPower` - 1200 tick oak log load, no power, one fuel consumed, off
   does not burn, on produces 100 HE.
5. `generationIsHundredPerTickWhenOn` - 10 ticks -> 1000 HE, clamp at 100,000.
6. `fullPowerPausesBurning` - no burn and no power at 100,000; resumes one HE below.
7. `ashThresholdAndTypes` - 1999 + 1200 wood ash, second threshold, coal ash, blocked ash slot.
8. `savesAndLoadsOriginalKeys` - original NBT keys and inventory.
9. `menuLayoutSlotsAndData` - 42 slots, all machine/player coordinates, inert slots, data above
   short range, ON/OFF button, shift-click fuel in and out.
10. `powerNetTransfersToReceiver` - direct `PowerNet` transfer to a fake receiver and pruning of
    a removed provider.

Result: `111` tests (101 existing + 10 new) passed, `BUILD SUCCESSFUL`. Tail in
`merge/woodburner/TEST_OUTPUT.txt`. The remaining compiler warnings are the same deprecations
already used by the existing registrations/screens (deprecated `FMLJavaModLoadingContext.get()`
and `ResourceLocation(String, String)`).
