# Drone logistics for Forge 1.20.1

`ModBlocks.java` lines 1926–1931 give all five blocks hardness 0.1 and resistance 10. They inherit stone step sound. All drop themselves with the standard explosion survival condition.

| Block | Original block and tile | Port | Values and behavior |
| --- | --- | --- | --- |
| `drone_dock` | `DroneDock`, `TileEntityDroneDock` | `DroneDock`, `DockEntity` DOCK | Iron full cube, tool required, 9 slots, no sided access, spills 0–8. Dock point one above. 176 × 185 GUI, 3 × 3 at (62,17). Route search radius 5 chunks, 5 attempts, 10 hops per leg, 1,000 iterations per depth. |
| `drone_crate_provider` | `DroneDock`, `TileEntityDroneProvider` | `DroneDock`, `DockEntity` PROVIDER | Iron full cube, tool required, 9 slots, all sides insert only, spills 0–8. 176 × 186 GUI, 3 × 3 at (62,17). Offers copies of nonempty slots. Pickup removes first matching whole stack. |
| `drone_crate_requester` | `DroneDock`, `TileEntityDroneRequester` | `DroneDock`, `DockEntity` REQUESTER | Iron full cube, tool required, 18 slots. 176 × 186 GUI. Single-item ghost filters 0–8 at (98,17), stock 9–17 at (26,17). All sides extract stock only. Only stock spills. Requests one match for each empty or mismatched paired slot. Unload merges by item and damage across stock, then uses first empty slot. |
| `drone_waypoint` | `DroneWaypoint`, `TileEntityDroneWaypoint` | `DroneWaypoint`, `WaypointEntity.Transport` | Circuits, six faces, no collision. Click +1, sneak −1, default height 5, clamp 1–15. `pos` int[3] defaults to (−1,−1,−1). Target requires Y ≠ −1, speed < 0.05 and intersection with the unit cube at the offset point. Destination (x+0.5,y,z+0.5). |
| `drone_waypoint_request` | `DroneWaypointRequest`, `TileEntityDroneWaypointRequest` | `DroneWaypoint`, `WaypointEntity` | Circuits, six faces, no collision. Automatic relay at facing × height from block, default 5, setter clamps 1–15. Saves `height` only. Original has no click or linker action. |

Both waypoint outlines occupy 6–10/16 on each transverse axis and 0–10/16 from the support on the mounting axis. Losing support drops the waypoint. The port uses sturdy face or full collision as the original solid face or normal block check. The existing `radio_torch` model implements the original `RenderRTTY` geometry. Item models are flat as in `shouldRender3DInInventory`.

## Containers and network

All screens blit from (0,0) of `gui_drone_<role>.png`, with centered title at y=6 and inventory label at (8,height−94). Slot pitch is 18. Player rows start at (8,103), hotbar at (8,161). Access checks tile identity and squared distance ≤128. Sneaking passes. Inventory limit 64. NBT uses `items`, byte `slot`, optional `name` and `mode0` through `mode8`. Break spills use 10–30 per split, offset 0.1 + random × 0.8, Gaussian velocity × 0.05 with +0.2 Y.

Requester clicks copy the cursor without consuming it. Right-click cycles the existing `CranePatternMatcher` modes. The flattened item registry uses wildcard by default, exact item plus damage, and sorted item tags for ore dictionary modes. Legacy subtype and bedrock-grade special cases are absent. Menu data slots sync mode indices. The original separate filter packet permission check (<20 blocks) is superseded by the open menu's stricter distance check.

`DroneNode` publishes snapshots every 20 ticks. It expires 2,000 ms leases on local lookup, so distant expired records can remain until lookup or level collection. Discovery covers ±2 chunks and adds at most 5 new neighbors per refresh. Both directions require clear collision rays within 24 blocks. A dock or logistics waypoint must be at one end. Powered providers/requesters are inactive for matching. `plan()` builds dock → provider → requester → dock legs with the original breadth-first limits. No items are consumed by planning.

`DroneLinker` stores the clicked block's `x`, `y`, `z` on the item, sets the previous endpoint's `pos` to the current point, advances even after losing the previous endpoint, and clears on air use. The original linker stacks to 1. The existing crate exposes `getPoint()` and `setNextTarget()` via `DroneLinkable`. Its destination is one above the crate.

## Dependencies and deviations

- `EntityRequestDrone`, `EntityDeliveryDrone` and the drone item variants are absent. No automatic dispatch, flight, chunk loading, entity pickup, unload, return, or drone sounds occur. The future dispatcher should check for a REQUEST drone every 20 ticks and consume one only after a route succeeds. The original request drone speed is 0.625, action threshold <0.01, downward ray 4 blocks, delay 5 ticks after pickup/unload. `DockEntity` provides inventory operations for the caller. Return accepts one drone in an empty or matching slot below 64 and places leftover cargo in the next empty adjacent slot if available. The port guards the original out-of-bounds slot 9 access and leaves unaccepted cargo with the caller.
- None of these five blocks has a fluid tank. Original transport transfer belongs to `TileEntityDroneCrate` and requires a delivery drone. It transfers up to 18 corresponding slots at once without merging or a full tank load up to 64,000 mB, retaining excess on same-type unload. The original delivery speed is 0.375 or 3× express. The existing crate's network/tank behavior is unchanged.
- Legacy look overlays, particle lines, held linker HUD and description tooltips are absent. Client rendering was not exercised by the dedicated server.

## Merge and verification

`DroneRegistration.register(IEventBus)` is guarded and called by `FMLConstructModEvent`. `DroneScreen` registers on the client mod bus. Merge the ten language fragments and include `#hbm:drone1_mineable` in the vanilla pickaxe tag. French and Polish lack all nine original strings and use English. The blocks use Functional Blocks and the linker uses Tools and Utilities.

`CraftingManager` lines 893–899 supply the vertical recipes. Green or blue dye over redstone torch over basic circuit yields 4 transport or logistics waypoints. Logistics waypoint over steel crate over advanced circuit, orange dye or yellow dye yields dock, provider or requester respectively. Transport waypoint over basic circuit makes the linker. Dye inputs use Forge tags.

Deleted `run/world` and ran `.\gradlew.bat build runGameTestServer --console=plain`. All 1,771 required tests passed on the first run in 9m 58s. `TEST_OUTPUT.txt` contains the full log. The nine new tests cover registration/values/loot/recipes, dock menu and return, provider pickup, filter persistence, unloading and spills, six-face support, transport arrival, crate linking and logistics path depth. The server tests do not simulate a live drone flight.

## File counts

| Java file under `src/main/java/com/hbm/port/block` | Lines |
| --- | ---: |
| `drone/DockEntity.java` | 156 |
| `drone/DroneDock.java` | 66 |
| `drone/DroneGameTests.java` | 221 |
| `drone/DroneLinkable.java` | 8 |
| `drone/DroneLinker.java` | 56 |
| `drone/DroneMenu.java` | 95 |
| `drone/DroneNode.java` | 150 |
| `drone/DroneRegistration.java` | 75 |
| `drone/DroneScreen.java` | 59 |
| `drone/DroneWaypoint.java` | 60 |
| `drone/WaypointEntity.java` | 68 |
| `crate/DroneCrateEntity.java` | 252 (+5/−5) |

Resource line counts per file follow the three container IDs and two waypoint IDs above. Blockstates have 7 and 34 lines respectively, block models 8 and 6, item models 3 and 6. Linker item model has 6 lines. All five loot tables have 19 lines each. Block recipes have 23 lines each and linker recipe 19. The pickaxe tag has 8 lines. All 15 PNGs and 10 animation metadata files (5 lines each) were checked byte-for-byte against the originals. Each `lang_*.json` has 11 lines. The build log has 238 lines.
