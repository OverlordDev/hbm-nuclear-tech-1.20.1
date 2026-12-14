# Sound port for Forge 1.20.1

The original has 345 events and 524 OGGs. The port grew from 26 to 362 events and from 29 to 525 OGGs. The merge keeps all 26 port definitions, including nine shared keys, and imports 336 definitions with the original categories, lists, order and stream flags. It adds 496 binary files, including the original unreferenced clips. The original catalog has no subtitles.

## Playback

Java paths are relative to `src/main/java/com/hbm/port/`. All four calls broadcast from the server.

| Port file and line | Trigger | Original key | Volume / pitch | Original file and line |
|---|---|---|---|---|
| `machine/press/PressEntity.java:94` | Stamp reaches full travel | `block.pressOperate` | 1.5 / 1 | `TileEntityMachinePress.java:100` |
| `material/medical/RadAwayItem.java:36` | Use any RadAway variant | `item.radaway` | 1 / 1 | `ItemSimpleConsumable.java:87` |
| `radiation/DosimeterItem.java:22` | Request a dosimeter reading | `item.techBoop` | 1 / 1 | `ItemDosimeter.java:55` |
| `item/bobmazon/BobmazonCrateEntity.java:82` | Delivery crate lands | `entity.oldExplosion` | 10 / 0.5 to <0.6 | `EntityBobmazon.java:46` |

## Runtime compatibility and merge

- Keep the `processResources` changes in `build.gradle`. Minecraft rejects uppercase resource locations. The source catalog and helper API preserve exact keys. The build retains the 138 lowercase IDs and maps 224 mixed-case keys to `legacy/` plus the lowercase key. Eleven would collide with existing keys under simple lowercasing. The generated JSON carries the original spelling in `legacyKey`.
- The build lowercases OGG paths and qualifies sound names with `hbm:`. Windows shares `entity/ufoBlast.ogg` with the byte-identical existing `entity/ufoblast.ogg`. The 509 distinct source references resolve to 508 packaged paths. Both events have separate registrations.
- `HbmSounds` registers 355 events and looks up seven owned by Door, Centrifuge, Cyclotron and NukeBomb2 registrations. At merge, call `SoundRegistration.register(modBus)` in the mod constructor and remove the temporary construct subscriber and its imports. The guard allows both entry points during integration.

## Verification

The source catalog matched the original overlaid with the prior port definitions. Both built JARs contained all referenced paths. A byte comparison against the release JAR verified all 524 original recordings. A separate comparison verified every category, variant, path and stream flag after resource processing.

`SoundGameTests` checks registry identity for every key, every referenced resource, the exact count and sample categories and paths. See `TEST_OUTPUT.txt` for the clean-world `gradlew.bat build runGameTestServer --console=plain` run. Client playback was not auditioned.

All 1,492 required tests passed on the final run. Two changes outside sounds addressed first-run failures. `IndustrialGameTests` schedules the hydrotreater checks on an even world tick because calling the machine twice cannot advance world time. The vanilla pickaxe tag no longer includes `#hbm:depth_pickaxe`, restoring the local-only membership required by `DepthGameTests`. Review these separately at merge. `fuseValuesAndTriggersMatchOriginal` failed on the second run and passed on the first and final runs without edits.
