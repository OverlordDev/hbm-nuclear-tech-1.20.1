# Material storage blocks

`MaterialBlocksRegistration.register(IEventBus)` is guarded and runs from `FMLConstructModEvent`. Merge both vanilla tag references and the Ac-227 constant and lookup in `radiation/source/HazardRegistry.java`. Merge the 10 `lang_*.json` fragments by key. The original French file has only australium, combine steel and desh here. Its other 15 entries use the original English strings.

## Original registrations and mechanics

Strength gives the literal `ModBlocks` hardness and resistance, following `NuclearMaterials`. All emit zero light, have no gravity and drop themselves. Iron and rock require a pickaxe with no extra tier. Cloth has no tool requirement. The beacon tag implements the unconditional `BlockBeaconable.isBeaconBase` and `BlockHazard.makeBeaconable` rules. The three pillars support X, Y and Z and default to Y.

| Block | Original class | Strength | Sound | Beacon | Mechanics and crafting input |
|---|---|---|---|---|---|
| block_actinium | BlockHazard | 5 / 10 | metal | yes | ingot_actinium, 300 stack hazard per block, 30 per 20 ticks placed |
| block_australium | BlockBeaconable | 5 / 10 | stone | yes | ingot_australium, uncommon item |
| block_bakelite | BlockBeaconable | 3 / 5 | piston (stone) | yes | ingot_bakelite |
| block_boron | BlockBeaconable | 5 / 10 | metal | yes | ingot_boron |
| block_cadmium | BlockBeaconable | 5 / 90 | metal | yes | ingot_cadmium |
| block_cdalloy | BlockBeaconable | 5 / 70 | metal | yes | ingot_cdalloy |
| block_coke | BlockCoke | 5 / 10 | metal | no | coke_coal, coke_lignite, coke_petroleum, flammability 5, spread 10, fuel 32000 ticks |
| block_combine_steel | BlockBeaconable | 5 / 600 | metal | yes | ingot_combine_steel |
| block_desh | BlockBeaconable | 5 / 300 | metal | yes | ingot_desh |
| block_dineutronium | BlockBeaconable | 5 / 60000 | metal | yes | ingot_dineutronium |
| block_dura_steel | BlockBeaconable | 5 / 200 | metal | yes | ingot_dura_steel |
| block_euphemium | BlockBeaconable | 5 / 60000 | metal | yes | ingot_euphemium missing, epic item |
| block_euphemium_cluster | BlockRotatablePillar | 5 / 60000 | stone | no | axis, epic item, no crafting recipe |
| block_fiberglass | BlockRotatablePillar | 5 / 15 | wool | no | axis, cloth, ingot_fiberglass |
| block_insulator | BlockRotatablePillar | 5 / 10 | wool | no | axis, cloth, plate_polymer |
| block_lanthanium | BlockBeaconable | 5 / 10 | metal | yes | ingot_lanthanium |

`OreDictManager.AC227` uses `HazardRegistry.ac227 = 30`. The registered `HazardBlock` uses the port's existing block factor of 10 and scheduled emission factor of 0.1. Bakelite uses the modern stone equivalent of `soundTypePiston`. Australium uses the original default sound. `ItemOreBlock` and `ItemBlockLore` supply the uncommon and epic rarities.

## Recipes and assets

`crafting/MineralRecipes.java` supplies 16 complete pairs in `data/hbm/recipes/materials1`. Each uses a shaped 3×3 compression and a shaped 1×1 reverse recipe yielding nine. The missing `hbm:ingot_euphemium` prevents both euphemium recipes. The cluster occurs in centrifuge processing, outside crafting.

`EnumCokeType` metadata 0, 1 and 2 map to `block_coke`, `block_coke_lignite` and `block_coke_petroleum`. They use the matching `PyroCokerRegistration` items. `FuelHandler` gives each block 200 × 160 ticks. Each variant has its own name, model and self-drop. All 21 PNGs were compared byte for byte with `textures/blocks` in the original assets.

`main/CraftingManager.java` supplies two additional shaped recipes for `shimmer_head` and `shimmer_axe_head`. Both consume two Desh blocks via `forge:storage_blocks/desh` and use the existing steel and tungsten tags.

## Verification

Nine `MaterialBlocksGameTests` cover block and item registration, rarity, both strength groups, light, sound, beacon membership, harvest, radiation scheduling, pillar rotation, coke fire and fuel values, and all 34 loaded recipes. See `TEST_OUTPUT.txt` for the full Gradle run.
