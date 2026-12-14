# Compact missile launcher slice - port notes

## Scope and sources

Ported from the original 1.7.10 sources (read-only reference):

- `src/main/java/com/hbm/blocks/bomb/CompactLauncher.java` (175 lines)
- `src/main/java/com/hbm/tileentity/bomb/TileEntityCompactLauncher.java` (693 lines, entity id 551)
- `src/main/java/com/hbm/inventory/container/ContainerCompactLauncher.java` (79 lines)
- `src/main/java/com/hbm/inventory/gui/GUIMachineCompactLauncher.java` (122 lines)
- `src/main/java/com/hbm/render/tileentity/RenderCompactLauncher.java` (48 lines, not ported)
- `src/main/java/com/hbm/blocks/machine/DummyBlockMachine.java`, `DummyOldBase.java` (dummy behaviour)
- `src/main/java/com/hbm/blocks/ModBlocks.java` lines 2095, 2361-2362 (`compact_launcher`,
  `dummy_plate_compact_launcher`, `dummy_port_compact_launcher`, both dummies `block_steel`)
- `src/main/java/com/hbm/handler/nei/ConstructionHandler.java` lines 56-59 (the construction recipe)
- `src/main/resources/assets/hbm/lang/*.lang` (`tile.compact_launcher.name`,
  `container.compactLauncher`)
- `src/main/resources/assets/hbm/textures/blocks/compact_launcher.png` (16 x 16),
  `textures/gui/weapon/gui_launch_table_small.png` (256 x 256)

All Java files are in `port-1.20.1/src/main/java/com/hbm/port/missile/assembly/` unless stated
otherwise.

## Files added

| File | Purpose |
| --- | --- |
| `CompactLauncherRegistration.java` | Deferred registers: `compact_launcher`, `compact_launcher_part`, the block item, the block entity type, the menu; creative tab entry; client screen hook; `register(IEventBus)`. |
| `CompactLauncherBlock.java` | 3 x 3 placement, the original obstruction test, the eight cell fan-out in the original order, the GUI open and the contents drop. |
| `CompactLauncherPartBlock.java` | One of the eight footprint cells: `part` index 0..7, original port/plate box per index, forwards right clicks to the core, destroys the core when broken. |
| `CompactLauncherEntity.java` | Eight slots, 100,000 HE buffer, two 25,000 mB tanks, 25,000 mB solid buffer, fuel states, designator launch, target scattering, NBT, menu data. |
| `CompactLauncherMenu.java` | Original slot coordinates, shift-click ranges, `ContainerData` mirror. |
| `CompactLauncherScreen.java` | 176 x 222, original `gui_launch_table_small.png`, power/solid/tank gauges and state markers. |
| `CompactLauncherClient.java` | Screen registration. |
| `CompactLauncherGameTests.java` | Seven contract tests. |
| `assets/hbm/textures/block/compact_launcher.png` | Original block texture, unchanged (16 x 16). |
| `assets/hbm/textures/gui/gui_launch_table_small.png` | Original 256 x 256 GUI texture, unchanged. |
| `assets/hbm/blockstates/compact_launcher.json`, `models/block/compact_launcher.json`, `models/item/compact_launcher.json` | Cube model using the original texture. |
| `assets/hbm/blockstates/compact_launcher_part.json`, `models/block/compact_launcher_part.json` | Eight `part=` variants, original `block_steel` texture. |
| `data/hbm/loot_tables/blocks/compact_launcher.json` | Block self-drop. |
| `data/hbm/tags/blocks/compactlauncher_pickaxe.json` | Slice-local pickaxe tag (see 18). |
| `merge/compact/lang_<code>.json` | Ten lang fragments (2 keys each). |
| `merge/compact/build_assets.py`, `build_lang.py` | Generators of the resources and the lang fragments (UTF-8). |
| `merge/compact/TEST_OUTPUT.txt` | Verified build/test tail. |

Only one existing file was touched, additively: `MissileAssemblyRegistration.register` gained the
single line `CompactLauncherRegistration.register(modBus);`.

## Launcher values (transferred exactly)

| Value | Original | Port |
| --- | --- | --- |
| Block id / material | `compact_launcher`, iron | same |
| Hardness / resistance | 5.0 / 10.0 | `strength(5.0F, 10.0F)` |
| Footprint | 3 x 3 at the block's y, 9 cells | same (core + 8 parts) |
| Port cells | diagonals `(+1,+1)`, `(+1,-1)`, `(-1,-1)`, `(-1,+1)`, full cubes | part indices 0, 2, 4, 6 |
| Plate cells | edges `(+1,0)`, `(0,-1)`, `(-1,0)`, `(0,+1)`, zero-height box at `y+1` | part indices 1, 3, 5, 7 |
| Core collision | zero-height box at `y+1` (`setBlockBounds(0,1,0,1,1,1)`) | one pixel top plate, top at `y+1` |
| Obstruction test | all eight cells must be replaceable, otherwise the core is destroyed again | same |
| Slots | 0 missile, 1 designator, 2 fuel in, 3 oxidizer in, 4 solid fuel, 5 battery, 6 fuel out, 7 oxidizer out | same |
| Slot coordinates | 26,36 / 26,72 / 116,72 / 134,72 / 152,90 / 116,108 / 116,90 / 134,90 | same |
| Player inventory | 8,140 (3 x 9) and 8,198 (hotbar) | same |
| GUI size | 176 x 222 | same |
| Power buffer | 100,000 HE (`maxPower`) | `MAX_POWER = 100_000` |
| Launch cost / threshold | `maxPower * 0.75` = 75,000 HE | `LAUNCH_POWER = 75_000` |
| Liquid tanks | 2 x 25,000 mB (`FluidTank(Fluids.NONE, 25000)`) | 2 x 25,000 mB |
| Solid buffer | 25,000 mB (`maxSolid`) | `MAX_SOLID = 25_000` |
| Solid per item | 250 mB per `rocket_fuel`, gated by `solid + 250 <= maxSolid` | `SOLID_PER_ROCKET_FUEL = 250` |
| Tank loading | `tanks[0].loadTank(2, 6, slots)`, `tanks[1].loadTank(3, 7, slots)` | same through `FluidContainerRegistry` |
| Battery charging | `Library.chargeTEFromItems(slots, 5, power, maxPower)` | omitted (no `IBatteryItem`) |
| Missile gate | `fuselage.top == PartSize.SIZE_10` | `MISSILE_SIZE = PartSize.SIZE_10` |
| Redstone | `x,z` in `[-1,1]`, `isBlockIndirectlyGettingPowered(x,z) && canLaunch()` -> `launchFromDesignator()` | same, `hasNeighborSignal` |
| Launch cost deduction | `power -= maxPower * 0.75` | `power -= LAUNCH_POWER` |
| Launch sequence | immediate, no delay, countdown or cooldown in the original | immediate |
| Spawn position | `(x + 0.5, y + 2.5, z + 0.5)` | same |
| Automation | `access = {0}`, insert refused (`isItemValidForSlot` false), extract refused | same |
| IO sides | `canConnect(dir)`: every side except `UP` (energy and fluid) | `side != Direction.UP` |
| Drops | `getItemDropped` -> `ModBlocks.struct_launcher_core` | block drops itself (see 13) |
| NBT | `items` (byte `slot`), `fuel`/`fuel_max`/`fuel_type`/`fuel_p`, the same `oxidizer*` set, `solidfuel`, `power`, `name` | same keys |

### Fuel mapping and gauge states

| Fuselage `FuelType` | Tank 0 | Tank 1 | `solidState` | `liquidState` | `oxidizerState` |
| --- | --- | --- | --- | --- | --- |
| `KEROSENE` | `KEROSENE` | `PEROXIDE` | -1 | tank 0 >= fuel | tank 1 >= fuel |
| `HYDROGEN` | `HYDROGEN` | `OXYGEN` | -1 | tank 0 >= fuel | tank 1 >= fuel |
| `XENON` | `XENON` | unchanged | -1 | tank 0 >= fuel | -1 |
| `BALEFIRE` | `BALEFIRE` | `PEROXIDE` | -1 | tank 0 >= fuel | tank 1 >= fuel |
| `SOLID` | unchanged | unchanged | `solid` >= fuel | -1 | -1 |

`-1` = not applicable, `0` = short, `1` = sufficient; `hasFuel()` requires all three to be non-zero,
`canLaunch()` additionally `power >= 75,000` and `isMissileValid()`. `subtractFuel()` takes the
fuselage `attributes[1]` tank size from the matching tanks (or the solid buffer) and always subtracts
the 75,000 HE launch cost.

### Target scattering (`launchTo`)

`offset = (launcherX - tX, 0, launcherZ - tZ) * chip.attributes[0] * finMod`, where `finMod` is
`fins.attributes[0]` or `1.0` without fins. The offset is rotated around Y by
`rand.nextFloat() * 360` degrees (`x' = x*cos + z*sin`, `z' = z*cos - x*sin`), truncated to an int and
added to the requested target. The missile uses the ported `MissileCustomEntity` with the assembled
`MissileStruct`, so fuel, consumption and the warhead dispatch keep their original values.

### GUI readouts

Original `GUIMachineCompactLauncher` numbers kept: power bar 34 x 6 at 134,113; solid fuel bar
16 x 52 at 152, 88-...; tank gauges 16 x 34 at 116,36 and 134,36; state markers 6 x 8 at 121, 139,
157 y 23; valid-missile marker 18 x 18 at 25,35; ready-designator marker 18 x 18 at 25,71; missile
preview centre 88,115.

## Registration

`HbmPort.java` is merge-owned and was not edited. `CompactLauncherRegistration.register(IEventBus)`
is called from `MissileAssemblyRegistration.register(IEventBus)`, next to the launch table entry
point that `HbmPort` already invokes. The guard makes a second call harmless. No new entity type was
registered; the launcher spawns the existing `hbm:entity_custom_missile`.

## Deviations and documented omissions

1. **No 3D renderer.** `RenderCompactLauncher` (the OBJ launcher mesh and the preview missile) is not
   ported. The core is a cube using the original 16 x 16 `compact_launcher` texture and the eight
   cells use the original `block_steel` texture of both dummies.
2. **Collision boxes.** The original core and plates had a zero-height collision box exactly at
   `y + 1`, the ports were full cubes. The port keeps the full cube for the ports and a one pixel
   plate at the top of the block for the core and the plates, so the walkable surface is still at
   `y + 1`; the difference is only the one pixel thickness of the outline/collision box.
3. **No particles.** The client branch of `updateEntity` (15 `launchSmoke` puffs per launch) is not
   ported.
4. **No sounds.** `hbm:weapon.missileTakeOff` has no entry in the port's `sounds.json`; the launch is
   silent. No substitute sound was invented.
5. **No `IBatteryItem`.** The port has no battery API (every ported machine documents the same
   omission), so `Library.chargeTEFromItems(slots, 5, ...)` is omitted and slot 5 is inert. Energy
   arrives through the ported UNINOS network.
6. **No dummy proxies.** The original `getConPos()` returned twelve proxy positions (`x±2, z±1`,
   `x±1, z±2`, and the four `y-1` corners) so cables and pipes could reach the machine through the
   ports. The port's networks scan the core itself, so those proxies have no equivalent and the
   block entity only answers `canConnect` at its own position.
7. **Sync.** `networkPackNT(50)` and `TEMissileMultipartPacket` are replaced by `ContainerData`
   (power, solid, tank fills/types and the five gauge/marker states). The multipart packet fed the 3D
   preview only.
8. **No ROR.** `IRORValueProvider`/`IRORInteractive` do not exist in the port, so the five value names
   (`power`, `solid`, `fuel`, `oxidizer`, `canlaunch`) and the three `launch` function overloads are
   omitted. The equivalent entry points `launchFromDesignator()`, `launchTo(x, z)` and
   `sendCommandPosition(x, y, z)` are public.
9. **No radar block API.** `IRadarCommandReceiver` is not ported; `sendCommandEntity` and
   `sendCommandPosition` keep the original bodies as public methods.
10. **No detonator hook.** `IBomb.explode`/`BombReturnCode` have no ported equivalent in this slice;
    the redstone and designator launch paths are unchanged.
11. **GUI hint panels.** The two static info panels at `guiLeft - 16` (hardcoded English
    "Only accepts custom missiles of size 10 and 10/15." and "Detonator can only trigger center
    block.") are not drawn, and neither is the rotated 3D missile preview: the missile item icon is
    drawn in the same centre.
12. **Dummy cells.** The two dummy blocks and their `TileEntityDummy` are merged into one
    `compact_launcher_part` block that stores the original dummy index (0..7) in its block state.
    The even indices are the original ports (full cube), the odd indices the original plates (top
    plate); both use the original `block_steel` texture. Right clicking opens the core GUI and
    breaking a cell destroys the core, which is the `DummyOldBase` behaviour.
13. **Drops.** The original `getItemDropped` returned `ModBlocks.struct_launcher_core`, which is not
    ported, so the launcher drops itself. The original drop is recorded here rather than invented.
14. **Battery slot item filter.** The original `isItemValidForSlot` returned false for every slot, so
    the port's automation and GUI slot filter are identical (nothing insertable, nothing extractable
    through the sides).
15. **Client sync of the missile.** The original `load` (`MissileStruct` from the multipart packet)
    only fed the renderer; the port draws the item icon from the menu instead.
16. **Chunk loading.** The original machine did not force chunks; the port keeps the vanilla
    behaviour.
17. **Recipes.** None. The original had no crafting-table recipe: `ConstructionHandler` records the
    construction-wand recipe `8 x ModBlocks.struct_launcher -> ModBlocks.compact_launcher`, and
    neither `struct_launcher` nor `struct_launcher_core` is ported (`BobmazonOffers` already lists
    them as "block not ported"). The launcher is therefore creative-only in `Functional Blocks`,
    exactly like the launch table slice. No recipe was invented.
18. **Pickaxe tag.** `data/hbm/tags/blocks/compactlauncher_pickaxe.json` is slice-local and lists
    `hbm:compact_launcher` and `hbm:compact_launcher_part`; the merge step must append
    `#hbm:compactlauncher_pickaxe` to `minecraft:mineable/pickaxe`. The blocks do not set
    `requiresCorrectToolForDrops`, matching the original's default harvest behaviour.
19. **Lang fallback.** `merge/compact/lang_<code>.json` has two keys per locale:
    `block.hbm.compact_launcher` (from the original `tile.compact_launcher.name`) and
    `container.compactLauncher` (the original GUI key, unchanged). `fr_FR.lang` contains neither key,
    so `lang_fr_fr.json` is the en_US fallback; `pl_PL.lang` has the English
    `tile.compact_launcher.name` (its own value, not a fallback) and the Polish container name. No
    new strings were written.
20. **`getPowerScaled` / `getSolidScaled`.** Kept as the original integer-scaled helpers
    (`power * scale / maxPower`, `solid * scale / maxSolid`) and pinned by the menu test.

## Tests

Seven game tests were added (`CompactLauncherGameTests`), all synchronous:

1. registration: `hbm:compact_launcher` block/item, `hbm:compact_launcher_part` block without item,
   the block entity and menu ids, `rocket_fuel`, and every power/fuel/footprint constant;
2. the 3 x 3 footprint through the real block-item placement path: all eight cells, their indices,
   the core back-reference, the original port/plate collision boxes, the core's top plane, the
   obstruction test that destroys the core, and "breaking one cell takes the whole machine down";
3. the missile gate: `SIZE_10` and the `10/15` adapter accepted, `SIZE_15` rejected, plain item and
   empty slot rejected;
4. the exact energy and fuel values: the 75,000 HE threshold (74,999 refuses, 75,000 launches),
   -75,000 HE and -2,500 mB per launch, the kerosene/peroxide types, 250 mB per `rocket_fuel` with
   the 25,000 mB cap, the solid fuselage's 2,500 mB draw and the original gauge states;
5. the launch sequence and target: no designator means no launch and no cost, the missile spawns at
   `x+0.5 / y+2.5 / z+0.5` with the ported `entity_custom_missile` type, the designator target is
   used, the 5 % launch disc holds over ten real launches and the scatter formula is pinned at 0 and
   270 degrees;
6. the 3 x 3 redstone scan: one block outside the pad does not trigger, each of the four plate cells
   does, and redstone without a designator consumes neither the missile nor the power;
7. the 44 slot menu layout, the data mirror (power, solid, both tanks, three gauges, two markers), the
   original scaled gauge values, the absence of menu buttons and the full NBT round trip
   (`items`/`name`/`power`/`solidfuel`/`fuel`/`oxidizer`).

Verified command from `port-1.20.1` (after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 1160 required tests passed :)` and `BUILD SUCCESSFUL in 5m 59s`. The tail is in
`TEST_OUTPUT.txt`.

Test count note: the brief expects 1151 pre-existing tests, but this worktree contains 1153
pre-existing `@GameTest` methods (`1160 - 7`); the run registered all 1160 (`@GameTest`
annotations in `src/main/java` = 1160, no `@GameTestGenerator`) and every one passed. No
pre-existing test was modified.
