# Steel connected textures - fragment selection

`deco_steel` and `deco_rusty_steel` are `BlockDecoCT` in the original: their textures merge with adjacent steel blocks through the CT system (`render.block.ct`). The port renders them as plain cubes and had no CT code at all.

## This step

`com.hbm.port.client.ct.SteelCT` ports the fragment selection of `CT`/`CTContext`:

- `cornerType(horizontal, corner, vertical)` returns the original family mask (`F`, `C`, `J`, `H`, `V`).
- `faceFragments(neighbours)` computes the four corner fragments of one face from the eight lexical neighbours (`TL, TC, TR, CL, CR, BL, BC, BR`), with the original corner position bits.
- `family`, `right` and `bottom` decode a fragment for the renderer.

`SteCTGameTests` pins the mask rules, the isolated face (four `F` fragments), the fully connected face (`C` family with the four corner bits) and a vertical-only face (`V` family on the top corners).

## Next step

The neighbour-aware renderer (a BER drawing each face quadrant with the rotated quarter of the base texture) is not written yet.
