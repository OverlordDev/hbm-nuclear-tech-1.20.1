# Zirconium material set (zirc)

Source: `src/main/java/com/hbm/items/ModItems.java` (147, 189, 249, 478 declarations;
2144, 2222, 2256, 2449 registrations), `src/main/java/com/hbm/blocks/ModBlocks.java`
(221 declaration, 1407 `block_zirconium`, 2543 registration),
`src/main/java/com/hbm/crafting/MineralRecipes.java` (66 `addMineralSet`, 151 `addBillet`),
`src/main/java/com/hbm/inventory/OreDictManager.java` (472, `ZR` entry),
`src/main/resources/assets/hbm/lang/*.lang`.
Target: `port-1.20.1`, package `com.hbm.port.material.zirc`.

## Items (4)

| item | original class | texture | stack |
| --- | --- | --- | --- |
| `ingot_zirconium` | `Item` | `item/ingot_zirconium` | 64 |
| `nugget_zirconium` | `ItemCustomLore` | `item/nugget_zirconium` | 64 |
| `billet_zirconium` | `Item` | `item/billet_zirconium` | 64 |
| `powder_zirconium` | `Item` | `item/powder_zirconium` | 64 |

`nugget_zirconium` is the only one registered as `ItemCustomLore` in 1.7.10, and that class only
adds `desc`/`desc.P11` lore lines; the original lang has no `item.nugget_zirconium.desc*` key, so
the port uses a plain `Item`. Item models are `minecraft:item/generated` over the copied textures,
matching `ExtraMaterialsRegistration`.

## Block

`block_zirconium = new BlockBeaconable(Material.iron).setStepSound(Block.soundTypeMetal)
.setHardness(5.0F).setResistance(30.0F)` (ModBlocks:1407). `BlockBeaconable` only overrides
`isBeaconBase` to `true`, so the port uses:

* `BlockBehaviour.Properties.of().strength(5.0F, 30.0F).sound(SoundType.METAL)
  .requiresCorrectToolForDrops()`
* `hbm:block_zirconium` in `minecraft:mineable/pickaxe` and `minecraft:beacon_base_blocks`
  (appended to the existing files after `hbm:block_bismuth`, next to the other metal blocks)
* blockstate `hbm:block/block_zirconium`, block model `minecraft:block/cube_all` over
  `hbm:block/block_zirconium`, item model parented to the block model, and a standard
  `survives_explosion` loot table

Resistance is 30, not 50: zirconium is one of the few metal blocks in the original that is not
`50.0F`.

## Recipes (8)

`addMineralSet(nugget_zirconium, ingot_zirconium, block_zirconium)` (MineralRecipes:66) expands to
ingot↔9 nuggets and block↔9 ingots; `addBillet(billet_zirconium, ingot_zirconium,
nugget_zirconium, ZR.nugget())` (MineralRecipes:151) expands to the 6-nugget billet pair and the
3-billet/2-ingot pair.

| recipe id | type | layout | result |
| --- | --- | --- | --- |
| `block_zirconium` | shaped | `###/###/###` ingot | 1 block |
| `ingot_zirconium_from_block_zirconium` | shaped | `#` block | 9 ingots |
| `ingot_zirconium_from_nuggets` | shaped | `###/###/###` nugget | 1 ingot |
| `nugget_zirconium_from_ingot` | shaped | `#` ingot | 9 nuggets |
| `billet_zirconium_from_nuggets` | shaped | `###/###` nugget | 1 billet |
| `nugget_zirconium_from_billet` | shapeless | billet | 6 nuggets |
| `billet_zirconium_from_ingots` | shaped | `##` ingot | 3 billets |
| `ingot_zirconium_from_billets` | shapeless | billet x3 | 2 ingots |

The original also adds the same `###/###` billet recipe keyed on the `nuggetZirconium` ore
dictionary name. `ZR.nugget()` resolves to exactly `nugget_zirconium` in the port, so the two
recipes are the same input set and only the item-keyed one is written (same choice as uranium,
bismuth and cobalt; beryllium happens to use the tag key instead).

## Tags

| file | value |
| --- | --- |
| `data/forge/tags/items/ingots/zirconium.json` | `hbm:ingot_zirconium` |
| `data/forge/tags/items/nuggets/zirconium.json` | `hbm:nugget_zirconium` |
| `data/forge/tags/items/dusts/zirconium.json` | `hbm:powder_zirconium` |
| `data/forge/tags/items/storage_blocks/zirconium.json` | `hbm:block_zirconium` |
| `data/forge/tags/blocks/storage_blocks/zirconium.json` | `hbm:block_zirconium` |

These are the 1.7.10 `OreDictManager.ZR` names (`nugget`, `ingot`, `billet`, `dust`, `block`,
`ore`) minus `ore`, which is not registered. `billet_zirconium` stays untagged like the other
billets in the port (`ZR.billet()` has no forge equivalent).

## Lang

`merge/zirc/lang_<code>.json` for all ten locales, five keys each
(`item.hbm.{ingot,nugget,billet,powder}_zirconium`, `block.hbm.block_zirconium`), extracted by
`merge/zirc/extract_lang.py` from the same-named `.lang` files. `fr_FR` has no zirconium lines at
all in 1.7.10, so those five entries are the en_US fallback; every other locale has its own text.
Not merged into `port-1.20.1/.../lang/*.json` here (the integration step owns that).

## Registration

`ZirconiumRegistration.register(IEventBus)` registers the two `DeferredRegister`s and the creative
tab listener; `INGREDIENTS` gets the four items, `BUILDING_BLOCKS` the block item. HbmPort is
unchanged, so the class also carries
`@Mod.EventBusSubscriber(modid = hbm, bus = MOD)` and self-registers from
`FMLConstructModEvent`; `register` is idempotent, so adding the explicit
`ZirconiumRegistration.register(modBus)` call in `HbmPort` later is harmless. The integration step
should add that import and one call line.

## Tests

`ZirconiumGameTests`, five game tests, all `@GameTest(template = "empty")`:

| test | asserts |
| --- | --- |
| `zirconiumItemsAndBlockAreRegistered` | four items + block + block item resolve in the registries, stack size 64, hardness 5.0, resistance 30.0, `SoundType.METAL` |
| `zirconiumForgeTagsResolve` | ingot/nugget/dust/storage-block item tags, block storage-block tag, and that unrelated metals are not in the zirconium tags |
| `zirconiumBlockMiningTagsResolve` | `mineable/pickaxe`, `beacon_base_blocks`, `requiresCorrectToolForDrops` |
| `zirconiumConversionRecipesAreExact` | all eight recipes: exact type (shaped/shapeless), exact slot count, exact result and count, grid layout matches, transposed layout does not (3x2 vs 2x3, 2x1 vs 1x2), and one extra ingredient breaks the shapeless recipes |
| `zirconiumHasNoOreOrPlate` | `ore_zirconium`, `ore_depth_zirconium` and `plate_zirconium` are absent from the item and block registries and have no recipe |

Game test count went 513 → 518 (batch 6: 13 → 18). See `TEST_OUTPUT.txt`.

## Deviations

1. **No smelting recipe.** 1.7.10 `SmeltingRecipes` (line 99) adds `powder_zirconium ->
   ingot_zirconium` at 1.0 XP. That is not part of the eight conversion recipes this task
   enumerates, so no furnace JSON is written. If the integration wants it, it is a single
   `data/hbm/recipes/ingot_zirconium_from_smelting.json` (`minecraft:smelting`, experience 1.0) and
   a matching assertion.
2. **No ore.** `ore_depth_zirconium` is a `BlockDepthOre` (ModBlocks:1292) that only generates in
   the 1.7.10 depth rock strata, which the port does not have; the ore texture is not copied. The
   `ZR.ore(...)` entry is therefore not represented.
3. **No plate.** There is no zirconium plate in the original (`ModItems` has neither
   `plate_zirconium` nor a `cast_plate_zirconium`), so nothing is registered.
4. **RTG pellet recycling not ported.** `MineralRecipes:220` recycles a depleted zirconium RTG
   pellet into 3 billets; `pellet_rtg_depleted` subtype items are not in the port.
5. **Self-registration.** Requirement 4 forbids editing `HbmPort`, so the material registers from
   `FMLConstructModEvent`. This is the same workaround the ZIRNOX rod port used; the integration
   step should replace it with the explicit call and drop the subscriber annotation.
6. **`fr_FR` lang** is en_US fallback text, as the original has no fr_FR zirconium entries.
