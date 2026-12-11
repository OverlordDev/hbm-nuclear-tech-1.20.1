# Deco batch: basalt / concrete / dense stone

Ported from the 1.7.10 sources in this worktree (`src/main/java/com/hbm/...`) into
`port-1.20.1` (Forge 47.4.29, Java 17). No original sources, `HbmPort.java`,
`MaterialGameTests.java`, existing lang JSONs, atlases/README or unrelated files were changed.
The only shared file edited is `data/minecraft/tags/blocks/mineable/pickaxe.json`.

## Blocks

Registered by `com.hbm.port.block.deco.DecoRegistration` under the original unlocalized names,
with hardness/resistance copied from `ModBlocks.java` lines 1320-1325, 1499, 1503, 1508-1512.

| Block | Hardness | Resistance | Class / behaviour | Source |
|---|---|---|---|---|
| `basalt` | 5 | 10 | static `BlockPillar` (top/bottom `basalt_top`, side `basalt`), no axis | ModBlocks:1320 |
| `basalt_smooth` | 5 | 10 | simple cube | ModBlocks:1322 |
| `basalt_brick` | 5 | 10 | simple cube | ModBlocks:1323 |
| `basalt_polished` | 5 | 10 | simple cube | ModBlocks:1324 |
| `basalt_tiles` | 5 | 10 | simple cube | ModBlocks:1325 |
| `concrete_smooth` | 15 | 140 | `BlockNoSpawn`, texture `concrete` | ModBlocks:1500 |
| `concrete` | 15 | 140 | `BlockNoSpawn`, texture `concrete_tile` | ModBlocks:1503 |
| `concrete_pillar` | 15 | 180 | `BlockRotatablePillar` -> `RotatedPillarBlock`, top/side textures | ModBlocks:1508 |
| `brick_concrete` | 15 | 160 | `BlockNoSpawn` | ModBlocks:1509 |
| `brick_concrete_mossy` | 15 | 160 | `BlockGeneric`, mob spawning unchanged | ModBlocks:1510 |
| `brick_concrete_cracked` | 15 | 60 | `BlockGeneric`, mob spawning unchanged | ModBlocks:1511 |
| `brick_concrete_broken` | 15 | 45 | `BlockGeneric`, mob spawning unchanged | ModBlocks:1512 |
| `reinforced_stone` | 15 | 100 | `BlockGeneric` | ModBlocks:1499 |

Behaviour notes:

- **Basalt is not rotatable.** `BlockPillar` (machine/BlockPillar.java) extends plain `Block` and
  picks `iconTop` for both Y faces and `blockIcon` for the four sides; it has no metadata/axis.
  The port therefore uses a plain `Block` with a `cube_column` model and no blockstate variants.
- **Concrete pillar is rotatable.** `BlockRotatablePillar` extends `BlockRotatedPillar`, whose
  metadata encodes the axis (0 = Y, 4 = X, 8 = Z). The port uses `RotatedPillarBlock` with the
  equivalent `axis` property and the vanilla `axis=x/y/z` blockstate rotations (Y unrotated,
  Z `x:90`, X `x:90,y:90`), which is the same orientation system.
- **No mob spawning** only where the original used `BlockNoSpawn`: `concrete_smooth`, `concrete`
  and `brick_concrete`. `brick_concrete_mossy/cracked/broken` are `BlockGeneric` in the original,
  so they intentionally keep default spawning. `BlockNoSpawn`'s 1.7.10 `canCreatureSpawn`
  override has no 1.20.1 counterpart; it is reproduced with
  `Properties.isValidSpawn((state, level, pos, type) -> false)` plus the Forge
  `IForgeBlock#isValidSpawn(..., SpawnPlacements.Type, ...)` override in `NoSpawnBlock`.
- All blocks use `SoundType.STONE` (original `Material.rock` step sound) and
  `requiresCorrectToolForDrops()` (1.7.10 `Material.rock` needs a pickaxe; the shared
  `mineable/pickaxe` tag gives every pickaxe tier access, as in the original where harvest level 0).

## Resources

- Textures copied byte-identically from `src/main/resources/assets/hbm/textures/blocks` to
  `port-1.20.1/src/main/resources/assets/hbm/textures/block`: `basalt`, `basalt_top`,
  `basalt_smooth`, `basalt_brick`, `basalt_polished`, `basalt_tiles`, `concrete`, `concrete_tile`,
  `concrete_pillar_top`, `concrete_pillar_side`, `brick_concrete`, `brick_concrete_mossy`,
  `brick_concrete_cracked`, `brick_concrete_broken`, `reinforced_stone` (15 files).
- 13 blockstates, 13 block models, 13 item models and 13 loot tables
  (`survives_explosion`, drops itself). `cube_all` for simple cubes; `cube_column` for
  `basalt` (`end=basalt_top`, `side=basalt`) and `concrete_pillar`
  (`end=concrete_pillar_top`, `side=concrete_pillar_side`).

## Recipes (`data/hbm/recipes`)

Copied from `CraftingManager.java` lines 357-366 and 416-418, and `SmeltingRecipes.java:134`.

| File | Pattern | Result |
|---|---|---|
| `reinforced_stone.json` | `FBF/BFB/FBF`, F=cobblestone, B=stone | 4 reinforced_stone |
| `concrete.json` | `CC/CC`, C=concrete_smooth | 4 concrete |
| `concrete_pillar.json` | `CBC/CBC/CBC`, C=concrete_smooth, B=iron_bars | 6 concrete_pillar |
| `brick_concrete_from_smooth.json` | `" C "/"CBC"/" C "`, C=concrete_smooth, B=clay_ball | 4 brick_concrete |
| `brick_concrete_from_concrete.json` | `" C "/"CBC"/" C "`, C=concrete, B=clay_ball | 4 brick_concrete |
| `brick_concrete_mossy.json` | `CCC/CVC/CCC`, C=brick_concrete, V=vine | 8 brick_concrete_mossy |
| `brick_concrete_cracked.json` | `" C "/"C C"/" C "`, C=brick_concrete | 6 brick_concrete_cracked |
| `brick_concrete_broken.json` | `" C "/"C C"/" C "`, C=brick_concrete_cracked | 6 brick_concrete_broken |
| `basalt_polished.json` | `CC/CC`, C=basalt_smooth | 4 basalt_polished |
| `basalt_brick.json` | `CC/CC`, C=basalt_polished | 4 basalt_brick |
| `basalt_tiles.json` | `CC/CC`, C=basalt_brick | 4 basalt_tiles |
| `basalt_smooth_from_smelting.json` | smelting basalt | 1 basalt_smooth, 0.1 XP, 200 ticks |

**No `concrete_smooth` recipe was added.** The original has no crafting recipe for it; the only
way to obtain it from another block is the shapeless conversion from `concrete_colored` /
`concrete_colored_ext` (`CraftingManager:390-391`), and those colored blocks are not part of this
batch.

## Tags

All 13 blocks were appended to `data/minecraft/tags/blocks/mineable/pickaxe.json`. No other tag
was added: 1.7.10 had no block tags, and there is no meaningful existing equivalent for this
batch (no `needs_*_tool`, stairs/slabs, or stone-family tag is justified by the original data).

## Lang fragments

`merge/deco/lang_<code>.json` for all ten port locales (`en_us`, `de_de`, `fr_fr`, `it_it`,
`ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`). Each fragment maps the modern
`block.hbm.<id>` key to the original `tile.<id>.name` value, read as UTF-8 from the 1.7.10
`.lang` files. `fr_FR.lang` only contains `tile.brick_concrete.name`; the other twelve French
entries fall back to `en_US` as instructed.

## Registration

`DecoRegistration.register(IEventBus)` registers blocks, block items and the BUILDING_BLOCKS
creative-tab entries; it is idempotent. Because `HbmPort.java` must not be edited in this batch,
`DecoBootstrap` (a `@Mod.EventBusSubscriber(bus = Bus.MOD)` class) calls
`DecoRegistration.register(...)` on `FMLConstructModEvent`, before registry events. When the lead
adds the `HbmPort` call, the guard makes it a no-op, so no double registration occurs.

## Tests

`com.hbm.port.block.deco.DecoGameTests` (7 tests):

1. `decoBlocksMatchOriginalProperties` — name, block item, hardness, resistance, tool requirement.
2. `decoPickaxeTagContainsEveryBlock` — all 13 in `mineable/pickaxe`.
3. `decoNoSpawnOnlyWhereOriginalDid` — the three NoSpawn blocks reject both the blockstate and
   Forge spawn-placement checks; the other ten behave like stone.
4. `decoPillarsKeepOriginalOrientation` — basalt has no axis; concrete pillar has Y default,
   rotates X<->Z, and aligns to the clicked face.
5. `decoPillarModelsUseTopAndSideTextures` — reads the shipped model/blockstate JSON and checks
   `basalt_top`/`basalt`, `concrete_pillar_top`/`concrete_pillar_side`, the static basalt variant,
   all three pillar axis variants, and the presence of all 15 textures.
6. `decoCraftingRecipesMatchOriginal` — all 11 shaped recipes: exists, matches the original
   pattern, correct output and count.
7. `basaltSmeltsIntoSmoothBasalt` — smelting recipe exists, input/output, 0.1 XP, 200 ticks.

Verification (from `port-1.20.1`):

```
> Task :runGameTestServer
Running test batch 'defaultBatch:1' (43 tests)...
========= 43 GAME TESTS COMPLETE ======================
All 43 required tests passed :)
BUILD SUCCESSFUL in 54s
```

43 = the 36 pre-existing tests + these 7. Full tail: `merge/deco/TEST_OUTPUT.txt`;
complete run log: `merge/deco/build.log`.

## Deviations / scope notes

- `BlockNoSpawn#addInformation` adds the `tile.nospawn` tooltip in the original. Tooltips were not
  part of this batch's requirements, and adding the key would mean touching lang data outside the
  requested fragments, so it was not ported. Spawn blocking itself is fully ported.
- `basalt` intentionally has no axis property (see above); this is the original behaviour, not a
  simplification.
- The 1.7.10 `BlockPillar`/`BlockNoSpawn`/`BlockGeneric` `getIcon(side, meta)` selection is
  expressed through 1.20.1 block models (`cube_column` + blockstate) rather than code.
- Gradle reports exit code 1 through PowerShell's stderr handling, but Gradle itself printed
  `BUILD SUCCESSFUL` and all 43 tests passed.
