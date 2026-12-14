# Hadron coils (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.block.coils` (new).

Original sources: `com.hbm.blocks.machine.BlockHadronCoil` (lines 15-44), `ModBlocks`
declarations (lines 701-709), constructions (lines 1811-1819), `GameRegistry.registerBlock`
(lines 3097-3105), `CraftingManager.addShapelessAuto` (lines 731-738), original block textures
`assets/hbm/textures/blocks/hadron_coil_<variant>{,_ct}.png`, original lang keys
`tile.hadron_coil_<variant>.name`, and `RenderDiode`/dungeon references below.

## Files

New Java (`port-1.20.1/src/main/java/com/hbm/port/block/coils`):

- `HadronCoilBlock.java` (36 lines) - port of `BlockHadronCoil` with the original
  `canConnect` rule preserved as `canConnect(LevelReader, BlockPos, Block)` and
  `canConnect(BlockState)`.
- `HadronCoilsRegistration.java` (89 lines) - 9 blocks + 9 `BlockItem`s, exact `ModBlocks`
  properties, guarded `register(IEventBus)` and `@Mod.EventBusSubscriber`/
  `FMLConstructModEvent` self-registration (`HbmPort.java` is not edited).
- `HadronCoilsGameTests.java` (281 lines) - 8 game tests.

New assets/data:

- `assets/hbm/blockstates/hadron_coil_<variant>.json` x9 (7 lines each, one `""` variant).
- `assets/hbm/models/block/hadron_coil_<variant>.json` x9 (6 lines each, `minecraft:block/cube_all`,
  texture `hbm:block/hadron_coil_<variant>`).
- `assets/hbm/models/item/hadron_coil_<variant>.json` x9 (3 lines each, parent block model).
- `assets/hbm/textures/block/hadron_coil_<variant>.png` and `_ct.png` x18, copied byte-identically
  from the originals (all 18 SHA-256 values verified equal).
- `data/hbm/loot_tables/blocks/hadron_coil_<variant>.json` x9 (19 lines each, self drop count 1,
  `minecraft:survives_explosion`).
- `data/hbm/tags/blocks/coils1_mineable.json` (14 lines, all 9 coils).
- `data/minecraft/tags/blocks/mineable/pickaxe.json` - one line `"#hbm:coils1_mineable"` added.
- `data/hbm/recipes/coils1/hadron_coil_gold_uncraft.json` and
  `hadron_coil_chlorophyte_uncraft.json` (12 lines each).
- `merge/coils1/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
  uk_ua, zh_cn` (9 keys each, original names).

## Per-block table (original values)

Every one of the 9 originals is the same class `BlockHadronCoil extends Block implements IBlockCT`
constructed as `new BlockHadronCoil().setStepSound(Block.soundTypeMetal).setBlockName(id)
.setHardness(5.0F).setResistance(10.0F).setCreativeTab(MainRegistry.machineTab)
.setBlockTextureName("hbm:" + id)` and registered with `ItemBlockBase`. All 9 port blocks use
`HadronCoilBlock` and the same exact values: `Material.iron` equivalent, hardness **5.0F**,
explosion resistance **10.0F**, metal sound (`SoundType.METAL`), light **0**, max stack 64, common
rarity, full-cube default bounds/placement (no blockstate properties), pickaxe harvest
(`requiresCorrectToolForDrops`, tier 0 / no `needs_*_tool` tag, correct tool drops), self drop,
no block entity, no GUI, no tooltip, no random tick, no fluid/signal. They are in the original
machine tab (mapped to `CreativeModeTabs.FUNCTIONAL_BLOCKS`).

| Block id | Original class | Port class | Exact values | Mechanics / assets |
|---|---|---|---|---|
| `hadron_coil_alloy` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; base + `_ct` texture copied; no uncraft recipe in original |
| `hadron_coil_chlorophyte` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; uncraft -> 2 `powder_chlorophyte` |
| `hadron_coil_gold` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; uncraft -> 4 `wire_dense_gold` |
| `hadron_coil_magtung` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; uncraft skipped (missing output) |
| `hadron_coil_mese` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; uncraft skipped (missing output) |
| `hadron_coil_neodymium` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; uncraft skipped (missing output) |
| `hadron_coil_schrabidate` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; uncraft skipped (missing output) |
| `hadron_coil_schrabidium` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; uncraft skipped (missing output) |
| `hadron_coil_starmetal` | `BlockHadronCoil` | `HadronCoilBlock` | 5.0F / 10.0F, metal, light 0, pickaxe, common | Full cube; connects to any coil; uncraft skipped (missing output) |

### No coil tier / strength stats exist in the original block

`BlockHadronCoil.java` has 44 lines and only overrides `getRenderType`, `registerBlockIcons`,
`getFragments` and `canConnect`; it has no fields, metadata variants, tile entity or
`getCoilTier`/`getCoilEfficiency`/strength accessor, and `ModBlocks` passes no stats. A search
of the original source tree for `getCoilTier`, `getCoilEfficiency` and `HadronCoil` confirms
there are none, and no particle-accelerator class references `ModBlocks.hadron_coil_*`.
The particle accelerator consumes a separate unported item, `ModItems.pa_coil`
(`ItemPACoil.EnumCoilType`: `GOLD(0, 2_200, 0, 2_200, 15)`,
`NIOBIUM(1_500, 8_400, 1_500, 8_400, 21)`,
`BSCCO(7_500, 15_000, 7_500, 15_000, 27)`,
`CHLOROPHYTE(14_500, 75_000, 14_500, 75_000, 51)` for quadMin/quadMax/diMin/diMax/diDistMin);
that is not one of these 9 blocks and was not ported in this slice.

Original consumers of these blocks elsewhere: `RenderDiode` (lines 31 and 92) uses
`ModBlocks.hadron_coil_alloy` only as the diode pad `IIcon` (block `cable_diode` is not ported),
and worldgen structures (`Spaceship` lines 499/502, `Spaceship2` line 17, `SiloComponent`
lines 415 and 1149-1156) place `hadron_coil_alloy`. No consumer needed additional API.

## Mechanics, model, placement, occlusion, connected texture

Original `BlockHadronCoil` is a full opaque cube with `Material.iron`, default bounds and no
placement state; `getRenderType()` returns `CT.renderID` (connected texture) and `IBlockCT`
supplies `getFragments` from `hadron_coil_<variant>_ct.png`. `canConnect` returns
`block instanceof BlockHadronCoil`, so all 9 variants connect to each other on all 6 faces
(8-neighbor chain), and to no non-coil block. The port keeps that exact connection predicate in
`HadronCoilBlock.canConnect(...)`.

Deviation: the port has no 1.7.10 `CT`/`IBlockCT` renderer (no `_ct` renderer or fragment
system exists anywhere in `port-1.20.1`), so the blocks render as ordinary static
`cube_all` full cubes using the original 16x16 `hadron_coil_<variant>.png` textures. Both the
base and the 32x32 `_ct.png` originals are shipped byte-identically, but `_ct.png` is not
referenced by the static JSON models until a CT renderer is ported. `hadron_coil_base.png`
exists in the original texture folder but is referenced by no original block, registration,
model or source file, so it was not copied. Occlusion and placement are standard full-cube
`Block` behaviour (`canOcclude` true, unit cube shape/collision/occlusion, light block 15,
`RenderShape.MODEL`, default placement state for every face).

## Recipes

Original `CraftingManager` lines 731-738 define only shapeless uncrafting (block -> material):

| Original line | Input | Original output | Port |
|---|---|---|---|
| 731 | `hadron_coil_gold` | 4 x `wire_dense` meta `MAT_GOLD` | added `hbm:coils1/hadron_coil_gold_uncraft` -> 4 x `hbm:wire_dense_gold` |
| 732 | `hadron_coil_neodymium` | 4 x `wire_dense` meta `MAT_NEODYMIUM` | **skipped**: no dense neodymium wire item in port |
| 733 | `hadron_coil_magtung` | 4 x `wire_dense` meta `MAT_MAGTUNG` | **skipped**: no dense magtung wire item in port |
| 734 | `hadron_coil_schrabidium` | 2 x `wire_dense` meta `MAT_SCHRABIDIUM` | **skipped**: no dense schrabidium wire item in port |
| 735 | `hadron_coil_schrabidate` | 2 x `wire_dense` meta `MAT_SCHRABIDATE` | **skipped**: no dense schrabidate wire item in port |
| 736 | `hadron_coil_starmetal` | 2 x `wire_dense` meta `MAT_STAR` | **skipped**: no dense starmetal wire item in port |
| 737 | `hadron_coil_chlorophyte` | 2 x `powder_chlorophyte` | added `hbm:coils1/hadron_coil_chlorophyte_uncraft` -> 2 x `hbm:powder_chlorophyte` |
| 738 | `hadron_coil_mese` | 1 x `wire_dense` meta `MAT_DNT` | **skipped**: no dense DNT wire item in port |

`hadron_coil_alloy` has no original recipe. No original recipe crafts any of these 9 blocks;
the test asserts no loaded recipe produces a coil item. Inputs that do exist in the port are
registered ids `hbm:wire_dense_gold` (Parts2Registration) and `hbm:powder_chlorophyte`
(MissingItemsRegistration). Port `WireMaterial` dense wires are only copper, red copper,
tungsten, titanium plus the separate gold item, which is why the other six uncrafts are absent.

## Language fragments

`merge/coils1/lang_<code>.json` has the 9 keys `block.hbm.hadron_coil_<variant>` with the exact
original `tile.hadron_coil_<variant>.name` value from each original locale. English names:
Dense Superconducting Coil, Dense Gold Coil, Dense Neodymium Coil, Dense 4000K Superconductor
Coil, Dense Schrabidic Coil, Dense Schrabidate Coil, Dense Starmetal Coil, Dense Chlorophyte
Coil, Dense Mese Coil. Per-locale fallback to en_US: `fr_fr` 9 keys (original `fr_FR.lang` has
no hadron_coil entries); all other 9 locales have all 9 original entries (including locales
whose original Mese/etc. values were already English). Existing lang JSON files were not edited.

## Tests

`HadronCoilsGameTests` (8 tests, all `template = "empty"`):

1. `coilsRegistrationAndItems` - all 9 blocks/items, registry ids, class, common rarity, no
   block entity, single stateless blockstate, exact original order.
2. `coilsExactValues` - hardness 5.0F, resistance 10.0F, metal sound, light 0,
   `requiresCorrectToolForDrops`, model render shape, no ticks/fluid/signal.
3. `coilsFullCubeOcclusionAndPlacement` - full cube shape/collision/occlusion bounds, solid
   render, light block 15, default placement state on all 6 faces, placed state preserved.
4. `coilsHarvestAndSelfDrops` - bare hand fails, wooden pickaxe harvests, loot table id/loaded,
   exactly one self drop.
5. `coilsConnectOnlyToCoils` - all 9 x 9 pairs connect (world and state overloads), five
   non-coil blocks rejected.
6. `coilsUncraftRecipesMatchOriginal` - exactly 2 `hbm:coils1/` recipes, gold -> 4
   `wire_dense_gold`, chlorophyte -> 2 `powder_chlorophyte`, single ingredient, wrong input
   rejected, no recipe outputs any coil.
7. `coilsPickaxeTag` - all 9 in `hbm:coils1_mineable` and `minecraft:mineable/pickaxe`, no
   `needs_*_tool` tier, tag remains slice-local.
8. `coilsAssetsMatchOriginal` - blockstate, block model, item model, self-drop loot table JSON
   and base + `_ct` texture resources for all 9.

Verification from `port-1.20.1` after deleting `run/world`:
`.\gradlew.bat build runGameTestServer --console=plain` -> BUILD SUCCESSFUL in 7m 25s,
`1737 GAME TESTS COMPLETE`, `All 1737 required tests passed :)` (1729 pre-existing + these 8;
static `@GameTest(` count equals 1737). No flake re-run was needed. Full log is
`coils1_test_run.log` in `port-1.20.1`; summary in `merge/coils1/TEST_OUTPUT.txt`.
`HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals and unrelated tests
were not edited. Nothing was committed.
