# tileport1 — TilePort / machine-port layer

Slice `tileport1` (audit_gaps REPORT.md §C cross-cutting TilePort item, §E item 10). Base commit
`c0f257d87`. No recipes or items were added or changed, so every previously asserted count
(Assembly 538/535/468, chemplant 82/0, anvil 112, plasma-forge 29/weld 11, soldering 25, press
21/WIRE 11, coils 8, CM 26, arc-welder 15, pyro oven 40/30, coker 33, cracking 12, fraction 19,
refinery 4, solidifier 47, liquefactor 34, Bobmazon caps/pages) is untouched.

## API design

Originals read completely: `tileentity/TilePort.java`, `tileentity/TilePortShapes.java`,
`tileentity/TileEntityLoadedBase.java` (setup/update/receive/provide/destroy block),
`module/portmanager/ModulePortManPower.java`, `module/portmanager/ModulePortManFluidAdaptive.java`,
plus every audited machine's `getPorts()`/`setup*Ports`/`updatePort*` calls.

New packages (no registry, no `HbmPort` wiring — see Integration):

- `com.hbm.port.api.tile` (API types)
  - `DirPos` (25 lines) — record of absolute target + direction; `compare(x,y,z)` as the original.
  - `PortDef` (76) — faithful `portPositions`/`portConnections` with `atPos`/`withCon`/`make`/
    `combine`; one addition, nullable `portSlots` for per-cell item slots (`withSlots`; `combine`
    keeps slots only when every merged def carries the same array).
  - `PortType` (60) — the `INetworkProvider` twin: `POWER` singleton or `fluid(HbmFluid)`; a null
    type and the `NONE` fluid disable the port, exactly like `TilePort.isEnabled`.
  - `IPortManaged` (13) — marker: block entities whose network participation is governed by
    TilePort nodes. `UniNodespace`/`FluidNodespace` neighbour scans skip them (directly, or via a
    resolved proxy core), so migrated machines connect only through their defined cells/directions
    and only while enabled. Unmigrated machines keep the legacy scan.
  - `IConditionalItemAccess` (31) — the original `IConditionalInvAccess` per-cell API:
    `getAccessibleSlotsFromSide(BlockPos, Direction)` plus gated insert/extract defaults.
- `com.hbm.port.tileport` (implementation)
  - `TilePort` (301) — instruction-faithful port: `setupOwner`/`setupType` (rebuild flag on value
    change)/`setupPort`/`setupPositions`/`setupConnections`; `update` tracks the node's net
    (`timeSinceNetworkChange`, unsubscribe from the previous net on change), rebuilds when flagged,
    creates/destroys the node by enabled state; `checkSubscribe`/`checkProvide` (re)subscribe the
    owner while `timeSinceNetworkChange < 2`, which fixes FIFO order inside the nets'
    `LinkedHashSet` entry sets; `enableIfMissing` reuses an existing node at the first position
    (original `getNode` behaviour); `oneToMany`/`manyToMany`; `getPowerNet`/`getFluidNet`.
    Power ports are single-cell `PowerNode`s (original power defs are built by `PortDef.make`
    from one cell); fluid passthrough ports are multi-position `FluidNode`s with the def's
    `DirPos` connections verbatim.
  - `TilePortShapes` (210) — every original shape, cell- and direction-exact: `around`, `mixer`,
    `horizontal`, `assembler`, `purex`, `comboven`, `refinery`, `flare`, `solderer`, `condenser`,
    `auxTower`, `bigTower`, `liquefactor`. Metadata shapes take the facing `Direction`;
    `getRotation(UP)` is `getCounterClockWise(Y)` (north -> west), as in the existing layouts.
  - `MachinePorts` (169) — the `TileEntityLoadedBase` port block as a per-machine manager:
    `setupAllPorts`/`setupPowerPorts`/`setupFluidPorts`/`setupFluidInPorts`/`setupFluidOutPorts`
    (setup is a no-op once a group exists, like the original), `updateAllPorts`,
    `updatePortFIFO` (fluid in, then out), `updatePortPIFIFO`, `updatePortPOFIFO`,
    `receivePower`/`providePower`/`receiveFluid`/`provideFluid` (with the original length guard
    and per-tick `setupType` refresh), `destroyAllPorts`. Tank arrays come from the owner's
    standard-receiver/sender interfaces unless pinned explicitly.
  - `ModulePortManPower` (73) — identity-tracked shape rebuild, `onlyInput`/`onlyOutput`;
    the unused original `enabled[]` field is retained for parity.
  - `ModulePortManFluidAdaptive` (118) — per-tank ports over the combined def, automatic
    type tracking from the cached tanks, `toggleInput`/`toggleOutput` per tank.
  - `PortDefs` (34) — groups the port's per-connection layout tables (pos+side lists) into one
    def per cell, preserving declaration order.
- Nodespace changes (small, targeted): `UniNodespace.refreshHandlers` and
  `FluidNodespace.resolveUser` skip `IPortManaged` block entities and proxy-resolved managed
  cores. Everything else about the scans is unchanged, which is what keeps unmigrated machines
  working byte-for-byte as before.

Per-tick semantics on migrated machines mirror the original call order exactly (setup, then
`updatePort*FIFO`, coolant subscribe/provide after for the chemical factory, etc.). Port nodes are
destroyed on `setRemoved`/`onChunkUnloaded`, the 1.20.1 equivalents of the original
`invalidate`/`onChunkUnload`.

## Per-machine migration

Migrated (29): each entry is core-entity wiring only (ports field, cached defs from the original
table, faithful per-tick calls, destroy on removal); dummy parts keep their capability forwarding
and are excluded from the neighbour scan through their managed core.

| Machine | Original calls | Port wiring |
|---|---|---|
| Battery (single-block) | `setupPowerPorts(solderer(meta))`, `updateAllPorts`, `providePower`, `receivePower` | `TilePortShapes.solderer(pos, FACING)` |
| Chemical factory | `setupPowerPorts(getPowerPorts())`, `setupFluidPorts(getFluidPorts())`, `updatePortPIFIFO`, coolant delegate ports | original 26-def power/fluid tables; `DelegateChemicalFactory` owns WATER-in/SPENTSTEAM-out on the 4 coolant cells only; outer tank getters restored to the original 12/12 (coolant removed) |
| Cyclotron | `setupAllPorts(getPorts())`, `updatePortPIFIFO` | layout's 12 defs; conditional per-cell slots ported (`IConditionalItemAccess` on core + part) |
| PUREX | `setupAllPorts(purex shape)`, `updatePortPIFIFO` | layout's 16 defs (= `TilePortShapes.purex`) |
| Converter HE->RF / RF->HE | `setupPowerPorts(around)`, `updateAllPorts`, receive/provide | around shape |
| Deuterium extractor | `setupAllPorts(around)`, `updatePortPIFIFO` | around shape (virtual `getTilePorts`) |
| Deuterium tower | inherited tick, own `getPorts()` | override groups layout ports into the original 4 two-direction defs |
| Autosaw | `setupFluidPorts(around)`, `updatePortFIFO` | around shape |
| Electric furnace | `setupPowerPorts(around)`, `updateAllPorts`, `receivePower` | around shape |
| RTG | `setupPowerPorts(around)`, `updateAllPorts`, `providePower` | around shape |
| Radiolysis chamber | `setupAllPorts(flare)`, `updatePortPOFIFO` | layout flare cells grouped |
| Ore slopper | `setupAllPorts(custom 8)`, `updatePortPIFIFO` | layout's 8 facing-based defs grouped |
| Charger station | `setupPowerPorts(single faced-away def)`, `updateAllPorts`, `receivePower` | single def at `FACING.opposite` (shared `PowerReceiver` base) |
| Tesla coil | `setupPowerPorts(around)`, `updateAllPorts`, `receivePower` | around shape (shared `PowerReceiver` base) |
| Hydrotreater | `setupAllPorts(refinery)`, `updatePortPIFIFO` | layout refinery cells grouped |
| Industrial boiler | `setupFluidPorts(getPorts())`, `updatePortFIFO` | layout cells grouped |
| Orbus (barrel subclass) | barrel `setupFluidPorts(getPorts())`, `updatePortFIFO`; own 8-def `getPorts()` | original formulas: reversed facing + DOWN-rotation walk, 4 down + 4 up at y+4 |
| Precision assembler | `setupAllPorts(assembler)`, `updatePortPIFIFO` | `TilePortShapes.assembler` |
| Coker | `setupFluidPorts(refinery)`, `updatePortFIFO` | layout cells grouped |
| Pyro oven | `setupAllPorts(custom)`, `updatePortPIFIFO` | layout cells grouped |
| Fraction tower | `setupFluidPorts(flare)`, `updatePortFIFO` | layout cells grouped |
| Catalytic cracker | `setupFluidPorts(custom)`, `updatePortFIFO` | layout cells grouped |
| Refinery | `setupAllPorts(refinery)`, `updatePortPIFIFO` | layout cells grouped |
| Solidifier | `setupAllPorts(liquefactor)`, `updatePortPIFIFO` | layout cells grouped |
| Liquefactor | `setupAllPorts(liquefactor)`, `updatePortPIFIFO` | layout cells grouped |
| Pumpjack | `TileEntityOilDrillBase` `setupAllPorts`, `updatePortPIFIFO` | layout cells grouped |
| Combination oven | `setupFluidPorts(comboven)`, `updatePortFIFO` | `TilePortShapes.comboven` |
| Fracking tower | `TileEntityOilDrillBase` calls, `horizontal` shape | `TilePortShapes.horizontal` |

Skipped, with reasons:

- **Batteries socket / FEnSU / BAT9000** — their original classes contain no
  `setupPowerPorts`/`setupAllPorts` call (verified by grep for socket/REDD); they connect through
  `BlockDummyable` proxy parts, which the port parts already are. Only the single-block battery,
  the one original `setupPowerPorts` user, migrated.
- **Fluid valves (`fluidvalves1`)** — the original valve tiles are duct-network devices
  (`UniNodespace` direct, no `TilePort` anywhere in `TileEntityFluidValve`); the port entities
  already model them as fluid nodes. Nothing to migrate; the audit mention came from the missing
  fluid-copier/look-overlay companions, not from a port layer.
- **Chemical plant** — keeps its part-proxy + scan path (also the legacy-fallback proof in the
  migration); not one of the audit-named machines for this slice.
- **Converter drain/funnel, ICF press, industrial generator, deuterium big tank** — not migrated
  in this slice (drain/funnel and big tank still connect through the scan; the big tank shares
  `DeuteriumPartEntity` with the tower, and the resolved-core skip keeps it on the legacy path).
- **Capacitor (power3)** — port-side it is a conductor-only connector (`IEnergyConnector`, no
  receiver/provider handler and no original `setupPowerPorts` user under an equivalent class);
  nothing for a TilePort to subscribe.
- **Vacuum distill, catalytic reformer, gas flare, oil well** — no port-side entities exist for
  them in this tree, so there is nothing to migrate.
- All other original TilePort users outside the audit list (turrets, turbines, assembly machines,
  etc.) are unmigrated and keep working through the legacy scan/proxy paths, which are unchanged
  except for the managed-machine exclusion.

One behaviour change to note: the chemical factory's water/spent-steam tanks are no longer
reachable on every port (the port's earlier documented simplification). They now connect only on
the four coolant cells through the delegate, exactly as the original; the recipe tanks connect on
the fluid ports. `ChemFactoryLayout`/`CyclotronLayout` visibility was widened to `public` so the
slice tests can assert against the same tables the machines build from.

## Tests

New batch `@GameTest(batch = "tileport1")` in `TilePortGameTests` (10 tests): shape tables cell-
exact against the originals (incl. solderer for NORTH, `make`/`combine` semantics and slot-set
merging); TilePort lifecycle (node creation, rebuild flag, NONE-type absence, toggle off/on);
FIFO subscription order through two adjacent mutual ports (incl. duplicate-subscribe dedupe);
fluid type-switch rebuild (WATER -> STEAM -> NONE); potato battery charging through its solderer
north port and refusing the cell above; chemical factory spent steam refused at a corner ring
port and flowing through the coolant port; cyclotron 12 defs vs layout, conditional slot teams on
core and part, real power flow; PUREX 16 defs identical to `TilePortShapes.purex` plus power flow;
`ModulePortManFluidAdaptive` toggles and shape-rebuild; legacy scan fallback still carrying exact
power provider -> cable -> receiver.

Existing tests updated (assertions unchanged in every case; only the machine tick the original
requires was added, plus loop headroom where exact delivery now needs the subscription tick):
`ChemFactoryGameTests.portsConnectThroughBothNodespaces` (steam now routed through a true coolant
cell found via `getCoolantPort()`, machine ticks added, power loop 150 -> 200 passes);
`PyroCokerGameTests` (coker fluid rig, pyro power loop bound 10 -> 20);
`ConvertersGameTests` (RF->HE rig); `UtilMachinesGameTests` (fracking power/oil rigs, oven smoke
duct rig); `LiquefactorGameTests` (liquefactor steam, solidifier receive, solidifier power);
`PumpjackGameTests` (fluid, power); `RefineryGameTests` (fluid, power);
`CrackerGameTests` (both fluid phases); `FractionGameTests` (both fluid phases);
`IndustrialGameTests` (hydrotreater fluid rig; power loop bound 20 -> 25). These tests previously
passed through the passive proxy scan without ever ticking the machine; with TilePorts the machine
tick is what creates/subscribes the ports, as in the original `updateEntity`.

Verification (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Final run: 2266 tests in 65 batches, 2265 passed, 1 failed (see tail in `TEST_OUTPUT.txt`). The
single failure, `damageresistancedefaultsandtooltip`, is pre-existing at the base commit and
unrelated to this slice: it asserts a tooltip line contains `"FIRE"`, but the lang value of
`damage.category.FIRE` is `"Fire"`, so the resolved string can never match; this slice touches no
armor, damage-resistance, or lang files (verified in the diff). It is not in the known-flake list
given for this task and was left untouched per the no-unrelated-test-edits rule. The first run of
this slice additionally failed the 17 port-flow tests listed above (fixed as described, assertions
unchanged) and the known flake `blastradiiandblockdestruction` (passed on the re-run).

## Deviations

- `DEBUG_PORT_VIEW` particle diagnostics from the original `checkSubscribe`/`checkProvide` are
  not ported (no equivalent server-config debug draw in the port).
- `TilePort.setupType` compares `PortType` by value; the original compared provider identity,
  which was safe there because fluid providers are singletons. `PortType.fluid(...)` allocates.
- Node reuse at the first position (original `getNode` behaviour) means two power defs sharing a
  cell share the first-created node and its directions — the original behaves the same way.
- `TilePort.isEnabled()` is public (originally protected) so port managers/tests can assert it.
- Vanilla hoppers still receive the face-slot union (`getSlotsForFace`); the faithful per-cell
  answers are exposed through `IConditionalItemAccess` on cores and parts, since 1.20 inventory
  access is face-based. Slot validation (`canPlaceItem`/extract rules) is unchanged.
- Fluid/power handler subscription for migrated machines now happens on the machine tick with
  the original two-tick window; in live play this is indistinguishable from the original because
  block entities tick every game tick. Manual-tick game tests must tick the machine (done above).

## Integration

No `HbmPort` change is needed: the slice adds no registries, block/entity types, menus, or
recipes — only API/implementation classes consumed by already-registered machine entities, plus
the two nodespace scan exclusions. There is therefore no guarded `register(IEventBus)` call to
add at merge time. Lang: no new keys (the API surfaces no player-facing text), so the ten
`merge/tileport1/lang_<code>.json` fragments are empty objects documenting "no new keys"; existing
lang JSONs are untouched. No new blocks/items, hence no new textures.

File inventory: new `api/tile/{DirPos,PortDef,PortType,IPortManaged,IConditionalItemAccess}.java`,
`tileport/{TilePort,TilePortShapes,MachinePorts,ModulePortManPower,ModulePortManFluidAdaptive,PortDefs,TilePortGameTests}.java`;
edited `energy/UniNodespace.java`, `fluid/FluidNodespace.java`, the 29 machine entities listed
above (plus battery/chemfactory/cyclotron parts), `block/power3/{PowerReceiver,Charger,Tesla}.java`,
layout visibility in `ChemFactoryLayout`/`CyclotronLayout`, and the ten test files listed under
Tests. Not committed.
