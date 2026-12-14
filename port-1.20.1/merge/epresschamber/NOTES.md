# Electric press and exposure chamber (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.epresschamber`.

Original sources: `com.hbm.blocks.machine.MachineEPress`, `MachineExposureChamber`;
`com.hbm.tileentity.machine.TileEntityMachineEPress`, `TileEntityMachineExposureChamber`;
`com.hbm.inventory.recipes.ExposureChamberRecipes` (and the already-ported `PressRecipes` table);
`com.hbm.inventory.container.ContainerMachineEPress`, `ContainerMachineExposureChamber`;
`com.hbm.inventory.gui.GUIMachineEPress`, `GUIMachineExposureChamber`; the two `ModBlocks`
registrations and the original language entries.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/epresschamber`):

- `EPressChamberShape.java` - the original `{up, down, north, south, west, east}` box set as
  core-relative cells, the facing rotation and the placement check.
- `EPressChamberLayout.java` - the two footprints (3 and 173 cells).
- `EPressBlock.java` / `EPressPartBlock.java` / `EPressPartEntity.java` / `EPressEntity.java` /
  `EPressMenu.java` / `EPressScreen.java`.
- `ExposureChamberBlock.java` / `ExposureChamberPartBlock.java` / `ExposureChamberPartEntity.java` /
  `ExposureChamberEntity.java` / `ExposureChamberMenu.java` / `ExposureChamberScreen.java`.
- `ExposureChamberRecipes.java` - the original four-entry default table reduced to the two entries
  whose items exist.
- `EPressChamberRegistration.java` - four blocks, two items, four block entity types, two menus,
  the creative entries and the `register(IEventBus)` entry point. The class is also a
  `@Mod.EventBusSubscriber` and self-registers from `FMLConstructModEvent`; `HbmPort` is not edited
  and the `registered` guard makes a later explicit call harmless.
- `EPressChamberClient.java` - `MenuScreens` wiring.
- `EPressChamberGameTests.java` - 12 game tests.

New assets:

- `assets/hbm/blockstates/{machine_epress,machine_exposure_chamber}.json` (the press has one variant,
  the chamber has the four `facing` variants) and the two `*_part.json` air blockstates with the
  empty variant key, the same trick the earlier slices use.
- `assets/hbm/models/block/*.json` cube_all models and `models/item/*.json`.
- Textures copied from the original pack: `textures/block/machine_epress.png` (16x16),
  `textures/gui/processing/gui_electric_press.png` and `gui_exposure_chamber.png` (256x256).
  `block_aluminium.png` already existed in the port.
- `data/hbm/loot_tables/blocks/{machine_epress,machine_exposure_chamber}.json` and the two `*_part`
  tables, which drop the core item exactly like `machine_press_part` does, so breaking a shell drops
  the machine once and never twice.
- `data/hbm/tags/blocks/epresschamber_mineable.json` (slice-local pickaxe list: the four blocks) and
  one reference line `#hbm:epresschamber_mineable` appended to
  `data/minecraft/tags/blocks/mineable/pickaxe.json`.

Helper script: `build_epresschamber_lang.py`. Full game-test log: `epresschamber_test_run.log`.

Edited port files (one line, documented): `data/minecraft/tags/blocks/mineable/pickaxe.json`.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Machine and recipe table

| machine | block id | texture | hardness / resistance | power | time | slots |
| --- | --- | --- | --- | --- | --- | --- |
| electric press | `hbm:machine_epress` (+ `machine_epress_part`, 2 shells) | `machine_epress` | 5 / 10 | 50,000 HE, 100 HE per active tick | 200 press units at 56/25 per tick, `delay = 6 - speed` | 0 battery, 1 stamp, 2 input, 3 output, 4 upgrade |
| exposure chamber | `hbm:machine_exposure_chamber` (+ `machine_exposure_chamber_part`, 172 shells) | `block_aluminium` | 5 / 10 | 1,000,000 HE, 10,000 HE per tick | 200 ticks | 0 capsule, 1 reference (internal), 2 empty capsule, 3 ingredient, 4 output, 5 battery, 6-7 upgrades |

| recipe | input | stamp / particle | output | status |
| --- | --- | --- | --- | --- |
| press FLAT | `hbm:powder_quartz` | flat | `minecraft:quartz` | shared `PressRecipes` table |
| press FLAT | `hbm:powder_lapis` | flat | `minecraft:lapis_lazuli` | shared |
| press FLAT | `hbm:powder_diamond` | flat | `minecraft:diamond` | shared |
| press FLAT | `hbm:powder_emerald` | flat | `minecraft:emerald` | shared |
| press PLATE | `#forge:ingots/{copper,steel,lead,aluminum,titanium}` | plate | `hbm:plate_*` | shared (5) |
| press WIRE | `#forge:ingots/{copper,mingrade,steel,lead,aluminum,tungsten,gold}` | wire | `hbm:wire_fine_*` x8 | shared (7) |
| press CIRCUIT | `hbm:billet_silicon` | circuit | `hbm:circuit_silicon` | shared |
| chamber | `hbm:particle_higgs` + `#forge:ingots/u238` | - | `hbm:ingot_schrabidium` | ported |
| chamber | `hbm:particle_sparkticle` + `hbm:ingot_schrabidate` | - | `hbm:ingot_dineutronium` | ported |
| chamber | `hbm:particle_higgs` + `#forge:ingots/uranium` | - | `hbm:ingot_schraranium` | **not ported**: `ingot_schraranium` does not exist (only `crystal_schraranium`) |
| chamber | `hbm:particle_dark` + `#forge:ingots/plutonium` | - | `hbm:ingot_euphemium` | **not ported**: `ingot_euphemium` does not exist (only nugget, plate, powder) |
| chamber | `hbm:particle_sparkticle` + `item_expensive(DEGENERATE_MATTER)` | - | `hbm:ingot_dineutronium` | **not ported**: `item_expensive` does not exist, and the entry is the `enableExpensiveMode` branch which defaults to `false` |

The press table is not re-implemented: the electric press asks the already-ported
`com.hbm.port.machine.press.PressRecipes`, exactly like the original where both machines share
`PressRecipes.getOutput`. The exposure chamber table lives in this slice.

## Exact values transferred

### Electric press (`TileEntityMachineEPress`)

- `maxPower = 50,000`, `maxPress = 200`; every active tick subtracts 100 HE.
- `speed = 1 + upgradeManager.getLevel(SPEED)` from slot 4, capped at level 3
  (`getValidUpgrades` returns `SPEED -> 3`).
- Stroke speed `45 * (1 + speed / 4.0)` pressing and `20 * (1 + speed / 4.0)` retracting, cast to
  `int` exactly like the original compound assignment (level 0: 56 up, 25 down).
- `delay = 5 - speed + 1` after a completed stroke and after a finished retraction.
- Completion: output copied or merged into slot 3, one input consumed, one point of stamp damage,
  the stamp removed at max damage, `isRetracting = true`, `markDirty()`.
- `canProcess`: power >= 100, stamp and input present, recipe output present, output slot empty or
  same item/damage and enough room.
- `isItemValidForSlot`: a stamp only in slot 1, everything else only in slot 2.
  `getAccessibleSlotsFromSide = {1, 2, 3}`, extraction only from slot 3.
- NBT keys `press`, `power`, `ret`; the original reads the long `power` with `getInteger`, which the
  port keeps verbatim (lossless below the 50,000 buffer).
- GUI: 176 x 186, battery (152, 54), stamp (19, 15), input (19, 51), output (79, 33), upgrade
  (111, 32), player rows y 104/122/140, hotbar y 162; energy bar 16 x 34 at (152, 18); press head
  sprite at (18, 33) from texture (192, 0), height `renderPress * 16 / 200`.

### Exposure chamber (`TileEntityMachineExposureChamber`)

- `maxPower = 1,000,000`; `processTimeBase = 200`; `consumptionBase = 10,000`;
  `maxParticles = 8`; `super(8)`.
- Upgrades from slots 6 and 7, each type capped at 3 (`SPEED`, `POWER`, `OVERDRIVE`):
  `processTime = 200 - 50 * speed`, then `* (power/2 + 1)`, then `/ (overdrive + 1)`;
  `consumption = 10000 * (speed/2 + 1) / (power + 1) * (overdrive*2 + 1)`.
- Capsule loading: only when no reference particle is stored, slot 0 and slot 3 are filled and
  `savedParticles <= 0`; the recipe decides the pairing, the capsule's container item goes to slot 2
  (or increments it), the capsule is consumed, the reference is kept and `savedParticles = 8`.
- Processing: reference present, particles > 0, `power >= consumption`, recipe valid and the output
  slot accepting; `progress++`, `power -= consumption`, `isOn = true`; at `progress >= processTime`
  the progress resets, one particle and one ingredient are consumed and the output is placed.
- `isItemValidForSlot`: the original cross check - an occupied slot always accepts, an empty slot
  accepts what the loaded particle/ingredient implies, and with both empty any item that appears in
  one of the ported recipes. `getAccessibleSlotsFromSide = {0, 2, 3, 4}`, extraction from 2 and 4.
- NBT keys `progress`, `power`, `savedParticles`, plus `particle` for the reference capsule.
- GUI: 176 x 186, capsule (8, 18), empty capsule (8, 54), ingredient (80, 36), output (116, 36),
  battery (152, 54), upgrades (44, 54) and (62, 54), player rows y 104/122/140, hotbar y 162;
  progress bar 42 x 10 at (36, 39) from (192, 0); particle gauge 9 x 26 at (26, 26); energy bar
  16 x 34 at (152, 18); "consumption covered" lamp at (156, 4).

### Footprints

- Electric press: `{2, 0, 0, 0, 0, 0}`, offset 0 - the clicked cell is the core, two shells above
  (3 cells).
- Exposure chamber: `{4, 0, 2, 2, 2, 2}` at the core plus the five original `fillSpace` boxes, offset
  2. The union is 173 cells (172 shells) and spans 5 x 5 x 11, the same box as
  `exposure_chamber.obj` (x -2.5..2.5, y 0..5, z -8.5..2.5) and the original
  `getRenderBoundingBox` (x - 8 .. x + 9). The six fill boxes are listed on
  `EPressChamberLayout`, after the axis exchange that the original `MultiblockHandlerXR.rotate`
  performs.

## Deviations

1. **No TESR.** `RenderEPress` (the moving press head), `RenderExposureChamber` (the chamber model,
   the rotating magnets and the beam) and the item renderers are not ported. The cores render their
   original block textures as cubes; the shells are invisible, as in the original.
2. **No sounds.** `hbm:block.pressOperate` is not registered in the port, so the press is silent.
3. **No particles.** The chamber's blue particle stream, the press' smoke and the `savedParticles`
   particles are visual only and omitted; the counter itself is kept and shown.
4. **Sync.** The original `networkPackNT(50)` becomes a block update sent when the synced values
   change (at most once per 20 ticks), the pattern the burner press already uses. The client-only
   press interpolation (`renderPress`/`turnProgress`) is kept.
5. **Reference capsule.** The original stores the consumed particle as a zero-sized stack in
   internal slot 1 and tests `slots[1] != null`. 1.20 treats a zero-sized stack as empty everywhere
   (and `ContainerHelper` would not save it), so the reference lives in the `particleType` field, is
   persisted as the `particle` tag and is not part of the inventory. Behaviour is identical: the
   machine will not load a second capsule until the stored particles run out.
6. **Assembly recipes are not added.** The original obtains both blocks from the assembly machine
   (`AssemblyMachineRecipes` `ass.epress` and `ass.exposurechamber`); the port has no assembly-recipe
   table for these blocks, so both machines are creative-only. No crafting-table recipe exists in
   the original either.
7. **`onScrew` is not ported.** The electric press can be un-multiblocked with a hand drill in the
   original; the port has no hand drill, so breaking any cell removes the whole structure.
8. **Exposure chamber "radiation".** The original tile entity never calls `RadiationUtil`: the
   chamber is not a radiation source, only its particle capsules are radioactive items. The port
   keeps that, and `exposureChamberNeedsPowerAndEmitsNoRadiation` asserts that neither chunk nor
   entity radiation changes while it runs.
9. **Recipe drops.** Two of the four original exposure chamber recipes are dropped because their
   output items are not in the port (see the table above); they are not replaced by anything.
10. **Lang key naming.** The original keys are `container.epress` and `container.exposureChamber`;
    the fragments use the port's newer `container.hbm.*` convention with the original values. The
    block keys are the port's `block.hbm.machine_epress` / `block.hbm.machine_exposure_chamber`,
    fed from `tile.machine_epress.name` / `tile.machine_exposure_chamber.name`.
11. **Placement facing.** The exposure chamber keeps a `facing` block state (four horizontal
    variants, same model) because the original derives the core position from the player's
    rotation. The two shell axes are exchanged relative to the 1.7.10 tables for the same reason
    that `MultiblockHandlerXR.fillSpace` rotates them; the resulting cell set is the original one.

## Language fragments

`merge/epresschamber/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua, zh_cn`, four keys each, read from the original `.lang` files with `build_epresschamber_lang.py`
(UTF-8, `ensure_ascii=False`). The same files are written to `port-1.20.1/merge/epresschamber/` and
to the worktree-root `merge/epresschamber/`, together with `NOTES.md` and `TEST_OUTPUT.txt`, the way
the earlier slices keep both copies. Keys missing in a locale fall back to the en_US value: `fr_FR`
has none of the four, and `pl_PL` translates only `container.epress` (its
`tile.machine_epress.name` is the literal English string in the original file, which is kept as the
original value).

## Game tests (12)

`epressChamberRegistrations` (ids, hardness 5, resistance 10, block items, block entities, menus,
3 / 173 cell counts), `epressPlacementAndBreakDropsOnce`, `epressMenuLayoutAndSlotRules`,
`epressExactRecipeAndPowerDraw` (56 press and 49,900 HE after the first tick, plate after four
ticks, 49,600 HE, press 224, retracting), `epressNeedsPowerAndUpgradeSpeed` (nothing without power,
90 press per stroke and a finished plate in three strokes at speed 3, stamp wear),
`epressSavesAndLoadsState`, `exposureChamberHullAndBreak` (173 cells, every shell resolves its core,
breaking one shell removes the hull and drops the machine once with its contents),
`exposureChamberBaseRecipeAndTimer` (progress 1 / 990,000 HE / 8 particles / 200 ticks / 10,000 HE,
empty capsule in slot 2, one schrabidium after 200 ticks and 7 particles left),
`exposureChamberSpeedUpgrade` (speed 3 gives 50 ticks / 20,000 HE and the recipe consumes exactly
the 1,000,000 HE buffer), `exposureChamberNeedsPowerAndEmitsNoRadiation`,
`exposureChamberSavesAndLoadsState`, `exposureChamberMenuLayoutAndSlotRules`.
