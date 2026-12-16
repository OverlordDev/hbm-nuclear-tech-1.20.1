# dummyable2 — remaining BlockDummyable majors onto the generic layer

Continues `merge/dummyable1/NOTES.md`: the slice-local core+proxy machines that already
encoded exact original footprints now also sit on the shared layer — core blocks implement
`IMultiblock` with the exact original `MultiblockShape`, shell blocks implement `IDummyPart`
(`coreOf`/`coreBlock`/`isExtra` from their existing DX/DY/DZ+PORT state), port entities extend
`DummyProxyEntity` with the flags from the original `createNewTileEntity` tables, and shells
gained the original orphan removal (`MultiblockHelper.destroyIfOrphan` on neighbor change) and
redstone forwarding to the core. Placement (anchor/offset), fill order, per-part `use`
retargeting, tanks/ports and each machine's own dismantle (single core drop + one contents
spill) are unchanged; the slice tests for those machines still pass unmodified except where
noted below.

Enumeration basis: 175 original classes extend `BlockDummyable` directly (152) or through
`MachineAssemblyMachine`/`TurretBaseNT`/`RBMKBase`/`BlockRailWaypointSystem`/
`RailStandardCurveBase` (23). dummyable1 migrated drain, light/artillery turrets, industrial
boiler, combination oven shells, fracking/chimney shells, legacy3 shells and spot-checked
rails. This slice takes the prioritized majors not covered there.

## Migration table

Full = `IMultiblock` core + `IDummyPart` shells + `DummyProxyEntity` ports.
Behavioral = `IDummyPart` shells + orphan/redstone (multi-box union has no single-box shape;
the slice layout keeps owning the footprint, as fracking/chungus did in dummyable1).

| Machine | Original dims/offset, proxy flags | Status |
|---|---|---|
| Chemical plant | {2,0,1,1,1,1} o1, Combo inv+power+fluid (8 ring) | **Full**. Dismantle guard fixed so shell cleanup still runs when an explosion already destroyed the core cell. |
| Assembly factory | {2,0,2,2,2,2} o2, ProxyDyn inv+power+fluid (16 ring) | **Full**. |
| Chemical factory | {2,0,2,2,2,2} o2, ProxyDyn inv+power+fluid (26 cells) | **Full**; part keeps `IPortManaged`+`IConditionalItemAccess` (core answers per-cell slots at the shell's own position, verified in tests). |
| Cyclotron | {2,0,2,2,2,2} o2, Combo inv+power+fluid (12) | **Full**; `IPortManaged`+conditional kept. |
| PUREX | {4,0,2,2,2,2} o2, Combo inv+power+fluid (16) | **Full**; `IPortManaged` kept. |
| Pyro oven | {2,0,3,3,2,2} o3, Combo inv+power+fluid (6) | **Full**, plus two pre-existing rotation bugs fixed (below). |
| Fraction tower | {2,0,1,1,1,1} o1, Combo(false,false,true) fluid (4) | **Full**. |
| Refinery | {8,0,1,1,1,1} o1, Combo fluid+power+inv (4 corners) | **Full**. |
| Liquefactor / Solidifier | {3,0,1,1,1,1} o1, Combo(true,true,true) (5+core) | **Full** via shared `OilMachineBlock`/`OilMachinePartBlock`/`OilMachinePartEntity`; `coreBlock()` widened to public for `IDummyPart`. |
| Precision assembler | inherited {2,0,1,1,1,1} o1, Combo inv+power+fluid (8) | **Full**. |
| Orbus | {4,0,2,1,2,1} o1, Combo(false,false,true) at meta>=6 ports | **Full block-level** (`IMultiblock`+`IDummyPart`+orphan+redstone; analog output kept). Entity unchanged: every shell keeps its pre-existing fluid-proxy entity (slice deviation from the original meta>=6-only proxies); `isExtra` stays default-false because the part state carries no PORT flag/facing to distinguish the original port cells. |
| Radiolysis | {2,0,1,1,1,1} o0, Combo(true,true,true) (4) | **Full**; `IPortManaged` kept. |
| Ore slopper | {3,0,3,3,1,1} o3, Combo inv+power+fluid (8) | **Full**; `IPortManaged` kept. |
| Large turbine | {1,0,3,1,1,1} o1, Combo(false,true,true) (3) | **Full**, plus a pre-existing EAST/WEST placement crash fixed (below). |
| Industrial turbine | {2,0,3,3,1,1} o3, Combo fluid+power (7) | **Full**. |
| Coker | union (`getAllDimensions`), Combo inv+fluid (4) | **Behavioral**: shells are `IDummyPart` with orphan/redstone; port entity is `DummyProxyEntity` (inv+fluid); no `IMultiblock` (footprint is a five-box union owned by `CokerLayout`). |
| Catalytic cracker | union (`getAllDimensions`), Combo(false,false,true) fluid (8) | **Behavioral**, same pattern as coker. |

## Pre-existing bugs found and fixed (rotation)

- **Large turbine EAST/WEST crash**: part state encoded world offsets biased per-axis
  (DX by lateral radius 1, DZ by depth 3), so an EAST/WEST facing (depth axis along X)
  computed DX=-2 and threw on placement. Encoding is now world-offset biased by 3 on both
  axes (`LargeTurbinePartBlock`/`LargeTurbineBlock.createParts`); SOUTH placements resolve
  identically. Covered by the EAST-facing turbine test.
- **Pyro oven footprint never rotated**: `PyroOvenLayout.occupiedPositions` ignored facing
  (always the SOUTH 5x7 box), and the part encoding used per-axis radii. The layout now
  rotates via `MultiblockShape.rotate` (EAST/WEST transpose 5x7 to 7x5, per original
  `fillSpace`), placement/`canPlace` take the facing, part encoding biases both axes by 3,
  and dismantle scans the max bounding box filtered by `coreOf` instead of a facing-less
  footprint (also makes it correct when the core cell is already gone). The no-facing
  overloads delegate to SOUTH so existing slice tests are untouched.

## Skipped (documented, legacy behavior kept and spot-checked where feasible)

| Machine/group | Reason |
|---|---|
| Crane splitter | Still collapsed to one block with a virtual right half on the counter-clockwise neighbour (dummyable1 decision stands): a physical dummy cell carries its own splitter TE/travel direction in the original and would rewire `CraneSplitterEntity.enterFromBelt` + conveyor tests. Fallback spot-checked in dummyable2 tests. |
| Assembly machine (`MachineAssemblyMachine`) | Port deliberately ships the single block its slice chose; converting to the 3x3x3 dummyable would churn the assembly serializer test surface for placement only. Fallback spot-checked (no neighbour expansion). |
| Fusion torus + ports/controllers, ICF reactor/press | Visible textured variant shells / separate controller+press structures (`FusionLayout`/`IcfStructureLayout`), not invisible single-box dummies; orphan-removing a torus cell is not the original part-removal flow. Left slice-local. |
| Launch pads/tables, radar/dock/screen | `SatelliteMultiblockBlock` shape family with its own per-kind shells; already covered by the satellite slice tests. |
| Gas turbine | No port block exists (only `StartupDigits` mentions it); nothing to migrate. |
| Remaining slice-local machines (electrolyser, centrifuge family, batteries/FEnSU, deuterium/BigAssTank, CM ports, excavator, workshop machines, PWR, mixers, soldering, ammo press, annihilator, blast/arc furnaces, crystallizer, shredder, SILEX, exposure/E-press, mining laser, combustion/turbofan, sawmill, foundry, FEL, flare, firebox, condenser, fluid tanks/util, sat-dock parts, etc.) and non-machine dummyables (doors, lanterns, vending machine, cargo elevator, pylons, PA ring blocks, RBMK family, rails variants) | Same DX/DY/DZ slice-local encoding with correct footprints, own placement refusal and dismantle; migrating them is mechanical but large, and dummyable1 already documented this group as compatible-but-unmigrated. They keep working through their own slice tests; this slice took the prioritized majors listed above. |

## Tests

- New batch `dummyable2` (8 tests, `Dummyable2GameTests`): chemical plant shape/flags/
  proxy resolution + single-drop shell break with contents spill; assembly factory rotated
  footprint + chem factory conditional access through shells; cyclotron/PUREX shapes/ports;
  pyro oven EAST rotation + orphan + redstone forwarding and coker union resolution/orphan;
  fraction/refinery/liquefactor/solidifier/cracker ports and shapes; prec-assembler + Orbus
  footprint/resolution/single-drop dismantle; radiolysis offset-0 + ore slopper + large
  (EAST) / industrial turbines; explosion propagation through a corner shell (fraction
  tower, power 20 vs resistance 10, occluded cells removed by the dismantle chain) and the
  crane-splitter/assembly-machine legacy fallbacks.
- Kept to 8 tests deliberately: the runner places structures on a sequential grid, and a
  larger batch pushes the pre-existing `mushspreadtransposition` failure (its transposed-Y
  equals the grid z, which exceeds build height after batch shifts; known pre-existing
  flake at base 8bf7be4af, fixed on main separately) further over the limit. The 8-test
  batch still trips it — that failure is the pre-existing flake, not a dummyable2
  regression (all 8 dummyable2 tests pass).
- No existing test assertions were weakened or edited. Two of my first-draft assertions
  (Forge fluid/energy/item capabilities on chemical plant / chem factory / fraction tower)
  were corrected to the access those cores actually expose (proxy interfaces + conditional
  container access; the cores expose no Forge capabilities, before or after migration).
- No recipe/item/block counts changed; no new blocks, items or lang keys (hence no
  `lang_*.json` fragments this slice).

## Merge wiring

`HbmPort` needs **no change**: no new registrations — every migrated block/entity already
existed in its slice `DeferredRegister`. Nothing to fold into lang files.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**2439 GAME TESTS COMPLETE — 1 required test failed**, the known pre-existing flake
`mushspreadtransposition` (grid-z/build-height; fixed on main in 8d05c158b). All 8
`dummyable2` tests and every other pre-existing test passed (full log in `TEST_OUTPUT.txt`;
the single `MUSHDEBUG` instrumentation line from diagnosing the flake was stripped from
the copy, and the temporary instrumentation itself was reverted).
