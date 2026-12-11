# Flare Stack (`machine_flare`) — port notes

Slice: `com.hbm.port.machine.flare`. Original: `MachineGasFlare`,
`TileEntityMachineGasFlare`, `ContainerMachineGasFlare`, `GUIMachineGasFlare`.

## Files

| File | Role |
| --- | --- |
| `FlareBlock.java` | `machine_flare` core, placement offset 1, shell creation/dismantle, GUI opening |
| `FlarePartBlock.java` | invisible `machine_flare_part` shell, `DX/DY/DZ/PORT`, no item/loot |
| `FlarePartEntity.java` | four `TileEntityProxyCombo(false, true, true)` counterparts (`IFluidProxy` + `IEnergyProxy`) |
| `FlareEntity.java` | tank, 100,000 HE buffer, burn/vent logic, inventory, menu data, NBT |
| `FlareMenu.java` | original container slots, `ContainerData` sync, valve/ignition buttons |
| `FlareScreen.java` | `gui_flare_stack.png` layout, gauges, buttons, tooltips |
| `FlareClientSetup.java` | client `MenuScreens` registration |
| `FlareRegistration.java` | blocks, items, block entities, menu, `register(IEventBus)` |
| `FlareLayout.java` | dimensions/offset/volume/ports/placement check |
| `FlareGameTests.java` | 11 game tests |

Resources: blockstate/model/item model for the core, air blockstate for the shell,
`data/hbm/loot_tables/blocks/machine_flare.json`, `hbm:machine_flare` and
`hbm:machine_flare_part` added to `minecraft:tags/blocks/mineable/pickaxe`, the copied
`assets/hbm/textures/gui/generators/gui_flare_stack.png`, and the empty
`data/hbm/structures/flare_layout.nbt` template (17 x 16 x 17).

## Original values kept

* Block: `Material.iron`, hardness 5, resistance 100, `block_steel` texture,
  dimensions `{11, 0, 1, 1, 1, 1}`, placement offset 1, pickaxe mineable.
* Geometry: 3 x 12 x 3 (108 cells), core on the bottom layer; the clicked cell becomes the
  front-middle cell of the bottom layer, one block in front of the core
  (`core = anchor.relative(facing.getOpposite())`).
* Tank: `new FluidTank(Fluids.GAS, 64_000)` — one 64,000 mB tank, initial type GAS.
* Power: `maxPower = 100_000`; `powerTime` is the NBT key.
* Slots (`super(6)`): battery 0 at (143, 71), fluid in 1 at (17, 17), take-only fluid out 2
  at (17, 53), fluid identifier 3 at (35, 71), upgrades 4/5 at (80, 71)/(98, 71).
* Player inventory: (8, 121) and (8, 179) in a 176 x 203 GUI.
* Burn limits: `maxVent = 50` mB/t, `maxBurn = 10` mB/t.
* Burn yield: `heat * mB / 1_000 / penalty`, penalty 5 for `FT_Gaseous`/`FT_Gaseous_ART`
  and 10 otherwise; `+ yield * level / 3` (level 0 here). GAS/OIL carry
  `FT_Flammable(10,000)`, so GAS = 2 HE/mB and OIL = 1 HE/mB.
* The 100,000 HE buffer is clamped after adding; a full buffer still consumes the 10 mB/t.
* Tank type comes from a fluid identifier in slot 3 (`tank.setType(3, slots)`), which voids
  the tank when it changes, exactly like `FluidTank.setTankType`.
* Fluid containers: slot 1 drains into the tank, the emptied container goes to slot 2
  (`FluidContainerSlots.drainInto`, the port of `tank.loadTank(1, 2, slots)`).
* NBT: `powerTime`, `gas` (+ `_max`, `_type`, `_p`), `isOn`, `doesBurn`, plus `Items`.

## Burn/vent behaviour

Every server tick: reset `fluidUsed`/`output`, apply the identifier slot, drain the fluid
container, then, only when `isOn` (flow valve) and `fill > 0`:

* ignition off **or** fluid not `FT_Flammable`: if the fluid is gaseous, vent
  `min(50, fill)` mB with no power; otherwise do nothing;
* ignition on **and** `FT_Flammable`: burn `min(10, fill)` mB, add the yield above, clamp
  power to 100,000.

So a closed valve never burns or vents, an open valve without ignition vents gas, and a
non-flammable fluid never produces power.

## Ports

The four ports are the four horizontal neighbours of the core on the bottom layer, i.e. the
four `TilePortShapes.flare` positions that `TileEntityMachineGasFlare.getPorts()` (and the
`IFluidStandardReceiver`/`IEnergyProvider` subscriptions) actually use, with the outward
direction away from the core. They are also the four `{±1,0,0},{0,0,±1}` entries of
`MachineGasFlare.getAllPorts` — the set is rotation-invariant.

Original quirk: `MachineGasFlare.fillSpace` passes the clicked anchor (not the core) plus
`getAllPorts(dir)` to `makeExtra`. For this 3 x 3 footprint that only upgrades two of the
four advertised cells; the core entry is a no-op (`meta > 5`) and one entry lands on air.
The port marks all four cells as `PORT = true` with a proxy entity, so all four advertised
ports work. This is the only geometry deviation and is deliberate.

## Registration / integration

`HbmPort.java` is unchanged. `FlareRegistration` is a `@Mod.EventBusSubscriber(Bus.MOD)`
class: its `FMLConstructModEvent` handler calls `register(FMLJavaModLoadingContext
.get().getModEventBus())`, which happens after mod construction and before `RegisterEvent`.
`register(IEventBus)` remains the explicit entry point (idempotent via a `registered`
flag), so the integration commit can add the same call to `HbmPort` without double
registration.

No crafting or assembly recipe is added in this slice; the machine must be obtained from
the creative tab (functional blocks) or a future assembly recipe.

## Lang

`merge/flare/lang_<code>.json` for all 10 locales with `block.hbm.machine_flare`,
`container.hbm.machineGasFlare`, `flare.ignition`, `flare.valve`. Values are the original
ones: `tile.machine_flare.name`, `container.gasFlare`, `flare.ignition`, `flare.valve`.
`fr_FR` has no original `flare.ignition`/`flare.valve`, so those two fall back to en_US
(`Ignition`, `Flow Valve`). `container.gasFlare` exists in every locale and becomes
`container.hbm.machineGasFlare` as requested by the task.

## Deviations (documented, not invented)

* Upgrade manager not ported: the two upgrade slots accept `MachineUpgradeItem` but stay at
  level 0, so vent/burn limits and the EFFECT yield bonus are always the base values.
* Battery slot has no battery item API yet, so `Library.chargeItemsFromTE` (slot 0) is not
  ported.
* Tilt check, redstone-over-radio (`flowstate`, `ignitionstate`, `setflowstate`,
  `setignitionstate`), OpenComputers, EnergyControl info, `getSettings`/`pasteSettings`.
* Gas-flame particles, entity ignition/fire damage, fizz/flamethrower sounds and
  `FluidTrait.onRelease` (pollution/radiation spills and burns) have no equivalent in this
  slice and are omitted.
* The GUI title is not drawn, matching the original `GUIMachineGasFlare`, where the title
  call is commented out; the menu/block entity still report
  `container.hbm.machineGasFlare`.
* The look-overlay tooltip (burn/vent rates, fuel efficiency) is not ported because the
  port has no look-overlay system.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `========= 338 GAME TESTS COMPLETE`, `All 338 required tests passed :)`,
`BUILD SUCCESSFUL in 49s` (327 pre-existing tests + 11 new ones). Tail in
`merge/flare/TEST_OUTPUT.txt`.

New tests: block properties/loot/tag, multiblock build/dismantle/ports, valve+ignition
gating, GAS power per mB, non-flammable fluids, tank capacity/burn limit/buffer clamp,
power through a cable port, GAS through a duct port, identifier slot, NBT round-trip, menu
slots/buttons/shift-click.
