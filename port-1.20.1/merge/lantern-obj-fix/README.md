# Lantern OBJ index fix

`models/lighting/lantern.obj`, `lantern_broken.obj` and `lantern_item.obj` referenced texture coordinates (`vt 189`) while containing no `vt` entries at all. `TesrObjMesh` reads the `vt` index whenever it is non-empty, so the lookup threw and the lantern block models (`lantern`, `lantern_behemoth`, `lantern_item`, `lantern_behemoth_item`) never baked.

## Fix

Every face token was rewritten from `v/vt/vn` to `v//vn` in the three files. Vertex positions and normals are untouched; the loader's documented fallback for absent UVs (0, 0) now applies. No other OBJ in the 441-file model set has an out-of-range face index.

`LightingGameTests.lanternObjFacesOnlyReferenceExistingVertices` is the regression: it counts the global `v`/`vt`/`vn` entries and validates every face reference in the three files.
