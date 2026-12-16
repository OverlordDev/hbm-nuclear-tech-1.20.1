# dummyable3 — last prioritized BlockDummyable families onto the generic layer

Continues `merge/dummyable1/NOTES.md` and `merge/dummyable2/NOTES.md`. This slice takes
the prioritized leftovers those two slices documented as skipped: the crane splitter
(virtual-half fallback), the assembly machine (single-block fallback), the fusion
torus/ICF structures (visible variant shells / separate controller+press structures),
the launch pads and satellite family, and the gas turbine (previously recorded as
"no port block" - the powergen2 slice does ship one, as `Machine.GAS`).

Enumeration basis: 179 original classes extend `BlockDummyable` directly (152) or through
`MachineAssemblyMachine` (1: MachinePrecAss), `TurretBaseNT` (9), `RBMKBase` +
`RBMKPipedBase` (13), `BlockRailWaypointSystem` (2) or `RailStandardCurveBase` (2).
dummyable1 migrated 34 classes, dummyable2 another 18. This slice migrates 14 more;
the full audit table at the end accounts for every one of the 179.

## Migration table (this slice)

Full = `IMultiblock` core with the exact original shape/offset + `IDummyPart` shells +
`DummyProxyEntity` ports with the original flags. Behavioral = `IDummyPart` shells with
orphan removal/redstone (multi-box union or sparse layout keeps owning the footprint, as
fracking/chungus/coker did before).

| Machine | Original dims/offset, proxy flags | Status |
|---|---|---|
| Assembly machine (`MachineAssemblyMachine`) | {2,0,1,1,1,1} o1, Combo inv+power+fluid on the 8 distinct `makeExtra` ring cells (12 authored face entries; duplicate `makeExtra` calls are no-ops) | **Full**. The port's deliberate single block is gone: placement (offset 1, up-front refusal via `MultiblockShape.canPlace`) fills 26 `machine_assembly_machine_part` shells, 8 of them `AssemblyPartEntity` proxies. New block + entity type + blockstate; no item. |
| Crane splitter | {0,0,0,0,0,1} o0, every cell a full splitter TE (no proxies) | **Full physical**. Placement fills the counter-clockwise neighbour with `crane_splitter_part` carrying its own `CraneSplitterEntity` like the original dummy metadata; the part is itself a belt/enterable whose travel direction is the dummy-metadata rotation (the core facing). Screwdriver on the dummy edits the core's right ratio, on the core the left (original `onScrew` by cell). Core implements `IMultiblock`; breaking either cell dismantles with one core drop. New block; the splitter entity type now covers both blocks. |
| Fusion torus | bounding {4,0,7,7,7,7} o7, sparse 15x15x5 layout, Combo inv+power+fluid on 25 port cells | **Behavioral+**. Core implements `IMultiblock` with the bounding shape/offset (placement now actually moves the core 7 behind the anchor and refuses obstructed layouts up front); the visible variant shells implement `IDummyPart` (`isExtra` = port) with orphan removal and redstone forwarding; `FusionTorusPortEntity` is now a `DummyProxyEntity` (inv+power+fluid) keeping its energy/fluid receiver surface. Dismantle stays in `FusionTorusBlock` because the footprint is the sparse `FusionLayout` (924 shells), not the full bounding box. The layout is 90-degree symmetric, so the rotated port set matches the authored one. |
| ICF reactor (`MachineICF`) | main {5,0,1,1,8,8} o1 + two wing boxes, Combo inv+fluid on 5 ports | **Behavioral**. Shells are `IDummyPart` with orphan/redstone; `IcfPartEntity` is a `DummyProxyEntity` (inv+fluid, keeps `WorldlyContainer` forwarding for hoppers). Two pre-existing rotation bugs fixed: shell state now carries the placement facing, so `core()` resolves correctly for EAST/WEST vessels (it previously applied local offsets on world axes), and dismantle scans the facing-rotated footprint instead of the world-axis box. The press/controller stay single blocks (plain `BlockContainer` originals). |
| Launch pad | {0,0,1,1,1,1} o1, Combo inv+power+fluid on the 4 corner `makeExtra` cells only | **Full**. Exact shape/offset placement with up-front refusal (replacing the post-placement refund drop); only corner cells carry a proxy entity now - the edge cells had none in the original and have none here (test updated). |
| Large launch pad | {0,0,4,4,4,4} o4, proxies on every cell: 8 ports inv+power+fluid, 72 inv-only | **Full**, with the per-cell flags above (`PadPartEntity` now a `DummyProxyEntity` deciding flags from the part index). |
| Rusted launch pad | {0,0,1,1,1,1} o1, no proxies | **Full behavioral**: shape/offset placement + `IDummyPart` shells, still entity-less. |
| Large radar (`MachineRadarLarge`) | {4,0,1,1,1,1} o1, Combo power-only on the 4 horizontal neighbours | **Full** via `SatelliteMultiblockBlock`/`SatellitePartBlock`: shape from `MultiblockShape`, shells resolve the core from state, proxy entities only on the 4 power ports, redstone only from those cells. |
| Satellite dock (`MachineSatDock`) | {0,0,1,1,1,1} o1, Combo inventory on every dummy cell | **Full**: every shell carries an inventory-only `DummyProxyEntity`. |
| Radar screen (`MachineRadarScreen`) | {1,0,0,0,1,0} o0, no dummy entities | **Full**: no entity on screen dummies (test updated). Pre-existing rotation bug fixed: the side cell now follows the rotated dimensions (clockwise of the facing), not counter-clockwise. |
| Gas turbine (`MachineTurbineGas`) | {2,0,1,1,4,5} o1, Combo(false,true,true) on 6 ports | **Full** via the powergen2 family: `MachineBlock` implements `IMultiblock` per kind with the exact original shapes, `MachinePart` is an `IDummyPart` with orphan/redstone, and its `Proxy` is a `DummyProxyEntity` keeping the slice's per-cell fluid/power port masks. (dummyable2's "no port block" note was wrong about the current tree.) |
| Steam engine / Stirling / Heatex (`MachineSteamEngine`, `MachineStirling`, `HeaterHeatex`) | {1,0,5,1,1,1,1} / {1,0,1,1,1,1} / {0,0,1,1,1,1}, o1 | **Full**, same powergen2 family migration as the gas turbine. |

Also covered by the same pattern without new behavior: the satellite `Shape` enum now
carries its `MultiblockShape`, and `RadarLinkerItem` resolves screen shells from state
(screen dummies no longer have an entity to ask).

## Pre-existing bugs found and fixed (rotation)

- **ICF EAST/WEST core resolution**: `IcfPartBlock.core()` subtracted local (dx,dz) on
  world axes, so for EAST/WEST facings (lateral axis along Z) shells pointed at a wrong
  core; `IcfStructureLayout.dismantle` likewise scanned the unrotated box and would miss
  wing cells for EAST/WEST. The part state now stores the placement facing, `core()`
  rotates through it, and dismantle follows `positions(core, facing)`.
- **Radar screen side cell**: `occupiedPositions` placed the screen's second column
  counter-clockwise of the facing for every facing; the rotated original dimensions put
  it clockwise. Now derived from `MultiblockShape` like every other shape.

## Skipped (documented; legacy slice-local behavior kept)

| Group (original classes) | Reason |
|---|---|
| Fusion stage-2 machines + klystrons: `MachineFusionBoiler`, `MachineFusionBreeder`, `MachineFusionCollector`, `MachineFusionCoupler`, `MachineFusionKlystron`, `MachineFusionKlystronCreative`, `MachineFusionMHDT`, `MachineFusionPlasmaForge` | The fusion slices deliberately collapsed these to one functional block each and shortened every network node to sit just outside that block (`FusionMachineBlock`/`FusionKlystronBlock` docs). The originals are multi-box unions with custom `fillSpace` (MHDT/plasma forge add 5-8 extra boxes). Restoring physical bodies would move all klystron/plasma nodes back to core-relative offsets and rewire the stage-1/2 network tests for placement only. Single-block fallback kept and spot-checked in the dummyable3 batch (breeder). |
| Soyuz family: `SoyuzLauncher`, `LaunchpadSoyuz`, `LaunchpadLambda` | Custom multi-box unions (`SoyuzLauncher` declares zero dimensions and fills seven boxes by hand, including the 58-long tower arms). The port's `Layout` type already materialises the exact footprint with entity-bound `PadPart.bind` cells (same block, `PART` state) plus a legacy locked-EAST path. A state-derived `coreOf` would need new offset properties over the full ~17x11x17 range and a rework of form/dismantle; the footprint, placement refusal and dismantle are already exact through the layout. |
| RBMK family: `RBMKBase`, `RBMKPipedBase` and `RBMKAbsorber/Blank/Boiler/Cooler/Heater/Moderator/Outgasser/Reflector/Rod/Storage`, `RBMKControl`, `RBMKControlAuto`, `RBMKConsole`, `RBMKCraneConsole`, `RBMKAutoloader` | Player-stacked reactor columns: each block is a 4-high column core inside a reactor stack, and the rbmk slice owns column assembly, control-rod insertion and the console/crane interactions. Generic dismantle semantics do not apply per column. |
| Particle accelerator: `BlockPABeamline`, `BlockPADetector`, `BlockPADipole`, `BlockPAQuadrupole`, `BlockPARFC`, `BlockPASource` | Own slice (`pa_part` shells, height offsets -1..2). Exact footprints already; not part of this slice's prioritized list. |

| Remaining slice-local machines (64): `DeuteriumTower`, `FractionSpacer`, `FurnaceIron`, `FurnaceSteel`, `HeaterElectric`, `HeaterFirebox`, `HeaterOilburner`, `HeaterOven`, `MachineAmmoPress`, `MachineAnnihilator`, `MachineArcFurnaceLarge`, `MachineArcWelder`, `MachineAshpit`, `MachineBigAssTank`, `MachineBigAssTank9000`, `MachineBlastFurnace`, `MachineCatalyticReformer`, `MachineCentrifuge`, `MachineCombustionEngine`, `MachineCompressor`, `MachineCompressorCompact`, `MachineCondenserPowered`, `MachineConveyorPress`, `MachineCrucible`, `MachineCrystallizer`, `MachineEPress`, `MachineElectrolyser`, `MachineExcavator`, `MachineExposureChamber`, `MachineFEL`, `MachineFluidTank`, `MachineGasCent`, `MachineGasFlare`, `MachineHeatBoiler`, `MachineHephaestus`, `MachineHydrotreater`, `MachineIGenerator`, `MachineIntake`, `MachineMiningLaser`, `MachineMixer`, `MachineOilWell`, `MachinePress`, `MachinePump`, `MachinePumpjack`, `MachineRadGen`, `MachineReactorBreeding`, `MachineRockMill`, `MachineRotaryFurnace`, `MachineSILEX`, `MachineSawmill`, `MachineSolarBoiler`, `MachineSolderingStation`, `MachineStrandCaster`, `MachineSuperComputer`, `MachineTowerLarge`, `MachineTowerSmall`, `MachineTurbofan`, `MachineVacuumDistill`, `MachineWoodBurner`, `ReactorResearch`, `ReactorZirnox`, `Watz`, `WatzPump`, `ZirnoxDestroyed` | Each already encodes its exact original footprint through its own part block (DX/DY/DZ(+PORT) state resolving the core), placement refusal and single-drop dismantle, with per-slice GameTests covering the same contract this layer formalizes; several also carry slice-specific port logic (conditional slot access, per-face rules, TF/heat proxies) that a blanket conversion would have to re-verify machine by machine. dummyable1/2 documented this group the same way; converting all 64 is mechanical churn across dozens of registrations for no behavioral gain beyond the orphan/redstone uniformity the prioritized families above now have. |
| Non-machine dummyables (15): `BlockCargoElevator`, `BlockDoorGeneric`, `BlockLantern`, `BlockLanternBehemoth`, `BlockNetworkSeparator`, `BlockVendingMachine`, `FlowControlPump`, `MachineBatteryREDD`, `MachineBatterySocket`, `PylonLarge`, `PylonMedium`, `PylonRedWire`, `RadioAUTOCAL`, `RadioTelex`, `Substation` | Visible multi-cell structures (doors, lanterns, vending machine, cargo elevator, pylons) or network blocks owned by their slices (batteries, fluid valves, radios, substation) with their own part/state encoding and tests; not invisible single-box machine shells, so the generic layer does not apply without a per-slice redesign. |

Full audit accounting: 179 originals = 34 (dummyable1) + 18 (dummyable2) + 14 (this
slice: assembly machine, crane splitter, fusion torus, ICF reactor, launch pad, large
launch pad, rusted launch pad, large radar, satellite dock, radar screen, gas turbine,
steam engine, stirling, heatex) + 113 skipped above (8 fusion stage-2/klystron +
3 soyuz + 17 RBMK + 6 PA + 64 slice-local machines + 15 non-machine).

## Tests

- New batch `dummyable3` (8 tests, `Dummyable3GameTests`): assembly machine exact shape,
  EAST rotation, placement refusal and 26-shell/8-port footprint; shell item access through a
  port proxy (handler slot 0 = container input slot), orphan cleanup with one contents spill,
  and shell-break dismantle with exactly one core drop; crane splitter physical dummy cell,
  per-cell travel directions, screwdriver-by-cell ratios, and split halves riding
  core -> dummy -> north without being consumed; fusion torus bounding shape/offset-7
  placement with layout refusal, 924 shells / 25 port proxies with flags, and single-drop
  dismantle; ICF reactor EAST-facing parts resolving to the core (rotation regression),
  407 shells / 5 ports, far-end dismantle; launch pads at their exact offsets with
  corner-only / 8+72 / no proxy splits and large-pad refusal; satellite large-radar power
  ports with redstone forwarding only from port cells, screen clockwise side cell with no
  dummy entities, dock inventory proxies and orphan cleanup; gas turbine exact shape,
  90-cell footprint, power/fluid port resolution, orphan cascade, plus the collapsed
  fusion-breeder fallback spot-check.
- Existing tests updated where the old approximations differed from the original (all
  stronger, none weakened): `DummyableGameTests.craneSplitterLegacyFallbackKeepsSingleCell`
  renamed/reworked to the physical dummy; `Dummyable2GameTests` explosion test's crane and
  assembly fallback sections now assert the physical forms (8 assembly ports);
  `AssemblyGameTests.blockPlacesWithFacingAndDropsItself` now asserts offset placement,
  per-facing shell fill and core-first cleanup; `MissileGameTests` pad builder uses anchor
  semantics and asserts corner-only proxies; `Missile3GameTests` large/rusted pad builders
  use anchor semantics; `SatelliteGameTests` screen-shell assertion now expects no entity
  and a state-resolved core (the original).
- No recipe/item/block-count assertions changed: the two new blocks
  (`machine_assembly_machine_part`, `crane_splitter_part`) register no items, and no recipe
  counts moved (assembly 547/544, chemplant 82/0 et al. untouched).

## Merge wiring

`HbmPort` needs **no change**: every migrated block/entity already existed in its slice
`DeferredRegister`, and the two new part blocks were added to registers `HbmPort` already
registers (`AssemblyRegistration`, `CraneRegistration` - the latter's splitter entity type
now also covers the part block). No guarded self-registration was needed. At merge time,
fold the 10 `merge/dummyable3/lang_*.json` fragments into the corresponding
`assets/hbm/lang/<locale>.json` files (keys `block.hbm.machine_assembly_machine_part`,
`block.hbm.crane_splitter_part`). The crane part blockstate is byte-identical to the
splitter's; the assembly part blockstate is the air-model style used by the other part
blocks.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**2491 GAME TESTS COMPLETE — All 2491 required tests passed** (full log in
`TEST_OUTPUT.txt`). Three interim runs caught and fixed, in order: the assembly port
count (8 distinct `makeExtra` cells, not 12 authored entries), the assembly placement
test's cleanup order, the crane test's belt-end assumption, a stale block entity left by
the torus `BUILDING` guard skipping `super.onRemove()`, and the face-relative handler
slot indexing of `SidedInvWrapper` in the proxy-insert assertion. None of the known
unrelated flakes fired in the final run.
