# Radiation and contamination blocks

The initial ID and class search found no aliases for the 11 requested blocks. `MissileRegistration.SELLAFIELD` registers `sellafield_slaked`, the end product of Sellafite decay. `sellafield_bedrock` and the unported fluid `corium_block` are separate blocks. Fallout already has `NukeRegistration.FALLOUT`.

`RadiationBlocksRegistration.register(IEventBus)` is guarded and called from `FMLConstructModEvent`. The client subscriber registers the inventory model property. Merge the ten `lang_*.json` fragments into their respective locale files. The slice tag is referenced from the vanilla pickaxe tag. Four entries are appended to the beacon base tag.

## Original values and mechanics

Values come from `blocks/ModBlocks.java`, `blocks/generic`, `blocks/BlockBase.java` and `hazard/HazardRegistry.java`. H/R are the declared hardness and resistance. An asterisk marks omitted `setResistance`, mapped to 0 following the port's deco convention. All blocks emit zero light. The first eight require a pickaxe for drops. Except where indicated, drops are one self, including with Fortune and Silk Touch.

| ID | 1.7.10 class | H/R | Sound | Item radiation | Placed behavior |
|---|---|---|---|---:|---|
| `block_corium` | BlockHazard | 100/6000 | stone | 150 | +15 every 20 ticks |
| `block_corium_cobble` | BlockOutgas | 100/6000 | stone | 150 | No chunk emission. Random tick selects one face for radon, neighbor change rolls 1/3 for all faces, ordinary break emits at the source. |
| `block_trinitite` | BlockHazard | 5/10 | stone | 1 | +0.1 every 20 ticks, beacon base |
| `block_waste` | BlockNuclearWaste | 5/10 | stone | 150 | +15 every 20 ticks, dense radon, RADFOG, beacon base |
| `block_waste_painted` | BlockNuclearWaste | 5/10 | stone | 150 | +15 every 20 ticks, dense radon, RADFOG, beacon base |
| `block_waste_vitrified` | BlockNuclearWaste | 5/10 | stone | 75 | +7.5 every 20 ticks, dense radon, RADFOG, beacon base |
| `crystal_hardened` | BlockGeneric | 15/∞ | stone | 0 | No creative tab |
| `sellafield` | BlockSellafield | 5/0* | stone | 0.5, 1, 2.5, 4, 5, 10 | Random tick adds 0.5 × (stage + 1). Stage 1–5 steps down with chance 1/15. Stage 0 slakes with chance 1/25. Walking applies radiation for 600 ticks at amplifiers 0, 1, 2, 3, 4, 10. Drops preserve stage. |
| `waste_leaves` | WasteLeaves | 0.1/0* | grass | 0 | Random decay 1/30, particle 1/7 with air below. No drops even with Silk Touch. |
| `waste_trinitite` | BlockTrinitite | 0.5/2.5 | sand | 0 | Walking applies radiation for 100 ticks at amplifier 2. Particle 1/5. One trinitite, no Fortune bonus, Silk Touch returns ore. |
| `waste_trinitite_red` | BlockTrinitite | 0.5/2.5 | sand | 0 | Same as regular ore. |

`BlockOre`'s comparisons against `block_waste` and `block_trinitite` are unreachable because both derive from `BlockHazard`. Cobble's `tickRate` of 1 never schedules a repeating tick in the original. Dense radon selects one direction before rolling 1/2 each scheduled tick. RADFOG emits one `townaura` particle per exposed face, mapped to `MYCELIUM`.

## Dependencies and differences

- `gas_radon`, `gas_radon_dense` and `leaves_layer` are separate audit entries absent in this worktree. Registry lookups allow emission into air and falling layers when available. Until then no gas or layer appears. Leaf decay still runs. Falling layers use time 2 and disable item drops. Vanilla falling dust with the leaf texture approximates the custom `deadleaf` particle.
- The original `ItemNuclearWaste` drop `trinitite` was missing. Added it with the port's `NuclearWasteItem` and item hazard 0.1. That class lacks the legacy custom dropped entity and unlimited lifespan.
- Sellafite uses `stage=0..5` and `BlockStateTag` to retain metadata through loot, pick block, creative variants and placement. All four original slaked PNGs were byte-checked, including the existing base. The 24 derived textures bake `RGBMutatorInterpolatedComponentRemap` using the original six color pairs and bounds 0x858384 and 0x434343. Four equal-weight models per stage and ore use the modern position seed, so individual coordinates can select different variants. The inventory uses variant zero. Original static and ore textures were copied byte for byte.
- Each locale has 18 entries. German uses legacy `_0` through `_4` and `_core` names. French lacks 12 entries and uses the original English names for those keys.

## Crafting and verification

`MineralRecipes` defines 3×3 compression and single-block unpacking for trinitite and nuclear waste. Painted waste also unpacks into nine nuclear waste. `CraftingManager` defines shapeless yellow dye plus waste, sand plus trinitite and red sand plus trinitite. These eight recipes are included. Vitrified compression and unpacking need missing `nuclear_waste_vitrified` items. Smelting to `glass_trinitite` and Sellafite shredding are outside crafting.

`WasteGameTests.skippedWasteRecipesStayAbsent` previously required the three block items to be absent. It now requires all three and exactly 69 waste-output recipes (67 existing plus two unpacking recipes). The absent vitrified ingredients and cold-waste checks remain. `RadiationBlocksGameTests` adds eight tests covering registration and properties, hazards, scheduled emissions and gas rolls, six-stage decay and drops, walking effects, normal/Silk/Fortune loot, leaf decay and all eight crafting grids.

After removing `run/world`, `gradlew.bat build runGameTestServer --console=plain --no-daemon --max-workers=2` built the JAR and completed 1,562 tests. All eight new tests passed. The sole failure was `AssetGapContentGameTests.fragmentCoverage` at line 98. It requires all 127 `assets2` audit keys to be absent, but all 127 already exist in the English locale, including `block.hbm.machine_mining_laser_part`. The unrelated audit and existing locales are outside this slice. Gradle exited 1. See `TEST_OUTPUT.txt` for the complete run.

## File inventory

| Path under `src/main` unless indicated | Lines |
|---|---:|
| `java/com/hbm/port/block/radiation/RadiationBlocksRegistration.java` | 83 |
| `java/com/hbm/port/block/radiation/RadiationBlocksClient.java` | 21 |
| `java/com/hbm/port/block/radiation/Outgas.java` | 83 |
| `java/com/hbm/port/block/radiation/SellafiteBlock.java` | 68 |
| `java/com/hbm/port/block/radiation/TrinititeOre.java` | 32 |
| `java/com/hbm/port/block/radiation/WasteLeaves.java` | 44 |
| `java/com/hbm/port/block/radiation/RadiationBlocksGameTests.java` | 215 |
| `java/com/hbm/port/radiation/source/HazardRegistry.java` | 264 |
| `java/com/hbm/port/material/waste/WasteGameTests.java` | 440 |
| `resources/assets/hbm/blockstates` (11) | 180 |
| `resources/assets/hbm/models/block` (40) | 241 |
| `resources/assets/hbm/models/item` (12) | 46 |
| `resources/assets/hbm/textures` (20 new original PNGs and 24 derived PNGs) | binary |
| `resources/data/hbm/loot_tables/blocks` (11) | 251 |
| `resources/data/hbm/recipes` (8) | 121 |
| `resources/data/hbm/tags/blocks/radiationblocks_mineable.json` | 13 |
| `resources/data/minecraft/tags/blocks/mineable/pickaxe.json` | 290 |
| `resources/data/minecraft/tags/blocks/beacon_base_blocks.json` | 43 |
| `merge/radiation1/lang_*.json` (10) | 200 |
