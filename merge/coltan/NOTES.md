# Coltan / niobium / tantalum slice

Ported from `com.hbm` (1.7.10) into `com.hbm.port.material.coltan`. No original source was edited
and `HbmPort.java` was not touched.

## Content

### Items (`ColtanRegistration`)

| registry name | original declaration | texture |
|---|---|---|
| `fragment_coltan` | `Item`, `partsTab`, `fragment_coltan` | `hbm:item/fragment_coltan` |
| `powder_coltan` | `Item`, `partsTab`, `powder_coltan` | `hbm:item/powder_coltan` |
| `powder_coltan_ore` | `Item`, `partsTab`, `powder_coltan_ore` | `hbm:item/powder_coltan_ore` |
| `gem_tantalium` | `ItemCustomLore`, `partsTab`, `gem_tantalium` | `hbm:item/gem_tantalium` |
| `dust` | `ItemCustomLore`, `partsTab`, `dust` | `hbm:item/dust` |

All five are plain `Item`s with the default stack size 64, which is the original `Item` /
`ItemCustomLore` default. `ItemCustomLore` behaviour (the `desc`/`desc.P11` lore lines) is not
ported because the port has no lore item base for this slice; the `item.hbm.*.desc` keys are
therefore not emitted. Names are in `merge/coltan/lang_*.json`.

### Blocks (`ColtanRegistration`)

* `ore_coltan` - `BlockOre(Material.rock)`, hardness 15, resistance 10, stone sound, correct tool
  required. Loot: silk touch drops `ore_coltan`, otherwise exactly one `fragment_coltan` with the
  vanilla ore-drops fortune formula (`quantityDropped` returns 1 and
  `quantityDroppedWithBonus` applies fortune in the original).
* `block_coltan` - `BlockBeaconable(Material.iron)`, hardness 5, resistance 50, metal sound,
  correct tool required. `BlockBeaconable.isBeaconBase` becomes the
  `minecraft:beacon_base_blocks` tag entry.
* Both have blockstate, cube-all block model, block item model, loot table and the
  `minecraft:mineable/pickaxe` tag entry.

### Tags

* `minecraft:mineable/pickaxe`: `ore_coltan`, `block_coltan`.
* `minecraft:beacon_base_blocks`: `block_coltan`.
* `forge:ores/coltan` -> `ore_coltan` (COLTAN.ore).
* `forge:ingots/coltan` -> `fragment_coltan` (COLTAN.ingot).
* `forge:dusts/coltan` -> `powder_coltan_ore` (COLTAN.dust).
* `forge:storage_blocks/coltan` -> `block_coltan` (COLTAN.block).
* `forge:gems/tantalum` -> `gem_tantalium` (TA.gem; the tag did not exist before because the item
  did not).
* `powder_coltan` is not in an ore dictionary entry in the original, so it has no tag.
* `powder_coltan_ore` keeps the original asbestos hazard registration out of scope; hazards are
  not part of this slice.

### Worldgen

`HbmWorldGen` overworld branch:

```java
DungeonToolbox.generateOre(world, rand, i, j, GeneralConfig.coltanRate, 4, 15, 40, ModBlocks.ore_coltan);
```

`DungeonToolbox.generateOre` is `(veinCount, amount, minHeight, variance)`, so the exact values are
**count 2, vein size 4, Y 15..54** (`15 + rand(40) - 1`). `GeneralConfig.coltanRate` defaults to 2
and `enable528ColtanSpawn` defaults to `false`. The port reproduces the random-spawn branch with
those values as `hbm:ore_coltan` (`minecraft:ore`, size 4, stone target; `minecraft:count` 2,
`in_square`, uniform 15..54) and adds it to the overworld biome modifier.

Deviation: the original default source is the *deposit* branch (`enable528ColtanDeposit = true`):
a seeded gaussian centre at roughly `seed + 5` with sigma 1500, radius 750, ten attempts per chunk
at Y 15..39 with vein size 4. Vanilla placed features cannot express a world-seed-derived gaussian
centre, so the deposit is not reproduced; the random-spawn branch, which is fully expressible and
uses the `coltanRate` count named in the task, is the one ported. In the original this branch is
off by default, so the port's coltan is more common than default 1.7.10. The deposit stays absent
and is documented here instead of being replaced by a different mechanic.

### Crafting

`MineralRecipes.add1To9Pair(ModBlocks.block_coltan, ModItems.fragment_coltan)`:

* `hbm:block_coltan`: 3x3 `fragment_coltan` -> 1 `block_coltan`.
* `hbm:fragment_coltan_from_block_coltan`: 1 `block_coltan` -> 9 `fragment_coltan`.

No crusher, centrifuge, shredder, press, assembly or anvil recipe for any coltan item exists in
the original (searched `MineralRecipes`, `CentrifugeRecipes`, `ShredderRecipes`, `CrystallizerRecipes`,
`PressRecipes`, `AssemblyMachineRecipes`, `AnvilRecipes`, `BlastFurnaceRecipes`), so none were
invented. `gem_tantalium` has no gem -> ingot/nugget conversion in 1.7.10 either: it is only the
chemical-plant output plus the `TA.gem` ore dictionary entry. Tantalum ingot/nugget/block conversion
is already in the port (`ExtraMaterialsRegistration` + existing `block_tantalium` recipes).

### Chemical plant

Recipes are datapack JSON under `data/hbm/recipes/chemical_plant/` and are loaded by the existing
`hbm:chemical_plant` serializer. Values are the original `GenericRecipe` ones:

| name | duration | power | item in | fluid in | item out | fluid out |
|---|---|---|---|---|---|---|
| `chem.coltancleaning` | 60 | 100 | 2 `forge:dusts/coltan`, 1 `forge:dusts/coal` | 250 PEROXIDE, 500 HYDROGEN | `powder_coltan`, `powder_niobium`, `dust` | 500 WATER |
| `chem.coltanpain` | 120 | 100 | 1 `powder_coltan`, 1 `forge:dusts/fluorite` | 1000 GAS, 500 OXYGEN | - | 1000 PAIN |
| `chem.coltancrystal` | 80 | 100 | - | 1000 PAIN, 500 PEROXIDE | `gem_tantalium`, 3 `dust` | 250 WATER |

`COLTAN.dust()` is `powder_coltan_ore` and `F.dust()` is the `fluorite` item, exactly as in the
original ore dictionary; the port tags above reproduce both.

Skipped: `chem.peroxide` (1000 WATER -> 1000 PEROXIDE, 50 ticks / 100 HE/t) is still on
`ChemicalPlantRecipes.SKIPPED_NAMES` because this slice only asked for the three coltan recipes.
Consequence: PEROXIDE exists as a fluid but has no survival production route yet; the coltan
chemical-plant chain can only be fed by external PEROXIDE. It is trivially portable
(`GenericRecipe` with only WATER/PEROXIDE) whenever the peroxide slice is taken up; it was not
invented here to keep the recipe set exactly the three requested entries.

### Fluids

`com.hbm.port.api.fluid.HbmFluids` (the typed UNINOS layer, ids appended after CRACKOIL so older
ids stay stable):

* `PEROXIDE` id 24, colour `0xfff7aa`, room temperature, `EnumSymbol.OXIDIZER` (not acid),
  `FT_Corrosive(40)`, `FT_Liquid`.
* `PAIN` id 25, colour `0x938541`, temperature 300, `EnumSymbol.ACID`, `FT_Corrosive(30)`,
  `FT_Poison(true, 2)`, `FT_Liquid`, `FT_Viscous`.

As with the other ported fluids, these exist only in the internal `HbmFluid` layer; no Forge
`FluidType`/`Fluid`, bucket, block or container texture was added. The port's container code picks
them up automatically for the creative-tab identifiers.

## Registration

`ColtanRegistration` exposes `register(IEventBus)` and registers `ITEMS`, `BLOCKS` and the
creative-tab listener. Because the task forbids editing `HbmPort.java`, the class is annotated
`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = MOD)` and calls `register(...)` from
`FMLConstructModEvent`, which fires before the registry events. The method is idempotent, so a
future explicit call from `HbmPort` would be harmless and the self-subscription can then be
removed.

## Tests

`ColtanGameTests` (8 tests) covers: item/block properties and keys, ore drops and tags, the
block/fragment recipes, exact worldgen placement/size/count/height, exact chemical-plant inputs,
outputs, duration and power, in-machine completion of all three recipes, PEROXIDE/PAIN traits, and
the absence of `chem.peroxide` plus removal of the coltan names from the skip list.

Existing `ChemicalPlantGameTests` was updated for the new content: loaded recipes 2 -> 5,
`SKIPPED_NAMES` 80 -> 77, `available(...).size()` 2 -> 5, PEROXIDE removed from the
"unported fluid" probe list, and `chem.coltancleaning` removed from the "skipped id must be absent"
check. `MaterialGameTests.java`, all lang JSONs and all original sources were left untouched.

Final command, from `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 506 required tests passed :)` (498 existing + 8 new), `BUILD SUCCESSFUL`.
The tail is in `TEST_OUTPUT.txt`.

## Files

Java:

* `port-1.20.1/src/main/java/com/hbm/port/material/coltan/ColtanRegistration.java`
* `port-1.20.1/src/main/java/com/hbm/port/material/coltan/ColtanGameTests.java`
* edited `port-1.20.1/src/main/java/com/hbm/port/api/fluid/HbmFluids.java` (PEROXIDE/PAIN)
* edited `port-1.20.1/src/main/java/com/hbm/port/machine/chemical/ChemicalPlantRecipes.java`
  (three coltan names removed from `SKIPPED_NAMES`)
* edited `port-1.20.1/src/main/java/com/hbm/port/machine/chemical/ChemicalPlantGameTests.java`
  (counts and skip-list expectations)

Resources:

* `assets/hbm/blockstates/{ore_coltan,block_coltan}.json`
* `assets/hbm/models/block/{ore_coltan,block_coltan}.json`
* `assets/hbm/models/item/{ore_coltan,block_coltan,fragment_coltan,powder_coltan,powder_coltan_ore,gem_tantalium,dust}.json`
* `assets/hbm/textures/block/{ore_coltan,block_coltan}.png` (copied from the original pack)
* `assets/hbm/textures/item/{fragment_coltan,powder_coltan,powder_coltan_ore,gem_tantalium,dust}.png`
* `data/hbm/loot_tables/blocks/{ore_coltan,block_coltan}.json`
* `data/hbm/recipes/{block_coltan,fragment_coltan_from_block_coltan}.json`
* `data/hbm/recipes/chemical_plant/{chem_coltancleaning,chem_coltanpain,chem_coltancrystal}.json`
* `data/hbm/worldgen/configured_feature/ore_coltan.json`
* `data/hbm/worldgen/placed_feature/ore_coltan.json`
* edited `data/hbm/forge/biome_modifier/overworld_ores.json`
* `data/forge/tags/items/{ores/coltan,ingots/coltan,dusts/coltan,storage_blocks/coltan,gems/tantalum}.json`
* edited `data/minecraft/tags/blocks/mineable/pickaxe.json`
* edited `data/minecraft/tags/blocks/beacon_base_blocks.json`

Merge output:

* `merge/coltan/lang_{en_us,de_de,fr_fr,it_it,ja_jp,pl_pl,pt_br,ru_ru,uk_ua,zh_cn}.json`
* `merge/coltan/TEST_OUTPUT.txt`
* `merge/coltan/NOTES.md`
