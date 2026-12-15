# Machines 7 port

This merge contains six Forge 1.20.1 machines from the original HBM 1.7.10 sources.

## Ported blocks

| Block | Original values and mechanics |
| --- | --- |
| `machine_conveyor_press` | Strength 5, resistance 10, stone sound, no light. Three-block vertical press. Uses one stamp, 50,000 HE capacity, 100 HE per 0.125 extension or retraction tick, five-tick pause, exact-one-item moving conveyor input, and one stamp damage per completed stroke. |
| `machine_siren` | Strength 5, resistance 10, stone sound, no light. Manual cassette slot accepts any item. Automation inserts nothing. LOOP follows redstone. PASS and SOUND trigger on a rising edge. Track title, type, color, volume, and sound keys are ported. |
| `machine_storage_drum` | Strength 5, resistance 10, stone sound, no light. Twenty-four single slots, 16,000 mB waste liquid tank, 16,000 mB waste gas tank. Per-tick decay probabilities are 1/216,000 for long waste and 1/18,000 for short waste. Radiation contamination and automation rules are ported. |
| `machine_supercomputer` | Strength 5, resistance 30, stone sound, no light. Five original footprint boxes, offset 8, five port positions, eight slots, 4,000 mB starting tanks, recipe-based tank sizing, and recipe power limit of recipe power times 100. Sixteen drive recipes preserve durations, power, fluid values, output amounts, and chances. |
| `machine_tape_drive` | Strength 5, resistance 10, stone sound, no light. Twelve single slots. Empty drives show the original empty indicator and are not extracted by automation. Satellite exchange checks every ten ticks and consumes the first compatible drive. |
| `piston_inserter` | Strength 5, resistance 10, stone sound, no light. Deprecated machine omitted from the creative tab. Twenty-five-tick extension, five-tick pause, twenty-five-tick retraction, rising-edge trigger only, obstruction check, and two-block target are ported. Graphite channel insertion preserves direction metadata behavior. |

## Port decisions and deviations

The original satellite link tile entity is outside this port slice. The tape drive uses the existing `SatDockEntity.linkedSatellite()` and `SatellitePartEntity.coreEntity()` path for the same ten-tick drive exchange. `SatLinkerEntity` was not used because it is the separate chip-copying machine.

The original graphite `Channel` class is package-private even though `insertItem` is public. The inserter calls that API through a narrowly scoped reflection adapter so unrelated port files do not require access changes.

The original `blueprint_folder` item has no port equivalent. The two blueprint-folder computer outputs are omitted. The remaining sixteen drive recipes are present.

The original conveyor press recipe requires the regular `conveyor_wand`, which is not ported. The original supercomputer assembly recipe requires the original copper pipe entry, which is not available under the ported item registry. Those recipes are omitted instead of receiving invented substitutes. Siren, storage drum, and tape-drive recipes are included.

Siren updates go to clients tracking the block entity. The original 1,500-block packet radius is therefore not guaranteed. The client uses the original distance curve `max(0, 2 - 2 * distance / volume)`. All twenty legacy track keys resolve in the port sound catalog.

The four screens share a menu. The computer selector cycles recipes with left and right click. Blueprint discovery and restricted mode are absent. The renderer uses original OBJ groups but omits held-item visuals and some interpolation. Client rendering and playback have not been tested in game. Inventories use 1.20.1 item NBT with separate registry IDs for the 11 drives and 20 cassettes. No legacy world conversion is included.

Drum decay values are per-tick probability denominators, not fixed completion times. Tiny stacks use 21,600 and 1,800. The original short-waste yield lookup uses the long metadata modulus. Isotope conversions require both registered items. The port uses the original defaults without the legacy configuration options. Excess liquid and gas are clamped by the port tanks.

The 381-cell computer uses five ports at local (0,0,8), (±1,0,7), and (±1,0,5). Capacity is at least stored HE and 100,000 HE. A selected recipe contributes 100 times its HE/t. Each recipe fluid uses at least 4,000 mB, its current fill and twice its batch volume. The following triplets use 10,000 HE/t and 16,000 mB per operation. Water yields spent steam, cold perfluoromethyl yields perfluoromethyl, and helium-4 yields no exhaust.

| Operation | Water ticks / success | Cold PFM ticks / success | Helium ticks / success |
| --- | --- | --- | --- |
| Flight simulation | 18,000 / 95% | 3,000 / 50% | 1,200 / 25% |
| Particle simulation | 18,000 / 95% | 3,000 / 50% | 1,200 / 25% |
| Flight data | 36,000 / 99% | 18,000 / 95% | 2,400 / 90% |
| Orbit data | 72,000 / 75% | 36,000 / 65% | 6,000 / 50% |

Copy operations use 18,000 ticks at 10,000 HE/t for two drives with 95%, 95% and 75% success for flight simulation, particle simulation and processed flight data. Failed rolls produce broken drives. Klaus consumes three stacks of 64 empty disks and 1,000,000 mB water over 72,000 ticks at 5,000,000 HE/t and yields one Klaus and 1,000 mB slop.

## Files

The 14 Java files under `src/main/java/com/hbm/port/block/machines7` total 1,459 lines. All 27 PNG files and five OBJ files matched original SHA-256 digests. The 69 JSON files include 10 locale fragments. Merge each fragment into its corresponding locale and include `#hbm:machines7_mineable` in the shared pickaxe tag. Registration is automatic via `FMLConstructModEvent` and guarded against duplicate calls.

## Verification

Compilation and packaging succeeded with deprecation warnings. Both JARs contain all 91 new resources and 30 machines7 classes. All 69 JSON files parsed successfully. Each locale fragment contains 37 entries.

Both runs of `.\gradlew.bat build runGameTestServer --console=plain` started after deleting `run/world`. Both exited with code 1. `TEST_OUTPUT.txt` contains both complete logs.

| Run | Duration | Tests completed | Machines7 passed | Required failures |
| --- | --- | --- | --- | --- |
| First | 9m 21s | 1,980 | 9/9 | `nukeentitiesbecomevisibleafterthechunkticks`, `landminetriggersonlywhenprimed` |
| Fresh-world retry | 7m 9s | 1,980 | 9/9 | `nukeentitiesbecomevisibleafterthechunkticks` |

The landmine test passed on retry. Both runs reported zero explosions and zero clouds before the machines7 batch started (log lines 249 and 465). The committed `merge/watz1/TEST_OUTPUT.txt` already records the identical failure at line 165. Its cause remains unresolved. No existing tests were changed.
