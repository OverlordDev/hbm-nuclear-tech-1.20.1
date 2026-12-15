# Deco4 for Forge 1.20.1

`com.hbm.port.block.deco4.Deco4Registration.register(IEventBus)` is synchronized and guarded. The MOD bus subscriber calls it during `FMLConstructModEvent`. No change to `HbmPort.java` is required. The 31 block IDs have matching BlockItems, with 29 visible in Building Blocks. Merge the ten `lang_*.json` fragments into the corresponding locale files.

## Original values and behavior

The source is `ModBlocks.java` lines 1444, 1467, 1527, 1537–1538, 1561 and 2190–2191, plus the classes below. Resistance follows the port convention of copying the `setResistance` argument into `strength`. All variants emit zero light. Each drops one matching item unless indicated.

| Original ID | Original class → port class | Hardness | Resistance | Sound | Mechanics |
|---|---|---:|---:|---|---|
| `boat` | DecoBlock → DecoBlock | 10 | 10 | metal | Non-occluding full collision. Records placer yaw. Fixed Duchess Gambit orientation. Asphalt particles. |
| `boxcar` | DecoBlock → DecoBlock | 10 | 10 | metal | Non-occluding full collision. Model rotates with placer yaw. Boxcar particles. |
| `lightstone` | BlockLightstone → Block | 2 | 15 | stone | Five full cubes. Metadata 3 and 4 have separate top and bottom sprites. |
| `stones_slab` | BlockMultiSlabMeta → LightstoneSlab | 2 | 15 | stone | Tile or bricks. Y 0–8 or 8–16. Matching halves combine into the corresponding double ID. |
| `stones_double_slab` | BlockMultiSlabMeta → LightstoneSlab.Double | 2 | 15 | stone | Full cube. Pick one single, drop two singles. Hidden from creative. |
| `platemetal` | BlockEnumMultiCT → Deco4Registration.Platemetal | 5 | 10 | ModSoundTypes.platemetal | 15 full cubes. Connects across colors. Place and break use `block.platemetalPlace`, step uses `step.platemetal`, volume and pitch 1. |
| `vinyl_tile` | BlockEnumMulti → Block | 10 | 60 | glass | Large and small full cubes with rock harvesting. |
| `wood_structure` | BlockWoodStructure → WoodStructure | 5 | 15 | wood | Roof Y 0–3, ceiling Y 14–16. Scaffold collision X/Z 1–15, Y 0–16, full selection, only top sturdy. Player climbing. |

Coordinates use sixteenths. Vehicle placement maps yaw 0/90/180/270 to south/west/north/east. Neither supports the steel screwdriver cycle. Wood uses the axe tag and vanilla legacy wood fuel time of 300 ticks. The other 28 entries require a pickaxe through `#hbm:deco4_mineable`. Both vanilla mineable tag files include the new entries. Scaffold contact uses `EntityEffectHandler` limits of ±0.15 horizontally and −0.15 downward, sneak stops descent, horizontal collision sets Y to 0.2 and fall distance resets. The Forge ladder hook is player-only.

## Metadata names

In each row the first variant keeps the unsuffixed ID. Following variants append `_` and the listed token. The order comes from `BlockEnums`, `BlockWoodStructure.EnumWoodStructure` and the two slab material arrays.

| Family | Metadata in ascending order |
|---|---|
| `lightstone` | unrefined, tile, bricks, bricks_chiseled, chiseled |
| `stones_slab`, `stones_double_slab` | tile, bricks (lightstone metadata 1 and 2) |
| `platemetal` | base, black, white, red, green, light_gray, blue, purple, cyan, pink, lime, yellow, light_blue, magenta, orange |
| `vinyl_tile` | large, small |
| `wood_structure` | roof, scaffold, ceiling |

## Recipes and integration

* `CraftingManager` supplies 30 crafting recipes. Lightstone uses three stone and limestone powder for four, then the two square conversions, two chisel conversions, two slab and two stair recipes. The stair outputs already exist in `stairs1`.
* Platemetal has 14 dye rings using Forge dye tags and one wildcard reset. `AnvilRecipes` adds tier-one iron plate ↔ four base platemetal. `AnvilRecipePortGameTests` now checks the exact construction count of 91, up from 89. Deco4 tests validate both conversions.
* Vinyl uses four polymer plates around light bricks, a square of four large tiles for four small, and one small back to one large. Wood uses wooden slabs and oak fences for 16 roofs, 16 ceilings or four scaffolds. The shredder returns 32 steel powder per boxcar.
* No original boat crafting recipe was found. The separate boxcar component recipe requires absent `det_nuke` and is omitted.

## Adaptations and verification

* The rendering-only legacy vehicle tile entity is replaced by Forge OBJ models. Vertex translations and material bindings adapt the original meshes to the block origin. The old infinite render bounds and 256-block tile renderer distance now follow chunk rendering. Item display transforms use Forge conventions. No client visual run was performed.
* `PlatemetalModel` uses the port's pile renderer pattern and the original `CTContext` and `IconCT` quadrant lookup. Multipart wood models use neighbor state for roof extensions and scaffold stacking. Inventory wood models use standard block display transforms.
* Slab placement disables waterlogging and routes merges to the separate double block. Vanilla `SlabBlock` still exposes its extra properties to commands. Double IDs reuse the original single slab names because the originals have no separate translations. Missing locale entries use original `en_US` strings. All 43 new PNG files and the reused asphalt PNG were compared byte-for-byte with the originals.
* With `run/world` removed, `.\gradlew.bat build runGameTestServer --console=plain` passed all 1,846 required tests including nine `Deco4GameTests`. The final log is `TEST_OUTPUT.txt`. No commit was made.
