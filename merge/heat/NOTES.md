# Heat chain port — Firebox, Steel Furnace, steel beam/grate

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-heat`
Project: `port-1.20.1` (Minecraft 1.20.1 / Forge 47.4.29, Java 17)

## Result

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`:

```
========= 54 GAME TESTS COMPLETE ======================
All 54 required tests passed :)
=====================================================
BUILD SUCCESSFUL in 45s
```

36 pre-existing tests + 18 new heat tests. Raw tail: `merge/heat/TEST_OUTPUT.txt`.

**Wiring note:** `HbmPort.java` is untouched in the deliverable, as requested. The two calls
below were applied temporarily (only for the verification run above) and then reverted with
`git checkout`, so the commit stays clean. The lead must add them to the `HbmPort` constructor,
directly after `IronFurnaceRegistration.register(modBus);`:

```java
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.steelfurnace.SteelFurnaceRegistration;
...
FireboxRegistration.register(modBus);
SteelFurnaceRegistration.register(modBus);
```

Without those calls the blocks are not registered and the new game tests fail at setup
(the 36 existing tests still pass, and `build` still succeeds).

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/`):

`machine/ShortSync.java` — splits ints above the short range into two 15-bit words for
`ContainerData` (the vanilla container-data packet writes every value as a short).

`machine/firebox/`
- `FireboxLayout.java` — 3 x 3 x 1 volume, core in the middle, placement offset 1.
- `FireboxBlock.java` — `heater_firebox`, facing + lit states, part creation/dismantling, GUI open.
- `FireboxPartBlock.java` — 8 invisible dummies with dx/dz core resolution.
- `FireboxItem.java` — shifts placement so the clicked block becomes the front-middle part.
- `FireboxEntity.java` — `TileEntityFireboxBase` + `TileEntityHeaterFirebox` logic, `IHeatSource`.
- `FireboxMenu.java` — `ContainerFirebox` slot layout, open/close counter, shift-click ranges.
- `FireboxScreen.java` — `GUIFirebox` background bars, fire icon, tooltips, module bonus tooltip.
- `FireboxClient.java` — screen registration.
- `FireboxRegistration.java` — blocks/items/BE/menu/creative/screen.
- `FireboxGameTests.java` — 6 tests.

`machine/steelfurnace/`
- `SteelFurnaceLayout.java` — 3 x 2 x 3 volume, core in the middle, placement offset 1.
- `SteelFurnaceBlock.java` — `furnace_steel`, facing state, parts, dismantling, GUI open.
- `SteelFurnacePartBlock.java` — 17 invisible dummies with dx/dy/dz core resolution.
- `SteelFurnaceItem.java` — placement shift like the firebox.
- `SteelFurnaceEntity.java` — `TileEntityFurnaceSteel`: three lanes, heat pull/decay, bonuses.
- `SteelFurnaceMenu.java` — `ContainerFurnaceSteel` slots and shift-click ranges.
- `SteelFurnaceScreen.java` — heat/progress/bonus bars and tooltips.
- `SteelFurnaceClient.java` — screen registration.
- `SteelFurnaceRegistration.java` — steel furnace plus `steel_beam`/`steel_grate` blocks and items.
- `SteelFurnaceGameTests.java` — 12 tests, including beam/grate recipes and both anvil recipes.

Modified pre-existing file (only one, as allowed): `machine/anvil/AnvilRecipes.java` — two
construction entries added after the blast furnace entry, imports for the two registrations.

Resources added under `port-1.20.1/src/main/resources/`:
- `assets/hbm/blockstates/{heater_firebox,heater_firebox_part,furnace_steel,furnace_steel_part,steel_beam,steel_grate}.json`
- `assets/hbm/models/block/{heater_firebox_off,heater_firebox_on,furnace_steel,steel_beam,steel_grate}.json`
- `assets/hbm/models/item/{heater_firebox,furnace_steel,steel_beam,steel_grate}.json`
- `assets/hbm/models/machines/{firebox_off.obj,firebox_on.obj,firebox.mtl,furnace_steel.obj,furnace_steel.mtl}`
- `assets/hbm/textures/block/{steel_beam,grate_side,grate_top}.png`
- `assets/hbm/textures/models/machines/{firebox,firebox_novent,furnace_steel}.png`
- `assets/hbm/textures/gui/machine/gui_firebox.png`
- `assets/hbm/textures/gui/processing/gui_furnace_steel.png`
- `data/hbm/loot_tables/blocks/{heater_firebox,furnace_steel,steel_beam,steel_grate}.json`
- `data/hbm/recipes/{steel_beam,steel_grate}.json`

`merge/heat/`: `lang_<code>.json` for all 10 locales, `TEST_OUTPUT.txt`, this file.

## Firebox (TileEntityFireboxBase + TileEntityHeaterFirebox)

- Block: `heater_firebox`, hardness 5, resistance 10, dummyable `{0,0,1,1,1,1}`, offset 1,
  core in the middle of 3 x 3 x 1, 8 invisible parts (`heater_firebox_part`).
- Block entity: 2 slots, both fuel; `ModuleBurnTime` exactly as original — time mods
  lignite/coal/coke 1.25, solid/rocket 1.5, balefire 0.5; heat mods lignite/coal/coke 2,
  solid 3, rocket 5, balefire 15; `baseHeat` 100, `timeMult` 1, `maxHeat` 100000.
- Tick: when `burnTime <= 0` scan slot 0 then 1, load `baseTime * timeMult`, set
  `burnHeat = module.getBurnHeat(100, stack)`, consume one item (container item handled);
  otherwise if `heat < max` decrement `burnTime`; `wasOn = true` while burning.
  Then `heat = min(heat + burnHeat, max)` if on, else `heat = max(heat - max(heat/1000, 1), 0)`
  and `burnHeat = 0`. Verified exact: coal (1600 t) -> 2000 burn time, 200 HU/t, 200 HU on the
  load tick, 20000 HU after 100 ticks, cap at 100000 after 500 ticks, no burn-time drain at cap.
- `IHeatSource`: `getHeatStored()` = heat, `useUpHeat(n)` clamps at 0 (negative values add heat,
  exactly like the original `Math.max(0, heat - n)`).
- Save/load: `maxBurnTime`, `burnTime`, `burnHeat`, `heatEnergy` plus the two slots.
- GUI 176 x 166 (`gui_firebox.png`), slots (44,27) and (62,27), player inventory y 86/104/122,
  hotbar 144; heat bar 69 x 5 at (81,28), burn bar 70 x 5 at (81,37), fire icon 18 x 18 at
  (25,26); tooltips `heat / 100,000TU`, `burnHeatTU/t`, `burnTime/20s`; burn-module bonus lines
  over empty fuel slots; `playersUsing` incremented in the menu constructor and decremented in
  `removed(Player)`, server side only.

## Steel Furnace (TileEntityFurnaceSteel)

- Block: `furnace_steel`, hardness 5, resistance 10, dummyable `{1,0,1,1,1,1}`, offset 1,
  core in the middle of 3 x 3 x 2, 17 invisible parts (`furnace_steel_part`).
- Block entity: slots 0–2 input, 3–5 output (`FurnaceResultSlot`), `processTime` 40000,
  `maxHeat` 100000, `diffusion` 0.05.
- Tick, exact original order: `tryPullHeat()`; `wasOn = false`;
  `burn = (heat - 100000/3) / 10`; per lane reset `progress`/`bonus` when the input item changes
  (item identity only, like `isItemEqual`); if `canSmelt` add `burn` to progress and subtract it
  from heat, set `wasOn`; store `lastItems`; at `progress >= 40000` add the vanilla smelting
  result, apply `addBonus`, convert every full 100 bonus into one extra result (capped at the
  output max stack size), consume one input, reset progress, and reset the input slot to
  `ItemStack.EMPTY` when it empties.
- `tryPullHeat`: if heat >= max return; if the block below is an `IHeatSource` and
  `diff = source - heat` is 0 return; if diff > 0 pull `ceil(diff * 0.05)`, remove it from the
  source, add it and clamp at max; otherwise (no source or negative diff) decay
  `max(heat/1000, 1)`.
- `canSmelt`: heat >= 33333, input non-empty, vanilla result exists, output empty or
  `isSameItem` with `result count + output count <= maxStackSize`.
- Bonus precedence: ore (`forge:ores` or `forge:ores/*`) +25, else logs (`minecraft:logs`) +50,
  else `forge:tar` +50. `forge:tar` has no items in the port yet; the branch is inert.
- Sided rules: `getSlotsForFace` = {0..5}; inputs only smeltable items, outputs not placeable,
  extraction only from 3–5.
- Save/load: `progress[3]`, `bonus[3]`, `heat`, `lastItems` (list of `{lastItem: byte, ...stack}`,
  same shape as the original).
- GUI 176 x 166 (`gui_furnace_steel.png`), slots (35,17)/(35,35)/(35,53)/(125,17)/(125,35)/
  (125,53), player inventory 84/102/120, hotbar 142; heat bar 7 x 48 at (152,67-h); per-lane
  progress 69 x 5 at (54,18+18i), bonus 69 x 5 at (54,27+18i); tooltips `progress / 40,000TU`,
  `Bonus: n%`, `heat / 100,000TU`; title `container.hbm.furnace_steel`.

## Model assets

The original renderers draw selected OBJ groups (firebox `Main`, `Door`, `InnerEmpty`/
`InnerBurning`; furnace `Plane`) after `glRotatef(-90, 0, 1, 0)` and `glTranslated(0.5, 0, 0.5)`.
For a baked `forge:obj` block model those transforms are applied to the geometry once:

- firebox: vertices `(x, y, z) -> (0.5 - z, y, 0.5 + x)`, normals `(-nz, ny, nx)`;
  `firebox_off.obj` = Main + Door + InnerEmpty, `firebox_on.obj` = Main + Door + InnerBurning
  (closed door position). Face counts preserved: 256 / 326.
- furnace_steel: same transform, single group, 284 faces.
- `firebox.mtl` / `furnace_steel.mtl` use the original model textures
  (`textures/models/machines/firebox.png`, `furnace_steel.png`); blockstate rotations follow
  the port's existing `furnace_iron` convention (south 0, west 90, north 180, east 270).

## Steel beam / grate

- `steel_beam`: hardness 5, resistance 15, full cube with the original `steel_beam.png`.
- `steel_grate`: hardness 2, resistance 5, `noOcclusion`, cutout model with `grate_top.png`
  on top/bottom and `grate_side.png` on the sides.
- Recipes: 3 steel ingots (`forge:ingots/steel`) vertically -> 8 beams; 2 x 2 beams -> 4 grates.

## Anvil recipes (`AnvilRecipes.java`)

- `heater_firebox`: vanilla furnace x1, steel plate x8, copper ingot x8 — tier 2.
- `furnace_steel`: stone bricks x16, iron ingot x4, steel plate x16, copper ingot x8,
  steel grate x16 — tier 2.

## Lang

`merge/heat/lang_<code>.json` with `block.hbm.heater_firebox`, `container.hbm.heater_firebox`,
`block.hbm.furnace_steel`, `container.hbm.furnace_steel`, `block.hbm.steel_beam`,
`block.hbm.steel_grate`. Values are the original `.lang` values; French has no firebox/steel
furnace/grate keys and falls back to `en_US` per key (its steel beam keeps `Barre d'acier`).
Italian and Polish are partly English in the original and were copied as-is.

## Tests (18 new, all deterministic direct-tick calls)

Firebox: `placesCoreAndEightPartsForEveryFacing`, `burningCoalStoresExactHeat`,
`secondFuelSlotOnlyLoadsWhenTheBufferIsEmpty`, `heatSourceClampsAtZero`,
`fireboxMenuKeepsOriginalSlots`, `saveAndLoadRestoresBurnState`.

Steel furnace: `placesCoreAndSeventeenPartsForEveryFacing`, `breakingOnePartDropsOneCore`,
`pullsHeatFromFireboxBelow`, `threeLanesSmeltIn40000HeatUnits`, `bonusOutputForOre`,
`bonusOutputForLogs`, `blocksWhenHeatIsLow`, `saveAndLoadRestoresLanes`,
`sidedAutomationFollowsTheOriginalRules`, `beamAndGrateRecipesMatchTheOriginal`,
`anvilConstructionRecipesMatchTheOriginal`, `steelFurnaceMenuKeepsOriginalSlots`.

The heat-sensitive tests place a firebox below the furnace and set both heat values to the same
number before each tick: `tryPullHeat` then sees `diff == 0` and returns without decay, so
`burn = (heat - 33333) / 10` is exact. At 34333 heat the burn is 100 per lane per tick, so three
lanes finish exactly after 400 ticks (40000 TU) and consume 300 HU on the last tick
(34333 -> 34033).

## Omitted original dependencies (not substituted)

- Pollution: no SOOT emission while burning (firebox) or smelting (steel furnace);
  `PollutionHandler` is not ported.
- Firebox smoke fluid ports/tanks (`IFluidStandardSenderMK2`, `TilePortShapes`), the muffler flag
  and fire sound, and the ashpit transfer (`TileEntityAshpit`, `EnumAshType`) are omitted.
- Firebox door animation and client flame particles: the door is baked closed; the burning state
  is a `lit` blockstate that swaps the InnerBurning model in (the original conditional render).
- `IConfigurableMachine` config for the firebox: baseHeat/timeMult/maxHeat/burn module are
  constants with the original defaults; no config file keys.
- Steel furnace client particles (smoke/cloud/lava) and the additive glow quad overlay drawn by
  `RenderFurnaceSteel` are omitted; `wasOn` still exists, is synced, and drives the GUI icon.
- Steel beam: the original is a thin 7/16..9/16 beam with a custom renderer and facing metadata;
  per the task it is a simple full cube with the original texture, without facing metadata.
- Steel grate: the original `BlockGrate` is a 1/8-high plate with 10 placement heights, sneak
  variants, item/XP pushing and a non-full collision box; the port is a full cutout cube with
  the original top/side textures and no metadata variants.
- Custom step sounds (`ModSoundTypes.grate`) are not ported; default stone step sound is used.
- No visual verification of the OBJ baking was possible in the dedicated game-test server; the
  OBJ groups, indices, face counts, MTL texture paths and referenced JSON/textures were checked
  mechanically and all referenced files exist.

## Other notes

- GUI values are synced with `ContainerData`, but the vanilla container-data packet writes every
  value as a short. Heat (100000), process progress (40000) and burn buffers therefore use
  `ShortSync.low/high` plus `ShortSync.join` (two 15-bit words) so the tooltips and bars receive
  the exact numbers instead of a truncated short.
- The original `GUIFirebox` sets `ySize = 168`; the task specifies 176 x 166 and the port uses
  166 (the GUI texture content ends at row 167). Slots and bars are exactly the original values.
- `FireboxEntity` is the concrete firebox only; the shared `TileEntityFireboxBase` heater_oven
  variant is not part of this chain and was not ported.
- Item display transforms for the two machines are cosmetic estimates derived from the original
  item renderer scale; block/game behavior is unaffected.
- Only `AnvilRecipes.java` among pre-existing files was edited (two construction entries plus
  imports). `HbmPort.java`, `MaterialGameTests.java`, existing lang JSONs, tags and atlases are
  unchanged; no commit was made.
