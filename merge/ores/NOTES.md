# Ore pass – audit notes

Slice: `com.hbm.port.material.ore` (worktree `wt-ores`, project `port-1.20.1`).
Target: Minecraft 1.20.1 / Forge 47.4.29. Original: HBM 1.7.10 sources in `wt-ores/src/main/java/com/hbm`.

## What was added

Eight ore blocks, all of them original `ModBlocks` entries that the port did not have and whose
drop item (or the block itself, for the self-dropping ores) can be produced with material that
already exists in the port. Every ore keeps the original id, texture, hardness, blast resistance,
step sound (`stone`), the original harvest level 0 (no `setHarvestLevel` in 1.7.10, so any pickaxe
works – the port expresses this with `requiresCorrectToolForDrops()` plus the pickaxe tag), and the
original drop table through `data/hbm/loot_tables/blocks/<id>.json`.

| block | drop (normal) | fortune | hardness / resistance | smelting → XP | 1.7.10 source |
|---|---|---|---|---|---|
| `ore_uranium_scorched` | itself | self drop, no bonus | 5.0 / 10.0 | `hbm:ingot_uranium` → 6.0 | `ModBlocks` 1240, `BlockOutgas` |
| `ore_nether_uranium_scorched` | itself | self drop, no bonus | 0.4 / 10.0 | `hbm:ingot_uranium` → 12.0 | `ModBlocks` 1264 |
| `ore_gneiss_uranium_scorched` | itself | self drop, no bonus | 1.5 / 10.0 | `hbm:ingot_uranium` → 12.0 | `ModBlocks` 1278 |
| `ore_gneiss_iron` | itself | self drop, no bonus | 1.5 / 10.0 | `minecraft:iron_ingot` → 5.0 | `ModBlocks` 1275 |
| `ore_gneiss_gold` | itself | self drop, no bonus | 1.5 / 10.0 | `minecraft:gold_ingot` → 5.0 | `ModBlocks` 1276 |
| `ore_gneiss_uranium` | itself | self drop, no bonus | 1.5 / 10.0 | `hbm:ingot_uranium` → 12.0 | `ModBlocks` 1277 |
| `ore_gneiss_copper` | itself | self drop, no bonus | 1.5 / 10.0 | `hbm:ingot_copper` → 5.0 | `ModBlocks` 1279 |
| `ore_gneiss_asbestos` | `hbm:ingot_asbestos` ×1 | `minecraft:ore_drops` | 1.5 / 10.0 | none in 1.7.10 | `ModBlocks` 1280 |

`minecraft:ore_drops` is exactly the 1.7.10 `BlockOre.quantityDroppedWithBonus` formula
(`rand.nextInt(fortune + 2) - 1`, clamped at 0, `+1`, multiplied by the base count) and is only
used where the drop differs from the block, matching the original `allowFortune` behaviour.
Silk touch returns the ore block for every ore, like `canSilkHarvest` did.

Per ore the slice also ships the blockstate, the block and item model, the 16×16 texture copied
from `src/main/resources/assets/hbm/textures/blocks`, and the loot table. Nothing is drawn or
recoloured.

### Radiation

The original ores were `BlockOre`/`BlockOutgas`, not `BlockHazard`, so they never incremented chunk
radiation (they released radon gas, which the port has no gas system for). What they did have is
the `HazardRegistry` item value from `OreDictManager`'s `DictFrame.ore(...)` chain:
`material × HazardRegistry.ore (1.0)` – uranium 0.35, everything else 0. Those values are exposed
through the port's radiation API:

* `HazardRegistry.getBlockRadiation(block)` now strips the `nether_` / `gneiss_` / `depth_` /
  `sellafield_` location prefixes and the `_scorched` suffix before resolving the material, so
  `ore_gneiss_uranium_scorched` reads `0.35` instead of `0`.
* `OreDefinition.material()` keeps the 1.7.10 material name per ore and the game test asserts
  `HazardRegistry.getRadiation(new ItemStack(block))` against it.
* No ore is a `HazardBlock`: that would invent a chunk radiation source the original did not have.

### Ore tags

Only tags that already exist in the port (or in Forge's common tag set) are used:

* `forge:ores/uranium` (existing file) gains `ore_uranium_scorched`,
  `ore_nether_uranium_scorched`, `ore_gneiss_uranium`, `ore_gneiss_uranium_scorched`.
* `forge:ores/asbestos` (existing) gains `ore_gneiss_asbestos`.
* `forge:ores/copper` (existing, item and block) gains `ore_gneiss_copper`.
* `forge:ores/iron` and `forge:ores/gold` are Forge common tags that the hbm pack did not touch
  yet; one entry each (`ore_gneiss_iron`, `ore_gneiss_gold`). `replace: false`, so they merge with
  Forge's own file instead of shadowing it.
* No new material tag is invented. The 1.7.10 `oreIron` / `oreGold` names map to those two common
  tags; there is no `forge:ores/schrabidium` style tag because the material does not exist.

### Pickaxe tags (merge action)

`data/hbm/tags/blocks/ore_pickaxe.json` is the slice-local tag with all eight ores.
`data/minecraft/tags/blocks/mineable/pickaxe.json` got exactly one line, following the existing
`#hbm:deco_pickaxe` / `#hbm:oreproc_mineable` convention:

```json
    "#hbm:ore_pickaxe"
```

The merge has to keep that line; dropping it makes every added ore unharvestable
(`requiresCorrectToolForDrops()` without a pickaxe tag yields no drops).

## World generation

The original `HbmWorldGen.generateSurface` generates the schist ores with
`DungeonToolbox.generateOre(world, rand, i, j, veinCount, size, minHeight, variance, ore, ModBlocks.stone_gneiss)`,
i.e. `veinCount` attempts per chunk, `size` blocks per vein, `y = minHeight + rand.nextInt(variance)`.
`WorldConfig` holds the values; the numbers below are the config defaults that a fresh 1.7.10
install writes into its config file, which is also the convention the existing port ores use
(`ore_uranium` = 7 veins, matching `createConfigInt(..., 7)`).

| placed feature | host rock | dimension | vein count | vein size | height (inclusive) | biome modifier |
|---|---|---|---|---|---|---|
| `hbm:ore_gneiss_iron` | `hbm:stone_gneiss` | overworld | 25 | 6 | 30 – 39 | `data/hbm/forge/biome_modifier/gneiss_ores.json` → `#minecraft:is_overworld`, step `underground_ores` |
| `hbm:ore_gneiss_gold` | `hbm:stone_gneiss` | overworld | 10 | 6 | 30 – 39 | same |
| `hbm:ore_gneiss_uranium` | `hbm:stone_gneiss` | overworld | 21 (`uraniumSpawn 7 × 3`) | 6 | 30 – 39 | same |
| `hbm:ore_gneiss_copper` | `hbm:stone_gneiss` | overworld | 36 (`copperSpawn 12 × 3`) | 6 | 30 – 39 | same |
| `hbm:ore_gneiss_asbestos` | `hbm:stone_gneiss` | overworld | 6 (`asbestosSpawn 2 × 3`) | 6 | 30 – 39 | same |

The three scorched uranium ores have no world generation in the original either: they are the
product of the nuclear explosion conversion (`ExplosionNukeGeneric`, `RadBlock`), so no feature is
registered for them. That is why the slice has five features for eight ores.

**Known limitation (documented, not invented):** the schist stratum itself is generated by
`com.hbm.world.feature.SchistStratum`, a 1.7.10 `DecorateBiomeEvent.Pre` handler that carves a
Perlin-noise shell around `y = 30` out of `NoiseGeneratorPerlin(new Random(seed), 4)` with
`scale 0.01`, `threshold 5` and `range = (int)((n - threshold) * 3)`. That generator is not ported
(no `DecorateBiomeEvent`, and the 1.20 Perlin noise class is normalised differently, so the
threshold cannot be reused without inventing a new value). Consequently:

* `hbm:stone_gneiss` never occurs naturally in the current port, so the five configured features
  find no host rock and place nothing in a fresh world.
* The features, placement values and biome modifier are correct and registered; as soon as the
  stratum generator is ported, the ores start appearing with the original rates.
* `stone_gneiss` is obtainable in creative and as a decorative block, so the features do work on a
  hand-built schist layer (`/setblock` or a future stratum pass).

## Audit of every original ore block

Status `existing` = already registered before this pass (not touched). `added` = this pass.
`skipped` = no registration, reason given.

| original block | status | reason |
|---|---|---|
| `ore_uranium`, `ore_thorium`, `ore_titanium`, `ore_sulfur`, `ore_niter`, `ore_copper`, `ore_tungsten`, `ore_aluminium`, `ore_fluorite`, `ore_lead`, `ore_beryllium`, `ore_lignite`, `ore_asbestos`, `ore_cinnebar`, `ore_cobalt`, `ore_coltan`, `ore_oil`, `ore_oil_empty`, `ore_oil_sand`, `ore_tektite_osmiridium` | existing | already registered before this pass (unchanged) |
| `ore_nether_uranium`, `ore_nether_plutonium`, `ore_nether_tungsten`, `ore_nether_sulfur`, `ore_nether_cobalt` | existing | nether set already in the port |
| `ore_uranium_scorched`, `ore_nether_uranium_scorched`, `ore_gneiss_uranium_scorched` | added | drop is the block itself and the uranium smelting output exists |
| `ore_gneiss_iron`, `ore_gneiss_gold`, `ore_gneiss_uranium`, `ore_gneiss_copper`, `ore_gneiss_asbestos` | added | host rock `stone_gneiss` exists, iron/gold/copper/uranium/asbestos outputs exist |
| `ore_schrabidium`, `ore_nether_schrabidium`, `ore_gneiss_schrabidium` | skipped | no schrabidium material in the port (no `ingot_schrabidium`, no `block_schrabidium`) |
| `ore_rare`, `ore_gneiss_rare` | skipped | drop is `chunk_ore` with `EnumChunkType.RARE`; the port split the multi-item into `chunk_cryolite` only, there is no rare-earth chunk |
| `ore_australium` | skipped | australium material absent (`nugget_australium` is the original smelting output) |
| `ore_gneiss_lithium` | skipped | `ModItems.lithium` absent; the port only has `powder_lithium` (smelting output of this ore) |
| `ore_gneiss_gas` | skipped | drops itself, but its only use is the `FluidContainerRegistry` gas-shale entry (250 mB petroleum on right click); block-container behaviour is not ported |
| `ore_depth_cinnebar`, `ore_depth_borax`, `ore_depth_zirconium`, `ore_depth_nether_neodymium`, `ore_alexandrite`, `cluster_depth_iron`, `cluster_depth_titanium`, `cluster_depth_tungsten` | skipped | the depth band (`stone_depth` / `stone_depth_nether`, `DepthDeposit`) is not ported, so these deposits have no host rock; `ore_depth_zirconium` is additionally pinned absent by `ZirconiumGameTests` |
| `ore_nether_coal` | skipped | drops `coal_infernal`, which does not exist in the port |
| `ore_nether_smoldering` | skipped | drops `powder_fire`, which does not exist in the port |
| `ore_nether_fire` | skipped | 90 % `powder_fire` (absent), 10 % `ingot_phosphorus`; a partial drop table would change the original odds |
| `ore_tikite` | skipped | adding it activates the dormant SILEX `ore_tikite` recipe and changes `SilexGameTests`' pinned 28 active recipes; must be done together with the SILEX slice |
| `ore_meteor` | skipped | `BlockEnumMulti` with five `EnumMeteorType` metas (iron/copper/aluminium/rare-earth/cobalt) and per-meta smelting; the port has no metadata ore block, splitting it would invent ids |
| `ore_basalt` | skipped | same `BlockEnumMulti` problem (sulfur/fluorite/asbestos/volcanic gem/molysite) on top of per-meta top textures; `gem_volcanic` is also absent |
| `ore_sellafield_diamond`, `ore_sellafield_emerald`, `ore_sellafield_uranium_scorched`, `ore_sellafield_schrabidium`, `ore_sellafield_radgem` | skipped | `BlockSellafieldOre` needs the two-pass overlay renderer (`IBlockMultiPass`) and the fallout conversion that creates them; `gem_rad` is absent as well |
| `ore_bedrock`, `ore_bedrock_oil` | skipped | `BlockBedrockOreTE` / bedrock ore drilling system not ported (tile entity, drill interaction) |
| `ore_volcano` | skipped | `BlockFissure` is an unbreakable tile entity fluid source, not an ore |
| `cluster_iron`, `cluster_titanium`, `cluster_aluminium`, `cluster_copper` | skipped | out of scope for this pass: the task scopes the audit to the `ore_*` registrations of `ModBlocks`, and these are `cluster_*` crystal blocks (`BlockCluster`, drop `crystal_iron`/`crystal_titanium`/`crystal_aluminium`/`crystal_copper`, generated 4/2/3/4 veins × 6 at y 15-59/44/49/34 on stone). Their drops already exist, so the ore-processing slice can add them without new items; no file of this pass touches them. |

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1` after deleting `run/`:

```
========= 834 GAME TESTS COMPLETE ======================
All 834 required tests passed :)
BUILD SUCCESSFUL in 1m 28s
```

834 = the 825 tests that were already green plus the nine tests of `OreGameTests`
(registration/assets, drops and fortune, hardness/resistance/pickaxe tags, radiation values,
schist worldgen, smelting/blasting, ore tags, count table, documented skips). The console tail is in
`TEST_OUTPUT.txt`.

`documentedSkipsStayAbsent` pins the skipped ids from the audit table above. If a later slice ports
one of them (`ore_tikite` together with SILEX, the depth family together with the depth band, …),
remove it from `OreGameTests.ABSENT` at the same time – the pin exists to keep the audit honest, not
to forbid the content.

## Deviations from a literal copy

1. **`HazardRegistry` prefix handling** (`radiation/source/HazardRegistry.java`): the ore material
   is now resolved after stripping `nether_`, `gneiss_`, `depth_`, `sellafield_` and `_scorched`.
   Without it the new ids (and the five existing nether ores, which currently read 0) could not
   report the original `HazardRegistry` value. Ten lines, no behaviour change for `block_*` ids.
2. **Blasting recipes** are added next to the smelting ones (same output, same experience,
   100 ticks). 1.7.10 only had furnace smelting; the 1.20 furnace pair is the standard equivalent
   and the task asked for both. Recipe ids are `<result>_from_<ore>_from_blasting`.
3. **Loot tables**: self-dropping ores use the `survives_explosion` condition like the existing
   `ore_nether_uranium`; `ore_gneiss_asbestos` uses `minecraft:ore_drops` plus `explosion_decay`
   like the existing `ore_sulfur` table. The 1.7.10 `BlockOre` had no per-block explosion decay
   flag, so this follows the port's own ore loot convention.
4. **No XP drops on mining**: 1.7.10 `BlockOre` did not override `getExpDrop`, so the loot tables
   deliberately omit `set_count`-style XP functions; the original furnace experience is preserved
   on the smelting/blasting recipes instead.
5. **Existing worldgen values that the audit found wrong** (left untouched, the pass only adds
   missing ores): `ore_cinnebar` is generated with count 4 but `cinnebarSpawn` is 1;
   `ore_cobalt` with count 4 but `cobaltSpawn` is 2; `ore_asbestos` with count 4, which is the
   field initialiser, while `createConfigInt` defaults the value to 2. Their sizes and heights are
   correct. This pass uses the config defaults (2 for asbestos → 6 veins for the schist variant).

## Merge checklist

* `HbmPort` was **not** edited. The slice registers itself from `FMLConstructModEvent`
  (`OreRegistration.AutoRegistration`, mod-bus `@EventBusSubscriber`); if the merge prefers the
  explicit style, add `com.hbm.port.material.ore.OreRegistration.register(modBus);` next to the
  other `register(modBus)` calls – the guard makes it a no-op.
* Add `"#hbm:ore_pickaxe"` to `data/minecraft/tags/blocks/mineable/pickaxe.json` (already done in
  this worktree).
* Merge `merge/ores/lang_<code>.json` into `assets/hbm/lang/<code>.json`. The fragments are the
  original `tile.<id>.name` values; `fr_fr` falls back to en_US because `fr_FR.lang` has no
  gneiss/scorched entries, and `it_it`/`pl_pl` keep the English text that those original files
  already contained. `merge/ores/build_lang_fragments.py` regenerates the ten files from the 1.7.10
  lang sources (Python, UTF-8).
* Keep the `HazardRegistry` change (see deviation 1).
* No `HbmPort`, `MaterialGameTests`, existing lang JSON or original source was modified.
