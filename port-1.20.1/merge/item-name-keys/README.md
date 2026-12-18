# Missing item name translations

A new `ItemDisplayGameTests.everyRegisteredItemResolvesAName` test walks every registered item and compares `ItemStack.getHoverName()` with `Item.getDescriptionId()`. A match means the translation is missing and the inventory shows the raw id.

## Fixed keys

- `item.hbm.upgrade_radius` and `item.hbm.upgrade_health`: the translations existed only as `...name`, a 1.7.10 suffix that 1.20.1 does not append, so both upgrades showed their ids. The values were kept and the keys corrected in English and Russian.
- `block.hbm.brick_forgotten_lock`: the `brick_forgotten` family name ("Block") already existed for the sibling block.
- `block.hbm.wand_structure`: the block has two modes whose names (`...load`/`...save`) were translated, but the shared item id was not.
- `tile.machine_keyforge.name`, `tile.machine_microwave.name`, `tile.machine_rtg_grey.name`: these blocks intentionally override `getDescriptionId()` with legacy keys (pinned by `KeyForgeMiscGameTests`), but only the modern `block.hbm.*` entries existed. The legacy aliases now carry the same English and Russian values.

## Intentionally unnamed

`custom_machine`, `machine_lpw2`, `structure_anchor`, `geysir_chlorine` and `geysir_nether` have no name in the original lang file either and are skipped by the test as technical blocks.
