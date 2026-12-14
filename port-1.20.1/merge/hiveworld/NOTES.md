# Glyphid hive worldgen - `GlyphidHive` (114) as a 1.20.1 placed feature

Slice root: `com.hbm.port.worldgen.hive` in `port-1.20.1`.

Original source of truth: `com.hbm.world.feature.GlyphidHive` (the 11 x 11 x 5 schematic and
`generateSmall`), the hive branch of `com.hbm.lib.HbmWorldGen.generateSurface`, `MobConfig`
(`enableHives = true`, `hiveSpawn = 256`) and `LootGenerator.lootBones` / `lootGlyphidHive`.

The hive blocks, the spawner block entity, the glyphid entities and the scout-built hive are
already in the port and were **not** modified. This slice only adds the feature type, the
configured/placed feature JSON and the biome modifier, and delegates the layout to the existing
`com.hbm.port.block.glyphid.GlyphidHive.generateSmall`.

## Files

| File | Role |
|---|---|
| `src/main/java/com/hbm/port/worldgen/hive/GlyphidHiveFeature.java` | `Feature<NoneFeatureConfiguration>`: the original infected roll, the 3-above/1-below ground search, then `GlyphidHive.generateSmall`. |
| `src/main/java/com/hbm/port/worldgen/hive/HiveWorldgen.java` | Registers `hbm:glyphid_hive` in `Registries.FEATURE` from a mod-bus `@Mod.EventBusSubscriber`, because `HbmPort.java` is owned by the merge step. |
| `src/main/java/com/hbm/port/worldgen/hive/HiveWorldgenGameTests.java` | 7 game tests. |
| `src/main/resources/data/hbm/worldgen/configured_feature/glyphid_hive.json` | `hbm:glyphid_hive` configured feature, empty config. |
| `src/main/resources/data/hbm/worldgen/placed_feature/glyphid_hive.json` | Rarity, in-square, +8 offset, heightmap, biome filter. |
| `src/main/resources/data/hbm/forge/biome_modifier/hive_worldgen.json` | `forge:add_features` for `#minecraft:is_overworld`, `surface_structures`. |

`HbmPort.java`, the existing glyphid blocks/entities, the lang JSONs, `MaterialGameTests.java`,
recipes and the original 1.7.10 sources are untouched. No new lang keys, no new blocks or items.

## Worldgen table

| Property | Original 1.7.10 | Port 1.20.1 |
|---|---|---|
| Feature type | none (direct call) | `hbm:glyphid_hive` (`GlyphidHiveFeature`) |
| Configured feature | none | `hbm:glyphid_hive`, `config: {}` |
| Placed feature | none | `hbm:glyphid_hive` |
| Rarity | `MobConfig.enableHives` + `rand.nextInt(256) == 0` | `minecraft:rarity_filter`, `chance: 256` |
| Placement x/z | `chunkX * 16 + rand.nextInt(16) + 8` | `minecraft:in_square` then `minecraft:random_offset`, `xz_spread = 8` |
| Surface y | `world.getHeightValue(x, z)` | `minecraft:heightmap`, `WORLD_SURFACE_WG` |
| Ground search | `for(k = 3; k >= -1; k--)` first `isNormalCube()` at `y - 1 + k`, build at `y + k` | same loop and offsets; `state.isSolidRender(level, pos)` |
| Dimension | overworld (`dimensionId == 0`) | `#minecraft:is_overworld` |
| Biome gate | none (every overworld biome) | `#minecraft:is_overworld` |
| Generation step | `IWorldGenerator`, during chunk population after decoration | `surface_structures` |
| Infection roll | `rand.nextInt(10) == 0` | `random.nextInt(10) == 0` |
| Loot flag | `loot = true` | `loot = true` passed to `generateSmall` |
| Structure | 11 x 11 x 5, layers read `[4 - j]`, offsets `-5 / -2` | identical; existing `SCHEMATIC_SMALL` and `generateSmall` |

### Block mapping and exact cell counts

| Schematic cell | Original | Port | Cells |
|---|---|---|---|
| 1 | `glyphid_base` (meta 0/1) | `glyphid_base` / `glyphid_base_infested` | 199 |
| 2 | `glyphid_spawner` on `rand.nextInt(3) == 0`, else base | same roll, variant spawner / variant base | 21 |
| 3 | `skull` (1/3), `deco_loot` + bones (1/3), `deco_loot` + hive loot (1/3) | skeleton skull on `rand.nextInt(3) == 0`, else variant base | 9 |
| 0 | untouched | untouched | 376 |

Total solid cells: **229** (199 wall + 21 spawner candidates + 9 nest cells). The fixed-roll game
tests assert 199 base / 21 spawner / 9 skull, and 229 base / 0 spawner / 0 skull on the opposite
roll; the infested test asserts the same 199 / 21 counts against the `_infested` ids.

## Game tests (7)

| Test | Assertion |
|---|---|
| `featureAndDatapackEntriesAreRegistered` | `BuiltInRegistries.FEATURE` holds `HiveWorldgen.GLYPHID_HIVE`; the configured feature uses that type; the placed feature points at it; modifier order is rarity, in-square, random offset, heightmap, biome. |
| `placedFeatureKeepsTheOriginalRarityOffsetAndHeightRule` | Reads the placed and configured JSON from the classpath: rarity `256`, `in_square`, `xz_spread = 8`, `y_spread = 0`, `WORLD_SURFACE_WG`, biome filter. |
| `biomeModifierAddsTheHiveToTheOverworld` | The actual biome at the test position contains the placed feature in `SURFACE_STRUCTURES`; the modifier JSON names `#minecraft:is_overworld`, `hbm:glyphid_hive`, `surface_structures`. |
| `hiveBuildsTheExactSchematicAndCounts` | Builds a stone/air platform, calls `placeHive`, checks every one of the 605 cells against `SCHEMATIC_SMALL[4 - j][i][k]`: 199 base, 21 spawner, 9 skull, all 376 non-schematic cells untouched. |
| `missedSpawnerAndNestRollsFallBackToHiveWall` | With the opposite fixed roll, all 229 solid cells are `glyphid_base`, no spawners, no skulls. |
| `infectedHivesUseTheInfestedBlockSet` | With the infected roll, 199 `glyphid_base_infested` and 21 `glyphid_spawner_infested`. |
| `groundSearchUsesTheOriginalThreeAboveOneBelowRule` | k = 0 builds on the block below the surface; ground two below shifts the hive down one; water is not treated as a normal cube; no normal cube in the whole 5-block search builds nothing. |

The tests use a `FixedRandom` implementation of `RandomSource` (rolls 0 and 2, infected 0 and 5),
so both ends of every branch are exact instead of seed-dependent.

## Deviations / what cannot be asserted

1. **Nest loot is not ported.** `deco_loot`, `TileEntityLoot`, `LootGenerator.lootBones` and
   `lootGlyphidHive` do not exist in the port. The existing `GlyphidHive.generateSmall` (used by
   the scout-built hive) substitutes the hive wall for both loot outcomes; worldgen uses that same
   method, so the 2/3 non-skull nest cells become `glyphid_base` (or `_infested`). This is the one
   intentional content reduction and cannot be asserted further without adding a loot block, which
   requirement 3 forbids.
2. **No config system.** `MobConfig.enableHives` and `hiveSpawn` have no port equivalent yet; the
   runtime defaults (`true`, `256`) are constants (`GlyphidHiveFeature.INFECTED_ONE_IN`,
   `RARITY_CHUNKS`). Hives cannot be disabled or re-rated in-game.
3. **Map-features gate.** The original also required `enableDungeons` / the world's
   `isMapFeaturesEnabled`. A datapack placed feature has no per-world equivalent, so the hive is
   tied only to the biome modifier.
4. **Modded dimensions.** The original's `switch` default ran `generateSurface` (and therefore
   hives) in modded dimensions when `GeneralConfig.enableMDOres` was on. The port adds the hive to
   `#minecraft:is_overworld` only; the Nether and End were excluded in the original too.
5. **Generation step.** The original `IWorldGenerator` ran at the end of chunk population, after
   vanilla decoration. `surface_structures` is the closest named 1.20.1 step; trees only replace
   air/replaceable blocks in 1.20.1, so they cannot overwrite the hive shell, but hives may end up
   under canopies rather than after them.
6. **`isNormalCube` to `isSolidRender`.** Both test "opaque full cube"; a modded block with an
   unusual `canOcclude`/collision shape could classify differently. Vanilla terrain behaves the
   same.
7. **Heightmap timing and predicate.** `WORLD_SURFACE_WG` is the worldgen-time surface height;
   1.7.10's `getHeightValue` read the live chunk heightmap, which ignored light-transparent
   non-air blocks such as torches or glass. `WORLD_SURFACE_WG` counts every non-air block, so a
   column topped by a torch or glass can resolve one block higher. This is the standard 1.20.1
   equivalent and is what the placed-feature pipeline uses.
8. **RNG stream.** 1.7.10 `java.util.Random` and 1.20.1 `RandomSource` (Xoroshiro128++) produce
   different sequences, so the same seed will not put hives at the same coordinates. The
   distribution, 1/256 per chunk, is the same; the game test asserts the JSON chance rather than
   sampling 100k chunks.
9. **Test count in the brief.** The brief said 1253 existing tests, but this worktree's suite
   reported 1346 before this slice (93 more than the 1253 baseline named in the task). With the 7
   hive tests the server reports 1353; all 1353 pass, so every pre-existing test stayed green.

## Verification

From `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-hiveworld\port-1.20.1`, after deleting
`run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (full tail in `merge/hiveworld/TEST_OUTPUT.txt`, full log in `merge/hiveworld/live.log`):

```
[09:52:55] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1353 GAME TESTS COMPLETE ======================
[09:52:55] [Server thread/INFO] [minecraft/GameTestServer]: All 1353 required tests passed :)
[09:52:55] [Server thread/INFO] [minecraft/GameTestServer]: ====================================================
...
BUILD SUCCESSFUL in 14m 9s
```
