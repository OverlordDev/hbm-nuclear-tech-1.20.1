# Conveyor system (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.block.conveyor`.

Original sources read: `com.hbm.blocks.network.BlockConveyorBase`, `BlockConveyor`,
`BlockConveyorClassic`, `BlockConveyorBendable`, `BlockConveyorExpress`, `BlockConveyorDouble`,
`BlockConveyorTriple`, `BlockConveyorChute`, `BlockConveyorLift`; `api.hbm.conveyor.IConveyorBelt`,
`IConveyorItem`, `IEnterableBlock`; `com.hbm.entity.item.EntityMovingItem`,
`EntityMovingConveyorObject`; `com.hbm.render.entity.item.RenderMovingItem`;
`com.hbm.blocks.network.CraneInserter.addToInventory`; `com.hbm.entity.EntityMappings`; the six
`ModBlocks` registrations, `ItemConveyorWand` (`getType`, `getConveyorBlock`,
`hasSnakesAndLadders`, `getFacingMeta`), and the ten original `.lang` files.

`BlockConveyorClassic` is dead code in 1.7.10: `ModBlocks` registers `conveyor` as
`new BlockConveyor()`, which extends `BlockConveyorBendable`. The port therefore maps the
registered `conveyor` to the bendable belt; the classic copy is not registered as a second block.

## Files

New Java, all in `port-1.20.1/src/main/java/com/hbm/port/block/conveyor`:

- `ConveyorBlockBase.java` - `BlockConveyorBase`: the shared plate, facing, travel location,
  snapping, dropped-item conversion, placement, rotation/mirror.
- `BendableConveyorBlock.java` - `BlockConveyorBendable`: `CURVE`, input/output/travel direction
  arithmetic, screwdriver rotation and bend cycle, right-curve-to-lift conversion for the plain
  conveyor.
- `ConveyorBeltBlock.java` + `ConveyorKind.java` - `BlockConveyor`, `BlockConveyorExpress`,
  `BlockConveyorDouble`, `BlockConveyorTriple`: 1x/3x speed and the two/three lane snapping.
- `ConveyorChuteBlock.java` - `BlockConveyorChute`: 5x/3x/1x speed, vertical run, chute-to-conveyor
  conversion.
- `ConveyorLiftBlock.java` - `BlockConveyorLift`: upward run, top-segment ejection, 1/2 block top
  collision, lift-to-chute conversion.
- `EntityMovingItem.java` - `EntityMovingItem` + `EntityMovingConveyorObject`: the moving item,
  its NBT, pickup, damage drop, insertion and drop-off.
- `IConveyorBelt.java`, `IConveyorItem.java`, `IEnterableBlock.java` - the three API pieces
  (`IEnterableBlock` item half only; the package half is out of this slice).
- `ConveyorRegistration.java` - blocks, items, block states, entity type, creative entries and the
  required `register(IEventBus)`.
- `ConveyorInfoItem.java` - the original `ITooltipProvider` LSHIFT description.
- `ConveyorTestEnterableBlock.java` - slice-local `IEnterableBlock` + the original
  `CraneInserter.addToInventory` algorithm, used to test the insertion path until the crane slice
  exists. No item, no loot table.
- `ConveyorClientSetup.java` + `MovingItemRenderer.java` - the moving item renderer; the blocks
  themselves use plain JSON models, no TESR.
- `ConveyorGameTests.java` - the 10 game tests.

New assets:

- `assets/hbm/blockstates/{conveyor,conveyor_express,conveyor_double,conveyor_triple,
  conveyor_chute,conveyor_lift}.json`
- `assets/hbm/models/block/` - 12 belt plate models (straight/left/right per variant), the chute
  and the lift model; `assets/hbm/models/item/` - the six block item models.
- `assets/hbm/textures/block/` - all 15 original conveyor PNGs and their `.mcmeta` (the belts are
  animated), copied byte for byte from `textures/blocks`.
- `data/hbm/loot_tables/blocks/<block>.json` - self drop for the six blocks.
- `data/hbm/tags/blocks/conveyors_mineable.json` - slice-local pickaxe list. It is **not**
  referenced from `data/minecraft/tags/blocks/mineable/pickaxe.json`, because that file is shared
  with the other slices; the merge step can append `#hbm:conveyors_mineable` there if desired. The
  blocks intentionally do not set `requiresCorrectToolForDrops`: 1.7.10 registers no harvest level,
  so any tool drops them and the tag only adds pickaxe speed.

Helper script: `port-1.20.1/build_conveyors_assets.py` (models, blockstates, loot, tag, texture
copy, lang fragments). Full game test log: `port-1.20.1/conveyors_final_run.log`.

Lang fragments in `merge/conveyors/lang_<code>.json` (also mirrored to
`port-1.20.1/merge/conveyors/`, the layout the earlier slices use): 12 keys per locale, the six
`block.hbm.<id>` names and the six `block.hbm.<id>.desc` descriptions, taken from the matching
original `.lang`; missing keys fall back to `en_US` (all of `fr_FR`, and the `pl_PL`
`conveyor_express` name). The original `$` line separators became `\n`, the same convention as
`machine_autosaw.desc`. Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang
JSON, any original source.

## Exact values transferred

### Registration

| id | original class | hardness / resistance | texture | item |
|---|---|---|---|---|
| `conveyor` | `BlockConveyor` | 2 / 2 | `conveyor` | yes (creative only) |
| `conveyor_express` | `BlockConveyorExpress` | 2 / 2 | `conveyor_express` | yes (creative only) |
| `conveyor_double` | `BlockConveyorDouble` | 2 / 2 | `conveyor_double` | yes (creative only) |
| `conveyor_triple` | `BlockConveyorTriple` | 2 / 2 | `conveyor_triple` | yes (creative only) |
| `conveyor_chute` | `BlockConveyorChute` | 2 / 2 | `conveyor` | yes (creative only) |
| `conveyor_lift` | `BlockConveyorLift` | 2 / 2 | `conveyor` | yes (creative only) |

All six are `Material.iron` in 1.7.10, use the default stone step sound (`Block`'s default; none of
them calls `setStepSound`) and have no harvest level. `ModBlocks` sets `setCreativeTab(null)` for
all six because the conveyor wand places them; the port adds the block items to
`CreativeModeTabs.FUNCTIONAL_BLOCKS` so they are obtainable without the unported wand.

Entity: `entity_c_item` (`EntityMappings.addEntity(EntityMovingItem.class, "entity_c_item",
1000)`), size 0.375 x 0.375, `noClip`/`noPhysics`, tracking range 1000 blocks -> 64 chunks,
update frequency 1.

### Metadata / state mapping

1.7.10 metadata is `base facing + curve * 4`, where the base is the ForgeDirection ordinal of the
side items enter from: north 2, south 3, west 4, east 5. `curve` is 0 straight, 1 left, 2 right.

| legacy meta | port state |
|---|---|
| 2..5 | `facing=north/south/west/east`, `curve=straight` |
| 6..9 | `facing=north/south/west/east`, `curve=left` |
| 10..13 | `facing=north/south/west/east`, `curve=right` |

`BendableConveyorBlock.legacyMeta(BlockState)` reproduces the number. Placement maps the player yaw
exactly like `onBlockPlacedBy`: yaw 0 -> north, 90 -> east, 180 -> south, 270 -> west (the original
2/5/3/4).

### Speeds

Base `EntityMovingConveyorObject.getMoveSpeed() = 0.0625` blocks/tick (1.25 blocks/s at 20 TPS);
the entity waits five ticks before its first move, like the original `ticksExisted <= 5` return.

| block | speed |
|---|---|
| `conveyor`, `conveyor_double`, `conveyor_triple` | 0.0625 / tick |
| `conveyor_express` | 0.0625 * 3 = 0.1875 / tick |
| `conveyor_chute`, block below is a belt or enterable | 0.0625 * 5 = 0.3125 / tick |
| `conveyor_chute`, item still above `y + 0.25` | 0.0625 * 3 = 0.1875 / tick |
| `conveyor_chute`, bottom-most | 0.0625 / tick, like a belt |
| `conveyor_lift`, every segment but the top | 0.0625 / tick upward |
| `conveyor_lift`, top segment | 0.0625 / tick horizontally, opposite `FACING` |

"Capacity": the belts have no item limit and no merging; the double belt has two lanes and the
triple belt three. The lane is chosen by the original snapping offsets: double +/-0.25 from the
centre (an exact centre falls to the -0.25 lane because the original compares with `>`), triple
+/-0.3125 with a 0.15 dead zone in the middle.

### Directions and routing

The direction returned by `getTravelDirection` names the side the item comes *from*; the item moves
opposite it. A straight belt returns its `FACING`; a left curve returns the clockwise neighbour in
the first half of the block and its opposite in the second half; a right curve returns the
counter-clockwise neighbour and its opposite. `getInputDirection` is `FACING` for belts, `UP` for
the chute and `DOWN` for the lift; `getOutputDirection` is the opposite for belts, `DOWN` for the
chute and `UP` for the lift. The chute's and lift's horizontal travel at their loose end uses the
block's `FACING` directly (the original read the metadata, not `getInputDirection`).

The bendable travel direction is the original arithmetic, including the `dX + dZ >= 1` threshold
against the corner point `(x, z)` for a left curve and `(x + 0.75, z)` for a right curve. The
screwdriver rotates the facing clockwise and, while sneaking, cycles straight -> left -> right; a
right curve of the plain conveyor becomes a lift (`BlockConveyor.onScrew`), the chute becomes a
conveyor and the lift becomes a chute. Express/double/triple cycle back to straight.

### Collision / outline

- Belts: `(0, 0, 0, 1, 0.25, 1)`, `noOcclusion`, `isOpaqueCube` false in the original.
- Chute: full cube, `shouldSideBeRendered` true, i.e. `noOcclusion`.
- Lift: full cube, or `(0, 0, 0, 1, 0.5, 1)` on the top segment; `noOcclusion` and
  `dynamicShape()`.

### Movement, pickup and insertion

`BlockConveyorBase.onEntityCollidedWithBlock` is `Block.entityInside`: a dropped `EntityItem` with
`tickCount > 10` and alive is replaced by an `EntityMovingItem` snapped to the belt line, and the
dropped entity is discarded. The moving item itself is converted back into an `EntityItem` by
`onLeaveConveyor` (twice the current motion, `motionY = 0.1`, lifespan 1200 ticks), by a hit
(`hurt`, any damage source), and by right-click (`interact`, into the player inventory).

Insertion is the original `IEnterableBlock` hand-off: when the item's block position changes, an
`IEnterableBlock` at the new position gets `canItemEnter` with the entry face (the side of the
block it moved in through) and, on acceptance, `onItemEnter`; otherwise, if the new block does not
block motion (`Material.isSolid()` in 1.7.10), the enterable block below gets
`canItemEnter(..., UP)`. The test-only `conveyor_test_enterable` implements the original
`CraneInserter` acceptance rule and its `addToInventory` two-pass insert, so the path inserts into a
real chest in the game test. The crane blocks themselves are a different slice.

### Redstone and NBT

No conveyor block in 1.7.10 reads or emits redstone; none is ported. There is no block entity and no
block NBT: the only NBT is the moving item's `Item` compound (`ItemStack.save`/`ItemStack.of`); an
empty or count <= 0 stack discards the entity on load, like the original.

### Cram cleanup

`EntityMovingConveyorObject` checks every `(ticksExisted + entityId) % 400 == 0` whether 25 or more
moving items sit inside a 0.125 inflated box; it discards all of them and, after 400 ticks with
`CONVEYOR_CRAM_EXPLODE`, destroys the belt block they are on. The port keeps that with the config
defaults as constants (`CRAM_MAX = 25`, `CRAM_EXPLODE = true`). The original's only other effect
was a cosmetic `ExplosionVNT` with a tiny sound and particle packet and no block/entity processor;
that visual is not ported (no VNT/particle pipeline or `hbm:weapon.explosionTiny` asset in this
slice), so no damage and no sound are produced.

## Deviations

1. **No block entity.** The original six blocks have none; state is the block state (facing/curve)
   and the moving entity's NBT. Nothing was invented.
2. **Block state instead of metadata.** 12 states for a belt, 4 for chute and lift; the legacy
   numbering is available through `legacyMeta` and the table above.
3. **Models instead of the custom `ISimpleBlockRenderingHandler`s.** The plate, the chute hopper and
   the lift column are JSON models. The original lift/chute renderer changed geometry with the
   neighbours (top/bottom segment, belt plate only on the bottom-most chute); a static model cannot,
   so the visual is simplified while `getShape`/`getCollisionShape` keep the exact boxes. No TESR.
4. **Drops.** The original dropped `ModItems.conveyor_wand` (damage 0..3 for the belt variants,
   damage 0 for chute and lift). The wand is not part of this slice, so the loot tables drop the
   block itself. Recipes: the original has none for these blocks (wand-only), so they are
   creative-only; no recipe was invented.
5. **Creative tab.** The original `setCreativeTab(null)`; the port adds the six block items to
   Functional Blocks so they can be obtained without the wand.
6. **Cram visual.** See above: the item removal and belt destruction are kept, the cosmetic
   explosion sound/particles are not.
7. **`ForgeDirection.UNKNOWN`.** 1.20.1 `Direction` has no unknown value. A diagonal move (which
   the original mapped to `UNKNOWN`, so no enterable ever accepted it) passes `Direction.UP`
   instead; every original enterable (the crane family) is horizontal, so the outcome is identical.
8. **Zero-length travel guard.** `getTravelLocation` returns the current position if the item
   already sits exactly on `snap - dir * speed`; the original would divide by zero and produce NaN.
9. **Entity renderer.** `RenderMovingItem` rendered a cached `EntityItem` in frame with a manual
   90-degree rotation for non-block items. The port uses the 1.20.1 `GROUND` item display context
   and keeps the random 0..1/16 height offset; this is the vanilla dropped-item look.
10. **Entity tracking.** The 1.7.10 range of 1000 blocks became `clientTrackingRange(64)` chunks
    and `updateInterval(1)`.
11. **API signatures.** `IConveyorBelt` takes `BlockGetter`/`BlockPos`/`Vec3`; `IEnterableBlock`
    keeps only the item half (`canItemEnter`, `onItemEnter`), because `EntityMovingPackage`/the
    crate system is outside this slice.
12. **Mirror support.** `rotate`/`mirror` are implemented for the 1.20.1 block API; a mirrored left
    curve becomes a right curve. 1.7.10 had no such hook, so this is additive.
13. **Pickaxe tag.** Slice-local only, see above; the shared vanilla tag is untouched.
14. **Interaction result.** `interact` returns `InteractionResult.CONSUME` on a successful pickup
    (the original returned false while still taking the item); the inventory effect is identical.
15. **`Material.isSolid()`.** The falling-into-an-enterable fallback uses `!BlockState.blocksMotion()`,
    the closest 1.20.1 equivalent of the 1.7.10 material check.

## Game tests

`ConveyorGameTests` (10 tests, template `empty`, `@PrefixGameTestTemplate(false)`):

1. `conveyorFamilyIsRegistered` - ids, hardness/resistance 2/2, block items, `entity_c_item`,
   size, speed multipliers, snakes-and-ladders flags, wand metadata, constants, 12/4/4 state counts.
2. `beltsMoveItemsAtTheOriginalSpeed` - five-tick warmup, then 0.0625 per tick for classic,
   double and triple and 0.1875 for express, sampled tick by tick over a six-block line.
3. `doubleAndTripleBeltsUseTheOriginalLanes` - 0.25/0.75 double lanes (exact centre -> 0.25),
   0.1875/0.5/0.8125 triple lanes, and the along-belt coordinate is kept.
4. `beltsPickUpDroppedItems` - exactly ten ticks is rejected, eleven accepted, stack and snapped
   position preserved.
5. `itemsAreInsertedIntoInventories` - direct `enterBlock`, wrong-side rejection, and an end-to-end
   ride on two belts into a chest through `conveyor_test_enterable`.
6. `chuteDescendsAtTheOriginalSpeeds` - 5x above a belt, 3x under a falling item, belt behaviour at
   the bottom, input/output directions.
7. `liftAscendsAndEjectsAtTheTop` - 0.0625 up, horizontal ejection at the top, 1/2 and full
   collision boxes, input/output directions.
8. `bendableBeltsRouteTheOriginalWay` - left/right outputs, the two travel zones, the turn
   direction and the legacy metadata mapping.
9. `screwdriverRotatesBendsAndConverts` - clockwise rotation, bend cycle, conveyor->lift,
   chute->conveyor, lift->chute, express does not convert.
10. `movingItemNbtDropsAndPickup` - `Item` NBT round trip, empty-stack discard, the six self drops,
    no recipes, right-click pickup.

Final run (run/world deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
...
========= 1470 GAME TESTS COMPLETE ======================
All 1470 required tests passed :)
...
BUILD SUCCESSFUL in 4m 56s
```

1470 = the 1460 pre-existing tests + the 10 of this slice. One intermediate rerun hit the
pre-existing, unrelated `fusevaluesandtriggersmatchoriginal` explosives flake; the machine was
rerun and the clean run above is the one saved in `TEST_OUTPUT.txt`.

## Merge

`HbmPort` was not edited. `ConveyorRegistration` is a `@Mod.EventBusSubscriber` mod-bus listener
that calls `register(IEventBus)` from `FMLConstructModEvent`; the guard makes an explicit merge-time
call harmless. The merge step only needs to call
`ConveyorRegistration.register(modBus)` in `HbmPort` (or leave the self-registration in place), and
optionally append `#hbm:conveyors_mineable` to `data/minecraft/tags/blocks/mineable/pickaxe.json`.
The ten `lang_<code>.json` fragments belong in `assets/hbm/lang/<code>.json`.
