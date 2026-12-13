# Satellite / radar slice — port notes

Package: `com.hbm.port.machine.satellite` (all new code lives there; `HbmPort` is untouched).

## What is in the slice

| Original | Port |
|---|---|
| `ItemSatellite` + `EnumSatType` (16 metadata values) | 16 items `hbm:satellite_<name>`, class `SatelliteItem`, `SatelliteType` |
| `ItemSatChip`, `sat_chip`, legacy `sat_mapper` … `sat_lunar_miner`, `sat_gerald` | `ChipItem` (`sat_chip`, `sat_relay` and the eight legacy chips) |
| `ItemSatInterface` (`sat_coord`), `ItemSatDesignator` (`sat_designator`) | `SatCoordItem`, `SatDesignatorItem` |
| `ItemRadarLinker` / `ItemCoordinateBase` (`radar_linker`) | `RadarLinkerItem` |
| `MachineRadar` / `TileEntityMachineRadarNT` | `RadarBlock` / `RadarEntity` |
| `MachineRadarLarge` / `TileEntityMachineRadarLarge` | `SatelliteMultiblockBlock(Shape.RADAR_LARGE)` / `RadarLargeEntity` |
| `MachineRadarScreen` / `TileEntityMachineRadarScreen` | `SatelliteMultiblockBlock(Shape.SCREEN)` / `RadarScreenEntity` |
| `MachineSatDock` / `TileEntityMachineSatDock` | `SatelliteMultiblockBlock(Shape.DOCK)` / `SatDockEntity` |
| `MachineSatLinker` / `TileEntityMachineSatLinker` | `SatLinkerBlock` / `SatLinkerEntity` |
| `TileEntityProxyCombo` cells of the dummyable footprints | `SatellitePartBlock` / `SatellitePartEntity` |
| `SatelliteSavedData`, `SatelliteBase`, `XSatelliteRegistry` | `SatelliteSavedData`, `SatelliteBase`, `SatelliteRegistry` |
| `GUIMachineRadarNT`, `GUIMachineRadarNTSlots`, `GUISatDock`, `GUIMachineSatLinker`, `GUIScreenSatCoord` | `RadarViewScreen`/`RadarViewMenu`, `RadarSlotsScreen`/`RadarMenu`, `SatDockScreen`/`SatDockMenu`, `SatLinkerScreen`/`SatLinkerMenu`, `SatCoordScreen` |

Registration lives in `SatelliteRegistration`; `SatelliteEvents` calls
`SatelliteRegistration.register(IEventBus)` from `FMLConstructModEvent`, so the merge step only has
to merge the assets/lang/tags (or add the call to `HbmPort` and delete `SatelliteEvents`).

## Value table

### Radar (`TileEntityMachineRadarNT` / `TileEntityMachineRadarLarge`)

| Field | Normal | Large |
|---|---|---|
| `maxPower` | 100,000 HE | 100,000 HE |
| `consumption` per scan | 500 HE | 500 HE |
| `radarRange` | 1,000 | 3,000 |
| `radarBuffer` (minimum height above the radar) | 30 | 30 |
| `radarAltitude` (minimum radar Y) | 55 | 55 |
| `chunkLoadCap` / `generateChunks` | 10 / false | 10 / false |
| `maxTimer` (ping period; sound not ported) | 80 | 80 |
| `map` | 40,000 bytes = 200 × 200, height clamped 50..128 | same |
| slots | 0..7 linker, 8 screen linker, 9 battery (inert) | same |
| GUI | 176 × 184 slot view, 216 × 234 map view | same |
| redstone proximity | `15 - floor(dist / (range·√2) · 15)` | same |
| redstone tier | `blipLevel + 1` | same |
| NBT | `power`, `scanMissiles`, `scanShells`, `scanPlayers`, `smartMode`, `redMode`, `showMap`, `map` | same |

Blip levels: missile tier 0..4 → 0..4 (`radar.target.tierN`), player → 11, `IRadarDetectableNT.SPECIAL`
→ 13. Smart mode suppresses ascending missiles from the redstone output (`motionY >= 0`), exactly
`EntityMissileBaseNT.suppliesRedstone`.

### Satellites

Launch ids (`XSatelliteRegistry`): 0 SPY, 1 SCANNER, 2 RADAR, 3 DEATH_RAY, 4 XENIUM_RESONATOR,
5 RELAY, 6 MINER_ASTRO, 7 MINER_LUNAR, 8 sat_gerald (`PAYLOAD_UNKNOWN`), 9 PRECISION_LASER,
10 DETECTOR, 11 RAY_SCAN, 12 SCIENCE, 13 ASAT. `satellite:12/14/15` (science assembler, science
sensor, ASAT ammo) are parts, like the original. `SAT_ID_RANGE` = 10,000,000.

Dock: 16 slots (0..14 cargo, 15 ID chip only), request tick every 20 game ticks with the original
`totalWorldTime + BlockPos.getIdentity` phase; `satellite_part`/core is a 3 × 3 × 1 footprint,
placement offset 1.

Linker: slot 0 copies to slot 1 every tick, slot 2 gets a free random frequency in
`0..9_999_999`.

## Deviations / not ported

1. **Satellite effects**: none of the 1.7.10 satellite behaviours are ported — orbital death ray,
   precision laser, xenium resonator teleport, scanners, miners, ASAT, science lab. The data model
   (frequency, target pair, positional data, requestable slots, the `settarget`/`gettarget*`/
   `getpositiondata` commands, `onCoordAction` dispatch) is; `SatelliteBase.tryRequestItems` returns
   `false` and no cargo pod entity is spawned. The radar's height map (map recon) is ported and
   saved.
2. **Cargo pod** (`EntitySatellitePod`) is not ported, so the sat dock never receives cargo.
3. **Digamma jammer**: `HbmLivingProps.getDigamma` has no port, so `jammed` stays false; the field,
   packets and GUI wiring exist.
4. **Radar TESR / particles / sounds / dish rotation**: static cube model for `machine_radar`, no
   TESR for the radar screen or the large radar. The client rotation fields still tick. The sonar
   ping sound is not played.
5. **OpenComputers component** (`ntm_radar`) and the **RTTY** satellite commands / broadcasts are
   not ported.
6. **Radar link-launch**: the original could send a linked radar's target to a turret/missile via
   `IRadarCommandReceiver` and the map hotkeys; that interface does not exist in the port, so only
   the radar screen link is implemented. The radar linker only accepts radar screens.
7. **Battery slot**: `IBatteryItem` is not ported, so radar/large radar slot 9 is inert (same as the
   launch pads). Energy arrives through the ported power network (`IEnergyReceiver`, all sides).
8. **Metadata → item split**: the 16 `EnumSatType` values and the legacy chips are separate items
   (the port has no metadata items), ids `satellite_<name>` / original chip ids. Names, sprites and
   stack size 1 are the original ones.
9. **Satellite ID chip in the dock**: still only `sat_chip`, as the original
   `isItemValidForSlot(15)`. `SatDockEntity.launchSatellite(ItemStack)` is the port's stand-in for
   the Soyuz satellite-mode launch, which is not in this slice.
10. **Screen footprint orientation**: the 2 × 2 × 1 `radar_screen` extra cell is derived from the
    block facing (counter-clockwise), matching the original north orientation; the 3 × 3 ×
    5 large radar and the 3 × 3 × 1 dock are rotation-symmetric.
11. **Pickaxe tag**: entries are in the slice-local `data/hbm/tags/blocks/satellite_mineable.json`.
    The merge step must append `#hbm:satellite_mineable` to
    `data/minecraft/tags/blocks/mineable/pickaxe.json` (the shared tag is deliberately not edited).
12. **Lang**: fragments are in `merge/satellite/lang_<code>.json` (10 locales). Missing locale keys
    fall back to en_US; the fragments must be merged into
    `port-1.20.1/src/main/resources/assets/hbm/lang/<code>.json`.

## Recipes

Only recipes whose ingredients all exist in the port were added (exact original layouts):

| Recipe | Original | File |
|---|---|---|
| `hbm:radar_linker` | `S/C/P` = CRT display / basic circuit / steel plate | `data/hbm/recipes/radar_linker.json` |
| `hbm:sat_relay` | shapeless sat chip + duct tape + radar linker | `data/hbm/recipes/sat_relay.json` |
| `hbm:sat_designator` | `RRD/PIC/  P` = redstone, gold plate, gold ingot, advanced circuit, sat chip | `data/hbm/recipes/sat_designator.json` |
| `hbm:sat_coord` | `SII/SCA/SPP` = saturnite ingot, steel ingot, polymer plate, sat chip, advanced circuit | `data/hbm/recipes/sat_coord.json` |

Creative-only, documented rather than invented:

* `sat_chip` was the original soldering recipe (8× chip, 2× capacitor, 2× PCB, 4× fine lead wire,
  100 ticks, 100 HE) and every ingredient exists, but the existing
  `WorkshopGameTests.solderingRecipesKeepOriginalValues` asserts that the port has exactly five
  soldering recipes. The recipe is therefore left out; the merge step can add
  `data/hbm/recipes/soldering/sat_chip.json` together with that assertion.
* `machine_radar`, `machine_radar_large`, `sat_dock` were assembly-machine recipes; their inputs
  include `battery_pack` (not ported) plus motors/mechanisms that are only partly ported.
* `machine_satlinker` needs the ore dictionary group "any resistant alloy ingot" + "any plastic
  ingot"; the port has no ore dictionary groups, so the recipe cannot be expressed without changing
  its ingredients.
* `radar_screen` needs "any plastic ingot" (`crt_display`, basic circuit and steel plate exist).

## Tests

`SatelliteGameTests` (14 tests) covers: registration ids/stack sizes/description keys, block
hardness 5 / resistance 10 / loot tables / slice tag / drops, the launch registry table (ids 0..13
and legacy items), satellite/saved-data NBT and commands, the dock launch + chip link + inventory
NBT, the linker copy/randomise + NBT, the radar detection range and the 30 block buffer, the large
radar 3,000 range, the altitude (55) and power (500) gates, both redstone modes, the radar NBT
(including the 40,000 byte map), the radar screen target push, the recipe files, the menu slot
layouts and the map-view sync state.
