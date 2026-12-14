# Depth stone and deposits - `stone_depth` / `stone_depth_nether` and `DepthDeposit`

Slice root: `com.hbm.port.block.depth` in `port-1.20.1`.

Original source of truth: `com.hbm.blocks.generic.BlockDepth` (unbreakable, resistance 10,
`IDepthRockTool` hardness 1/50), `BlockDepthOre` (drops/counts), `ModBlocks` lines 1290-1312
(`stone_depth`, `ore_depth_cinnebar`, `ore_depth_borax`, `stone_depth_nether`,
`ore_depth_nether_neodymium`), `com.hbm.world.feature.DepthDeposit` (the sphere body) and the
four calls in `com.hbm.lib.HbmWorldGen` (overworld lines 108/110, nether lines 529-530).
The three ores already exist in the port (`Ores2Registration`, with their loot tables);
this slice adds only their host strata and their worldgen.

`HbmPort.java`, the existing lang JSONs and the original 1.7.10 sources are untouched.
`DepthRegistration` self-registers from `FMLConstructModEvent` (the `EPressChamberRegistration`
pattern) because `HbmPort` is merge-owned; a later explicit
`DepthRegistration.register(modBus)` call there is harmless (guard). Lang keys are **not** in
the existing lang JSONs: they are in `merge/depthgen/lang_<code>.json` (10 locales) for the
merge step to fold in.

## Files

| File | Lines | Role |
|---|---|---|
| `src/main/java/com/hbm/port/block/depth/DepthRegistration.java` | 112 | `stone_depth`/`stone_depth_nether` blocks + items, `hbm:depth_deposit` feature type, the 4-entry deposit table, creative tab (natural blocks). |
| `src/main/java/com/hbm/port/block/depth/DepthDepositConfig.java` | 19 | Feature config record: `ore`, `filler`, `target`, `size`, `fill` (codec). |
| `src/main/java/com/hbm/port/block/depth/DepthDepositFeature.java` | 54 | Port of `DepthDeposit.generate`: sphere, `len + roll < size*fill` ore core, filler shell, target/bedrock only, y 1..126. |
| `src/main/java/com/hbm/port/block/depth/DepthGameTests.java` | 331 | 6 game tests (below). |
| `assets/hbm/blockstates/stone_depth{,_nether}.json` | 7+7 | cube_all variant. |
| `assets/hbm/models/block/stone_depth{,_nether}.json` | 6+6 | `cube_all`, texture `hbm:block/stone_depth{,_nether}`. |
| `assets/hbm/models/item/stone_depth{,_nether}.json` | 3+3 | parent block model. |
| `assets/hbm/textures/block/stone_depth{,_nether}.png` | binary | Copied byte-identical from the original `textures/blocks/` (sha256 verified). |
| `data/hbm/loot_tables/blocks/stone_depth{,_nether}.json` | 19+19 | Self drop, survives explosion. |
| `data/hbm/tags/blocks/depth_pickaxe.json` | 7 | Slice-local pickaxe tag with both strata (see deviations). |
| `data/hbm/worldgen/configured_feature/ore_depth_{cinnebar,borax,nether_neodymium,nether_neodymium_high}.json` | 10 each | `hbm:depth_deposit` configured features. |
| `data/hbm/worldgen/placed_feature/ore_depth_{cinnebar,borax,nether_neodymium,nether_neodymium_high}.json` | 38 each | rarity 16, in_square, random_offset 8, height band, biome. |
| `data/hbm/forge/biome_modifier/depth_ores_{overworld,nether}.json` | 9 each | `forge:add_features`, `underground_ores`. |
| `merge/depthgen/lang_<code>.json` (10) | 6 each | `block.hbm.stone_depth{,_nether}` (+ legacy `tile.*.name`) from the original lang files. |
| `merge/depthgen/pickaxe_entries.json` | 9 | Local-tag note for the merge step; shared pickaxe tag untouched. |
| `merge/depthgen/TEST_OUTPUT.txt`, `live.log`, this file | - | Verification record. |

Existing file edited (one, unavoidable - see deviations): `Ores2GameTests.java` (521 lines,
13 changed lines in the worldgen test plus one javadoc line).

## Block table

| Block | Original class/properties | Port |
|---|---|---|
| `hbm:stone_depth` | `BlockDepth` (`Material.rock`, `setBlockUnbreakable()`, resistance 10), texture `stone_depth` | `Block`, strength -1/10, stone sound, no correct-tool flag, self-drop loot, natural-blocks tab, `hbm:depth_pickaxe` local tag only |
| `hbm:stone_depth_nether` | same, texture `stone_depth_nether` | same |
| `hbm:ore_depth_cinnebar` (existing) | `BlockDepthOre`: unbreakable, drops `cinnebar` x2-4 (`2 + rand.nextInt(3)`) | unchanged, loot already in port |
| `hbm:ore_depth_borax` (existing) | drops `powder_borax` x1 | unchanged |
| `hbm:ore_depth_nether_neodymium` (existing) | drops `fragment_neodymium` x2-3 (`2 + rand.nextInt(2)`) | unchanged |

## Worldgen table

Original `DepthDeposit.generateCondition{Overworld,Nether}`: `rand.nextInt(chance) == 0`, centre
`x + rand.nextInt(16) + 8`, `yMin + rand.nextInt(yDev)`, sphere of `size` radius where
`len + rand.nextInt(2) < size*fill` is ore and the rest of the sphere is the filler stratum;
only `isReplaceableOreGen(genTarget)` or bedrock cells are replaced; cells with `y < 1 || y > 126`
are skipped. A vanilla `minecraft:ore` feature cannot express this (it replaces one target with
the ore only and never places the filler sphere), so the port ships a custom feature with the
original body.

| Deposit | Chance | Centre y | Size | Fill | Replaced | Ore core | Filler | Dim/biomes | Step |
|---|---|---|---|---|---|---|---|---|---|
| `hbm:ore_depth_cinnebar` | 1/16 (`rarity_filter 16`) | 0-2 (`uniform`) | 5 | 0.8 | `minecraft:stone`, bedrock | `ore_depth_cinnebar` | `stone_depth` | `#minecraft:is_overworld` | `underground_ores` |
| `hbm:ore_depth_borax` | 1/16 | 0-2 | 5 | 0.8 | `minecraft:stone`, bedrock | `ore_depth_borax` | `stone_depth` | overworld | `underground_ores` |
| `hbm:ore_depth_nether_neodymium` | 1/16 | 0-2 | 7 | 0.6 | `minecraft:netherrack`, bedrock | `ore_depth_nether_neodymium` | `stone_depth_nether` | `#minecraft:is_nether` | `underground_ores` |
| `hbm:ore_depth_nether_neodymium_high` | 1/16 | 125-127 (`uniform`) | 7 | 0.6 | netherrack, bedrock | same ore | same filler | nether | `underground_ores` |

Sphere cell counts for a fixed roll (`nextInt(2)` always the same value; ore = `len + roll <
size*fill`, filler = rest of sphere `len + roll <= size`):

| Size/fill | Roll 0 ore/filler | Roll 1 ore/filler |
|---|---|---|
| 5 / 0.8 | 251 / 264 | 93 / 164 |
| 7 / 0.6 | 305 / 1114 | 147 / 778 |

The game tests assert the roll-1 overworld count and the roll-0 nether count (each minus the two
cells the test deliberately makes air/dirt, which the original also leaves alone).

## Game tests (6, all in `DepthGameTests`)

| Test | Assertion |
|---|---|
| `stoneBlocksAreRegisteredWithOriginalDepthProperties` | Both ids, matching `BlockItem`, hardness -1, resistance 10, stone sound, no light, no correct-tool flag, local `hbm:depth_pickaxe` membership only, blockstate/model/item-model/texture/loot resources, self drop x1. |
| `depositsMatchTheOriginalCalls` | `hbm:depth_deposit` registered; all 4 configured features use it with the table's ore/filler/target/size/fill; all 4 placed features resolve them with rarity/in-square/offset/height/biome modifiers; placed + configured JSON values (chance 16, heights, size, fill) match. |
| `biomeModifiersAddDepositsToOverworldAndNether` | Runtime plains biome contains both overworld placed features and nether wastes contains both nether ones at `underground_ores`; both modifier JSONs name the right tag, features and step. |
| `overworldDepositPlacesOreCoreIntoStoneDepth` | Fixed roll 1 into a stone cube: 91 ore + 164 filler (93/164 sphere minus air/dirt cells), bedrock cell replaced, air/dirt untouched, nothing written outside y 1..126. |
| `netherDepositPlacesOreCoreIntoStoneDepthNether` | Fixed roll 0 into netherrack: 303 ore + 1114 filler, same untouched/out-of-range checks. |
| `depthOreDropsMatchTheOriginal` | Normal and fortune drops within original bounds: cinnebar 2-4, powder_borax 1, fragment_neodymium 2-3 (fortune `ore_drops` multiplier max x4). |

Deposit placement runs at world y=20 (same loaded column as the test structure): game-test
structures sit below y=0, where the original y>=1 guard would skip every cell.

## Deviations / what cannot be asserted

1. **`Ores2GameTests` was edited (13 lines) - the one unavoidable existing-test change.**
   Its worldgen test pinned this slice out: it failed if `hbm:stone_depth` was registered at
   all and if a placed feature existed under a depth ore id. Registering the blocks (the task)
   therefore made that test red with no other way to keep the suite green. The edit only
   updates that pin: depth ores are exempt from the "non-generating ore has a feature" loop
   (they now generate through `DepthRegistration`, not an `Ore2Definition` vein) and the host
   check is inverted to "host present". The `DEPTH_DEPOSITS` table assertion below it is
   unchanged. If the merge prefers its own wording, revert this hunk and apply the equivalent
   there - the suite cannot pass with the old pin and the new blocks together.
2. **No `IDepthRockTool` hardness.** Original `BlockDepth` returns hardness 1/50 when the held
   item is a depth-rock tool (`ItemToolAbility.rockBreaker`). The port has no such interface or
   tool, and the existing depth ores already omit it; both strata are plain unbreakable blocks.
   The `trait.tile.depth` tooltip is omitted for the same reason (no port block carries it).
3. **Centre x/z distribution.** Original centre is uniform `chunk + 8..23` per axis. The placed
   features use `in_square` + `random_offset xz_spread 8` (the hive-worldgen precedent), giving
   `chunk -8..23` with a centre-weighted distribution. The 1/16-per-chunk rate, heights and
   sphere are exact; exact columns are not.
4. **No config gates.** Original calls sit under `WorldConfig.overworldOre` / `netherOre`;
   the port has no equivalent config yet, so the deposits always generate.
5. **Bedrock adjacency is exact-block only.** The port replaces cells whose block is the target
   or `minecraft:bedrock` (the 1.7.10 `isReplaceableOreGen` default is block equality);
   blocks overriding that hook in 1.7.10 would differ, none apply to stone/netherrack/bedrock.
6. **High nether band truncates at y=126** (centre 127 places only cells y<=126), exactly like
   the original guard `j > 126`. Kept, not "fixed" to 127.
7. **RNG stream.** `java.util.Random` vs `RandomSource` sequences differ; rates/counts are the
   same, coordinates are not seed-identical.
8. **Other depth deposits not enabled.** `cluster_depth_iron/titanium/tungsten`,
   `ore_depth_zirconium`, `ore_alexandrite` and the `BedrockOre` filler uses of
   `stone_depth{,_nether}` are out of this task's scope (their blocks/systems are separate
   slices); registering the strata unblocks them without changing them.
9. **Pickaxe tag is slice-local only.** Both blocks are listed in `hbm:depth_pickaxe`
   (`data/hbm/tags/blocks/depth_pickaxe.json`, mirrored in `merge/depthgen/pickaxe_entries.json`)
   and deliberately **not** added to the shared `minecraft:mineable/pickaxe`: they are
   unbreakable (hardness -1, like the existing depth ores, which the ore tests pin out of the
   pickaxe tags), so a vanilla pickaxe entry would only misstate the original. If the merge
   wants a future depth-rock tool to key off the tag, add `"#hbm:depth_pickaxe"` to the shared
   file and update the one assertion in `stoneBlocksAreRegisteredWithOriginalDepthProperties`.
10. **French lang falls back to English** ("Depth Rock"), following the original `fr_FR.lang`,
    which has no `stone_depth` entry (the port's fr ore_depth entries do the same).

## Verification

From `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-depthgen\port-1.20.1`, after deleting
`run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (tail in `merge/depthgen/TEST_OUTPUT.txt`, full log in `merge/depthgen/live.log`):

```
[17:02:35] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1466 GAME TESTS COMPLETE ======================
[17:02:35] [Server thread/INFO] [minecraft/GameTestServer]: All 1466 required tests passed :)
...
BUILD SUCCESSFUL in 12m 59s
```

1466 = 1460 pre-existing + 6 new. No commit.
