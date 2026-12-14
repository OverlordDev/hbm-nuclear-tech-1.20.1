# Door family slice — port notes

## Scope and sources

Ported from the original 1.7.10 sources (read-only reference, this worktree):

- `src/main/java/com/hbm/blocks/generic/BlockModDoor.java` (405 lines) — `door_metal`, `door_office`,
  `door_bunker`, `door_red`;
- `src/main/java/com/hbm/items/tool/ItemModDoor.java` (87 lines) — the door items and
  `placeDoorBlock`;
- `src/main/java/com/hbm/blocks/generic/BlockNTMTrapdoor.java` (60 lines) — `trapdoor_steel`;
- `src/main/java/com/hbm/blocks/machine/BlastDoor.java` (124 lines),
  `blocks/machine/DummyBlockBlast.java` (134 lines),
  `tileentity/machine/TileEntityBlastDoor.java` (318 lines) and
  `tileentity/machine/TileEntityLockableBase.java` (143 lines) — `blast_door`;
- `src/main/java/com/hbm/blocks/ModBlocks.java` lines 581, 598–601, 828, 1949, 2053, 2069–2072,
  2360, 2982, 2990–2993, 3235 — ids, materials, hardness/resistance, textures, step sounds;
- `src/main/java/com/hbm/main/CraftingManager.java` lines 629–631, 790 — the recipes;
- `src/main/resources/assets/hbm/lang/*.lang` — the ten locale values;
- `src/main/resources/assets/hbm/textures/{blocks,items}/*` and
  `assets/hbm/sounds/block/*` — the original art and sounds.

`BlockDoorGeneric` (216 lines) is the *other* door family (`DoorDecl` driven dummyable doors:
`vault_door`, `sliding_blast_door`, `fire_door`, `transition_seal`, `secure_access_door`,
`cargo_door`, …). None of the six requested ids uses it, so it is out of scope for this slice.

The brief's line counts (355 / 201 / 52 / 117) belong to a different revision; the classes listed
above are the ones in this worktree.

## Files added

All paths below are relative to `port-1.20.1`.

| File | Purpose |
| --- | --- |
| `src/main/java/com/hbm/port/block/door/DoorRegistration.java` | Deferred registers for the seven blocks, the six block items, the blast door block entity and the three sound events; the shared `BlockSetType`; creative tab; `register(IEventBus)` plus the self-registration used in this worktree. |
| `.../door/ModDoorBlock.java` | `DoorBlock` subclass for the four two-block doors: original closed placement and the 1.7.10 hinge rule. |
| `.../door/NTMTrapdoorBlock.java` | `TrapDoorBlock` subclass for the steel trapdoor: hand opening, ladder behaviour, 1/8 ladder collision. |
| `.../door/BlastDoorBlock.java` | Blast door core: placement rotation, the six segment placements, right click, teardown. |
| `.../door/BlastDoorPartBlock.java` | One of the six segments (`part` 1..6), core forwarding, core destruction on break. |
| `.../door/BlastDoorEntity.java` | The original state machine, redstone latch, neighbour chain, lock fields, NBT. |
| `.../door/DoorGameTests.java` | Ten contract tests. |
| `build_doors_assets.py` | Copies the original textures and sounds, writes all blockstates, models, loot tables, recipes, the pickaxe tag and the three `sounds.json` entries. |
| `build_doors_lang.py` | Reads the ten `.lang` files as UTF-8 and writes `merge/doors/lang_<code>.json`. |
| `assets/hbm/blockstates/{door_metal,door_office,door_bunker,door_red}.json` | The vanilla 32 variant door table, pointed at the original upper/lower textures. |
| `assets/hbm/models/block/door_*_{bottom,top}_{left,right}[_open].json` | 32 models (8 per door) on the vanilla `door_*` templates. |
| `assets/hbm/models/item/door_*.json` | The original item sprites. |
| `assets/hbm/textures/{block,item}/*.png` | The original textures, byte for byte. |
| `assets/hbm/blockstates/trapdoor_steel.json`, `models/block/trapdoor_steel_{bottom,top,open}.json` | The vanilla 16 variant trapdoor table on the vanilla templates. |
| `assets/hbm/blockstates/blast_door.json`, `models/block/blast_door.json` | Two facing variants of the `blast_door` cube. |
| `assets/hbm/blockstates/blast_door_part.json`, `models/block/blast_door_part.json` | Six `part=` variants of the `block_steel` cube. |
| `assets/hbm/sounds/block/{door_open_1,door_open_2,reactorStart,reactorStop}.ogg` | The original sound files. |
| `data/hbm/loot_tables/blocks/*.json` | Five self drops and the door upper-half condition. |
| `data/hbm/recipes/{door_metal,door_office,door_bunker,trapdoor_steel}.json` | The four original recipes. |
| `data/hbm/tags/blocks/doors_pickaxe.json` | Slice-local pickaxe tag (see deviation 13). |
| `merge/doors/lang_<code>.json` | Ten lang fragments, six keys each. |
| `merge/doors/TEST_OUTPUT.txt` | Verified build/test tail. |

## The four two-block doors

| Value | Original | Port |
| --- | --- | --- |
| Ids | `door_metal`, `door_office`, `door_bunker`, `door_red` | same |
| Material | `Material.iron` | iron-like `BlockBehaviour.Properties` |
| Hardness / resistance | 5/5, 10/10, 10/100, 10/100 | `strength(5,5)`, `strength(10,10)`, `strength(10,100)`, `strength(10,100)` |
| Step sound | not set in `ModBlocks` (1.7.10 default stone) | `SoundType.STONE` |
| Shape | two blocks, lower + upper, 3/16 panel | `DoorBlock` + `HALF` |
| Collision | `func_150011_b`: panel on the facing side when closed, on the hinge side when open, 3/16 thick, both halves | identical boxes, verified for all 4 facings × 2 hinges × open/closed |
| Hinge | `ItemModDoor.placeDoorBlock`: right if the far side holds the same door and the near side does not, else if the near side has more full cubes (2 block column counted) | reimplemented in `ModDoorBlock.hingeSide` |
| Placement | item on the top face only, door always placed closed | `BlockItem` + `DoorBlock`, any face yielding a valid position; forced closed/unpowered |
| Open/close | right click toggles meta bit 4, sound `hbm:block.openDoor`, volume 1.0, pitch `rand*0.1+0.9` | `DoorBlock.use` with a `BlockSetType` whose open **and** close sound is `hbm:block.open_door` |
| Redstone | power on either half toggles | `DoorBlock.neighborChanged` (own position or the other half) |
| Drops | `getItemDropped` returns the matching item for the lower half and `null` for the upper half | loot table item + `block_state_property` on `half=lower` |
| Harvest | no `setHarvestLevel` | no `requiresCorrectToolForDrops` |
| Mobility | `getMobilityFlag() == 1` | inherited `DoorBlock` piston behaviour |

## The steel trapdoor

| Value | Original | Port |
| --- | --- | --- |
| Id | `trapdoor_steel`, `Material.iron`, `BlockNTMTrapdoor extends BlockTrapDoor` | `trapdoor_steel`, `TrapDoorBlock` + `BlockSetType.IRON` |
| Hardness / resistance | 3 / 8 | `strength(3, 8)` |
| Step sound | metal | `SoundType.METAL` |
| Opening | bypasses the vanilla iron trapdoor guard, toggles meta bit 4 with aux SFX 1003 | `use` override: cycle `OPEN`, iron trapdoor sound at `rand*0.1+0.9` |
| Ladder | open **and** the block below `isLadder` | same, through the Forge ladder hook |
| Ladder collision | 1/8 panel on the hinge side (`thickness = 0.125F`) | `getCollisionShape` with `LADDER_THICKNESS = 0.125` |
| Normal collision | vanilla 3/16 | vanilla shape |
| Selection box | unchanged 3/16 | unchanged (`getShape`) |
| Drops | itself | loot table self drop |

The block is registered with `Properties.dynamicShape()`: 1.20.1 otherwise caches the collision box
per state from an empty block getter, where the ladder below cannot be seen.

## The blast door

| Value | Original | Port |
| --- | --- | --- |
| Id | `blast_door` (`BlastDoor extends BlockContainer`), `Material.iron` | `blast_door` (`BaseEntityBlock`) |
| Hardness / resistance | 10 / 1,000 | `strength(10, 1000)` |
| Step sound | not set (default stone) | `SoundType.STONE` |
| Segments | `dummy_block_blast`: iron, hardness 10, resistance 10,000, `block_steel` texture, no item, no drop | `blast_door_part`: `strength(10, 10000)`, `block_steel` texture, `noLootTable`, no item |
| Column | core + segments at `y+1 .. y+6` | same, `part` 1..6 |
| Placement rotation | `floor(yaw*4/360+0.5)&3`, even → meta 2, odd → meta 3 | `FACING` `EAST` (even) / `NORTH` (odd) |
| Obstructed placement | core destroyed with `func_147480_a(..., true)` | `level.destroyBlock(core, true)` |
| Right click | lock/key kit returns false, sneaking returns true, else toggle when `canAccess` | same, with `sneak` and lock checks |
| Opening | `open()` only from state 0: `isOpening = true`, state 1, `hbm:block.reactorStart` 0.5/0.75 | same, `block.reactor_start` |
| Opening steps | segment 1 at `timer >= 0`, 2 at 20, 3 at 40, 4 at 60, 5 at 80 | `timer >= (i-1) * 20` |
| Finishing | at `timer >= 100` `finishOpen()`: state 2, `hbm:block.reactorStop` 0.5/1.0 | same, `block.reactor_stop` |
| Closing | `close()` only from state 2, `reactorStart` 0.5/0.75 | same |
| Closing steps | segment 5 at 20, 4 at 40, 3 at 60, 2 at 80, 1 at 100 | `timer >= (5-i+1) * 20` |
| Lintel | segment 6 never removed | segment 6 never removed |
| Timer | reset to 0 on any tick with `state != 1` | same (see deviation 17) |
| Redstone | `!isLocked() && powered(x,y,z) \|\| powered(x,y+6,z)` with a `redstoned` rising-edge latch | written with the same grouping and latch |
| Neighbours | `openNeigh`/`closeNeigh`: four horizontal neighbours with `canOpen`/`canClose` and the same lock, recursively | same |
| Locking | `TileEntityLockableBase`: `lock`, `isLocked`, `lockMod`, `cheesable` | same fields and NBT keys, no key item (deviation 8) |
| NBT | `isOpening`, `state`, `sysTime`, `timer`, `redstoned` + the four lock keys | same eleven keys |
| Drops | core drops itself, segments nothing | same |

## Registration

`HbmPort.java` is merge-owned and was **not** edited. `DoorRegistration` exposes the required
`register(IEventBus)` and registers itself from its own static initialiser (triggered by the
`@Mod.EventBusSubscriber` scan) and from `FMLConstructModEvent`; the guard makes a later call from
`HbmPort` harmless. The 1,170 tests collected during the verified run are the 1,160 pre-existing
tests plus the ten tests of this slice, which proves that the blocks,
items, block entity and sounds are all live in the test server.

## Deviations and documented omissions

1. **No TESR.** `RenderBlastDoor` (four OBJ meshes, a 5 s travel over five blocks, `sysTime`) is not
   ported. The core and the segments use cube models with the original `blast_door` and
   `block_steel` textures; the opening animation is the original segment schedule, which changes
   collision and passage exactly like the original dummies. `sysTime` is kept for NBT parity.
2. **Blast door occlusion.** The original `isOpaqueCube()/renderAsNormalBlock()` returned
   false/ false only because the TESR drew the geometry. With a real cube model the port keeps the
   normal cube occlusion; the door and trapdoor use `noOcclusion()` like their original shapes.
3. **Sound ids.** 1.20.1 resource locations are lower case, so `hbm:block.openDoor`,
   `hbm:block.reactorStart` and `hbm:block.reactorStop` are `block.open_door`, `block.reactor_start`
   and `block.reactor_stop`. The original OGG files were copied and three entries appended to the
   existing `sounds.json`; no existing entry was modified.
4. **Step sounds.** The four doors and the blast door never called `setStepSound` in `ModBlocks`, so
   the 1.7.10 default (stone) is used; the trapdoor keeps its explicit metal sound.
5. **Door placement face.** The original item only accepted the top face. `BlockItem` + `DoorBlock`
   accept any face that produces a valid position and still require a solid floor and a free cell
   above. The door is still always placed closed and unpowered, as the original item did.
6. **Door drops.** `BlockModDoor.getItemDropped` returned `null` for the upper half; the loot table
   reproduces this with a `block_state_property` condition on `half=lower`. Breaking the upper half
   therefore drops nothing, and creative breaking removes both halves (vanilla
   `DoorBlock.playerWillDestroy`).
7. **`FACING` on the blast door.** The original metadata 2/3 only selected the TESR rotation; it is
   kept as `FACING` `EAST`/`NORTH`. A cube model has no visible orientation.
8. **Lock and key.** The original accepted the padlock (`ItemLock`), the key kit, the key items,
   the key red and the pin/screwdriver picking path. None of those items exist in this port, so the
   four lock fields and their NBT keys are kept, `canAccess(player)` returns `!isLocked()` and
   nothing in normal play can lock the door. `lock()`, `unlock()`, `setPins()`, `setMod()` and
   `lockNeigh()` are public for a later lock-item slice.
9. **Bomb hook.** `IBomb`/`BombReturnCode` (detonator, `explode`) do not exist in this port, so the
   blast door has no bomb entry point; right click and redstone are unchanged.
10. **No particle/sound loop.** The original blast door had no loop sound or particles of its own.
11. **Creative tabs.** The original doors lived in the HBM block tab and the blast door in the HBM
    machine tab; this port has no HBM tabs, so all six items are added to `Functional Blocks`.
12. **Recipes.** The three original door recipes and the shapeless trapdoor recipe are ported with
    their original grids (`II/SS/II` with iron/steel/lead plates or planks, and trapdoor + steel
    ingot). `door_red` and `blast_door` had **no** recipe in `CraftingManager`, so they stay
    creative-only. All ingredients exist in the port (`plate_iron`, `plate_steel`, `plate_lead`,
    `ingot_steel`, `minecraft:planks`, `minecraft:oak_trapdoor`).
13. **Pickaxe tag.** `data/hbm/tags/blocks/doors_pickaxe.json` lists the seven blocks. The original
    set no harvest level and no effective tool, so `requiresCorrectToolForDrops` is **not** set and
    drops are unchanged; the merge step may append `#hbm:doors_pickaxe` to
    `minecraft:mineable/pickaxe` if the door family should mine like the other ported machines.
14. **Lang keys.** The port uses `block.hbm.<id>` (the modern key that a `BlockItem` resolves to)
    with the original `tile.<id>.name` values. The original `item.<id>.name` values are identical to
    the tile values in all ten locales, so no separate item key is needed. `fr_FR.lang` has none of
    the six keys and `pl_PL.lang` lacks `door_red`, so exactly those fragments are the en_US
    fallback; everything else is the locale's own original string.
15. **Segment name.** `dummy_block_blast` had no language entry in the original (only
    `tile.dummy_block.name` existed), and the port's segment has no item, so no lang key was
    invented for `blast_door_part`.
16. **Obstructed blast door cleanup.** The original destroyed the core but left already placed
    dummies behind. The port's `onRemove` dismantles the column, so no orphan segments remain.
17. **Timer reset.** `open()`/`close()` do not reset `timer`, exactly like the original, which
    relies on the idle tick (`state != 1 -> timer = 0`) between two moves. The game test performs
    that idle tick before closing, as the original would.
18. **Redstone precedence.** The original condition `!isLocked() && powered(core) || powered(top)`
    lets the lintel open a locked door; the port keeps that precedence verbatim (and the test pins
    it).
19. **Waterlogging.** 1.20.1 trapdoors are waterloggable; the 1.7.10 trapdoor was not. The vanilla
    property is kept, since it only adds behaviour.

## Tests

Ten game tests (`DoorGameTests`, `@GameTestHolder`, template `empty`):

1. `doorFamilyIsRegistered` — ids, items (and the segment's missing item), hardness, resistance,
   the three sound ids, the shared door block set (open and close both `block.open_door`), the block
   entity id and every constant;
2. `doorsPlaceTwoBlocksAtTheOriginalRotation` — the four yaw quadrants, both halves, closed and
   unpowered placement, the original hinge rule for a free door, two full cubes, a neighbouring
   door and a powered block;
3. `doorCollisionMatchesTheOriginalPanels` — the six boxes of all four facings and both hinges;
4. `doorsToggleOnRightClickAndOnRedstone` — clicks on both halves, redstone on the lower half,
   `POWERED` propagation and redstone on the upper half alone;
5. `steelTrapdoorKeepsTheOriginalBehaviour` — hand opening, ladder climbing, the 1/8 ladder
   collision for all four facings and the vanilla 3/16 without a ladder;
6. `blastDoorBuildsTheSevenBlockColumn` — the four yaw quadrants, all six parts with their index,
   the two value rotation and the obstructed placement;
7. `blastDoorFollowsTheOriginalSegmentSchedule` — every tick of the opening and the closing move,
   the lintel, the idle timer reset, the core click and the segment click;
8. `blastDoorRedstoneAndNeighbourChain` — the rising edge, the chain, the different-lock guard and
   the lintel precedence;
9. `doorDropsAndBlastDoorNbt` — lower/upper door drops, trapdoor and blast door drops, the segment's
   empty drop, the eleven NBT keys, and the core/segment teardown;
10. `doorRecipesUseTheOriginalIngredients` — the four recipes craft with the original grids, and
    `door_red`/`blast_door` have no recipe.

Verified command from `port-1.20.1` (after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 1170 required tests passed :)` and `BUILD SUCCESSFUL in 5m 53s` (1,160
pre-existing tests + the 10 tests of this slice). The tail is in `TEST_OUTPUT.txt`.

Test note: `ExplosivesGameTests.fuseValuesAndTriggersMatchOriginal` ("The pop fuse must be
rand(20) + 10") failed in two intermediate runs of this slice and passed in the final verified run.
It inspects a freshly primed TNT entity in the same tick it is spawned, is not touched by this
slice, and is the same intermittently timing-sensitive test the launch table slice recorded.
