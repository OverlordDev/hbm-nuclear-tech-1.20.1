# Copy tool / fluid-copiable system (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.item.copytool` (item, keys, network, registration, tests);
API: `com.hbm.port.api.copy`.

Original sources: `com.hbm.interfaces.ICopiable`, `com.hbm.tileentity.IFluidCopiable`,
`com.hbm.tileentity.IMetalCopiable`, `com.hbm.items.tool.ItemSettingsTool`,
`com.hbm.items.ModItems` (`settings_tool`), `com.hbm.crafting.ToolRecipes` line 124,
`com.hbm.util.Either`, `com.hbm.handler.HbmKeybinds` (`TOOL_ALT` = left Alt/`KEY_LMENU`,
`TOOL_CTRL` = left Control/`KEY_LCONTROL`), `com.hbm.main.ClientProxy` key-state mapping,
original lang (`item.settings_tool.name`, `hbm.key.copyToolAlt`, `hbm.key.copyToolCtrl`) and
`assets/hbm/textures/items/settings_tool.png`.

## Files

New Java:

- `api/copy/ICopiable.java` (42) - `getSettings`/`pasteSettings`/`infoForDisplay` with 1.20.1
  signatures (`Level`/`BlockPos`/`CompoundTag`/`Player`); source id/display take the `Block`
  (the port equivalent of `Either<TileEntity, Block>`: a block entity exposes its block, the
  values are unchanged - description id for `getUnlocalizedName()`, translated name for
  `getLocalizedName()`).
- `api/copy/IFluidCopiable.java` (81) - original defaults method for method: `getFluidIDToCopy`
  (every non-noID tank type in tank order, port ids via `HbmFluid.getId()`), `getTankToPaste`
  (first receiving tank of a transceiver, `null` otherwise - the original receiver/sender-only
  quirk is kept), snapshot key `fluidID` int array, paste through `setTankType` with
  `HbmFluids.fromId`, display info = fluid unlocalized names. One guard: an empty receiving
  array yields `null` where the original indexed element 0.
- `item/copytool/ItemSettingsTool.java` (159) - `useOn` port of `onItemUseFirst`: block entity
  first (fluid-proxy part cells resolve to their core, the `BlockDummyable` replacement), then
  a block implementing `ICopiable`. Shift-right-click copies (`tileName`, `copyIndex` 0,
  `inputDelay` 0, `displayInfo` list - original keys), plain right-click pastes entry
  `copyIndex`. Copy/failure chat lines and the three tooltip lines are the original literals;
  the source line shows the stored description id (no `.name` suffix in 1.20.1). `inventoryTick`
  ports `onUpdate`: server-side held-main-hand alt cycling with the original `inputDelay > 4`
  debounce, wrap over `displayInfo`, and the selected line in the action bar every 5 ticks
  (the multi-line inform-packet HUD has no 1.20.1 equivalent).
- `item/copytool/CopyToolKeys.java` (46) - server key state for `TOOL_ALT`/`TOOL_CTRL`
  (the `HbmPlayerProps` replacement), cleared on logout.
- `item/copytool/CopyToolNetwork.java` (61) - `hbm:copy_tool` simple channel, one
  `KeyStateMessage(alt, ctrl)` per state change (the `KeybindPacket` port, following
  `PoweredArmorNetwork`).
- `item/copytool/CopyToolClient.java` (52) - client key mappings `hbm.key.copyToolAlt`
  (left Alt) and `hbm.key.copyToolCtrl` (left Control) under the existing `hbm.key` category.
- `item/copytool/CopyToolRegistration.java` (55) - `settings_tool`, stack size 1, tools tab;
  guarded `register(IEventBus)` plus `@Mod.EventBusSubscriber` `FMLConstructModEvent`
  self-registration. `HbmPort.java` is not edited.
- `item/copytool/CopyToolGameTests.java` (275) - 6 tests, batch `copytool1`.

Edited existing port files:

- 47 block entities gained `implements IFluidCopiable` (import + interface only; the defaults
  do the work): BarrelEntity, MachineFluidTankEntity, BigAssTankEntity,
  DeuteriumExtractorEntity (DeuteriumTowerEntity inherits), CyclotronEntity, IcfReactorEntity,
  IcfPressEntity, AutosawEntity, HeatBoilerEntity, IndustrialBoilerEntity, HydrotreaterEntity,
  PyroOvenEntity, CokerEntity, OreSlopperEntity, RadiolysisEntity, CombinationOvenEntity,
  FrackingTowerEntity, CrackerEntity, FractionTowerEntity, LiquefactorEntity, RefineryEntity,
  SolidifierEntity, PumpjackEntity, DerrickEntity, ReformerEntity, LargeTurbineEntity,
  IndustrialTurbineEntity, ChungusEntity, CondenserEntity, CondenserPoweredEntity,
  TurbofanEntity, DieselEntity, PumpEntity (Steam/Electric pumps inherit), BlastFurnaceEntity,
  ExcavatorEntity, MixerEntity, CrystallizerEntity, SolarBoilerEntity, RotaryFurnaceEntity,
  SolderingStationEntity, ArcWelderEntity, MachineDrainEntity, WatzEntity, DroneCrateEntity,
  LaunchPadEntity, LaunchPadLargeEntity, PadEntity (soyuz; SoyuzPadEntity inherits).
- Custom overrides at ElectrolyserEntity (tank 0), CompressorEntity (compression),
  CombustionEngineEntity (isOn/throttle), FlareEntity (isOn/doesBurn), HeaterEntity.Burner
  (isOn/burnRate) and HeaterEntity.Electric (setting only, plain `ICopiable`),
  HeatExchanger (toCool + hot tank), GasTurbine (own-tank defaults), TurretFritzEntity
  (copy-only), FluidValveEntity/FluidCounterValveEntity/FluidPipeAnchorEntity (pipe type),
  DuctEntity (paint/fluid/exhaust branching), and gated shared classes Engine (steam only),
  machines5 MachineEntity (vacuum/hephaestus), machines3 MachineEntity (thresher),
  machines7 MachineEntity (storage drum, paste null). `block/fluidvalves/FluidValves.java`
  gained the shared `pastePipeType` helper (original `TileEntityPipeBaseNT.pasteSettings`).

New assets/data:

- `data/hbm/recipes/settings_tool.json` - original `ToolRecipes` pattern ` P /PCP/III`
  (iron plate `hbm:plate_iron`, analog circuit `hbm:circuit_analog`, polymer plate
  `hbm:plate_polymer`), result 1.
- `assets/hbm/models/item/settings_tool.json`, `assets/hbm/textures/item/settings_tool.png`
  copied byte-identically (SHA-256 `6A3642A5...A5840` both sides).
- `merge/copytool1/lang_<code>.json` x10: `item.hbm.settings_tool`,
  `hbm.key.copyToolAlt`, `hbm.key.copyToolCtrl` from the original `.lang` files.
  Missing in the originals and therefore English fallback: de_de item name (1 key), fr_fr (3),
  it_it (3), pl_pl (3).

Not edited: `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals,
unrelated tests. No creative-tab or recipe-count test asserts totals affected by this item
(checked: no tools-tab size or crafting-recipe total assertions exist; anvil construction
counts `AnvilRecipes`, not crafting recipes).

## Original implementors: wired vs skipped

Every original `IFluidCopiable` implementor (57 files via
`rg "IFluidCopiable" src/main/java/com/hbm`) mapped to its port class:

| Original | Port | Paste behaviour |
|---|---|---|
| TileEntityMachineFluidTank / TileEntityBarrel / TileEntityMachineBigAssTank (extends barrel) | MachineFluidTankEntity / BarrelEntity / BigAssTankEntity | default (transceiver) |
| TileEntityDeuteriumExtractor (+Tower subclass) | DeuteriumExtractorEntity (+Tower inherits) | default |
| TileEntityMachineCyclotron | CyclotronEntity | default |
| TileEntityICF / TileEntityICFPress | IcfReactorEntity / IcfPressEntity | default (press receiver-only: copy only) |
| TileEntityHeatBoiler / TileEntityHeatBoilerIndustrial / TileEntityMachineHydrotreater | HeatBoilerEntity / IndustrialBoilerEntity / HydrotreaterEntity | default |
| TileEntityMachinePyroOven / TileEntityMachineCoker | PyroOvenEntity / CokerEntity | default |
| TileEntityMachineOreSlopper / TileEntityMachineRadiolysis | OreSlopperEntity / RadiolysisEntity | default |
| TileEntityFurnaceCombination | CombinationOvenEntity | default (sender-only: copy only) |
| TileEntityMachineCatalyticCracker / FractionTower / Liquefactor / Refinery / Solidifier / CatalyticReformer | CrackerEntity / FractionTowerEntity / LiquefactorEntity / RefineryEntity / SolidifierEntity / ReformerEntity | default (liquefactor sender-only) |
| TileEntityOilDrillBase (Pumpjack, OilWell, FrackingTower subclasses) | PumpjackEntity / DerrickEntity / FrackingTowerEntity | default |
| TileEntityCondenser (+TileEntityCondenserPowered subclass) | CondenserEntity / CondenserPoweredEntity | default |
| TileEntityMachineVacuumDistill / TileEntityMachineHephaestus | machines5 MachineEntity (vacuum/geo kinds, gated) | default, gated |
| TileEntityElectrolyser | ElectrolyserEntity | `getTankToPaste()` = tanks[0] (original override); metal copy skipped, see deviations |
| TileEntityMachineCompressorBase | CompressorEntity (Compact/Normal inherit) | original compression override |
| TileEntityMachineCombustionEngine | CombustionEngineEntity | original isOn/burnRate override |
| TileEntityMachineGasFlare | FlareEntity | original isOn/doesBurn override |
| TileEntityHeaterOilburner | HeaterEntity.Burner | original isOn/burnRate override, clamp `10 * multiplier()` = `10 * (od + 1)` |
| TileEntityHeaterHeatex | HeatExchanger | original toCool override; own-tank defaults (port class is no `IFluidUser`, intentionally not added to the fluid network) |
| TileEntityMachineTurbineGas | GasTurbine | own-tank defaults (same reason) |
| TileEntityMachineTurbofan / TileEntityMachineDiesel | TurbofanEntity / DieselEntity | default |
| TileEntityMachinePumpBase (Steam/Electric subclasses) | PumpEntity (subclasses inherit) | default over each subclass's tanks |
| TileEntityMachineBlastFurnace / Excavator / Mixer / Crystallizer | BlastFurnaceEntity / ExcavatorEntity / MixerEntity / CrystallizerEntity | default (excavator/crystallizer receiver-only) |
| TileEntitySolarBoiler | SolarBoilerEntity | default |
| TileEntityMachineRotaryFurnace / SolderingStation / ArcWelder | RotaryFurnaceEntity / SolderingStationEntity / ArcWelderEntity | default (soldering/welder receiver-only) |
| TileEntityMachineAutosaw | AutosawEntity | default (receiver-only) |
| TileEntityMachineDrain | MachineDrainEntity | default (receiver-only) |
| TileEntityWatz | WatzEntity | default |
| TileEntityDroneCrate | DroneCrateEntity | default |
| TileEntityLaunchPadBase (LaunchPad + LaunchPadLarge subclasses) | LaunchPadEntity / LaunchPadLargeEntity | default (receiver-only) |
| TileEntitySoyuzLauncher | PadEntity (SoyuzPadEntity inherits) | default (receiver-only); note the original class never implemented `IFluidUserMK2`, so original copy on a soyuz launcher casts and fails - the port class does implement the receiver interface and copies |
| TileEntitySteamEngine | powergen2 Engine (STEAM kind, gated) | default, gated; the port tick re-forces STEAM/SPENTSTEAM each tick like the original |
| TileEntityStorageDrum | machines7 MachineEntity (DRUM kind, gated) | copy only (sender original; `getTankToPaste()` null) |
| TileEntityTurbineBase (IndustrialTurbine, Chungus subclasses) | IndustrialTurbineEntity / ChungusEntity | default |
| TileEntityMachineLargeTurbine | LargeTurbineEntity | default |
| TileEntityMachineThresher | machines3 MachineEntity (thresher kind, gated) | default, gated |
| TileEntityTurretFritz | TurretFritzEntity | copy only (own-tank `getFluidIDToCopy`; paste null, receiver-only original) |
| TileEntityFluidValve / TileEntityFluidCounterValve (extend TileEntityPipeBaseNT) | FluidValveEntity / FluidCounterValveEntity | pipe-type copy/paste, ctrl recursion |
| TileEntityFluidPipeAnchor | FluidPipeAnchorEntity | pipe-type copy/paste, ctrl recursion incl. linked anchors |
| TileEntityPipeBaseNT (universal ducts, gauge) | DuctEntity (Universal) | pipe-type copy/paste, ctrl recursion |
| TileEntityPipePaintable / TileEntityPipeExhaustPaintable | DuctEntity paint blocks | coating only (original override), existing port paint NBT kept |
| TileEntityMachineWoodBurner | WoodBurnerEntity | **skipped**: the port has no fluid tank (solid-fuel path only, documented in the class javadoc), so there is no tank state to copy |
| TileEntityFluidPump / TileEntityFlowControlPump | FluidPumpEntity / FlowControlPumpEntity | **not copiable in the original** (verified: transceiver + control only) - correctly unwired |

Non-fluid `ICopiable` originals:

- `TileEntityHeaterElectric` - wired on `HeaterEntity.Electric` (`setting` int, original keys).
- `BlockDummyable` core forwarding - replaced by `IFluidProxy` core resolution in the item;
  part cells without `IFluidProxy` do not respond (documented limitation; cores work).
- Crane base/router (`inputSide`/`outputSide`/filter items, index-split paste) - **skipped**:
  the port cranes have no conveyor network or filter-slot state equivalent to paste into;
  documented per task allowance.
- Battery base (`redLow`/`redHigh`/`priority`) - **skipped** in this fluid slice; the port
  `BatteryEntity` fields exist and the wiring is a later mechanical addition.
- Foundry base/outlet, crucible, microwave, mass storage, RBMK controls/autoloader,
  `IControlReceiverFilter` machines - **skipped**: non-fluid settings with no port state
  parity (or ad-hoc port signatures asserted by their own tests - wands, paintable cables,
  OC cable keep their existing `getSettings()` forms and tests untouched).
- `IMetalCopiable` (electrolyser metal branch) - **skipped**: the port metal branch is
  disabled (no `Mats` material system/crystal items, see ElectrolyserEntity javadoc), so
  `matFilter` cannot be produced or consumed; fluid copy is wired fully.

## Deviations

1. Either -> `Block` parameter for source id/display (values unchanged).
2. Bounds guards where the original indexed unchecked
   (`CombustionEngineEntity`, `FlareEntity`, `HeaterEntity.Burner` pastes; empty receiving
   array in `getTankToPaste`). Identical for every tag the tool itself produces.
3. Paste marks the target block entity changed after `pasteSettings` (item layer): the
   original relied on per-tick saves; the port only persists dirty block entities.
4. HUD: selected display-info line in the action bar (1.20.1 has no inform-packet overlay).
5. Gated shared classes return a `null` snapshot for non-copiable kinds, which the item
   reports as the original dummyable "Copy failed" chat instead of passing through to the
   block; exhaust ducts behave the same way.
6. Electrolyser `matFilter` metal copy not expressible (above).
7. Paintable-duct info lines keep the original inherited fluid names (the original nested
   tile overrode only get/paste); paint-exhaust info is `null` like its original.
8. Server-side `useOn` returns `InteractionResult.sidedSuccess(false)` = `CONSUME`
   (vanilla convention: client predicts `SUCCESS`); tests assert `CONSUME` on the server.

## Tests

Batch `copytool1`, 6 tests (`CopyToolGameTests`):
registration/recipe/assets; barrel + fluid-tank + electrolyser round trips through real
`useOn`; multi-tank ids, alt-index paste and alt-key cycling through `inventoryTick`;
`infoForDisplay` + source id/display; duct plain paste, Ctrl recursive paste and valve paste;
non-copiable stone pass-through, receiver-only paste no-op, empty-snapshot paste.

Verification: after deleting `run/world`,
`.\gradlew.bat build runGameTestServer --console=plain` completed successfully
(BUILD SUCCESSFUL in 9m 19s): **all 2,173 required tests passed**, including the 6
`copytool1` tests. Full log in `merge/copytool1/TEST_OUTPUT.txt`. Two earlier
iterations failed only inside the new tests (mock-player `ServerPlayer` assumption,
then `SUCCESS` vs server-side `CONSUME`); no pre-existing test failed in any run,
and no test was weakened. No test-count numbers elsewhere changed (no creative-tab
or crafting-recipe total assertions exist for this content).
