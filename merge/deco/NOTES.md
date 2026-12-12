# Deco / construction / waste block slice

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-deco`
Port: `port-1.20.1` (Forge 47.4.29, MC 1.20.1, Java 17)

## Result

```
========= 820 GAME TESTS COMPLETE ======================
All 820 required tests passed :)
====================================================
BUILD SUCCESSFUL in 1m 25s
```

`820 = 812 pre-existing tests + 8 new Deco3GameTests`. Full Gradle log (including the tail above)
is in `merge/deco/TEST_OUTPUT.txt`.

Command used from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

## Added blocks: 52

| family | count | ids |
|---|---:|---|
| gneiss / schist | 4 | `stone_gneiss`, `gneiss_brick`, `gneiss_tile`, `gneiss_chiseled` |
| CMB | 2 | `cmb_brick`, `cmb_brick_reinforced` |
| meteorite | 9 | `block_meteor`, `block_meteor_cobble`, `block_meteor_broken`, `meteor_polished`, `meteor_brick`, `meteor_brick_mossy`, `meteor_brick_cracked`, `meteor_brick_chiseled`, `meteor_pillar` |
| jungle / enargite | 3 | `brick_jungle`, `brick_jungle_cracked`, `brick_jungle_lava` |
| moon / tektite / gravel stone | 6 | `moon_turf`, `tektite`, `ore_tektite_osmiridium`, `gravel_obsidian`, `gravel_diamond`, `stone_cracked` |
| metal deco / RBMK deco / S'more | 11 | `deco_titanium`, `deco_red_copper`, `deco_tungsten`, `deco_aluminium`, `deco_steel`, `deco_rusty_steel`, `deco_lead`, `deco_beryllium`, `deco_rbmk`, `deco_rbmk_smooth`, `block_smore` |
| waste / irradiated ground | 17 | `waste_earth`, `waste_mycelium`, `burning_earth`, `impact_dirt`, `dirt_dead`, `dirt_oily`, `sand_dirty`, `sand_dirty_red`, `frozen_dirt`, `frozen_grass`, `frozen_planks`, `frozen_log`, `waste_planks`, `waste_log`, `dirt`, `sellafield_bedrock`, `ash_digamma` |

All ids are the original 1.7.10 registry ids. All textures are copied from
`src/main/resources/assets/hbm/textures/blocks` (the animated `brick_jungle_lava.png.mcmeta` is
copied too); the only flattened paths are `rbmk/rbmk_top.png` -> `block/rbmk_top.png` and
`dirt.swamp.png` -> `block/dirt_swamp.png`.

## Original properties

| id | hardness | resistance | light | sound | tool | original drop |
|---|---:|---:|---:|---|---|---|
| stone_gneiss | 1.5 | 10 | 0 | stone | pickaxe | self |
| gneiss_brick | 1.5 | 10 | 0 | stone | pickaxe | self |
| gneiss_tile | 1.5 | 10 | 0 | stone | pickaxe | self |
| gneiss_chiseled | 1.5 | 10 | 0 | stone | pickaxe | self |
| cmb_brick | 25 | 5000 | 0 | stone | pickaxe | self |
| cmb_brick_reinforced | 25 | 50000 | 0 | stone | pickaxe | self |
| block_meteor | 15 | 360 | 0 | stone | pickaxe | self |
| block_meteor_cobble | 15 | 360 | 0 | stone | pickaxe | 1x `fragment_meteorite` |
| block_meteor_broken | 15 | 360 | 0 | stone | pickaxe | 1-3x `fragment_meteorite` |
| meteor_polished | 15 | 360 | 0 | stone | pickaxe | self |
| meteor_brick | 15 | 360 | 0 | stone | pickaxe | self |
| meteor_brick_mossy | 15 | 360 | 0 | stone | pickaxe | self |
| meteor_brick_cracked | 15 | 360 | 0 | stone | pickaxe | self |
| meteor_brick_chiseled | 15 | 360 | 0 | stone | pickaxe | self |
| meteor_pillar | 15 | 360 | 0 | stone | pickaxe | self |
| brick_jungle | 15 | 360 | 0 | stone | pickaxe | self |
| brick_jungle_cracked | 15 | 360 | 0 | stone | pickaxe | self |
| brick_jungle_lava | 15 | 360 | 5 | stone | pickaxe | self |
| moon_turf | 0.5 | 0 | 0 | sand | shovel | self |
| tektite | 0.5 | 0 | 0 | sand | shovel | self |
| ore_tektite_osmiridium | 0.5 | 0 | 0 | sand | shovel | self |
| gravel_obsidian | 5 | 20 | 0 | gravel | pickaxe | self |
| gravel_diamond | 0.6 | 0 | 0 | gravel | shovel | self |
| stone_cracked | 5 | 0 | 0 | stone | pickaxe | self |
| deco_titanium | 5 | 10 | 0 | stone | pickaxe | self |
| deco_red_copper | 5 | 10 | 0 | stone | pickaxe | self |
| deco_tungsten | 5 | 10 | 0 | stone | pickaxe | self |
| deco_aluminium | 5 | 10 | 0 | stone | pickaxe | self |
| deco_steel | 5 | 10 | 0 | stone | pickaxe | self |
| deco_rusty_steel | 5 | 10 | 0 | stone | pickaxe | self |
| deco_lead | 5 | 10 | 0 | stone | pickaxe | self |
| deco_beryllium | 5 | 10 | 0 | stone | pickaxe | self |
| deco_rbmk | 5 | 100 | 0 | stone | pickaxe | self |
| deco_rbmk_smooth | 5 | 100 | 0 | stone | pickaxe | self |
| waste_earth | 0.6 | 0 | 0 | grass | shovel | `minecraft:dirt` |
| waste_mycelium | 0.6 | 0 | 15 | grass | shovel | `minecraft:dirt` |
| burning_earth | 0.6 | 0 | 0 | grass | shovel | `minecraft:dirt` |
| impact_dirt | 0.5 | 0 | 0 | gravel | shovel | `minecraft:dirt` |
| dirt_dead | 0.5 | 0 | 0 | gravel | shovel | self |
| dirt_oily | 0.5 | 0 | 0 | gravel | shovel | self |
| sand_dirty | 0.5 | 0 | 0 | sand | shovel | self |
| sand_dirty_red | 0.5 | 0 | 0 | sand | shovel | self |
| frozen_dirt | 0.5 | 2.5 | 0 | glass | shovel | `minecraft:snowball` |
| frozen_planks | 0.5 | 2.5 | 0 | glass | axe | `minecraft:snowball` |
| waste_planks | 0.5 | 2.5 | 0 | wood | axe | `minecraft:charcoal` |
| dirt | 5 | 0 | 0 | gravel | shovel | self |
| frozen_grass | 0.5 | 2.5 | 0 | glass | shovel | `minecraft:snowball` |
| frozen_log | 0.5 | 2.5 | 0 | glass | axe | 2-4x `minecraft:snowball` |
| waste_log | 5 | 2.5 | 0 | wood | axe | 2-4x `minecraft:charcoal` |
| sellafield_bedrock | -1 | 6000000 | 0 | stone | pickaxe | none (unbreakable) |
| ash_digamma | 0.5 | 150 | 0 | sand | shovel | self |
| block_smore | 15 | 600 | 0 | stone | pickaxe | self |

Only the stone/iron-material blocks set `requiresCorrectToolForDrops`; 1.7.10 ground, sand and
wood blocks dropped without a correct tool, so their properties do not set that flag even though
they carry the matching mineable tag.

## Recipes added (10)

| recipe id | original recipe |
|---|---|
| `gneiss_tile` | 2x2 `stone_gneiss` -> 4 |
| `gneiss_brick` | 2x2 `gneiss_tile` -> 4 |
| `gneiss_chiseled` | shapeless `gneiss_tile` -> 1 |
| `meteor_polished` | 2x2 `block_meteor_broken` -> 4 |
| `meteor_pillar` | 1x2 `meteor_polished` -> 2 |
| `meteor_brick` | 2x2 `meteor_polished` -> 4 |
| `meteor_brick_mossy` | ring of 8 `meteor_brick` + vine -> 8 |
| `meteor_brick_cracked` | plus-shape of 4 `meteor_brick` -> 6 |
| `deco_rbmk` | 1 `rbmk_blank` -> 8 |
| `deco_rbmk_smooth` | 1 `deco_rbmk` -> 1 |

Every ingredient already exists in the port. The eight `deco_*` metal blocks had only anvil
recipes in the original, not crafting recipes, so they are creative-only; the waste ground blocks
had no original crafting recipe either.

## Tags for merge

Slice-local files:

- `data/hbm/tags/blocks/deco_pickaxe.json` (32 ids)
- `data/hbm/tags/blocks/deco_shovel.json` (16 ids)
- `data/hbm/tags/blocks/deco_axe.json` (4 ids)
- `data/minecraft/tags/blocks/mineable/pickaxe.json` gained one line: `#hbm:deco_pickaxe`
- `data/minecraft/tags/blocks/mineable/shovel.json` and `axe.json` are new and contain only
  `#hbm:deco_shovel` / `#hbm:deco_axe`

The one-line vanilla-tag references are the only edits to shared tag files. If the merge tooling
prefers the slice-local tags alone, keep the three `hbm:deco_*` files and re-add the three
`#hbm:deco_*` lines to the matching `minecraft:mineable/*` tags.

## Lang

`merge/deco/lang_<locale>.json` for all ten port locales (`en_us`, `de_DE`, `fr_fr`, `it_it`,
`ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`), keys `block.hbm.<id>`, original values
from the matching `.lang`. Fallbacks to `en_US` only where the original translation is missing:
`de_DE` 1 (`deco_rusty_steel`), `fr_FR` 38, `it_IT` 3 (`deco_rusty_steel`,
`dirt`, `sellafield_bedrock`), `ja_JP` 1 (`dirt`), `pl_PL` 3 (same three), `pt_BR` 1 (`dirt`),
`uk_UA` 1 (`dirt`), `zh_CN` 1 (`dirt`). The other two locales (`en_US`, `ru_RU`) are complete.
`merge/deco/lang_fallbacks.txt` lists the exact fallback keys.

## Radiation / contact behaviour

The original `HazardRegistry` has **no** RADIATION entry for `waste_earth`, `waste_mycelium`,
`burning_earth`, `impact_dirt`, `dirt_dead`, `dirt_oily`, `sand_dirty*`, `frozen_*`,
`waste_planks` or `sellafield_bedrock`, so this slice deliberately adds no chunk radiation value
to them (the port hazard lookup returns 0). The only original radiation associated with the
waste ground family is the contact effect in `WasteEarth#onEntityWalking`, which is ported:

- `waste_mycelium`: radiation effect, 30 s, amplifier 3
- `burning_earth`: set on fire for 5 s
- `frozen_dirt`: slowness II for 2 min

Those three effects are covered by `deco3WasteBlocksKeepOriginalContactEffects`. The original
random-tick mycelium spread, dead-grass cleanup and TOM save-data checks are not ported because
the radiation cleanup config and `TomSaveData` are outside this slice; they do not affect the
blocks' identity, hardness, drops or light.

## Skipped, with reasons

Decorative / construction:

- `depth_brick`, `depth_tiles`, `depth_nether_brick`, `depth_nether_tiles`, `depth_dnt`,
  `stone_depth`, `stone_depth_nether`: unbreakable `BlockDepth` gated behind the unported
  `IDepthRockTool`; no normal drops.
- `stone_porous`, `stone_resource`, `stone_biome`: custom porous/resource/metadata behaviour and
  drops.
- `tile_lab`, `tile_lab_cracked`, `tile_lab_broken`, `brick_asbestos`, `deco_asbestos`,
  `block_asbestos`: need the unported `BlockOutgas` asbestos system. `brick_asbestos` is already
  asserted absent by the existing `Deco2GameTests`.
- `vinyl_tile`: one id with LARGE/SMALL metadata and two item subtypes.
- `lightstone`: five metadata/CT variants plus slab/stairs variants.
- `lamp_tritium_green_off/on`, `lamp_tritium_blue_off/on`: original spotlight beam propagation
  (the beam system is not in the port); `lamp_demon`: demon-lamp logic and a 100000 RADIATION
  hazard.
- `brick_jungle_ooze`, `brick_jungle_mystic`: on-walk radiation / taint potion; the taint potion
  is not ported.
- `brick_jungle_fragile`, `brick_jungle_trap`: fragile/trap break behaviour.
- `brick_jungle_glyph`, `brick_jungle_circle`: glyph rendering / spawner behaviour.
- `brick_red`: drops nothing and carries piston-orientation + red-room shaft generation code.
- `brick_forgotten`, `brick_forgotten_lock`: forgotten-brick mechanics; already asserted absent
  by `Deco2GameTests`.
- `deco_computer`, `deco_crt`, `deco_toaster`, `filing_cabinet`, `tape_recorder`, `steel_poles`,
  `pole_top`, `pole_satellite_receiver`, `steel_wall`, `steel_corner`, `steel_roof`,
  `steel_scaffold`: TileEntity, custom renderer or custom collision/render shape.
- `steel_grate_wide`: original custom grate renderer/collision; the existing port `steel_grate`
  is already the port's simplified full block, so a second non-exact variant was not added.
- `rebar`: TileEntity/network and fluid filling logic.
- `platemetal`: 15 CT metadata variants with a custom step sound; the individual colour textures
  are shared with the ported colored concrete, not a plain cube.
- `block_meteor_molten`, `block_meteor_treasure`, `meteor_battery`, `meteor_spawner`: random
  tick/loot pool/TileEntity or custom renderer.
- `sandbags`: custom sandbag collision/renderer.
- `frozen_grass`, `frozen_log`, `waste_log` are ported above; `waste_leaves` is skipped because it
  decays into the unported `leaves_layer` and has no drops.

Environmental / waste:

- `waste_trinitite`, `waste_trinitite_red`: original drop is the `trinitite` item, which is not
  registered in this port; porting the block would need a new item outside this block slice.
- `sellafield`: six metadata stages with per-stage tinted textures, per-stage RADIATION
  (0.5/1/2.5/4/5/10) and random decay to `sellafield_slaked`; `sellafield_slaked` already exists.
- `ore_sellafield_diamond`, `ore_sellafield_emerald`, `ore_sellafield_uranium_scorched`,
  `ore_sellafield_schrabidium`, `ore_sellafield_radgem`: two-pass multipass renderer and special
  drops (`gem_rad` is not registered; the other drops are handled by the ore system outside this
  slice).
- `sand_mix`: one id with five falling metadata types, CT textures and glass smelting.
- `glass_ash`, `glass_boron`, `glass_lead`, `glass_uranium`, `glass_trinitite`,
  `glass_polonium`, `glass_quartz`, `glass_polarized`: CT glass renderer; several products are
  not ported.

Worldgen: no worldgen was added. `gravel_obsidian`, `gravel_diamond`, `stone_cracked`,
`moon_turf`, `tektite` and `ore_tektite_osmiridium` are plain blocks with their original drops;
their original generation remains future work for the worldgen slice. No ore block was added in
this pass.

## Deviations

- The `deco_red_copper`, `deco_tungsten`, `deco_aluminium`, `deco_steel`, `deco_rusty_steel`,
  `deco_lead` and `deco_beryllium` originals used `BlockDecoCT` connected textures. They are
  registered as plain `cube_all` blocks with the original base texture; hardness, resistance,
  sound, tool, drops and id are exact. Connected-texture rendering is cosmetic and not part of
  this slice.
- `deco_rbmk` uses the original `rbmk/rbmk_top` image copied to `block/rbmk_top.png`;
  `deco_rbmk_smooth` reuses the existing `block/rbmk_blank_top.png`.
- `waste_earth`/`waste_mycelium`/`burning_earth` random-tick spreading and cleanup are omitted,
  as described above. Their contact effects are exact.
- `waste_log` keeps the original 2-4 charcoal drop. Its 1-in-1000 `burnt_bark` bonus drop is not
  included because the `burnt_bark` item is not registered in the port; the common drop is exact.
- No chunk radiation was invented for any block; see the radiation section.

## Files

Java:

- `port-1.20.1/src/main/java/com/hbm/port/block/deco/DecoRegistration.java` (extended; all new
  blocks and BlockItems, existing basalt/concrete registrations untouched)
- `port-1.20.1/src/main/java/com/hbm/port/block/deco/Deco3GameTests.java` (8 tests)

Assets/data (all new unless noted):

- 52 blockstates, 52 block models, 52 item models, 52 loot tables
- 58 new block textures plus the `brick_jungle_lava.png.mcmeta` animation
- 10 recipes
- 3 slice-local block tags + 2 new vanilla shovel/axe tag files; `minecraft:mineable/pickaxe`
  gained one reference line
- `merge/deco/lang_*.json` (10), `merge/deco/lang_fallbacks.txt`, `merge/deco/block_manifest.tsv`,
  `merge/deco/build_assets.py` (idempotent asset generator), `merge/deco/TEST_OUTPUT.txt`

`HbmPort.java`, `MaterialGameTests.java`, existing lang JSONs and all original sources were not
edited.
