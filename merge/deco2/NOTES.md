# deco2 – second wave of construction / decorative blocks

Port of the concrete, ducrete, asphalt and reinforced block family from
`com.hbm.blocks.ModBlocks` (original lines ~1460–1545) to Minecraft 1.20.1 / Forge 47.4.29.

Everything lives in the worktree `wt-deco2`; nothing was committed.

## Verification

```
cd port-1.20.1
Remove-Item -Recurse -Force run\world   # done before every run
.\gradlew.bat build runGameTestServer --console=plain
```

Result (tail in `TEST_OUTPUT.txt`):

```
========= 281 GAME TESTS COMPLETE ======================
All 281 required tests passed :)
====================================================
BUILD SUCCESSFUL in 52s
```

269 pre-existing tests + 12 new `Deco2GameTests` = 281.

## New files

Java (`port-1.20.1/src/main/java/com/hbm/port/block/deco/`):

| file | purpose |
| --- | --- |
| `Deco2Registration.java` | DeferredRegisters + all 23 blocks/items + creative tab entries + self-registration |
| `AsphaltBlock.java` | port of `BlockSpeedy` (1.5x walk speed) |
| `ReinforcedLampBlock.java` | port of `ReinforcedLamp` (off/on swap on redstone) |
| `NtmGlassBlock.java` | port of `BlockNTMGlassCT` (light opacity 0, silk-touch-only drop) |
| `NtmGlassPaneBlock.java` | port of `BlockNTMGlassPane` (pane + glass connection, light opacity 1) |
| `UberConcreteBlock.java` | port of `BlockUberConcrete` (16-stage decay) |
| `WritingBlock.java` | port of `BlockWriting` (10 red warning lines) |
| `Deco2GameTests.java` | 12 game tests |

Resources (`port-1.20.1/src/main/resources/`): blockstates, block models, item models,
`data/hbm/loot_tables/blocks/*`, `data/hbm/recipes/*` for every ported block, plus the
`data/minecraft/tags/blocks/mineable/pickaxe.json` entries (the only pre-existing file that was
edited).

`merge/deco2/`: `lang_<locale>.json` fragments for the 10 locales, `generate_deco2.py`
(idempotent resource generator), `TEST_OUTPUT.txt`, this file.

## Ported blocks

Hardness / resistance / light are copied verbatim from the ModBlocks entry; every block keeps
`SoundType.STONE` because the original material was always `Material.rock`, and every block
requires its correct tool and is in `minecraft:mineable/pickaxe`.

| block | original class | hardness | resistance | light | behaviour |
| --- | --- | --- | --- | --- | --- |
| `asphalt` | `BlockSpeedy(rock, 1.5)` | 15 | 120 | 0 | client-side 1.5x horizontal motion |
| `asphalt_light` | `BlockSpeedy(rock, 1.5)` | 15 | 120 | 15 | same speed boost |
| `reinforced_brick` | `BlockGeneric` | 15 | 300 | 0 | – |
| `reinforced_glass` | `BlockNTMGlassCT(0, …)` | 2 | 25 | 0 | see-through, silk-touch-only drop |
| `reinforced_glass_pane` | `BlockNTMGlassPane(0, …, false)` | 2 | 25 | 0 | pane, drops nothing, connects to NTM glass |
| `reinforced_light` | `BlockGeneric` | 15 | 80 | 15 | – |
| `reinforced_sand` | `BlockGeneric` | 15 | 40 | 0 | – |
| `reinforced_lamp_off` | `ReinforcedLamp(false)` | 15 | 80 | 0 | swaps to lit when powered |
| `reinforced_lamp_on` | `ReinforcedLamp(true)` | 15 | 80 | 15 | swaps back 4 ticks after losing power, drops the off block, not in creative tab |
| `reinforced_laminate` | `BlockNTMGlassCT(1, …, true)` | 15 | 300 | 0 | translucent, drops itself |
| `reinforced_laminate_pane` | `BlockNTMGlassPane(1, …, true)` | 15 | 300 | 0 | translucent pane, drops itself |
| `concrete_asbestos` | `BlockNoSpawn` | 15 | 150 | 0 | no mob spawns |
| `concrete_rebar` | `BlockNoSpawn` | 50 | 240 | 0 | no mob spawns |
| `concrete_super` | `BlockUberConcrete` | 150 | 1000 | 0 | random-tick decay 0→15, then collapses |
| `concrete_super_broken` | `BlockFalling` | 10 | 20 | 0 | falls when unsupported |
| `brick_concrete_marked` | `BlockWriting` | 15 | 160 | 0 | right click writes the 10 WIPP lines |
| `brick_obsidian` | `BlockGeneric` | 15 | 120 | 0 | – |
| `brick_light` | `BlockGeneric` | 5 | 20 | 0 | – |
| `brick_compound` | `BlockGeneric` | 15 | 400 | 0 | – |
| `ducrete_smooth` | `BlockNoSpawn` | 20 | 500 | 0 | no mob spawns, texture `ducrete` |
| `ducrete` | `BlockNoSpawn` | 20 | 500 | 0 | no mob spawns, texture `ducrete_tile` |
| `brick_ducrete` | `BlockNoSpawn` | 15 | 750 | 0 | no mob spawns |
| `reinforced_ducrete` | `BlockNoSpawn` | 20 | 1000 | 0 | no mob spawns |

`concrete_super` keeps the original decay: the stage is a `damage` block state property 0–15,
`random.nextInt(stage + 1) > 0` aborts the tick, stage 15 removes the block and either leaves
`concrete_super_broken` in place (air below), spawns falling debris on a free horizontal side
(drop disabled, `setHurtsEntities(2.0F, 40)` = the original 2/40 fall damage), or replaces itself
with the broken block. The blockstate maps stages 0–9 to `concrete_super`, 10–11 to
`concrete_super_m0`, 12–13 to `_m1`, 14 to `_m2`, 15 to `_m3`, exactly like the original icon
selection.

## Recipes

Ported (all ingredients exist in the port):

| recipe id | original pattern | result |
| --- | --- | --- |
| `brick_light` | fence ring / bricks | 4x brick_light |
| `reinforced_brick` | iron-bar ring / brick_concrete | 4x reinforced_brick |
| `reinforced_glass` | iron-bar ring / glass | 4x reinforced_glass |
| `reinforced_glass_pane` | 2 rows of 3 reinforced_glass | 16x pane |
| `reinforced_laminate_pane` | 2 rows of 3 reinforced_laminate | 16x pane |
| `reinforced_light` | iron-bar ring / glowstone | 1x reinforced_light |
| `reinforced_lamp_off` | iron-bar ring / redstone_lamp | 1x reinforced_lamp_off |
| `reinforced_sand` | iron-bar ring / sandstone | 4x reinforced_sand |
| `brick_obsidian` | iron-bar ring / obsidian | 4x brick_obsidian |
| `ducrete` | 2x2 ducrete_smooth | 4x ducrete |
| `brick_ducrete_from_smooth` | `CDC`/`DLD`/`CDC` (ducrete_smooth, clay, plate_lead) | 4x brick_ducrete |
| `brick_ducrete_from_ducrete` | same with ducrete | 4x brick_ducrete |
| `reinforced_ducrete` | `DSD`/`SUS`/`DSD` (brick_ducrete, plate_steel, billet_u238) | 4x reinforced_ducrete |
| `asphalt_light` (shapeless) | asphalt + glowstone dust | 1x asphalt_light |
| `asphalt` (shapeless) | asphalt_light | 1x asphalt |

`Blocks.fence` from 1.7.10 is the oak fence and `Blocks.brick_block` the bricks block, both mapped
1:1. Blocks without any crafting recipe in the original (`concrete_asbestos`, `concrete_rebar`,
`concrete_super`, `concrete_super_broken`, `reinforced_laminate`, `brick_concrete_marked`) stay
without one; the slabs and stairs of this family belong to the earlier slab/stairs waves.

## Deliberately not ported

* `brick_asbestos` – `BlockOutgas` random-ticks asbestos gas through the unported gas/hazmat
  system, so the block is skipped (and with it its recipe, which would have no result to craft).
  A test asserts it stays absent.
* `brick_compound` recipe – the original needs `STEEL.bolt()` and `anyTar`; neither item exists in
  the port yet. The block itself is ported, only the recipe is skipped.
* `brick_forgotten` / `brick_forgotten_lock` – forgotten-brick mechanics, out of this wave.
* `brick_fire` – already registered in `HbmPort` (`BRICK_FIRE`, 5 / 35, stone sound, pickaxe,
  recipe from `ingot_firebrick`). Not registered again; a test asserts the existing instance is
  kept.
* `concrete_colored` (16 variants), `concrete`, `concrete_smooth`, `concrete_pillar`,
  `brick_concrete*`, `reinforced_stone`, `basalt*`, slabs and stairs – already in the port.

## Deviations / notes

1. **Registration hook.** `HbmPort.java` may not be edited, so `Deco2Registration` registers itself
   through `@Mod.EventBusSubscriber(bus = MOD)` + `FMLConstructModEvent`, which runs after the mod
   constructor and before `RegisterEvent`. `Deco2Registration.register(IEventBus)` is public and
   idempotent for a future explicit call from `HbmPort`.
2. **Connected glass textures.** `BlockNTMGlassCT`'s connected-texture renderer is not ported;
   `reinforced_glass` renders as a cutout cube (original render pass 0) and `reinforced_laminate`
   as a translucent cube (original render pass 1).
3. **Panes.** `IronBarsBlock.attachsTo` is final in 1.20.1, so `NtmGlassPaneBlock` extends
   `CrossCollisionBlock` directly to keep the original extra rule that panes connect to NTM glass
   blocks. Panes are waterloggable in 1.20 (the 1.7.10 pane was not).
4. **Light opacity.** Glass keeps 0 and panes keep 1 via `getLightBlock` overrides, matching the
   original `setLightOpacity` calls.
5. **Drops.** `reinforced_glass` uses a `match_tool`/silk-touch loot condition (original: no drop,
   silk harvest allowed). `reinforced_glass_pane` has an empty loot pool (original
   `quantityDropped` returned 0, no silk). Other blocks drop themselves; `reinforced_lamp_on`
   drops `reinforced_lamp_off`.
6. **Asphalt speed.** The original multiplied the player's horizontal motion on the client while
   moving. The port uses `Block#stepOn` with the same client-side guard, the same
   `xxa`/`zza` movement test and the same 1.5 factor; the server side intentionally does nothing.
   `AsphaltBlock.applySpeed` is the tested entry point for the multiplication itself.
7. **Uber concrete debris.** The original shuffled the four horizontal sides with
   `Collections.shuffle`; the port picks a random starting side and walks the list, which yields
   the same distribution without dragging a second RNG in. The original also pre-set
   `field_145812_b = 2` (fall timer) on the debris entity; the port lets `FallingBlockEntity`
   start at its default fall timer.
8. **1.20 spawn predicate.** 1.20's default `isValidSpawn` also rejects light emitters (>= 14), so
   `asphalt_light`, `reinforced_light` and `reinforced_lamp_on` accept no mob spawns purely because
   of their light level; panes are not full blocks and are not spawn surfaces. Both are vanilla
   lighting/shape rules, not a changed original property, and the no-spawn test accounts for them.
9. **Lang fragments.** `merge/deco2/lang_<locale>.json` contain `block.hbm.<name>` keys (the 1.20
   form) whose values are the original `tile.<name>.name` strings, verbatim, for de_de, en_us,
   fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua and zh_cn; locales that lack a key in the
   original `.lang` fall back to the en_US value. They are fragments only – the existing
   `assets/hbm/lang/*.json` files were not touched.
10. **`reinforced_lamp_on`** stays out of the creative building tab, exactly like the original.

## Game tests (`Deco2GameTests`, all `template = "empty"`)

1. `deco2BlocksMatchOriginalProperties` – id, block item, hardness, resistance, light, stone sound,
   correct tool for all 23 blocks.
2. `deco2PickaxeTagContainsEveryBlock`.
3. `deco2NoSpawnOnlyWhereOriginalDid` – the six `BlockNoSpawn` ports never spawn mobs, the others
   keep the default predicate.
4. `deco2GlassAndPanesKeepOriginalTransparency` – no occlusion, light block 0/1, pane properties and
   connection rules.
5. `deco2ModelsUseOriginalRenderPass` – cutout glass, translucent laminate, pane multipart states,
   marked-brick pillar layout, 16 `damage` variants, all textures present.
6. `deco2AsphaltKeepsOriginalSpeedBoost` – 1.5x horizontal, vertical untouched, server side inert.
7. `deco2ReinforcedLampFollowsRedstone` – off→on when powered, on→off after the tick.
8. `deco2UberConcreteDecaysLikeOriginal` – stage 0 advances to 1, stage 15 collapses to
   `concrete_super_broken`, broken block is a falling block.
9. `deco2MarkedBricksWriteTheWarning` – right click returns SUCCESS, 10 lines, sneaking is PASS.
10. `deco2CraftingRecipesMatchOriginal` – all 15 recipes match and return the right result/count.
11. `deco2LootTablesMatchOriginalDrops` – glass silk condition, empty pane pool, lamp drop override,
    laminate self drop, loot table present for every block.
12. `deco2KeepsExistingBlocksAndSkipsUnportedOnes` – `brick_asbestos`/`brick_forgotten` absent,
    pre-existing blocks still the same registry instances.

## Regenerating resources

```
python merge/deco2/generate_deco2.py
```

Copies the original textures, rewrites models/blockstates/item models/loot/recipes, appends the
pickaxe tag entries (no duplicates) and rewrites the lang fragments.
