# dummyable1 — faithful BlockDummyable layer + prioritized migrations

## Original machinery (1.7.10, read in full)

- `com.hbm.blocks.BlockDummyable`: one block class per machine. Metadata bands: 0-5 dummy
  (direction from the core toward the cell), 6-11 `extra` port dummies (`makeExtra`), 12-15 core
  (`dir.ordinal() + offset(10)`). `findCore` strips the extra band and steps opposite the stored
  direction, with a visited-set cycle guard. `onBlockPlacedBy` removes the anchor block, derives
  the facing from player yaw (`floor(yaw*4/360+0.5)&3` -> 0=NORTH, 1=EAST, 2=SOUTH, 3=WEST),
  runs `checkRequirement` (refunds the item when blocked), places the core at
  `anchor - facing*getOffset()` (+ `getHeightOffset()`), restores persistent NBT, then
  `fillSpace`; it schedules block updates at +1/+2 ticks on the anchor.
- `MultiblockHandlerXR.fillSpace`: box from the rotated `getDimensions()` `{up,down,north,south,
  west,east}`; per-cell metadata priority below(DOWN) > above(UP) > west > east > north > south;
  `safeRem` suppresses neighbor cascades; 2000-cell cap. `rotate`: SOUTH identity,
  NORTH swaps N/S and W/E, EAST/WEST rotate the horizontal extents.
- `onNeighborBlockChange` -> `destroyIfOrphan`: if the step opposite the dummy metadata no longer
  lands on the same block (and the surrounding chunks are loaded), the cell is set to air, unless
  `isLegacyMonoblock` promotes it to a lone core (`fixLegacyMonoblock`).
- `breakBlock`: a dummy removes the next cell toward the core (chain to the core); the core cell
  spills its `ISidedInventory` contents. Net player-visible effect: one drop, whole machine gone.
- `TileEntityProxyBase.getTE()`: cached core position first (cleared when stale), then the
  `findCore` walk, then `IProxyController`. `TileEntityProxyCombo`: flags
  inventory/power/conductor/fluid/metal/heat gate delegation, persisted as
  `inv/power/conductor/fluid/metal/heat`; `cachedPosition` as `hasPos/pX/pY/pZ`;
  `IConditionalInvAccess` is consulted with the proxy's own coordinates.
  `TileEntityProxyDyn` additionally resolves a per-position delegate object.
- `TileEntityDummy` (old explicit-target dummy) and `IMultiblock` (empty deprecated marker) are
  legacy families used by the old dummy-block machines, not by `BlockDummyable` subclasses.

## Port API (new)

- `com.hbm.port.api.multiblock.MultiblockShape` (139 lines): dimensions/offset/heightOffset,
  faithful `rotate`, `cells()` in fillSpace order with per-cell metadata direction,
  `coreFromAnchor`, `canPlace` (checkSpace: anchor exempt, replaceable + in-world, 2000 cap),
  `placementFacing(yaw)`, and a faithful `rotatePorts` (anchor-relative result, displaced by
  `-facing*offset`, exactly as `makeExtra` at the anchor expects).
- `com.hbm.port.api.multiblock.IMultiblock` (15): core-block contract (`shape()`, `dummyBlock()`).
- `com.hbm.port.api.multiblock.IDummyPart` (21): shell contract (`coreOf`, `coreBlock`, `isExtra`,
  `isLegacyMonoblock`).
- `com.hbm.port.block.multiblock.MultiblockHelper` (155): `findCore` metadata walk (visited-set
  guard), `getCoreEntity`, `destroyIfOrphan` (chunk-border precaution + legacy-monoblock promotion
  hook), `dismantle` (shell removal, single core drop, single contents spill, `safeRem` +
  anti-reentry guards), redstone `signal` forwarding, `schedulePlacementChecks`.
- `com.hbm.port.block.multiblock.DummyProxyEntity` (172): Combo/ProxyBase port — same flags and
  NBT keys, `getTE()` order cached -> findCore walk, capability forwarding gated per flag,
  per-face pass-through, and `IConditionalItemAccess` wrapping with the proxy cell's own position.
  It is also the base of the migrated `CombinationOvenPartEntity`.
- `com.hbm.port.block.multiblock.DummyBlock` (90): generic invisible shell block — `use`
  retargets to the core, `neighborChanged`/`tick` run the orphan check, `onRemove` dismantles,
  redstone queries forward, drops are always empty.

Slice-local shapes (UtilMachineShape/Unions, industrial/legacy3 layouts, rails) keep their cell
sets, which were verified equal to the original unions; their shells now implement `IDummyPart`
so the shared helper applies. Rails already had the faithful single-block walk
(`RailDummyBlock.findCore`, PART flag + outward facing, collapse on remove) and needed no change.

## Per-machine migration

| Machine | Original | Status |
|---|---|---|
| Drain (`machine_drain`) | dims {0,0,2,0,0,0}, offset 0, dummy TEs null | **Migrated**: new `machine_drain_part` shells (STEP+FACING state), fill on placement, refusal when obstructed, shell interaction to core, single-drop dismantle, orphan removal, explosion propagation. |
| Turrets TZ1 (`turret_*` light) | TurretBaseNT {0,0,1,0,1,0}, offset 0 | **Migrated**: footprint filled with shared `turret_part` shells on item placement; shell use/break resolve to core; contents spill exactly once. |
| Turrets TZ2 artillery | Arty/HIMARS {1,0,2,1,2,1}, offset 1 (32 cells) | **Migrated** via `ARTILLERY_SHAPE`; Tauon/Fritz use the light shape. |
| Turret sentry pair | plain `BlockContainer`, single block | Correctly left single-block (null shape) — faithful to the original. |
| Crane splitter | {0,0,0,0,0,1}, offset 0, every cell has a splitter TE | **Skipped**: the port's belt logic slices items into a virtual right half on the counter-clockwise neighbour; a physical dummy cell (which in the original also carries a full splitter TE and its own travel direction) would rewire `CraneSplitterEntity.enterFromBelt` and the conveyor tests. Legacy single-cell behavior kept and spot-checked. |
| Industrial boiler | {4,0,1,1,1,1}, offset 1, 5 fluid-port extras | **Migrated**: core implements `IMultiblock`; shells implement `IDummyPart` (`isExtra` = port flag), orphan removal, redstone forwarding, helper `safeRem` in dismantle. Layout accessors made public for the shared tests. |
| Combination oven | {1,0,1,1,1,1}, offset 1; **every** dummy meta<12 got `ProxyCombo().inventory().fluid()` | **Migrated**: all 17 shells now carry `CombinationOvenPartEntity` (extends `DummyProxyEntity`, inventory+fluid); previously the top-centre shell had no entity. Orphan removal + redstone forwarding via `UtilMachinePartBlock`. |
| Fracking tower | multi-box union, 445 cells; extras only on the core cell | **Migrated behaviorally**: shells stay entity-less exactly like the original; orphan removal added. Verified 444 shells, no proxies, whole-tower break. |
| Chimneys (brick/industrial) | `BlockDummyable` stacks sharing the utilmachines machinery | Covered by the `UtilMachinePartBlock` orphan/redstone migration; footprints unchanged. |
| Legacy3 (LPW2/Chungus/SatLink/Radar) | multi-box unions, per-kind extra proxies | **Migrated behaviorally**: shell block implements `IDummyPart` (core link stays entity-carried, `BUILDING` guard respected), orphan removal on neighbor change, entity-based redstone forwarding. Per-kind proxy flags unchanged (single `port` flag in the existing entity). |
| Rails | single-block dummyables with visible cells | Already faithful (`RailDummyBlock`); spot-checked `findCore` + collapse. No code change. |

Not migrated (documented, keep working): everything else with slice-local shells
(chemplant, assembly factory, crystallizer, electrolyser, centrifuge family, batteries,
deuterium/BigAssTank, CM ports, launch pads, excavator, workshop machines, PWR, mixers).
Reason: each already implements the same semantics through its own part block/entity pair with
its own state encoding and port tables; re-plumbing them onto `DummyBlock` would churn dozens of
registration/state shapes for no behavioral gain. They are compatible with the shared layer
through `IDummyPart`-style `coreOf` accessors where present, and remain covered by their own
slice tests. The generic `DummyProxyEntity` capability/conditional-access semantics are proven
on the combination oven migration.

## Test updates (stronger, to exact original)

- `UtilMachinesGameTests.combinationOvenFootprint...` asserted "the non-port shell carries a
  block entity" as a failure. Original `FurnaceCombination.createNewTileEntity` returns the
  inventory+fluid proxy for every dummy metadata, so the test now asserts the opposite with more
  checks (proxy type, fluid core identity, inventory+fluid flags, item-handler presence).

No recipe/item counts changed. New blocks: `machine_drain_part`, `turret_part` (no items, no
loot tables of their own, air-model blockstates added byte-identical in style to the existing
part blockstates). New keys only in `merge/dummyable1/lang_<locale>.json` (10 locales).

## Merge wiring

`HbmPort` needs **no change**: both new blocks were added to existing `DeferredRegister`s that
`HbmPort` already registers (`ConverterRegistration`, `TurretRegistration` — the latter is also
called by `Turret2Registration`). At merge time, fold the 10 `lang_*.json` fragments into the
corresponding `assets/hbm/lang/<locale>.json` files (keys `block.hbm.machine_drain_part`,
`block.hbm.turret_part`).

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**2371 GAME TESTS COMPLETE — All 2371 required tests passed** (final run; full log in
`TEST_OUTPUT.txt`). One interim run failed only the listed flake
`parasitemaggotisarthropodandhunts`, which passed on re-run. New batch `dummyable1` has 13 tests:
shape math, drain placement/refusal/interaction/orphan/break/explosion, light turret footprint +
single-drop contents spill, artillery offset footprint (32 cells), combination-oven all-shell
proxying + insert-through-shell, fracking no-proxy shells + whole break, industrial ports +
single drop, legacy3 orphan + break, rails findCore/collapse, crane splitter legacy fallback.
