# HBM fluid network — stage 1

Stage 1 ports the typed UNINOS fluid network: fluid identity, tanks, the per-fluid transfer net,
the typed nodespace and the universal fluid duct. Barrel and machine integration is deliberately
left for the next stage; no existing ported machine was modified.

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-fluid`
Project: `port-1.20.1` (Forge 47.4.29 / Minecraft 1.20.1, Java 17)

## Result

```
.\gradlew.bat build runGameTestServer --console=plain
...
========= 153 GAME TESTS COMPLETE ======================
All 153 required tests passed :)
====================================================
BUILD SUCCESSFUL in 26s
```

153 = the 128 pre-existing tests + 25 new fluid tests. The exact tail is in `TEST_OUTPUT.txt`.

## Files

### `com.hbm.port.api.fluid`

| File | Original |
| --- | --- |
| `HbmFluid.java` | `com.hbm.inventory.fluid.FluidType` (id/name/colour/temperature only) |
| `HbmFluids.java` | type table of `com.hbm.inventory.fluid.Fluids` (NONE, AIRBLAST, FLUE only) |
| `IFluidUser.java` | `api.hbm.fluidmk2.IFluidUserMK2` |
| `IFluidProvider.java` | `api.hbm.fluidmk2.IFluidProviderMK2` |
| `IFluidReceiver.java` | `api.hbm.fluidmk2.IFluidReceiverMK2` |
| `IFluidStandardSender.java` | `api.hbm.fluidmk2.IFluidStandardSenderMK2` |
| `IFluidStandardReceiver.java` | `api.hbm.fluidmk2.IFluidStandardReceiverMK2` |
| `IFluidStandardTransceiver.java` | `api.hbm.fluidmk2.IFluidStandardTransceiverMK2` |
| `IFluidPipe.java` | `api.hbm.fluidmk2.IFluidPipeMK2` / `IFluidPipeSingle` |
| `IFluidConnector.java` | `api.hbm.fluidmk2.IFluidConnectorMK2` |

### `com.hbm.port.fluid`

| File | Original |
| --- | --- |
| `HbmFluidTank.java` | `com.hbm.inventory.fluid.tank.FluidTank` (storage/NBT only) |
| `FluidNet.java` | `api.hbm.fluidmk2.FluidNetMK2` |
| `FluidNode.java` | `com.hbm.uninos.GenNode` + `api.hbm.fluidmk2.FluidNode` |
| `FluidNodeKey.java` | `Pair<BlockPos, INetworkProvider>` nodespace key |
| `FluidNodeWorld.java` | `UniNodespace.UniNodeWorld` |
| `FluidNodespace.java` | `com.hbm.uninos.UniNodespace` (fluid provider) |
| `FluidNodeEvents.java` | `ModEventHandler.onServerTick` START block + registration hook |
| `FluidDuctBlock.java` | `com.hbm.blocks.network.FluidDuctBase` / `FluidDuctStandard` |
| `FluidDuctEntity.java` | `com.hbm.tileentity.network.TileEntityPipeBaseNT` |
| `FluidDuctItem.java` | `com.hbm.items.machine.ItemFluidDuct` |
| `FluidTestContent.java` | test-only provider/receiver blocks (analogue of `PowerTestContent`) |
| `FluidRegistration.java` | block/item/block-entity registration |
| `FluidClientEvents.java` | client item colours for the duct overlay |
| `FluidNetGameTests.java` | 10 transfer-algorithm tests |
| `FluidNodeGameTests.java` | 8 nodespace/duct lifecycle tests |
| `FluidDuctGameTests.java` | 5 end-to-end duct tests (incl. item placement and loot) |
| `FluidTankGameTests.java` | 2 tank contract tests |

### Resources

* `assets/hbm/blockstates/fluid_duct_neo.json`
* `assets/hbm/models/block/fluid_duct_neo.json` (static 5.5/16 cutout cube, `pipe_neo` texture)
* `assets/hbm/models/item/fluid_duct.json` (duct body + tinted overlay)
* `assets/hbm/textures/block/pipe_neo.png`, `pipe_neo_overlay.png` (original textures)
* `assets/hbm/textures/item/duct.png`, `duct_overlay.png` (original textures)
* `data/hbm/loot_tables/blocks/fluid_duct_neo.json` (drops `hbm:fluid_duct`, copies `type` → `Fluid`)

## Deviations and adaptations

1. **Registry location.** The port already has `com.hbm.port.fluid.HbmFluids` for the Forge
   `Fluid`/`FluidType` registrations used by the blast furnace, and it must not be touched. The
   typed identity registry therefore lives in `com.hbm.port.api.fluid.HbmFluids`. The two layers
   are intentionally not bridged in stage 1; Forge fluids remain a compatibility layer only.
2. **Only three fluids.** `NONE`, `AIRBLAST`, `FLUE`; ids 0/1/2 assigned in declaration order.
   The 1.7.10 table has ~150 entries that no ported machine can consume yet.
3. **NONE is disabled.** A duct with `NONE` creates no node, refuses connections and transfers
   nothing. The original would have built a real `NONE` network; the stage-1 contract disables it.
4. **Tank clamping.** `HbmFluidTank.setFill` clamps to `[0, max]` on every write (requested). The
   original only clamped on NBT read. `readFromNBT` clamps against the effective capacity. NBT
   supports the original prefix scheme (`prefix`, `prefix_max`, `prefix_type`, `prefix_p`) and the
   fixed single-tank scheme (`Fill`, `Max`, `Type`, `P`).
5. **`FluidNet`.** Transfer, speed caps, priority weighting, pressure buckets, provider weighting,
   the cumulative `totalAvailable -= received[p]` subtraction, the 100-iteration leftover pass and
   `fluidTracker` are unchanged. Additions: `FluidNet(HbmFluid, Random)` for deterministic tests
   and accessors used by tests. Defensive deviation: an out-of-range pressure range from a handler
   is clamped to `[0, HIGHEST_VALID_PRESSURE]` instead of throwing `ArrayIndexOutOfBounds`.
   The original's unused `timeout` field is omitted; the dead `transfered` field is retained.
6. **No `TilePort` proxy yet.** The original subscribes machines through `TilePort` proxies. As in
   the ported energy network, `FluidNodespace` scans the six neighbours of every node and
   subscribes adjacent `IFluidUser` block entities directly, using
   `canConnect(fluid, oppositeSide)`. A duct is not an `IFluidUser`, so ducts only connect through
   nodespace. The scan runs on join/merge and every 20 ticks per dimension, so a removed/unloaded
   handler is pruned.
7. **Nodes.** `FluidNode` keeps `positions[]` and `connections[]` as `Connection(target, dir)`
   records (the original `DirPos`). Multi-position nodes are supported and deduplicated in the
   nodespace pass. `FluidNodeKey(pos, fluid)` makes the fluid part of the address, so typed nodes
   can never join across fluids or dimensions.
8. **Duct geometry.** Dynamic arms/ISBRH and the connection-driven collision boxes are not ported.
   The block uses the 5.5/16 core cube, a static cutout model and the core shape for selection and
   collision. Behaviour is unaffected. `pipe_neo_overlay.png` ships for the future dynamic model
   but is not referenced by the static block model.
9. **Duct item and pipe interface.** 1.7.10 used item damage; the port stores the internal fluid
   id in the stack's `CompoundTag` under `Fluid` (int). `FluidDuctItem` extends `BlockItem` and hands
   the type to the block entity in `updateCustomBlockEntityTag`, which is what `BlockItem.place`
   calls after the block entity exists. No crafting recipe in stage 1 (as required); it is reachable
   from the creative tab and tests only. `IFluidPipe` names its accessors `getFluidType`/
   `setFluidType` because `BlockEntity#getType()` already exists in 1.20.1, and node creation moved
   from the interface to `FluidDuctEntity` (the original cast `this` to `TileEntity`; the modern
   entity already knows its position).
10. **Item name.** The base name is `item.hbm.fluid_duct`; the original appended the fluid's
    localized name. Stage 1 has no `hbmfluid.*` lang entries, so the suffix is not rendered yet.
11. **Duct interaction.** The original's right-click fluid-identifier path is not ported (the
    identifier item is out of scope). Type changes are available through
    `FluidDuctEntity.setFluidType` and are what the item and tests use.
12. **Duct lifecycle.** The node is reused or created on the first server tick. `setRemoved`
    destroys it; `onChunkUnloaded` is deliberately not overridden, matching the original pipe.
    A type change destroys the old node immediately and the next tick creates the new one.
    The type is saved as `type` (int) and synced via `getUpdateTag`; the client keeps the
    original's `lastType` re-render hook.
13. **Registration.** Stage 1 must not edit `HbmPort.java`. `FluidRegistration.register(IEventBus)`
    is idempotent and is called from the static initialiser of the `@Mod.EventBusSubscriber`
    `FluidNodeEvents`; Forge loads subscriber classes during mod construction, before registry
    events. Once the merge adds the call to `HbmPort`, the initialiser becomes a no-op. The
    client-only colour handler is a separate `Dist.CLIENT` subscriber so the dedicated server never
    loads client colour classes (an early attempt registering it on the mod bus crashed the
    dedicated server and is the reason for the split).
14. **Loot.** The block drops `hbm:fluid_duct` through a loot table whose `copy_nbt` function copies
    the block entity's `type` into the item's `Fluid` tag, preserving the duct's fluid.
15. **Chunk unload nuance.** Modern `LevelChunk` may call `setRemoved` itself when a chunk unloads.
    The port follows the requested contract (only `setRemoved` destroys, no explicit chunk hook)
    rather than adding a second path that would destroy nodes earlier.

## Tests

* `FluidNetGameTests`: basic transfer, provider/receiver speed caps, HIGHEST priority first,
  pressure buckets do not mix, cumulative availability subtraction, weighted provider debits,
  seeded rounding leftover, >int long values, unloaded-provider pruning, tracker accumulate/reset.
* `FluidNodeGameTests`: duct node creation with 6 connections, adjacent same-fluid ducts join,
  different fluids do not join, different dimensions do not join, break/rebuild, type change,
  chunk unload keeps the node, NONE creates no node.
* `FluidDuctGameTests`: provider → duct → receiver with `FluidTestContent` FLUE tanks, side refusal
  + periodic re-scan, pressure mismatch, item placement creates the typed entity, loot keeps the
  type.
* `FluidTankGameTests`: clamping/pressure/type reset, both NBT key schemes and read clamping.

## Not ported in stage 1

Barrel/machine integration, `TilePort` proxies, fluid identifiers, dynamic duct rendering,
`FluidTank` GUI/loading handlers, the remaining fluid types, and any Forge-fluid ↔ internal-fluid
bridge. These are stage-2 work.
