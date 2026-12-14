# Signals 1 — Redstone-over-Radio torches

`com.hbm.port.block.signals.SignalsRegistration.register(IEventBus)` is guarded and runs from `FMLConstructModEvent`. Each ID has an independent block, item and block entity type. `RadioTorch`, `RadioEntity`, `RadioMenu` and `RadioScreen` share implementation across the seven types. Merge the ten language fragments into the respective `assets/hbm/lang` files and include `#hbm:signals_mineable` in the pickaxe tag at integration time.

All seven blocks use hardness 0.1 and resistance 10 from `ModBlocks.java` lines 1899–1905. Placement uses the clicked face, including ceilings and walls. Input and attached machines are opposite that face. Selection extends 10/16 from the mounting face with a 4/16 square cross section. Collision is empty. The JSON geometry uses the original `rtty.obj` four side planes and inset cap. Positive sender, receiver and logic signals select the on texture.

| Block ID | Original class → port method | Behavior and saved values |
| --- | --- | --- |
| `radio_torch_controller` | RadioTorchController → `control` | `p` defaults true. Listen on `c`, accept timestamps ≥ now − 1 except −1. In edge mode invoke on burst start or changed message. Persist `prev` and `r`, retain burst state for the first tick on reload. Lowercase `FUN:` command, `!` before parameters and `:` between parameters. |
| `radio_torch_counter` | RadioTorchCounter → `count` | Three independent ghost filters. `c0..2`, `l0..2`, `mode0..2`, `items` with `slot`. Sum all matching stack sizes, including totals above 15. No fixed thresholds. Publish on change, filter/channel edit or polling. Empty filters and channels skip. |
| `radio_torch_logic` | RadioTorchLogic → `receive`, `matches` | `c`, `l`, `u`, `m0..15`, `c0..15`, `d`. First nonempty matching index wins in 0–15 order or 15–0 when descending. Operators 0–5 compare signed longs using `<`, `<=`, `>=`, `>`, `==`, `!=`. Operators 6–9 use equals, not equals, contains, not contains. Invalid numbers fail. A stale polling input becomes `"0"` before evaluation. |
| `radio_torch_reader` | RadioTorchReader → `read` | Eight `c0..7`, `n0..7`, `p0..7` channels, names and previous strings. Request `VAL:` plus lowercase name. Broadcast non-null results initially, on edits or changes, or during polling. |
| `radio_torch_relay` | RadioTorchRelay → `relay`, `expand`, `Calculator` | `c`, expression `e`, variable compound `v`, result string `l`, concatenation `m`. Replace paired `$channel$` tokens, substitute zero for empty values. Polling treats timestamps older than one tick as zero. Requires a known input. Arithmetic returns Java double text, exceptions return `"0"`. Preserve original persistent force flag after expression/channel edits until reload and the `setConcat` false branch. |
| `radio_torch_receiver` | RadioTorchReceiver → `receive`, `decode` | `c`, `m`, `l`, `u`, `m0..15`. Parse decimal int and clamp 0–15, invalid gives 0. Custom duplicates choose the highest index. Polling clears stale or absent output. Weak power on all six faces, notify neighbors on transitions. |
| `radio_torch_sender` | RadioTorchSender → `tick` | Same base keys. Read support power, preferring comparator override. Send decimal 0–15 or `m0..15` on input changes or polling. Suppress empty channel or message. |

All types run every server tick. `p` selects polling and defaults false except on the controller. The original `networkPackNT(15/50)` arguments are sync distances. The queue is the port's per-level `RbmkRtty`, shared with panels. It publishes once per game tick, sums simultaneous integral values, and retains old entries. Receiver and logic edge mode accept timestamps greater than `u - 1` except −1. Both hold the previous output without a new message. Torch listeners answer fresh case-insensitive `ping` with `pong` per the original default.

## Interaction and recipes

Right-click opens the original texture region. Sender and receiver use 256×42 collapsed or 256×204 expanded, logic and reader 256×204, controller 256×42, relay 256×78 and counter 218×238. Text limits are 15 for channels except counter 10, 32 for basic mappings, 15 for logic mappings, 25 for reader names and 100 for expressions. The mode and polling icons change immediately. Apply saves text and logic operators. Right-click on a ghost filter cycles matching mode. Counter interaction range is ≤12 blocks, other menus <16.

All seven shaped recipes from `CraftingManager.java` lines 215–221 produce four. Glowstone dust above a redstone torch with quartz, iron ingot, chip, vacuum tube or basic circuit below makes sender, receiver, logic, counter or relay respectively. Reader and controller use two vacuum tubes or two chips flanking the torch with dust above. No torch recipe skipped.

## Scope and deviations

- `RadioEndpoint` exposes provider and interactive interfaces. Built-in adapters cover RBMK rod `extraction` (truncate level × 100), manual `setrods` (0–100) and `extendrods` (−100–100, clamp resulting target 0–1), and terminal `clear`, `write`, `set1`–`set17` and `submit`. Other old machine integrations, multiblock proxy forwarding and OpenComputers callbacks need corresponding port support.
- The shared port bus lacks the original musical test channel and server ping setting. Torch listeners implement its default enabled behavior. The original receiver/controller `selfdestruct` removes the block and uses a strength-5 vanilla entity-only explosion. Original VNT damage curves and special effects differ.
- Exact compares item and damage, wildcard compares item. Forge item tags replace Ore Dictionary entries. Flattened items default to wildcard. The original special bedrock-grade matcher is absent. The counter also accepts Forge item handlers.
- Menus use a snapshot on open, server-validated edits and standard slot sync. Lit blockstate handles visuals. The original continuous proximity packets and look overlays are omitted. Hover hints are English. Client rendering was not manually exercised by the headless suite.
- All ten fragments use existing locale names and original English fallback for missing entries. Original name counts out of seven are de 7, en 7, fr 0, it 4, ja 6, pl 3, pt 6, ru 7, uk 6, zh 6. All 17 PNGs and four animation metadata files were byte-compared with the original assets.

## Verification

The first clean-world run completed 1,603 tests with one failure. The second run included the additional ping test and completed 1,604 tests with 1,603 passes. All ten signals tests passed. Both runs failed only `custommissilefliesanddetonateswiththewarhead`. The second run's log is preserved in `TEST_OUTPUT.txt` lines 159 and 187–190. Concurrent edits to `AssetGapContentGameTests.java` and `LaunchTableGameTests.java` appeared during verification and are outside this slice.

`SignalsGameTests` covers registration and recipe yields, support/comparator inputs, all sixteen power levels and six faces, queued ping and polling expiry, all ten logic comparisons and priority, three counts including zero and 76, relay arithmetic and concatenation, all eight reader channels, controller burst reload and saved keys for every type. See `TEST_OUTPUT.txt` for the full clean-world `gradlew.bat build runGameTestServer --console=plain` run.
