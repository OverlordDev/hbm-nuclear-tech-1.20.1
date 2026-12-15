# Drone entities for Forge 1.20.1 (`drone2`)

Port of the 1.7.10 drone entities `EntityDroneBase`, `EntityDeliveryDrone` and
`EntityRequestDrone`, the `ItemDrone` item, and the `RenderDeliveryDrone` client renderer,
wired into the already-ported drone dock/provider/requester/waypoint blocks (`drone1`) and
drone crate (`crate2`).

## Registration and ids

Entity ids are the original `EntityMappings` names: `addEntity(EntityDeliveryDrone.class,
"entity_delivery_drone", 250, false)` and the same for `entity_request_drone`. Both get the
0.75 x 0.75 hitbox from `EntityDroneBase.setSize`, tracking range 250 blocks (15 chunks in
1.20.1, like the other ported entities) and update interval 1. The originals had no spawn
eggs (`addEntity`, not `addMob`), so none are registered.

The original `ModItems.drone` is one metadata item with the `EnumDroneType` variants
PATROL (0), PATROL_CHUNKLOADING (1), PATROL_EXPRESS (2), PATROL_EXPRESS_CHUNKLOADING (3) and
REQUEST (4). Following the port's battery-pack flattening, they are five items in the same
order: metadata 0 keeps the unsuffixed id `drone`, the others are `drone_patrol_chunkloading`,
`drone_patrol_express`, `drone_patrol_express_chunkloading` and `drone_request`. All five go
to Tools and Utilities (the original machine tab has no 1.20.1 equivalent; the linker from
`drone1` is already there).

`DroneEntityRegistration.register(IEventBus)` is guarded and self-registers from
`FMLConstructModEvent`; `HbmPort.java` was not edited. Merge step: optionally call
`DroneEntityRegistration.register(modBus)` in `HbmPort` (the guard makes it a no-op if the
self-registration already ran) and merge the ten `merge/drone2/lang_*.json` fragments.

## Flight model (EntityDroneBase)

Server motion is the original: each tick the drone moves straight at its target by
`min(getSpeed(), distance)`, speed 0.125 in the base class, 0.375 (x3 express) for the
delivery drone and 0.625 for the request drone; a horizontal collision adds +1 to the
vertical motion for the next tick, exactly like the original `isCollidedHorizontally`
branch. `MoverType.SELF` replaces `moveEntity`. The client keeps the four smoke particles
at +/-1.125 blocks, y + 0.75, velocity (0, -0.2, 0); the original hand-rolled client
interpolation (`turnProgress` / `setPositionAndRotation2`) is replaced by the 1.20.1
tracking lerp, as with the ported conveyor items. Appearance is synched data (originally
watcher slot 10): 0 empty, 1 crate, 2 barrel. NBT keys are the original `tX`/`tY`/`tZ`/`app`.
A player hit destroys the base drone without drops (subclasses override with their drops).

## Delivery drone

18 cargo slots (stack limit 64, validity always false, original `IInventory` surface as the
port `Container`), one fluid load stored as fluid type + amount (original `FluidStack`
fields; NBT `fluidType` int id + `fluidAmount`, `Items` slot list, `load` express byte,
`chunkLoading` boolean — all original keys). Player hit: discard, drop every cargo stack and
the drone item of the variant from express/chunk-loading flags (original metadata math).
Chunk loading replaces the `ForgeChunkManager` ticket with `ServerLevel.setChunkForced` over
the chunks along the current motion segment with the original 8-block padding
(a port of `ChunkShapeHelper.getChunksAlongLineSegment`), diffed each tick and released on
removal.

Load/unload is driven by the crate, as in the original `TileEntityDroneCrate.updateEntity`:
`DroneCrateEntity.tick` now scans the block above the crate for slow (< 0.05) delivery
drones, retargets them at the linked point, and per mode copies slots 0..17 without merging
(sending/item), copies back into empty slots only (receiving/item), moves the whole tank
fill (sending/fluid) or unloads into a same-type tank keeping the excess on the drone
(receiving/fluid). Appearance changes and the `item.unpack` sound (0.5/0.75) match.

## Request drone and dispatch

Program entries are `BlockPos` targets (flight with the original +1 Y target override),
`DockEntity.Request` pickup patterns (the port form of the original `AStack` comp/dict
entries) and the `UNLOAD`/`DOCK` actions. Actions run only below 0.01 motion, wait 5 ticks
after pickup/unload, and probe 4 blocks straight down: provider pickup removes the first
whole matching stack (appearance 1, `item.unpack`); requester unload merges by item and
damage across stock slots 9..17 then the first empty slot (appearance 0 when emptied);
dock stores one request-drone item in an empty or matching (< 64) slot and the held cargo in
the next slot when free and in bounds (the port keeps `drone1`'s slot-9 guard; the original
could index slot 9 of a 9-slot dock), plays `block.storageClose` (2.0/1.0), and discards.
Failed docks and empty programs discard and drop the held item plus the request drone item,
like the original. NBT keeps the original `held`, `app`, `programSize` and `program<i>`
keys with `pos`/`unload`/`dock` types; for pickup entries the port writes the item registry
id, damage and mode (`comp`) or the tag mode (`dict`). The original reader fetched `id`/
`meta`/`dict` from the top-level compound instead of the entry compound (its own comment
calls both entry kinds broken); the port reads what it writes.

Dispatch is the original `TileEntityDroneDock` behaviour moved into the port dock:
`DroneNode.tick` still refreshes every 20 ticks and then calls `DockEntity.onDispatchTick`,
which checks for a `drone_request` item, plans with the existing `DroneNode.plan()` (same
5-attempt / 5-chunk / 10-hop limits), consumes one item only after a route exists, spawns
the programmed drone at the dock point (dock -> provider -> pattern -> requester -> unload
-> dock -> dock action), and plays `block.storageOpen` (2.0/1.0).

Transport waypoints got their missing ticker: `WaypointEntity.Transport.transportTick`
(server only) retargets slow delivery drones inside the offset point block at the linked
point, reusing the existing `targetFor` check. The original client particle line is not
ported.

## Items and recipes

`ItemDrone.useOn` requires the top face, spawns the delivery drone one block above the
clicked block (odd variants chunk-loading, variants above 0 express) and consumes one item;
the request variant spawns nothing but still consumes the clicked stack, as in the original.
The shift tooltip shows the original `.desc` lines. Recipes ported from `CraftingManager`
(lines 884-891) where every ingredient exists port-side: chunkloading upgrade and
express-chunkloading upgrade (ender pearl), request upgrade (`circuit_chip`), and the two
shapeless downgrades. Skipped, with reasons: the base PATROL recipe (its plastic-ingot and
steel-pipe ingredients have no verified port ids) and the two express recipes (they need a
1000 mB kerosene fluid-dict crafting ingredient, which has no port equivalent). The drone
items are otherwise creative-only.

## Renderer

`RenderDeliveryDrone` + `DroneMesh` draw the `Drone` group of the byte-identical
`models/machines/drone.obj` with `entityCutoutNoCull`, then `Crate` (appearance 1) or
`Barrel` (appearance 2), no yaw, texture by kind: request drones use `drone_request.png`,
express delivery drones `drone_express.png`, others `drone.png` — all byte-identical copies.
The original GL smooth-shading toggle has no 1.20.1 equivalent. The renderer registers
through a client `@Mod.EventBusSubscriber`; the dedicated-server GameTests do not exercise
it, so the client look is unverified.

## Deviations and skipped parts

- Item metadata flattened to five ids (battery-pack precedent above); dock matching is by
  item identity now, which is stricter than the original item+damage-meta check but
  equivalent for stacks this port produces.
- Client interpolation and the drone-link particle lines are not ported (see above).
- No entity lang keys: the original lang files have no names for the two entity ids, so the
  fragments carry only the five item names and descriptions. Locales without original
  drone strings (fr_fr, pl_pl, and the descriptions of de/ja/uk where the original files
  carry English) fall back to the original English text; it_it follows its original file,
  which is English.
- Base patrol and express crafting recipes skipped (see above).
- `DroneGameTests` (drone1) is unchanged; the widened `DockEntity`/`DroneCrateEntity`
  visibility and the new transport ticker / dispatch hook do not change its observed values.

## Files

New (lines): `entity/drone/EntityDroneBase.java` 138, `EntityDeliveryDrone.java` 266,
`EntityRequestDrone.java` 204, `ItemDrone.java` 94, `DroneEntityRegistration.java` 98,
`RenderDeliveryDrone.java` 60, `DroneMesh.java` 76, `Drone2GameTests.java` 312.
Edited: `block/drone/DockEntity.java` (public surface + dispatch), `DroneNode.java` (dispatch
hook), `WaypointEntity.java` (transport ticker), `DroneDock.java` (ticker routing),
`block/crate/DroneCrateEntity.java` (public + drone load/unload drive loop).
Resources: `models/machines/drone.obj`, 3 model textures, 5 item textures (byte-identical,
verified by hash), 5 item models, 5 recipes. Each `merge/drone2/lang_*.json` has 12 lines.

## Verification

Deleted `run/world` (and nether/end) and ran
`.\gradlew.bat build runGameTestServer --console=plain`. First run failed only
`dronerequesterdispatchendtoend` on a test-side cast (logistics waypoint is not a
`DroneLinkable`); after fixing the test, the clean run passed with **All 2156 required
tests passed :)**. The full log is `merge/drone2/TEST_OUTPUT.txt`. Existing drone1/crate2
tests pass unchanged.

`Drone2GameTests` (batch `drone2`, 10 tests): registration/ids/hitbox/no-spawn-eggs/recipes;
item placement spawn variants and request-item consumption; delivery NBT round trip, player
hit drops and chunk-segment helper; flight arrival and patrol speed; crate item and fluid
load/unload both directions; transport waypoint retargeting; manual request program
pickup -> unload -> dock return; empty program self-destruct drop; requester dispatch
end-to-end through the logistics network; packaged assets (obj groups, textures, models).
