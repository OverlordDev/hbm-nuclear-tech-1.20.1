# Battery / energy-storage slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.battery` (items in `com.hbm.port.item.battery`, the battery item
interface in `com.hbm.port.api.energy`).

Original source classes: `com.hbm.blocks.machine.MachineBattery`,
`com.hbm.tileentity.machine.storage.TileEntityMachineBattery`,
`com.hbm.blocks.network.MachineBatterySocket` + `TileEntityBatterySocket`,
`com.hbm.blocks.network.MachineBatteryREDD` + `TileEntityBatteryREDD`,
`com.hbm.tileentity.machine.storage.TileEntityBatteryBase`,
`com.hbm.blocks.machine.MachineBigAssTank9000` + `TileEntityMachineBAT9000`,
`com.hbm.items.machine.ItemBattery`, `ItemBatteryCreative`, `ItemBatterySC`,
the `Container*`/`GUI*` classes of the four GUIs and the `ModBlocks`/`ModItems` entries.

## Files

New Java (all under `port-1.20.1/src/main/java`):

- `com/hbm/port/api/energy/IBatteryItem.java` - port of `api.hbm.energymk2.IBatteryItem`.
- `com/hbm/port/item/battery/ItemBattery.java` - generic HE item, `charge` NBT long.
- `com/hbm/port/item/battery/ItemBatteryCreative.java` - infinite battery.
- `com/hbm/port/item/battery/ItemBatterySc.java` - self-charging battery (one item per enum value).
- `com/hbm/port/machine/battery/BatteryBlock.java` + `BatteryEntity.java` - the five single-block
  batteries (capacity parameter), GUI, modes, NBT.
- `BatteryMultiblockBlock.java` - shared core block (facing, placement, drops, teardown).
- `BatterySocketBlock.java` + `BatterySocketEntity.java` - battery socket.
- `BatteryReddBlock.java` + `BatteryReddEntity.java` - FEnSU.
- `BatteryTankBlock.java` + `BatteryTankEntity.java` - BAT9000.
- `BatteryPartBlock.java` + `BatteryPartEntity.java` - steel shell cell, energy/fluid proxy to core.
- `BatteryLayout.java` - the three `MultiblockHandlerXR` shapes, offsets and ports.
- `BatteryMultiblocks.java` - shell creation and recursive-safe dismantle.
- `BatteryFormat.java` (`BobMathUtil.getShortNumber`), `BatterySync.java` (16-bit word sync).
- `BatteryMenu.java` / `BatteryScreen.java`, `BatterySocketMenu.java` / `BatterySocketScreen.java`,
  `BatteryReddMenu.java` / `BatteryReddScreen.java`, `BatteryTankMenu.java` / `BatteryTankScreen.java`.
- `BatteryMultiblockItem.java` - BlockItem with the original `desc` tooltip.
- `BatteryRegistration.java` - blocks, items, block entities, menus, creative entries,
  `register(IEventBus)`.
- `BatteryAutoRegistration.java` - calls `register` from `FMLConstructModEvent`
  (`HbmPort` is not edited); `BatteryClientSetup.java` - `MenuScreens` registration.
- `BatteryGameTests.java` - 15 game tests.

New resources (script `port-1.20.1/build_batteries_assets.py`):

- blockstates + block models for the 8 machine blocks and the steel shell, item models for the 8
  block items and the 13 battery items.
- original textures: 15 block textures, 13 item textures, the 3 storage GUIs
  (`gui_battery.png`, `gui_battery_socket.png`, `gui_battery_redd.png`).
- loot tables for the 8 machine blocks; the shell has `noLootTable`.
- `data/hbm/tags/blocks/battery_mineable.json` (slice-local pickaxe list) and one reference line
  `#hbm:battery_mineable` appended to `data/minecraft/tags/blocks/mineable/pickaxe.json` - the only
  edit to a shared file.
- `data/hbm/recipes/machine_battery_socket_from_polymer_plate.json` and
  `..._from_steel_plate.json` - the only crafting recipes the original has for this family.

New language fragments (`build_batteries_lang.py`): `merge/batteries/lang_<code>.json` for
`de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn`, 34 keys each, original
values from `assets/hbm/lang/*.lang`, en_US fallback per missing key, `$` line breaks converted to
`\n`.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Exact values transferred

### Single-block batteries (`MachineBattery` / `TileEntityMachineBattery`)

| block | capacity | receive (max/200) | send (max/600) |
|---|---|---|---|
| `machine_battery` | 1,000,000 HE | 5,000 HE/t | 1,666 HE/t |
| `machine_battery_potato` | 10,000 HE | 50 HE/t | 16 HE/t |
| `machine_lithium_battery` | 50,000,000 HE | 250,000 HE/t | 83,333 HE/t |
| `machine_schrabidium_battery` | 25,000,000,000 HE | 125,000,000 HE/t | 41,666,666 HE/t |
| `machine_dineutronium_battery` | 1,000,000,000,000 HE | 5,000,000,000 HE/t | 1,666,666,666 HE/t |

- All five: Material.iron, hardness 5, resistance 10, pickaxe, own loot table, item id = block id.
- Modes: 0 input only, 1 buffer, 2 output only, 3 nothing; default `redLow = 0`, `redHigh = 2`,
  priority LOW; invalid priority (LOWEST/HIGHEST) is corrected to LOW on tick, like the original.
- Redstone: a signal at the block selects `redHigh`, otherwise `redLow`.
- Slots: 0 discharge (battery -> buffer, `chargeTEFromItems`), 1 charge (buffer -> battery,
  `chargeItemsFromTE`). Access: DOWN 0+1, UP 0, horizontal 1. Slot 0 may be extracted empty,
  slot 1 only full - the original `canExtractItem`.
- Comparator: `power == 0 ? 0 : clamp((int)(power/max*15) + 1, 0, 15)`.
- NBT: `power`, `redLow`, `redHigh`, `lastRedstone`, `priority`, items.
- GUI: 176 x 166 `gui_battery.png`, slots (26,17)/(26,53), bar (62,17) 52 x 52,
  mode buttons (133,16)/(133,52), priority (152,35), title `container.battery` + ` (N HE)`.
- `MachineBattery.addInformation` tooltip: capacity, `max/200`, `max/600`.

### Battery socket (`MachineBatterySocket` / `TileEntityBatterySocket`)

- 2 x 2 x 2 dummyable, offset 0 (`getDimensions {1,0,1,0,1,0}`), Material.iron 5/10,
  `block_steel` texture.
- One slot; capacity = `getMaxCharge` of the inserted `IBatteryItem`, charge = its charge rate,
  discharge = its discharge rate, modes/priority/redstone identical to the single batteries.
- `getPower()` = item charge, multiplied by `scPowerMult` (0.1..1) while a self-charging battery is
  loaded; `setPower` writes the item charge.
- Comparator for the shared base: `clamp(round(power/max*15), 0, 15)`.
- SC discharge: timer target `1200 + rand(2400)` ticks, 15-block target scan, 50 damage per target,
  5-block `ExplosionVNT`-equivalent electric blast (20 damage, no block destruction), power
  multiplier fluctuates by +-0.01 per tick within 0.1..1.
- NBT: `redLow`, `redHigh`, `lastRedstone`, `priority`, `damageTimer`, `damageTarget`,
  `scPowerMult`, items.
- GUI: 176 x 181 `gui_battery_socket.png`, slot (35,35), gauge (62,17) 34 x 52,
  buttons (106,16)/(106,52), priority (125,35), title `container.batterySocket`.

### FEnSU (`MachineBatteryREDD` / `TileEntityBatteryREDD`)

- 9 x 5 x 10 dummyable, offset 2 (`getDimensions {9,0,2,2,4,4}`), Material.iron 5/10,
  `block_steel` texture.
- `power` is a `BigInteger`; `getMaxPower() = Long.MAX_VALUE / 100 = 92,233,720,368,547,758`
  (the connection speed); provision `getPower()` is clamped to `max/2`; `transferPower` accepts
  everything and returns 0; `usePower` subtracts without clamping.
- Provider/receiver speeds are the interface defaults gated by the mode: 2/1 send, 0/1 receive,
  3 neither. Priority LOW, modes and redstone as above.
- Comparator: `clamp(round(getPower()/max*15), 0, 15)`.
- NBT: `power` byte array (BigInteger), `redLow`, `redHigh`, `lastRedstone`, `priority`, items.
- GUI: 176 x 181 `gui_battery_redd.png`, slots (26,53)/(80,53), buttons (133,16)/(133,52),
  priority (152,35), power and delta as 0.5-scale text, title `container.batteryREDD`.
- `getSpeed()` keeps the original rotation formula even though the TESR is not ported.

### BAT9000 (`MachineBigAssTank9000` / `TileEntityMachineBAT9000`)

- A `TileEntityBarrel` with `super(2_048_000)`: 165 cells = 3 x 5 x 5 centre plus two 3 x 3 x 5
  wings (original `{4,0,2,2,1,1}` plus `{4,0,1,1,2,-2}` and `{4,0,1,1,-2,2}`), offset 2,
  Material.iron 5/10, `block_steel` texture.
- Barrel contract: modes 0..3 (0 receive, 1 both at LOW, 2 send, 3 off), speeds 1,000,000,000 mB/t,
  demand/available gated by type and pressure, six slots (identifier in, empty out, container
  in/out twice), comparator `fill == 0 ? 0 : clamp((int)(fill/max*15) + 1, 0, 15)`.
- NBT: `mode`, `tank`, `tank_max`, `tank_type`, `tank_p`, items.
- GUI: 176 x 166 `gui_barrel.png` (the original `TileEntityBarrel` GUI), mode button (151,34),
  gauge (71,17) 34 x 52, title `container.bat9000`.
- The eight port cells are at fixed world offsets `(+-1,0,+-2)` and `(+-2,0,+-1)` from the core,
  exactly like the original `fillSpace` which does not rotate them.

### Battery items

| item | capacity | charge rate | discharge rate |
|---|---|---|---|
| `battery_potato` | 1,000 | 0 | 100 |
| `battery_creative` | Long.MAX_VALUE | Long.MAX_VALUE/100 | Long.MAX_VALUE/100 |
| `cube_power` | 1,000,000,000,000,000,000 | 1,000,000,000,000,000 | 1,000,000,000,000,000 |
| `battery_sc_empty` | 0 | 0 | 0 |
| `battery_sc_waste` | 150 | 0 | 150 |
| `battery_sc_ra226` | 200 | 0 | 200 |
| `battery_sc_tc99` | 500 | 0 | 500 |
| `battery_sc_co60` | 750 | 0 | 750 |
| `battery_sc_pu238` | 1,000 | 0 | 1,000 |
| `battery_sc_po210` | 1,250 | 0 | 1,250 |
| `battery_sc_au198` | 1,500 | 0 | 1,500 |
| `battery_sc_pb209` | 2,000 | 0 | 2,000 |
| `battery_sc_am241` | 2,500 | 0 | 2,500 |

`battery_creative` reports `Long.MAX_VALUE/2` as its charge and ignores every write. A fresh stack
of any battery starts full (`getCharge` initialises the tag), exactly like the original.

## Recipes

- `machine_battery_socket` is the only block of this family with a 1.7.10 crafting recipe:
  `"I I"/"I I"/"IRI"` with 5 polymer plates + 1 copper coil, and `"PRP"` with 2 steel plates +
  1 mingrade ingot. Both JSON recipes are added - `hbm:plate_polymer`, `hbm:coil_copper`,
  `forge:plates/steel` and `forge:ingots/mingrade` all exist in the port, and a game test crafts
  the first pattern in a real 3x3 grid.
- The five batteries, the FEnSU and the BAT9000 have no crafting recipe in the original
  (the FEnSU comes from the plasma forge, which is not ported; the legacy batteries were
  creative-only). They are added to the functional-blocks creative tab and documented here as
  creative-only.

## Language fragments

`merge/batteries/lang_<code>.json` (and the identical copy in `port-1.20.1/merge/batteries/`), 34
keys:

- `block.hbm.<machine>` for the eight machines (`tile.*.name`), plus
  `block.hbm.machine_battery_socket.desc` (`tile.machine_battery_socket.desc`).
- `container.hbm.battery`, `container.hbm.batterySocket`, `container.hbm.batteryREDD`,
  `container.hbm.bat9000` (`container.*`).
- `item.hbm.battery_potato`, `item.hbm.battery_creative`, `item.hbm.cube_power`,
  `item.hbm.battery_sc_<variant>` for the ten SC variants, `item.hbm.battery_sc.desc`.
- `battery.priority.{low,normal,high,recommended}` and the three `.desc` keys used by the GUI
  tooltips.

## Deviations summary

- The original `TilePort`/`setupPowerPorts` layer is not ported. Battery blocks are plain
  `IEnergyProvider`/`IEnergyReceiver` handlers that an adjacent cable node subscribes, and the
  shells implement `IEnergyProxy`/`IFluidProxy` so a cable or duct touching any cell resolves to
  the core. The net therefore sees one entry per machine, like the original one-node-per-machine
  contract.
- No TESRs: the socket battery-pack model, the spinning FEnSU and the BAT9000 tank details are not
  drawn. Every cell of the three machines renders the original {@code block_steel} texture (the
  dummyable cells were normal steel blocks in 1.7.10 as well), so the silhouette is the original
  steel mass; the batteries keep their original top/side/front textures. The FEnSU rotation formula
  is kept as `BatteryReddEntity.getSpeed()` for a later renderer.
- `IPersistentNBT` is not ported: breaking a machine does not carry its stored HE/tank in the item,
  and the item tooltips do not show the stored amount. Contents are dropped as items, and the
  block NBT keys are the original `writeToNBT` keys.
- The socket beam (`EntityBulletBeamBase` + `BulletConfig`) is replaced by direct 50 damage to every
  living entity in 15 blocks plus the original 5-block/20-damage `EntityProcessorCrossSmooth`
  blast through `GrenadeExplosion`; no blocks are destroyed and the `hbm:entity.ufoBlast` sound is
  not ported.
- OpenComputers, redstone-over-radio, EnergyControl (`provideExtraInfo`) and the copier hooks are
  not ported, consistent with the other slices.
- `canConnect`/ports: the socket and FEnSU accept every side; the BAT9000 keeps the barrel's
  fluid-type gate. The original `getConPos()` cable positions are therefore not used.
- The BAT9000 `checkFluidInteraction` (antimatter destroys the tank) is not ported: the port has no
  antimatter fluid or fluid trait system yet.
- The FEnSU GUI syncs the low 64 bits of its `BigInteger` (exact up to `Long.MAX_VALUE`), because a
  container data slot is an int; the block entity itself is unlimited.
- `TileEntityMachineBattery.modeCache` is replaced by a live `hasNeighborSignal` query; the value is
  identical and is also correct for the first query after a redstone change.
- Battery items not needed by this family stay unported: `battery_pack` (12 metadata variants with
  OBJ models), `battery_potatos` (joke sound item), `memory` and `hev_battery` (fusion core).
  The battery slots of the already-ported machines stay inert (pre-existing state of those slices).
- `machine_schrabidium_battery` is not in the task list but is the same `MachineBattery` class with
  its original 25,000,000,000 HE and textures; it is ported for completeness.
- `battery_sc` metadata values are ten separate item ids (`battery_sc_<variant>`) per the port's
  no-metadata rule; the values and textures are the original ones.

## Tests

`BatteryGameTests`, 15 tests, template `empty`:

1. `registrationsAndBlockValues` - ids, capacities, hardness 5 / resistance 10, pickaxe tag, loot
   table, BlockItem, volumes 8/450/165, no item for the shell, block entity/menu types, key.
2. `batteryCapacitiesAndIoMatchOriginal` - the whole capacity/max/200/max/600 table and all four
   modes for all five batteries, default modes and LOW priority.
3. `batteryChargesAndDischargesItems` - potato 1000/0/100, 100 HE per tick out (`charge` 900),
   item charging into `cube_power`, creative battery forcing the buffer full / refusing charge.
4. `batteryRedstoneModeComparatorAndPriority` - redstone block switches to output, removal restores
   input, comparator 0/8/15, priority and mode cycling with the original wrap points.
5. `batteryMenuKeepsOriginalLayout` - 38 slots, (26,17)/(26,53), title key, three menu buttons.
6. `batterySavesAndLoadsOriginalKeys` - `power`/`redLow`/`redHigh`/`lastRedstone`/`priority` +
   items round trip.
7. `socketTakesCapacityAndRatesFromBattery` - cube_power 1e18/1e15/1e15, output mode, `setPower`
   writes the item, potato 1000/100/0.
8. `socketScBatteryDrivesTheDischargeTimer` - po210 detection, 1250 HE, timer 1200..3599,
   multiplier 0.1..1, empty variant not loaded.
9. `socketSavesAndLoadsOriginalKeys` - the socket NBT keys and item round trip.
10. `reddStoresBigIntegerAtOriginalSpeed` - `Long.MAX_VALUE/100`, send-only/input mode, 1e18
    transfer, max/2 provision, `usePower`, 10^25 byte-array round trip.
11. `tankKeepsBarrelContractAndCapacity` - 2,048,000 mB, modes 0/1/2, 1e9 mB/t, type/pressure
    gating, NBT keys and comparator 8.
12. `multiblockLayoutsMatchOriginalDimensions` - 8/450/165 unique cells, core inside, 4/6/8 ports,
    `coreFromAnchor` offsets, north/south mirror, TANK ports inside the volume.
13. `socketMultiblockBuildsAndDismantles` - 2 x 2 x 2 in a real level, 7 shell cells pointing at
    the core, breaking the core clears every cell.
14. `socketRecipesExistWithResolvableIngredients` - both recipe files load, resolve and the
    polymer pattern matches a real 3x3 grid.
15. `batteryItemsCarryOriginalValues` - the whole item table, creative values, fresh stack full,
    `emptyBattery`, the word-sync helper.

## Final verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result:

```
[04:32:07] [Server thread/INFO] [minecraft/GameTestServer]: All 1216 required tests passed :)
...
BUILD SUCCESSFUL in 6m 22s
```

That is the 1201 pre-existing tests plus the 15 tests of this slice. The tail is in
`merge/batteries/TEST_OUTPUT.txt`.
