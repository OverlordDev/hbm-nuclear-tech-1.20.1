# Bombs2 for Forge 1.20.1

All 1,991 required GameTests passed, including the ten new tests. The clean-world build took 9m 23s. `TEST_OUTPUT.txt` contains the complete final console log. Client rendering and audio have not been checked in a running game.

## Merge

Include the untracked sources and resources as well as the two assembly test edits. `Bombs2Registration.register(IEventBus)` is synchronized and guarded. Its `FMLConstructModEvent` subscriber registers the blocks, items, block entities, entities, particle types and Combat tab entries. No edit to `HbmPort.java` is required.

Merge the eleven keys in each `lang_<code>.json` into the matching locale. The ten codes are `de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua` and `zh_cn`. The fragments are outside the runtime resource tree. Include `#hbm:bombs2_mineable` in the combined pickaxe tag during integration. It covers the seven iron blocks. Fissure uses the TNT path. The shared locale and mining files were left alone.

## Blocks

Values follow the declarations in `../src/main/java/com/hbm/blocks/ModBlocks.java` and the implementations under `com/hbm/blocks/bomb`. H/R gives the declared hardness and resistance passed to Forge. All eight have full collision and zero light. The seven iron blocks retain the legacy default stone sound and require a correct tool. Fissure has the grass sound. Ordinary loot returns the block except for the mining charge. The dud loot table copies the subtype when loot is requested.

| Block | Port class | H/R | In-game behavior |
| --- | --- | --- | --- |
| `emp_bomb` | `BombFloat(true)` | 5/200 | Strength 50, strict squared distance below 1,250. Clears HE, checks six FE sides, rolls for scrap with probabilities 1/5 and 2/5 respectively. Ring lasts 50 ticks. |
| `float_bomb` | `BombFloat(false)` | 5/200 | Radius parameter 15, squared distance below 112 for block states. Moves them up 50 blocks. Searches ±16, skips distances over 30, names sheep `jeb_` and other mobs `Dinnerbone` or `Grumm`. Eye distance below 15 gives a 50-block lift. |
| `flame_war` | `BombFlameWar` | 5/200 | 150 entity-only bursts at offsets ±25/±5/±25, strength 4, node 1, damage 25. Center strength 15, resolution 32, node 2, damage 200, no drops. |
| `fissure_bomb` | `BlockFissureBomb` | 0/0 | TNT fuse 80 ticks, chain fuse 10–29, fire spread/flammability 15/100. Screwdriver toggles ignition on break. No detonator link. Strength 20, resolution 64, fire, no drops or standard damage. 25 shards, 15 damage per hit, separate radius 55 damage with maximum 250. Radiation uses integer 50/(Manhattan distance + 1) over 5×5 chunks excluding corners. Conversion checks ±5 blocks. |
| `crashed_bomb` | `BlockCrashedBomb` | −1/6000 | Non-occluding, four `dud` states. Balefire radius 43, conventional strength 35 with resolution 24, node 5 and range multiplier 1.5, nuclear radius 35, salted radius 25 with 25 extra fallout. |
| `det_miner` | `ExplosiveCharge(false)` | 0.1/0 | Strength 4, resolution 16, all affected block drops, no entity damage, 30 cloud particles, no self-drop. |
| `det_nuke` | `ExplosiveCharge(true)` | 0.1/0 | Uses missile radius 100 and the standard Torex cloud. |
| `fireworks` | `BlockFireworks` and `FireworksBattery` | 0/5 | Starts at `0xff0000` with `NUCLEAR TECH`. Whole stacks give three charges per gunpowder or one per sulfur. Consumes one dye or name tag. Stores charges, color and text. Redstone launches immediately, then every 30 ticks with 100 ticks between messages. |

Both charges use vertical end textures, immediate neighbor redstone, detonator support and zero-tick chain fuses. EMP, levitation and Flame War also use the shared powered block and detonator interface.

Dud states 0–3 apply linear radiation on even ticks. Peak dose/range is 1/15, none, 0.25/10 and 0.5/10 respectively. Defuser salvage gives one balefire shard, 16 TNT balls, eight balls plus four plutonium billets, or eight balls plus two plutonium billets and twelve cobalt ingots. Creative variants use `BlockStateTag` and item predicates.

Fireworks cycle across nine tubes spaced 0.3125 blocks apart. Each letter starts at Y + 1.5 and rises three blocks per tick for 31 ticks. The entity remains for 30 more ticks to render the fading letter. The burst uses 50 tinted sparks. The client render distance check is 300 blocks, subject to server tracking.

## Recipes and gaps

Crafting provides EMP, fireworks, fissure and four mining charges. The levitation assembly recipe uses 12 titanium plates, three schrabidium nuggets, four advanced circuits and eight dense gold wire, with duration 200 and power 100. Adding it moves the exact assembly total from 184 to 185, the plate pool from 181 to 182 and copper's sorted index from 124 to 125. The two assembly test files retain exact comparisons.

* Nuclear charge requires missing `det_charge`. Flame War requires missing `flame_pony`, `flame_conspiracy`, `flame_politics` and `flame_opinion`. The twelve-charge recipes require missing `ingot_c4` or `ingot_semtex`. The original has no dud recipe.
* `block_electrical_scrap`, `ore_bedrock`, `ore_bedrock_oil` and `ore_volcano` are optional registry lookups. Their conversions are inactive while absent. Crater-biome metadata selection is unavailable. The `DEFUSER` hook exists but the tool item is absent. Tests call the hook directly.
* Forge Energy replaces the legacy provider API. Extraction respects each side's limits. Levitation moves block states without copying block entity data. The port uses its existing explosion, radiation, contamination and primed-entity implementations.
* The shared blast helper also emits generic sound and particles on fissure. Flame War and mining use vanilla particles for the original composed effects. Fireworks use modern dye firework colors and vanilla sparks. The spinning shard uses the original texture and cube with Forge projectile physics.
* Fissure and non-conventional duds send the mushroom effect within 250 blocks. The wave lasts 25 ticks, the flash 20, and the cloud starts at tick 15. Balefire is guaranteed for state 0 and otherwise rolls 1%. The legacy polaroid override is absent. The particle atlas uses standard terrain blending in place of legacy additive rendering. OBJ files retain geometry with normalized materials and a shared `surface.mtl`. Existing `block_rust.png` is reused.

## Verification

Deleted `run/world` before running `.\gradlew.bat build runGameTestServer --console=plain`. An earlier run timed out at four minutes and reported an empty entity lookup in `nuclearChargeAndChainFuses`. Immediate charge, dud and battery checks now use ticking test chunks at elevated positions. The final run completed with all required tests passing. No tests were disabled. `git diff --check` passed with line-ending warnings. All 53 new JSON files parsed and all 25 new PNGs matched the original bytes.

`Bombs2GameTests` covers `bombs2RegistrationAndLoot`, `bombs2Recipes`, `empDrainsStrictSphere`, `levitationMovesBlocksAndSheep`, `flameWarCenterAndNoDrops`, `minerDropsAndSpareEntities`, `nuclearChargeAndChainFuses`, `fissureFuseAndMediumBlast`, `dudSalvageAndSaltedFallout` and `fireworksFuelColorMessageAndTiming`. The server suite checks entity creation and parameters without simulating a complete nuclear event. Client models, particle blending and audio remain visually or audibly unverified.

## File inventory

New Java files under `src/main/java/com/hbm/port/block/bombs2/` total 1,216 lines.

| Java file | Lines |
| --- | ---: |
| `BlockCrashedBomb.java` | 127 |
| `BlockFireworks.java` | 108 |
| `BlockFissureBomb.java` | 109 |
| `BombEffect.java` | 80 |
| `BombFloat.java` | 84 |
| `Bombs2Client.java` | 137 |
| `Bombs2GameTests.java` | 257 |
| `Bombs2Registration.java` | 103 |
| `MukeParticle.java` | 111 |
| `PoweredBomb.java` | 100 |

Under `machine/assembly/`, `AssemblyDataGameTests.java` has 223 lines with five replacements and `AssemblyGameTests.java` has 441 lines with three replacements.

| New files | Lines |
| --- | ---: |
| Eight blockstates, crashed 16 and seven others 7 each | 65 |
| Eight block models, crashed 3, flame 6, fireworks and fissure 8 each, other four 7 each | 53 |
| Eight item models, crashed 8 and seven others 3 each | 29 |
| Five OBJ loader JSON files at 11 each | 55 |
| OBJ files for balefire 2,011, conventional 940, nuke 799, salted 1,411 and ring 808 | 5,969 |
| `surface.mtl` | 3 |
| Eight loot tables, crashed 28, miner 4 and six others 19 each | 146 |
| Crafting recipes, fissure 26 and three others 23 each | 95 |
| `data/hbm/recipes/assembly/float_bomb.json` | 34 |
| `data/hbm/tags/blocks/bombs2_mineable.json` | 12 |
| Ten language fragments at 13 each | 130 |
| `merge/bombs2/TEST_OUTPUT.txt` | 206 |
| 25 PNG files | binary |
