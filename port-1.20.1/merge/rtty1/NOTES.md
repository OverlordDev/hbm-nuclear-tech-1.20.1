# Redstone-over-Radio / RTTY slice (rtty1, 1.7.10 -> 1.20.1 Forge)

## Scope and new API package

New API package `com.hbm.port.api.rtty`:

- `RTTYSystem` - faithful port of `com.hbm.tileentity.network.RTTYSystem`
  (`broadcast`, `listen`, `peek`, `updateBroadcastQueue`, `serverTick`, `publish`, `getTestSender`
  Song of Storms at 300 BPM, `RTTYSpecialSignal`, `RTTYChannel`/`Channel`). It keeps the original
  queue/read contracts: one pending signal per channel per level, integral values queued in the
  same tick summed as `long` strings, other later signals replacing earlier ones, publication
  stamped with the level game time and clearing the queue, the readable map retaining old
  channels, `listen` returning stale channels too while answering only fresh (`>= time - 1`)
  `ping` signals with `pong` when `ROR_ALLOW_PING` is true (new `HbmConfig.ROR_ALLOW_PING`,
  original default `true`), and the magic test channel `2012-08-06`. Channels are arbitrary
  strings (no numeric range); radio-torch GUIs keep their original 15/10 character limits and the
  satellite frequency range `0..100000` stays in `SatLinkEntity`.
- Port extensions (documented deviations, tested): deterministic `subscribe`/`unsubscribe`
  delivery in broadcast insertion order and subscription order via `RTTYSubscriber`,
  `RTTYSubscription`; `saveToNbt`/`loadFromNbt` snapshot (`channels` list with `name`,
  `timeStamp`, `type`, `signal`); `worldByDimensionId` mapping legacy ids `-1/0/1` to the three
  vanilla dimensions and returning null for unregistered ids.
- `RTTYCardEnvironment` + `Handle` - port of `ItemRTTYCard.Environment`/`RTTYChanHandle` without
  OpenComputers types: `open`/`bindEvent`/`unbindEvent`, `update` event loop with timestamp
  dedup and signal sink, original NBT keys `boundEvents` (string list, written only when
  non-empty), handle `cardAddress`/`channel`; handle `channel`/`read`/`write`/`readSync`/`writeSync`.
- `ComputerPeripheral` (+ `Arguments`) - mod-owned CC-style peripheral interface used to carry the
  original OC callback names, argument checks and return arrays without any `li.cil.oc` reference.
- `ROR`, `RORFunctionException`, `NoteBuilder`, `RttyServerEvents` (original server-tick PRE-phase
  publish).
- `RbmkRtty` is now a compatibility facade delegating to `RTTYSystem`; old panel/radio/radar
  callers and tests keep working on the shared bus and channel objects.

## Integration table (original -> port)

| Original integration | Port status | Notes |
| --- | --- | --- |
| `RTTYSystem` + `ModEventHandler.onServerTick` publish | ported | `com.hbm.port.api.rtty.RTTYSystem`, `RttyServerEvents`; `RbmkRtty` delegates. |
| `ItemRTTYCard` / `ModItems.rtty_card` | ported item + environment | `RttyCardItem`, `RttyRegistration`; id `hbm:rtty_card`, stack 1, original texture byte-identical, model/lang fragments; tooltip desc + `oc:data.node.address` + gray `Tier 2`. |
| `rtty_card` soldering recipe | blocked (OC-only) | original is inside `Loader.isModLoaded("OpenComputers")` and requires OC Microchip (meta 25) + Card Base (meta 33); no OC items in port -> stays absent (existing assertion kept). No vanilla recipe existed. |
| `ItemRTTYPager`, `ItemRTTYDesignator` | not ported (slice boundary) | Original RTTY callers, but they are dedicated GUI items (`GUIScreenPager`/`GUIRTTYDesignator`, `NBTItemControlPacket`) outside the rtty_card requirement; no items/recipes/models existed in the base port. `rtty_designator` recipe also needs unported `rangefinder`. |
| `TileEntityRadioAUTOCAL` ROR (`enable`/`disable`/`suspend`/`resume`) | already ported, on shared bus | `RadioAutocalEntity` uses `RTTYSystem`, parser via `RadioBus.listen` (ping/pong preserved). |
| `TileEntityRadioAUTOCAL` OC callbacks | ported as CC-style peripheral | `RadioAutocalEntity implements ComputerPeripheral` component `radio_autocal`: `setBuffer` (returns false when truncated), `getBuffer`, `setScript` (trim/split/jump points/stop reason), `getScript` (trailing newline), `setState`/`getState`, `setIgnoreError`/`getIgnoreError`, `setAutoReboot`/`getAutoReboot`, `getHistory` bounds. OC node itself is the OC-only boundary. |
| `TileEntityRadioTelex` OC callbacks | ported as CC-style peripheral | `RadioTelexEntity implements ComputerPeripheral` component `ntm_telex`: `getChannels` `{tx,rx}`, `setChannels(rx,tx)` returning old `{tx,rx}`, `getSendingTexts`, `getReceivingText`, `setSendingText` (5 lines, empty/missing clears, >33 truncates, returns `{true}`), `printMessage`, `clearAll`, `sendMessage` (true while not sending, false otherwise). |
| `TileEntityRadioTorchBase/Reader/Controller` OC callbacks | ported as CC-style peripheral | `RadioEntity implements ComputerPeripheral`: sender/receiver `radio_torch` (`setChannel`, `getChannel`, `setPolling`, `getPolling`, `setCustomMap`, `getCustomMap`, `setCustomMapValues`, `getCustomMapValues`); controller `radio_controller` (`setChannel` with original prev/receiving reset, `getChannel`, `setPolling`, `getPolling`, `send` -> RTTY broadcast); reader `radio_reader` (`setChannel`, `getChannel`, `setName`, `getName`, `setPolling`, `getPolling`, `read`); logic/relay/counter had no OC component and expose none. |
| Radio torch RTTY/RoR | already ported, migrated to API | `RadioEntity`/`RadioBus` use `RTTYSystem`; `RadioEndpoint` remains the RoR provider/interactive lookup plus new adapters. |
| `SatelliteBase.onOrbit` `SAT_LINK` broadcast | ported | broadcasts `Established connection to <type> at <x> / <z>` on `CHAN_SATLINK`. |
| `SatelliteRelay` (`relay <dim> <chan> <msg...>`) | ported | `SatelliteRelay.onCommandImpl`: parses legacy dim via `ROR.parseInt`, maps `-1/0/1` via `RTTYSystem.worldByDimensionId` (null = no-op), joins words after channel with spaces, broadcasts on target level. |
| `TileEntityMachineSatLink` (legacy3) `FUN:txrx` RTTY reply, OC callbacks | ported | `SatLinkEntity` uses `RTTYSystem.broadcast`; `ComputerPeripheral` component `ntm_satlink` (`isConnected`, `setFreq`, `getFreq`, `getType`, `send`, `read`); RoR `setfreq`/`getdata` now uses `ROR.parseInt` (same exception type). |
| `TileEntityMachineTrackingRadar` (legacy3) `FUN:getdata` RTTY | ported | `TrackingRadarEntity` uses `RTTYSystem.broadcast`, `ROR.parseInt` for index/coords. OpenComputers component was not in the original radar. |
| `TileEntityMachineSatLinker` RoR `VAL:freq`/`FUN:setfreq` | ported | `SatLinkerEntity implements RadioEndpoint.Provider/Interactive` (slot 0, range 1..SAT_ID_RANGE). |
| `TileEntityRadioRec`, RBMK panels/terminal/lever/keypad/numitron/indicator/graph/gauge | already ported, on shared bus | unchanged call sites delegate through `RbmkRtty`/`RTTYSystem`; timestamps and tests preserved. |
| `TileEntityPneumoStorageExporter` RoR (`setfilter`, `setcontinuous`, `request`, `requestslot`, `checkavailability`) | ported | `PneumaticEntity implements RadioEndpoint.Interactive` (exporter only via `RadioEndpoint.controller` gate): public `rorConfiguredMode`, `rorFilters[9][3]`, `getFunctionInfo`, `runRORFunction` exact ranges/messages, `getAvailability` broadcasts on return channel, `requestSlot`/`request` use RoR filters when configured; NBT keys `continuousRequest`, `rorConfiguredMode`, `filter_<i>_0/1/2`, `lastRedstone`, `slotDelay` added alongside existing port keys; exporter GUI button 7 + texture overlay toggles RoR mode. Item numeric id uses 1.20.1 registry ids (`BuiltInRegistries.ITEM.getId/byId`) and meta is stored in legacy filters (port network matches item/tag; meta is carried in NBT/command). |
| `TileEntityFluidCounterValve` RoR + OC | ported | `FluidCounterValveEntity implements RadioEndpoint.Provider/Interactive, ComputerPeripheral`: `VAL:value` (`getCurrentCounter`), `VAL:state`, `FUN:reset`, `FUN:setstate` (0..1 throws RORFunctionException); peripheral `ntm_fluid_counter_valve` (`getFluid`, `getCounter`, `resetCounter`, `getState`, `setState` 0/1). |
| `FluidDuctGauge.TileEntityPipeGauge` RoR + OC | ported | `DuctEntity implements RadioEndpoint.Provider, ComputerPeripheral` for gauge ducts only: `VAL:deltatick`, `VAL:deltasecond`; peripheral `ntm_fluid_gauge` (`getTransfer`, `getFluid`, `getInfo`); non-gauge ducts return null/empty. |
| `TileEntityTurretBaseNT/Artillery/HIMARS/Arty` RoR | ported | `TurretEntity implements RadioEndpoint.Interactive`: `FUN:setactive`, `FUN:targetplayers/animals/mobs/machines` (`Integer.parseInt == 1`, malformed ignored), `addwhitelist`/`removewhitelist` (no-op while `getWhitelist()` null - turret chip unported); artillery `FUN:enqueue` -> `sendCommandPosition(x+0.5,y,z+0.5)` -> `enqueueTarget`; HIMARS `FUN:setmanual` 0..1; Arty `FUN:setmode` 0..2. OC component/turret-chip callbacks remain OC-only boundary (no chip item). |
| `TileEntityMicrowave` OC test callbacks | ported as CC-style peripheral | `MicrowaveEntity implements ComputerPeripheral` `ntm_microwave`: `test`, `variableget`, `variableset` (clamp 0..5). |
| Other original RoR providers (fluid tank, battery, crackers, fusion, launch pads, etc.) | out of slice | 55 original tile entities implement RoR; only the audit-named blocks above plus pre-existing `RadioEndpoint` adapters (RBMK rod/control/terminal, wiring gauge, radio torches, AUTOCAL, legacy3) are wired here. Remaining machine slices keep their own RoR/OC notes and can implement `RadioEndpoint`/`ComputerPeripheral` without new API. |
| `ItemRTTYCard` OC Driver/Environment node | OC-only boundary | `RTTYCardEnvironment` replaces `ManagedEnvironment`/`AbstractValue`; no `li.cil.oc` dependency, no OC driver registration. |

## OC-only boundary and deviations

- OpenComputers is optional and not installed; no hard dependency or OC API reference is added.
  All expressible OC callback names/semantics are exposed through `ComputerPeripheral`; the actual
  OC node/component discovery, `computer.signal` delivery, `Direct`/`Limit` callback scheduling and
  `RTTYChanHandle` one-tick `readSync`/`writeSync` deferral are OC-only. `RTTYCardEnvironment`
  replaces the node event send with a settable `signalSink`; sync handle methods execute
  immediately in this port; `boundEvents` uses insertion order instead of `ConcurrentHashMap`
  iteration order.
- `RTTYSystem` bus publication is per game tick (server-tick START event plus the existing
  entity-driven `serverTick` fallback deduped by game time); the original unordered `HashMap`
  pending queue is a `LinkedHashMap` so publish/subscription order is deterministic.
- Bus NBT snapshot is a port extension (original `RTTYSystem` was volatile).
- `PneumaticEntity` RoR numeric item ids are runtime 1.20.1 registry ids; flattened 1.20.1 items
  mean legacy metadata is preserved in `rorFilters`/NBT/command validation but the existing port
  pneumatic network ignores metadata for matching (documented existing pneumatic1 simplification).
  `FUN:checkavailability`/`FUN:request` resolve legacy stacks to the modern item registry;
  `rorConfiguredMode` only switches filters after the original exporter GUI button 7 (the
  original `receiveControl("ror")` toggle).
- `SatelliteRelay` maps only the three vanilla legacy dimension ids; 1.20.1 has no numeric
  dimension registry, so other ids are treated like unloaded/unregistered worlds (no-op).
- `rtty_pager`/`rtty_designator` remain absent items (their GUI screens/packets are outside this
  slice); their original names exist in the original lang files only. `rtty_card` recipe remains
  absent because its only original recipe needs OpenComputers items (existing tests still pin
  this absence).
- `PneumaticEntity`/`TurretEntity` optional OC whitelist APIs stay no-op/absent while their chip
  items are unported; all RoR command behaviour above is ported.

## Merge wiring

- `RttyRegistration.register(IEventBus)` is guarded and self-registers from
  `FMLConstructModEvent` through `@Mod.EventBusSubscriber(modid = "hbm", bus = MOD)`; it
  registers the `rtty_card` item and creative entry. `HbmPort.java` was NOT edited; the merge step
  may additionally call `RttyRegistration.register(modBus)` (guard makes it harmless) or rely on
  the construct event.
- `RttyServerEvents` is a FORGE-bus subscriber and needs no explicit registration.
- No existing lang JSON, `MaterialGameTests.java`, originals, or unrelated tests were edited.
- Lang fragments `merge/rtty1/lang_<code>.json` (10 locales): `item.hbm.rtty_card` and
  `item.hbm.rtty_card.desc` from original `item.rtty_card.name`/`.desc`; de_de/en_us/ru_ru have
  native translations, the other seven fall back to en_US.
- Assets: `assets/hbm/textures/item/rtty_card.png` byte-identical to original
  `textures/items/rtty_card.png` (SHA-256 verified) and `assets/hbm/models/item/rtty_card.json`.
- Recipe counts unchanged (soldering 27, no `hbm:soldering/rtty_card`); no test count assertions
  changed.

## Tests

Dedicated batch `rtty1`:
- `com.hbm.port.rtty.RttyGameTests` (13 tests): `rtty_card` registration/stack/tooltip/texture/
  model/lang/NBT/OC recipe boundary; bus queue/aggregation/fraction/ping+config/test channel/
  facade; subscriptions/order/unsubscribe/NBT snapshot; card environment/handle/events/NBT;
  AUTOCAL callbacks; TELEX callbacks; radio torch peripherals; satellite relay + orbit announce;
  legacy3 sat-link/radar RTTY + sat-link peripheral; fluid counter valve/duct gauge RoR+peripherals;
  turret RoR/modes/enqueue; microwave OC callbacks; documented OC boundary and ROR parser.
- `com.hbm.port.block.pneumatic.PneumaticRttyGameTests` (2 tests): exporter RoR commands/NBT/menu
  toggle/availability; whole-request RoR filter reservation.

## Files and line counts

New Java (`port-1.20.1/src/main/java/com/hbm/port`):

- `api/rtty/`: `RTTYSystem.java` 445, `RTTYCardEnvironment.java` 195, `ROR.java` 81,
  `ComputerPeripheral.java` 75, `NoteBuilder.java` 48, `RORFunctionException.java` 6,
  `RTTYSubscriber.java` 7, `RTTYSubscription.java` 26, `RttyServerEvents.java` 22.
- `item/rtty/`: `RttyCardItem.java` 59, `RttyRegistration.java` 49.
- `rtty/RttyGameTests.java` 744; `block/pneumatic/PneumaticRttyGameTests.java` 123.

Modified Java (current line counts):

- `block/ducts/DuctEntity.java` 220; `block/fluidvalves/FluidCounterValveEntity.java` 276;
  `block/legacy3/SatLinkEntity.java` 179; `block/legacy3/TrackingRadarEntity.java` 382.
- `block/pneumatic/PneumaticEntity.java` 476; `PneumaticMenu.java` 170;
  `PneumaticScreen.java` 255.
- `block/radio/AutocalParser.java` 403; `RadioAutocalEntity.java` 277; `RadioBus.java` 15;
  `RadioRecEntity.java` 65; `RadioTelexEntity.java` 272.
- `block/signals/RadioEndpoint.java` 64; `RadioEntity.java` 525.
- `config/HbmConfig.java` 709 (new `ROR_ALLOW_PING` option/accessor);
  `machine/keyforgemisc/MicrowaveEntity.java` 328; `machine/rbmk/RbmkRtty.java` 80.
- `machine/satellite/SatLinkerEntity.java` 135; `SatelliteBase.java` 275;
  `SatelliteRelay.java` 45.
- `machine/turret/TurretArtilleryEntity.java` 202; `TurretArtyEntity.java` 192;
  `TurretEntity.java` 682; `TurretHimarsEntity.java` 250.

New assets/data: `assets/hbm/textures/item/rtty_card.png` (byte-identical),
`assets/hbm/models/item/rtty_card.json`, `merge/rtty1/lang_<code>.json` × 10, `NOTES.md`,
`TEST_OUTPUT.txt`.

Unmodified: `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals, existing
tests. No commits; no temporary scripts left.

## Verification

Deleted `run/world`, then from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Final clean-world run (full log `merge/rtty1/TEST_OUTPUT.txt`):

```
2515 tests are now running!
Running test batch 'rtty1:1' (15 tests)...
========= 2515 GAME TESTS COMPLETE ======================
All 2515 required tests passed :)
BUILD SUCCESSFUL in 16m 7s
```

That is 2500 pre-existing tests plus the 15 new `rtty1` tests; no existing test, count assertion
or known-flake file was modified. (Two earlier development runs caught and fixed two new-test
issues - torch support placement and same-tick event timestamps - before this passing run.)

