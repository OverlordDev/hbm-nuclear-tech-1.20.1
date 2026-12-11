# Colored concrete port (1.7.10 -> 1.20.1)

## Source

- `src/main/java/com/hbm/blocks/generic/BlockConcreteColored.java`
- `src/main/java/com/hbm/blocks/ModBlocks.java` (`concrete_colored`, hardness 15, resistance 140)
- `src/main/java/com/hbm/main/CraftingManager.java` (CCC/CDC/CCC for 8, shapeless back to `concrete_smooth`)
- `src/main/resources/assets/hbm/textures/blocks/concrete_<color>.png`
- `src/main/resources/assets/hbm/lang/*.lang` (`tile.concrete_colored.<color>.name`)

The original uses one block with 16 metadata values and a custom ItemBlock. Since 1.20.1
cannot register metadata variants, the port uses one block and one BlockItem per color. The
original metadata order is preserved exactly:

| metadata | block id | original texture | legacy lang key |
| --- | --- | --- | --- |
| 0 | `concrete_colored_white` | `concrete_white` | `white` |
| 1 | `concrete_colored_orange` | `concrete_orange` | `orange` |
| 2 | `concrete_colored_magenta` | `concrete_magenta` | `magenta` |
| 3 | `concrete_colored_light_blue` | `concrete_light_blue` | `lightBlue` |
| 4 | `concrete_colored_yellow` | `concrete_yellow` | `yellow` |
| 5 | `concrete_colored_lime` | `concrete_lime` | `lime` |
| 6 | `concrete_colored_pink` | `concrete_pink` | `pink` |
| 7 | `concrete_colored_gray` | `concrete_gray` | `gray` |
| 8 | `concrete_colored_silver` | `concrete_silver` | `silver` |
| 9 | `concrete_colored_cyan` | `concrete_cyan` | `cyan` |
| 10 | `concrete_colored_purple` | `concrete_purple` | `purple` |
| 11 | `concrete_colored_blue` | `concrete_blue` | `blue` |
| 12 | `concrete_colored_brown` | `concrete_brown` | `brown` |
| 13 | `concrete_colored_green` | `concrete_green` | `green` |
| 14 | `concrete_colored_red` | `concrete_red` | `red` |
| 15 | `concrete_colored_black` | `concrete_black` | `black` |

## Implementation

- `com.hbm.port.block.colored.ColoredConcreteRegistration`
  - 16 `NoSpawnBlock`s, hardness 15, blast resistance 140, `SoundType.STONE`,
    `requiresCorrectToolForDrops`, exactly like `concrete_smooth`/`concrete`.
  - 16 `BlockItem`s and 16 `BUILDING_BLOCKS` creative entries.
  - Textures are byte-for-byte copies of the original `concrete_<color>.png` files under
    `assets/hbm/textures/block/`.
- Resources per color: blockstate, block model (`cube_all`), item model, block loot table.
- Recipes per color:
  - `hbm:concrete_colored_<color>_from_smooth`: shaped `CCC/CDC/CCC`, C=`hbm:concrete_smooth`,
    D=matching vanilla dye, result 8.
  - `hbm:concrete_smooth_from_colored_<color>`: shapeless 1 colored block -> 1
    `hbm:concrete_smooth`.
- `data/minecraft/tags/blocks/mineable/pickaxe.json`: all 16 blocks added.
- Lang fragments: `merge/colored/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp,
  pl_pl, pt_br, ru_ru, uk_ua, zh_cn, mapping `block.hbm.concrete_colored_<color>` to the
  original `tile.concrete_colored.<legacy key>.name`.

## Registration hook

`HbmPort.java` may not be edited, so `ColoredConcreteRegistration` is annotated with
`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)` and
registers its `DeferredRegister`s from a static initializer. Forge initializes that class while
injecting automatic mod-bus subscribers during mod construction, before the registry events.
`register(IEventBus)` remains public, is idempotent and adds the creative-tab listener.

## Tests

`com.hbm.port.block.colored.ColoredConcreteGameTests` (4 tests, `template = "empty"`):

1. all 16 blocks: registry id, BlockItem, hardness 15, resistance 140, correct tool,
   pickaxe tag, `NoSpawnBlock`, both spawn predicates false;
2. all 16 shaped dye recipes: exact match, 8x correct color, wrong dye rejected;
3. all 16 shapeless recipes: exact match and 1x `concrete_smooth`;
4. per-color assets: blockstate, block model, item model and loot table (64 JSON files) plus
   all 16 textures.

`.\gradlew.bat build runGameTestServer --console=plain`:

- 63 existing tests + 4 new = 67
- `All 67 required tests passed :)`
- `BUILD SUCCESSFUL in 45s`

## Deviations / notes

- One block with metadata -> 16 blocks/items, as required by 1.20.1.
- Recipe ids are new (the original used the generic auto recipe helper, which had no explicit
  ids). Patterns, ingredients, counts and dye mapping follow CraftingManager exactly.
- The original used the ore dictionary name `dyeBlue`, which also accepted lapis lazuli in
  1.7.10. Per the task requirement this port uses the matching vanilla dye
  (`minecraft:blue_dye`); all other colors map directly to their vanilla dye item.
- `fr_FR.lang` has no `tile.concrete_colored.*` entries, so the French fragment falls back to
  the en_US values. Other locales contain all 16 original values.
- Lang fragments were written as separate files. Existing lang JSONs were not modified.
- No commit was made.
