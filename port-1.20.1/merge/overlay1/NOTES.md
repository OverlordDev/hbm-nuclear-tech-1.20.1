# Look-overlay / HUD system (slice `overlay1`)

Ports the original crosshair look-overlay (`com.hbm.blocks.ILookOverlay` +
`ModEventHandlerClient` CROSSHAIRS branch) and the player-inform HUD
(`PlayerInformPacket` + `RenderInfoSystem`, `ServerProxy.ID_*` slots) to Forge 1.20.1,
closing audit REPORT §E item 11, §C "ILookOverlay look-at HUD absent" and the §D
HUD/overlay absences (gas HUD sync, drone-linker HUD, pollution detector three lines,
proximity/radio look overlays).

## API / renderer design

- `port/overlay/ILookOverlay.java` (22 lines): the 1.7.10 hook took the client-only
  `RenderGameOverlayEvent.Pre`; the port hook returns data instead:
  `OverlayData printHook(Level, BlockPos)` (`null` = draw nothing, as an original early
  return). Resolution order is the original one: held item → aimed block → entity.
- `port/overlay/OverlayData.java` (35): title + title/background colours + lines. Standard
  colours `0xffff00`/`0x404000`; foundry `0xFF4000`/`0x401000`; memorial `0xff8000`/`0x804000`.
- `port/overlay/LookOverlayFormat.java` (172): exact original formatting, used by every
  provider and unit-tested with literal expected strings: `&[color&]` prefix parse
  (default white, last `&]`), `BobMathUtil.format` (`%,d` US), `BobMathUtil.getShortNumber`
  (verbatim, k/M/G/T/P/E with the negative-triple-digit edge), `BobMathUtil.getBlink`
  (millis % 1000 < 500, plus a deterministic overload), the battery percent colour/line
  (`floor(percent*10000)/100D` with the red→green colour formula), the stirling heat-percent
  variant (forced pure red over 100%), tank arrow lines (plain and grouped/spaced forms),
  power lines, `%,d TU` / `%,dTU` heat lines, and the 25-cell sawmill progress bar
  (`progress*26/processingTime` integer limiter). Colour constants are the
  `EnumChatFormatting` codes the original concatenated.
- `port/overlay/LookOverlayProviders.java` (276): central registry replacing the per-class
  original `printHook` bodies. Each branch reproduces its original hook's lines/colours/
  numbers exactly (section-sign codes included). Blocks/entities/items may instead implement
  `ILookOverlay` directly; the registry is checked after them, exactly like the original
  handler checks held item before block.
- `port/client/overlay/LookOverlayClient.java` (154): explicit registration only (no
  `@Mod.EventBusSubscriber`): `MinecraftForge.EVENT_BUS.addListener` from
  `OverlayRegistration.register` on the client dist. Renders on
  `RenderGuiOverlayEvent.Post` (HOTBAR, the port's existing overlay pattern):
  `printGeneric` at centre+8 / centre−10 with the one-pixel background shadow title,
  shadowed lines every 10 px honouring `&[color&]`, exception-name fallback in red like
  the original try/catch. Also draws the inform panel (default `INFO_POSITION` 0:
  top-left 15/15, 0.25-grey translucent backdrop sized to the longest entry, entries
  sorted ascending by duration, alpha ramp `clamp(510*(millis-elapsed)/millis,5,255)`),
  refreshes the held drone-linker inform entry every frame, and spawns the drone
  particle lines (below).
- `port/overlay/OverlayRegistration.java` (48): guarded `register(IEventBus)` plus
  `@Mod.EventBusSubscriber(bus=MOD)` `FMLConstructModEvent` self-registration for this
  isolated worktree (HbmPort.java untouched). Merge call:
  `OverlayRegistration.register(modBus)` in `HbmPort` next to the other slice calls;
  the guard makes it idempotent. Registers the `hbm:overlay` channel
  (`InformNetwork`, protocol "1", PLAY_TO_CLIENT) and, client-only, the renderer listener.

## Inform HUD sync (PlayerInformPacket equivalent)

- `InformMessage` (27): component + slot id + millis on the wire (`Component` JSON);
  `InformNetwork` (54): SimpleChannel `hbm:overlay`, handler pushes into
  `InformClientState` (63) on the client thread. Client state mirrors `RenderInfoSystem`:
  one entry per id (re-push replaces), expiry at start+millis, `millis==0` → 1000 (the
  original `displayTooltip(msg, id)` default), ascending-duration sort.
- `InformHud` (61): all original `ServerProxy.ID_*` slot constants (DRONE=4,
  GAS_HAZARD=12, …) and the literal pollution slots 100/101/102. Sends are no-ops until
  the channel is registered.
- Gas (`gases1`): `GasExposure.incrementAsbestos/incrementBlackLung` now send the red
  `info.asbestos`/`info.coaldust` inform entry (slot 12, 3000 ms) instead of the previous
  red action-bar message. Counters, thresholds and damage are unchanged; the herbal-pill
  asbestos reset remains outside (noted in `GasExposure` javadoc already).
- Pollution detector: `PollutionDetectorItem.inventoryTick` (every 10 ticks, holder's
  64×64 cell) now sends the three original lines — yellow `pollution.soot` /
  `pollution.poison` / `pollution.heavymetal` each followed by yellow `: value`, slots
  100/101/102, 4000 ms, values truncated by the original `((int)(v*100))/100F` cast.
  `read()` and the legacy one-line `readout()` are kept unchanged (existing tests).
- Drone linker (`drone1`): `DroneLinkerHud` (44) reproduces `ItemDroneLinker.onUpdate`:
  held linker with `x/y/z` tag → `"Prev pos: x / y / z"`, slot 4, 1000 ms. Matched by
  registry id `hbm:drone_linker` (same convention as the port crate); the client's
  refresh-every-frame push keeps it alive while held, like the original tick push.
- Drone particle lines (`DroneLines`, 42): exact `ParticleUtil.spawnDroneLine` data —
  waypoint: from `getPoint()`+0.5 to the stored next waypoint, colour `0x0000ff`, with
  the original red dust puff at the offset point; crate: from the block above the crate
  to its next waypoint, colour `0x00ffff`. The client handler spawns vanilla dust
  particles along the segment every 2 ticks while the block is aimed (the original crate
  line was server-spawned through `AuxParticlePacketNT`, which the port has no
  equivalent channel for; the segment data itself is identical and unit-tested).
- Proximity/sync (`signals1`): radio torches already sync via update tags/channel
  distances in their slice; this slice adds their look overlays (below). No packet
  changes were needed there.

## Implementors — wired vs skipped

Original `rg ILookOverlay` found ~90 implementor files. In this slice the central
providers in `LookOverlayProviders` reproduce these original hooks exactly:

| Original implementor | Port provider (state source) |
|---|---|
| `FluidValve`, `FluidSwitch` | `FluidValveEntity` fluid colour line (shared BE, as original) |
| `FluidCounterValve` | type colour line + `Counter: n` |
| `FlowControlPump` | tank/pressure/`%,d`mB/t line, priority, redstone, buffered |
| `MachineAutosaw` | tank line + red `! Suspended !` (`block.hbm.machine_autosaw.suspended`) |
| `MachineHeatBoiler` | `%,dTU` heat + spaced tank lines |
| `MachineHeatBoilerIndustrial` | same (industrial boiler entity) |
| `MachineDeuteriumExtractor`, `DeuteriumTower` | `Power: ` short-HE line (red below max/20) + tank arrows; tower inherits extractor entity in port |
| `MachineBattery` | short/short HE + percent colour line |
| `MachineBatterySocket` | battery stack name title, sync power + percent; nothing when slot empty (original null `syncStack`) |
| `BlockConverterHeRf`, `BlockConverterRfHe` | green/red arrow HE↔RF lines (Forge Energy storage) |
| `MachineDrain` | green tank line |
| `FoundryOutlet` | foundry colours; `foundry.filter`/`invertFilter`/`inverted` lines |
| `CraneSplitter` | `Splitter ratio: L:R` |
| `DroneWaypoint` (transport) | `Waypoint distance: height` + next waypoint |
| `DroneCrate` | `Next waypoint: …` only when linked (nextY != −1) |
| `RadioTorchController/Counter/Logic/Reader/Relay/RWBase` | freq/signal lines per kind (reader: `channel: name` pairs; counter: non-empty channels only) |
| `MachineIGenerator` | memorial title/colours/line verbatim |

Already drawn by pre-existing port client classes (deliberately not re-claimed, to avoid
double text): `FluidDuctStandard/Box/Paintable/PaintableBlockExhaust/BoxExhaust/Gauge`
(`DuctsClient.Overlay`, incl. gauge `%,d mB/t|mB/s`), `BlockNetworkSeparator`
(`WiringOverlay`), `BlockCableGauge` (`Wiring2Client.GaugeOverlay`), machines5 two-tank
blocks incl. tower equivalents (`MachineOverlay`), `MachineTeleporter`
(`TableScreen`, original status strings).

Skipped, with reasons:

- No port counterpart class/state: `BlockRemap` (1.7 compat block), `Guide` (wiki-open
  sign; no wiki screen in port), `BlockToolConversion` (conversion table + cycling
  display AStacks unported), `BlockWandJigsaw/Structure/Tandem/Logic/Loot` and
  `ItemStructureTool`/`ItemCMStructure` (wand editor blocks/screens skipped in wands1),
  `ItemConveyorWand` (item absent, audit §B row 25), train entities
  (`EntityRailCarBase`/`Ridable`/`BoundingBoxDummyEntity`; train system unported),
  `BlockStorageCrate` (title-only overlay; port crate BEs expose no synced custom name),
  `BlockBedrockOreTE` (port bedrock-ore state is not a block-entity with
  resource/tier/acid fields at the aimed pos).
- `IRepairable.addGenericOverlay` family (`BlockLanternBehemoth`, `MachineFluidTank`,
  `MachineRefinery`): original shows blowtorch repair materials only while holding the
  blowtorch, with cycling `AStack` display names; the port has no equivalent
  repair-materials overlay data path.
- Multiblock machines whose port entities are package-private or whose original hook
  depends on per-cell face hit checks (`hitCheck`/`findCore` dummy offsets) that the
  port slices did not preserve as data: `MachineAssemblyFactory`,
  `MachineChemicalFactory`, `MachineCatalyticCracker`, `MachineFractionTower`,
  `MachineICFController` (ICF GUI/controller state), `MachineHephaestus`,
  `MachineChungus`, `MachineIndustrialTurbine`, `MachineTurbineGas`,
  `MachineRotaryFurnace`, `MachineSatLink`, `MachinePump`, `MachineCondenser`,
  `MachineCondenserPowered`, `MachineConveyorPress`, `MachineSolarBoiler`,
  fusion `MachineFusionBoiler`/`MachineFusionMHDT`, powergen2
  `MachineStirling`/`MachineSteamEngine`/`MachineSawmill`/`MachineThresher`
  (port `Engine` is package-private), `FoundryCastingBase`/`MachineStrandCaster`
  (mold/casting state lives in foundry crucible BEs behind package APIs),
  `HeaterElectric`/`HeaterHeatex` (dummyable core resolution), `BlockMassStorage`
  (no port mass-storage BE with stockpile/capacity), pile blocks
  (`BlockPile`/`BlockPileDevice`: port pile state is a simulation object, not
  per-block BE fields), `BasePipeAnchor` subclasses (hook text resolves through
  fluid nodes, not BE-local state), `RadioTorchProgrammer` (original hook is empty).
- `RBMKBase`: delegates to `TileEntityRBMKBase.diagnosticPrintHook`, a large diagnostic
  dump with no port-side data equivalent; skipped rather than approximated.

Deviation note: original hooks resolved dummy/multiblock cores via `findCore` and drew
at the aimed cell; port providers read the block entity at the aimed position (core
cell). Aiming at a dummy/part cell of a wired multiblock shows nothing until the part
slices expose core resolution — same limitation as the pre-existing port overlays.

## Lang / assets

New keys only: `pollution.soot`, `pollution.poison`, `pollution.heavymetal` in
`merge/overlay1/lang_<code>.json` for all 10 locales (original `.lang` values where
present — en/ja/pt/ru/uk/zh; English fallback for de/fr/it/pl, which lack them
originally). No other new keys (`info.asbestos`/`info.coaldust`/`foundry.*`/autosaw
suspended already exist in port lang). No textures needed (text-only overlays; drone
lines reuse vanilla dust particles).

## Tests

`OverlayGameTests` (534 lines), batch `overlay1`, 14 tests: format helpers with literal
expected strings (short numbers incl. negative edge, grouped format, colour-prefix
parse, percent/heat-percent/blink lines, tank lines, sawmill bar); fluid valve + held-item
priority resolution; counter valve + flow pump; autosaw (live/suspended); heat + industrial
boilers; deuterium extractor low-power and tower powered; battery + socket (empty socket
draws nothing); both converters + crane splitter; drone waypoint/crate overlays, drone
line endpoints/colours and linker HUD line; all radio-torch kinds; pollution detector
three inform lines with exact slots/duration; gas inform wire round-trip + client-state
replace/expiry + counter behaviour; foundry outlet + drain; industrial-generator memorial.

No recipes, items, blocks or registry counts were added or changed, so no asserted
counts in other slices change (assembly/chemplant/anvil/etc. counts untouched).
Minor port-side edits outside the new packages: `GasExposure` inform send (above),
`PollutionDetectorItem` three-line send + `lines()` (above), public overlay accessors on
`WaypointEntity`/`RadioEntity` (fields were package-private).

Verification: deleted `port-1.20.1/run/world`, ran
`.\gradlew.bat build runGameTestServer --console=plain`:
**All 2283 required tests passed** (2269 pre-existing + 14 new). One earlier full run hit
only the known flake `parasitemaggotisarthropodandhunts`; the mandated single re-run
passed everything. Full log in `merge/overlay1/TEST_OUTPUT.txt`. Client rendering was
not exercised in a running client (dedicated-server suite only), like the other slices.

## File counts

| File | Lines |
|---|---:|
| `port/overlay/ILookOverlay.java` | 22 |
| `port/overlay/OverlayData.java` | 35 |
| `port/overlay/LookOverlayFormat.java` | 172 |
| `port/overlay/LookOverlayProviders.java` | 276 |
| `port/overlay/InformHud.java` | 61 |
| `port/overlay/InformMessage.java` | 27 |
| `port/overlay/InformNetwork.java` | 54 |
| `port/overlay/InformClientState.java` | 63 |
| `port/overlay/DroneLinkerHud.java` | 44 |
| `port/overlay/DroneLines.java` | 42 |
| `port/overlay/OverlayRegistration.java` | 48 |
| `port/overlay/OverlayGameTests.java` | 534 |
| `port/client/overlay/LookOverlayClient.java` | 154 |
| changed: `block/gases/GasExposure.java` | +6/−7 |
| changed: `pollution/PollutionDetectorItem.java` | +25/−4 |
| changed: `block/drone/WaypointEntity.java` | +8/−2 |
| changed: `block/signals/RadioEntity.java` | +8/−0 |
| `merge/overlay1/lang_*.json` ×10 | 5 lines each |
| `merge/overlay1/TEST_OUTPUT.txt` | 239 |
