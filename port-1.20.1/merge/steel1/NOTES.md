# Steel construction and decoration

`com.hbm.port.block.steel.SteelDecoRegistration.register(IEventBus)` has an idempotent guard and an `FMLConstructModEvent` subscriber. The slice works without a change to `HbmPort.java`.

## Original values and behavior

Hardness and resistance use the arguments in `blocks/ModBlocks.java`, following the existing port convention. All seven use iron material, emit zero light, render without occlusion and drop one matching item. The original default step sound is stone. Only the item grate overrides it.

| ID | Original class | Port class | Hardness | Resistance | Mechanics |
|---|---|---|---:|---:|---|
| `steel_corner` | `DecoBlock` | `DecoBlock` | 15 | 15 | Full selection. Collision is two 12×2 arms and a 4×4 cap, all 16 high. Horizontal yaw and reversible screwdriver rotation. |
| `steel_roof` | `DecoBlock` | `DecoBlock` | 5 | 15 | Bottom 1/16 slab with horizontal yaw. Ribs are visual only. |
| `steel_wall` | `DecoBlock` | `DecoBlock` | 5 | 15 | 2/16 panel opposite placement direction. Screwdriver cycles south, west, north, east. Sneak reverses it. |
| `steel_poles` | `DecoSteelPoles` | `DecoBlock` | 5 | 15 | Full cube selection and collision. Faces opposite player yaw. |
| `steel_scaffold` | `BlockScaffold` | `SteelScaffoldBlock` | 5 | 15 | Four frames. Top/bottom clicks use yaw to inset Z or X to 2–14/16. Side clicks inset Y to 2–14/16 and orient along Z or X. No support check, falling or climbing. |
| `steel_grate_wide` | `BlockGrate` | `ItemGrateBlock` | 2 | 5 | Eight 1/8 layers and two sneak offsets at +1 and −1/8. Collision and outline thickness 0.125F − 0.001F. Only layer 0 supports below and 7 above. Stone sounds with `step.metalBlock` steps, volume 0.5 and pitch 1. |
| `fence_metal` | `BlockMetalFence` | `MetalFenceBlock` | 15 | 0.25 | Center 6–10/16, height 1. Separate X and Z collision arms and bounding outline. Joins both variants, gates and opaque full blocks. Straight runs hide the post unless forced. |

`BlockGrate` has no inventory. Living entities walk on it. Item entities and XP orbs have empty collision. Below the original raw metadata threshold `y + meta / 8 + 0.375`, they move down 0.125 with velocity `(0, -0.25, 0)`. Recessed grates break when adjacent collision closes the 0.05 clearance.

## Data and merge

- Merge the ten `lang_*.json` fragments into the corresponding language files. Names and tooltip come from `assets/hbm/lang/*.lang` with English fallback. All four scaffold variants share the original name.
- Include `#hbm:steel1_mineable` in `minecraft:mineable/pickaxe` at merge time. The slice tag contains all eleven IDs. Until then the shared vanilla pickaxe tag does not include these new blocks.
- `main/CraftingManager.java` supplies 15 crafting recipes including four dyes, post conversion both ways, both grate conversions and the scaffold to beam recipe. `inventory/recipes/ShredderRecipes.java` supplies 2 tiny steel powders for poles, 9 for wall or roof, 18 for corner and 4 for each scaffold. Other machines consuming these parts are outside this block slice.
- All 12 PNGs match the original bytes, including existing `steel_beam` and `grate_side`. The model files use the original pole and scaffold OBJ geometry transformed to block coordinates, with Forge material bindings. `ModelSteelRoof` uses the original 64×32 model texture. The registered roof block texture is also included.

## Port differences and verification scope

- Legacy item metadata becomes separate block and item IDs for `_red`, `_white`, `_yellow` and `fence_metal_post`. Orientation and grate heights use block states. Creative entries use the building blocks tab.
- The roof's render-only tile entity becomes a baked model. The grate applies movement in `entityInside` to avoid moving entities during collision queries. Contact timing can differ from the legacy collision-list callback. Fence connections use modern full collision, occlusion and sturdy-face predicates.
- The dedicated server exercises registration, strengths, sounds, light, drops, shapes, placement, tool rotation, support, item/XP behavior, fence joins and recipe outputs. JSON references and PNG equality were checked separately. Client rendering has not been visually tested.

## Test result

After clearing `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` completed 1,656 tests with one required failure, the known `custommissilefliesanddetonateswiththewarhead` case. All ten steel tests passed. The complete log is in `TEST_OUTPUT.txt`. A subsequent `.\gradlew.bat build --console=plain` succeeded with the fixed roof model orientation used by the original renderer.
