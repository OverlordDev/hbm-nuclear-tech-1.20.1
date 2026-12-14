# Stairs and pink wood

`Stairs1Registration.register(IEventBus)` is guarded and runs from `FMLConstructModEvent`. The 13 stone stairs appear in Building Blocks. The five pink blocks have items but retain the original hidden creative status. Merge `#hbm:stairs1_mineable` into the shared pickaxe tag and the ten `lang_*.json` fragments into their matching locales.

## Blocks

All emit 0 light. Strength uses the port's hardness and resistance convention. Stone stairs require a correct tool. All stairs use vanilla facing, half, shape and waterlogging and drop themselves. Wood uses wood sounds, lava ignition and 300 fuel ticks per item. The original registers no fire spread or flammability values for pink blocks. The 13 other blocks use stone sounds and provide no fuel.

| Block | Forge class | Hardness | Resistance | Base or mechanics |
|---|---|---:|---:|---|
| `asphalt_stairs` | AsphaltStairs | 15 | 120 | `asphalt` applies 1.5× X/Z on client player input, with blue 50% tooltip |
| `brick_asbestos_stairs` | StoneStairs | 5 | 1000 | `brick_asbestos` texture only |
| `brick_compound_stairs` | StairBlock | 15 | 400 | `brick_compound` |
| `brick_ducrete_stairs` | StairBlock | 15 | 750 | `brick_ducrete` |
| `brick_fire_stairs` | StairBlock | 5 | 35 | `brick_fire` |
| `brick_light_stairs` | StairBlock | 5 | 20 | `brick_light` |
| `brick_obsidian_stairs` | StairBlock | 15 | 120 | `brick_obsidian` |
| `concrete_asbestos_stairs` | StairBlock | 15 | 150 | `concrete_asbestos` |
| `ducrete_smooth_stairs` | StairBlock | 20 | 500 | `ducrete_smooth` uses `ducrete` texture |
| `ducrete_stairs` | StairBlock | 20 | 500 | `ducrete` uses `ducrete_tile` texture |
| `lightstone_bricks_stairs` | StoneStairs | 2 | 15 | `lightstone` metadata 2 texture only |
| `lightstone_tile_stairs` | StoneStairs | 2 | 15 | `lightstone` metadata 1 texture only |
| `reinforced_brick_stairs` | StairBlock | 15 | 300 | `reinforced_brick` |
| `pink_log` | RotatedPillarBlock | 0.5 | 2 | Oak bark and pink ends on X, Y or Z. Drops self |
| `pink_planks` | Block | 0 | 0 | Pink plank cube, drops self |
| `pink_stairs` | StairBlock | 0 | 0 | `pink_planks` |
| `pink_slab` | PinkSlab | 0 | 0 | Top or bottom drops one. Combining creates `pink_double_slab`. Native double state also drops two |
| `pink_double_slab` | Block | 0 | 0 | Full plank cube drops two `pink_slab` |

## Recipes and source details

- Added 13 shaped recipes from `CraftingManager`. Six matching base blocks produce four stairs for the ten available stone bases and pink planks. One pink log produces four planks. Three planks in a row produce six slabs.
- Skipped three recipes because `brick_asbestos` and both `lightstone` variants lack registered blocks and items. These stairs delegate to vanilla stone with explicit strength and resistance. Their original PNGs are copied byte for byte, with dots in lightstone filenames converted to underscores. Pink log and planks are also byte-identical copies. All reused HBM textures matched the originals.
- `BlockGenericStairs.recipeGen` precedes a duplicate pink stair recipe yielding six. Only the requested four-output version is included. No double slab recipe exists.
- `BlockPinkLog` inherits the original log constructor's resistance floor from hardness 2 before `ModBlocks` lowers hardness to 0.5. Pink planks and slabs have no explicit strength. The original uses a vanilla slab superclass. The port preserves a separate double ID on placement and supports the vanilla double state in models and loot.
- Original translations are used where available. Missing keys fall back to English, including the French fragment. The unnamed double slab reuses the localized single slab name.

## Verification

`Stairs1GameTests` covers registration, properties and tag membership, fuel and log axes, both slab combinations, loot, horizontal motion and server gating, all available stair recipes, and pink wood conversions. The dedicated server exercises the shared speed calculation, not client rendering or keyboard input.

After deleting `run/world`, ran `.\gradlew.bat build runGameTestServer --console=plain` with the worktree's lazy utility sound lookup. All eight tests in `stairs1:1` passed. The full run completed 1,553 tests with two required failures. `fragmentcoverage` rejects `block.hbm.machine_mining_laser_part`, already present in `en_us.json` at line 2929. `landminetriggersonlywhenprimed` also failed. See `TEST_OUTPUT.txt` for the full run.

## File counts

| Files | Count | Lines total |
|---|---:|---:|
| Stairs1Registration.java | 1 | 151 |
| Stairs1GameTests.java | 1 | 169 |
| Blockstates | 18 | 2969 |
| Block models | 48 | 378 |
| Item models | 18 | 54 |
| Loot tables | 18 | 359 |
| Pickaxe tag | 1 | 18 |
| Recipes | 13 | 230 |
| Language fragments | 10 | 200 |
| Original PNGs | 5 | binary |
| TEST_OUTPUT.txt | 1 | 526 |
