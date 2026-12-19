# Steel connected textures - fragment selection

`deco_steel` and `deco_rusty_steel` are `BlockDecoCT` in the original: their textures merge with adjacent steel blocks through the CT system (`render.block.ct`). The port renders them as plain cubes and had no CT code at all.

## This step

`com.hbm.port.client.ct.SteelCT` ports the fragment selection of `CT`/`CTContext`:

- `cornerType(horizontal, corner, vertical)` returns the original family mask (`F`, `C`, `J`, `H`, `V`).
- `faceFragments(neighbours)` computes the four corner fragments of one face from the eight lexical neighbours (`TL, TC, TR, CL, CR, BL, BC, BR`), with the original corner position bits.
- `family`, `right` and `bottom` decode a fragment for the renderer.

`SteCTGameTests` pins the mask rules, the isolated face (four `F` fragments), the fully connected face (`C` family with the four corner bits) and a vertical-only face (`V` family on the top corners).

## Neighbour-aware model

`CTModel` is a baked model for the two steel blocks. 1.20.1 gives `getQuads` no level or position, so `getModelData` resolves the eight neighbours of every face once per block and stores the 24 fragment ids in a `ModelData` property; `getQuads` then emits four 8x8 quadrant quads per face with UVs taken from the base sprite (`F` family, 2x2 grid) or the 32 px `_ct` sprite (4x4 grid, offset for the V/H/J families). Without model data (item rendering) it falls back to the plain base cube.

`CTGeometry`/`CTGeometryLoader` provide the `hbm:ct` geometry loader, registered on `ModelEvent.RegisterGeometryLoaders` in `CTClientSetup`. The block models use the loader, while the item models keep a plain cube parent so the inventory icon is unchanged. The two `_ct` textures were copied from the original.

## Validation

`SteelCTGameTests` and `Deco3GameTests`: 9 required tests passed. Full build passed. The merged look still needs a manual client check, which cannot run in this session.
