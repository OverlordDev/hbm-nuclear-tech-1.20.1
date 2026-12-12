# Ore-processing slice: crystallizer and large electric arc furnace

Package: `com.hbm.port.machine.oreproc` (all new code, no edits to `HbmPort.java`,
`MaterialGameTests.java` or the 1.7.10 sources).

## Files

Java (21):

- `OreProcRegistration`, `OreProcBootstrap`, `OreProcClient`
- Crystallizer: `CrystallizerBlock`, `CrystallizerPartBlock`, `CrystallizerEntity`,
  `CrystallizerMenu`, `CrystallizerScreen`, `CrystallizerLayout`, `CrystallizerRecipe`,
  `CrystallizerRecipes`
- Arc furnace: `ArcFurnaceBlock`, `ArcFurnacePartBlock`, `ArcFurnaceEntity`, `ArcFurnaceMenu`,
  `ArcFurnaceScreen`, `ArcFurnaceLayout`, `ArcFurnaceRecipe`, `ArcFurnaceRecipes`,
  `ArcElectrodeItem`
- Tests: `OreProcGameTests`

Assets:

- Blockstates: `machine_crystallizer`, `machine_crystallizer_part`, `machine_arc_furnace`,
  `machine_arc_furnace_part`
- Block models: `hbm:models/machines/acidizer.obj` (crystallizer, from the original
  `acidizer.obj`) and `hbm:models/machines/arc_furnace.obj`, each with a generated `.mtl`
- Textures: `textures/models/machines/acidizer.png`, `textures/models/machines/arc_furnace.png`,
  `textures/block/machine_crystallizer.png`, `textures/gui/processing/gui_crystallizer_alt.png`,
  `textures/gui/processing/gui_arc_furnace.png`, the eight electrode sprites
- Item models: the two machine items and the damage-predicate electrode models

Data:

- `data/hbm/recipes/crystallizer/*.json` (3)
- `data/hbm/recipes/arc_furnace/*.json` (10)
- `data/hbm/loot_tables/blocks/machine_crystallizer.json`, `machine_arc_furnace.json`
- `data/hbm/tags/blocks/oreproc_mineable.json` (slice-local pickaxe tag; see merge notes)
- `data/hbm/structures/oreproc_layout.nbt` (17 x 12 x 17 air, used by the game tests)

Merge artefacts: `merge/oreproc/lang_*.json` (10 locales), `TEST_OUTPUT.txt`, this file.

## Machine values (transferred exactly)

Crystallizer, `TileEntityMachineCrystallizer`:

| Value | Original | Port |
|---|---|---|
| dimensions / offset | `{5,0,1,1,1,1}` / 1 | same, 3 x 6 x 3 = 54 cells |
| ports | 8 entries on 4 core-level corners | same cells, no proxy tile |
| slots | 8 (input, battery, output, fluid in, fluid out, two upgrades, fluid id) | same |
| energy buffer | 1,000,000 HE | `MAX_POWER` |
| base demand | 1,000 HE/tick | `DEMAND` |
| speed surcharge | +1,000 HE/tick per level | `demand + speed * demand` |
| effect surcharge | +2,000 HE/tick per level | `+ effect * demand * 2` |
| duration | recipe value, default 600 | `ceil(base * max(1 - 0.25 * speed, 0.25))` |
| process trigger | `progress++` then `progress > duration` | same (101 ticks for a 100-tick recipe) |
| free-output chance | `min(effect * productivity, 0.99)` | same |
| overdrive cycles | `min(1 + 2 * overdrive, 7)` | same |
| upgrade cap | 3 / 3 / 3 (speed/effect/overdrive) | same |
| tank | 8,000 mB PEROXIDE | same |
| NBT | `power`, `tank*`, inventory; progress not saved | same (progress deliberately not persisted) |

Arc furnace, `TileEntityMachineArcFurnaceLarge`:

| Value | Original | Port |
|---|---|---|
| dimensions / offset | `{4,0,2,2,2,2}` + `{4,0,3,-2,1,1}` / 2 | 5 x 5 x 5 body + 15-cell rear annex = 140 cells |
| ports | 6 core-level perimeter cells | same cells, no proxy tile |
| slots | 30 (3 electrodes, battery, upgrade, 20 input, 5 queue) | same |
| energy buffer | 2,500,000 HE | `MAX_POWER` |
| consumption | `1,000 * 5^speed` HE/tick | same |
| duration | `400 / (2 * speed + 1)` ticks | same |
| cooldown | `120 / (speed * 0.5 + 1)` ticks | same |
| lid speed | `1 / (60 / (speed * 0.5 + 1))` per tick | same |
| max input | 1 / 4 / 8 / 16 by speed level | same |
| electrode durability | graphite 10, lanthanium 100, desh 500, saturnite 1500 | same, `durability` NBT |
| molten capacity | `MaterialShapes.BLOCK.q(128)` = 82,944 | `MAX_LIQUID` |
| automatic pour | 2.875 blocks forward, 6 down, one ingot (72) per material per tick | same through `FoundryUtil.pourFullStack` |
| NBT | `power`, `liquidMode`, `progress`, `lid`, `delay`, `count`, `m<i>`, `a<i>` | same keys |

## Recipes

### Crystallizer (3 ported / 58 groups skipped)

| Original input | Output | Time | Acid | Productivity | Status |
|---|---|---|---|---|---|
| `REDSTONE.block()` (`minecraft:redstone_block`) | `ingot_mercury` x1 | 600 | PEROXIDE 500 | 0.25 | ported |
| `CINNABAR.crystal()` (`hbm:cinnebar`; original `crystalCinnabar`) | `ingot_mercury` x3 | 600 | PEROXIDE 500 | 0.25 | ported |
| `minecraft:rotten_flesh` | `minecraft:leather` x1 | 100 | PEROXIDE 500 | 0.25 | ported |

Every other original entry is skipped because its item or fluid does not exist in the port. No
substitute item and no substitute fluid was invented:

- All 21 `crystal_*` ore recipes (coal, iron, gold, redstone, lapis, diamond, uranium, thorium,
  plutonium, titanium, sulfur, niter, copper, tungsten, aluminium, fluorite, beryllium, lead,
  schrabidium, lithium, cobalt): `crystal_*` items missing, and the sulfur ones also need
  `SULFURIC_ACID`.
- `powder_calcium -> powder_cement` + REDMUD; malachite -> copper scraps + SULFURIC_ACID;
  oreRareEarth / oreCinnabar / ore_nether_fire / ore_tikite / gravel_diamond -> crystal items;
  SRN.ingot -> crystal_schraranium; sand -> fiberglass; silicon ingot -> quartz + OXYGEN;
  borax dust; coal block -> graphite; cobblestone -> reinforced stone; gravel obsidian;
  coal infernal; gneiss; dye/bone -> slime balls + SULFURIC_ACID; plant/scrap oil; fullerene;
  diamond/emerald/lapis dust; semtex/desh/meteorite powders; rubber recipes; sawdust; rebar;
  meteorite swords; osmiridium; plastic scrap; bedrock-ore chain; dye mixes; oil tar wax;
  colloid clay; dynamite; certus/white-phosphorus/cinnabar-dust compat; moon turf.
- Full reasons are the missing `crystal_*`, `powder_*`, `ingot_*`, `scrap_*`, bedrock-ore and
  circuit-star items, plus missing fluids such as `SULFURIC_ACID`, `REDMUD`, `SOLVENT`,
  `RADIOSOLVENT`, `XYLENE`, `FISHOIL`, `SOURGAS`, `NITROGLYCERIN`, `CONCRETE`, `SCHRABIDIC`,
  `CHLORINE`, `IONGEL`, `ESTRADIOL`, `COLLOID`, `WOODOIL` and the missing silicon ingot input of
  the quartz recipe (OXYGEN itself does exist).

### Arc furnace

The original explicit solid/liquid list cannot be expressed: `nugget_silicon`,
`ingot_titanium` (item), quartz glass, `powder_boron_tiny` and the entire bedrock-ore chain are
missing, and the ilmenite input is missing too. The original `registerFurnaceSmeltables()` pass
*is* expressible, so its 1.7.10 input/output set is ported as ten solid recipes (all exact vanilla
furnace values of the 1.7.10 era):

| Input | Solid output | Status |
|---|---|---|
| `minecraft:iron_ore` | `minecraft:iron_ingot` | ported |
| `minecraft:gold_ore` | `minecraft:gold_ingot` | ported |
| `minecraft:diamond_ore` | `minecraft:diamond` | ported |
| `minecraft:redstone_ore` | `minecraft:redstone` | ported |
| `minecraft:lapis_ore` | `minecraft:lapis_lazuli` | ported |
| `minecraft:emerald_ore` | `minecraft:emerald` | ported |
| `minecraft:coal_ore` | `minecraft:coal` | ported |
| `minecraft:nether_quartz_ore` | `minecraft:quartz` | ported |
| `minecraft:clay_ball` | `minecraft:brick` | ported |
| `minecraft:netherrack` | `minecraft:nether_brick` | ported |

Deepslate variants, copper ore and other 1.20-only furnace entries were deliberately not added:
they did not exist in the 1.7.10 table.

Liquid mode uses the foundry material table. The original autogen registered one liquid entry per
material and ore-dictionary shape; the port resolves the same data from
`MoltenMaterials` + `forge:<shape>/<material>` tags (`ArcFurnaceRecipes.findLiquid`), restricted to
materials that actually exist. `scraps` are re-melted through `ItemScraps.getMats`, as in the
original `getOutput` special case. Nothing is invented: a material that is not in
`MoltenMaterials` produces no liquid recipe.

## Deviations (documented, not hidden)

1. No `IBatteryItem` in the port: the battery slots exist but accept nothing, like the other
   ported machines.
2. No `TileEntityProxyCombo`: the eight crystallizer port entries and the six arc furnace entries
   are plain shell cells; the core block entity exposes the UNINOS energy receiver and the
   crystallizer tank.
2a. The invisible shells are registered as `machine_crystallizer_part` and
   `machine_arc_furnace_part`, the port's `<machine>_part` convention for 1.7.10 dummy blocks
   that shared the core block id through metadata. They have no item and no loot table.
2b. The arc furnace has no separate "heat" stat in 1.7.10; its process state is the three
   electrode slots, the lid and the molten bath, all ported.
3. Audio loops, particles, the TESR lid/spinner animation, pollution and the ladder flag are not
   ported. The blocks render through the original OBJ geometry.
4. The arc furnace liquid bath uses `MoltenStack`/`MoltenMaterial` (foundry) instead of the
   unported `Mats`/`MaterialShapes` singleton table. Quantities are the original quanta
   (ingot = 72, block = 648, 128 blocks = 82,944).
5. The arc furnace has no output slot in 1.7.10; its "output full" rule is the non-empty molten
   bath that stops processing (`liquids.isEmpty()`). This is covered by
   `arcFurnaceStopsWithoutPowerOrWithBath` and `arcFurnaceLiquidModeAndCapacity`. The crystallizer
   has the requested full-output test.
6. The arc furnace upgrade slot accepts any `MachineUpgradeItem` (the original GUI slot was a
   plain `Slot`); only SPEED affects the machine, as in the original.
7. The shovel action checks `minecraft:shovels` (the 1.20.1 equivalent of the original
   `ItemTool` "shovel" tool class).
8. The crystallizer `loadTank(3,4)` is ported as `FluidContainerSlots.drainInto`; the original did
   not call `unloadTank`, so neither does the port.
9. The crystallizer saves power/tank/inventory but not progress, matching the original NBT; the
   arc furnace saves progress/lid/delay/liquids, also matching the original.
10. The unused `distributeInput`, `collectRequested` and `getAvailableItemFromSlot` helpers are
    not ported; no caller exists in the port.
11. Neither machine has a crafting-table recipe in 1.7.10; both were assembly-machine recipes.
    Their assembly ingredients are not complete in the port (`ingot_desh`, plastic ingot,
    transformer), so both are creative-only and no substitute crafting recipe was invented.
12. The pickaxe entries are in the slice-local `hbm:oreproc_mineable` tag, not in the existing
    `minecraft:mineable/pickaxe` file. The merge must append the four block ids there.
13. The lang keys are only in `merge/oreproc/lang_*.json`; the existing `assets/hbm/lang/*.json`
    files were not edited.

## Merge notes

1. Call `OreProcRegistration.register(modBus)` from `HbmPort` (or keep `OreProcBootstrap`). The
   guard makes a double call harmless.
2. Merge `merge/oreproc/lang_*.json` into the ten existing lang files.
3. Append the four ids of `data/hbm/tags/blocks/oreproc_mineable.json` to
   `data/minecraft/tags/blocks/mineable/pickaxe.json`.
4. Copy the recipe/loot/tag/model/texture files as-is; the recipe ids are
   `hbm:crystallizer/<name>` and `hbm:arc_furnace/<name>`.
5. `OreProcClient` registers both screens and the `hbm:electrode` item predicate.

## Tests

`OreProcGameTests` adds 15 game tests (761 existing + 15 = 776):

1. `blocksKeepOriginalPropertiesAndRegistration`
2. `crystallizerBuildsOriginalMultiblock`
3. `arcFurnaceBuildsOriginalMultiblock`
4. `crystallizerRecipeCoverageIsExact`
5. `crystallizerRecipeAndOperationAreExact`
6. `crystallizerStopsWithoutPowerAndWithFullOutput`
7. `crystallizerNbtRoundTrips`
8. `crystallizerMenuAndSidedRules`
9. `arcFurnaceRecipeAndOperationAreExact`
10. `arcFurnaceStopsWithoutPowerOrWithBath`
11. `arcFurnaceLiquidModeAndCapacity`
12. `arcFurnacePoursIntoFoundryAndShovelDrains`
13. `arcFurnaceElectrodeWearIsExact`
14. `arcFurnaceNbtRoundTrips`
15. `arcFurnaceUpgradeAndInputRulesAreExact`

Command (from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (also in `TEST_OUTPUT.txt`):

```
========= 776 GAME TESTS COMPLETE ======================
All 776 required tests passed :)
BUILD SUCCESSFUL in 1m 57s
```
