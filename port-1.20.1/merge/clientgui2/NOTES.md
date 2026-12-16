# Client GUI 2 — fluid-atlas pass for all remaining screens, sprite/needle/panel corrections

Package: `com.hbm.port.client.gui` (new `FluidGaugeSpecs` registry and `ClientGui2GameTests`)
plus in-place edits of the named screens/menus. **No `HbmPort.java` change** and no new
registration hook: every edited screen/menu was already registered by its slice, and the two
menu edits below only read already-synced data. No new items, blocks, recipes or assets: the
165 fluid tiles copied byte-identically by clientgui1 are reused, asserted recipe counts are
unchanged (chemical plant 82 and assembly 547 are pinned by the new tests), and there are **no
new lang keys**, so no `lang_<code>.json` fragments are needed (the restored launch-table panel
texts are the original hardcoded English literals, exactly as in 1.7.10; all other tooltips reuse
existing keys).

In-place sync-shape changes to be aware of at merge (both sides run the same code, so no
version skew inside one build):

- `TurretMenu.DATA_COUNT` 11 → 13 and `TurretEntity.containerData()` gains slots 11 (Fritz tank
  fill) and 12 (Fritz tank fluid id), 0 for every non-Fritz turret. This finally draws the
  original `GUITurretFritz` diesel gauge, which the port screen omitted entirely.
- `CompactLauncherMenu`/`LaunchTableMenu` gain `fuelTypeId()`/`oxidizerTypeId()` accessors over
  data slots that were already synced for the colour fills. No sync change.

## Gauge registry

`FluidGaugeSpecs` (pure data, server-loadable) lists all **131 gauges** converted in this slice
(117 vertical, 14 horizontal) with the exact top-left/size from the original
`FluidTank.renderTank` calls (whose `y` argument is the bottom edge, so
`top = bottom - height`) and the tank capacity where the screen uses a fixed entity constant
(`-1` = menu-synced per-tank capacity). Screens already converted by clientgui1 (drone crate,
ICF, chemfactory, orbus/precass tanks except the PrecAss y fix below, pyro oven, coker, ore
slopper, radiolysis, custom machine, gas turbine/heatex) are not repeated; they remain pinned by
`ClientGui1GameTests`.

## Per-screen status (original → port)

### Converted to the fluid atlas (`FluidGuiRenderer`, vertical bottom-up unless noted)

| Port screen | Original | Gauge geometry (top-left, size) |
|---|---|---|
| `ChemicalPlantScreen` | `GUIMachineChemicalPlant` | 16×34 at (8/26/44, 18) and (80/98/116, 18), cap `ChemicalPlantEntity.TANK_CAPACITY` |
| `PurexScreen` | `GUIMachinePUREX` | 16×52 at (8/26/44, 18) and (116, 36), cap `PurexEntity.TANK_CAPACITY` |
| `AssemblyFactoryScreen` | `GUIMachineAssemblyFactory` | module inputs 5×32 at (105/214, 20/76), outputs 5×16 at (105/214, 54/110), water/steam 7×52 at (232/241, 149). Coolant width bug fixed: the fill/tooltip used the 5 px module width for the 7 px coolant gauges |
| `DieselScreen`, `CombustionEngineScreen`, `FlareScreen` | `GUIMachineDiesel`, `GUICombustionEngine`, `GUIMachineGasFlare` | 16×52 at (35, 17) |
| `ElectrolyserScreen` | `GUIElectrolyserFluid` | (42/96/116, 18) 16×52, cap `ElectrolyserEntity.TANK_CAPACITY` |
| `ExcavatorScreen` | `GUIMachineExcavator` | (202, 18) 16×52 |
| `CrystallizerScreen` | `GUICrystallizer` | (35, 18) 16×52 |
| `CombinationOvenScreen` | `GUIFurnaceCombo` | (118, 18) 16×52 |
| `CompressorScreen` | `GUICompressor` | (17/107, 18) 16×52 |
| `TurbofanScreen` (fuel only) | `GUIMachineTurbofan` | (35, 17) **34**×52; the round blood gauge was already the original sprite, kept |
| `MiningLaserScreen` | `GUIMiningLaser` | (35, 72) **7**×52 |
| `LiquefactorScreen` / `SolidifierScreen` | `GUILiquefactor` / `GUISolidifier` | (71, 36) / (35, 36) 16×52 |
| `PumpjackScreen` | `GUIMachineOilWell` | oil (76, 22) 16×52 `OIL`, gas (112, 22) 16×52 `GAS` (fixed fluids, as the menu syncs fills only) |
| `RefineryScreen` | `GUIMachineRefinery` | input (12, 18) 16×70, fractions (64/82/100/118, 36) 16×52. The pipe sprites stay tinted by fraction colour, as in the original |
| `FrackingTowerScreen` | `GUIMachineOilWell` (tower) | oil/gas as pumpjack, solution (54, **45**) 6×32. Geometry fix: the port used `SOLUTION_Y = 77` (the original bottom edge) as the top |
| `HydrotreaterScreen` | `GUIMachineHydrotreater` | (35/53/125/143, 18) 16×52, caps 64,000/64,000/24,000/24,000 |
| `ReformerScreen` | `GUIMachineCatalyticReformer` | (35, 18) 64,000; (107/125/143, 18) 24,000 |
| `LargeTurbineScreen` | `GUIMachineLargeTurbine` | (62, 17) 512,000; (134, 17) 10,240,000 |
| `MixerScreen` | `GUIMixer` | (52/61, 18) 7×52 inputs, (126, 18) 16×52 output |
| `FusionBreederScreen` | `GUIFusionBreeder` | (26/134, 18) 16×52 |
| `FusionPlasmaForgeScreen` | `GUIMachinePlasmaForge` | (80, 18) 16×52, cap `FusionPlasmaForgeEntity.TANK_CAPACITY` |
| `FusionTorusScreen` | `GUIFusionTorus` | fuels (44/62/80/152, 18) 16×52; coolants (188/206, 46) 16×52, cap `FusionTorusEntity.COOLANT_CAPACITY` |
| `GasCentScreen` | `GUIMachineGasCent` | pseudo columns (16/32/138/154, 16) 6×52 drawn with the real tank fluid (`UF6`/`PUF6` via `menu.tankTypeId()`), as the original custom `renderTank` binds the UF6 tank texture. Deviation: the original stretches one quad; the atlas tiles it (same U range, V repeats per tile row) |
| `IcfPressScreen` | `GUIICFPress` | (44/152, 18) 16×52; the 4×52 muon gauge is not a fluid tank and stays a bar |
| `PwrScreen` | `GUIPWR` | (8/26, 5) 16×52, cap `PwrControllerEntity.TANK_CAPACITY` |
| `RbmkHeaterScreen` | `GUIRBMKHeater` | (68/126, 24) **14**×58 — the original `renderTank` width is 14 (the 16 px info box is only the tooltip); the port filled 16 |
| `BarrelScreen`, `BatteryTankScreen`, `MachineFluidTankScreen`, `BigAssTankScreen` | `GUIBarrel` / `GUIMachineFluidTank` | (71, 17) 34×52, fluid from the already-synced `menu.fluidId()` |
| `DfcScreen` | `GUICore`, `GUICoreReceiver`, `GUICoreEmitter`, `GUICoreInjector` | core (26/134, 17) 16×52 cap 128,000; injector (44/116, 17) 128,000; receiver/emitter (8, 17) 64,000 |
| `machines3.MachineScreen` (strand caster) | `GUIMachineStrandCaster` | water (82, 14) 16×24, steam (82, 65) 16×24, vertical |
| `VacuumScreen` | `GUIMachineVacuumDistill` | (44/80/98/116/134, 18) 16×52 |
| `UtilityScreen` | `GUIMachineOilWell` (derrick), `GUIOilburner` (burner) | derrick oil/gas (76/112, 22) 16×52 cap 64,000; burner fuel (44, 17) 16×52 cap 16,000, via the shared `gauge()` helper |
| `WatzScreen` | `GUIWatz` | (143/149/155, 26) 4×43 fixed `COOLANT`/`COOLANT_HOT`/`WATZ` |
| `PAScreen` | `GUIPADipole`, `GUIPAQuadrupole`, `GUIPADetector`, `GUIPASource`, `GUIPARFC` | (tankX, 36) and (tankX+18, 36) 16×52 cap 4,000 with `PERFLUOROMETHYL_COLD` (index 0) / `PERFLUOROMETHYL` (index 1); tankX per kind is already in `PAMenu` (RFC 89, quadrupole 116, others 134) |
| `SoyuzScreen` | `GUISoyuzLauncher`, `GUILaunchpadLambda` (+ legacy layout) | soyuz/legacy (152/170, 44) 16×52 cap 128,000; lambda (107/125, 26) cap 64,000. Fluids are fixed per layout exactly as `PadEntity` constructs them (lambda `GASOLINE_LEADED`/`PEROXIDE`, legacy `KEROSENE`/`OXYGEN`, soyuz `KEROSENE_REFORM`/`OXYGEN`); the menu syncs fills only |
| `LaunchPadScreen` | `GUILaunchPadLarge` | (125/143, 36) 16×52 over the port's dark track, fluids from `fuelTypeId()`/`oxidizerTypeId()`; the texture-less panel itself is unchanged |
| `CompactLauncherScreen`, `LaunchTableScreen` | `GUIMachineCompactLauncher`, `GUIMachineLaunchTable` | (116/134, 36) 16×34 full width — the port inset the fill by 1 px on both sides; the original `renderTank` spans the full 16 px |
| `TurretScreen` (Fritz only) | `GUITurretFritz` | **new gauge** (134, 63) 7×52, cap 16,000, drawn only for `textureIndex() == 10` (Fritz); see the sync note above. Tooltip at the original info box (134, 63, 7, 52) |

### Converted to the fluid atlas, horizontal (original orientation 1, reversed U)

| Port screen | Original | Gauge geometry |
|---|---|---|
| `AssemblyScreen` | `GUIMachineAssemblyMachine` | (8/80, **99**) 52×16, cap `AssemblyEntity.TANK_CAPACITY`. Geometry fix: the port drew at y=115, which is the original *bottom* edge; the top is 99 (hover boxes fixed too) |
| `PrecAssScreen` (already atlas since clientgui1) | `GUIMachinePrecAss` | same fix: `TANK_Y` 115 → **99** |
| `CyclotronScreen` | `GUIMachineCyclotron` | (11, **81**) 34×7, (11, **90**) 34×7, (107, **81**) 34×16. Geometry fix: the port used the original bottom edges (88/97/97) as tops, shifting all three gauges and their hover boxes down |
| `ArcWelderScreen` | `GUIMachineArcWelder` | (35, 63) 34×16, cap `ArcWelderEntity.TANK_CAPACITY` |
| `SolderingStationScreen` | `GUIMachineSolderingStation` | (35, 63) 34×16 |
| `ZirnoxScreen` | `GUIReactorZirnox` | steam (154, 56) 52×16, water (154, 74) 52×16. The CO₂ dial was already a smooth-gauge needle and stays one |
| `RotaryFurnaceScreen` (input) | `GUIMachineRotaryFurnace` | input (8, 36) 52×16 horizontal; steam/spent (134/152, 18) 16×52 vertical (in the table above). The port filled the input bottom-up inside its 16 px height; the original is orientation 1 |
| `machines3.MachineScreen` (rock mill) | `GUIMachineRockMill` | (8/80, 63) 52×16 horizontal (the port's shared `tank()` filled vertically; it now branches on `machine.mill`) |
| `machines7.MachineScreen` (supercomputer) | `GUIMachineSuperComputer` | (8/80, 54) 52×16 horizontal (same vertical-fill mistake in the port) |

### Originals that do not use the fluid atlas — converted to their own sprites/needles instead

| Port screen | Original drawing | Port now |
|---|---|---|
| `RbmkBoilerScreen` | texture strips: feed `(176, 58-i, 14, i)` at (126, 82−i); steam `(190, 24-j, 4, j)` at (91, 65−j) with the original `j++` adjustments | blits those exact strips from `gui_rbmk_boiler.png` (steam-type marker blit unchanged) |
| `RbmkOutgasserScreen` | strip `(188, 42-gas, 10, gas)` at (115, 66−gas) | blits that strip from `gui_rbmk_outgasser.png` |
| `SilexScreen` | tank strip rows 43 (PEROXIDE) / 50 (other) at (8, 42) height 7; buffer strip `(176, 109-f, 16, f)` at (26, 124−f) | blits both strips. Skipped: the 54×9 frame sprite at (7, 41) whose row (118 vs 109) depends on a recipe-conversion lookup the menu does not sync |
| `BlastFurnaceScreen` | `drawSmoothGauge` needles at (34, 80) and (34, 26), tip 5, colour `0x800000` for `tanks[0]`/`tanks[1]` | needle helper in the port's established 1 px-step style at (34, 80) air and (34, 26) flue, replacing the invented 5×10 bars |
| `FusionKlystronScreen` | power sprite `(194, 52-p, 16, p)` at (8, 70−p); smooth needles at (52, 80) output, (88, 80) air, (124, 80) power (`getSpeedScaled`); LED sprites at (160/170/180, 71) rows 0/8 | all restored. The port's invented compressed-air rectangle fill (76, 71, 18×52) is gone; the air hover box is back to the original (76, 71, 18, 18) and the missing output-energy stat at (115, 71, 18, 18) was added (plain text in port tooltip style) |

### Info panels restored (`GuiInfoPanels`, replacing fake filled "i" icons)

| Port screen | Panels |
|---|---|
| `GasCentScreen` | type 3 at (−12, 16), type 2 at (−12, 32), as in `GUIMachineGasCent` (tooltips unchanged) |
| `ZirnoxScreen` | type 2 at (−16, 36), type 3 at (−16, 52), type 6 at (−16, 68) when water ≤ 0, type 6 at (−16, 84) when CO₂ ≤ 4,000 — the original `GUIReactorZirnox` positions/types/conditions (the port's fake blue/orange/red glyphs had the same boxes) |
| `CompactLauncherScreen` | type 2 at (−16, 36) "Only accepts custom missiles / of size 10 and 10/15.", type 11 at (−16, 52) "Detonator can only trigger center block." |
| `LaunchTableScreen` | type 2 at (−16, 36) "Accepts custom missiles / of all sizes, as long as the / correct size setting is selected.", type 11 at (−16, 52) detonator text |
| `BreedingReactorScreen` | type 3 at (−16, 16), as in `GUIMachineReactorBreeding` (the port's fake icon had the same box and tooltip) |

### Not converted (already correct, or no fluid-tank gauge in the original)

| Screen | Reason |
|---|---|
| `CrucibleScreen` | Original draws molten material stacks as additive-blended tinted texture strips (`GUICrucible.drawStack`), not `FluidTank` gauges; materials are not `HbmFluid`s. The port's flat per-material `moltenColor` fill keeps the same geometry (34×79 at (17/62, bottom 97)) and per-material colours. Atlas conversion would be wrong here |
| `ArcFurnaceScreen` (molten column) | Same `drawStack` mechanism in `GUIMachineArcFurnaceLarge`; port fill keeps (152, bottom 106) 16×70 segmented by material colour |
| `RotaryFurnaceScreen` molten output gauge (98, 18) | Port-side molten material column; the original's three `renderTank` calls are the input/steam/spent tanks converted above |
| `machines3.MachineScreen` strand-caster molten gauge | Already a tinted strip blit from the caster texture in the port (matches the original's custom molten drawing); unchanged |
| `machines7.MachineScreen` drum tanks | Already texture-strip blits from `gui_drum.png` in the port, as in `GUIStorageDrum`; unchanged (tape drive/siren have no tanks) |
| `WoodBurnerScreen` | The liquid-burn tank gauge exists in the original only when `liquidBurn` is set; the port entity is solid-fuel only (its own notes state the liquid path is not ported), so there is correctly no gauge. Adding it needs the liquid burner itself, not a GUI change |
| `TurbofanScreen` blood gauge, `ZirnoxScreen` CO₂/heat/pressure dials | Already original sprites/needles; unchanged |
| All clientgui1 screens | Already atlas/panels since that slice; only the PrecAss y fix above applies |
| Upgrade info panels (many screens) | Still omitted where the port has no `IUpgradeInfoProvider` GUI (documented in each slice's notes); unchanged by this slice |
| Ghost recipe items outside chemfactory | Still not drawn in the recipe-cycling port screens (assembly factory, chemical plant, mixer, assembly, precass, …). The originals draw them from the global recipe-selector GUI, which those slices replaced with button cycling; mapping each machine's synced recipe inputs onto its input slots needs a per-machine slot audit beyond this slice's gauge work. Recorded here as the remaining known GUI gap of this group, not silently dropped |
| `ResearchReactorScreen` fake panel icons | No fluid gauge; its original panel types could not be confirmed from a `drawInfoPanel` call in the 1.7.10 tree, so it is left untouched rather than guessed |

## §D re-check

Closed here: tinted fluid gauges (the whole §D "fluid texture atlas replaced by tinted colour
fills" bullet), the `powergen2` tank-graphics half (already done in clientgui1), fake info-panel
icons on the screens above, the blast-furnace/klystron smooth gauges, and the missing Fritz
gauge. Already closed by clientgui1 and re-verified untouched: chemfactory ghost items,
startup digits, radiolysis panels/`IInfoProviderEC`, the ICF controller GUI, the satellite
terminal packet, wand editors and the radio/pneumatic hover hints. Still open and out of this
slice's scope (unchanged from the audit): TESR/model renderers, entity/mob renderers, look-at
HUD overlays, machine audio loops and particle bursts — live client visuals remain unverified
(GameTest is server-side), as in every prior slice.

## Tests

`ClientGui2GameTests` (batch `clientgui2`, 9 tests): gauge-spec totals (131 gauges, 14
horizontal) and exact per-screen tuples incl. capacities; registry coverage of all 51 converted
screen ids plus the invariant that sprite/needle/material screens have no atlas spec; atlas tile
math for the new orientations (cyclotron 34×7 mirrored remainder, Watz 4×43 rows, assembly
52×16 columns, 10⁹ mB fill without overflow, gas/plasma classification); class-byte pins that
52 screens reference `FluidGuiRenderer`; sprite/needle/panel pins (no `getColor` left in
boiler/outgasser/SILEX/klystron, `drawNeedle` present, `GuiInfoPanels` present); Fritz tank sync
(data count 13, fill/type slots, non-Fritz zeros); fluid tile files exist for the fluids these
screens draw (UF6/PUF6 chain, perfluoromethyl pair, Watz coolants, soyuz propellants, diesel/
balefire, steam family, hydrogen); server-safe loading (`FluidAtlas`/`FluidGaugeSpecs` contain
no `net/minecraft/client` references); recipe-count pins (chemplant 82, assembly 547).

Verification (clean world, `run/world` deleted):
`.\gradlew.bat build runGameTestServer --console=plain` — **2492 game tests, all passed**
(`TEST_OUTPUT.txt`, final clean run). Two earlier attempts are recorded honestly: run 1 failed
only this slice's own `fluidatlasmath...` test (it asserted `FT_Gaseous` on `HYDROGEN`, which
carries no such trait in the port; the test now uses `STEAM`, as clientgui1 does), and run 2
failed only the known flake `parasitemaggotisarthropodandhunts` (listed in the task brief; it
passed in runs 1 and 3). No test was weakened. Live in-game rendering (screens, blits, needles)
cannot be verified on the dedicated server and remains visually unverified.

## Registration / merge calls

No `HbmPort` change. Already-called entry points are untouched; the only sync-shape change is
`TurretMenu.DATA_COUNT` 11 → 13 with the matching `TurretEntity.containerData()` slots (same
code on client and server, menu constructors already parametrised by the constant). The
`CompactLauncherMenu`/`LaunchTableMenu` type-id accessors read existing slots. Optional explicit
calls are not needed.
