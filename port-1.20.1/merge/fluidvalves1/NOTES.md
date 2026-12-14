# Fluid control blocks: pumps, valves and pipe anchors (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.block.fluidvalves` (new).

Original sources: `com.hbm.blocks.network.FluidPump`, `FluidValve`, `FluidCounterValve`,
`FluidSwitch`, `FlowControlPump`, `BasePipeAnchor`, `FluidPipeAnchor`, `ExhaustPipeAnchor`,
`PneumoPipeAnchor`, `FluidDuctBase`; `com.hbm.tileentity.network.TileEntityFluidValve`,
`TileEntityFluidCounterValve`, `TileEntityFluidBase` (`TileEntityPipeBaseNT`), `TileEntityPipelineBase`,
`TileEntityFluidPipeAnchor`, `TileEntityPipeExhaustAnchor`,
`TileEntityPneumaticPipeAnchor`; `FlowControlPump.TileEntityFlowControlPump`,
`FluidPump.TileEntityFluidPump`; `com.hbm.inventory.gui.GUIPump`; `com.hbm.blocks.ModSoundTypes`,
`ModSoundType`, `BlockDummyable`; `com.hbm.render.tileentity.RenderFluidPump`,
`RenderFlowControlPump`, `RenderPipeAnchor`; `ModBlocks` registrations (lines 1888-1897, 3179-3187) and
`CraftingManager` recipes (lines 571-580).

## Files

New Java (`port-1.20.1/src/main/java/com/hbm/port/block/fluidvalves`):

- `FluidValves.java` (61) - shared `OPEN` boolean property and the `FluidDuctBase.handleActivation` /
  `changeTypeStandard` port (identifier + recursive type change, 64 loops; anchor linked positions included).
- `FluidValveEntity.java` (123) - `TileEntityFluidValve` (shared by `fluid_valve` and `fluid_switch`).
- `FluidValveBlock.java` (55), `FluidSwitchBlock.java` (62), `FluidCounterValveBlock.java` (56).
- `FluidCounterValveEntity.java` (185) - `TileEntityFluidCounterValve` including the counter state machine.
- `FluidPumpEntity.java` (207), `FluidPumpBlock.java` (46) - deprecated `fluid_pump`.
- `FlowControlPumpEntity.java` (260), `FlowControlPumpBlock.java` (97),
  `FlowControlPumpPartBlock.java` (54), `FlowControlPumpPartEntity.java` (29),
  `FlowControlPumpParts.java` (54) - `FlowControlPump` 3 x 1 x 1 multiblock, role views, control.
- `FlowControlPumpScreen.java` (109) - `GUIPump` port (plain `Screen`, no texture, same layout).
- `FlowControlPumpConfig.java` (46) - `NBTControlPacket` replacement (simple channel `hbm:fluid_valves`).
- `PipeAnchorBlock.java` (100), `PipeAnchorEntity.java` (92), `PipeAnchorLinker.java` (36),
  `FluidPipeAnchorEntity.java` (134), `ExhaustPipeAnchorEntity.java` (101),
  `PneumoPipeAnchorEntity.java` (29).
- `FluidValveItem.java` (35) - `ITooltipProvider.addStandardInfo` (LSHIFT description) for
  `fluid_counter_valve` and `flow_control_pump`.
- `PipeAnchorItem.java` (23) - `BasePipeAnchor.addInformation` two unconditional info lines.
- `FluidValvesRegistration.java` (144) - blocks, items, 8 block entity types, sound types, creative
  entries, guarded `register(IEventBus)` and `@Mod.EventBusSubscriber` `FMLConstructModEvent`
  self-registration (HbmPort.java is not edited).
- `FluidValvesGameTests.java` (844) - 15 game tests.

Edited existing port files (minimal, required by the original anchor/pump node semantics):

- `fluid/FluidNode.java` - `Connection.dir` is now `@Nullable`: `null` is the port of
  `ForgeDirection.UNKNOWN` used by pipe anchors and the pump self entry; javadoc updated.
- `fluid/FluidNodespace.java` - `checkConnection` links two null-direction connections with equal
  targets (exact `UNKNOWN` rule: both offsets are zero, `revCon.target == connectFrom.target`), and
  `refreshHandlers` passes `side == null` for null-direction connections instead of NPE-ing. Every
  existing node uses six real directions, so existing behaviour is unchanged.
- `data/minecraft/tags/blocks/mineable/pickaxe.json` - one `#hbm:fluidvalves_mineable` line.

New assets/data:

- `assets/hbm/blockstates/`: `fluid_pump`, `fluid_valve`, `fluid_switch`, `fluid_counter_valve`,
  `flow_control_pump`, `flow_control_pump_part`, `pipe_anchor`, `pipe_anchor_exhaust`,
  `pipe_anchor_pneumatic` (9).
- `assets/hbm/models/block/`: 13 JSON models (valve off/on cubes x3 = 6, `fluid_pump`,
  `flow_control_pump`, `flow_control_pump_item`, `flow_control_pump_part`, three anchors).
- `assets/hbm/models/item/`: 8 item models (all block items; no item for the port-only part).
- `assets/hbm/textures/block/`: 11 PNGs copied byte-identically from the originals:
  `fluid_valve_{off,on}.png`, `fluid_switch_{off,on}.png`, `fluid_counter_valve_{off,on}.png`,
  `pipe_anchor{,_exhaust,_pneumatic}.png`, `fluid_diode.png`, `flow_control_pump.png`
  (SHA-256 checked identical).
- `data/hbm/loot_tables/blocks/`: 8 self-drop tables (`fluid_pump`, `fluid_valve`, `fluid_switch`,
  `fluid_counter_valve`, `flow_control_pump`, `pipe_anchor`, `pipe_anchor_exhaust`,
  `pipe_anchor_pneumatic`); `flow_control_pump_part` has `noLootTable`.
- `data/hbm/tags/blocks/fluidvalves_mineable.json`: the 8 blocks + port-only part.
- `data/hbm/recipes/`: `fluid_counter_valve.json`, `flow_control_pump.json`, `pipe_anchor.json`,
  `pipe_anchor_pneumatic.json`.
- `data/hbm/structures/fluidvalves_layout.nbt`: 12 x 4 x 4 all-air game-test template (copy of
  `empty.nbt` with size 12 x 4 x 4).
- `merge/fluidvalves1/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
  uk_ua, zh_cn` (10 keys each).
- `fluidvalves_test_run.log` - full verification log.

## Per-block table (original values)

All eight blocks are `Material.iron`, hardness **5.0F**, resistance **10.0F**, pickaxe-mineable,
drop themselves and are registered under their exact original ids.

| Original block (class) | Port class / entity | Sound (ModBlocks) | Shape / placement | Mechanics and exact values |
|---|---|---|---|---|
| `fluid_pump` (`FluidPump`, deprecated "Flow Control Pump", `creativeTab(null)`) | `FluidPumpBlock` / `FluidPumpEntity` | `ModSoundTypes.pipe` (volume 0.85, pitch 0.85, place/break `hbm:block.pipePlaced`, stone step) | Full cube; horizontal facing = opposite of player yaw (meta 2/5/3/4 table); no GUI, no right-click | Tank `NONE`, **100 mB** (`bufferSize = 100`); `priority = NORMAL`; `redstone`; provider & receiver speed **1,000,000,000** (0 when redstone; receiver also 0 when `bufferMismatch()`); node at own position with connections to the two facing sides (+ port self entry), so it bridges both sides into one net; `bufferMismatch() = bufferSize != tank.getMaxFill()`; tick resizes tank to `max(fill, bufferSize)`; control: capacity clamp **0..10,000**, pressure **0..5** (`withPressure` voids tank), priority `abs(index % 5)`; NBT `t*`, `p`, `buffer`; not in creative tab |
| `fluid_valve` (`FluidValve`, manual) | `FluidValveBlock` / `FluidValveEntity` | default `soundTypeStone` (1.0 / 1.0) | Full cube; metadata 0/1 -> `open=false/true`; textures `fluid_valve_{off,on}` | Typed duct node only while open (`shouldCreateNode() == meta == 1`); right click (not sneaking) toggles, `hbm:block.reactorStart` at **1.0F** opening / **0.85F** closing; `updateState()` destroys node on close; client always accepts; identifier first (`FluidDuctBase.handleActivation`); same-type identifier falls through to toggle; NBT `type` |
| `fluid_switch` (`FluidSwitch`, Redstone Fluid Valve) | `FluidSwitchBlock` / `FluidValveEntity` (shared TE type) | default `soundTypeStone` | Full cube; `open` property; textures `fluid_switch_{off,on}` | Same node/type rules as `fluid_valve`; `getStateForPlacement` reads `hasNeighborSignal`; `neighborChanged` opens on signal, closes on loss, sound pitch **1.0F** rising / **0.85F** falling, then `updateState()`; right click only identifier handling, never toggles |
| `fluid_counter_valve` (`FluidCounterValve`) | `FluidCounterValveBlock` / `FluidCounterValveEntity` | default `soundTypeStone` | Full cube; `open` property; textures `fluid_counter_valve_{off,on}` | Node only while open; `long counter` (NBT `counter`), `long lastCounterUpdate = -1`; pending iff node + net + type != NONE + `lastCounterUpdate != totalWorldTime`; `updateCounter()` adds `node.net.fluidTracker` once per world tick; `getCurrentCounter()` includes pending; closing `updateState()` commits pending then destroys node; `setState(int 0/1)` sets state, plays `hbm:block.reactorStart` **1.0F**, calls `updateState()`; `resetCounter()` commits then zeroes; client sync clamps counter `max(value, 0)`; NBT `type`, `counter` |
| `flow_control_pump` (`FlowControlPump`, `BlockDummyable {0,0,0,0,1,1}`, offset 0) | `FlowControlPumpBlock` + 2 `FlowControlPumpPartBlock` / `FlowControlPumpEntity` + `FlowControlPumpPartEntity` | default `soundTypeStone` | **3 x 1 x 1** along facing axis: core in the middle, invisible full-cube parts at core ± FACING; `FACING` property; original texture `flow_control_pump.png`; model spans 3 cells | Tank `NONE` **100 mB** (`bufferSize = 100`); pressure 0; `priority = NORMAL`; `redstone`; out port = cell at core + FACING (provider-only), in port = cell at core − FACING (receiver-only); provider speed **1,000,000,000** (0 when redstone), receiver speed **1,000,000,000** (0 when redstone or buffer mismatch); `redstone` = signal at core or either end cell; `bufferMismatch()` resizes to `max(fill, bufferSize)`; `useUpFluid(amount > 0)` drains matching type/pressure tank and sets `isWorking = true`, server tick syncs then resets `isWorking = false`; rotor acceleration **1F**/tick, clamp **0..30**, wrap **360**; rails refreshed every 20 ticks from blocks above/below (`topRail=false`, `bottomRail=true` defaults); control clamp capacity **0..10,000**, pressure **0..5**, priority `abs(index % 5)`; NBT `t*`, `p`, `buffer`, sync adds `redstone`, `isWorking`; GUI `GUIPump` layout (capacity field `width/2-150,100` 90x20 max 5 chars; pressure button `width/2-50,100` 90x20 "{n} PU" cycling 0..5; priority button `width/2+50,100` 90x20 enum cycle; labels at y 80/90 colour `0xA0A0A0`; no texture region; control sent on close, unparsable capacity omitted; `isPauseScreen() == false`); identifier right click sets tank type with yellow chat message |
| `pipe_anchor` (`FluidPipeAnchor`) | `PipeAnchorBlock(Kind.FLUID)` / `FluidPipeAnchorEntity` | `ModSoundTypes.pipe` | Box **4..12 px** in perpendicular axes, **0..12 px** along facing axis extended to the attachment face (opposite of `FACING`); 6 facing states from clicked face; box model with `pipe_anchor.png` | One typed `FluidNode` at own position: connections own position `UNKNOWN`, attachment block `(pos + oppositeDir, oppositeDir)`, every linked anchor position `UNKNOWN`; `NONE` creates no node; identifier right click sets/recursively changes type; `canConnect(type, dir) == (dir == oppositeDir && type == this.type)`; links to another fluid anchor within **10 blocks** (`mountPos` centers): status **0** ok, **1** network type mismatch, **2** same anchor, **3** > 10m, **4** fluid type mismatch; a `NONE` anchor adopts the other anchor's fluid type; removing an anchor destroys the peer's node and removes the back-link; NBT `conCount`, `con0..n` int arrays, `type` |
| `pipe_anchor_exhaust` (`ExhaustPipeAnchor`) | `PipeAnchorBlock(Kind.EXHAUST)` / `ExhaustPipeAnchorEntity` | `ModSoundTypes.pipe` | Same box/facings; box model with `pipe_anchor_exhaust.png` | Three parallel nodes for `SMOKE`, `SMOKE_LEADED`, `SMOKE_POISON` at own position with the same anchor connections; `canConnect(type, dir) == (dir == oppositeDir && type in {SMOKE, SMOKE_LEADED, SMOKE_POISON})`; links to exhaust anchors within **10 blocks**; identifier right click returns false; NBT `conCount`, `con0..n` |
| `pipe_anchor_pneumatic` (`PneumoPipeAnchor`) | `PipeAnchorBlock(Kind.PNEUMATIC)` / `PneumoPipeAnchorEntity` | `ModSoundTypes.pipe` | Same box/facings; box model with `pipe_anchor_pneumatic.png` | `NetworkType.PNEUMATIC`; `canConnectPneumatic(dir) == (dir == oppositeDir)`; linked-anchor list with the same 10-block / status rules and NBT `conCount`, `con0..n`; no nodes (pneumatic network not ported) |

Sound type mapping: `ModSoundTypes.pipe = customDig(Block.soundTypeMetal, "hbm:block.pipePlaced",
0.85F, 0.85F)` with step sound from the metal block sound type (in 1.7.10 `soundTypeMetal` uses the
stone step path); the port builds `ForgeSoundType(0.85F, 0.85F, pipePlaced, STONE step, pipePlaced,
STONE hit, STONE fall)` lazily through `HbmSounds` suppliers.

## Recipes

Original `CraftingManager` lines 571-580:

| Block | Original recipe | Port |
|---|---|---|
| `fluid_valve` | `"S","W"`: `Blocks.lever` + `fluid_duct_paintable` | **skipped**: `fluid_duct_paintable` is not ported |
| `fluid_switch` | `"S","W"`: redstone dust + `fluid_duct_paintable` | **skipped**: `fluid_duct_paintable` is not ported |
| `fluid_counter_valve` | `"S","W"`: `circuit` meta `CHIP` + `fluid_switch` | added: `hbm:circuit_chip` + `hbm:fluid_switch` -> 1 |
| `flow_control_pump` | `" G ","SMS"," G "`: steel shell, graphite ingot, motor | added: `hbm:ingot_graphite`, `forge:shells/steel` (`shell_steel`), `hbm:motor` -> 1 |
| `pipe_anchor` | `"P","P","S"`: `STEEL.pipe()` + `STEEL.ingot()` | added: `hbm:pipes_steel` x2 + `forge:ingots/steel` -> **2** |
| `pipe_anchor_exhaust` | `"P","P","S"`: `IRON.pipe()` + `plate_polymer` | **skipped**: no iron pipe item exists in the port (`pipes_steel` only) |
| `pipe_anchor_pneumatic` | `"P","P","S"`: `CU.plateWelded()` + `ANY_RUBBER.ingot()` | added: `forge:plates/welded/copper` x2 + `hbm:ingot_rubber` -> **2** |
| `fluid_pump` | none | none |

## Language fragments

`merge/fluidvalves1/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua, zh_cn`, generated with Python UTF-8 from the original `assets/hbm/lang/*.lang`, original names
for all 10 keys: `block.hbm.fluid_pump`, `block.hbm.fluid_valve`, `block.hbm.fluid_counter_valve`,
`block.hbm.fluid_counter_valve.desc`, `block.hbm.fluid_switch`, `block.hbm.flow_control_pump`,
`block.hbm.flow_control_pump.desc`, `block.hbm.pipe_anchor`, `block.hbm.pipe_anchor_exhaust`,
`block.hbm.pipe_anchor_pneumatic` (`$` -> newline, `%%` -> `%`). Per-key en_US fallback: `fr_fr` 10
keys, `it_it` 8, `pl_pl` 8, `de_de` 5, `pt_br` 4, `uk_ua` 4, `ja_jp` 3, `zh_cn` 2, `ru_ru` 1. No
existing lang JSON was edited.

## Deviations and skipped parts

1. **TESR/OBJ models replaced by static JSON cuboids** using byte-identical original atlas textures:
   `fluid_diode.obj` -> `fluid_pump` two-box model; `flow_control_pump.obj` -> long 3-cell model plus
   compact item model; `pipe_anchor.obj` -> 8 x 12 x 8 px box in the original 4..12 px anchor envelope.
   No TESR, no rotor rendering, no link pipe/ring rendering.
2. **Look-overlay tooltips (`ILookOverlay`)** and **`IAnalyzable` debug info** are not ported (the port
   has no look-overlay/debug overlay layer). Counter/flow values remain accessible through the entity API.
3. **OpenComputers and Redstone-over-Radio** are not in the port. The counter valve keeps
   `setState/getState/getCounter/getCurrentCounter/resetCounter` as public entity API; because the
   original could only be opened through OC/ROR `setState`, `FluidCounterValveBlock` adds a documented
   plain right-click toggle (no identifier, not sneaking) that calls `setState(open ? 0 : 1)` with the
   original `setState` sound (pitch 1.0F).
4. **Wrench linking** (`ItemWrench`) is not in the port. `PipeAnchorLinker.canConnect/link` implements
   the exact `TileEntityPipelineBase.canConnect` + wrench success/error codes and both-side `addConnection`;
   the blocks carry the original connection info tooltip. Pneumatic tube network
   (`IPneumaticConnector`, `PneumaticNetworkProvider`, `TileEntityPneumoTube`) is not ported, so
   `pipe_anchor_pneumatic` stores links and validates direction/rules but creates no nodes.
5. **`FluidDuctBase` identifier handling** is ported for these blocks with `ItemFluidIdentifier` (the
   port's identifier); the original keybind tracking (`TOOL_CTRL`/`TOOL_ALT` multi-id copy) is folded into
   sneak-with-identifier recursive change. The port's existing `fluid_duct_neo` block is unchanged.
6. **Node mechanics**:
   - Original `TilePort` on `fluid_pump` (node at own position, connections to both facing sides, pump
     subscribed directly on the net) is reproduced with a `FluidNode` with the two facing connections
     plus a direction-less self connection `(pos, null)`; `canConnect` accepts `side == null`. As in the
     original, a powered `fluid_pump` still bridges its network (redstone only zeroes the pump's own
     provider/receiver speeds).
   - `FlowControlPump`'s two dummy cells (`TileEntityProxyCombo().fluid()`) are port-only
     `flow_control_pump_part` cells carrying `FlowControlPumpPartEntity` (`IFluidProxy`). The proxy
     resolves to role-limited views (`inView` implements only `IFluidStandardReceiver`, `outView` only
     `IFluidStandardSender`), reproducing the original one-way out-port/provider and in-port/receiver
     `TilePort` setup without modifying the network subscription code.
   - `FluidNode`/`FluidNodespace` gained nullable direction (`UNKNOWN`) support for anchor / pump
     connections as described above.
7. **`networkPackNT`** is replaced by update tags / `sendBlockUpdated` (on change or every 20 ticks);
   the client rotor/rail fields and update path are implemented, animation itself is client-only.
8. **`FlowControlPump` GUI** is opened as a plain `Screen` from the client branch (as the original
   `FMLNetworkHandler.openGui` did); the control message carries the original keys and the original
   `hasPermission` radius (distance squared <= 128). Fluid name in the "Changed type to ...!" chat
   message uses `type.getName()` (port fluid names have no `[...]` conditional brackets).
9. `IAnalyzable` / `ILookOverlay` on `FluidPipeAnchor`; `IGUIProvider`/`Container` (original GUI had no
   container or slots); `IPersistentInfoProvider`-like lock overlay logic absent.
10. Valve/switch/counter and flow control pump use the 1.7.10 default stone step sound
    (`soundTypeStone`); `fluid_duct_neo` in the port was already registered with `SoundType.METAL`.

## Game tests (`FluidValvesGameTests`, 15)

1. `registrationPropertiesAndRecipeSetMatchOriginal` - ids, items, hardness 5, resistance 10,
   pickaxe tag, tool requirement, pipe vs stone sound, block entity types, part has no item.
2. `recipesMatchOriginalIngredientsAndCounts` - four added recipes with patterns/ingredients/counts;
   four skipped recipes absent.
3. `fluidValveTogglesNetworkAndIdentifierBehavior` - closed blocks flow, identifier sets type without
   toggle, right click opens/closes, closing destroys node, sneaking does nothing, same-type identifier
   falls through to toggle.
4. `redstoneFluidValveFollowsRedstoneSignal` - placement state, open on power, 600 mB transfer, close
   on power loss, right click never toggles.
5. `counterValveCountsOncePerTickAndCommitsOnClose` - identifier, toggle, pending vs committed counter,
   once-per-tick guard, reset, close disconnects, NBT keys, client negative clamp.
6. `counterValveCommitsPendingTrackerWhenClosed` - closing via `setState(0)` commits the pending
   `fluidTracker` before destroying the node.
7. `fluidPumpExactValuesBufferAndRedstone` - defaults, speeds, axis/self canConnect, 100 mB buffer
   fill, 600 mB two-source drain, redstone speeds and bridging, control clamps/priority rules,
   buffer mismatch quirk, NBT keys.
8. `flowControlPumpStructurePortsAndUnidirectionalFlow` - 3 x 1 x 1 parts, invisible render shape,
   proxy role views, port positions, defaults, direction/type gating, 3 x 100 mB flow, `useUpFluid`
   / `isWorking` reset.
9. `flowControlPumpThrottleControlAndRedstone` - identifier on core and part, control packet clamps,
   pressure voiding, priority wrap, missing keys, 40 mB/t throttle over 5 ticks, redstone on end cell,
   rotor constants.
10. `flowControlPumpDismantlesFromCoreOrPart` - part placement orientation, breaking part removes
    sibling + core, breaking core removes parts.
11. `pipeAnchorShapesPlacementAndLinkedFlow` - six placement faces and exact box shapes, identifier,
    link status 0, shared net, 500 mB flow across linked anchors, NBT `conCount`/`con0`/`type`,
    removal back-link cleanup, non-fluid anchors ignore identifier, item tooltip lines.
12. `pipeAnchorLinkRulesMatchWrench` - status codes 1/2/3/4, NONE adoption, exhaust/pneumatic links.
13. `exhaustAnchorMaintainsThreeSmokeNodes` - three smoke types, `canConnect` gate, 3 nodes per anchor,
    linked smoke nets with matching types.
14. `pneumaticAnchorLinkBookkeepingWithoutTubeNetwork` - direction gate, >10m status 3, link lists,
    NBT, no fluid nodes, removal cleanup.
15. `lootTablesDropSelf` - all eight loot tables drop exactly their own item; part drops nothing.

## Verification

`fluidvalves_test_run.log` in `port-1.20.1/` and `TEST_OUTPUT.txt` next to this file record
`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`.
