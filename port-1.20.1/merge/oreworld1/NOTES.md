# oreworld1 — missing original ore blocks, worldgen and dependent recipe/branch wiring (1.7.10 -> 1.20.1)

Worktree `wt-oreworld1`, project `port-1.20.1`, base commit `b705f42b2`. No commit made. Originals read:
`blocks/ModBlocks.java` (ore entries), `blocks/generic/{BlockOre,BlockOutgas,BlockNetherCoal,BlockSmolder,BlockMeteorOre,BlockDepthOre,BlockFissure,BlockDragonProof,BlockBase}.java`,
`world/gen/terrain/{MapGenBedrockOil,MapGenBubble}.java`, `lib/{HbmWorldGen,HbmWorld}.java`, `world/feature/OilSpot.java`,
`tileentity/machine/oil/{TileEntityOilDrillBase,TileEntityMachineFrackingTower,TileEntityMachinePumpjack}.java`,
`tileentity/machine/TileEntityMachineHephaestus.java`, `blocks/bomb/BlockFissureBomb.java`,
`inventory/OreDictManager.java`, `inventory/recipes/{CentrifugeRecipes,CrystallizerRecipes,ShredderRecipes,SILEXRecipes,SmeltingRecipes}.java`,
`explosion/NukeEnvironmentalEffect.java`, `config/FalloutConfigJSON.java`, `main/MainRegistry.java` ignoreMappings, and all ten
original `.lang` files.

## Merge

- **`HbmPort.java` untouched.** New package `com.hbm.port.material.oreworld` (`OreWorldRegistration`) is a mod-bus
  `@Mod.EventBusSubscriber` and self-registers from `FMLConstructModEvent`; it also exposes the guarded
  `OreWorldRegistration.register(IEventBus)` entry point. Merge may add `OreWorldRegistration.register(modBus)` next to
  `OreRegistration.register(modBus)`, but no `HbmPort` edit is required. Extending `DepthRegistration` in place and adding
  `#hbm:oreworld_pickaxe` to `data/minecraft/tags/blocks/mineable/pickaxe.json` need no `HbmPort` change either.
- **Lang fragments:** `merge/oreworld1/lang_<code>.json` for the ten locales `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl,
  pt_br, ru_ru, uk_ua, zh_cn`; each contains the 10 `block.hbm.<id>` keys with the matching original `tile.<id>.name`
  value (en_US fallback where a locale lacks the key, e.g. fr_FR has only `ore_rare`, `ore_nether_fire`, `ore_tikite`).
  Existing `assets/hbm/lang/*.json` files were not edited.
- **Shared tag edit:** `data/minecraft/tags/blocks/mineable/pickaxe.json` appended `#hbm:oreworld_pickaxe` (6 breakable
  ores). `data/hbm/forge/biome_modifier/depth_ores_overworld.json` appended `hbm:ore_depth_zirconium`; three new modifiers
  `data/hbm/forge/biome_modifier/oreworld_ores_{overworld,nether,end}.json`. New item tags `forge:ores/rare_earth`
  (`ore_rare`, `ore_gneiss_rare`) and `forge:ores/zirconium` (`ore_depth_zirconium`).

## 1. Ore blocks (10 new ids; all `hbm:<id>` blocks + BlockItems, `MainRegistry.blockTab` -> `NATURAL_BLOCKS`)

All use `SoundType.STONE` (`Material.rock`). "Tool" = `requiresCorrectToolForDrops`; breakable ores are in
`hbm:oreworld_pickaxe` and vanilla `mineable/pickaxe`; depth/unbreakable blocks carry no pickaxe tag (matching earlier
depth/bedrock conventions). Light levels from `setLightLevel`: `ore_nether_coal` `10F/15F` -> 10; `ore_volcano` and
`ore_nether_smoldering` `1F` -> 15.

| id | original class | H / R | Light | Tool | Drop (normal / fortune) | Silk | Notes |
|---|---|---:|---:|---|---|---|---|
| `ore_rare` | `BlockOre` | 5 / 10 | 0 | yes | `chunk_rare` x1, `ore_drops` fortune multiplier | self | RAREEARTH ore dict -> `forge:ores/rare_earth`; neighbour oil swap |
| `ore_gneiss_rare` | `BlockOre` | 1.5 / 10 | 0 | yes | `chunk_rare` x1, `ore_drops` | self | same ore tag/swap |
| `ore_nether_coal` | `BlockNetherCoal` (`BlockOutgas`) | 0.4 / 10 | 10 | yes | `coal_infernal` x1, `ore_drops` | self | break replaces block with `gas_monoxide`; step sets fire 3 s; client flame/smoke particles; `randomTick=false,rate=5,onBreak=true,onNeighbour=false` |
| `ore_nether_smoldering` | `BlockSmolder` | 0.4 / 10 | 15 | yes | `powder_fire` x1, fortune ignored | self | step fire 3 s; client lava/flame particles above air |
| `ore_nether_fire` | `BlockOre` | 0.4 / 10 | 0 | yes | 10% `ingot_phosphorus` / 90% `powder_fire` x1, fortune multiplier | self | `random_chance 0.1` alternatives + `ore_drops`; oil swap |
| `ore_alexandrite` | `BlockDepthOre` -> `BlockDepth` | -1 / 10 | 0 | no | `gem_alexandrite` x1, fortune multiplier capped at 2 | self | `hbm:oreworld_cap_count` max 2 (original `quantityDroppedWithBonus` cap); yellow `trait.tile.depth` tooltip |
| `ore_depth_zirconium` | `BlockDepthOre` -> `BlockDepth` | -1 / 10 | 0 | no | `nugget_zirconium` x2..3, fortune multiplier | self | ZR ore dict -> `forge:ores/zirconium`; depth deposit feature; tooltip |
| `ore_bedrock_oil` | `BlockGeneric` `noMobSpawn` | -1 / 1,000,000 | 0 | no | self | self | unbreakable; both spawn predicates false (`NoSpawnBlock`) |
| `ore_volcano` | `BlockFissure` + `TileEntityFissure` | -1 / 1,000,000 | 15 | no | self | self | block state `crater`; random tick places `volcanic_lava_block` (false) / `rad_lava_block` (true) above when replaceable; BE id `tileentity_fissure`, 1,000 mB LAVA sender `TilePortShapes.around` |
| `ore_tikite` | `BlockDragonProof` -> `BlockGeneric` | 5 / 10 | 0 | yes | self | self | texture `ore_tikite_alt.png` byte-identical |

`BlockOre` `onNeighborBlockChange`: every `ore_oil_empty` below turns the ore into `ore_oil_empty` and the lower block into
`ore_oil` (`OreWorldBlock`, used by the three `BlockOre` ores; `BlockNetherCoal`/`BlockSmolder` do not inherit it, matching
the original overrides). `ore_alexandrite`/`ore_depth_zirconium` are registered by this slice (not by
`Ores2Registration`/`ZirconiumRegistration`); their tooltips and unbreakable flags follow `BlockDepth`. The eight legacy
`ore_meteor_*` names (lead/lithium/starmetal/sulfur/thorium/titanium/tungsten/uranium) are lang-only ids in
`MainRegistry.ignoreMappings`; the real `BlockMeteorOre` has only the five `EnumMeteorType` variants
(iron/copper/aluminium/rareearth/cobalt), all five already ported by `Ores2Registration`/`Ores2GameTests`. The other legacy
lang-only ids (`ore_coal_oil`, `ore_coal_oil_burning`, `ore_daffergon`, `ore_reiium`, `ore_unobtainium`,
`ore_verticium`, `ore_weidanium`, `ore_bedrock_coltan`) have no `ModBlocks` entry and stay absent.

Textures copied byte-identically from `src/main/resources/assets/hbm/textures/blocks/`: `ore_rare.png`,
`ore_gneiss_rare.png`, `ore_nether_coal.png` + `.mcmeta`, `ore_nether_smoldering.png`, `ore_nether_fire.png`,
`ore_alexandrite.png`, `ore_depth_zirconium.png`, `ore_bedrock_oil.png`, `ore_tikite_alt.png`, `molten_overlay.png` +
`.mcmeta`. Models/blockstates/item models/loot tables follow existing port cube_all conventions. `ore_volcano` uses a
single layered cube model (bedrock base + `molten_overlay` overlay) because the 1.7.10 two-pass multipass renderer has no
1.20 cube-model equivalent (documented deviation; client rendering unverified). `ore_tikite` model references
`hbm:block/ore_tikite_alt`, matching `ore_oil_sand`'s alt-texture convention.

## 2. World generation (exact original calls; `HbmWorldGen` + `MapGenBedrockOil` + depth deposit)

| feature id | original | host | size | placement | biome modifier |
|---|---|---|---:|---|---|
| `hbm:ore_rare` | `generateOre(..., rareSpawn=6, 5, 5, 20, ore_rare)` | `minecraft:stone` | 5 | count 6, in_square, Y 5..24 | `oreworld_ores_overworld` |
| `hbm:ore_gneiss_rare` | `generateOre(..., rareSpawn=6, 6, 30, 10, ore_gneiss_rare, stone_gneiss)` | `hbm:stone_gneiss` | 6 | count 6, in_square, Y 30..39 | same |
| `hbm:ore_alexandrite` | gate `rand.nextInt(alexandriteSpawn=100)==0`, `generateOre(..., 1, 3, 10, 5, ore_alexandrite)` | `minecraft:stone` | 3 | rarity 100, count 1, in_square, Y 10..14 | same |
| `hbm:ore_nether_fire` | `generateOre(..., netherPhosphorusSpawn=24, 6, 0, 127, ore_nether_fire, netherrack)` | `minecraft:netherrack` | 6 | count 24, in_square, Y 0..126 | `oreworld_ores_nether` |
| `hbm:ore_nether_coal` | `generateOre(..., netherCoalSpawn=8, 32, 16, 96, ore_nether_coal, netherrack)` | `minecraft:netherrack` | 32 | count 8, in_square, Y 16..111 | same |
| `hbm:ore_tikite` | `generateOre(..., endTikiteSpawn=8, 6, 0, 127, ore_tikite, end_stone)` | `minecraft:end_stone` | 6 | count 8, in_square, Y 0..126 | `oreworld_ores_end` (`#minecraft:is_end`) |
| `hbm:ore_depth_zirconium` | `DepthDeposit.generateConditionOverworld(..., 0, 3, j, 5, 0.8D, ore_depth_zirconium, rand, 16)` | `depth_deposit` (stone target, `stone_depth` filler) | 5 | rarity 16, in_square, random_offset 8, Y 0..2 | `depth_ores_overworld` + `DepositRegistration.DEPOSITS` |
| `hbm:ore_nether_smoldering` | `HbmWorldGen.generateNether` 30-column loop | `netherrack` -> air above | — | custom feature; biome-only placement | `oreworld_ores_nether` |
| `hbm:ore_bedrock_oil` | `MapGenBedrockOil(WorldConfig.bedrockOilSpawn=200)`, range 4 | stone/bedrock Y 0..4 + surface damage | — | custom feature once per chunk (in_square, biome) | `oreworld_ores_overworld` |

- `SmolderingFeature` reproduces the exact loop: 30 attempts, `x = chunkMinX + rand.nextInt(16)`, `z = chunkMinZ +
  rand.nextInt(16)`, `d = 16 + rand.nextInt(96)`, `y = d-5..d`, requiring air above and netherrack at `y`.
- `BedrockOilFeature` reproduces `MapGenBase.func_151539_a` + `MapGenBedrockOil`: world-seed RNG draws two multiplier
  longs; 9x9 source chunk region, per-source `Random(sourceX*mulX ^ sourceZ*mulZ ^ worldSeed)`, roll
  `nextInt(200)==198`, node `|x|<5 && |z|<5 && |x|+|y|+|z|<=6` in Y 0..4 on stone/bedrock, and the 50-sample Gaussian
  surface damage (`rx = (int)(rand.nextGaussian()*5) - xCoord`, oily/dead dirt 1/10, `plant_flower_cd0` at 1/50 when
  `oy==0`, dead plant 1/20 with random subtype 0..4, red/normal dirty sand, cracked stone). Tests use the static
  `generate(level, chunkX, chunkZ, worldSeed)` for deterministic repeated-seed equality.
- Deviations: 1.20 feature RNG replaces the 1.7.10 per-chunk Random (seed values differ); `MapGenBedrockOil`'s block-array
  writes are performed against live chunk block states at feature time (stone/bedrock/air/opaque checks equivalent);
  `WorldConfig` switches (`overworldOre`, `netherOre`, `endOre`) are unconditional in the port like other existing ore
  modifiers; `fallout`/`NukeEnvironmentalEffect` end_stone->`ore_tikite` conversion and `FalloutConfigJSON` entries are not
  ported (that conversion system is absent from the port, documented in `nukes/FalloutRain` notes); `ItemSurveyScanner`/
  `ItemModLens` oil references belong to unported tools. `ore_depth_zirconium` uses the port's absolute Y 0..2 band like
  the existing depth deposits. Depth deposit table grows 4 -> 5 and the existing depth test was updated accordingly.
- Meteor mechanics: the five real `ore_meteor_*` blocks were already ported; nothing new is needed for the eight legacy
  lang-only ids (documented above). `NukeEnvironmentalEffect`/`FalloutConfigJSON` remain outside this port state.

## 3. Wired branches and recipes (exact original values)

- **Fracking tower `FrackingTowerEntity`:** `canSuckBlock` now accepts `ore_bedrock_oil`; `suckRec` treats `ore_oil` and
  `ore_bedrock_oil` as deposit hits. `onSuck`: `ore_oil` -> +1,000 OIL, +100..500 GAS, 2% `ore_oil_empty` drain;
  `ore_bedrock_oil` -> +100 OIL, +10..50 GAS, no drain; both clamp to 64,000, subtract 10 FRACKSOL and run the 75-block
  10-spot `OilSpot`. Constants `OIL_PER_BEDROCK_DEPOSIT=100` and `GAS_PER_BEDROCK_DEPOSIT_{MIN,MAX}=10/50` were already
  present and are now live. Real tick test drives 20 ticks to drill and asserts the branch values.
- **Pumpjack `PumpjackEntity`:** `suckRec` adds `ore_bedrock_oil` as a terminal deposit hit; `doSuck` still only drains
  `ore_oil` (original base class, never overridden by pumpjack), so an empty-deposit flood fill stops on bedrock oil with
  no yield and direct bedrock oil is not a `canSuckBlock` candidate (resistance prevents drilling).
- **Fissure bomb `BlockFissureBomb`:** now public class + public `convert`; existing optional lookups resolve so
  `ore_bedrock -> ore_volcano` and `ore_bedrock_oil -> bedrock` in the 11^3 scan. Original `crater ? 1 : 0` metadata reads
  `BiomeGenCraterBase`, absent in the port, so the vent uses its default `crater=false` state; the lava-type branch is
  preserved through the block state and tested directly. `ore_volcano` tick and `FissureEntity` (1,000 mB LAVA refill
  every tick, `TilePortShapes.around`, `getAllTanks`/`getSendingTanks`, `canConnect` LAVA) are live. `MachineEntity.scan`
  already resolves `ore_volcano` (300 heat, 3x multiplier for 20 ticks); dedicated test verifies 900 then 300.
- **SILEX `SilexRecipes`:** `ore_tikite` row activates automatically (`900/100 UV`, outputs `powder_plutonium` w2,
  `powder_cobalt` w3, `powder_niobium` w3, `powder_nitan_mix` w2, total weight 10). Counts 294 ported / 295 examined /
  1 skipped -> **295 / 295 / 0**; skip reasons empty.
- **Centrifuge (149 -> 152, +3):** `centrifuge_rareearth_ore` (`forge:ores/rare_earth` -> `powder_desh_mix` 1,
  `nugget_zirconium` 1, `nugget_zirconium` 1, `gravel` 1); `centrifuge_ore_tikite` (`ore_tikite` ->
  `powder_plutonium` 1, `powder_cobalt` 2, `powder_niobium` 2, `end_stone` 1); `centrifuge_ore_nether_fire` (`ore_nether_fire`
  -> `blaze_powder` 2, `powder_fire` 2, `ingot_phosphorus` 1, `netherrack` 1).
- **Crystallizer (283 -> 286, +3):** `rareearth_ore_to_crystal_rare` (`forge:ores/rare_earth`, SULFURIC_ACID 500 ->
  `crystal_rare`, 600 t, 0.05); `nether_fire_ore_to_crystal_phosphorus` (`ore_nether_fire`, PEROXIDE 500 ->
  `crystal_phosphorus`, 600 t, 0.05); `tikite_ore_to_crystal_trixite` (`ore_tikite`, SULFURIC_ACID 500 ->
  `crystal_trixite`, 600 t, 0.05).
- **Shredder (135 -> 139, +4):** `ore_nether_fire -> powder_fire` 6; `ore_rare -> powder_desh_mix` 1;
  `crystal_rare -> powder_desh_mix` 2; `crystal_trixite -> powder_plutonium` 6. (`ore_gneiss_rare` has no shredder row in
  the original; test rejects one.)
- Smelting: original `SmeltingRecipes` has no entries for these ten ores; no smelting JSON added. Crafting: no original
  crafting recipes use these ores outside the recipe tables above. Ore dict: `ore_rare`/`ore_gneiss_rare` in
  `forge:ores/rare_earth`, `ore_depth_zirconium` in `forge:ores/zirconium`. Dead/letter-only compat rows (PUREX
  naquadria, cyclotron phosphorus, certus quartz, scrap-like families) remain documented absent.

## 4. Count / assertion updates (including pre-existing stale base tests)

| File | Change |
|---|---|
| `SilexGameTests` | ported 294 -> 295, skipped 1 -> 0, skipped reasons empty, entries 294 -> 295 |
| `RbmkPelletGameTests` | ported/examined/entries 294/295/294 -> 295/295/295, skipped 1 -> 0, reasons empty; `ore_tikite` row loaded test |
| `OreProc2GameTests` | centrifuge 149 -> 152, crystallizer 283 -> 286; old absent blocks/recipes inverted to registered/loaded |
| `Bedrock1GameTests` | centrifuge 149 -> 152, crystallizer 283 -> 286, shredder 135 -> 139 |
| `Recipes2bGameTests` | crystallizer 283 -> 286 |
| `OreProcGameTests` | crystallizer 283 -> 286 |
| `DepthGameTests` | depth deposits 4 -> 5, expected modifier feature list adds `ore_depth_zirconium` |
| `OreGameTests` | ABSENT list replaced by 16 legacy lang-only ids; checks legacy absence; nine former skips are now registered by oreworld |
| `Ores2GameTests` | SKIPPED list replaced by legacy lang-only ids; former skipped ore blocks and `ore_depth_zirconium` asserted present |
| `ZirconiumGameTests` | absent list `ore_zirconium`, `plate_zirconium`; `ore_depth_zirconium` asserted present; rejects recipes for `ore_zirconium` only |
| `Loot2GameTests` (pre-existing stale at base) | lang fragment test now compares merged lang file values (matches later main fix); press total 25 -> 36 (FLAT 7/PLATE 13/WIRE 11/CIRCUIT 1/C9 2/C50 2) |
| `RecipeUnblock1GameTests` (pre-existing stale at base) | removed now-registered loot2 stamps (`stamp_9/50`, `stamp_desh_9/50`) from still-absent list; asserts they exist and keeps the five still-absent items |

Base run at `b705f42b2` also showed three pre-existing failures (`assetsmodelsandlangfragments`, `craftingrecipesmatchoriginal`,
`anvilstillblockedrowsstayabsent`) caused by merged-loot2/recipeunblock1 integration staleness, not by this slice; the table
above records the minimal honest corrections required for the suite to pass.

## 5. Tests and verification

New batch `oreworld1` (11 tests):
- `OreWorldGameTests` (`src/main/java/com/hbm/port/material/oreworld/OreWorldGameTests.java`, 10 tests): registration,
  properties, tags, assets/hash equality, tooltips/no-spawn, lang fragments; drops/fortune/silk/neighbour swap/gas on
  break; feature definitions + biome modifiers; host-gated ore placement + depth deposit; deterministic smoldering and
  bedrock-oil generation; fracking bedrock branch + pumpjack interactions; fissure bomb conversion + volcano tick/lava
  sender; SILEX ore_tikite row + counts; centrifuge/crystallizer/shredder new rows + counts; remaining skips/legacy ids.
- `OreWorldHeatGameTests` (`src/main/java/com/hbm/port/block/machines5/OreWorldHeatGameTests.java`, 1 test, same
  package as `MachineEntity`): Hephaestus 300 heat tripled to 900 then 300 after 20 ticks.

Command: deleted `run/world`, then `.\\gradlew.bat build runGameTestServer --console=plain`. Final run:
**All 2581 required tests passed** (`BUILD SUCCESSFUL in 10m 29s`), including all 11 new tests and the 3 corrected
pre-existing stale assertions. Full console log: `merge/oreworld1/TEST_OUTPUT.txt`. Temporary helper scripts/logs were
removed from the workspace. No commit made; `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals and
all unrelated tests except the three stale base assertions above were untouched. Client rendering remains unverified
(dedicated-server suite only).

## File inventory

New Java (12 files, 1,899 lines):

| File | Lines |
|---|---:|
| `port/material/oreworld/OreWorldGameTests.java` | 1104 |
| `port/material/oreworld/OreWorldRegistration.java` | 187 |
| `port/material/oreworld/BedrockOilFeature.java` | 164 |
| `port/material/oreworld/FissureBlock.java` | 69 |
| `port/material/oreworld/FissureEntity.java` | 67 |
| `port/material/oreworld/NetherCoalBlock.java` | 62 |
| `port/material/oreworld/SmolderingFeature.java` | 56 |
| `port/material/oreworld/OreCapCountFunction.java` | 51 |
| `port/material/oreworld/SmolderingBlock.java` | 37 |
| `port/material/oreworld/OreWorldBlock.java` | 30 |
| `port/material/oreworld/DepthOreBlock.java` | 27 |
| `port/block/machines5/OreWorldHeatGameTests.java` | 45 |

New resources: 10 blockstates, 10 block models, 10 item models, 10 loot tables, 9 configured features, 9 placed features
(8 new ore/feature pairs plus the new `ore_depth_zirconium` deposit), 3 biome modifiers, 10 recipe JSONs (3 centrifuge +
3 crystallizer + 4 shredder), 3 tags (2 forge item tags + local pickaxe tag), 12 textures/metadata, and 10 lang fragments.
Modified Java: `BlockFissureBomb`, `DepthRegistration`, `FrackingTowerEntity`,
`PumpjackEntity`, `SilexRecipes`, and the test files listed in the table above. Modified shared resources:
`minecraft/tags/blocks/mineable/pickaxe.json`, `forge/biome_modifier/depth_ores_overworld.json`.
