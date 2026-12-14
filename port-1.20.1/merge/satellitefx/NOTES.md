# Satellite effects slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.satellite`.

Source classes: `com.hbm.saveddata.satellites.SatelliteDeathRay`, `SatellitePrecisionLaser`,
`SatelliteMiner`, `SatelliteLunarMiner`, `SatelliteASAT`, `SatelliteDetector`, `SatelliteMapper`,
`SatelliteScanner`, `SatelliteScience`, `SatelliteRelay`, `SatelliteResonator`,
`SatelliteHorizons`, `SatelliteBase`, `XSatelliteRegistry`; `com.hbm.itempool.ItemPool` /
`ItemPoolsSatellite` (satellite pools); `com.hbm.entity.logic.EntityDeathBlast`,
`com.hbm.entity.missile.EntitySatellitePod`; `com.hbm.tileentity.machine.TileEntityMachineSatLink`
(command surface).

## Files

New (all under `port-1.20.1/src/main/java/com/hbm/port/machine/satellite`):

- `SatelliteDeathRay.java` - `CHARGE_TIME = 5 * 60 * 20`, `lastShot` NBT, `fire`/`canfire`,
  coord action, `SatelliteDeathBlastEntity` at `getHeightValue(x, z)`.
- `SatellitePrecisionLaser.java` - `CHARGE_TIME = 5 * 20`, `MAX_TARGET_RANGE = 1_000`,
  `lastShot`/`targetedEntity` NBT, `fire`/`canfire`/`setentitytarget`, 5 block explosion with
  `1_000F` smooth damage.
- `SatelliteMiner.java` / `SatelliteLunarMiner.java` - `SPEED = 1D / (15 * 60 * 20)`, `progress`
  NBT, 10..15 stacks per cycle, original class-to-pool registration.
- `SatelliteASAT.java` - `missilesLoaded` NBT, +2 per ammo delivery clamped 0..4,
  `getmissilecount`, `fire <positionData>` with the original 50% roll or exact-position hit.
- `SatelliteDetector.java` - static burst list, 300/10/1200 tick lifetimes, 10,000/2,500/500
  inaccuracy, `survey`/`count`/`gettype`/`getposition`.
- `SatelliteMapper.java` - `targetloaded`, `getsmog`, `spotplayers`, `findplayer`, 250 block range.
- `SatelliteScanner.java` - original marker satellite (the 1.7.10 class had no logic).
- `SatelliteScience.java` - `COOLDOWN = 15 * 60 * 20`, `SENSOR_DURATION = 100 * 60 * 60 * 20`,
  sensor relay, drive pair, assembler counters/queue and the full original NBT.
- `SatelliteRelay.java` - marker; see the RTTY deviation below.
- `SatelliteResonator.java` - `XEN_RELAY` teleport with the original two portal sounds and y
  resolution.
- `SatelliteHorizons.java` - one-shot `used` flag, `sat_gerald` line, original NBT quirk.
- `SatelliteDriveType.java` - the eleven `EnumDriveType` values with the original ordinals.
- `SatelliteCargo.java` - the two original miner pools with weights and stack ranges.
- `SatelliteControl.java` - server-authoritative command / coordinate-action API.
- `SatelliteFxRegistration.java` - `entity_laser_blast` and `entity_miner_lander`.
- `SatelliteFxEvents.java` - the original per-world satellite tick (`onUpdateTick`, `isDirty`,
  detector `updateSystem`).
- `SatelliteDeathBlastEntity.java` - the 60-tick death blast delay.
- `SatelliteCargoPodEntity.java` - the cargo lander of `tryRequestItems`.
- `SatelliteFxGameTests.java` - 13 game tests.

Modified (effect wiring only):

- `SatelliteBase.java` - `getInfo(Level)`, the drive pair + NBT, real `tryRequestItems`.
- `SatelliteRegistry.java` - per-id effect classes, `createFromType`, `idOf`,
  `getFreqFromTargetId`.
- `SatelliteRegistration.java` - one line: `SatelliteFxRegistration.register(modBus)`.
- `SatDockEntity.java` - `sendCommand` / `coordinateAction` terminal API; javadoc.
- `SatelliteCoordsMessage.java` / `SatDesignatorItem.java` - route the click through
  `SatelliteControl` so the orbit data is marked dirty like the original terminal did.
- `RadarEntity.java` - the original 20-tick MEDIUM detector burst report (javadoc).
- `NukeExplosion.java` - the original HIGH detector burst report at ray creation (javadoc).

New assets: `build_satellitefx_lang.py` and `merge/satellitefx/lang_<code>.json` (ten locales).
The same `merge/satellitefx` tree is written below `port-1.20.1/merge/` for slice consistency.

## Effect table

| id | class | `getType()` | original values |
| -- | ----- | ----------- | --------------- |
| 0 | Mapper | `NOT_A_SPY_SATELLITE_:)` | player search 250 blocks; smog at y 255 |
| 1 | Scanner | `DEPTH_SCANNER` | marker (no command handler in 1.7.10) |
| 2 | `SatelliteBase` | `LEO_RADAR` | out of this slice (`SatelliteRadar` cache) |
| 3 | DeathRay | `ORBITAL_FUN_PLATFORM_:)` | charge 6,000 ticks; 60 tick delay; `statFacNoRad(40)` = strength 80, length 40, no fallout |
| 4 | Resonator | `XEN_RELAY` | teleport, `y < 0` -> surface height |
| 5 | Relay | `DIMENSIONAL_RELAY` | RTTY relay (unported system) |
| 6 | Miner | `ASTEROID_MINER` | 1 / 18,000 per tick; 10 + rand(6) stacks; 26 entry pool |
| 7 | LunarMiner | `LUNAR_MINER` | same cycle; 7 entry lunar pool |
| 8 | Horizons | `PAYLOAD_UNKNOWN` | one shot, untrackable |
| 9 | PrecisionLaser | `ORBITAL_TATOO_REMOVER` | charge 100 ticks; range 1,000; size 5; 1,000 damage; node dist 1 |
| 10 | Detector | `UWB_EMISSION_DETECTOR` | 300 / 10 / 1,200 tick lifetimes; 10,000 / 2,500 / 500 inaccuracy |
| 11 | `SatelliteBase` | `NB_RAY_SCANNER` | out of this slice (`SatelliteRayScan` map) |
| 12 | Science | `SCIENCE_PROBE` | data cooldown 18,000; sensor relay 7,200,000 ticks |
| 13 | ASAT | `ORBITAL_MISSILE_PLATFORM` | +2 missiles per ammo, clamp 0..4; 50% hit roll |

Miner pools (`SatelliteCargo`, weights and min/max stack sizes copied from
`ItemPoolsSatellite`):

- ASTRO: aluminium 3 (10), iron 3 (10), titanium 2 (8), tungsten crystal 2 (7), coal 4 (15),
  uranium 2 (5), plutonium 1 (5), thorium 2 (7), desh mix 3 (5), diamond 2 (7), redstone 5 (15),
  nitan mix 2 (5), power 2 (5), copper 5 (15), lead 3 (10), fluorite 4 (15), lapis 4 (10),
  aluminium crystal 1 (5), gold crystal 1 (5), phosphorus crystal 1 (10), diamond gravel 1 (3),
  uranium crystal 1 (3), plutonium crystal 1 (3), trixite 1 (1), starmetal 1 (1), lithium crystal 2 (4).
- LUNAR: moon turf 48 (5), 32 (7), 16 (5), lithium powder 3 (5), iron powder 3 (5),
  iron crystal 1 (1), lithium crystal 1 (1).

## Input paths

1.7.10 had four input paths: the `sat_designator` ray trace, the `sat_coord` GUI, the tracking
radar's `sat_relay` slot, and the `TileEntityMachineSatLink` RoR/OpenComputers `tx`/`txrx`
functions. The first two are ported and now both route through
`SatelliteControl.coordinateAction`, which reaches `onCoordAction` for the death ray, precision
laser, resonator and Horizons. The radar relay slot and the sat-link tower are not in this slice,
so `SatelliteControl.command(Level, freq|satellite, String...)` is the documented server-authoritative
replacement; `SatDockEntity.sendCommand(String...)` and
`SatDockEntity.coordinateAction(Player, int, int, int)` call it with the dock's chip frequency.
No client packet is added because there is no ported satellite terminal GUI.

## Deviations and skipped systems

- **Death ray visuals.** `RenderDeathBlast` (sky beam) and `AuxParticlePacketNT("muke")` are client
  code outside this slice. The server effect is complete; the sound and a vanilla explosion emitter
  particle remain, and the entity renders nothing.
- **Precision laser visuals/armor.** `EntityOrbitalLaser` called `ExplosionVNT.explode()` in the same
  statement that spawned it, so the port calls the explosion directly (no 5-tick entity). The
  original `setupPiercing(50F, 0.5F)` and `LASER` damage class only feed the unported armor DT/DR
  pipeline; damage (`1_000 * (1 - distanceScaled)`), the `density < 0.125` cut-off, size 5 and the
  `1 / size` drop chance are exact. The weapon SFX particle becomes the port's generic explosion
  sound/particle.
- **Relay.** `RTTYSystem` is not ported, so `relay <dim> <chan> <msg...>` has no destination and the
  command handler stays empty. The command name and type line are kept.
- **Horizons.** `EntityTom`, `EntityTomBlast` and `EntityCloudTom` are not ported, so `fire` consumes
  the one-shot flag, marks the orbit data dirty and broadcasts the original red chat line, but spawns
  no payload. The two `triggerAchievement` calls have no port counterpart. The original NBT handlers
  wrote/read only `used` without calling `super`; that quirk is reproduced.
- **ASAT visuals.** `ASATCreator.composeEffect` was a client sky-debris packet; `asatEffect` is a
  documented no-op. Satellite removal and the missile accounting are complete.
- **Science.** The drive items and `SpaceAssemblerRecipes` are not ported. The `EnumDriveType`
  ordinals are ported (`SatelliteDriveType`), so the flight-data cooldown, sensor relay and
  `hasData`/`getOutputData` behave like the original; the assembler production branch is skipped
  because it needs recipe outputs, and a task restored from NBT uses the original null-recipe
  fallback duration `1`. Counters, progress and `taskCount`/`task<i>` round-trip.
- **Scanner.** The 1.7.10 class was a marker; the depth scan lived in the unported satellite GUI.
- **Radar / ray-scan satellites.** Registry ids 2 and 11 stay plain `SatelliteBase` instances; their
  command handlers read the radar target cache and the ray-event map, which are outside this slice.
- **Detector reporters.** The ported nuke explosion now reports the original HIGH burst when it
  builds its ray, and the ported radar reports the original MEDIUM burst on its 20-tick gate. The
  landmine/grenade/particle-accelerator reporters are in unported classes and are not wired.
- **Mapper substitutions.** `chunkExists` -> `Level.hasChunk`, `getHeightValue` ->
  `MOTION_BLOCKING` heightmap, `getCommandSenderName` -> `getScoreboardName`.
- **Indexed replies.** `IRORInteractive.parseInt` threw on bad input and the RTTY terminal turned
  that into an error reply. With no ROR system, an invalid detector/mapper index replies with an
  empty string instead.
- **`getInfo`.** The original returned `IChatComponent[]` with null padding; the port returns a
  `List<Component>` with the null entries omitted.
- **Miner NEI lookup.** `SatelliteMiner.getCargoForItem` is omitted; its only caller is the unported
  NEI satellite handler. `registerCargo`/`getCargo` and the two pool names are kept.
- **Cargo pod.** Legs animation, the `state` NBT field and the shoot-down explosion
  (`ExplosionLarge.spawnShrapnelShower`) are omitted; the descent, braking, 100-tick timer, dock
  insertion and drop of leftovers are ported. After unloading the pod is discarded instead of
  ascending to y 300.
- **RTTY messages.** `SatelliteBase.onOrbit`'s "Established connection ..." broadcast and the relay
  command have no ported RTTY system and do not send anything.

## Merge notes

- Append `merge/satellitefx/lang_*.json` to `assets/hbm/lang/*.json`; `satellite.*` did not exist in
  the port before this slice. 69 values fall back to en_US: six locales never translated these keys,
  ja_JP is missing `minerprogress`/`missilesLoaded` and uk_UA is missing `missilesLoaded`
  (see `lang_fallback_report.txt`).
- `SatelliteRegistration.register` now also calls `SatelliteFxRegistration.register`; `HbmPort` is
  not edited.
- No recipes were added or changed.

## Tests

`SatelliteFxGameTests` (13 tests): id/class table and `isTrackable`, death ray charge/delay/blast
strength/entity damage/block damage/NBT, precision laser charge/range/1,000 damage/NBT, both miner
pools at 18,000 ticks, cargo pod dock delivery, ASAT ammo clamp/hit/removal, detector lifetimes and
inaccuracy and replies, mapper chunk/smog/player replies, science cooldowns/sensor/drive/NBT,
Horizons one-shot/NBT quirk, resonator target height/teleport gate, the dock command API, and the
per-world satellite tick pass.

Full run: `.\gradlew.bat build runGameTestServer --console=plain` - 1,359 game tests, all passed
(1,346 before this slice). See `TEST_OUTPUT.txt`.
