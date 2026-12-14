# Geology 1 — Forge 1.20.1

`GeologyRegistration` subscribes to `FMLConstructModEvent` in this worktree. The merge can call `register(IEventBus)` directly. The guard prevents duplicate registrations. Merge the ten `lang_*.json` fragments into their respective locales. French lacks twelve block names and several supporting strings. Italian and Polish lack the booklet name. Those keys use the original English text.

## Blocks

Values come from `ModBlocks` and `blocks/generic` in 1.7.10. Each row uses stone sound and its own block ID as the texture stem except `block_meteor_treasure`, which explicitly selects `meteor_treasure.png`. All 13 have one state. None uses `BlockEnumMulti`, a right-click handler, a special explosion callback or ore-dictionary drop selection.

| ID | Original class | Hardness | Resistance | Normal loot | Fortune |
|---|---|---:|---:|---|---|
| cluster_aluminium | BlockCluster | 5 | 15 | 1 crystal_aluminium | ignored |
| cluster_copper | BlockCluster | 5 | 15 | 1 crystal_copper | ignored |
| cluster_iron | BlockCluster | 5 | 15 | 1 crystal_iron | ignored |
| cluster_titanium | BlockCluster | 5 | 15 | 1 crystal_titanium | ignored |
| cluster_depth_iron | BlockDepthOre | -1 | 10 | 1 crystal_iron | ore multiplier |
| cluster_depth_titanium | BlockDepthOre | -1 | 10 | 1 crystal_titanium | ore multiplier |
| cluster_depth_tungsten | BlockDepthOre | -1 | 10 | 1 crystal_tungsten | ore multiplier |
| depth_brick | BlockDepth | -1 | 10 | 1 self | ignored |
| depth_dnt | BlockDepth | -1 | 60000 | 1 self | ignored |
| depth_nether_brick | BlockDepth | -1 | 10 | 1 self | ignored |
| depth_nether_tiles | BlockDepth | -1 | 10 | 1 self | ignored |
| depth_tiles | BlockDepth | -1 | 10 | 1 self | ignored |
| block_meteor_treasure | BlockMeteoriteTreasure | 15 | 360 | 1–3 independent weighted rolls | ignored |

`minecraft:ore_drops` implements `1 + max(0, nextInt(fortune + 2) - 1)`. Silk Touch returns the block where harvesting is possible. Ordinary single drops use `survives_explosion`. Depth crystals use the existing depth ore `explosion_decay` convention. Meteor stacks also use `explosion_decay` (per item in modern loot rather than the legacy per-stack explosion check).

The eight depth blocks follow `DepthRegistration` with unbreakable hardness and no correct-tool flag. They retain the yellow `trait.tile.depth` tooltip. The original `IDepthRockTool.canBreakRock` exception granting 1/50 progress has no port counterpart. DNT reinforcement changes resistance only. All IDs are listed in `hbm:geology_mineable`. The five breakable rocks require a pickaxe action without a tier threshold. Include those five in the shared vanilla pickaxe tag at merge for vanilla tool speed.

## Meteor pool and dependencies

`ItemPoolsSingle.POOL_METEORITE_TREASURE` and `ItemPool.getStack` select with replacement and inclusive counts. Each row gives the weight per entry.

| Weight | Count | Entries |
|---:|---:|---|
| 10 | 1 | cobalt_pickaxe |
| 10 | 1–16 | ingot_zirconium, ingot_niobium, ingot_cobalt, ingot_boron |
| 5 | 1 | ingot_starmetal, serum, heart_piece, scrumpy, launch_code_piece, egg_glyphid |
| 10 | 1–4 | crystal_gold |
| 10 | 4–8 | circuit_vacuum_tube |
| 10 | 2–4 | circuit_chip |
| 25 | 16–32 | definitelyfood |
| 10 | 1–3 | crate_can |
| 10 | 1–2 | pill_herbal |
| 1 | 1 | gem_alexandrite, blueprint_folder_discover |

Seven rewards lacked registrations here. This slice supplies their dropped item forms and models to retain all weights. Hand off those registrations when merging full implementations. `crate_can` has the crate model without placement or contents. `serum`, `heart_piece` and `scrumpy` lack armor effects. `ingot_starmetal` uses meta 0. `gem_alexandrite` uses the original PNG and animation metadata without the custom sprite code. `blueprint_folder_discover` maps meta 1 to its own ID and icon without blueprint discovery. The two circuit metadata values resolve to existing port IDs.

## Generation

The three `HbmWorldGen` calls use the existing `hbm:depth_deposit` with radius 5, fill 0.6, stone target, `stone_depth` filler, Y 0–2 and +8 X/Z offset. Iron uses 1/24 and titanium and tungsten each use 1/32. A separate Overworld biome modifier adds these at `underground_ores`. As in the depth slice, datapack placement uses the enabled defaults without the legacy `WorldConfig.overworldOre` switch. The feature preserves the original stone/bedrock check and Y 1–126 cell guard, which limits replacement near modern deepslate.

Skipped the separate ordinary `DungeonToolbox.generateOre` calls and `Meteorite` structure distribution. The original cluster calls use size 6, start 15 and respective default attempts/deviations of iron 4/45, titanium 2/30, aluminium 3/35 and copper 4/20.

## Verification

`GeologyGameTests` adds nine tests covering registrations, tags, mining, strength, models, drops, Fortune, Silk Touch, the complete meteor pool and depth features. `TEST_OUTPUT.txt` records the clean-world Gradle run. All 22 PNGs were compared byte-for-byte against the original assets.
