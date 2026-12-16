# Client GUI 3 — ghost/recipe-selector screens, upgrade panels, molten columns, SILEX frame/wave

Package additions live in `com.hbm.port.client.gui` (`MoltenColumnSpec`, `MoltenColumnRenderer`,
`UpgradePanelSpec`, `ClientGui3GameTests`) and `com.hbm.port.machine.silex` (`SilexDisplay`), plus
in-place edits of the named screens/menus/entities. **No `HbmPort.java` change** and no new
registration hook: every edited menu/screen/entity was already registered by its slice, and no new
menu type or channel was added. No new items, blocks or recipes were added: every asserted recipe
and item count from the base commit is unchanged (the existing failures below are unrelated to
this slice). No new textures were needed; the 27 GUI textures used by the edited screens are
already present and SHA-256-identical to the 1.7.10 originals (pinned by
`texturesPinnedToOriginalBytes`).

## Files (lines)

| File | Lines | Role |
|---|---:|---|
| `src/main/java/com/hbm/port/client/gui/ClientGui3GameTests.java` | 679 | new, 12 GameTests, batch `clientgui3` |
| `src/main/java/com/hbm/port/client/gui/MoltenColumnSpec.java` | 81 | new, pure `drawStack` geometry |
| `src/main/java/com/hbm/port/client/gui/MoltenColumnRenderer.java` | 32 | new, additive tinted strip blits |
| `src/main/java/com/hbm/port/client/gui/UpgradePanelSpec.java` | 86 | new, panel positions/anchors/keys/literals |
| `src/main/java/com/hbm/port/machine/silex/SilexDisplay.java` | 75 | new, frame row + wave geometry (server-safe) |
| `src/main/java/com/hbm/port/machine/chemfactory/GhostItems.java` | 52 | list cycling overloads + `templateFolder()` |
| `src/main/java/com/hbm/port/api/upgrade/IUpgradeInfoProvider.java` | 107 | `infoLevels` + `getUpgradeInfo(int[])` |
| `src/main/java/com/hbm/port/machine/foundry/MatsFormat.java` | 25 | public, `amount(int, boolean)` mB shift view |
| `src/main/java/com/hbm/port/machine/foundry/CrucibleEntity.java` | 446 | full recipe/waste stack ContainerData sync |
| `src/main/java/com/hbm/port/machine/foundry/CrucibleMenu.java` | 97 | decode stack lists |
| `src/main/java/com/hbm/port/machine/foundry/CrucibleScreen.java` | 98 | exact strips/stacks/tooltips/icon fallback |
| `src/main/java/com/hbm/port/machine/oreproc/ArcFurnaceEntity.java` | 515 | `MAX_SYNCED_LIQUIDS` 6 → 64 |
| `src/main/java/com/hbm/port/machine/oreproc/ArcFurnaceScreen.java` | 102 | exact strips/tooltips |
| `src/main/java/com/hbm/port/machine/workshop/RotaryFurnaceScreen.java` | 118 | exact output strip/tooltip |
| `src/main/java/com/hbm/port/machine/silex/SilexEntity.java` | 343 | `DATA_FRAME_ACCEPTED` slot |
| `src/main/java/com/hbm/port/machine/silex/SilexMenu.java` | 119 | `frameAccepted()` / `frameRow()` |
| `src/main/java/com/hbm/port/machine/silex/SilexScreen.java` | 142 | frame sprite + animated wave |
| `src/main/java/com/hbm/port/machine/silex/SilexRecipes.java` | 713 | `getOutputFluid` also finds direct fluid recipes |
| `src/main/java/com/hbm/port/machine/assemblyfactory/AssemblyFactoryScreen.java` | 170 | ghost inputs + template fallback |
| `src/main/java/com/hbm/port/machine/chemical/ChemicalPlantScreen.java` | 161 | ghost inputs + template fallback |
| `src/main/java/com/hbm/port/machine/fusion/FusionPlasmaForgeScreen.java` | 169 | restored bars/LEDs/needles/icon/ghost/tooltips |
| `src/main/java/com/hbm/port/machine/fusion/FusionTorusScreen.java` | 117 | selector icon/template fallback, vanilla button overlay removed |
| `src/main/java/com/hbm/port/machine/orbusprecass/PrecAssScreen.java` | 172 | ghost inputs (accepted/broken) + template fallback |
| `src/main/java/com/hbm/port/machine/cyclotron/PurexScreen.java` | 160 | ghost inputs + template fallback |
| `src/main/java/com/hbm/port/machine/assembly/AssemblyScreen.java` | 134 | ghost inputs + template fallback |
| `src/main/java/com/hbm/port/block/machines3/MachineScreen.java` | 104 | rock mill ghost input + template fallback |
| `src/main/java/com/hbm/port/block/machines7/MachineScreen.java` | 107 | supercomputer ghost inputs + template fallback |
| `src/main/java/com/hbm/port/machine/welder/ArcWelderEntity.java` | 344 | upgrade level caps in data (10 → 24 slots) |
| `src/main/java/com/hbm/port/machine/welder/ArcWelderMenu.java` | 124 | `upgradeInfoLines()` |
| `src/main/java/com/hbm/port/machine/welder/ArcWelderScreen.java` | 91 | panel icon (78,67) + fixed-anchor tooltip |
| `src/main/java/com/hbm/port/machine/workshop/SolderingStationEntity.java` | 339 | upgrade caps (11 → 25 slots) |
| `src/main/java/com/hbm/port/machine/workshop/SolderingStationMenu.java` | 125 | `upgradeInfoLines()` |
| `src/main/java/com/hbm/port/machine/workshop/SolderingStationScreen.java` | 104 | panel icon (78,67) + tooltip |
| `src/main/java/com/hbm/port/machine/pyrocoker/PyroOvenEntity.java` | 365 | upgrade caps (11 → 25 slots) |
| `src/main/java/com/hbm/port/machine/pyrocoker/PyroOvenMenu.java` | 122 | `upgradeInfoLines()` |
| `src/main/java/com/hbm/port/machine/pyrocoker/PyroOvenScreen.java` | 90 | panel icon (108,76) + tooltip |
| `src/main/java/com/hbm/port/machine/oreproc/CrystallizerScreen.java` | 79 | static upgrade panel (117,22) + fixed anchor (200,45) |
| `src/main/java/com/hbm/port/machine/centrifuge/CentrifugeScreen.java` | 67 | static upgrade panel (160,16) |
| `src/main/java/com/hbm/port/machine/cyclotron/CyclotronScreen.java` | 88 | static upgrade panel (49,85) |
| `src/main/java/com/hbm/port/machine/electricfurnace/ElectricFurnaceScreen.java` | 49 | static upgrade panel (115,19) |
| `src/main/java/com/hbm/port/machine/mixer/MixerScreen.java` | 114 | static upgrade panel (152,55) |
| `src/main/java/com/hbm/port/machine/mininglaser/MiningLaserScreen.java` | 98 | panel (87,31) + fixed anchor (141,55), literal lines |
| `src/main/java/com/hbm/port/machine/oil/PumpjackScreen.java` | 78 | oil-well panel (160,21) |
| `src/main/java/com/hbm/port/machine/utilmachines/FrackingTowerScreen.java` | 84 | oil-well panel (160,21) |
| `src/main/java/com/hbm/port/block/utility/UtilityScreen.java` | 147 | derrick oil-well panel (160,21) |
| `src/main/java/com/hbm/port/machine/shredder/ShredderScreen.java` | 76 | red warning panel (-16,36) + literal error tooltip |
| `src/main/java/com/hbm/port/machine/turbinereformer/LargeTurbineScreen.java` | 90 | real type-6 sprite replaces fake red square |
| `src/main/java/com/hbm/port/machine/press/PressScreen.java` | 51 | original smooth speed needle (34,25, 0x7F0000) |
| `src/main/java/com/hbm/port/block/legacy3/CustomMachineScreen.java` | 137 | original smooth heat needle (70,62, 0x7F0000) |
| `merge/clientgui3/lang_<code>.json` ×10 | 6 keys each | `desc.gui.upgrade*` original translations |

## 1. Ghost items / recipe-cycling screens

Every 1.7.10 screen that called `extractForCyclingDisplay(20)` was audited (`GUICrucible`,
`GUIFusionTorus`, `GUIMachineAssemblyFactory`, `GUIMachineChemicalFactory`, `GUIMachinePlasmaForge`,
`GUIMachinePrecAss`, `GUIMachinePUREX`, `GUIMachineRockMill`, `GuiInfoContainerProcessor` subclasses
`GUIMachineAssemblyMachine` / `GUIMachineChemicalPlant` / `GUIMachineSuperComputer`; `GUIMixer`
only uses cycling inside its recipe-label tooltip, not slots). The port's six recipe-cycling port
screens all derive the selected recipe from the already-synced recipe-index data + client recipe
list; no new sync packet was needed. Ghost cycling uses `GhostItems.cyclingStack` (20 × 50 ms
phase, count from the recipe input; list overload for accepted/NEI stacks). The recipe-box icon
now falls back to the real `hbm:template_folder` item exactly like `GuiInfoContainer.TEMPLATE_FOLDER`.

| Original GUI | Port screen | Status / change |
|---|---|---|
| `GUIMachineChemicalFactory` | `ChemFactoryScreen` | already ported by clientgui1 (ghost inputs + template fallback) |
| `GUIMachineAssemblyFactory` | `AssemblyFactoryScreen` | ported: 4 module boxes at (7/116, 54/110), recipe output/template fallback, ghost inputs in module slots `SLOT_INPUT + module*14 + i` (up to 12), washed empty slots |
| `GUIMachineChemicalPlant` | `ChemicalPlantScreen` | ported: icon at (8,126) output or template, ghost inputs in `SLOT_ITEM_INPUT + i` (up to 3) |
| `GUIMachinePlasmaForge` | `FusionPlasmaForgeScreen` | ported: icon at (8,81), ghost inputs in `SLOT_INPUT_FIRST + i` (up to 12); Input alternatives use the list cycling; full screen bars/LEDs/gauges restored too |
| `GUIMachinePrecAss` | `PrecAssScreen` | ported: icon at (8,126), ghost accepted-stack cycling in `SLOT_ITEM_INPUT + i` (up to 9); broken-item recipes ghost `BrokenItem.make(target)` with the input count |
| `GUIMachinePUREX` | `PurexScreen` | ported: icon at (8,126), ghost inputs in `SLOT_ITEM_INPUT + i` (up to 3) |
| `GUIMachineRockMill` | `machines3.MachineScreen` (mill mode) | ported: icon at (8,90), template fallback, ghost input over slot 2 at (8,27) using the recipe's count (empty for the colloid recipe) |
| `GUIMachineAssemblyMachine` | `AssemblyScreen` | ported: icon at (8,126), template fallback, ghost inputs in `SLOT_INPUT + i` (up to 12) |
| `GUIMachineSuperComputer` | `machines7.MachineScreen` (computer) | ported: icon at (8,81), template fallback, ghost inputs in `SLOT_INPUT_FIRST + i` / slots 2..4 (up to 3) with the recipe count |
| `GUIFusionTorus` | `FusionTorusScreen` | selector icon/template fallback at (44,81) ported; the overlapping vanilla `>` button widget was removed (click handling already existed). Fluid-only recipes' original `ItemFluidIcon` cannot be shown because `fluid_icon` is not a port item |
| `GUICrucible` | `CrucibleScreen` | template fallback at (107,81) added (recipe print tooltip already existed) |

**Wash deviation (inherited from clientgui1):** empty ghost slots are washed with a translucent
grey fill (`0x7FB0B0B0`) instead of the original 50 %-alpha re-blit of the GUI texture slot region
(`GuiGraphics.blit` has no tinted-alpha overload). Positions and cycling times are exact.

**Remaining:** the global `GUIScreenRecipeSelector` window itself (176 × 132 searchable 8 × 5 icon
grid with paging, `gui_recipe_selector.png`) is not ported; the port already replaced it in every
machine with the existing recipe-index cycling buttons. Its recipe hover print grid is therefore
also not ported; selector tooltips keep the port's existing recipe summaries.
`GUIFusionTorus` fluid-only recipe icons remain blank (no `fluid_icon` item).

## 2. Upgrade info panels

Original `GuiInfoContainer.getUpgradeInfo(tile)` was only called by three screens:
`GUIMachineArcWelder` (78,67 8×8), `GUIMachineSolderingStation` (78,67 8×8) and `GUIPyroOven`
(108,76 8×8). All three drew `drawInfoPanel(..., 8)` (small blue `*` from `gui_utility.png`) and
passed the **panel coordinates** (not the mouse) as the tooltip anchor. Ported exactly with
`GuiInfoPanels.draw(..., 8)` and `UpgradePanelSpec` data.

Server sync: `IUpgradeInfoProvider.infoLevels(provider)` returns one cap per
`UpgradeType.values()` entry (`-1` when `canProvideInfo(type, 0, false)` is false, else
`getValidUpgrades().getOrDefault(type, 0)`). The three entities append these 14 values to their
`ContainerData`; the menu rebuilds the exact original `upgrade.gui.title` / `upgrade.gui.speed` /
`upgrade.gui.power` / `upgrade.gui.effectiveness` / `upgrade.gui.afterburner` /
`upgrade.gui.overdrive` lines in enum order via `IUpgradeInfoProvider.getUpgradeInfo(int[])`.
PyroOven reports only SPEED and POWER (its `canProvideInfo` returns false for OVERDRIVE even
though its valid-upgrades map has 3), matching `TileEntityMachinePyroOven`.

Static panels (original fixed text arrays) were restored from `desc.gui.upgrade*` keys (six
original keys added to `merge/clientgui3/lang_<code>.json`, real 1.7.10 locale values where
present, English fallback for de_de/fr_fr/it_it where the classic file lacked them):

| Original GUI | Port screen | Panel (x,y) | Tooltip anchor | Lines |
|---|---|---|---|---|
| `GUIMachineCrystallizer` | `CrystallizerScreen` | (117,22) 8×8 type 8 | fixed (200,45) | title, speed, effectiveness, overdrive |
| `GUIMachineCentrifuge` | `CentrifugeScreen` | (160,16) 8×8 type 8 | mouse | title, speed, power, overdrive |
| `GUIMachineCyclotron` | `CyclotronScreen` | (49,85) 8×8 type 8 | mouse | title, speed, effectiveness, power |
| `GUIMachineElectricFurnace` | `ElectricFurnaceScreen` | (115,19) 8×8 type 8 | mouse | title, speed, power |
| `GUIMachineOilWell` | `PumpjackScreen`, `FrackingTowerScreen`, `UtilityScreen` (derrick) | (160,21) 8×8 type 8 | mouse | title, speed, power, afterburner, overdrive |
| `GUIMixer` | `MixerScreen` | (152,55) 8×8 type 8 | mouse | title, speed, power, overdrive |
| `GUIMiningLaser` | `MiningLaserScreen` | (87,31) 8×8 type 8 | fixed (141,55) | 10 hardcoded English lines (exact literals) |

Non-upgrade info panels also closed while auditing: `GUIMachineShredder` red exclamation panel
type 6 at (-16,36) when either blade is 0 or 3, tooltip anchored at (-8,52) with the literal
`Error: Shredder blades are broken or missing!`; `GUIMachineLargeTurbine` error panel type 6 at
(-16,68) now uses the real `gui_utility.png` sprite instead of the port's fake red/grey fill.
Existing ports of RTG, RTG di-furnace, key forge, gas centrifuge, Zirnox, compact launcher, launch
table, breeding reactor, radiolysis, sat dock/linker, gas turbine were already using the real
sprites and were left untouched.

**Original info providers without a port GUI:** all 29 original `IUpgradeInfoProvider`
implementations have ported entities; every one has a port screen showing its upgrade area except
`TileEntityElectrolyser` in metal-electrolysis mode — the original `GUIElectrolyserMetal` screen
is still unported (the fluid `GUIElectrolyserFluid` → `ElectrolyserScreen` is ported). Its info
provider exists on `ElectrolyserEntity`, but no metal-mode panel can be shown without that screen
(part of the already-documented electrolyser metal GUI gap). No other provider is screenless.

## 3. Molten/material-stack columns (`drawStack`)

`MoltenColumnSpec` (pure) reproduces the exact original loop arithmetic, including the original
`continue`-before-`lastQuant` quirk for zero-height layers:
- **Crucible** (`GUICrucible.drawStack`): target height `(lastQuant + amount) * 79 / capacity`,
  strip `u = 176` normal / `u = 210` for `ADDITIVE` materials, `v = 89 - targetHeight`, `34 × (targetHeight - lastHeight)`
  at `(x, 97 - targetHeight)` for recipe x=62 and waste x=17.
- **Arc furnace** (`GUIMachineArcFurnaceLarge.drawStack`): `(lastQuant + amount) * 70 / capacity`,
  strip u=208, v=70-targetHeight, 16×(targetHeight-lastHeight) at (152, 106-targetHeight).
- **Rotary furnace** (`GUIMachineRotaryFurnace`): `amount = output.amount * 52 / maxOutput`,
  strip u=176, v=76-amount, 16×amount at (98, 70-amount).
`MoltenColumnRenderer` draws each segment twice with additive blending (`GL_SRC_ALPHA, GL_ONE`):
tinted `moltenColor` alpha 1.0, then white alpha 0.3 (`OVERLAY_ALPHA`), restoring default blend.

Sync changes:
- Crucible `ContainerData` grew 7 → 391 slots: indices 0..6 unchanged; 7..198 recipe stack, 199..390
  waste stack; each entry is 3 shorts (material id+1 or 0 terminator, 15-bit amount low/high) up
  to 64 stacks (`MAX_SYNCED_STACKS`, more than the 55 defined molten materials). `CrucibleMenu`
  decodes both full lists.
- Arc furnace `MAX_SYNCED_LIQUIDS` 6 → 64 (`DATA_COUNT` 25 → 199) so the existing synced liquids
  list is never truncated.
- Tooltips: Crucible regions (16,17,36,81)/(61,17,36,81), red `Empty`, yellow material name +
  `MatsFormat.amount(amount, shift)` (shift = `amount * 2 + "mB"`), progress/heat `%,d / %,dTU`
  lines, recipe `print()` hover; Arc furnace red `Empty`/yellow lines with shift; Rotary red
  `Empty`/yellow single line (removed the port's extra `units` line).
- Icons: Crucible now renders `template_folder` when no recipe is selected.

**Deviation:** `MatsFormat` keeps the port's English shape words (lower-case `block/ingot/nugget/quanta`)
rather than the original localized `matshape.*` keys (which are not in the port language files);
the mB shift string is exact. Rendering uses the existing 1.20.1 `GuiGraphics.setColor` + `blit`
tint pattern under additive blend, same pixel geometry as the original strips. Textures used are
already byte-identical (`gui_crucible.png`, `gui_arc_furnace.png`, `gui_rotary_furnace.png`).

## 4. SILEX and other GUI simplifications

- **SILEX frame sprite (`GUISILEX`):** when `tank.fill > 0`, draws the 54×9 frame at (7,41) from
  `gui_silex.png` u=176, row 118 when `PEROXIDE` or when the fluid converts to a SILEX recipe
  (`fluidConversion` UF6/PUF6/DEATH or direct fluid-icon recipe DEATH/VITRIOL/REDMUD/FULLERENE),
  row 109 otherwise. Row selection is computed in `SilexDisplay.usesAcceptedFrame` and synced as
  `SilexEntity.DATA_FRAME_ACCEPTED` (data count 7 → 8).
  **Related functional fix:** `SilexRecipes.getOutputFluid(fluid)` previously only checked the
  UF6/PUF6 item translations and missed the direct fluid-keyed recipes (DEATH, VITRIOL, REDMUD,
  FULLERENE), so `isProcessableFluid` / the frame predicate and SILEX loading of those fluids were
  wrong. It now returns the direct fluid recipe when no translation exists (matching original
  `getOutput(new ItemStack(fluid_icon, 1, id))`). SILEX recipe counts remain 294 ported / 1 skipped;
  no recipe rows added or removed.
- **SILEX wave (`GUISILEX.drawWave`):** reproduced with the original geometry (x=81, y=46, height
  16, width 84, resolution 0.5, 167 GL line segments, thickness 3 px, frequency `0.1 * 2^ordinal`,
  HSB rainbow for VISIBLE, static `guiColor` otherwise, `worldTime % (4π/freq)` offset) via
  `SilexDisplay.waveSegment` and a `DEBUG_LINES` buffer in `SilexScreen`.
- **ResearchReactor fake panel icons:** **skipped with reason.** The 1.7.10 tree contains no
  `GUIReactorResearch` class and no container for `TileEntityReactorResearch`; the texture
  `textures/gui/reactors/gui_research_reactor.png` is unreferenced anywhere in the original source
  and the deprecated tile entity implements neither `IGUIProvider` nor any GUI hook. The port
  screen is a slice-local invention; the original panel sprite types cannot be determined from the
  source, so the two filled "i" boxes were left untouched rather than guessed.
- **Fusion plasma forge screen:** besides ghost/icon, restored original power sprite rows (176,
  62-p), progress sprite (176,62) up to 70 px, LEDs (195/192,0 at 51/56,76), smooth gauges at
  (34,124) input plasma (`min(plasma/ignitionTemp,1.5)/1.5`) and (70,124) booster
  (`booster/maxBooster`) in `0xA00000`, input-energy tooltip at (25,115,18,18), and removed the
  port's invented TU/Booster/reccipe-name foreground strings. Remaining: the booster slot's
  original `drawStackText` icon-grid tooltip (Booster Isotope list cycling every 1000 ms, wrapped
  at 10/24 entries) is not ported; the selector hover shows the port recipe summary instead of
  `GenericRecipe.print()`.
- **Fusion torus selector:** replaced the overlapping vanilla `Button(">")` with the recipe icon /
  template folder at (44,81) (remaining: fluid-only recipe `fluid_icon` icons and the original
  smooth gauges vs bars).
- **PressScreen:** original `GUIElements.drawSmoothGauge` needle at (34,25), tip 5/back 2/side 1,
  colour `0x7F0000`, progress `speed/maxSpeed`, replacing the approximated bar.
- **CustomMachineScreen:** heat needle at (70,62) now uses the same original gauge direction/tip
  5/colour `0x7F0000` instead of the cos/sin stand-in.
- **Still open/unexpressible:** WoodBurner liquid tank (`liquidBurn` mode absent from the entity),
  RBMK console/panel/rod screens (`GUIRBMKRod` etc. not ported), RBMK gauge/terminal screens,
  `GUIScreenFluid` generic, `GUIFusionTorus` smooth gauges/fluid-only icon, `GUIScreenRecipeSelector`
  grid (above).

## Lang fragments

`merge/clientgui3/lang_<code>.json` ×10 (`de_de en_us fr_fr it_it ja_jp pl_pl pt_br ru_ru uk_ua
zh_cn`), **6 keys each** (only new keys):
`desc.gui.upgrade`, `desc.gui.upgrade.afterburner`, `desc.gui.upgrade.effectiveness`,
`desc.gui.upgrade.overdrive`, `desc.gui.upgrade.power`, `desc.gui.upgrade.speed`.
Values are the 1.7.10 `.lang` values for locales that had them (en_US, it_IT, ja_JP, pl_PL, pt_BR,
ru_RU, uk_UA, zh_CN); de_DE and fr_FR lacked the keys in 1.7.10 and fall back to English (same
precedent as clientgui1). Existing port lang JSONs were **not** edited; the fragments must be
folded into `assets/hbm/lang/<code>.json` at merge (until then the static panel tooltips resolve
to their keys on a real client; dynamic `upgrade.gui.*` lines already resolve because those keys
exist).

## Tests — `ClientGui3GameTests` (batch `clientgui3`, 12 tests)

1. `ghostCyclingAndRecipeIndexSync` — ingredient/list cycling phase, template folder, ChemicalPlant
   / FusionPlasmaForge / AssemblyFactory recipe-index data round-trip.
2. `ghostInputsExistForEveryRecipeMachine` — real ghost inputs resolve from recipes for chemical
   plant, assembly, assembly factory, precise assembler, PUREX, plasma forge; rock mill item ids
   exist.
3. `upgradeInfoLinesExact` — Arc welder/Soldering station/Pyro oven synced data snapshots rebuild
   exact `upgrade.gui.*` lines and cap sentinels (Pyro overdrive rejected); non-provider empty.
4. `upgradePanelSpecsMatchOriginals` — all panel coordinates/types/anchors/keys/literal lines.
5. `moltenColumnGeometrySpecs` — exact Crucible/Arc/Rotary segment rectangles, additive UV, skip
   quirk, rotary rounding/null cases, `OVERLAY_ALPHA`, `MatsFormat` shift.
6. `moltenStackSyncDecodesBothLists` — Crucible 8+8 stack data decode and Arc furnace 8-liquid
   sync with `MAX_SYNCED_LIQUIDS == 64`.
7. `silexFrameAndConversionData` — frame rows for empty/PEROXIDE/UF6/PUF6/DEATH/VITRIOL/REDMUD/
   FULLERENE/WATER/NONE, direct fluid recipe lookups, entity→menu frame sync.
8. `silexWaveGeometry` — frequency per ordinal, 167 segments, HSB/static colours, endpoints,
   offset; amplitude band.
9. `screenClassBytesPresent` — every edited screen references `GhostItems`,
   `MoltenColumnRenderer/Spec`, `GuiInfoPanels/UpgradePanelSpec`, `SilexDisplay`, needle helpers.
10. `texturesPinnedToOriginalBytes` — SHA-256 pins for all 27 GUI textures used by edited screens.
11. `langFragmentsAndServerSafeLoad` — 10 fragments ×6 keys exact English values, server-safe class
    bytes (`MoltenColumnSpec`, `UpgradePanelSpec`, `SilexDisplay`, `GhostItems`, `MatsFormat` have
    no `net/minecraft/client`), helpers load on dedicated server.
12. `recipeCountsUnchanged` — chem plant 82, assembly 557, assembly factory 35, plasma forge
    51/11, crucible 13/0, PUREX 50/2 skipped, Precise assembler skip list empty, SILEX 294/1.

## Numeric changes (all sync-shape only; recipe/item counts unchanged)

- `CrucibleEntity.DATA_COUNT` 7 → 391 (`CrucibleMenu` check/default updated; no recipe/item change).
- `ArcFurnaceEntity.MAX_SYNCED_LIQUIDS` 6 → 64, `DATA_COUNT` 25 → 199.
- `SilexEntity.DATA_COUNT` 7 → 8.
- `ArcWelderEntity.DATA_COUNT` 10 → 24; `SolderingStationEntity.DATA_COUNT` 11 → 25;
  `PyroOvenEntity.DATA_COUNT` 11 → 25 (`+ UpgradeType.values().length` = 14 each).
- No recipe/item count changed; existing assertions (assembly 557/554 & copper index 477, chem
  plant 82, etc.) are satisfied without editing counts.

## Verification

`merge/clientgui3/TEST_OUTPUT.txt` is the full log of the final clean-world (`run/world` deleted)
`.\gradlew.bat build runGameTestServer --console=plain` run:

- **2604 game tests complete; all 12 `clientgui3` tests passed** (batch line
  `Running test batch 'clientgui3:1' (12 tests)...`).
- **2 failures remain, both pre-existing at base commit `6d2d0ef27` and untouched by this slice:**
  1. `Loot2GameTests.craftingRecipesMatchOriginal` — expects `PressRecipes.recipeCount() == 25`
     while the base-commit `PressRecipes` table is the merged 36-row table (brief's own count
     table: "press 36"). Both the test and the recipe table are untouched here.
  2. `RecipeUnblock1GameTests.anvilStillBlockedRowsStayAbsent` — expects `hbm:stamp_9` absent
     while base-commit `Loot2Registration.register("stamp_9", ...)` registers it (loot2 slice);
     the test list and registration are untouched here.
  Neither failure names or exercises a clientgui3 file/feature; the other 2602 tests pass,
  including all clientgui1/clientgui2 tests and every recipe/item count assertion that was
  already consistent at base commit.
- One intermediate run (not the logged final run) also hit the Windows transient file-lock flake
  `ConfigGameTests.hiveGatingFollowsConfig` (`.\\world\\serverconfig\\hbm.toml: file in use by
  another process`); it passed in the final run without any change to that test or config code.

Live in-game rendering (blits, tint, smooth needles, SILEX wave lines, tooltip layout) cannot run
on the dedicated GameTest server and remains visually unverified, as in every prior slice; all
positions, UVs, colours, keys and cycles are pinned by the pure specs and class-byte tests.
