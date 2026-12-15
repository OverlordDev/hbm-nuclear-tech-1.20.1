# Plants 2 (plant_dead, plant_flower, plant_tall, plant_reeds, vine_phosphor, mush, mush_block, mush_block_stem)

Slice package: `com.hbm.port.block.plants`. `PlantsRegistration.register(IEventBus)` is guarded;
`@Mod.EventBusSubscriber` + `@SubscribeEvent onConstruct(FMLConstructModEvent)` self-registers in
this isolated worktree without editing `HbmPort.java`. Call `PlantsRegistration.register(modBus)`
at merge time; the guard makes it harmless and it removes the temporary self-registration path.

## Original registrations and metadata mapping

`ModBlocks.java` lines 1654-1664 define the eight original block IDs. All used `Material.plants`
except `vine_phosphor` (`ModBlocks.thick_foliage`). `plant_flower`, `plant_tall` and `plant_dead`
were `BlockEnumMulti`; metadata 0 keeps the original unsuffixed ID and each higher enum value
appends the lower-case enum name. `plant_tall` upper halves (legacy metadata +8) share the lower
variant ID with `half=upper` in 1.20.1. `plant_item` was `ItemEnumMulti(EnumPlantType)`; its meta 0
keeps `plant_item`, later values append the lower-case enum name.

| Original ID | Original class | Legacy meta / enum | Port block ID | Unlocalized name key / English |
|---|---|---|---|---:|---|
| `plant_dead` | BlockDeadPlant | 0 GENERIC | `plant_dead` | `tile.plant_dead.name` / Dead Plant |
| `plant_dead` | BlockDeadPlant | 1 GRASS | `plant_dead_grass` | `tile.plant_dead.name` / Dead Plant |
| `plant_dead` | BlockDeadPlant | 2 FLOWER | `plant_dead_flower` | `tile.plant_dead.name` / Dead Plant |
| `plant_dead` | BlockDeadPlant | 3 BIGFLOWER | `plant_dead_bigflower` | `tile.plant_dead.name` / Dead Plant |
| `plant_dead` | BlockDeadPlant | 4 FERN | `plant_dead_fern` | `tile.plant_dead.name` / Dead Plant |
| `plant_flower` | BlockNTMFlower | 0 FOXGLOVE | `plant_flower` | `tile.plant_flower.foxglove.name` / Foxglove |
| `plant_flower` | BlockNTMFlower | 1 TOBACCO | `plant_flower_tobacco` | `tile.plant_flower.tobacco.name` / Tobacco Plant |
| `plant_flower` | BlockNTMFlower | 2 NIGHTSHADE | `plant_flower_nightshade` | `tile.plant_flower.nightshade.name` / Deadly Nightshade |
| `plant_flower` | BlockNTMFlower | 3 WEED | `plant_flower_weed` | `tile.plant_flower.weed.name` / Hemp |
| `plant_flower` | BlockNTMFlower | 4 CD0 | `plant_flower_cd0` | `tile.plant_flower.cd0.name` / Mustard Willow |
| `plant_flower` | BlockNTMFlower | 5 CD1 | `plant_flower_cd1` | `tile.plant_flower.cd1.name` / Mustard Willow |
| `plant_tall` | BlockTallPlant | 0/8 WEED | `plant_tall` | `tile.plant_tall.weed.name` / Hemp |
| `plant_tall` | BlockTallPlant | 1/9 CD2 | `plant_tall_cd2` | `tile.plant_tall.cd2.name` / Mustard Willow |
| `plant_tall` | BlockTallPlant | 2/10 CD3 | `plant_tall_cd3` | `tile.plant_tall.cd3.name` / Mustard Willow |
| `plant_tall` | BlockTallPlant | 3/11 CD4 | `plant_tall_cd4` | `tile.plant_tall.cd4.name` / Mustard Willow (Mature) |
| `plant_reeds` (`ModBlocks.reeds`) | BlockReeds | 0 | `plant_reeds` | `tile.plant_reeds.name` / Reeds |
| `vine_phosphor` | BlockHangingVine | 0 | `vine_phosphor` | `tile.vine_phosphor.name` / Phosphor Vines |
| `mush` | BlockMush | 0 | `mush` | `tile.mush.name` / Glowing Mushroom |
| `mush_block` | BlockMushHuge | 0 | `mush_block` | `tile.mush_block.name` (fallback `tile.mush.name`; pt_BR original "Bloco de Cogumelo (DEBUG)") |
| `mush_block_stem` | BlockMushHuge | 0 | `mush_block_stem` | `tile.mush_block_stem.name` (fallback `tile.mush.name`; pt_BR original "Bloco Raiz de Cogumelo (DEBUG)") |

Plant item variants: `plant_item` = TOBACCO (0, "Tobacco"), `plant_item_rope` = ROPE (1, "Rope"),
`plant_item_mustardwillow` = MUSTARDWILLOW (2, "Mustard Willow Leaf"). Textures are
`plant_item.tobacco/rope/mustardwillow.png` copied byte-identically.

`vine_phosphor` has no legacy metadata. Its blockstate property `end` (0..3) mirrors the original
renderer's dynamic icon selection from the block below: 0 = same vine below (`vine_phosphor` base
texture), 1 = sturdy face below (`vine_phosphor_ground`), 2 = air below (`vine_phosphor_hang`),
3 = other block below (`vine_phosphor_other`: hang base + normal spots). State updates on placement
and when the block below changes. `plant_tall` blockstates use `half=lower/upper`; both halves share
one ID per variant. All other blocks have a single `""` variant.

## Exact values

Legacy `setHardness(h)` sets internal resistance to `5h` and `getExplosionResistance` divides by
five, so effective resistance equals `h`; the port uses `.strength(h)` for those blocks. All blocks
use `SoundType.GRASS` (`Block.soundTypeGrass`), `MapColor.PLANT` (legacy `MapColor.foliageColor`
id 7) and `PushReaction.DESTROY` (legacy `setNoPushMobility`, mobility 1). None is a block entity,
fluid container or redstone source.

| Port IDs | Original class | Port class | Hardness | Resistance | Sound | Light | Collision / Selection / Occlusion | Random tick | Flammable | Harvest / drops |
|---|---|---|---:|---:|---|---:|---|---|---|---|---|
| 5 `plant_dead*` | BlockDeadPlant | BlockDeadPlant | 0.0 | 0.0 | Grass | 0 | empty / full cube / no occlusion | false | false | no tool required; no drops (legacy `getItemDropped` null, empty loot table) |
| 6 `plant_flower*` | BlockNTMFlower | BlockNTMFlower | 0.0 | 0.0 | Grass | 0 | empty / full cube / no occlusion | true | false | no tool required; drops self, except CD1 (`plant_flower_cd1`) drops CD0 (`plant_flower_cd0`) |
| 4 `plant_tall*` | BlockTallPlant | BlockTallPlant | 0.0 | 0.0 | Grass | 0 | empty / full cube / no occlusion | true | false | no tool required; WEED drops `plant_flower_weed`, CD2/CD3/CD4 drop `plant_flower_cd0`, each half normally drops once; CD4 upper additionally drops 3-6 `plant_item_mustardwillow` |
| `plant_reeds` | BlockReeds | BlockReeds | 0.0 | 0.0 | Grass | 0 | empty / full cube / no occlusion | false | false | no tool required; always 1 `minecraft:stick` (fortune/silk do not change it; legacy `canSilkHarvest` false) |
| `vine_phosphor` | BlockHangingVine (thick_foliage) | BlockHangingVine | 0.5 | 0.5 | Grass | 0 | empty / full cube / no occlusion | false | true | correct tool required (legacy `isToolNotRequired` false, no harvest tool); `canHarvestBlock` accepts shears (`SHEARS_HARVEST`), silk touch or super; loot is 1 `vine_phosphor`; shearable (`onSheared` returns 1 self) |
| `mush` | BlockMush | BlockMush | 0.0 | 0.0 | Grass | 7 (legacy 0.5F) | empty / box (0.3,0,0.3)-(0.7,0.4,0.7) solid (converted from 1.7.10 block bounds) / no occlusion | true | false | no tool required; drops 1 `mush` |
| `mush_block`, `mush_block_stem` | BlockMushHuge | BlockMushHuge | 0.2 | 0.2 | Grass | 15 (legacy 1.0F) | full cube / full cube / occludes | false | false | no tool required; silk touch drops self x1; otherwise drops `mush` x0 (80%), x1 (10%) or x2 (10%), matching `max(0, nextInt(10)-7)`; pick block returns `mush` |

No `setResistance` calls existed on these blocks. No original block set a harvest tool/level.
`thick_foliage` overrode `getCanBurn() true`, `isToolNotRequired() false` and
`getMaterialMobility() 1`; the other blocks used `Material.plants`
(`new MaterialLogic(foliageColor).setNoPushMobility()`, not burning).

### Behaviour details

- **BlockDeadPlant**: `canPlaceBlockOn` is exactly grass, dirt, `waste_earth`, `dirt_dead`, `dirt_oily`
  (1.20.1 `GRASS_BLOCK`, `DIRT`, `hbm:waste_earth`, `hbm:dirt_dead`, `hbm:dirt_oily`).
  `canSurvive` checks only that set. Neighbor updates remove the block without drops when support
  disappears. No collision, cross renderer, no random ticks. All five enum variants share one
  unlocalized name/texture family `plant_dead.<generic|grass|flower|bigflower|fern>.png`.
- **BlockNTMFlower**: support is grass, dirt, farmland, `dirt_dead`, `dirt_oily` (no `waste_earth`,
  coarse dirt or podzol). Neighbor loss drops the block (via loot table) and removes it. Plant type
  PLAINS. Random ticks only process WEED/CD0/CD1. `isValidBonemealTarget`: CD0/CD1 require water in
  one of the four horizontal cells at base Y-1; WEED/CD1 additionally require air above; other
  types return true. `isBonemealSuccess`: 0.33F for WEED/CD0/CD1, true for Foxglove/Tobacco/Nightshade.
  `performBonemeal`: WEED on dead/oily dirt becomes `plant_dead` (GENERIC), otherwise grows two-block
  `plant_tall` WEED; CD0 -> CD1; CD1 -> two-block `plant_tall_cd2`; non-growing types call
  `dropResources` without removing the block (legacy bonemeal duplication quirk preserved).
  Random tick calls the same target/success checks followed by `nextInt(3)==0`.
  Client tint: FOXGLOVE? no; legacy `getRenderColor`/`colorMultiplier` tinted meta 1 (TOBACCO) and
  3 (WEED); `PlantsClient` tints `plant_flower_tobacco`, `plant_flower_weed` and item renders with
  `GrassColor.get(0.5, 1.0)` and a 9-column average of `Biome.getFoliageColor()` in world.
- **BlockTallPlant**: same support set as flowers, plus air above for placement. `HALF` replaces
  metadata +8; upper half survives only when the lower block is exactly the same variant's lower
  default state. Placement sets the upper half; breaking the lower half drops the upper (survival,
  via `Block.dropResources`) or silently clears it (creative, flag 2). Breaking/cutting the upper
  half converts a surviving lower half to `plant_flower_weed` (WEED) or `plant_flower_cd0` (CD2/3/4),
  with no drop from the cut itself. Drops: lower/upper each yield 1 flower (`plant_tall` ->
  `plant_flower_weed`, CD2/CD3/CD4 -> `plant_flower_cd0`); CD4 upper adds `plant_item_mustardwillow`
  x3..6 (`3 + rand.nextInt(4)`). Growth: WEED on dead/oily soil in random tick becomes
  `plant_dead_bigflower`; otherwise WEED never advances; CD2/CD3 need adjacent water at base Y-1
  and CD3 additionally needs `dirt_dead`/`dirt_oily` below base; CD2 -> CD3; CD3 -> CD4 and clears
  the soil below base to `minecraft:dirt`; CD4 is mature. Random tick uses the same 0.33F success
  check and `nextInt(3)==0` (CD3 success is always true), and only the lower half ticks. Tint:
  WEED lower/upper (`plant_tall` block both halves) with the same grass/foliage color logic.
- **BlockReeds**: `canPlaceBlockAt`/`canBlockStay` accept only water (still or flowing) directly
  below; 1.20.1 has one water block with fluid level, so `.is(Blocks.WATER)`. Support loss removes
  the block without drops (`removeBlock(pos,false)`). Drops 1 stick regardless of fortune or silk.
  Original `RenderReeds` draws stacked segments downward through contiguous water: top on the
  block, bottom on the lowest segment, mid between; `PlantsClient.Reeds` model wrapper reproduces
  the same depth calculation (default `RENDER_REEDS` true path). Reeds render at 0.75 gray
  (`0xBFBFBF` block tint), matching the original tessellator m=0.75; item model uses full-bright
  `reeds_top`. Models: `plant_reeds`, `plant_reeds_mid`, `plant_reeds_bottom`, top + mid + bottom
  textures.
- **BlockHangingVine**: survives when the block above is the same vine or has a sturdy UP face
  (`isFaceSturdy(..., UP)`, matching legacy `isSideSolid(..., UP)`). Neighbor loss removes without
  drops. No collision; selection box full cube. `entityInside` scales motion X/Y/Z by 0.5 and resets
  fall distance to 0. Flammable (`thick_foliage.getCanBurn`). Implements `IForgeShearable`
  (`isShearable true`, `onSheared` returns one `vine_phosphor`). `requiresCorrectToolForDrops` is
  true; `canHarvestBlock` allows shears action, silk touch, or super (pickaxe when merged into a
  vanilla tool tag). Original `RenderHangingVine` draws two crossed quads with base icon and two
  with full-bright spot icons; models `vine_phosphor`, `_ground`, `_hang`, `_other` use the original
  four texture pairs (`vine_phosphor`, `vine_phosphor_ground`, `vine_phosphor_hang`,
  `vine_phosphor_spots`, `vine_phosphor_spots_hang`) with 45-degree crossed quads and an emissive
  spots layer (`forge_data` block/sky light 15). Item model uses the animated `vine_phosphor_item`
  texture and its `.mcmeta`. Block light emission stays 0 (original block light value 0; only the
  glow pass was full-bright).
- **BlockMush**: `canSurvive` requires support from `soil.canSustainPlant(level, pos.below(), UP, this)`
  with `PlantType.CAVE` (Forge returns sturdy UP face, i.e. any full-top-face block such as stone,
  dirt, grass, etc.) or one of the seven original `canGrowOn` blocks: `waste_earth`,
  `waste_mycelium`, `waste_trinitite`, `waste_trinitite_red`, `block_waste`, `block_waste_painted`,
  `block_waste_vitrified`. Shape is legacy bounds 0.3..0.7 X/Z, 0..0.4 Y; collision empty; light 7.
  Drops self x1; silk does not change it. `isBonemealSuccess` is `nextFloat() < 0.4D`.
  `performBonemeal` removes the mushroom without drops and places the exact original `HugeMush`
  structure (cap radii by Y: `{1,-1,-1,1,-1,2,4,4,4,3,1}` with `mush_block`, then `mush_block_stem`
  at the centre column Y0..Y7). Random tick: support check/drop; if `enableMyceliumSpread` config
  is true, 1/5 chance converts `waste_earth` below to `waste_mycelium`; at 1/25 chance runs the
  original spread logic, including the original Y/Z coordinate transposition (`origin=(x,z,y)`),
  the 3-mushroom cap in the transposed scan box (X±4, Y=z±1, Z=y±4), 5 candidate iterations and
  placement on the 5th candidate, with candidate validity requiring air and one of the seven
  `canGrowOn` blocks below. `PlantType.CAVE`; random-tick true.
- **BlockMushHuge**: full opaque cube (no collision changes), light 15, hardness/resistance 0.2,
  silk touch drops the block itself; otherwise `mush` count distribution 0/1/2 with probabilities
  80/10/10. `getCloneItemStack` returns `mush` for both blocks (original `getItem`). Models:
  `mush_block` cube_all `mush_block_skin`; `mush_block_stem` cube_column side `mush_block_stem` and
  end `mush_block_inside` (top+bottom inside). Both are excluded from creative tabs like the
  original (no `setCreativeTab` call); `mush` and all other plants are in the port's natural blocks
  tab / block items, plant items in ingredients (original `blockTab`/`partsTab`).

## Recipes

Recipes defined in the original involving these blocks/items, whose inputs and outputs exist in the
port, were added. Names not specified by the original are prefixed `plants2_`.

| Port recipe file | Original source | Recipe |
|---|---|---|
| `plants2_string.json` | CraftingManager 205 | shapeless `plant_flower_weed` x1 -> `minecraft:string` x3 |
| `plants2_biomass.json` | CraftingManager 160 | shapeless `plant_flower_weed` x6 -> `hbm:biomass` x4 |
| `plants2_powder_poison.json` | CraftingManager 200 | shapeless `plant_flower_nightshade` x1 -> `hbm:powder_poison` x1 |
| `plants2_syringe_metal_stimpak.json` | CraftingManager 201 | shapeless `hbm:syringe_metal_empty` + carrot + `plant_flower` (Foxglove) -> `hbm:syringe_metal_stimpak` x1 |
| `plants2_pill_herbal.json` | CraftingManager 202 | shapeless `#forge:dusts/coal` (legacy `COAL.dust()`) + poisonous potato + nether wart + `plant_flower` -> `hbm:pill_herbal` x1 |
| `plants2_plant_item_rope.json` | CraftingManager 203 | shapeless string x3 -> `hbm:plant_item_rope` (ROPE) x1 |
| `plants2_hemp_rope.json` | CraftingManager 204 | shaped `W/W/W` with `plant_flower_weed` -> `hbm:plant_item_rope` x4 |
| `plants2_glowing_stew.json` | ConsumableRecipes 52 | shapeless bowl + `mush` x2 -> `hbm:glowing_stew` x1 |
| `plants2_lead.json` | CraftingManager 829 | shaped `RSR` rope/slime ball -> `minecraft:lead` x4 |
| `plants2_saddle.json` | ToolRecipes 89 | shaped `LLL/LRL/" S "` leather/rope/steel ingot -> `minecraft:saddle` x1 |
| `plants2_tobacco.json` | SmeltingRecipes 119 | smelting `plant_flower_tobacco` -> `hbm:plant_item` (TOBACCO), 0.1 xp, 200 ticks |
| `liquefactor/plant_flower_weed.json` | LiquefactionRecipes 66 | liquefactor `plant_flower_weed` -> ETHANOL 100 mB |
| `liquefactor/plant_flower_cd0.json` | LiquefactionRecipes 67 | liquefactor `plant_flower_cd0` -> ETHANOL 50 mB |
| `crystallizer/mustardwillow_to_cadmium.json` | CrystallizerRecipes 107 | crystallizer `plant_item_mustardwillow` x10 + RADIOSOLVENT 250 mB -> `hbm:powder_cadmium` x100, duration 100, productivity 0 |
| `RbmkOutgasserRecipes` (Java) | OutgasserRecipes 51-53 | brown mushroom -> `mush`, red mushroom -> `mush`, mushroom stew -> `hbm:glowing_stew` (no fluid) |

Skipped recipes and why:
- `radaway_strong` (ConsumableRecipes 148: radaway + mush) is **not** added. Pre-existing
  `MedicalGameTests.skippedMedicalItemsAndRecipesStayAbsent` explicitly asserts that no crafting
  recipe produces `hbm:radaway_strong` (or the other ported medical items). That unrelated test is
  not edited; adding the JSON made it fail in the first full run, so the recipe was removed.
- `cigarette` x16 (ConsumableRecipes 123), `conveyor_wand` x16 (CraftingManager 226) and `rail_wood`
  x16 (CraftingManager 485) use `plant_item` (TOBACCO/ROPE) but their output items/blocks
  `hbm:cigarette`, `hbm:conveyor_wand`, `hbm:rail_wood` are not registered in this port yet; they
  are omitted rather than replaced.
- Canning (`Jars`/`CanneryWillow` WIAJ scenes) is not implemented in the port; Bobmazon offers and
  worldgen placement using the plant blocks are not part of this slice.
- The other original biomass shapeless recipes use no plant block (sugar/sawdust/vanilla food) and
  were already outside the pre-existing port's recipe set; only the six-weed recipe is added here.

## Pre-existing files modified

1. `port/machine/oil/LiquefactorGameTests.java`: expected ported liquefaction count 4 -> 6.
   Genuinely needed: the two original plant liquefactor recipes are required and now load, and the
   test counts recipes by type; no test logic is weakened.
2. `port/machine/oreproc/OreProcGameTests.java`: expected crystallizer count 3 -> 4 and added a
   direct value assertion for `mustardwillow_to_cadmium` (input, output, count, acid, amount,
   duration, item_amount, productivity). Genuinely needed for the added original crystallizer recipe;
   no assertion was weakened.
3. `port/machine/rbmk/RbmkOutgasserRecipes.java`: added the three original mushroom/stew recipes
   now that `hbm:mush` and `hbm:glowing_stew` exist; the doc comment was updated. This is data porting,
   not a test weakening; the existing recipe list/count outside these entries is unchanged.

The partial `plants2_radaway_strong.json` from the interrupted provider was deleted as explained
above. `OreProcGameTests` was not part of that partial work; its edit is required by the added
crystallizer recipe and is documented here.

## Deviations and implementation notes

- **Metadata**: split into separate block IDs as requested (meta 0 unsuffixed, higher variants
  appended lower-case enum name). Internal blockstate properties replace legacy metadata for tall
  halves (`half`) and vine appearance (`end`). Loot tables map CD1 -> CD0, tall -> flower variants,
  CD4 upper -> extra mustard willow, and dead plant -> empty pools (no drops).
- **BlockMush height bound**: legacy `canBlockStay` checks `y >= 0 && y < 256`. Literal 0..255
  rejects valid modern negative-Y positions (GameTest places empty templates at Y=-60, so the
  literal check made mushrooms unable to survive there). The port uses
  `y >= level.getMinBuildHeight() && y < level.getMaxBuildHeight()` to preserve the original
  "inside world height" condition in 1.20.1 (-64..319 overworld/test). This is the only changed
  numeric bound; all probability/size/radius values are original.
- **BlockMushHuge loot encoding**: non-silk count `max(0, nextInt(10)-7)` (0/1/2 at 80/10/10%) is
  encoded with a loot `alternatives` entry: count 2 with `random_chance` 0.1, else count 1 with
  `random_chance` 0.11111111 (0.9 * 0.11111111 ~= 0.1), else no stack (0.8). Silk uses a `match_tool`
  silk_touch predicate. The legacy integer distribution is matched within float rounding.
- **Vine harvest/silk**: `thick_foliage` overrides `isToolNotRequired() false` despite no harvest
  tool/level being set; the port marks `requiresCorrectToolForDrops()` and its `canHarvestBlock`
  allows shears (`SHEARS_HARVEST`), silk touch, or the super check. The slice-local pickaxe tag lists
  all 20 block IDs; merge can include appropriate IDs in the shared vanilla pickaxe tag for tool
  speed/drops. Normal hand breaking gives no drops; loot table itself is 1 `vine_phosphor`, and
  `onSheared` returns 1 self. The legacy `getIcon` coordinate quirk (`isSideSolid` called with vine
  coordinates on the block below) is implemented as the below block's sturdy UP face at its own
  position. Emissive spot quads are visual model data, not block light.
- **Client rendering**: `PlantsClient` ports the tint handlers (grass color for item renders,
  averaged 3x3 biome foliage color for tinted blocks, 0.75 gray for reeds), the reeds depth stack
  model wrapper, and registers the additional mid/bottom models. `ClientConfig.RENDER_REEDS` is not
  exposed as a port config; the default original behavior (render through water) is always used.
  Dedicated GameTestServer does not exercise client renderers; model JSON/texture references are
  validated by `PlantsGameTests.assetsAndLangFragments` and all textures were SHA-256 compared
  byte-for-byte against the originals, but no visual client session was run.
- **Config**: `GeneralConfig.enableMycelium` default false is exposed as `enableMyceliumSpread`
  (default false) in server config `hbm-plants.toml`. The legacy key was
  `1.01_enableMyceliumSpread`; config naming follows the port's other slices (`enableVirus` etc.).
- **Creative tabs**: no original block set a tab except `mush`, `plant_*`, `reeds`, `vine_phosphor`
  (original `MainRegistry.blockTab`; port natural blocks tab) and `mush_block`/`mush_block_stem`
  deliberately had no tab; `plant_item*` map to ingredients (original `partsTab`). No `HbmPort`
  edit was made; `PlantsRegistration` self-registers from `FMLConstructModEvent` and exposes the
  guarded `register(IEventBus)` entry point.
- **Textures/assets**: 35 PNGs + 3 `.mcmeta` files copied byte-identically (SHA-256 checked); 20
  blockstates, 29 block models, 23 item models, 20 loot tables, 14 added recipe JSONs, 1 tag and 10
  locale fragments (23 keys each, original locale values with en_US fallback where the original
  locale lacked the key; pt_BR retains the original DEBUG names for `mush_block`/`mush_block_stem`).
- **Not ported**: worldgen/structure placement, Bobmazon offers, WIAJ canning scenes, autosaw
  behavior, and the legacy `BlockDeadPlant.damageDropped` (irrelevant because it drops nothing).
  `plant_flower` `EnumFlowerType.needsOil` was unused in the original class and has no port field.

## Files

Java source line counts: `BlockDeadPlant.java` 30, `BlockHangingVine.java` 68, `BlockMush.java` 93,
`BlockMushHuge.java` 15, `BlockNTMFlower.java` 90, `BlockReeds.java` 20, `BlockTallPlant.java` 93,
`PlantsClient.java` 109, `PlantsRegistration.java` 99, `PlantsGameTests.java` 772. Modified existing
Java: `LiquefactorGameTests.java` 1 line changed, `OreProcGameTests.java` 12 lines added/1 changed,
`RbmkOutgasserRecipes.java` 17 lines added/4 changed. Assets: 20 blockstates, 29 block models, 23
item models, 38 texture files (35 PNGs + 3 mcmeta), 20 loot tables, 14 recipe JSONs, 1 block tag, 10
language fragments in `merge/plants2/`, plus `NOTES.md` and `TEST_OUTPUT.txt`.

## Verification

`PlantsGameTests` adds 13 tests in batch `plants2`:
1. `registrationsValuesAndShapes` - 20 block + 3 item registrations, exact strength/sound/light/
   material/push/tool/occlusion/collision/selection/random-tick/flammability/plant types/config default.
2. `deadAndFlowerSupport` - exact support sets, invalid soils, neighbor removal.
3. `flowerGrowthAndBonemeal` - weed growth/death, CD0/CD1 water/space rules, non-growing bonemeal
   duplication, random tick non-growth for foxglove.
4. `flowerAndDeadDrops` - dead plant no drops, flower self/CD1->CD0 drops normal and silk.
5. `tallPlantPlacementAndGrowth` - placement state, blocked placement, two halves, CD2->CD3->CD4,
   water/soil requirements, soil clearing, weed death on dead soil, CD2 survival on dead soil.
6. `tallPlantDropsAndCutting` - lower/upper drops, CD4 upper mustard willow 3-6, silk, cutting
   upper converts lower, survival top drop vs creative clear.
7. `reedsAndDeadAndColumnSupport` - water-only support, stick drops with fortune/silk, support
   loss no drop, collision/random tick.
8. `vineAppearanceSupportSlowAndShearing` - end-state variants 0/1/2/3, support loss no drop,
   entity slowdown/fall reset, shearing, harvest checks, loot.
9. `mushSupportShapeBonemealAndDrops` - sturdy/waste support, water rejection, shape, 0.4 bonemeal
   success for seeds 0..19, drops normal/silk, support loss.
10. `hugeMushroomGrowthPickAndDrops` - exact huge mushroom layers/gaps/overwriting, pick block ->
    mush, silk drops, 600-roll 0/1/2 drop distribution.
11. `mushSpreadTransposition` - scripted random source proving original transposed spread coordinates
    and 5th-candidate placement.
12. `recipesTagsAndMachines` - all 20 IDs in `hbm:plants2_mineable`, 20 loot tables loaded, all
    crafting/smelting/liquefactor/outgasser/crystallizer recipes and values.
13. `assetsAndLangFragments` - all blockstates, block/item model texture references, 10 locale
    fragments with 23 keys/English original names.

Clean-world verification: deleted `run/world`, ran `.\gradlew.bat build runGameTestServer
--console=plain`; **2023/2023 tests passed**, BUILD SUCCESSFUL in 8m 44s (see `TEST_OUTPUT.txt`).
Temporary files `plants2-compile.log` and `plants2_generate.py` were removed before finishing.
