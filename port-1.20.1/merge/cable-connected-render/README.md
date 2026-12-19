# Connected red-cable rendering

The `red_cable` block used to render as an isolated 5.5/16 cube. The original `BlockCable` drew arms into every neighbour that `Library.canConnect` accepted (energy connectors, cables and machines), so cables visibly connected. An audit of all 4,186 `models/item` JSON files found no missing textures or parents; the cable geometry was the actual gap.

## Changes

- `CableBlock` now has the six `north/east/south/west/up/down` boolean properties. `canConnectTo` mirrors `Library.canConnect`: the neighbour block entity must be an `IEnergyConnector` (through `IEnergyProxy` when applicable) and accept the opposite side. States are recomputed on placement and on neighbour changes; the client receives the state and does not run the check itself.
- `getShape` and `getCollisionShape` return the cached union of the core and the connected arms (64-entry cache).
- `assets/hbm/blockstates/red_cable.json` is now a seven-part multipart (core plus six arms), with six `models/block/red_cable_arm_<side>.json` models using `hbm:block/cable_neo`. The item model still points at the core model.
- The six arm models no longer draw their outer end cap. Two adjacent cables used to draw coplanar caps at the block boundary, which z-fought into a visible seam that looked like a gap.
- `CableRenderGameTests` checks arm growth against a real energy receiver, shrinking after removal, no connection to stone, collision matching the visible shape, the multipart conditions and every arm model/resource.

The energy network logic itself was not changed: node connectivity still comes from `CableEntity.createNode()`.
