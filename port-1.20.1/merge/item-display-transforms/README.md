# Missing item display transforms

Eighteen block items rendered through a model chain that never defined `display`, so the item renderer used the identity transform: oversized and off-centre in the inventory, in hand and on the ground. This is the same defect the landmine models had.

## Fixed models

- Sixteen block models got `"parent": "minecraft:block/block"`: `balefire`, `barrel_steel`, the four `charge_*_plate` models, `leaves_layer_height2`, the five sellafield ores, `ore_volcano`, `rbmk_display_blank_item`, `turret_rust_cube` and `wood_barrier_item`. The parent only contributes display transforms and `gui_light`; it has no elements, so world rendering is unchanged.
- `crate_can` and `crate_supply` are forge OBJ block models, so their `models/item` files carry the standard block display block (and `gui_light: side`) directly instead of relying on the custom loader to inherit a parent.

`ItemDisplayGameTests.blockItemModelsInheritDisplayTransforms` resolves the parent chain of all eighteen item models and requires a `display` entry.
