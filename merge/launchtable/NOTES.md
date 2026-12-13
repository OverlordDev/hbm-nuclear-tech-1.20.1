# Launch table slice — port notes

## Scope and sources

Ported from the original 1.7.10 sources (read-only reference):

- `src/main/java/com/hbm/blocks/bomb/LaunchTable.java` (223 lines)
- `src/main/java/com/hbm/tileentity/bomb/TileEntityLaunchTable.java` (823 lines)
- `src/main/java/com/hbm/entity/missile/EntityMissileCustom.java` (285 lines)
- `src/main/java/com/hbm/entity/missile/EntityMissileBaseNT.java` (403 lines, the flight)
- `src/main/java/com/hbm/inventory/container/ContainerLaunchTable.java`
- `src/main/java/com/hbm/inventory/gui/GUIMachineLaunchTable.java`
- `src/main/java/com/hbm/packet/toserver/AuxButtonPacket.java` lines 93–96 (pad size button)
- `src/main/java/com/hbm/items/weapon/ItemCustomMissile.java` + `ItemCustomMissilePart.java`
- `src/main/java/com/hbm/explosion/ExplosionLarge.java` (`explode`, `explodeFire`, `buster`, `jolt`)
- `src/main/java/com/hbm/blocks/ModBlocks.java` lines 2096, 2363–2364 (`launch_table`,
  `dummy_plate_launch_table`, `dummy_port_launch_table`, all `block_steel` dummies)
- `src/main/java/com/hbm/entity/EntityMappings.java` line 109 (`entity_custom_missile`)

All files are in `port-1.20.1/src/main/java/com/hbm/port/missile/assembly/` unless stated otherwise.
Line counts in this worktree: `TileEntityLaunchTable.java` 823, `EntityMissileCustom.java` 285 (the
brief's 673/242 belong to a different revision; the classes and values are the ones above).

## Files added

| File | Purpose |
| --- | --- |
| `LaunchTableRegistration.java` | Deferred registers: `launch_table`, `launch_table_part`, the block item, the block entity type, the menu, `entity_custom_missile`; creative tab entry; client screen hook; `register(IEventBus)`. |
| `LaunchTableBlock.java` | 9 x 9 deck placement, the original obstruction test, the 11 block launch-rail column, the four rotations, the GUI open and the contents drop. |
| `LaunchTablePartBlock.java` | One of the 80 deck cells: `part` index 0..80, forwards right clicks to the core, destroys the core when broken. |
| `LaunchTableEntity.java` | Eight slots, 100,000 HE buffer, two 100,000 mB tanks, 100,000 mB solid buffer, pad size, fuel states, designator launch, target scattering, NBT, menu data. |
| `LaunchTableMenu.java` | Original slot coordinates, shift-click ranges, `ContainerData` mirror and the pad size button. |
| `LaunchTableScreen.java` | 176 x 222, original `gui_launch_table.png`, power/solid/tank gauges, state markers, three size buttons. |
| `LaunchTableClient.java` | Screen registration. |
| `MissileCustomEntity.java` | Custom missile flight, fuel burn, chip/fin target (via the table), warhead dispatch, NBT. |
| `LaunchTableGameTests.java` | Eight contract tests. |
| `assets/hbm/textures/block/launch_table.png` | Original block texture, unchanged. |
| `assets/hbm/textures/gui/gui_launch_table.png` | Original 176 x 222 GUI texture, unchanged. |
| `assets/hbm/blockstates/launch_table.json`, `models/block/launch_table.json`, `models/item/launch_table.json` | Cube model using the original texture. |
| `assets/hbm/blockstates/launch_table_part.json`, `models/block/launch_table_part.json` | 81 `part=` variants, original `block_steel` texture. |
| `data/hbm/loot_tables/blocks/launch_table.json` | Block self-drop. |
| `data/hbm/tags/blocks/launchtable_pickaxe.json` | Slice-local pickaxe tag (see deviations). |
| `merge/launchtable/lang_<code>.json` | Ten lang fragments (2 keys each). |
| `merge/launchtable/TEST_OUTPUT.txt` | Verified build/test tail. |

## Launch table values (transferred exactly)

| Value | Original | Port |
| --- | --- | --- |
| Block id / material | `launch_table`, iron | same |
| Hardness / resistance | 5.0 / 10.0 | `strength(5.0F, 10.0F)` |
| Footprint | 9 x 9 at the block's y, 81 cells | same (core + 80 parts) |
| Deck cell variants | 2 dummy blocks (`plate`, `port`) | 1 `launch_table_part` with `part` index |
| Obstruction test | only `i != 0 && j != 0` (64 quadrant cells) | same |
| Cleared rail column | 11 air blocks at `±3` in the facing direction, `y+1..y+11` | same |
| Rotation | `floor(yaw*4/360+0.5) & 3` → metadata 0/2/1/3 | `FACING` east/south/west/north |
| Slots | 0 missile, 1 designator, 2 fuel in, 3 oxidizer in, 4 solid fuel, 5 battery, 6 fuel out, 7 oxidizer out | same |
| Slot coordinates | 26,36 · 26,72 · 116,72 · 134,72 · 152,90 · 116,108 · 116,90 · 134,90 | same |
| Player inventory | 8,140 (3 x 9) and 8,198 (hotbar) | same |
| GUI size | 176 x 222 | same |
| Power buffer | 100,000 HE (`maxPower`) | `MAX_POWER = 100_000` |
| Launch cost / threshold | `maxPower * 0.75` = 75,000 HE | `LAUNCH_POWER = 75_000` |
| Liquid tanks | 2 x 100,000 mB (`FluidTank(Fluids.NONE, 100000)`) | 2 x 100,000 mB |
| Solid buffer | 100,000 mB (`maxSolid`) | `MAX_SOLID = 100_000` |
| Solid per item | 250 mB per `rocket_fuel`, gated by `solid + 250 <= maxSolid` | `SOLID_PER_ROCKET_FUEL = 250` |
| Tank loading | `tanks[0].loadTank(2, 6, slots)`, `tanks[1].loadTank(3, 7, slots)` | same through `FluidContainerRegistry` |
| Battery charging | `Library.chargeTEFromItems(slots, 5, power, maxPower)` | omitted (no `IBatteryItem`) |
| Redstone | loop `x,z ∈ [-4,4]`, `isBlockIndirectlyGettingPowered(x,z) && canLaunch()` → `launchFromDesignator()` | loop `x,z ∈ [-4,4]`, `hasNeighborSignal` |
| Target | designator item in slot 1 (`IDesignatorItem`) only | ported `Designator`; the block has no stored coordinate pair, exactly like the original |
| Launch sequence | immediate: no delay, countdown or warm-up in the original | immediate |
| Automation | `access = {0}`, insert refused (`isItemValidForSlot` false), extract refused | same |
| NBT | `items` (byte `slot`), `fuel*`, `oxidizer*`, `solidfuel`, `power`, `padSize`, `name` | same keys |

### Fuel mapping and gauge states

| Fuselage `FuelType` | Tank 0 | Tank 1 | `solidState` | `liquidState` | `oxidizerState` |
| --- | --- | --- | --- | --- | --- |
| `KEROSENE` | `KEROSENE` | `PEROXIDE` | -1 | tank 0 ≥ fuel | tank 1 ≥ fuel |
| `HYDROGEN` | `HYDROGEN` | `OXYGEN` | -1 | tank 0 ≥ fuel | tank 1 ≥ fuel |
| `XENON` | `XENON` | unchanged | -1 | tank 0 ≥ fuel | -1 |
| `BALEFIRE` | `BALEFIRE` | `PEROXIDE` | -1 | tank 0 ≥ fuel | tank 1 ≥ fuel |
| `SOLID` | unchanged | unchanged | `solid` ≥ fuel | -1 | -1 |

`-1` = not applicable, `0` = short, `1` = sufficient; `hasFuel()` requires all three to be non-zero,
`canLaunch()` additionally `power >= 75,000` and `isMissileValid()` (fuselage `top == padSize`).
`subtractFuel()` takes the fuselage `attributes[1]` tank size from the matching tanks (or the solid
buffer) and always subtracts the 75,000 HE launch cost.

### Target scattering (`launchTo`)

`offset = (tableX - tX, 0, tableZ - tZ) * chip.attributes[0] * finMod`, where `finMod` is
`fins.attributes[0]` or `1.0` without fins. The offset is rotated around Y by
`rand.nextFloat() * 360` degrees (`x' = x*cos + z*sin`, `z' = z*cos - x*sin`), truncated to an int and
added to the requested target. The missile spawns at `(x + 0.5, y + 2.5, z + 0.5)`.

## Custom missile values (transferred exactly)

| Value | Original | Port |
| --- | --- | --- |
| Entity id | `entity_custom_missile` | same |
| Size | 1.5 x 1.5 | same |
| Spawn motion | `motionY = 2` | same |
| `accelXZ` | `1 / distance` | same |
| `decelY` | `2 / distance` | same |
| Speed ramp | `velocity += clamp(ticks / 60 * 0.05, 0, 0.05)` capped at 4 | same |
| Fuel | `fuselage.attributes[1]` | same |
| Consumption | `thruster.attributes[1]` per tick, server side, while `fuel > 0` | same |
| Out of fuel | `motionXZ *= 0.99`, `motionY -= 0.05` down to -1.5 | same |
| Impact trace | blocks only, no entity hits | same |
| Death explosion | `ExplosionLarge.explode(..., 5, ...)` | 5.0 vanilla explosion with fire |
| NBT | `fuel`, `consumption`, `warhead`, `fuselage`, `fins`, `thruster`, plus the base `moX/moY/moZ`, `poX/poY/poZ`, `decel`, `accel`, `tX/tZ`, `sX/sZ`, `veloc` | same keys |

### Warhead dispatch

| Warhead | Strength (size 10 / size 15) | Original effect | Port |
| --- | --- | --- | --- |
| `HE` | 15 / 50 | `ExplosionLarge.explode(strength)` = vanilla explosion with fire, plus `jolt` | vanilla explosion, radius = strength |
| `INC` | 15 / 35 | `ExplosionLarge.explodeFire(strength)` = vanilla explosion with fire + flaming, plus `jolt` | vanilla explosion, radius = strength |
| `BUSTER` | 5 / — | `ExplosionLarge.buster(motion, strength, strength * 4)`: an explosion every 2 blocks along the normalised motion vector | same |
| `NUCLEAR`, `TX` | 35/75/125 / 250 | `EntityNukeExplosionMK5.statFac((int) strength)` + `EntityNukeTorex.statFacStandard(strength)` | `NukeExplosion.statFac` (strength x 2) + `NukeTorex.statFacStandard` |
| `N2` | 100 | `statFacNoRad((int) strength)` + standard torex | same (fallout = false) |
| `BALEFIRE` | 100 | `EntityBalefire.destructionRange = (int) strength` + `statFacBale(strength)` | `NukeBalefireExplosion.create(range)` + `NukeTorex.statFacBale` |
| `TURBINE` | 200 | 10F explosion + `strength` spinning `EntityBulletBaseNT` blades | 10F explosion only (blades unported) |
| `CLUSTER` | — | empty case (no effect) | same, no effect |
| `SCHRAB` | — | default case (no effect) | same, no effect |
| `CUSTOM0..9` | — | `impactCustom` consumer, `null` by default | no consumers exist, no effect |
| `TAINT` | 15 | `r * 10` columns of `ModBlocks.taint` | skipped, block unported |
| `CLOUD` | 15 | `ExplosionChaos.spawnPoisonCloud(750, 2.5, 2)` | skipped, entity unported |

## Registration

`HbmPort.java` is merge-owned and was not edited. `LaunchTableRegistration.register(IEventBus)` is
called from `MissileAssemblyRegistration.register(IEventBus)`, which already self-registers from
`FMLConstructModEvent` in this isolated worktree (`@Mod.EventBusSubscriber` + the guard). The merge
step may replace the self-registration with the explicit `HbmPort` call; both paths are idempotent
and the assembly entry point already calls this slice.

## Deviations and documented omissions

1. **No 3D renderer.** The original special renderer (`RenderLaunchTable`, the OBJ launch scaffold
   and the small/large pad meshes) is not ported. The core is a cube using the original
   `launch_table` texture; the deck cells use the original `block_steel` texture. The original block
   item renderer is likewise replaced by the block model.
2. **No particles.** The client smoke puff of `updateEntity` (`launchSmoke`) and the per-fuel
   contrail systems (`exKerosene`, `exHydrogen`, `exBalefire`, `exSolid`) are not ported. The
   missile spawns a cheap vanilla smoke plume every other tick, except for xenon (which had no
   contrail in the original either).
3. **No sounds.** `hbm:weapon.missileTakeOff` has no entry in the port's `sounds.json`; the launch
   is silent. No substitute sound was invented.
4. **No shrapnel/rubble.** `ExplosionLarge.spawnShrapnelShower` (`killMissile`), `ExplosionLarge.jolt`
   (HE/INC) and the rubble entities of `jolt` belong to the unported particle/entity set; the
   explosions themselves keep their radii and fire flags.
5. **No `IBatteryItem`.** The port has no battery API (every ported machine documents the same
   omission), so `Library.chargeTEFromItems(slots, 5, ...)` is omitted and slot 5 is inert. Energy
   arrives through the ported UNINOS network.
6. **No OpenComputers.** The `ntm_custom_launch_pad` component and its six methods
   (`getEnergyInfo`, `getContents`, `getLaunchInfo`, `getCoords`, `setCoords`, `launch`) are not
   ported; the port has no OC integration.
7. **No ROR.** `IRORValueProvider`/`IRORInteractive` do not exist in the port (same as the satellite
   slice), so the five value names and the three `launch` function overloads are omitted. The
   equivalent entry points `launchFromDesignator()`, `launchTo(x, z)` and `sendCommandPosition(x, y, z)`
   are public.
8. **No detonator hook.** `IBomb.explode`/`BombReturnCode` have no ported equivalent in this slice;
   the redstone and designator launch paths are unchanged.
9. **Taint and cloud warheads.** `ModBlocks.taint` and `ExplosionChaos.spawnPoisonCloud` are not
   ported, so those two branches do nothing. They are the only two kinds whose original effect is
   missing; every other branch keeps its original radius and effect as tabulated above.
10. **Custom warhead consumers.** `WarheadType.CUSTOM0..CUSTOM9` still exist with `labelCustom`, but
    `impactCustom`/`updateCustom` remain absent (the assembly slice documented the same); a custom
    warhead therefore does nothing, exactly like the original when the consumer is `null`.
11. **Sync.** The original `networkPackNT(50)`/`TEMissileMultipartPacket` are replaced by
    `ContainerData` (power, solid, tank fills/types, pad size, gauge states); the multipart packet
    fed the 3D preview only.
12. **Dummy cells.** The two dummy blocks and their `TileEntityDummy` are merged into one
    `launch_table_part` block that stores the footprint index (0..80) in its block state, has no
    block entity, opens the core GUI when right-clicked and destroys the core when broken, which is
    the `DummyOldBase` behaviour. The plate/port distinction only selected which dummy relayed
    energy/fluid in the original; ported networks scan the core directly, so both kinds render and
    behave alike.
13. **Drops.** The original `getItemDropped` returned `ModBlocks.struct_launcher_core_large` (a
    different block). That block is not ported, so the table drops itself; the original drop is
    recorded here rather than invented.
14. **Degenerate vertical shot.** `launchTo` with target == table position divided by zero in the
    original. The port uses `accelXZ = 0.05`, `decelY = 0.1`, exactly the guard that the existing
    `MissileEntity` port documents.
15. **Chunk loading.** `ForgeChunkManager` does not exist on 1.20.1, so the missile flies inside the
    chunks already loaded by the table/player (same as `com.hbm.port.missile.MissileEntity`).
16. **Recipes.** None. The original launch table had no crafting recipe at all (it was placed by the
    construction tool through `TileEntityMultiblock`), and its construction materials are not part
    of this port's item set. The block is creative-only in `Functional Blocks`; the deck cells have
    no item, like the original dummies.
17. **Pickaxe tag.** `data/hbm/tags/blocks/launchtable_pickaxe.json` is slice-local and lists
    `hbm:launch_table` and `hbm:launch_table_part`; the merge step must append
    `#hbm:launchtable_pickaxe` to `minecraft:mineable/pickaxe`. The blocks do not set
    `requiresCorrectToolForDrops`, matching the original's default harvest behaviour.
18. **Lang fallback.** `merge/launchtable/lang_<code>.json` has two keys per locale:
    `block.hbm.launch_table` (the original `tile.launch_table.name`) and `container.launchTable`.
    `fr_FR.lang` contains neither key, so `lang_fr_fr.json` is the en_US fallback; `pl_PL.lang` has
    the English `tile.launch_table.name` (its own value, not a fallback) and the Polish container
    name. No new strings were written; the GUI's two static hint texts stay the original hardcoded
    English strings and are not drawn at all (see 2/1).
19. **GUI hint panels.** The two info panels at `guiLeft - 16` are drawn outside the panel and only
    carry hardcoded English mouseover text; they are omitted along with the 3D missile preview,
    whose centre now shows the missile item icon.

## Tests

Eight game tests were added (`LaunchTableGameTests`):

1. registration, ids and every footprint/power/fuel constant;
2. the 9 x 9 deck, all 80 part indices, the core back-reference, the 11 block rail column and all
   four rotations through the real block-item placement path;
3. the pad size gate for size 10 and size 15 fuselages, plain items and empty slots;
4. the fuel states, the 75,000 HE threshold, the kerosene tank draw, the solid fuel draw/cap, the
   missile fuel and consumption values and the exact zero-inaccuracy target;
5. the target scattering formula pinned at 0/90/180/270 degrees, with and without fins, plus the 5%
   launch disc over twelve real launches;
6. thirty ticks of flight (climb, fuel burn, speed ramp bound, deceleration) and the warhead
   dispatch: HE 15 clears the platform core and leaves the 30 block marker (vanilla craters are
   ragged, so the assertion is a destroyed-area floor plus the reach limit), NUCLEAR 125 gives a
   strength 250 MK5 with fallout, N2 100 a dry strength 200 MK5, BALEFIRE 100 a 100 block crater;
7. the 44 slot menu layout, the data mirror, the pad size button and the full NBT round trip;
8. the 9 x 9 redstone scan: no launch without redstone, no launch without a designator, one launch
   with both, plus the power and slot deduction.

Verified command from `port-1.20.1` (after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 1142 required tests passed :)` and `BUILD SUCCESSFUL in 6m 1s` (1134 pre-existing +
8 new). The tail is in `TEST_OUTPUT.txt`.

Test note: three pre-existing tests in this worktree are intermittently timing/environment
sensitive and each failed in one of the intermediate runs while this slice was being verified:
`ExplosivesGameTests.fuseValuesAndTriggersMatchOriginal` (inspects a just-spawned primed TNT through
`level.getAllEntities()`), `ExplosivesGameTests.blastRadiiAndBlockDestruction` (single stone block
against a vanilla explosion) and `SolarGameTests.thirteenMirrorsConvertOneWaterPerTick` (a mirror
field read in the same tick as `setDayTime(6000)`, before the light engine updates). None of them
were modified, and the final verified run passed all 1142 tests. No pre-existing file was touched
apart from the additive `MissileAssemblyRegistration.register` line.
