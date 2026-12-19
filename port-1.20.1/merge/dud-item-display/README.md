# Dud bomb item size

The crashed-bomb item switches to the dud models through item overrides (`hbm:dud` 1..3), so those block models are what the inventory slot renders. They inherited `minecraft:block/block` display transforms, i.e. the full 0.625 block scale, which made the whole 3D bomb fill the slot.

The four dud models (`dud_conventional`, `dud_nuke`, `dud_salted`, `dud_balefire`) now carry explicit display transforms with a 0.4 GUI scale and matching ground/fixed/hand scales. The `display` section is only used when the model is rendered as an item, so world rendering is unchanged.

## Steel block

`deco_steel` and `deco_rusty_steel` are `BlockDecoCT` in the original: connected textures through the fragment stitcher (`IBlockCT`/`CTStitchReceiver`). The port renders them as plain cubes and has no CT system, which is why adjacent steel blocks do not merge. Porting the stitcher and a neighbour-aware renderer is the next step.

## Validation

Full build passed.
