# Generic doors for Forge 1.20.1

## Merge

Call `com.hbm.port.block.door2.Door2Registration.register(modBus)` from the mod constructor alongside `DoorRegistration.register(modBus)`. The guarded `FMLConstructModEvent` subscriber covers the isolated worktree. Merge `lang_<code>.json` into each corresponding `assets/hbm/lang/<code>.json` and include `#hbm:doors2_mineable` in the pickaxe tag. The nine blocks share `hbm:generic_door` for core block entities. The renderer registers on the client mod bus.

## Original declarations

Each row ports `BlockDoorGeneric(Material.iron, DoorDecl.<type>)` to `GenericDoorBlock` with the indicated `DoorType`. The dimensions are width × height × depth. H/R are the exact `ModBlocks.setHardness` and `setResistance` arguments, used directly as Forge strength like `DoorRegistration`. There is no door-specific explosion override. The default step sound is stone. Both directions take the same number of ticks. The sound columns use the original `door.` keys at volume 2 and pitch 1.

| Block | Class and type | H/R | Dimensions | Offset | Ticks | Motion | Skins | Loop | Stop |
|---|---|---|---|---|---|---|---|---|---|
| `cargo_door` | `GenericDoorBlock` / `CARGO_DOOR` | 5/50 | 3×3×1 | 0 | 60 | telescoping lift | 1 | garage_move | garage_stop |
| `fire_door` | `GenericDoorBlock` / `FIRE_DOOR` | 10/1000 | 4×3×1 | 0 | 160 | lift | 5 | wghStart + alarm6 | wghStop |
| `large_vehicle_door` | `GenericDoorBlock` / `LARGE_VEHICLE_DOOR` | 10/1000 | 7×6×1 | 0 | 60 | split slide | 4 | garage_move | garage_stop |
| `qe_containment` | `GenericDoorBlock` / `QE_CONTAINMENT` | 10/1000 | 3×3×1 | 0 | 160 | lift | 3 | wgh_start | wgh_stop |
| `qe_sliding_door` | `GenericDoorBlock` / `QE_SLIDING` | 10/1000 | 2×2×1 | 0 | 10 | split slide | 5 | qe_sliding_opening | qe_sliding_opened / qe_sliding_shut |
| `round_airlock_door` | `GenericDoorBlock` / `ROUND_AIRLOCK_DOOR` | 10/1000 | 4×4×1 | 0 | 60 | split slide | 3 | garage_move | garage_stop |
| `secure_access_door` | `GenericDoorBlock` / `SECURE_ACCESS_DOOR` | 20/2000 | 5×5×1 | 0 | 120 | lift above fixed sill | 4 | garage_move | garage_stop |
| `silo_hatch` | `GenericDoorBlock` / `SILO_HATCH` | 10/100 | 5×1×5 | 2 | 60 | hinged, 3×3 opening | 0 | wgh_big_start | wgh_big_stop |
| `silo_hatch_large` | `GenericDoorBlock` / `SILO_HATCH_LARGE` | 10/100 | 7×1×7 | 3 | 60 | hinged, 5×5 opening minus corners | 0 | wgh_big_start | wgh_big_stop |

## Behavior and compatibility

- `BlockDummyable` places the core opposite the player's look direction, offset into the footprint for hatches. Parts store their index, facing and open flag. Breaking a part removes the rest without additional loot. Shapes preserve the original distinction between collision and selection, including selectable thresholds, side strips and the QE slider's thin panels.
- `TileEntityDoorGeneric` uses states 0 closed, 1 open, 2 closing and 3 opening. The core uses its open bounds during either motion. Part timings preserve the signed-range denominator, cargo's start at y = −1 and the hatch remap at tick 20. Updates are confined to the current multiblock. The original hatch loop can also touch unrelated same-ID blocks above the hatch.
- Right-click toggles when stationary. Sneak with a screwdriver to cycle skins. No keypad or GUI is required, including on secure access. The lock starts disabled. Matching key pins, `key_red` when present, and the passcode API grant access. Power tracks individual segments, uses passcode −1, opens while powered and requests closure on the last falling edge. Only hatches accept remote toggles through the port's `BombBlock` interface.
- The port follows default `ULTRA_LARP_MODE=false`. The legacy server option, lock installation items, pin-based picking and muffler integration are unavailable here. The core exposes pin and lock methods and persists lock metadata, motion, skin and active positions. Client update tags exclude the lock code. Active positions use packed longs instead of the old nested coordinate tags.
- `DoorRenderer` uses original named OBJ parts and textures with the original translations, hatch pivots and clipping limits. The item renderer cycles through skins each second. The inventory scale and offset come from `ItemRenderLibraryDoors`. Held and dropped items reuse the inventory model scale. Animation follows tick progress with partial ticks. Legacy wall-clock timing and GL lighting can differ. Dedicated-server tests do not exercise client visuals or audio.
- `fire_door.png` and the existing `block_steel.png` supply the original particle textures. There are no upper/lower panel textures. All nine OBJ files and 27 model PNGs match the originals byte for byte. The model paths are `models/pheodoors` and `models/doors` with textures under `textures/models`.
- The ten fragments contain nine names each. Missing `tile.<id>.name` translations use `en_US` verbatim. There are 6 such entries in German, 9 in French, 1 in Italian and 8 in Polish.

## Recipes

`AssemblyMachineRecipes` defines both hatches at power 100. `ass.silohatch` takes 200 ticks and `ass.silohatchlarge` takes 300. In original slot order the counts are 4/6 welded steel plates, 4/8 polymer plates, 2/2 motors, 16/16 steel bolts and 4/8 green dye. Both produce one block. The two assembly test classes now expect exactly 169 recipes and 166 available to the plates blueprint. The `plate_copper` index stays 116.

The other seven assembly recipes require missing `DURA.bolt()` (`boltDuraSteel`). Deferred recipes and bolt counts are `ass.cargodoor` 4, `ass.firedoor` 8, `ass.vehicledoor` 16, `ass.qedoor` 32, `ass.queslidingdoor` 4, `ass.roundairlock` 16 and `ass.secureaccess` 32. There are no workbench recipes for these blocks.

## Files and checks

`src/main/java/com/hbm/port/block/door2` contains `Door2Registration.java` (55 lines), `DoorItem.java` (15), `DoorRenderer.java` (265), `DoorType.java` (115), `GenericDoorBlock.java` (146), `GenericDoorEntity.java` (173) and `Doors2GameTests.java` (167). The recipe count changes touch five lines in `machine/assembly/AssemblyDataGameTests.java` and two in `machine/assembly/AssemblyGameTests.java`.

Each ID has a blockstate (7 lines), a block model (6), an item model (6) and a self-drop table (19). The pickaxe fragment has 14 lines, the two assembly recipes have 40 lines each and each locale has 11 lines. The original OBJ files contain 408 lines for cargo, 1,895 fire, 3,369 vehicle, 1,799 containment, 976 sliding, 2,844 airlock, 2,163 secure, 344 hatch and 576 large hatch. The 28 new PNG files are binary.

`Doors2GameTests` runs nine individual door contracts and one assembly recipe test. The contracts cover placement obstruction, rotation, core lookup, drops, strength, skins, lock persistence, keys, travel timing, collision, redstone, remote eligibility and teardown. Run `./gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`. On this host `JAVA_TOOL_OPTIONS=-Djava.net.preferIPv4Stack=true` avoids Gradle worker loopback failures. See `TEST_OUTPUT.txt` for the final invocation.

The packaged JAR was checked against the 1.7.10 source files for all nine models, 27 skin and hatch textures, both particle textures and all 12 referenced sound events. All 4,928 OBJ triangles have valid position, UV and normal indices. The first run completed 1,594 tests with only `fragmentcoverage` failing on a previously merged translation. Independent edits appeared in `merge/assets2`, `AssetGapContentGameTests.java` and `LaunchTableGameTests.java` during this task. Those files are outside the door changes.

The final build produced the JAR. Both subsequent fresh-world GameTest runs finished with 1,593 of 1,594 passing. The only failure on both was `custommissilefliesanddetonateswiththewarhead`. `fragmentcoverage` passed on both runs. All ten door tests passed on every run. The combined Gradle invocation exited with failure because of the missile test.
