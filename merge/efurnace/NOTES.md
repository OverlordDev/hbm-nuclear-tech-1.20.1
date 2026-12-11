# Electric Furnace port (machine_electric_furnace)

## Scope

Ported `TileEntityMachineElectricFurnace`, `MachineElectricFurnace` (both the `_off` and `_on`
blocks), `ContainerElectricFurnace` and `GUIMachineElectricFurnace` to the 1.20.1 / Forge
47.4.29 port as the first energy consumer on top of `com.hbm.port.api.energy`.

The 1.7.10 sources were only read; none of them were modified.

## Block and block entity IDs

| 1.7.10 | 1.20.1 |
| --- | --- |
| block `machine_electric_furnace_off` | block `hbm:machine_electric_furnace` |
| block `machine_electric_furnace_on` | same block, `lit=true` blockstate |
| `TileEntityMachineElectricFurnace` | `ElectricFurnaceEntity` (BE id `hbm:electric_furnace`) |
| `ContainerElectricFurnace` | `ElectricFurnaceMenu` (menu id `hbm:electric_furnace`) |

The original swapped the whole block to change the texture and light level. The port keeps one
block, the `_off` ID, the original `FACING` property and a `LIT` property (`BlockStateProperties.LIT`)
that selects the on/off front texture and light level 15 while working. The block entity survives
the `LIT` change because the block itself does not change.

Block properties: `strength(5.0F, 10.0F)` (original hardness 5.0 / resistance 10.0), metal sound,
pickaxe tool. `hbm:machine_electric_furnace` was added to the existing
`data/minecraft/tags/blocks/mineable/pickaxe.json`; without that tag `requiresCorrectToolForDrops`
would suppress the loot table in survival. It is the only shared data file touched.

Placement uses `context.getHorizontalDirection().getOpposite()`, which is the 1.20 equivalent of
the original yaw-to-metadata table (front faces the player). Default state is north/off.

## Gameplay values (unchanged)

- `maxPower = 100_000` HE (`MAX_POWER`)
- `consumption = 50` HE/t (`CONSUMPTION`), speed upgrades inert
- `maxProgress = 100` ticks (`MAX_PROGRESS`)
- `cooldown = 20` ticks whenever `power < 50`
- Slots: 0 battery, 1 input, 2 output, 3 upgrade
- Original sided slots `{0, 1, 2}`, extraction only from slot 2
- Input validity: `RecipeType.SMELTING` result exists
- Output compatibility: same item, stack limit checks as in the original `canProcess`
- Save keys: `power` (long), `progress` (int), items via `ContainerHelper`

### Tick

The server tick mirrors `updateEntity`:

1. decrement `cooldown` if positive;
2. if `!hasPower()` set `cooldown = 20`;
3. if `hasPower() && canProcess()`: `progress++`, `power -= 50`; at 100 ticks reset progress and
   run `processItem` (copy the vanilla smelting result, consume one input);
4. otherwise reset progress to 0;
5. `lit = progress > 0 || (hasPower() && canProcess())`; update the blockstate when it changes.

`cooldown` is runtime-only. The original `writeToNBT` saved only `power` and `progress`; the port
does the same, and the game test asserts that a saved/reloaded entity starts with `cooldown = 0`.

`isLoaded()` returns true while the block entity has a level, has not been removed and has not been
chunk-unloaded. `onChunkUnloaded()` and `setRemoved()` clear the loaded flag so a `PowerNet` prunes
the stale receiver on its next update, matching the original `ILoadedTile` behavior.

## Energy API

`ElectricFurnaceEntity implements IEnergyReceiver` (`getPower`, `setPower`, `getMaxPower`,
`getReceiverSpeed` = max power, `getPriority` = NORMAL, `isLoaded`). `transferPower` uses the port's
default implementation.

The world-side Nodespace/TilePort subscription (`setupPowerPorts`, `updateAllPorts`,
`receivePower`) is not part of this port because the cable/port system is not ported. A `PowerNet`
that contains the furnace as a receiver drives it exactly as in the game tests. Slot 0 battery
charging (`Library.chargeTEFromItems`) is inert because `IBatteryItem` is not ported.

## Menu / screen

Original slot coordinates are preserved:

- battery (152, 54)
- input (20, 35)
- output `FurnaceResultSlot` (80, 35)
- upgrade (111, 34)
- player inventory rows at y = 104 / 122 / 140, hotbar at y = 162
- total 40 slots

Texture `hbm:textures/gui/processing/gui_electric_furnace.png`, image 176x186. Title uses
`container.hbm.electric_furnace`; title x is `70 - width / 2` as in the original, inventory label at
y = 92.

`ContainerData` has six values: power low word, power high word, progress, max progress,
consumption, lit. Power is split into two 15-bit words with `ShortSync`; `menu.power()` joins them.

The power bar is only drawn when `power >= consumption` (original `hasPower()`), the progress arrow
is 28 px wide, and the two flame overlays use the original GUI coordinates `(45,20)` and `(46,47)`
with source `(192,12)` and `(192,28)`. The energy hover area is `(152,18,16,34)` and shows
`power/maxPower HE`.

## Deliberate deviations / not ported yet

1. **No crafting recipe.** The original is `BBB / WFW / RRR` with beryllium ingot, cast copper
   plate (`CU.plateCast()`), vanilla furnace and tungsten coil (`coil_tungsten`). `coil_tungsten`
   and `plate_cast` are not ported, so no recipe was added instead of substituting regular plates.
   The block is only available from the creative `FUNCTIONAL_BLOCKS` tab.
2. **Battery slot is inert.** `IBatteryItem` does not exist in the port. The menu battery slot
   rejects every item; the block entity `canPlaceItem(0, stack)` returns false. The original GUI
   slot itself was an unrestricted `Slot` (only automation checked `IBatteryItem`), so this is a
   deliberate tightening until the battery API is ported.
3. **Upgrade slot is inert.** `ItemMachineUpgrade` / `UpgradeManagerNT` are not ported. The menu
   upgrade slot rejects every item and the upgrade slot is not automation-accessible.
4. **No smelting XP.** The original container used `SlotSmelting`, which awarded `FurnaceRecipes`
   experience when the output was taken. The required 1.20 slot is `FurnaceResultSlot`, which only
   awards experience for `AbstractFurnaceBlockEntity`; the port therefore does not award smelting
   XP. This matches the slot explicitly requested for this port.
5. **Shift-click** sends every player-inventory stack to the input slot. The original additionally
   routed `IBatteryItem` to slot 0 and `ItemMachineUpgrade` to slot 3; neither type exists yet.
6. **No pollution.** `PollutionHandler` (SOOT) is not part of the port.
7. **No in-world power ports.** See the energy section: the furnace is a pure `IEnergyReceiver`,
   driven by a `PowerNet` in tests. No cable subscription is faked.
8. **No upgrade tooltip** over the upgrade slot; the upgrade system is not ported.
9. **Registration bootstrap.** `HbmPort.java` must not be edited in this task, so
   `ElectricFurnaceRegistration` is annotated with `@Mod.EventBusSubscriber` and wires its deferred
   registers from `FMLConstructModEvent` via `FMLModContainer.getEventBus()`. The public
   `register(IEventBus)` method is idempotent and remains the intended hook for the later HbmPort
   merge. No `HbmPort.java` change was made.
10. **`setChanged()` frequency.** The port marks the block entity dirty while lit / when the lit
    state changes so power and progress are persisted by 1.20 chunk saving. The 1.7.10 code only
    called `markDirty()` on completion and blockstate changes.
11. **No random display particles.** The original `randomDisplayTick` smoke/flame effects were not
    ported.
12. **No `networkPackNT` broadcast.** The original sent `power`, `maxProgress` and `progress` to
    nearby clients every tick. The port syncs the same values through the menu `ContainerData`,
    which is the only client-side consumer (the GUI); the `LIT` blockstate is synced by vanilla.

## Resources

- `assets/hbm/blockstates/machine_electric_furnace.json`
- `assets/hbm/models/block/machine_electric_furnace_off.json`
- `assets/hbm/models/block/machine_electric_furnace_on.json`
- `assets/hbm/models/item/machine_electric_furnace.json`
- `assets/hbm/textures/block/machine_electric_furnace_front_off.png`
- `assets/hbm/textures/block/machine_electric_furnace_front_on.png`
- `assets/hbm/textures/block/machine_electric_furnace_side.png`
- `assets/hbm/textures/block/machine_electric_furnace_top.png`
- `assets/hbm/textures/block/machine_electric_furnace_bottom.png`
- `assets/hbm/textures/gui/processing/gui_electric_furnace.png`
- `data/hbm/loot_tables/blocks/machine_electric_furnace.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (one entry added)

## Language fragments

`merge/efurnace/lang_<code>.json` contains `block.hbm.machine_electric_furnace` (from
`tile.machine_electric_furnace_off.name`) and `container.hbm.electric_furnace` (from
`container.electricFurnace`) for all ten locales: `de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`,
`pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`. Values were read from the original `.lang` files with
Python UTF-8; `en_US` is used only as a fallback. Existing port language JSONs were not modified.

## Game tests

`ElectricFurnaceGameTests` (8 tests):

1. `receiverInterfaceValues` – max power, speed, priority, loaded flag, transfer clamp.
2. `powerNetChargesFurnace` – fake provider added directly to `PowerNet`, `update()`, then one
   furnace tick; 50 HE consumed.
3. `smeltsIn100TicksAt50PerTick` – 99 ticks without output at 5,050 HE left, 100th tick produces
   one vanilla iron ingot for 50 HE/t.
4. `twentyTickCooldownAfterPowerLoss` – no progress for 19 resumed ticks, progress on the 20th.
5. `outputBlockingStopsProcessing` – wrong output item and full iron output block processing
   without power drain.
6. `saveAndLoadKeepsPowerAndProgress` – power, progress, items restored; cooldown runtime-only.
7. `menuKeepsOriginalSlotsAndShortSyncData` – 40 slots, original coordinates, slot restrictions,
   power split/join and lit data.
8. `litStateFollowsWorkingState` – LIT on while processing, off when input/power is gone.

Verification from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 109 required tests passed :)` (101 existing + 8 new) and `BUILD SUCCESSFUL`. The tail
is saved in `merge/efurnace/TEST_OUTPUT.txt`.
