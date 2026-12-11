# UNINOS power node network + red cable (`red_cable`)

Port of the original UNINOS power nodespace (`com.hbm.uninos.*`, `api.hbm.energymk2.Nodespace`)
and the red copper cable (`BlockCable` / `TileEntityCableBaseNT`) on top of the already ported
energy API (`IEnergyConnector` / `IEnergyProvider` / `IEnergyReceiver` / `PowerNet`).

## Files

`port-1.20.1/src/main/java/com/hbm/port/energy/`

| File | Port of |
| --- | --- |
| `PowerNode.java` | `com.hbm.uninos.GenNode` + `api.hbm.energymk2.Nodespace.PowerNode` |
| `NodeWorld.java` | `UniNodespace.UniNodeWorld` (per-dimension node map) |
| `UniNodespace.java` | `com.hbm.uninos.UniNodespace` + `NodeNet` link/lifecycle bookkeeping + the `TilePort` subscription pass |
| `CableEntity.java` | `TileEntityCableBaseNT` |
| `CableBlock.java` | `com.hbm.blocks.network.BlockCable` (red_cable) |
| `EnergyRegistration.java` | registration of block/item/block entity (+ test scaffolding) |
| `EnergyNodeEvents.java` | the `UniNodespace.updateNodespace()` call from `ModEventHandler` (ServerTick START) |
| `PowerTestContent.java` | test-only fake provider/receiver block entities |
| `PowerNodeGameTests.java` | game tests |

Resources: `assets/hbm/textures/block/cable_neo.png` (copied from the original
`textures/blocks/cable_neo.png`), `blockstates/red_cable.json`, `models/block/red_cable.json`,
`models/item/red_cable.json`, `data/hbm/loot_tables/blocks/red_cable.json`, plus
`blockstates/power_test_{provider,receiver}.json` and `models/block/power_test.json` for the test
blocks.

Lang fragments: `merge/cable/lang_<locale>.json` for all ten locales, value taken from the
original `tile.red_cable.name` (`block.hbm.red_cable`); all ten locales have the key, so no English
fallback was needed. Test output tail: `merge/cable/TEST_OUTPUT.txt`.

## Behaviour that is faithful

* Node model: position, six direction connections, `net`, `expired`, `recentlyChanged`; a node's
  net is allowed to be null until the nodespace pass, so `hasValidNet()` mirrors the original.
* `checkNodeConnection`: walk the connection points, look up neighbour nodes, skip nodes already
  in the same valid net, apply the mutual direction check (`checkConnection` with
  `skipSideCheck == false`), then `connectToNode` with the original size-based merge direction.
  Nodes left without a net get a fresh one.
* `joinLink` / `leaveLink` / `joinNetworks` / `destroyNet` follow `NodeNet`; `recentlyChanged` is
  set whenever a node's net changes, giving the original second re-check layer.
* Breaking or unloading a cable destroys its node and with it the whole net (original
  `popNode` → `net.destroy()`); the remaining nodes have no net and rebuild it on the next pass.
* Transfer is the untouched `PowerNet.update()` algorithm (`resetTrackers()` then `update()` once
  per server tick, in that order, exactly like `UniNodespace.updateNodespaces` →
  `updateNetworks`).
* Server tick: `EnergyNodeEvents` runs the nodespace on `ServerTickEvent.Phase.START` only, before
  machine ticks; there is **no** `LevelTickEvent` handler.
* Reaper: 5 minute counter (`5 * 60 * 20`) drops expired links and removes empty nets, as in the
  original.
* Nodes are stored per dimension (`ResourceKey<Level>` keyed `NodeWorld`), never in one global
  position map, so identical coordinates in different levels cannot collide.
* All static state is server-thread-only; nothing is mutated from packets or the client, and
  `UniNodespace.clearAll()` wipes everything on `ServerStoppedEvent` (also used between tests).

## Deliberate deviations / not ported

1. **Dynamic cable geometry.** The original computes its bounding box from `Library.canConnect`
   and draws arms with an ISBRH renderer. Not ported: the block always uses the 5.5/16 core cube
   (shape and collision) and a static cutout model of that cube. Connectivity, node behaviour and
   transfer are unaffected.
2. **`TilePort` / `TileEntityProxyCombo` replaced by an adjacency scan.** The port has no generic
   port proxies yet, so when a node is created/joins/changes net the net re-scans the six
   neighbours of all of its nodes and subscribes adjacent `IEnergyProvider` / `IEnergyReceiver`
   block entities that report `canConnect(opposite)`. Only the difference to the previous scan is
   applied to the `PowerNet`, so a handler is in a net exactly once (sets, plus a per-net record),
   and handlers that are removed, unloaded (`isLoaded() == false`) or refuse the side are dropped.
   The scan also runs every 20 ticks per dimension so newly placed machines connect. Bookkeeping
   lives in `UniNodespace.NetRecord` (`links`, `providers`, `receivers`), which is what `NodeNet`
   used to hold.
3. **`PowerNet` was not modified.** The earlier port contains only the transfer algorithm; validity
   and membership now live in `UniNodespace` (`NetRecord` + the active net registry).
   `PowerNode.hasValidNet()` asks `UniNodespace.isActiveNet(net)`, the equivalent of
   `NodeNet.isValid()` after `invalidate()`.
4. **Not ported:** `TileEntityCableSwitch` and the redstone-off state, the paintable/gauge/box/
   classic cable variants, `red_connector`, `red_wire_coated`, the gauge's traffic broadcast and
   `PowerNetProvider.spawnDebugParticles` (debug port particles need the packet layer).
5. **No crafting recipe.** The original is `" W " / "RRR" / " W "` with `plate_polymer` (W) and
   `MINGRADE.wireFine()` (R, fine red copper wire). Neither item is ported yet, so no substitute
   recipe was invented; the cable is in the Functional Blocks creative tab and has a loot table.
6. **Texture mapping.** The original renderer maps sub-rects of `cable_neo.png` onto cable arms.
   The static model maps the full 16x16 texture onto each face of the core cube.
7. **Nodes are runtime-only** (not saved), like the original nodespace: cables recreate their node
   on the first server tick after load, and chunk unload destroys it (so its net is invalidated and
   the remaining nodes rebuild on the next pass).
8. **Registration without touching `HbmPort`.** `EnergyRegistration` is a
   `@Mod.EventBusSubscriber(bus = MOD)` and attaches its `DeferredRegister`s from
   `FMLConstructModEvent`, which fires before the registry events while this mod is the active
   container. `EnergyNodeEvents` is the Forge-bus subscriber (tick + server stop).
9. **Test-only content.** `power_test_provider` / `power_test_receiver` are blocks with no item, no
   creative tab entry and no loot table; they exist only so the game tests can put a real
   provider/receiver block entity next to a cable. `PowerTestContent` documents this.
10. `CableEntity` implements `IEnergyConnector` (the port's connector contract) and keeps the
    original node factory as `createNode()`, since the 1.7.10 `IEnergyConductorMK2` interface does
    not exist in the port.

## Tests (all driven through `UniNodespace.tick(ServerLevel)`, no ServerTickEvent dependency)

1. `cableCreatesNode` – node is created on the first server tick, at the cable position, with six
   connections, and joins a net on the first nodespace pass.
2. `adjacentCablesJoinOneNet` – two adjacent cables end up in one net with two nodes; only one net
   exists.
3. `breakingCableInvalidatesAndRemainingNodeRejoins` – breaking one cable removes its node, the net
   is destroyed, and the remaining node rebuilds a single-node net on the next pass.
4. `providerAndReceiverExchangeThroughCableNet` – a fake provider and receiver next to the cable are
   subscribed (1 provider / 1 receiver) and 1000 power moves through the net; a second tick moves
   nothing more.
5. `handlerMustAcceptTheCableSide` – a provider that refuses the cable side is not subscribed;
   after it starts accepting, the 20-tick re-scan picks it up.
6. `unloadedHandlerIsPruned` – a provider that becomes unloaded is removed by the periodic re-scan
   (the net has no receivers, so `PowerNet` itself returns early and cannot be the one pruning).
7. `dimensionsDoNotShareNodes` – the same position in the overworld and the nether maps to
   different nodes, and ticking one dimension leaves the other intact.

`.\gradlew.bat build runGameTestServer --console=plain` → `All 108 required tests passed :)`
(101 pre-existing + 7 new), `BUILD SUCCESSFUL`.

## Implementation notes

* `UniNodespace.updateNodespace(MinecraftServer)` is the server-tick entry point (same name and
  place in the order as the original); `UniNodespace.tick(ServerLevel)` is the one-dimension
  equivalent used by tests. Both run `resetTrackers()`/`update()` on every active net.
* Cost of the adjacency scan: a node join/merge re-scans the whole net (six neighbours per node),
  and every net is re-scanned every 20 ticks per dimension. This is O(nodes) per scan, i.e. a
  placing player pays a rescan per newly placed cable, where the original paid O(1) per port. It is
  bounded by net size and accepted for this stage; the periodic rescan is what makes newly placed
  machines appear without a port proxy.
* A machine that touches cables of two nets that have not merged yet can be subscribed to both
  nets (the original could do the same through separate ports). Within one net the sets keep it in
  exactly once.
* Static nodespace state is intentionally not thread-safe beyond "server thread only"; the tests
  clear it explicitly, and `ServerStoppedEvent` clears it in normal play.
* `EnergyRegistration` obtains the mod bus through `FMLJavaModLoadingContext.get()`, the same call
  (and the same single deprecation warning under Forge 47.4.29) as `HbmPort`'s constructor; the
  automatic-subscriber class is injected during mod construction, before the registry events, so
  the deferred registers are attached in time.
