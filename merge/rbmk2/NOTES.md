# RBMK stage 2a — control and monitoring layer

Port of the ten RBMK control/monitoring blocks from HBM's Nuclear Tech Mod 1.7.10 to
Minecraft 1.20.1 / Forge 47.4.29. Package: `com.hbm.port.machine.rbmk`.
Stage 1 (columns, fuel rods, simulation, dials) is unchanged except for the additions listed
under "Stage-1 touch points".

## Panel table

| Block id | Original source | Port entity | Value source / output | GUI |
|---|---|---|---|---|
| `rbmk_console` | `RBMKConsole` + `TileEntityRBMKConsole` | `RbmkConsoleEntity` | 15×15 same-level column scan; 60-entry flux ring; six averaged status screens; control-rod target/colour writes | Yes: 244×172 compact grid GUI |
| `rbmk_crane_console` | `RBMKCraneConsole` + `TileEntityCraneConsole` | `RbmkCraneConsoleEntity` | link centre + four room spans + 7-block height; 0.05 position step; 0.04 load progress; `IRbmkLoadable` load/unload | Yes: crane buttons (adaptation, original had keybinds only) |
| `rbmk_display` | `RBMKDisplay` + `TileEntityRBMKDisplay` | `RbmkDisplayEntity` | 7×7 display matrix, same cell data as console plus control colour | No (original had none) |
| `rbmk_graph` | `RBMKGraph` + `TileEntityRBMKGraph` | `RbmkGraphEntity` | two units × 30 samples, RTTY channel, polling, fixed min/max | Yes: unit rows + fields |
| `rbmk_gauge` | `RBMKGauge` + `TileEntityRBMKGauge` | `RbmkGaugeEntity` | four needles, original default colours, 0..100 range, RTTY channel | Yes |
| `rbmk_indicator` | `RBMKIndicator` + `TileEntityRBMKIndicator` | `RbmkIndicatorEntity` | six lamps, original bounds and inverse max<min rule | Yes |
| `rbmk_numitron` | `RBMKNumitron` + `TileEntityRBMKNumitron` | `RbmkNumitronEntity` | two 7-digit displays, original digit mask `0b01111111`, shorten/leading-zero flags | Yes |
| `rbmk_lever` | `RBMKLever` + `TileEntityRBMKLever` | `RbmkLeverEntity` | two levers, 0.1/tick flip, one-shot or polling RTTY on/off commands | Yes; plain right-click flips the hit lever |
| `rbmk_key_pad` | `RBMKKeyPad` + `TileEntityRBMKKeyPad` | `RbmkKeyPadEntity` | four buttons, one-shot or polling RTTY command, 7-tick press timer | Yes; plain right-click presses the hit key |
| `rbmk_terminal` | `RBMKTerminal` + `TileEntityRBMKTerminal` | `RbmkTerminalEntity` | 17-line history, `chan/start/stop/send/horse/selfdestruct/clear` grammar, repeat broadcast | Yes |

All blocks: original ids, iron material, hardness 3, resistance 30, pickaxe mineable, loot
table and item model. Textures: `rbmk_console`, `rbmk_crane_console` and (for the other eight)
`rbmk_display`, copied from the original `textures/blocks/rbmk` set.

## Files

Port (`port-1.20.1/src/main/java/com/hbm/port/machine/rbmk/`):

- `RbmkColumnType`, `RbmkPanelKind`, `RbmkPanelBlock`
- `RbmkPanelEntity`, `RbmkControlReceiver`, `RbmkPanelMenu`, `RbmkPanelScreen`,
  `RbmkPanelClient`, `RbmkPanelNetwork`, `RbmkRtty`
- `RbmkConsoleEntity`, `RbmkCraneConsoleEntity`, `RbmkDisplayEntity`, `RbmkGraphEntity`,
  `RbmkGaugeEntity`, `RbmkIndicatorEntity`, `RbmkNumitronEntity`, `RbmkLeverEntity`,
  `RbmkKeyPadEntity`, `RbmkTerminalEntity`
- `RbmkPanelRegistration`, `RbmkPanelGameTests`

Resources:

- 10 blockstates, 10 block models, 10 item models, 10 loot tables
- `textures/block/rbmk_console.png`, `rbmk_crane_console.png`, `rbmk_display.png`
- `data/hbm/tags/blocks/rbmk_panels.json` (slice-local list); the shared
  `data/minecraft/tags/blocks/mineable/pickaxe.json` gets one `#hbm:rbmk_panels` reference.
  This is the only shared tag edit.
- Lang fragments for all ten locales in `merge/rbmk2/lang_<code>.json`; en_US values are used
  only for keys missing in a locale (the crane-console GUI title is the one such key).

Registration: `RbmkRegistration.register` now calls `RbmkPanelRegistration.register(modBus)`.
`HbmPort.java`, existing lang JSONs, `MaterialGameTests.java` and the original sources were not
edited.

## Structural simplifications / deviations (documented)

1. **Single-block columns.** Stage 1 collapses the four-block column to one block. The console
   therefore looks the column block entity up at `targetY` directly instead of `findCore`, and
   the crane's target column is `centerY - columnHeight - 1` instead of `findCore` from the lid.
2. **Console/crane multiblocks collapsed.** Original dimensions `{3,0,0,0,2,2}` and
   `{1,0,0,0,1,1}` with extra shells/lids are represented by one cube. No dummyable shell, lid
   or cover layer is registered.
3. **Static cube rendering.** No TESRs. Every panel is a `cube_all` model using the original
   block texture; the original 0.75-depth mini-panel shape, console screen walls, gauge needles,
   numitron segments, lever handles and crane model are not rendered.
4. **No sounds or particles.** Lever click/stop/spark sounds, keypad click, terminal explosion
   flash, AZ-5 sounds and the crane arc flash are omitted. The terminal `selfdestruct` still
   removes the block and performs a vanilla interaction-TNT explosion of radius 5 (the VNT
   weapon explosion is not ported).
5. **No linking tool.** `ItemRBMKTool` is not in the port. A placed console/display centres its
   scan on its own block and a placed crane console links to itself; `setTarget(...)` is the
   public link entry point and the crane/console GUIs use those stored targets.
6. **RTTY subset.** `RbmkRtty` is the part of `RTTYSystem` these panels use: per-level
   timestamped string channels, numeric addition on broadcast, next-tick publish and the
   original one-tick freshness check. Radio dimensions, `ping`/`pong`, the test transmitter,
   ROR function parsing and OpenComputers are not ported. No panel had a vanilla redstone
   output in the original either; the lever/keypad/terminal broadcast path is the output path.
7. **Console control scope.** Manual rods only. `rbmk_control_auto` and the boiler/outgasser/
   cooler/storage columns are not in stage 1, so the console can report `CONTROL`/`FUEL`/passive
   cells, move manual rods, assign the original five colour groups, cycle six screens and accept
   the `compressor` key as a no-op. The original `RBMKControlManual` colour field was added to
   the stage-1 manual entity for this.
8. **Automatic rod travel.** Setting a target is server-authoritative; the manual rod then moves
   at the original `0.00277 * controlSpeed` per tick. There is no separate console auto-control
   loop in the original and none was added.
9. **Crane movement.** The physical crane model/keybinds are absent. The original fields
   (`posFront`, `posLeft`, spans, `progress`, `loadedHeat`, `loadedEnrichment`) and the
   load/unload handshake are kept; movement and load are GUI button calls / public `move` /
   `requestLoad`. No tilt animation.
10. **GUIs.** Original screens were texture-driven `GuiScreen`s bound to a synced tile. This port
    uses one `AbstractContainerScreen` per panel kind with the original fields, labels and the
    console's 15×15 grid/selection/screen buttons/AZ-5, drawn with plain graphics. It is not a
    pixel copy of `gui_rbmk_console.png`. Configuration is sent with the original
    `receiveControl` NBT key layout; server sync is a tagged NBT packet instead of
    `networkPackNT`.
11. **Screen text.** The six console status strings keep the original
    `rbmk.screen.<type>=<value>` form; the compact GUI shows them in screen-button tooltips
    because there is no 3D console screen wall.
12. **Crane console GUI** did not exist in the original (it used crane keybinds); the button GUI
    is an adaptation required by the missing keybind/player-property layer.
13. **Recipes.** The original recipes need `deco_rbmk`, RBMK circuits and other items that are
    not in this port slice, so the ten blocks are creative-only (functional-blocks tab).
14. **Display** has no GUI, matching the original; shift-right-click rotates it (screwdriver
    stand-in). Console/display rotation tables and the crane 90° offset are the original ones.

## Stage-1 touch points (kept green)

- `RbmkColumnEntity`: added `craneIndicator`, console type/NBT hooks and its decrement in
  `tickColumn`.
- Passive/rod/control entities: original console type and console-NBT methods.
- `RbmkControlManualEntity`: original optional colour group field (`-1` = none), NBT and console
  short colour.
- `RbmkRegistration`: calls `RbmkPanelRegistration.register`.
No changes to the simulation, fuel arithmetic, dials or stage-1 block registration.

## Tests

`RbmkPanelGameTests` (7 tests, template `empty`, all ticks driven directly):

1. `panelRegistrationsKeepOriginalValues` — ids/items/hardness/resistance/pickaxe tag/menu.
2. `consoleScansAndControlsStageOneRods` — 15×15 scan, heat parity, target write and rod step,
   colour assignment, AZ-5, flux ring, screen cycle/assignment/display, rotation table.
3. `displayMatchesTheColumnState` — 7×7 scan, fuel type/data/heat, rotation.
4. `graphGaugeIndicatorAndNumitronReadTheColumnValue` — RTTY values from the column state,
   graph ring, gauge colour, indicator bounds, numitron flags.
5. `leverKeypadAndTerminalSendTheirSignals` — lever on/off, keypad one-shot/timer, terminal
   send/repeat/history.
6. `craneLoadsAndUnloadsAStageOneRod` — target arithmetic, column lookup, unload/load.
7. `panelNbtRoundTrip` — console target/screens, graph unit, gauge unit, terminal history.

## Verification

Command, from `port-1.20.1`, with `run/world` deleted first:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (tail in `merge/rbmk2/TEST_OUTPUT.txt`):

```
========= 683 GAME TESTS COMPLETE ======================
All 683 required tests passed :)
====================================================
BUILD SUCCESSFUL in 2m 10s
```

683 = the 676 pre-existing stage-1/material tests plus these 7.
