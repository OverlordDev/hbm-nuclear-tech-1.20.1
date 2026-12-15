# Doors and security, Forge 1.20.1

## Merge

Add `com.hbm.port.block.door3.Door3Registration.register(modBus);` alongside the existing `Door2Registration.register(modBus);` call in the mod constructor. The guarded `FMLConstructModEvent` subscriber registers the four new standalone blocks in this worktree. The five new `DoorType` entries use `Door2Registration`, `hbm:generic_door` and `DoorRenderer`. Merge each `lang_<code>.json` into the matching `assets/hbm/lang/<code>.json` and add `#hbm:doors3_mineable` to the pickaxe block tag. The worktree leaves the constructor and locale files to the merger.

## Original declarations and mechanics

The table uses width × height × depth. H/R are the `ModBlocks` hardness and explosion resistance arguments, passed directly to Forge strength per the other door ports. All nine use the default stone step sound. No block overrides explosion resistance. Travel times apply in both directions.

| ID | Original → Forge class | H/R | Size | Ticks | Behavior |
|---|---|---|---|---|---|
| `cargo_elevator` | `BlockCargoElevator` → `CargoElevator` + `ElevatorEntity` | 5/10 | 3×N×3 | 10 per block | Offset 1, 3×1×3 per layer. Use another elevator to extend, or click to reverse the target. Aligned stacks merge. Four ¼-block guides and a ¼-block moving platform. |
| `seal_controller` | `BlockSeal` → `SealController` | 10/100 | 1×1×1 | instant | Checks square perimeters behind the facing, radius 1 through 6 in ascending order. Click, remote or rising redstone edge toggles. |
| `seal_frame` | `BlockGeneric` → `Block` | 10/100 | 1×1×1 | static | Forms 3×3 through 13×13 horizontal rings with controllers. |
| `seal_hatch` | `BlockHatch` → `SealHatch` + `Cell` | ∞/∞ | 1×1×1 | instant | Hidden from creative. Fills air in 1×1 through 11×11 interiors. Any hatch means closed. Opening removes only hatches. Invalid controller or frame clears each cell on tick. |
| `sliding_blast_door` | `BlockDoorGeneric.SLIDE_DOOR` → `GenericDoorBlock` | 10/750 | 7×4×1 | 24 | Two skins, lock rotation and split leaves, five moving columns, ½-block lintel. |
| `sliding_seal_door` | `BlockDoorGeneric.SLIDING_SEAL_DOOR` → `GenericDoorBlock` | 10/1000 | 1×2×1 | 20 | Three skins, lateral slide, ¼-block selection, no open collision. Single-column range changes the upper cell on the first tick. |
| `transition_seal` | `BlockDoorGeneric.TRANSITION_SEAL` → `GenericDoorBlock.Transition` | 10/1000 | 26×24×1 | 480 | 624 cells, 20×20 opening at x −9…10 and y 2…21. The core also uses open bounds during movement and while open. No skins. |
| `vault_door` | `BlockDoorGeneric.VAULT_DOOR` → `GenericDoorBlock` | 10/1000 | 5×5×2 envelope | 120 | 5×5×1 face plus 5×1×1 rear sill. 3×3 opening. Pull one block then roll five. Seven label/finish pairs. |
| `water_door` | `BlockDoorGeneric.WATER_DOOR` → `GenericDoorBlock` | 5/50 | 3×3×1 | 60 | Two skins, retract bolts then swing 120°. Signed range −3 uses denominator 4 over ticks 35–40. Closed depth ¼, open lintel 0.15. |

The five generic doors share the original stationary toggle, passcode and pin-key checks, redstone tracking by segment, power lock and last falling edge. Only the controller accepts remote triggering here. Sneak with a screwdriver to cycle available skins. All generic doors use offset zero. Any part dismantles the structure with one drop. The elevator returns one item per layer in stacks of at most 64. Frame, controller and hatch have ordinary self-drop tables. Orphaned hatch removal produces no loot. Elevator and silo assembly have no passcodes. The elevator does not respond to ordinary redstone.

The sliding blast door uses both `door.sliding_door_opening` loops and `sliding_door_opened` or `sliding_door_shut`. The sliding seal uses `sliding_seal_open` and `sliding_seal_stop`. Water uses `lever`, `wgh_big_start` and `wgh_big_stop`. These sound events use volume 2. Transition uses `door.TransitionSealOpen` at volume 6 in both directions. Vault plays `block.vaultScrapeNew` at opening tick 0 and closing tick 30 and `block.vaultThudNew` at ticks 45 through 115 in steps of ten at volume 1. Pitch is 1. The elevator and silo blocks have no movement sounds.

## Recipes and compatibility

`AssemblyMachineRecipes` supplies seven one-block outputs at power 100. Frame and controller take 100 ticks, sliding blast, sliding seal and water take 200, vault takes 600 and transition takes 1200. The two rubber options are `ingot_rubber` and `ingot_biorubber`. Durasteel bolts use the Watz registration. The two assembly test classes now require 184 recipes and 181 in the plates pool. The sorted copper plate index stays 124.

`CraftingManager` defines three cargo elevators from `GGG / SPS` with steel grates, steel ingots and `part_generic.PISTON_HYDRAULIC`. The hydraulic piston is missing, so this recipe is deferred. The internal hatch has no recipe.

The existing generic framework implements the default server configuration. Legacy optional strict redstone mode, lock installation and picking, mufflers and the radio function registry are absent. `ElevatorEntity.setExtension(int)` exposes the bounded target. Forge uses per-cell clip and selection shapes in place of the old whole-elevator line overlay. Updates synchronize changes and use three client interpolation steps while moving. Generic animation follows ticks and partial ticks. The transition renderer samples the original 577 matrices per channel over the 480-tick travel and interpolates matrices. A dedicated server does not verify client appearance or audio playback.

## Files and checks

Under `src/main/java/com/hbm/port`, line counts include the complete resulting files.

| Directory | Files and lines |
|---|---|
| `block/door2` | `Door2Registration.java` 48, `DoorItem.java` 15, `DoorRenderer.java` 401, `DoorType.java` 138, `GenericDoorBlock.java` 154, `GenericDoorEntity.java` 181, `TransitionModel.java` 98, `Doors3GameTests.java` 213 |
| `block/door3` | `Door3Registration.java` 58, `CargoElevator.java` 166, `ElevatorEntity.java` 95, `SealController.java` 88, `SealHatch.java` 44 |
| `machine/assembly` | `AssemblyDataGameTests.java` 223, `AssemblyGameTests.java` 441 |

Each ID has a blockstate (7 lines, controller 20), block model (6, controller 8), item model (6 for entity models, 3 for the controller, frame, hatch and transition), and 19-line loot table. `doors3_mineable.json` has 14 lines. Assembly JSONs have 28 lines for frame and water, 34 for controller, 40 for sliding seal and 51 each for sliding blast, vault and transition. Ten locale fragments contain 11 lines each. Original English fills absent German (2), French (6), Italian (1) and Polish (3) entries.

The 25 new binary PNGs, `machines/elevator.obj` (584 lines), `pheodoors/blast_door.obj` (2429), `seal_door.obj` (569), `vault_door.obj` (3786), `water_door.obj` (4254) and `doors/seal.dae` (2044) match the originals byte for byte. All 4108 OBJ and 9888 Collada triangles have valid attribute indices. Existing block steel and concrete textures also match. All 54 added JSON files parse.

`Doors3GameTests` contains five door contracts, three frame/controller/hatch tests, one elevator test and one test covering all seven recipes. `TEST_OUTPUT.txt` records the combined Gradle run after removal of `run/world` with `JAVA_TOOL_OPTIONS=-Djava.net.preferIPv4Stack=true`.

All 1,960 required tests passed on both server runs. The first shell timed out while saving worlds. The clean rerun of `.\gradlew.bat build runGameTestServer --console=plain` exited 0 with `BUILD SUCCESSFUL in 12m 1s` (log lines 221 and 237). Both built JARs contain byte-identical copies of all 75 added runtime resources. The packaged sound catalog contains all 11 referenced legacy events. `git diff --check` passed.
