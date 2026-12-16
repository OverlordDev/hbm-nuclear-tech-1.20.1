# Train 1 merge notes

Package: `com.hbm.port.entity.train` (client subpackage `...train.client`).

Original sources read completely: `com.hbm.entity.train.EntityRailCarBase` (893 lines,
 incl. `BoundingBoxDummyEntity`, `LogicalTrainUnit`, coupling), `EntityRailCarCargo`,
 `EntityRailCarElectric`, `EntityRailCarRidable` (incl. `SeatDummyEntity`),
 `TrainCargoTram`, `TrainCargoTramTrailer` (incl. their container/GUI nested classes);
 `com.hbm.items.special.ItemTrain`, `com.hbm.items.tool.ItemCouplingTool`,
 `EntityMappings` train rows (162–165), `ModItems` (`train` line 2914,
 `coupling_tool` line 3787), `ModEventHandler.worldTick` (End-phase `updateMotion`),
 `ModEventHandlerClient` rider-look hack, `HbmPlayerProps` TRAIN keybind,
 `blocks/rail/RailStandardSwitch` + `RailStandardSwitchFlipped` train-item guards,
 `tileentity/turret/TileEntityTurretBaseNT` train targeting,
 `render/entity/item/RenderTrainCargoTram` + `RenderTrainCargoTramTrailer`,
 `ResourceManager` tram model/texture fields, and all ten original `.lang` files.
 The ported rails slice (`merge/rails1/NOTES.md`, `IRailNTM`/`RailVec3`/`RailMath`)
 is consumed unchanged except for the wiring edits listed below.

`TrainRegistration.register(IEventBus)` is guarded and also called from an
`FMLConstructModEvent` subscriber on the registration class itself, so `HbmPort.java`
is not edited. Merge call: add `TrainRegistration.register(modBus);` to `HbmPort`'s
mod-bus setup (the guard makes the self-registration + merge call harmless together).
Client registration is a `Dist.CLIENT` mod-bus subscriber (`TrainClient`, following
`MobClient`/`CopyToolClient` patterns); menu screens are registered from
`FMLClientSetupEvent` in `TrainRegistration` (following `MissileAssemblyRegistration`),
executing `TrainClient.registerScreens()`.

## Entity/item table

Original `EntityMappings` registrations are tracking range 250 blocks, velocity
updates `false`, update interval 1. The port expresses 250 blocks as 15 chunks
(`250 / 16`, the port convention for the drone/glyphid slices).

| ID (ModItems/EntityMappings) | Port class | Size | Values |
|---|---|---|---|
| `entity_ntm_cargo_tram` | `TrainCargoTram` | 5.0 x 2.0 | Electric, `EntityRailCarElectric`; accel 0.01/tick, passive brake 0.95, engine-brake threshold `|speed| < 0.1`, powered max 0.5, rail max 1.0, gauge STANDARD, length span 1.5, collision span 2.5, coupling 2.75 (front/back), 29 slots (slot 28 = charge slot), max power 1000 HE, consumption 10 HE, driver seat (0.375, 2.375, 0.5), passenger seats (0.5, 1.75, -1.5) and (-0.5, 1.75, -1.5), `shouldRiderSit=false`, 3 bounding dummies (2x1 at z offsets 1.5/0/-1.5) |
| `entity_ntm_cargo_tram_trailer` | `TrainCargoTramTrailer` | 5.0 x 2.0 | Unpowered cargo (`EntityRailCarCargo`); current speed always 0, rail max 1.0, STANDARD, spans 1.5/2.5, coupling 2.75, 45 slots, same 3 bounding dummies |
| `entity_ntm_seat_dummy` | `EntityRailCarRidable.SeatDummyEntity` | 0.5 x 0.1 | Synched: train entity id (orig. slot 3), seat index (orig. slot 4); not saved (NBT load discards, as original) |
| `entity_ntm_bounding_dummy` | `EntityRailCarBase.BoundingBoxDummyEntity` | 2.0 x 1.0 | Synched: train id (3), width (4), height (5); pushable/pickable, forwards hurt/interact to the train; not saved |
| `train` (ModItems.train meta 0) | `ItemTrain(CARGO_TRAM)` | stack 1 | Tooltip: Engine Electric, Gauge Standard Gauge, Max Speed 10m/s, Acceleration 0.2m/s², Engine Brake Threshold <1m/s, Parking Brake Yes. No recipe, no creative tab (original `setCreativeTab(null)`) |
| `train_cargo_tram_trailer` (meta 1) | `ItemTrain(CARGO_TRAM_TRAILER)` | stack 1 | Tooltip: Gauge Standard Gauge, Max Speed Yes, Parking Brake No (original field quirks kept). No recipe, no creative tab |
| `coupling_tool` | `ItemCouplingTool` | stack 1 | Plain item, no behaviour/recipe; tools-and-utilities tab (original consumables tab) |

The original metadata item is flattened into separate registry items exactly like the
ported drone items: metadata 0 keeps the unsuffixed `train` id (its model still points
at the original `train.cargo_tram` texture), metadata 1 is `train_cargo_tram_trailer`.

## Physics / behaviour formulas (all original)

- **World motion** (`TrainEvents`, LevelTick Phase.END, port of
  `ModEventHandler.worldTick` End): collect every LTU in the level, unify speed,
  then move. Single car: move core by `speed`, then by `±lengthSpan` for the FRONT/BACK
  bogies (collision bogie distance `collisionSpan-lengthSpan`), set render pos/yaw/pitch
  from the bogey midpoint (`generateYaw(front,back)`, pitch `asin(dy/len)`), zero the push
  force, collide. Multi-car: speed 0 → `combineWagons`, else `moveTrainByApproach`.
  `speed` below 0.001 is snapped to 0; every car caches the unified speed.
- **Rail walk** (`getRelPosAlongRail`): abs the distance and add 180° to yaw when negative;
  first iteration snaps with speed 0 and a fresh context; then repeatedly travel on the
  anchor's `IRailNTM` block, taking `info.overshoot` as the remaining distance and
  `info.pos` as the next anchor, regenerating yaw from the movement (`flip` sign quirk
  kept: the flag tests the already-abs-valued distance). Gauge mismatch, non-rail anchor
  or >30 iterations return null (derail).
- **Ridable speed** (`getCurrentSpeed`, once per world tick): driver `zza > 0` adds
  `getPoweredAcceleration`, `< 0` subtracts, `== 0` applies the passive brake multiplier
  only when `shouldUseEngineBrake` (tram: `|engineSpeed| < 0.1`) and otherwise coasts;
  no driver or engine off always applies the passive brake. Clamped to
  `±getMaxPoweredSpeed`, plus `getGravitySpeed()` (0 for the tram).
- **Electric**: `canAccelerate()` is hard-true and `consumeFuel()` is a no-op in the
  original, so the tram drives at 0 stored power and power never drains. Charging from
  slot 28 each tick: `min(maxPower-power, min(dischargeRate, charge))` from an
  `IBatteryItem` (the else-branch for `battery_creative` is unreachable in both versions
  because the creative battery also implements the interface, with the same net effect).
- **LTU total speed**: sums per-car speeds with the original reverse-index logic
  (including `getCouplingFrom(null)` semantics), clamps to the minimum car max rail speed.
- **Approach movement**: the front car (by movement direction and endpoint coupling)
  moves by the signed speed, every following car is pulled with `moveWagonTo` using the
  smart-suspension length `len / (0.5/(len*len) + 1)` toward its coupling neighbour.
- **Combining at rest**: cars move from the chain centre outward with the same
  smart-suspension pull until coupling points roughly touch.
- **Collision push**: the leading car of each LTU tests other LTUs within its inflated
  (1,1,1) box; overlap `push = spanSum - centreDistance` (XZ) is accumulated with the
  original sign rules (single-car direction test, multi-car half-of-chain test) and
  applied next tick, then zeroed.
- **Coupling**: with the coupling tool, the closest own/neighbour coupling pair under
  1 block (same gauge, within the 2-block expanded box) links both cars and dissolves
  both LTUs; the chat message format is the original. Coupling position = render pos
  rotated ±2.75 along the car yaw. Gaps/pull are the formulas above, so a trailer
  lags visibly before catching up (small gaps pull by roughly `2*len^3`).
- **Derailment**: when a rail walk fails the car derails; a derailed car decouples its
  neighbours, moves by `cachedSpeed` along its yaw with -0.04 Y per tick and decays
  `cachedSpeed *= 0.95`. A car whose coupled neighbour dies is uncoupled and its LTU
  dissolved (regenerated next tick when it has a free coupling slot and is on a rail).
- **Seats**: right-click mounts the driver seat when the look point (eye + 2 * view)
  is nearest to it, a passenger-seat dummy when nearest to a free passenger seat
  (distance > 180 gives the original -2 no-op), otherwise nothing. Passenger dummies
  follow the car at render pos + seat offset rotated by pitch/yaw, are removed when
  their rider leaves, and position their rider at the seat offset. The driver is the
  controlling passenger (`getControllingPassenger`); a seat passenger is not.
- **Dummies**: bounding dummies spawn on the first server tick at the definition
  offsets (yaw only), reach an entity each tick at render pos + offset rotated by
  pitch then yaw while `renderY != 0`, forward hurt/interact to the car, and discard
  themselves when the car is gone.
- **Destruction**: `hurt` discards the car server-side (inventory lost, no drops of
  the car item or cargo) and always returns true — the exact original behaviour.
- **Item placement** (`ItemTrain.useOn`, port of `onItemUse`): clicked block must be
  `IRailNTM` and its gauge must match; the car starts at the click point with the
  player's yaw, snaps to the core (speed 0), requires both bogies ±lengthSpan to
  resolve, then (server) adopts the bogey yaw and spawns; the stack shrinks on both
  sides. The switch train-item guard (below) lets this through on switches.

## Files

New Java files under `src/main/java/com/hbm/port/entity/train`
(lines are physical file lines):

| File | Lines | Role |
|---|---:|---|
| `EntityRailCarBase.java` | 708 | Base car, LTU, coupling, rail walk, bounding dummy |
| `EntityRailCarCargo.java` | 120 | Cargo inventory (synched occupied slots, NBT `Items`) |
| `EntityRailCarElectric.java` | 63 | Power storage/charging (synched power) |
| `EntityRailCarRidable.java` | 243 | Engine speed/braking, driver + passenger seats, seat dummy |
| `TrainCargoTram.java` | 86 | The electric tram (MenuProvider) |
| `TrainCargoTramTrailer.java` | 81 | The trailer (MenuProvider, right-click GUI) |
| `TrainCargoTramMenu.java` | 62 | 29-slot menu, charge slot 28, battery shift-click routing |
| `TrainCargoTramTrailerMenu.java` | 58 | 45-slot menu |
| `ItemTrain.java` | 114 | Both train placement items + original tooltips |
| `ItemCouplingTool.java` | 10 | Plain coupling tool |
| `TrainRegistration.java` | 120 | Entities/items/menus, self-registration, creative tab |
| `TrainEvents.java` | 22 | LevelTick END `updateMotion` |
| `TrainNetwork.java` | 61 | R-key open-inventory packet |
| `client/TrainRenderer.java` | 59 | Shared interpolated OBJ renderer |
| `client/RenderTrainCargoTram.java` | 19 | Tram renderer ( tram.obj/tram.png ) |
| `client/RenderTrainCargoTramTrailer.java` | 67 | Trailer renderer + crate-stack tiers |
| `client/RenderEmpty.java` | 27 | Invisible dummy renderer |
| `client/TrainClient.java` | 61 | Renderer/keybind registration, R-key tick |
| `client/TrainCargoTramScreen.java` | 53 | 176x204 GUI + power bar |
| `client/TrainCargoTramTrailerScreen.java` | 32 | 176x222 GUI |
| `TrainGameTests.java` | 547 | 10 contract tests, batch `train1` |

Wiring edits to existing port files:

- `block/rails/RailDummyBlock.java` — switch `use`: holding an `ItemTrain` in the
  interacting hand returns PASS before the toggle (the original
  `ModItems.train` guard from `rails1/NOTES.md`), on both sides.
- `block/rails/RailVec3.java` — added `rotateAroundX` (1.7.10 `Vec3` semantics) for
  the train seat/dummy pitch rotations.
- `block/rails/RailMesh.java` — widened to public so the train renderers reuse the
  original OBJ loader (`models/vehicles/tram.obj` via `RailMesh.get("vehicles/tram")`).
- `machine/turret/TurretEntity.java` — `entityAcceptableTarget`: trains are targets
  when `targetMachines` is on (original `TileEntityTurretBaseNT` line).

New assets (all under `src/main/resources/assets/hbm`), byte-identical copies of the
originals (verified by hash):

- `models/vehicles/tram.obj`, `models/vehicles/tram_trailer.obj`
- `textures/models/trains/tram.png`, `tram_trailer.png`
- `textures/gui/vehicles/gui_cargo_tram.png`, `gui_cargo_tram_trailer.png`
- `textures/item/train.cargo_tram.png`, `train.cargo_tram_trailer.png`, `coupling_tool.png`

New item models: `models/item/train.json` (layer0 `hbm:item/train.cargo_tram`),
`train_cargo_tram_trailer.json`, `coupling_tool.json` (plain generated items).

Lang fragments `merge/train1/lang_<code>.json` (10 locales x 10 keys): only new keys
(`item.hbm.train`, `item.hbm.train_cargo_tram_trailer`, `item.hbm.coupling_tool`,
`entity.hbm.entity_ntm_cargo_tram[/_trailer]`, `entity.hbm.entity_ntm_seat_dummy`,
`entity.hbm.entity_ntm_bounding_dummy`, `container.hbm.train_cargo_tram[/_trailer]`,
`key.hbm.trainInv`). Values are the original locale texts where they exist (the debug
pt_BR strings are kept only in pt_BR); missing entries fall back to the English text,
and the few names the original never had in any locale (trailer item/container,
coupling tool, all four entity names) use plain English names. Container keys follow
the port convention `container.hbm.<menu id>` with the original `container.trainTram`
texts (uk_UA keeps its distinct container vs item wording).

Recipes: none. The original registers no crafting/assembly recipe for `ModItems.train`
or `ModItems.coupling_tool` (verified across `CraftingManager` and the whole source
tree), so no recipe JSONs are added and the test asserts their absence. Vanilla
crafting therefore cannot affect any machine-recipe counts; no machine count asserts
change in this slice.

Sounds: the train classes play no sounds in the original (the train horn belongs to
the cassette system); nothing to port.

## Deviations / skipped pieces

- **Client interpolation**: 1.7.10 `setPositionAndRotation2`/`turnProgress` smoothing
  and the `motionX = yaw/360` sync hack are replaced by 1.20.1 entity tracking
  (position + rotation packets); the client still recomputes the bogey-midpoint render
  pos each tick exactly like the original client branch. Fields for the old scheme are
  kept only where harmless. The unused deprecated `moveTrain`/`moveTrainBy` LTU
  methods are ported for completeness.
- **Client rider input hack not ported**: `ModEventHandlerClient` resent look/input
  packets while riding a non-sitting train. 1.20.1 sends player input to the server
  for the controlling passenger natively, and `getControllingPassenger` returns the
  driver, so `zza` drives the engine with no packet hack. `shouldRiderSit()` is kept
  as a parity API (tram false) but has no 1.20.1 pose effect.
- **R key**: the original TRAIN keybind (R) is ported as a real key mapping
  (`key.hbm.trainInv`, R) plus a one-message packet that opens the tram GUI when the
  sender's vehicle is the tram — the port of `HbmPlayerProps` TRAIN handling. The
  trailer GUI opens on right-click as in the original. Coupling is server-authoritative
  (the original also ran it client-side with unsynced fields).
- **Rider positioning hook**: 1.20.1 `Entity.positionRider(Entity)` is final; the
  protected `positionRider(Entity, MoveFunction)` overload is the 1.20.1 hook and is
  used for both the driver and seat-dummy riders.
- **Dummy dimensions**: 1.20.1 entity dimensions come from the type; both dummy types
  are sized to the only original definition used (bounding 2x1, seat 0.5x0.1) and the
  synched width/height data is still stored for parity. Dummies are saved to chunk NBT
  (empty) and discard themselves on load, matching the original observable behaviour
  (`writeToNBTOptional=false` + discard on read).
- **Power is not persisted**: the original electric car never writes power to NBT;
  kept (a reloaded tram starts at 0 and recharges from its charge slot).
- **Waypoint switch NaN quirk**: in the original, snapping exactly onto a waypoint node
  with speed 0 in reverse traversal divides 0/0 in `BlockRailWaypointSystem` and
  yields NaN. The ported rails code preserves the formula; the train test therefore
  starts 0.1 blocks past the node (interior points never trigger it). Not "fixed"
  here because the rails slice owns that formula.
- **Mock-player yaw**: `GameTestHelper.makeMockPlayer()` players do not reliably carry
  `setYRot` into `getViewVector(1.0F)` in this harness (observed ~0° after setting
  180°), so the passenger-seat test uses the pitch-down look geometry (valid for any
  yaw) instead of a yaw-based look. Driver-seat selection is covered the same way.
- **Client rendering unverified in a running client** (dedicated-server suite): the
  renderers reproduce the original transforms (interpolated render offset, yaw with
  the -720° term, pitch, no-cull OBJ, trailer crate tiers scaled 2x in FIXED context)
  but were not visually checked.
- **Turret radar/LOS interaction for trains**: only the target-acceptance line is
  wired; the port turret's other targeting deviations from `merge/turrets` apply.
- **Creative tabs**: original train items had a null tab (kept: not in any tab);
  `coupling_tool` joins tools-and-utilities (original consumables tab has no mapping;
  other ported tools use the same tab).

## Verification

`TrainGameTests` batch `train1`, 10 tests (templates `empty`/`oil_layout`):

1. `registrationValuesAndNbt` — entity/item ids, dimensions, stack sizes, tram/trailer
   values, cargo NBT roundtrip, power not persisted, dummy NBT-load discard.
2. `straightTravelExactAndUpdateMotion` — full multiblock straight chain, exact snap and
   1.0-block travel, 5-tick rider acceleration (0.01+0.02+...+0.05 = 0.15), cached speed.
3. `curveTravelExactAndIntegration` — entry straight + 5m curve + west straight chain;
   exact half-arc point after 1.5 blocks of straight + π of arc; 25-tick `updateMotion`
   integration around the curve staying on rail.
4. `switchWaypointTravelToggleAndItemGuard` — main-line travel on a placed switch,
   train-item click guard (PASS, no toggle), toggle, then side-branch travel with the
   exact polyline result after toggling inside the test.
5. `brakingAccelerationPowerAndFuel` — accel/reverse/coast/engine-brake/passive-brake/
   clamp tick math, 0-power driving quirk, battery charging 100/tick from slot 28
   (potato battery 1000→900), creative battery fill to 1000.
6. `cargoInventoryMenusAndSeats` — stack cap 64, remove/split semantics, still-valid
   radius, menu slot counts/layout, driver-seat selection/mount/controlling passenger/
   rider positioning, passenger-seat dummy spawn/mount/positioning/cleanup.
7. `couplingTramAndTrailerLinking` — coupling-tool link (incl. the trailer's original
   false/PASS return), LTU generation, 10-tick approach movement of the coupled pair.
8. `collisionDummiesDerailedAndNoDrops` — bounding-dummy spawn/fields, hurt forwarding
   destroying the car with zero item drops, derailed movement and 0.95 decay.
9. `itemPlacementGaugeTooltipAndRecipes` — tram/trailer placement via `UseOnContext`,
   gauge-mismatch refusal, exact original tooltip lines, absence of recipes.
10. `rendererAndAssetPresence` — all OBJ/texture/GUI/item assets and client classes
    packaged.

Final verification (fresh `run/world` deleted):
`.\gradlew.bat build runGameTestServer --console=plain` in `wt-train1/port-1.20.1` —
**All 2502 required tests passed**, `BUILD SUCCESSFUL` (7m 10s). That is the 2492
pre-existing tests plus the 10 new `train1` tests; `RailsGameTests` (batch `rails1`)
passes unchanged. See `merge/train1/TEST_OUTPUT.txt`. No known-flake re-runs were
needed in the final run.
