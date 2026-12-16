# Client GUI 1 — fluid atlas, ICF controller GUI, satellite terminal, wand editors, hover hints

Package: `com.hbm.port.client.gui` (new) plus in-place edits of the named screens. No registration
hook needed merging: every edited menu/screen/entity was already registered by its slice, and the
two new channels (satellite terminal id 3 on the existing satellite channel, `hbm:wand_control`)
are registered from already-called registration entry points — `SatelliteNetwork.register()` (called
by the satellite slice) and `WandsRegistration.register(modBus)` (called from `HbmPort` at HEAD,
line 484). `HbmPort.java` is not edited. The one new menu type, `hbm:icf_controller`, is registered
inside the existing `IcfRegistration.MENUS` deferred register, and its screen is bound in the
existing client-only `IcfClient`. No new items, blocks or recipes: all asserted recipe counts from
the base commit are unchanged (the clientgui1 tests pin the chemical-plant count at 82).

## Per-screen status (original → port)

| Screen (original class) | Status | What changed |
|---|---|---|
| `GUIDroneCrate` (crate2) | ported | Tank gauge (125, 17) 16×34 drawn with fluid atlas tiles instead of the tinted fill. |
| `GUIICF` (icfsystem) | ported | Three tank columns (44/188/224, 18) 16×70 drawn with atlas tiles. |
| `GUIMachineCustom` (legacy3) | ported | Input/output tanks (8/78 + 18i, 18) 16×34 drawn with atlas tiles. LPW2/Chungus have no tank gauges in the original either. |
| `GUIBarrel` as Orbus + `GUIMachinePrecAss` (orbusprecass) | ported | Orbus 34×52 gauge (71, 17) atlas tiles (width tiling); PrecAss tanks (8/80, port y) 52×16 horizontal orientation-1 tiles with reversed U. |
| `GUIPyroOven`, `GUIMachineCoker` (pyrocoker) | ported | Both 16×52 gauges atlas tiles. Pyro's upgrade info panel (108, 76) stays unported (no `IUpgradeInfoProvider` GUI in the port). |
| `GUIMachineChemicalFactory` (chemfactory) | ported | All 24 module gauges (3 px wide) and water/LPS gauges (7×52) atlas tiles; ghost items restored (below). |
| `GUIOreSlopper` (slopperradiolysis) | ported | Both 16×52 gauges atlas tiles. |
| `GUIRadiolysis` (slopperradiolysis) | ported | Gauges atlas tiles; the three info panels restored at (guiLeft−16, +16/+34/+52), types 10/2/3 from `gui_utility.png`, with the original tooltips (`desc.gui.radiolysis.desc`, `desc.gui.rtg.heat`, pellet list `desc.gui.rtg.pellets` + `desc.gui.rtg.pelletPower` at heat×10 in `ItemRTGPellet.pelletList` order). `IInfoProviderEC` ported: new `com.hbm.port.api.tile.IInfoProviderEC` (`provideExtraInfo(CompoundTag)`), `RadiolysisEntity` implements it with the original `output = heat * 10` double. |
| `GUIMachineTurbineGas` + `GUIHeaterHeatex` (powergen2) | ported | All four turbine tanks (48/32/36/36 px) and both heatex tanks atlas tiles; startup digits restored to the original stateful algorithm (`displayStartup`: +10^exponent per render while counter < 60 and display < 8,888,888, reset above counter 50, leading-zero blanking sprite 244) in the new pure helper `StartupDigits`, driven by the synced counter (menu value 15); online display `(int)(20 * instantPowerOutput)` unchanged. Turbine info panels restored: type 3 automode at (−16, +34), type 2 fuels at (−16, +50) with the GAS-grade `FT_Combustible` fluid list, type 7 warning at (−16, +66) when fuel < 5000 or lubricant < 1000, type 6 over it when either is 0, with `desc.gui.turbinegas.*` tooltips. |
| ICF controller (`MachineICFController`) | new GUI (original had none) | The original controller has **no GUI and no GUI texture**: its right click only assembles. The port adds a read-only status panel opened by **sneak-click** (normal click still assembles exactly as before, so existing assembly behaviour/tests are untouched): vanilla 176×166 panel, `ContainerData` sync of assembled flag, power/capacity (15-bit halves), cell/emitter/capacitor/turbo counts, port count and laser length — all original `TileEntityICFController` values. New menu type `hbm:icf_controller`. |
| Satellite terminal (`TileEntityMachineSatLink` RoR `tx`/`txrx`) | ported as packet + dock widgets | The original terminal is RoR/OC only (no GUI, no packet). The port adds `SatelliteTerminalMessage` (dock position + command string) as id 3 on the existing `hbm:satellite` channel and a command field + Send button at the bottom of `SatDockScreen`. Server validation (`handleOnServer`): server side only, dock block entity at the sent position, player within 16 blocks, command 1–256 chars, chip-linked satellite present; then the tokenized command goes through `SatDockEntity.sendCommand` → `SatelliteControl` (dirty mark like the original `tx`). Covers scanner and miner satellites like every other type (their info/state already ticks from the dock). `SatDockMenu` now carries the dock `BlockPos` (buffer constructor via `IForgeMenuType`, resolved container/data on the client). The dock info icon is now the real panel type 2 (was a grey “?” fill), as are the SatLinker panels (types 2/3 at (12, 28/44)). |
| `BlockWandJigsaw.GuiWandJigsaw`, `BlockWandTandem.GuiWandTandem` | ported | Texture-less editors at the original `width/2` field offsets and labels (pool, name/target, priorities, Rollable/Aligned toggle), sending on close like the original `onGuiClosed`. New channel `hbm:wand_control` (`WandControlNetwork`) carrying position + tag; server gate is the original `hasPermission` (creative, squared distance < 15²) before `receiveControl`. Blocks open the screens on the client through `DistExecutor` when no replace-block (and no `wand_s`) is held. |
| `BlockWandStructure.GuiStructureSave` | ported (editor part) | Name/size fields and SAVE button at the original offsets; close sends name/sizes/`save`. `WandStructureEntity.receiveControl(tag, player)` applies fields and runs the original `saveStructure` validation messages (invalid name / dimensions / volume > 8,388,608). |
| `BlockWandStructure.GuiStructureLoad` | partially unportable | Name field + LOAD button ported. **Skipped with reason:** the original browsed the client `structures` directory (`GuiFileList` over `Minecraft.mcDataDir/structures`) and read/wrote 1.7.10 `NBTStructure` files. The port has no structure-file system on either side, so a valid save/load request is answered with `gui.hbm.clientgui1.wand_structure.unsupported` after the original validation. |
| Radio torches (`GUIScreenRadioTorch*`, `GUICounterTorch`) | ported (hints) | Hover hints now use the original state-dependent texts through translatable keys: Polling/State Change, Custom Mapping/Redstone Passthrough, Descending/Ascending Order, Concatenate/Calculate, the `desc.gui.rttyLogic.cond0..9` condition lines (original lang keys, added from the 1.7.10 lang files), controller command-syntax hints, counter right-click hint. The invented “Apply”/reader hints also became keys. |
| Pneumatic tubes/storage (`GUIPneumo*`) | ported (hints) | All hover labels (pressure/range, whitelist/blacklist, redstone on/off, provider/receiver order, request mode/type, sorting ×4, focus-search, tooltip-search, filter match modes, air amount) are translatable keys under `gui.hbm.clientgui1.pneumatic.*` with the original English texts as values. |
| All other machine screens (~50) | unchanged | They still use tinted colour fills; the new `FluidGuiRenderer`/`FluidAtlas` utility is the drop-in replacement they can adopt screen by screen. Listed here honestly rather than silently converted: each remaining screen has its own gauge geometry/orientation that needs the same per-screen verification this slice applied to the named ones. |

## Fluid atlas (`client/gui`)

- `FluidAtlas` (pure, server-verifiable): original texture path `hbm:textures/gui/fluids/<lower-name>.png`,
  white tint (original `guiTint` default; the port has no custom-tinted fluids), fill pixels
  `(fill * extent) / maxFill` (long arithmetic; agrees with the original int math wherever the
  original did not overflow), vertical tiles (bottom-up, bottom row uses the tile's bottom pixels,
  later rows repeat, matching the original/repeated-UV quad) and horizontal tiles (reversed U,
  original orientation 1). Gases and plasmas go through the same tile path as liquids, exactly as
  in `FluidTank.renderTank`; `isGas`/`isPlasma` expose the trait classification.
- `FluidGuiRenderer.drawVerticalTank/drawHorizontalTank` blit the tiles (16×16 texture size), and
  `tankInfoLines` reproduces the original `renderTankInfo` tooltip lines (name, `fill/maxmB`,
  pressure lines; the original's red blink on the second pressure line is kept static dark-red).
- `GuiInfoPanels.draw` ports `GuiInfoContainer.drawInfoPanel` (types 0–11, `gui_utility.png`,
  already in the port byte-identically).

Assets copied byte-identically (SHA-256 verified against the 1.7.10 tree): all **165** PNGs of
`assets/hbm/textures/gui/fluids/` → port `assets/hbm/textures/gui/fluids/`. No other textures were
needed (`gui_utility.png` was already present).

## Chemfactory ghost items

Original: for each empty item-input slot of the selected recipe, draw
`recipe.inputItem[i].extractForCyclingDisplay(20)` (cycles every 20×50 ms through the ingredient
stacks), then wash the slot with its background at 50% alpha; the recipe box shows the icon or the
template folder. Port: `GhostItems.cyclingStack(Ingredient, count, millis)` reproduces the cycling
(`now % (1000 * size) / 1000`, count from the recipe input), the screen draws it into empty input
slots of the module whose recipe index is synced in `ContainerData`, washes with a translucent grey
fill (1.20.1 `GuiGraphics.blit` has no tinted-alpha overload for the slot-region re-blit), and falls
back to the `template_folder` item in the recipe box when no recipe is selected.

## Lang fragments

`merge/clientgui1/lang_<code>.json` ×10 (de_de en_us fr_fr it_it ja_jp pl_pl pt_br ru_ru uk_ua zh_cn),
62 keys each: 15 original keys extracted from the 1.7.10 lang files (`desc.gui.radiolysis.desc`,
`desc.gui.rtg.pelletPower`, `desc.gui.turbinegas.automode/.fuels/.warning`,
`desc.gui.rttyLogic.cond0..9`; `$` line breaks became `\n`, locales lacking a key fall back to the
original English, existing slice precedent) and 47 new keys (`gui.hbm.clientgui1.*` hover/terminal/
wand strings, `gui.hbm.icf_controller.*`, `container.hbm.icf_controller`) with English values in all
locales (there is no original translation for invented strings). Merge step: fold the fragments into
`assets/hbm/lang/<code>.json`.

## Registration / merge calls

No `HbmPort` change. Already-called entry points now also do the new wiring:
`IcfRegistration.register(modBus)` registers the extra menu type (client screen bound in `IcfClient`);
`SatelliteNetwork.register()` adds message id 3; `WandsRegistration.register(modBus)` calls
`WandControlNetwork.register()`. Optional explicit calls remain harmless (all guarded).

## Tests

`ClientGui1GameTests` (batch `clientgui1`, 10 tests): fluid tile count/classpath pins for all port
fluids incl. gas (`steam`, `hydrogen`) and plasma (`plasma_dt`), tile math for vertical/horizontal/
narrow/wide gauges and tint/gas/plasma classification, startup-digit sequence incl. reset and
leading-zero blanking, ICF controller menu data round-trip (>15-bit power, capacity formula, counts,
ports, stillValid), satellite terminal message codec round-trip + server validation (unlinked,
settarget/gettargetx, blank, overlong, wrong position, 100-block distance, scanner and miner
targets), chemfactory synced recipe index + ghost cycling stack at fixed times, radiolysis EC
`output` tag and pellet lines (heat×10, first/last pellets), wand control gate (survival rejected,
creative applied for jigsaw/tandem/structure, 100-block rejection), lang fragments ×10 locales +
screen class-byte key pins, chemplant recipe count pin (82).

Verification (clean world, `run/world` deleted):
`.\gradlew.bat build runGameTestServer --console=plain` — **2397 game tests, 1 failure**:
`trenchmasterarmorandlootpile` (“more ammo tooltip”). That failure is **pre-existing at the base
commit in this environment**: with this slice stashed, the identical clean-HEAD run also fails only
that test (2387 tests, same single failure). Its assert expects the unresolved lang key while the
server language has loaded — a load-timing race in the test itself. It is not weakened or edited
here. Full log: `TEST_OUTPUT.txt`. Live in-game rendering (screens, blits, EditBoxes) cannot be
verified on the dedicated server and remains visually unverified, as in every prior slice.

## Deviations summary

1. ICF controller GUI and satellite terminal GUI are **new** (the originals have no GUI — assembly
   click and RoR functions respectively); opened by sneak-click / dock panel, original interactions
   unchanged.
2. Chemfactory ghost wash uses a translucent fill instead of a 50%-alpha slot-region re-blit.
3. `fillPixels` uses long arithmetic (original int math overflows on billion-mB tanks).
4. Pressure tooltip line does not blink (original alternated red/dark-red by tick).
5. Wand structure save/load **files** are unportable (client directory + `NBTStructure`); editor,
   validation messages and unsupported notice are ported.
6. Wand joint toggle uses a boolean instead of the original `displayString == "Rollable"` identity
   comparison.
7. Only the named screens were converted to the atlas; the remaining ~50 colour-fill screens are
   documented above as follow-up adopting `FluidGuiRenderer`.
8. Non-English lang fragments use English fallback for the 47 invented keys (no original
   translations exist); the 15 original keys use the real 1.7.10 locale values where present.
