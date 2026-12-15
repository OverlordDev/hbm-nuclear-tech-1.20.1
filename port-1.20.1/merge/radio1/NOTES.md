# Signals and computing 1: radio / computing blocks (1.7.10 -> 1.20.1 / Forge)

Package: `com.hbm.port.block.radio`. `RadioRegistration.register(IEventBus)` is guarded and also runs from
`FMLConstructModEvent` through `@Mod.EventBusSubscriber`; `HbmPort.java` is not edited. No existing lang JSON,
`MaterialGameTests.java` or original source was edited. The only edited pre-existing files are
`data/minecraft/tags/damage_type/bypasses_armor.json` and `bypasses_effects.json` (two appended entries each).

Original registrations: `ModBlocks.java` lines 1599 (`tape_recorder`), 1637 (`broadcaster_pc`), 1906-1907
(`radio_telex`, `radio_autocal`), 2287-2288 (`radiobox`, `radiorec`), 2317 (`oc_cable_paintable`, inside the
OpenComputers `Loader.isModLoaded` guard), 2381-2382 (`logic_block`, `logic_block_invis`). Recipes:
`CraftingManager.java` lines 222-223, 236, 452, 603-604. Damage sources: `ModDamageSource.java` lines 29, 34.

## Per-block values, mechanics and port classes

All blocks use `SoundType.STONE` because none of the originals called `setStepSound` (Block default is stone).
`LogicBlock` never called `setHardness`/`setResistance`, so it keeps the Block defaults 5.0 / 10.0. The original
`Material.iron`/`Material.rock` blocks require a pickaxe; `radio_telex` is `Material.wood` and does not.

| Block ID | Original -> port classes | Exact values | Mechanics / NBT / GUI / drops / recipe |
| --- | --- | --- | --- |
| `broadcaster_pc` | `PinkCloudBroadcaster`, `TileEntityBroadcaster` -> `BroadcasterBlock`, `BroadcasterEntity`, `BroadcasterSound` | hardness 5, resistance 15; `FACING` = player horizontal facing; selection/collision `1..15, 0..10, 4..12` (N/S) or `4..12, 0..10, 1..15` (E/W); no light | Server tick: living entities in centre ±25 cube. Within 25: apply/refresh Nausea 300 ticks amp 0 only when absent or duration < 100. Within 15: `(15-d)/15*10` damage with `hbm:broadcast` (absolute: bypasses armor and effects). Render box y+2, view distance 256. Client loop: sound `block.broadcast1..3` chosen by `Random(x+y+z)`, volume/range 25/25 gives `25 - distance`, 40-tick keep-alive. Self drop. No recipe. |
| `radio_autocal` | `RadioAUTOCAL`, `TileEntityRadioAUTOCAL`, `IParse`, `ParseMSES1`, `ParseMSES1Ext1`, `ParseContext`, `GUIScreenRadioAUTOCAL` -> `RadioAutocalBlock` (+ `.Part`), `RadioAutocalEntity`, `AutocalParser`, `RadioCalculator`, `AutocalMenu`, `AutocalScreen`, `AutocalDocs` | hardness 3, resistance 10; `BlockDummyable` dimensions `{1,0,0,0,0,0}` = 1 dummy above; `FACING` = player opposite; core + hidden `radio_autocal_part`; full cube collision | Every tick (server): gameTime%60 mark changed; `ctx` created/releveled; `!isOn && autoReboot -> isOn`; `!isOn -> suspended=false`; active loop has `emergencyBrake=100`, one line per clock cycle, `SKIP` lines do not consume a cycle, `END_TICK` breaks, `SHUTDOWN` stops, error strings exactly as original; ignoreError writes lowercase enum name to `last_error`. History shift register of 6 lines; each non-SKIP line pushes `index: line`, `history[0]="Buffer: "+buffer`. Control keys `on` (cancel suspend, else toggle stop/start), `ignore`, `auto`, `payload` (split `\n`, trim, jump points, stop "Script has changed" if running). NBT keys `isOn`, `ignoreError`, `autoReboot`, `suspended`, `script` list, plus context `current`, `clockSpeed`, `buffer`, `splitString`, `variables`, `stackSize`, `st0..st255` (suspended is written but not read, as original). MS-ES1 + FEID v1.1 command set and config defaults 20/256/256 ported exactly. ROR functions `FUN:enable/disable/suspend/resume` via `RadioEndpoint.Interactive`. GUI 170×138 `gui_rtty_autocal.png`, overlay UVs (170,0/18/36), history text at (7, 73+10i), green `0x00ff00` or orange `0xff8000` while suspended; buttons ON(8,36), Ignore(28,36), Auto(48,36), Upload(84,36, reads `hbmComputerUpload/script.txt`), Open file(104,36), Download unsupported(124,36), Docs(144,36 writes original DOCS text). Permission `<=15` blocks from core y+1. Self drop. Recipe: `TAR/PAP/PAP` -> 1 (`radio_torch_sender`, `circuit_analog`, `radio_torch_receiver`, `plate_cast_copper`). |
| `radio_telex` | `RadioTelex`, `TileEntityRadioTelex`, `GUIScreenRadioTelex`, `RenderTelex` -> `RadioTelexBlock` (+ `.Part`), `RadioTelexEntity`, `TelexMenu`, `TelexScreen` | hardness 3, resistance 10; `{0,0,0,0,1,0}` = 1 dummy clockwise of facing; `FACING` = player opposite; line width 33; channels max 10 in GUI | TX: one char per tick, `pause` sets 20-tick wait, newline between the five lines, `\u0004` EOT after line 4; empty TX channel disables sending. RX: accepts character signals, clears five lines on first char after EOT, `\n` next line, `\u0007` bell (`random.orb` 2/0.5), `\u000c` arm print, `\u007f` clear, `\u0016` pause; EOT prints when armed. `print()` spawns paper named "Message" with `display.Lore` lines `§r§7<line>` for non-empty RX lines at x+0.5,y+1,z+0.5. Control keys `tx0..4`, `cmd` `snd`/`rxprt`/`rxcls`/`sve`; NBT `tx0..4`, `rx0..4`, `txChan`, `rxChan` (sending state excluded). Permission `<16` from y+0.5. GUI 256×244 `gui_telex.png`: TX lines (11,11+14i), RX lines (11,145+14i), fields (29,110)/(29,224), buttons (7/27/47/67/87,85), (127,105/219), (147,105/219), (167,105/219), oscilloscope at (199,93.5) with 48 columns and `Random(sendingChar)`. Self drop. Recipe: `SCR/W#W/WWW` -> 2 (`radio_torch_sender`, `crt_display`, `radio_torch_receiver`, planks, `circuit_analog`). |
| `radiobox` | `Radiobox`, `TileEntityRadiobox`, `ContainerRadiobox` -> `RadioboxBlock`, `RadioboxEntity` | hardness 5, resistance 10; `FACING` = player opposite; `ON` state (original meta > 5); shapes N `(4,1,11)-(12,15,16)`, S `(4,1,0)-(12,15,5)`, W `(11,1,4)-(16,15,12)`, E `(0,1,4)-(5,15,12)` /16 | Implements `IEnergyReceiver`, maxPower 500000, all six sides. Server tick when ON and `(power>=25000 || infinite)`: subtract 25000 HE (unless infinite), damage every `Enemy` (`IMob`) in `[x-15..x+15]` cube by 20 with `hbm:enervation` (absolute). NBT `power`, `infinite`. Use (not sneaking): `battery_spark` installs `infinite=true`, consumes one, sound `hbm:item.upgradePlug` 1.5/1.0; otherwise toggles ON, sound `hbm:block.reactorStart` 1.0 at pitch 1.0 on / 0.85 off. Sneaking passes. Breaking while infinite drops one `battery_spark`. No GUI (original `provideGUI` null). Self drop. Recipe: `PLP/PSP/PLP` -> 1 (`plate_steel`, `plate_dura_steel`, `ring_starmetal`; original unused key `C=fusion_core` is unported and absent from the pattern). |
| `radiorec` | `RadioRec`, `TileEntityRadioRec`, `GUIRadioRec`, `NoteBuilder` -> `RadioRecBlock`, `RadioRecEntity`, `RadioNotes`, `RadioRecMenu`, `RadioRecScreen` | hardness 5, resistance 10; `FACING` = player horizontal facing; shapes N/S `(1,0,4)-(15,10,12)`, E/W `(4,0,1)-(12,10,15)` /16 | Tick server: when ON and channel non-empty, listen; a fresh message decodes `NoteBuilder` text `instrument:note:octave[-...]`, `noteId = note+octave*12`, pitch `2^((noteId-12)/12)`, volume 3; instruments harp/bd/snare/hat/bassattack map to vanilla note block sounds. Invalid beat text yields no notes (all-or-nothing parse). Control keys `channel`, `isOn`; NBT `channel`, `isOn`. Permission `<16` from centre. GUI 220×42 region of `gui_radio.png`, title `container.radiorec`, frequency field (29,21) max 10, buttons Save (137,17), Toggle (173,17), lit overlay UV (0,42). Self drop. Recipe: `  W/PCP/PIP` -> 1 (`wire_fine_copper`, `plate_steel`, `circuit_vacuum_tube`, polymer or bakelite ingot). |
| `tape_recorder` | `DecoTapeRecorder`, `TileEntityDecoTapeRecorder`, `RenderTapeBlock`, `ModelTapeRecorder` -> `TapeRecorderBlock`, `TapeRecorderEntity` | hardness 5, resistance 15; `FACING` = player opposite; full cube shape/collision; OBJ `models/blocks/taperecorder.obj` with `deco_tape_recorder.png` | `TileEntityDecoTapeRecorder.getRotation()`: powered `rot += 3` wrapping at 360, unpowered resets to 0; original block's `createNewTileEntity` returned null, the port attaches the registered entity so the BER can draw the OBJ. No GUI, no NBT, self drop. Recipe: `TST/SSS` -> 4 (`ingot_tungsten`, `ingot_steel`). |
| `oc_cable_paintable` | `BlockOpenComputersCablePaintable` -> `OcCableBlock`, `OcCableEntity`, renderer in `RadioRenderer` | hardness 5, resistance 10; `HIDDEN` state = original meta 0/1; full cube | Use with solid full-cube `BlockItem` (not self) paints when `block==null`, stores block raw id + `stack damage & 15`; no repaint until screwdriver clears it. Dye (`forge:dyes` / `DyeItem`) sets `OCColors` table exactly (`BLACK 0x444444` … `WHITE 0xF0F0F0`, unknown -> `NONE 0`), returns PASS as original fell through to super. Screwdriver clears paint; defuser toggles hidden/meta. NBT `block` (raw block id, omitted when null), `meta`, `dyeColor`; `oc:node` omitted. `getSettings` returns `paintblock`+`paintmeta`; `pasteSettings` reads paintblock/meta/dyeColor and only applies dyeColor inside the paintblock branch (original bug preserved). Multi-pass look: base/paint block, `oc_cable_overlay` cutout, `oc_cable_color` tinted with color. Self drop. Recipe (original only when OC loaded): `WRW/RIR/WRW` -> 16 (`forge:plates/steel`, `forge:wires/fine/mingrade`, `forge:dusts/redstone`). |
| `logic_block` | `LogicBlock`, `LogicBlockActions`, `LogicBlockConditions`, `LogicBlockInteractions` -> `LogicBlock` (+ nested `TileEntityLogicBlock`), `LogicBlockActions`, `LogicBlockConditions`, `LogicBlockInteractions` | hardness 5, resistance 10, Material.rock -> stone; full cube, MODEL logic_block texture; drops nothing (original `getItemDropped` null, `noLootTable`); no recipe | Server tick: resolve action/condition/interaction by ID every tick if field null; missing action or condition sets air and returns. Order: action, condition -> `phase++`, `timer=0` or `timer++`; first tick marks dirty and sends block update (`disguised`). Right click copies `{level, tile, x, y, z, player, side(int), subX, subY, subZ(float)}` to interaction consumer (actual original argument order). NBT `phase`, `actionID`, `conditionID`, optional `interactionID`, `direction` (0..5, 6=UNKNOWN/null), optional `disguise` registry name + `disguiseMeta`; `timer` not saved. Defaults `PLAYER_CUBE_5`, `FODDER_WAVE`, direction UNKNOWN. Ported built-ins: conditions `EMPTY`, `PLAYER_CUBE_3/5/25` (original inverted-Y AABB `[y-n, y-2+n]`), `REDSTONE`, `BOMB_CRANE`; actions `FODDER_WAVE` (10 zombies at rotated radius 5, replace with `block_steel`), `COLLAPSE_ROOF_RAD_5/10` (radii 4/8, resistance<=70, falling blocks), `BOMB_CRANE` (C4 above with timer 1200/200, phase 1 starts and replaces with steel); interactions `TEST`. |
| `logic_block_invis` | `LogicBlockInvis` -> `LogicBlockInvis` | same values as `logic_block`; `RenderShape.INVISIBLE`, noOcclusion; full cube collision; drops nothing; no recipe | Same TE/API as `logic_block`, shares `logic_entity` type. |

Hidden blocks: `radio_autocal_part` and `radio_telex_part` are the port representation of the original dummy
metadata cells of `BlockDummyable` (no item, no loot, invisible air model, full cube collision, break either cell
and the other disappears; breaking a dummy drops the core item). They are included in the slice-local pickaxe tag
`data/hbm/tags/blocks/radio1_mineable.json` together with the nine original blocks.

Damage types `data/hbm/damage_type/broadcast.json` and `enervation.json` (`message_id`, exhaustion 0, scaling never,
effects hurt) are appended to `bypasses_armor` and `bypasses_effects` (the slice's established 1.20.1 equivalent of
`setDamageIsAbsolute().setDamageBypassesArmor()`).

## Assets, lang, loot and recipes

- Textures copied byte-identically: `broadcaster_pc`, `radiobox`, `radiorec`, `radio_telex`, `deco_tape_recorder`,
  `oc_cable_base/overlay/color`, `logic_block` under `textures/block/`; `ModelBroadcaster/ModelRadio/ModelRadioReceiver`
  under `textures/models/model_broadcaster/model_radio/model_radio_receiver.png` (lowercase paths required by
  ResourceLocation, same bytes); `textures/models/machines/autocal.png`, `telex.png`; GUI `gui_rtty_autocal.png`,
  `gui_telex.png`, `gui_radio.png`. OBJ files `models/machines/autocal.obj`, `telex.obj`,
  `models/blocks/taperecorder.obj` are byte-identical. Verified by SHA-256 (20/20 pairs) and `block_steel.png`.
- Blockstates/models: the six original renderer-driven blocks use stub block models with original particle texture
  and `builtin/entity` item models, drawn by `RadioRenderer` (original Techne boxes and OBJ UVs, autocal/telex/tape
  OBJ files loaded at runtime like the machines7 slice, OC cable three layered cubes). `logic_block` and
  `logic_block_invis` use cube_all `logic_block`; hidden parts use `minecraft:block/air`.
- Loot tables `hbm:blocks/<id>` with `survives_explosion` for the seven dropping blocks; logic blocks and parts use
  `BuiltInLootTables.EMPTY`/`noLootTable`.
- Recipes: all six original shaped recipes whose ingredients exist in the port, exact counts 2/1/16/4/1/1. No
  recipe for `broadcaster_pc`, `logic_block`, `logic_block_invis` (none in `CraftingManager`).
- Lang fragments `merge/radio1/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua,
  zh_cn: nine block keys plus `container.radiorec`, taking each locale's original `.lang` value and falling back to
  original en_US where missing. `logic_block_invis` has an original name only in pt_BR; other locales use the direct
  English rendering "Invisible Logic Block (DEBUG)".

## Skipped / deviations (explicit)

- **OpenComputers**: `oc_cable_paintable` OC node, `Environment`/`SidedEnvironment`/`Colored`, `sidedNode`,
  `canConnect(side)`, network join/remove and `oc:node` NBT are skipped (no OC API in the port). The block, paint,
  dye/color, screwdriver/defuser and NBT behaviour are ported. Its recipe is enabled unconditionally (original
  required OC loaded, and the register call was guarded).
- **AUTOCAL OpenComputers callbacks** `getComponentName`/`setBuffer`/`getBuffer`/`setScript`/`getScript`/`setState`/
  `getState`/`setIgnoreError`/`getIgnoreError`/`setAutoReboot`/`getAutoReboot`/`getHistory` are skipped; all GUI and
  ROR (`FUN:`) controls and the full MS-ES1/FEID interpreter are ported. Config values are the original defaults.
- **TELEX OpenComputers callbacks** `getComponentName`/`getChannels`/`setChannels`/`getSendingTexts`/
  `getReceivingText`/`setSendingText`/`printMessage`/`clearAll`/`sendMessage` are skipped.
- **Logic built-ins requiring unported content**: conditions `ABERRATOR`, `PUZZLE_TEST` and actions `POWER_LOCK`,
  `BOMB_TRAP`, `DEAD_GUY_CRANE`, `SKELETON_GUN_TIER_1/2/3`, `ZOMBIE_TIER_1/2`, `ABERRATOR`, `PUZZLE_TEST`,
  `MISSILE_STRIKE`, `IRRADIATE_ENTITIES_AOE`, and interactions `POWER_LOCK`, `RADAWAY_INJECTOR` are omitted from
  the port maps (unknown IDs delete the block as original missing IDs do). `FODDER_WAVE` omits the original
  `MobUtil.slotPoolAdv` equipment assignment because several pool items are unported; zombie count, ring layout
  (radius 5, 36° steps, heightmap y, yaw i*36) and `block_steel` replacement match. `LogicBlock.getIcon` dynamic
  disguise texture is not rendered (disguise fields/NBT are preserved). `COLLAPSE_ROOF` skips air cells (original
  air falling entities died same tick) and uses vanilla falling-block entities. `BOMB_CRANE` uses the port's
  `charge_c4` facing state/timer/started fields.
- **Broadcaster**: `EntityPinkCloudFX` conversion of `radiorec` into `broadcaster_pc` is skipped (pink cloud entity
  outside this slice). Client loop sound is reproduced with a tickable sound instance; original render-distance
  65536 is kept via view distance 256.
- **Radiobox**: original `TilePort`/Nodespace subscription is replaced by the port's `IEnergyReceiver` capability on
  the block entity, which `UniNodespace` discovers on adjacent cable nodes. `EntityFBI`/`EntityFBIDrone` exclusion is
  omitted because those mobs are not in the port (the `Enemy` interface is the `IMob` equivalent).
- **Radiorec / Telex bus timing**: port `RbmkRtty` stamps messages with the publication tick instead of the original
  PRE-phase `worldTime-1`; therefore one-shot checks (`RadioRec` exact message tick and Telex RX fresh-character
  window) use `timeStamp == gameTime` so each published message is consumed once, while AUTOCAL `poll` keeps the
  original `>= gameTime - 1` bound. Fresh `ping` -> `pong` is implemented in `RadioBus.listen` like original
  `RTTYSystem.listen`. `RadioRec` tick calls `RbmkRtty.serverTick` so queued messages publish each tick.
- **Text/NBT modern format**: telex paper uses `setHoverName(Component.literal("Message"))` and the same
  `display.Lore` strings; `GUIScreen*` OS file dialogs are implemented with `Util.getPlatform().openFile`, and the
  AUTOCAL documentation text is the original `DOCS` array.
- **Tests batch**: all 12 `RadioGameTests` use their own `batch = "radio1"` so adding test methods does not shift
  the default GameTest batch grid (which otherwise left pre-existing turret-nearby zombies in range; the same
  measure is documented by the stones1 slice). Tests clean up all spawned zombies, drops and the BOMB_CRANE charge.

## Verification

`RadioGameTests` (12 tests): registration/values/loot/tags/recipes; broadcaster shape/effects/damage type/refresh
threshold; radiobox shapes/toggle/battery install+drop/HE drain/enervation/infinite/off/sneak; radiorec notes,
instrument table/pitch, control and NBT; tape recorder shape/rotation/wrap/reset; OC cable paint/repaint veto/
screwdriver/16 dye colors/defuser/settings/paste bug/NBT; logic block ordering/phase-timer/TEST interaction,
use-argument order and types, NBT/disguise/direction, missing action deletion; logic conditions inverted-Y boxes,
REDSTONE, FODDER_WAVE 10 zombies + steel replacement, BOMB_CRANE charge timer 1200/200 + start + steel, invis
render/collision/no drops; AUTOCAL script run, history, buffers/variables/sends/shutdown, toggles, ignoreError
`last_error`, autoReboot loop script, ROR functions and NBT round trip; full MS-ES1/FEID parser instruction set
(errors, limits, stack 256, buffer truncation 256, jumps, send/listen/poll, substitute); TELEX TX stream/pause,
RX control codes/EOT print, paper name+lore, NBT/client sync, cleanup; dummy blocks placement/break/drop and bus
ping/pong freshness.

Clean-world run from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

First clean run passed all our tests and failed only the pre-existing landmine flake
`landminetriggersonlywhenprimed`; the required re-run completed **2046 tests, All 2046 required tests passed**,
`BUILD SUCCESSFUL in 6m 3s`. The full log of that passing run is `TEST_OUTPUT.txt`.
