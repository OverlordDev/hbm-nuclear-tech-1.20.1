# Rails 1 merge notes

Package: `com.hbm.port.block.rails`.

Original sources read: `com.hbm.blocks.machine.RailBooster`, `RailGeneric`, `RailHighspeed`;
`com.hbm.blocks.rail.IRailNTM`, `RailStandardBuffer`, `RailStandardCurveBase`,
`RailStandardCurveWide7`, `RailStandardCurveWide9`, `RailStandardRamp`, `RailStandardStraight`,
`RailStandardStraightShort`, `RailStandardSwitch` (+ nested `TileEntityRailSwitch`),
`RailStandardSwitchFlipped`, `RailNarrowCurve`, `RailNarrowStraight`, `BlockRailWaypointSystem`;
`com.hbm.blocks.BlockDummyable`, `com.hbm.handler.MultiblockHandlerXR`,
`com.hbm.entity.train.EntityRailCarBase` (`generateYaw`), `com.hbm.util.BobMathUtil` (`angularDifference`),
`com.hbm.render.util.ObjUtil`, `com.hbm.blocks.ModBlocks` lines 1127–1142, 2159–2173, 3446–3461,
`com.hbm.main.CraftingManager` lines 485–500, and all ten original `.lang` files.

`RailsRegistration.register(IEventBus)` is guarded and also called from an `FMLConstructModEvent`
subscriber, so `HbmPort.java` is not edited. The class registers 15 blocks, 15 block items and one
block entity type `rail_core` for the eleven dummyable rails.

## Files

All new Java files live in `port-1.20.1/src/main/java/com/hbm/port/block/rails`:

| File | Lines | Role |
|---|---:|---|
| `IRailNTM.java` | 41 | Rail geometry contract, `TrackGauge`, `RailContext`, `MoveContext`, `RailCheckType` |
| `RailVec3.java` | 42 | 1.7.10 `Vec3` semantics (reverse subtract, non-mutating normalize, in-place Y rotation) |
| `RailMath.java` | 35 | clamp, angle wrap, generateYaw, angularDifference, MultiblockHandlerXR rotation |
| `RailVisual.java` | 36 | Original mesh/texture/sign/render rules per dummy rail |
| `RailGenericBlock.java` | 160 | `RailGeneric` / `RailBooster` / `RailHighspeed` on 1.20.1 `BaseRailBlock` |
| `RailGenericBlockItem.java` | 32 | Original `addInformation` tooltip lines |
| `RailDummyBlock.java` | 229 | `BlockDummyable` port: part/core states, checkRequirement, fillSpace, refund, break collapse, shapes, switch use |
| `RailCoreBlockEntity.java` | 43 | Core block entity with original `isSwitched` NBT and update packets |
| `RailStandardStraight.java` | 64 | `RailStandardStraight` |
| `RailStandardStraightShort.java` | 64 | `RailStandardStraightShort` |
| `RailStandardBuffer.java` | 86 | `RailStandardBuffer` |
| `RailStandardRamp.java` | 181 | `RailStandardRamp` (two layers, detailed collision boxes) |
| `RailStandardCurveBase.java` | 135 | `RailStandardCurveBase` |
| `RailStandardCurveWide7.java` | 24 | `RailStandardCurveWide7` |
| `RailStandardCurveWide9.java` | 21 | `RailStandardCurveWide9` |
| `RailWaypointBlock.java` | 185 | `BlockRailWaypointSystem` waypoint snap/travel logic |
| `RailStandardSwitch.java` | 72 | `RailStandardSwitch` (left) |
| `RailStandardSwitchFlipped.java` | 77 | `RailStandardSwitchFlipped` (right) |
| `RailNarrowStraight.java` | 63 | `RailNarrowStraight` |
| `RailNarrowCurve.java` | 86 | `RailNarrowCurve` |
| `RailsRegistration.java` | 110 | Deferred registers, creative tab entries, self-registration |
| `RailsClient.java` | 163 | Block entity renderer, BEWLR item renderer, original renderWorld / renderInventory transforms |
| `RailMesh.java` | 76 | Original rail OBJ loader for 1.20.1 quad buffers |
| `RailsGameTests.java` | 817 | 12 contract game tests (dedicated `rails1` batch) |

Helper script kept next to the build: `port-1.20.1/build_rails1_assets.py`.

New assets (all under `port-1.20.1/src/main/resources`):

- `assets/hbm/textures/block/` – 11 original PNGs copied byte-identical: `rail_booster`,
  `rail_highspeed`, `rail_narrow`, `rail_narrow_turned`, `rail_narrow_neo`,
  `rail_standard_straight`, `rail_standard_buffer`, `rail_switch_sign`,
  `rail_switch_sign_flipped`, `rail_wood`, `rail_wood_turned`.
- `assets/hbm/models/blocks/` – 11 original OBJ files copied byte-identical.
- `assets/hbm/blockstates/` – 15 files: 10-shape vanilla-style rail states for the four generic
  rails; 12 `facing`/`part` variants for each of the eleven dummy rails.
- `assets/hbm/models/block/` – 27 files: flat/curved/raised_ne/raised_sw per generic rail (16)
  and 11 particle-only empty models (`rail_empty_<id>.json`) whose `particle` points at the
  original block texture (the BER renders the OBJ).
- `assets/hbm/models/item/` – 11 original sprite models for the generic rails and 11
  `builtin/entity` models with block display transforms for the dummyable rails (BEWLR).
- `data/hbm/loot_tables/blocks/rail_*.json` – 15 self-drop tables with `survives_explosion`.
- `data/hbm/recipes/rail_*.json` – the four enabled original recipes (see table below).
- `data/hbm/tags/blocks/rails1_mineable.json` (all 15 rails),
  `data/hbm/tags/blocks/rails1_axe.json` (`rail_wood`),
  `data/minecraft/tags/blocks/rails.json` (the four generic rails, needed by 1.20.1
  `BaseRailBlock.isRail` / minecart physics).
- `merge/rails1/lang_<code>.json` – 10 fragments x 15 keys.
- Edited shared tags (minimal, one reference line each):
  `data/minecraft/tags/blocks/mineable/pickaxe.json` gets `#hbm:rails1_mineable`;
  `data/minecraft/tags/blocks/mineable/axe.json` gets `#hbm:rails1_axe`.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, existing lang JSONs, originals, any
unrelated test.

## Per-block table

All 15 blocks are `Material.iron`-style with hardness 5.0F and resistance 10.0F, default stone
step sound, harvest level 0 (no `requiresCorrectToolForDrops`, tool tags only affect speed) and
drop one of themselves.

| ID (ModBlocks) | Original class -> port class | Mechanics and exact values |
|---|---|---|
| `rail_wood` | `RailGeneric` -> `RailGenericBlock` | `BlockRailBase(false)`; `maxSpeed = 0.2F` (`Speed: 50%`, red), `flexible = true`, `slopable = true`, booster false; texture `rail_wood`, turned icon `rail_wood_turned`; harvest tool `axe`, level 0; vanilla shape/curve/slope logic, rail max speed 0.2 |
| `rail_narrow` | `RailGeneric` -> `RailGenericBlock` | `maxSpeed = 0.4F` (no tooltip line), `flexible = true`, `slopable = true`; texture `rail_narrow`, turned `rail_narrow_turned`; pickaxe; vanilla minecart rail |
| `rail_highspeed` | `RailGeneric` -> `RailGenericBlock` | `maxSpeed = 1.0F` (`Speed: 250%`, blue), `flexible = false` (tooltip `Cannot be used for turns!`, red; curves still allowed because the original `isFlexibleRail` returned `!isPowered()` = true); texture `rail_highspeed` for straight and curved states; pickaxe |
| `rail_booster` | `RailBooster` -> `RailGenericBlock` | Same as highspeed (`1.0F`, `flexible = false`, `Speed: 250%`, `Cannot be used for turns!`) plus `onMinecartPass`: multiplies cart motion X/Y/Z by `1.15F`; texture `rail_booster`; pickaxe |
| `rail_large_straight` | `RailStandardStraight` -> `RailStandardStraight` | `getDimensions = {0,0,2,2,1,0}`, offset 2, default 2x5 box -> 10 cells (1 core + 9 parts) for every facing; gauge `STANDARD`; travel/snap along facing axis: X or Z clamped to `c-2..c+3`, other axis `c+0.5 + rot*0.5`, y `+0.1875`, exit `info.pos = c + (motion*speed > 0 ? 3 : -3)`, `dist = |target-clamped| * signum(speed)`; yaw `0/180` for Z, `-90/90` for X; mesh `rail_standard.obj`, texture `rail_standard_straight`, half-block shift |
| `rail_large_straight_short` | `RailStandardStraightShort` -> `RailStandardStraightShort` | `{0,0,0,0,1,0}`, offset 0, 2x1 box -> 2 cells (1 core + 1 part); gauge STANDARD; clamp `c..c+1`, exit `info.pos = c ± 1`, y `+0.1875`; mesh `rail_standard_short.obj`, texture `rail_standard_straight`, shift |
| `rail_large_buffer` | `RailStandardBuffer` -> `RailStandardBuffer` | `{0,0,2,2,1,0}`, offset 2, 10 cells; gauge STANDARD; normal travel like straight, plus buffer limits: for X track `nX = dir==EAST ? -1-bogieDist : 2`, `pX = dir==WEST ? 0-bogieDist : 3`, `buffer = clamp(targetX, cX - nX, cX + pX)`; for Z track `nZ = dir==SOUTH ? -1-bogieDist : 2`, `pZ = dir==NORTH ? 0-bogieDist : 3`, `buffer = clamp(targetZ, cZ - nZ, cZ + pZ)`; when `buffer != vec.x` (also the Z branch, verbatim original copy-paste) sets `context.collision = true`, `context.overshoot = |buffer - vec.z|`, `vec.z = buffer`, returns before setting info.dist/info.pos; mesh `rail_standard_buffer.obj`, texture `rail_standard_buffer`, shift |
| `rail_large_curve` | `RailStandardCurveBase` -> `RailStandardCurveBase` | `width = 4`, dimensions `{0,0,4,0,4,0}`, offset 0; custom fill/check of 13 cells (core + 13 = 14 blocks); gauge STANDARD; `turnRadius = width = 4`, `axisDist = width + 0.5 = 4.5`, `length90 = 4*PI/2`; speed 0 returns `(axis + dist, y)` with `info.dist(0).pos(pos).yaw(moveAngle)` (no `+0.1875`); arc integration rotates `dist` by `angularChange = speed/length90*90` (`* -1` when `moveDir == dir` or `rot.opposite`); exits at `effAngle > 90` with `info.pos = (cX - dirX*width + rotX*(width+1), y, cZ - dirZ*width + rotZ*(width+1))`, return `(axis - dir*turnRadius, y+0.1875)`; exits at `effAngle < 0` with `info.pos = c + dir`, return `(axis - rot*turnRadius, y+0.1875)`; mesh `rail_standard_bend.obj`, texture `rail_standard_straight`, no shift |
| `rail_large_curve_7` | `RailStandardCurveWide7` -> `RailStandardCurveWide7` | `width = 6`, dimensions `{0,0,6,0,6,0}`, offset 0; checkRequirement uses the 5m 13-cell table, fillSpace places 21 cells (core + 21 = 22 blocks; original mismatch preserved); radius 6, axisDist 6.5, `length90 = 6*PI/2`; mesh `rail_standard_bend_wide.obj` |
| `rail_large_curve_9` | `RailStandardCurveWide9` -> `RailStandardCurveWide9` | `width = 8`, dimensions `{0,0,8,0,8,0}`, offset 0; check and fill both use the original 26-cell table (core + 26 = 27 blocks); radius 8, axisDist 8.5, `length90 = 8*PI/2`; mesh `rail_standard_bend_wide9.obj` |
| `rail_large_ramp` | `RailStandardRamp` -> `RailStandardRamp` | `{0,0,2,2,1,0}` plus second space `{1,-1,2,2,1,0}`; offset 2; 10 lower cells + 10 upper cells at y+1 (facing `UP`) = core + 19 parts = 20 blocks; original 5 collision boxes x/z local `(-2.5..2.5) x (-1.5..0.5)` heights 0.1/0.3/0.5/0.7/0.9 rotated clockwise(facing) around core center and clipped per cell; upper cells have empty shape (boxes stop at y+0.9); snap/travel y = `clamp(facing == SOUTH ? cY+dist : cY+1-dist, cY, cY+1) + 0.1875` with `dist = (cZ+0.5-targetZ+2.5)/5` (same on X axis with EAST), `info.pos` y adds `1` when `(motion*speed > 0) ^ (facing == SOUTH/EAST)`; mesh `rail_standard_ramp.obj`, texture `rail_standard_straight`, shift |
| `rail_large_switch` | `RailStandardSwitch` -> `RailStandardSwitch` | `{0,0,7,7,1,0}`, offset 7; default 2x15 box (30 cells) + original extra side branch (26 cells) = 56 blocks; checkRequirement: box + side cells using `d = opposite(dir)`, `r = clockwise(dir)` with ring offsets `r*2/3/4/5` and grids `(2+i..)`; fillSpace: box cells axis-aligned meta, branch cells facing `r` for single-row cells (`d*2..5 + r*2`, `d*4..5 + r*3`, `d*5+r*4`, `d*7+r*5`) and facing `d` for the 2-wide grid cells (`d*6..7+r*3..4`, `d*8..14+r*4..5`); waypoint defs: `main` nodes `(-8.5,0.5),(-7.5,0.5),(6.5,0.5),(7.5,0.5),(8.5,0.5)` and `side` 18 nodes from `(-8.5,4.5)` to `(8.5,0.5)` (all y 0.1875); gauge STANDARD; block entity `isSwitched=false` (NBT key `isSwitched`), right-click toggles unless sneaking; `canCross` allows movement along facing axis, any target before `+7` from core center along facing axis, otherwise selected def only (`side` if switched else `main`); sign texture `rail_switch_sign`; mesh `rail_standard_switch.obj`, inventory renders group `Rail` only |
| `rail_large_switch_flipped` | `RailStandardSwitchFlipped` -> `RailStandardSwitchFlipped` | Same box/offset/56 cells; checkRequirement is the same clockwise `r*2..5` formula as the left switch (original copy-paste), while fillSpace uses `r = counterClockwise(dir)` with `r*1..4` offsets (`d*2..5+r*1`, `d*4..5+r*2`, `d*5+r*3`, grid `d*6..7+r*2..3`, `d*7+r*4`, long `d*8..14+r*3..4`), facing `r` / `d` as left; side nodes 18 values with negative z first 16 entries `(-8.5,-3.5)..(-0.5,-3.25),(0.5,-2.9375),(1.5,-2.375),(2.5,-1.4625),(3.5,-0.75),(4.5,-0.1875),(5.5,0.175),(6.5,0.375),(7.5,0.5),(8.5,0.5)`; sign texture `rail_switch_sign_flipped`; mesh `rail_standard_switch_flipped.obj` |
| `rail_narrow_curve` | `RailNarrowCurve` -> `RailNarrowCurve` | `{0,0,4,0,4,0}`, offset 0, default 5x5 box -> 25 blocks (core + 24 parts); gauge `NARROW`; `turnRadius = 4.5`, axis = `core + 0.5 + dir*0.5 + rot*4.5`, `length90 = 4.5*PI/2`; uses the curve algorithm with `y` (no `+0.1875`) in every return and exit pos `(cX - dirX*4 + rotX*5, y, cZ - dirZ*4 + rotZ*5)` / `(cX+dirX, y, cZ+dirZ)`; mesh `rail_narrow_bend.obj`, texture `rail_narrow_neo`, core-only render, rotation 12->90, 14->180, 13->270, 15->0 deg |
| `rail_narrow_straight` | `RailNarrowStraight` -> `RailNarrowStraight` | `{0,0,2,2,0,0}`, offset 2, default 1x5 box -> 5 blocks (core + 4 parts); gauge `NARROW`; travel/snap along facing axis clamped `c-2..c+3` (clamp on X for EAST/WEST, on Z for NORTH/SOUTH), y = block y (no `+0.1875`), other axis `c+0.5`, exit `info.pos = c ± 3`; every cell renders the 1m `rail_narrow.obj` piece at its own block center, rotated 90 deg when facing NORTH/SOUTH, texture `rail_narrow_neo` |

### Shared dummyable rules

- Block states: `part` (`false` = core, `true` = dummy part) and `facing` (6-direction).
  Core facing is the placement `dir`; dummy facing is the original dummy metadata (outward
  direction from the core, or `UP` for the ramp upper layer).
- Placement orientation from player yaw: `i = floor(yaw * 4 / 360 + 0.5) & 3`; `0->NORTH,
  1->EAST, 2->SOUTH, 3->WEST`; `core = placed.relative(opposite(dir), offset)`.
- `checkRequirement` checks every non-placed cell in the oriented box/table with
  `BlockState.canBeReplaced()` (1.7.10 `isReplaceable`); the placed cell is skipped. On failure
  the placed block is removed to air and a survival player receives one item back (creative
  receives none), matching `BlockDummyable.onBlockPlacedBy`.
- Breaking any cell (player, `destroyBlock`, command) removes the whole multiblock: `onRemove`
  finds the core through the old cell's state chain, recomputes the fill cell list from
  `core + dir*offset`, and removes all same-block cells with a re-entrancy guard; only the
  directly broken cell runs the loot table (one item).
- Non-ramp shape and collision shape are the original `0..1 x 0..0.125 x 0..1` box.
- `IRailNTM.findCore` walks opposite of each cell's outward facing until `part == false` (with a
  visited cycle guard), matching `BlockDummyable.findCoreRec`.
- `RailVec3` reproduces the 1.7.10 `Vec3` API quirks the original formulas rely on:
  `subtract(other)` returns `other - this`, `normalize()` returns a new vector (the original
  `delta.normalize();` call in the waypoint system discards it), `rotateAroundY` mutates.
- `generateYaw(front, back) = wrap180(-atan2(front.x-back.x, front.z-back.z) * 180/PI)`;
  `angularDifference(alpha, beta) = (beta - alpha + 180) % 360 - 180` (with the original
  `+360` branch); `wrapAngleTo180` uses `% 360`, `>=180 -=360`, `<-180 +=360`.
- Switch waypoint snapping reproduces the original polyline search: closest point on every link
  with `canCross` filter, the original single mutable `d` direction flag across candidate links,
  traversal loop, `newYaw` vs `moveAngle` 45-degree test, `info.overshoot = 0` on a partial link
  or remaining distance with `info.pos = floor(currentPos)` when all links are exhausted.

### Recipes (only the four enabled in original `CraftingManager`)

| Output | Count | Pattern | Inputs |
|---|---:|---|---|
| `rail_wood` | 16 | `S S` / `SRS` / `S S` | S `minecraft:stick`, R `hbm:plant_item_rope` (original `plant_item` ROPE metadata) |
| `rail_narrow` | 64 | `S S` / `S S` / `S S` | S `hbm:steel_beam` |
| `rail_highspeed` | 16 | `S S` / `SIS` / `S S` | S `#forge:ingots/steel`, I `#forge:plates/iron` |
| `rail_booster` | 6 | `S S` / `CIC` / `SRS` | S `#forge:ingots/steel`, C `hbm:coil_copper`, I `#forge:plates/iron`, R `#forge:ingots/mingrade` |

The nine large rail recipes are commented out in original `CraftingManager` lines 490–500, so no
recipes are registered for them. In original `ModBlocks` the four generic rails use creative tab
transport while the eleven dummy rails use `setCreativeTab(null)`; in 1.20.1 the four generic
rails are added to `TOOLS_AND_UTILITIES` (the tab holding vanilla minecarts/boats) and the dummy
rails are not added to any creative tab.

### Language fragments

`merge/rails1/lang_<code>.json` for `en_us, de_de, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua, zh_cn` with keys `block.hbm.<id>`. Values are the original locale names where present;
missing locale entries use the original `en_US` text (French lacks 13 entries, Polish lacks 11).
Original `en_US` has no names for `rail_narrow_straight` / `rail_narrow_curve`; the only original
names that exist are the `pt_BR` debug names (`Trilho Estreito Reto (DEBUG)` /
`Trilho Estreito Curvo (DEBUG)`), used as the fallback and kept in `pt_BR`.

## Deviations and skipped pieces

- **Train system not ported.** The original dummyable rails are `IRailNTM` tracks for
  `EntityRailCarBase` trains, not vanilla minecarts; no train entity exists in this port. The
  full `IRailNTM` interface, gauge, geometry math, multiblock placement/collision and switch
  state are ported so the future train slice can consume them; vanilla minecarts ignore the
  dummyable rails exactly as in 1.7.10 (`BlockDummyable` blocks did not extend `BlockRailBase`).
- **Debug particles omitted.** `BlockRailWaypointSystem.snapAndMove` called
  `ParticleUtil.spawnDroneLine` (red client debug lines); skipped, purely visual.
- **Train item click guard omitted.** Switch `onBlockActivated` returned `false` when holding
  `ModItems.train`; that item is not ported, so the guard is absent.
- **Creative tab.** 1.7.10 `CreativeTabs.tabTransport` does not exist in 1.20.1; the four generic
  rails go to `CreativeModeTabs.TOOLS_AND_UTILITIES`. Dummyable rails remain non-creative-tab.
- **1.20.1 vanilla rail differences.** The generic rails extend 1.20.1 `BaseRailBlock` and
  inherit its waterlogged property and vanilla `RailState` shape placement. Because
  `BlockTags.RAILS` is required for minecart physics and vanilla `mineable/pickaxe` includes
  `#minecraft:rails`, all four generic rails are pickaxe-mineable in 1.20.1; `rail_wood` is also
  in `#hbm:rails1_axe` and listed in `#hbm:rails1_mineable` (already pickaxe-mineable through
  `minecraft:rails`), reflecting its original axe tool. `RailGenericBlock.updateState`
  recomputes the shape on every neighbour change because 1.20.1 `RailBlock` only does so for
  signal sources while 1.7.10 `BlockRailBase.onNeighborBlockChange` re-evaluated flexible rails.
- **Original quirks preserved (not invented):**
  - `RailGeneric.flexible = false` did not make `isFlexibleRail` false in the original
    (`isFlexibleRail` returned `!isPowered()`, always true for `super(false)`); the flag only
    selected the turned icon and tooltip. 1.20.1 default `isFlexibleRail` is likewise true for
    our unpowered rails, so highspeed/booster still form curves.
  - `slopable` only affects the tooltip; `canMakeSlopes` always returned true.
  - `RailStandardBuffer` Z branch tests `buffer != vec.xCoord` (X coordinate comparison).
  - `RailStandardCurveWide7` checkRequirement keeps the 5m 13-cell table while fillSpace places
    21 cells (may overwrite unchecked cells).
  - `RailStandardSwitchFlipped` checkRequirement keeps the left switch clockwise 2..5 ring
    offsets while fillSpace uses counter-clockwise 1..4 offsets (checks a different side than
    it fills).
  - Curves return plain `y` (without `+0.1875`) on the `speed == 0` branch, and narrow rails
    always return plain `y`; all other standard rails return `y + 0.1875`.
  - Switch waypoint search mutates the single `d` flag across all candidate link evaluations.
- **Client rendering.** World rendering uses a block entity renderer with the original OBJ
  files, original core rotation table, original half-block X/Z shift, original narrow-curve
  rotation table, switch `Rail` plus `SignTurn`/`SignStraight` groups, and the original
  `renderInventory` transform sequences inside a `BlockEntityWithoutLevelRenderer`; the narrow
  straight draws its 1m piece on every cell as in the original. Item display transforms are
  standard block display transforms (approximation for hand/GUI framing; not visually tested in
  a client). Break particles come from a particle-only model using the original block texture.
  Lighting uses the 1.20.1 entity cutout render type instead of the 1.7.10 manual normal-based
  brightness. The original `RenderRail` ISBRH itself is not reproduced.
- **Trig/Math helpers.** `Mth.cos/sin` (1.20.1 same 65536-entry sin table scheme as 1.7.10
  `MathHelper`) are used; `RailVec3` uses `Math.sqrt` instead of `MathHelper.sqrt_double` (same
  IEEE double result).

## Verification

`RailsGameTests` has 12 tests:

1. `registrationsHardnessDropsAndTags` – ids/items, 5/10, stone sound, harvest level 0, loot
   tables, vanilla + slice-local mineable tags (all 15 in `rails1_mineable`, `rail_wood` in
   `rails1_axe`), `minecraft:rails` membership (4 generic only).
2. `genericRailSpeedsFlexibilityAndTooltips` – exact `maxSpeed`/flags and original tooltip text
   and colors.
3. `genericRailsMinecartPhysicsAndShapes` – curve and straight shape updates, spawned minecart
   `getMaxSpeedWithRail` = 0.2/0.4/1.0/1.0, booster 1.15x on all axes, non-booster no-op.
4. `genericRailRecipes` – the four original shaped recipes and absence of large rail recipes.
5. `dummyRailFootprints` – all 11 dummyable rails placed via `BlockItem` with yaw 180: exact
   cell sets (10/2/10/20/14/22/27/56/56/5/25 blocks including core), exact `part` and `facing`
   of every cell, switch block entity presence, full collapse on core removal, and the four yaw
   directions on `rail_large_straight_short`.
6. `dummyPlacementBlockedRefundAndOriginalQuirks` – blocked straight placement refund (survival)
   and no refund (creative); wide7 unchecked outer cell overwritten vs checked inner cell
   rejected; flipped switch check-side rejection (clockwise ring) vs unchecked fill-side
   overwrite (CCW ring).
7. `dummyBreakCollapsesStructureAndDropsOnce` – breaking a dummy part and breaking the core
   both collapse all cells and drop exactly one item.
8. `dummyShapesAndRampCollision` – flat rail shape/collision `0..0.125`; ramp per-cell shapes
   (and collisions) heights 0.1/0.3/0.5/0.7/0.9 for facing NORTH on both width cells, upper
   layer facing `UP` with empty shape.
9. `straightShortBufferGeometry` – exact snap/travel X/Z formulas, yaw/dist/pos for straight,
   short and buffer collision path.
10. `curveGeometries` – exact half-arc, overshoot exit, back exit and snap values for 5m/7m/9m
    curves and narrow curve, widths 4/6/8.
11. `rampAndNarrowStraightGeometry` – exact ramp height interpolation and layer-selected exit
    pos, narrow straight travel/snap without vertical offset.
12. `gaugesWaypointsAndSwitchToggle` – STANDARD/NARROW gauge for all 11 dummy rails; switch
    definitions (5 + 18 nodes), waypoint snap/travel (south/north/across overshoot and floor
    pos), `canCross` axis/threshold/branch rules, right-click toggle on core and on a dummy,
    sneak pass, `isSwitched` NBT and update tag round-trip; flipped travel/snap and nodes/sign.

All 12 tests use `batch = "rails1"` so they run in their own `rails1:1` batch and do not shift
the 100-test chunks of the pre-existing `defaultBatch`. Without that, moving two timing-sensitive
pre-existing tests (`seeksnearesttargetoutsidegrace`, `nukeentitiesbecomevisibleafterthechunkticks`)
to different chunk slots made them fail; the untouched baseline commit (`c8174750c`, 2061 tests)
passed all tests, and with the dedicated batch the same 2061 pre-existing tests plus the 12 new
ones pass.

Final verification: fresh `run/world` deleted, `.\gradlew.bat build runGameTestServer --console=plain`
in `wt-rails1\port-1.20.1` ran 2073 tests (`BUILD SUCCESSFUL`, 7m): "All 2073 required tests
passed :)". See `TEST_OUTPUT.txt` (filtered of progress-bar lines only) and
`port-1.20.1/rails1_test_run.log` for the full run.
