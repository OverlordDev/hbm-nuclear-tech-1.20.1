# Wiring slice for Forge 1.20.1

`WiringRegistration.register(IEventBus)` self-registers through a guarded `FMLConstructModEvent`. The package is `com.hbm.port.energy.wiring`. The ten blocks have hardness 5, resistance 10 and metal sound, following `ModBlocks` and the port's `EnergyRegistration.RED_CABLE`. Each drops its own item. Include `#hbm:wiring_mineable` in the combined pickaxe tag at merge. Merge each `lang_<code>.json` into the corresponding locale.

## Original behavior

| Block | 1.7.10 source | Mechanics and exact values |
|---|---|---|
| `machine_transformer` | `blocks.machine.MachineTransformer` | Plain iron block. Top and bottom use `machine_transformer_top_iron`, sides use `machine_transformer_iron`. The name 10k-20Hz is descriptive only. No TE, conversion, tiers, capacity or transfer. |
| `substation` | `Substation`, `TileEntitySubstation` | 5 wide × 3 deep × 5 high, placement offset 1. QUAD, 20 m, center height 5.25, mounts ±0.5 and ±1.5. Four bottom corners at (±1,0,±1) each connect outward on two axes. All share one network. |
| `red_connector` | `ConnectorRedWire`, `TileEntityConnector` | SINGLE, 10 m, center mount. Opposite clicked face connects. 5–11/16 transverse bounds extend to the supporting face. |
| `red_connector_super` | `ConnectorRedWireSuper`, `TileEntityConnectorSuper` | SINGLE, 100 m. Same side rule and transverse bounds, full length along axis. Mount shifted 0.375 toward facing. |
| `red_pylon` | `PylonRedWire`, `TileEntityPylon` | 1×1×5, SINGLE, 25 m, height 5.5, four horizontal node edges. Connector predicate excludes DOWN. |
| `red_pylon_steel` | `PylonRedWire`, `TileEntityPylon` | Same 1×1×5, SINGLE, 25 m, height 5.5 and four horizontal edges. |
| `cable_switch` | `CableSwitch`, `TileEntityCableSwitch` | Initially open. Non-sneaking right click toggles the six-sided node. Off removes it immediately. Reactor start sound volume 1, pitch 1 on and 0.85 off. |
| `cable_diode` | `CableDiode`, nested `TileEntityDiode` | Deprecated, absent from creative. Piston-style facing and original tooltip. Empty subclass of `TileEntityCableBaseNT` conducts on all six sides with no cap or direction enforcement. |
| `cable_detector` | `CableDetector`, `TileEntityCableSwitch` | Indirect neighbor power controls the node, same sounds as switch. No redstone output. |
| `network_separator` | `BlockNetworkSeparator`, nested `TileEntityNetworkSeparator`, `GUIDiode` | 3×1×2. Opposed lateral bottom ports. NORMAL priority, 1,000 HE/t default, 0–10,000,000,000 HE/t, all five priorities. Outgoing demand caps intake, excess buffer can drain. Power at core or either port stops both directions. Last tick and previous 20 ticks tracked. Control distance squared ≤128. |

Network classes above live in `com.hbm.blocks.network` and `com.hbm.tileentity.network`. All energy values are native signed long HE, 1 original HE = 1 port HE. Rates are HE per tick. `CableEntity`, `UniNodespace` and `PowerNet` already implement the corresponding MK2 cable and network behavior. No FE scaling or tier conversion applies. No original block has inventory slots.

## Integration and differences

- `PowerNode` adds reciprocal position links and an optional terminal. `UniNodespace` joins reciprocal links and discovers terminal handlers. `PowerNet.receivers()` exposes a read-only demand survey. The substation uses five linked nodes for its original five positions. The separator uses independent provider and receiver terminals sharing one buffer. Multiblock offsets are encoded in block states with one core BE. Dummy blocks resolve clicks and removal through the core.
- `ItemWiring` is included as `wiring_red_copper` (Cable Drum) to make links playable. Right-click two compatible anchors. The shorter range applies between mount points. Links persist, reject self-links, collapse duplicates and disconnect on removal. The first endpoint must be loaded. Original dye values are retained for vanilla dye items. Wire rendering follows `RenderPylonBase` with 10 segments per half, girth 0.03125, hang capped at 2.5 and original wire textures. The port uses the original default hang setting. No client config toggle.
- Static models use the original registered block textures in place of custom machine geometry. Steel shares the original pylon icon. The separator uses the existing byte-identical `block_steel`. All 13 new PNGs were byte-compared against originals. `GUIDiode` used a screen with no menu, slots or texture. `SeparatorScreen` uses its two 90×20 controls at y=100, x=center−150 and center+20, 11 characters, send on close. The look overlay displays both rates, configuration, priority and redstone status. No ROR control bridge or 1.7 metadata migration. Client rendering and input require visual verification in game.
- Ten language fragments each contain 10 block keys and 1 drum key. 110 entries total. Missing source translations use original `en_US` names (19 fallbacks across de_DE, fr_FR, it_IT, ja_JP, pl_PL, pt_BR, uk_UA and zh_CN). Existing language files are untouched.

## Verification

`WiringGameTests` covers registration and transformer, manual switch, detector, inherited diode transfer, connector ranges, pylon transfer and cleanup, substation corner transfer, drum use on live substations, separator survey and shutdown, and separator persistence, bounds and metering. Uses existing `empty` and `assemblyfactory_layout` templates.

All 10 wiring tests passed in both completed clean-world runs of `gradlew.bat build runGameTestServer --console=plain`. Two earlier attempts received Gradle stop commands, so the completed runs used `--no-daemon` and a worktree-specific `-Dorg.gradle.daemon.registry.base`. The build task succeeded. Neither GameTest run was fully green. No existing tests were edited.

- First full run of 1,527 tests had one failure in `landminetriggersonlywhenprimed`.
- Requested rerun of 1,527 tests had two failures in `landminetableanddamagematchoriginal` and `fusevaluesandtriggersmatchoriginal`. `TEST_OUTPUT.txt` contains the rerun console output.
