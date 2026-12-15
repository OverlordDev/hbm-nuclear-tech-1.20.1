# Conveyor/crane moving-item transport network (1.7.10 -> 1.20.1 / Forge 47.4.29)

Slice "conveyor1": the package half of the original transport network plus the crane endpoints
wired to real belt entities, replacing the neighbour-insertion approximation of the crane slice.

State at slice start (verified against the tree, not only the audit): the belt half already
existed from the conveyors slice - `IConveyorBelt`, a faithful `EntityMovingItem` with speeds,
curves, chute/lift, cram cleanup, pickup and drop-off, and `ConveyorGameTests` (10 tests). What
was missing, exactly as `merge/audit_gaps/REPORT.md` §E item 12 and §C state:

- `EntityMovingPackage` / `IConveyorPackage` did not exist; packages were handed over directly
  between crane block entities (`CraneTransfer.PackageReceiver`).
- Crane belt endpoints inserted into the adjacent container instead of spawning/reading moving
  entities: extractor eject, grabber read, router delivery, boxer output, unboxer eject,
  splitter tick, partitioner output.
- No crane block implemented `IEnterableBlock`, so moving items could not enter real cranes.

Original sources read: `api.hbm.conveyor.IConveyorBelt/IConveyorItem/IConveyorPackage/
IEnterableBlock`; `entity/item/EntityMovingConveyorObject`, `EntityMovingItem`,
`EntityMovingPackage`; `render/entity/item/RenderMovingItem/RenderMovingPackage`;
`blocks/network/BlockConveyorBase` (pickup rule), `CraneInserter` (incl. `addToInventory`),
`CraneRouter`, `CraneBoxer`, `CraneUnboxer`, `CraneSplitter`, `CranePartitioner`;
`tileentity/network/TileEntityCraneExtractor/Grabber/Inserter/Boxer/Unboxer/Router/Base`;
`util/InventoryUtil.tryAddItemToInventory`, `util/ItemStackUtil.carefulCopyArray`;
`entity/EntityMappings` lines 118-119.

## Files

New Java in `port-1.20.1/src/main/java/com/hbm/port/block/conveyor`:

- `EntityMovingConveyorObject.java` (149 lines) - the original abstract base, extracted from the
  port's `EntityMovingItem`: five-tick warmup, travel-target movement, block-change enterable
  hand-off with the block-below fallback, and the 25-object/400-tick cram cleanup (which now
  counts items **and** packages, as the original `getEntitiesWithinAABB(EntityMovingConveyorObject)`
  did). Constants `CRAM_MAX`/`CRAM_EXPLODE`/`MOVE_SPEED` moved here; `EntityMovingItem.*` still
  resolves through inheritance, so existing tests are untouched.
- `EntityMovingPackage.java` (162) - `entity_c_package`, 0.5 cube. Contents are a copied
  `ItemStack[]` (`carefulCopyArray` semantics); NBT is the original `contents` list (per-slot
  compound with `slot` byte) plus `count`. Leaving the belt drops every stack at twice the
  motion with `motionY = 0.1` and **no** lifespan override (unlike the moving item); a hit or
  right-click spills/gives every stack, drops landing at `y + 0.125` like the original.
- `IConveyorPackage.java` (8) - the original one-method interface.
- `MovingPackageRenderer.java` (49) - `RenderMovingPackage`: crate item scaled x2 at
  `y - 0.0125`, drawn with the supply-crate item whose model/textures are the byte-identical
  originals from the crate slice. No new texture/model was needed. Client look unverified.
- `Conveyor1GameTests.java` (674) - the 9 `conveyor1`-batch tests below.
- Edited: `EntityMovingItem.java` (249 -> 131, now extends the base; stack sync, pickup, hit
  drop, NBT and drop-off unchanged), `IEnterableBlock.java` (package half added),
  `ConveyorRegistration.java` (`entity_c_package`, 0.5, tracking 64 chunks / interval 1 - the
  1000-block range rounded like the item), `ConveyorClientSetup.java` (package renderer),
  `ConveyorTestEnterableBlock.java` (package methods mirroring `CraneInserter`).

Edited crane Java in `port-1.20.1/src/main/java/com/hbm/port/block/crane`:

- `CraneTransfer.java` (127 -> 219) - `PackageReceiver`/`canDeliver`/`deliverPackage` removed.
  Added the original belt-spawn helpers: `beltAt`, `spawnItemOnBelt` (the `+0.5 + side*0.55`
  snapped spawn), `sendItemOnBelt` (extractor variant with the enterable hand-off),
  `spawnPackageOnBelt`, `spawnItemAt`, `dropTowards`, plus `insertRange`
  (`InventoryUtil.tryAddItemToInventory` ranged semantics: existing stacks to their own max, no
  validity/sided checks, whole remainder into the first empty slot) and
  `redstoneFromInventory` (vanilla comparator fill). `insert` now routes its slot list through
  `masquerade`, matching the original `addToInventory` call sites (furnace target = slot 2).
- `CraneExtractorEntity.java` - `pull` now follows the original branch: with a belt on the input
  face the pulled stack is decremented from the source and sent onto the belt (with the
  enterable hand-off); without one it is buffered into 9..17 and only the buffered part leaves
  the source. `eject(Container,...)` replaced by `ejectBuffered(amount)`: buffered ejection onto
  the input-face belt only, `false` without a belt (buffer retained).
- `CraneGrabberEntity.java` - reads the moving-item lane on the input face again. Belt branch:
  whole first matching stack re-spawned on the output belt (`amount` ignored, as in the
  original), source discarded, `lastGrabbedTick` stamped. Container branch: up to `amount`
  items inserted into the output container, lane stack shrinks by what fit. Lane reach keeps the
  original 0.5 (double) / 0.33 (triple) offsets. Signature `grab(amount)` returns items moved.
- `CraneInserterEntity.java` - `acceptPackage` kept as the `onPackageEnter` body;
  `enterItemStack` added with the same body for `onItemEnter` (target first while unpowered,
  then buffer, then void with `destroyer` or drop without).
- `CraneBoxerEntity.java` - packs only with a belt on the output face (both modes), spawning a
  real `EntityMovingPackage` in reversed slot order; no belt, no packing, slots untouched.
  `enterItemStack`/`acceptPackage` are the block entry handlers.
- `CraneUnboxerEntity.java` - `ejectTick` spawns a moving item on the input-face belt;
  without a belt it does nothing. `acceptPackage` remains the package entry handler.
- `CraneRouterEntity.java` - delivery is now `routeItem`/`routePackage` (the original
  `CraneRouter.onItemEnter`/`onPackageEnter`/`sendOnRoute`): sorted stacks spawn as moving
  items/packages on the chosen side's belt, or drop toward that side without a belt; unsortable
  stacks drop at the centre. The slot-30 ingress buffer and its tick routing stay (port-only
  hopper feed, unchanged GUI/network behaviour).
- `CraneSplitterEntity.java` - the invented container-pull `tick` is gone (the original tile
  entity has no inventory tick). `enterFromBelt` implements the block's `onItemEnter` for the
  collapsed one-block port: left half re-spawned on this cell, right half on the
  counter-clockwise neighbour (the original dummy cell), both snapped with the splitter formula.
- `CranePartitionerEntity.java` - tick spawns moving items at the original own-block spot
  (`y + 0.25`) instead of delivering to a neighbour; `enterItemStack` ranges entering stacks
  into queue 0..44 / declog 45..89 via `insertRange`, remainder dropped at the centre.
- Blocks: `CraneInserterBlock` (item from FACING, package always), `CraneBoxerBlock` (item from
  input face, package always), `CraneUnboxerBlock` (item never, package from output side),
  `CraneRouterBlock` (both always) now implement `IEnterableBlock` delegating to the entities
  above; inserter/boxer/unboxer also gained the original comparator output
  (`hasAnalogOutputSignal` + fill-based signal, which the crane slice had omitted).
  `CraneSplitterBlock` and `CranePartitionerBlock` now also implement `IConveyorBelt` with the
  original travel/snapping formulas (splitter core: facing rotated clockwise; partitioner:
  facing itself) and `IEnterableBlock` (item only, from the travel side; packages rejected) -
  matching the originals, which are belts as well as endpoints. Their placement, screwdriver
  ratio edit, NBT and break drops are unchanged.
- `CraneGameTests.java` (735 -> 860) - updated to exact network semantics, see Tests.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, existing lang JSONs, originals, unrelated
tests. `HbmPort` already calls `ConveyorRegistration.register(modBus)` (line 454) and
`CraneRegistration.register(modBus)` (455), and the package entity registers inside
`ConveyorRegistration`'s existing `ENTITIES` DeferredRegister - **no merge call is needed**;
the guarded `register(IEventBus)` + self-registration pattern is unchanged.

## Exact values transferred

| thing | original | port |
|---|---|---|
| package entity | `entity_c_package`, 1000 range, size 0.5 | `entity_c_package`, 64 chunks, interval 1, 0.5 |
| package NBT | `contents` list + `slot` byte, `count` array length | identical keys |
| leave-belt drop | each stack at `pos + 2*motion`, `motionY=0.1`, default lifespan | identical (item keeps its 1200 override) |
| belt spawn point | `pos + 0.5 + side*0.55`, snapped by the belt | identical in `CraneTransfer.spawn*OnBelt` |
| extractor | belt -> direct send (source decremented first, enterable hand-off); else buffer 9..17; buffered eject only with belt | identical branches in `pull`/`ejectBuffered` |
| grabber reach | 0.5 double / 0.33 triple lane offset, scan box +0.1875..+0.8125 | identical |
| grabber belt branch | whole stack re-spawned, amount ignored | identical (returns stack count) |
| router drop | unsortable -> centre `EntityItem`; no belt on side -> drop toward side at 0.55 | identical (`dropAt`/`dropTowards`) |
| boxer gate | packs only when output block is a belt | identical |
| unboxer gate | ejects only when input-face block is a belt; packages only from output side | identical |
| inserter entry | item only from facing; package always; powered skips target; `destroyer` voids overflow | identical |
| splitter/partitioner belt | travel/snap formulas as in the originals | copied (splitter dummy cell collapsed, see Deviations) |
| cram | 25 objects in 0.125-inflated box every `(ticks+id)%400==0`; belt destroyed after 400 ticks | identical, now over both entity types |
| speeds | 0.0625/tick base, 5-tick warmup (unchanged from conveyors slice) | unchanged |

Fluid packaging: there is no fluid-specific package type in 1.7.10. A package is a plain
`ItemStack[]`, so fluid-container stacks (buckets, cans, tanks) travel unchanged with their
fluid NBT - verified explicitly in `boxerUnboxerInserterChainAndFluidPackages` (four
`WATER_BUCKET` stacks, one tagged with a probe NBT, survive box -> package NBT round trip ->
unbox -> eject -> inserter -> chest byte-for-byte as stacks).

Chunk loading / tick handling: moving items and packages add no chunk loader in the original
and none is added; they tick with their chunk like any entity, server-side only, with the
original five-tick warmup. Breaking a belt under a load drops it on the next tick through
`onLeaveConveyor` (tested); a belt ending at a solid wall drops its load the same way (tested).

## Tests

`Conveyor1GameTests`, batch `conveyor1`, template `empty`, built in sky like
`ConveyorGameTests` and driven by ticking the real spawned entities:

1. `packageEntityRegistrationAndNbt` - id/size, contents NBT round trip incl. `slot` bytes and
   a damaged/tagged sword, careful-copy isolation, slot-hole round trip, hit spill, pick-up.
2. `straightAndCurvedBeltsCarryItems` - exact 16-step straight travel after the warmup, real
   six-block travel, then a left curve turning an item east onto eastbound belts.
3. `chuteAndLiftCarryItemsVertically` - 5x chute descent onto a belt and eastward travel; lift
   rise and top-segment ejection onto catch belts.
4. `extractorBeltInserterChainDelivers` - chest -> extractor -> 2 belts -> inserter -> chest,
   end to end through real entities; inserter accepts only from its facing side.
5. `grabberMovesBeltItemsBetweenBelts` - travelling stack enters the scan box, is re-spawned
   whole on the output belt and travels away; cooldown blocks an immediate second grab.
6. `routerSortsItemsAndPackages` - item and package routed to whitelist/wildcard belts and
   travelling onward; unsortable stack dropped at the router.
7. `boxerUnboxerInserterChainAndFluidPackages` - fluid-container packaging rules above, then
   item packaging: only full stacks, reversed order, partial stack left behind.
8. `inserterPoweredDestroyerAndBlockedDrops` - powered inserter buffers instead of delivering;
   `destroyer` voids overflow, unset drops it; still-blocked belt ends drop item (1200 lifespan)
   and package loads; breaking the belt drops the rider.
9. `splitterAndPartitionerRideTheNetwork` - splitter halves (4+4 of 8 at 1:1) respawned on the
   network; partitioner queues belt-fed flesh, respawns 1-item batches on itself, and puts dirt
   in the declog queue.

`CraneGameTests` updates (exact original semantics, assertions strengthened not weakened):
extractor (no-belt eject is a no-op and keeps the buffer; belt eject and belt-fed pull spawn
moving items), grabber (belt branch whole-stack respawn, whitelist lane skip, container-branch
budget 1/16 against a real lane stack, cooldown), router (belts instead of chests; per-side
package entities with contents asserted), partitioner (batches asserted as moving items on the
block), boxer/unboxer (package entity spawned on the belt, ticked into the unboxer, ejected as
moving items). Menu/NBT/ratio/override tests unchanged.

Final run (run/world deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
...
========= 2252 GAME TESTS COMPLETE ======================
All 2252 required tests passed :)
BUILD SUCCESSFUL in 15m 24s
```

2252 = 2243 pre-existing + 9 new. No recipe/item/block counts changed (this slice registers one
entity type only), so no count-asserting test needed updating. Two intermediate runs are not
saved: run 1 failed on test-harness bugs in the new tests (absolute/relative block-entity
lookups, overlapping query boxes, missing catch belts, splitter dummy-cell state) plus a
`cargo` door flake; run 3 (the saved one) is fully green after fixing only the tests and the
splitter dummy-cell snap (below). `cargo` was not reproduced in run 2 or 3.

## Language fragments

`merge/conveyor1/lang_<code>.json` for all ten locales, one new key each:
`entity.hbm.entity_c_package`. The original lang files contain no key for either moving entity
in any locale (checked all ten `.lang` files), so there is no original value to copy; the
en_US fallback value `Conveyor Package` is used in every fragment, the same fallback convention
the cranes slice used for its missing locales. (`entity.hbm.entity_c_item` remains without a key
in the merged lang, as the conveyors slice left it - not a new key of this slice.)

## Deviations

1. **Package empty slots.** 1.20.1 has no null stacks: empty package slots are
   `ItemStack.EMPTY`, skipped by the spill/insert loops, and omitted from NBT like the
   original's nulls. A null contents array becomes an empty array instead of the original's
   null (which would NPE on use).
2. **Package pickup result.** `interact` returns `CONSUME` on success (the original returned
   `false` while still taking the package) - the same deviation the moving item already had;
   the inventory/drop effects are identical.
3. **Splitter dummy cell.** The original two-block dummyable is still collapsed to one block
   (crane slice decision). Its network roles are kept: belt travel = core formula, entry from
   the travel side, left half respawned on this cell, right half on the counter-clockwise
   neighbour cell (standing in for the dummy) snapped with the translated core formula. The
   screwdriver ratio faces are the collapsed port's existing mapping, unchanged.
4. **Splitter/partitioner belt guard.** `CraneSplitterBlock.getTravelDirection` returns
   `NORTH` for cells that are not the splitter block itself (dummy-cell safety net); in the
   original the dummy cell carried its own metadata for this. No ported code path relies on it
   now that the dummy snap is computed by translation in the entity.
5. **`insert` slot list.** `CraneTransfer.insert` now applies `masquerade` (furnace targets
   accept only through slot 2), matching every original `addToInventory` call site; previously
   the port used plain sided slots.
6. **Router buffer slot 30.** Kept from the crane slice as a port-only hopper ingress (the
   original router has no storage and is fed by the block entry path, now implemented). Its
   tick routing uses the same belt/drop rules as `routeItem`.
7. **Comparators added** for inserter/boxer/unboxer (original `hasComparatorInputOverride`),
   computing the vanilla fill signal in `CraneTransfer.redstoneFromInventory`; the crane slice
   had omitted them entirely.
8. **Renderer look unverified.** The package renderer reproduces `RenderMovingPackage`
   (crate x2 at `y - 0.0125`) with the byte-identical crate item model/textures; it was not
   visually checked in a client (dedicated-server suite only), same status as the existing
   moving-item renderer.
9. **Cram visual** remains unported from the conveyors slice (tiny explosion sound/particles);
   the entity removal and belt destruction are kept, now over items and packages together.
