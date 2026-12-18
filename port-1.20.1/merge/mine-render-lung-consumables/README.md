# Landmine rendering and lung-affecting consumables

Small follow-ups from the "unfinished port" audit, on `fix/remaining-ore-hazards`.

## Landmine rendering

The five `mine_*` block models had no `parent` and no `render_type`:

- Their textures are binary cut-outs (every texel is either alpha 0 or alpha 255), but the models rendered in the solid layer, so the transparent texels were drawn as opaque geometry.
- Without `minecraft:block/block` as the parent, the block items had no standard GUI/hand/ground display transforms, which made them render crooked.

All five models now declare `"parent": "minecraft:block/block"` and `"render_type": "minecraft:cutout"`. Their element bounds already matched the `LandmineKind` collision boxes exactly and are unchanged. `ExplosivesGameTests.landmineModelsMatchTheirShapesAndItemTransforms` pins the parent, the render type and the bounds against the collision box for every kind.

## Lung counters on consumables

The port skipped three original lung-counter effects with stale "not ported" comments:

- `cigarette`: +2000 black lung and +2000 asbestos, in addition to the existing +100 RAD.
- `siox`: clears asbestos and caps black lung at `maxBlacklung / 5`.
- `pill_herbal`: the same reset as siox, in addition to its existing effects and -100 RAD.

`ItemPill`/`ItemCigarette` values are copied verbatim. `OreDustGameTests.lungConsumablesMatchTheOriginal` checks all three against the counters.
