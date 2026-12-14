# Decorative pipes

## Verification

Both full runs of `gradlew.bat build runGameTestServer --console=plain` completed with one failure, `custommissilefliesanddetonateswiththewarhead`. The clean-world retry ran 1,617 tests. See `TEST_OUTPUT.txt` lines 153–155. All seven pipe tests passed, covering registration and tag membership, properties, grate sound, placement and rotation, bounds and neighbors, harvesting and loot, and shredding. Static checks verified mesh indices, original texture bytes, all 24 model/material mappings, item parents, loot IDs and locale key counts. Client rendering was not visually tested.

| Files | Count | Total lines |
|---|---:|---:|
| DecoPipesRegistration.java | 1 | 92 |
| DecoPipesGameTests.java | 1 | 143 |
| Stairs1Registration.java | 1 | 145 (+6, −2) |
| Blockstates | 24 | 384 |
| Block models | 24 | 312 |
| Item models | 24 | 72 |
| OBJ meshes | 4 | 1,426 |
| MTL libraries | 6 | 72 |
| PNG textures | 14 | binary |
| Loot tables | 24 | 456 |
| Pickaxe tag | 1 | 29 |
| Crafting and shredder recipes | 52 | 824 |
| Language fragments | 10 | 260 |
| TEST_OUTPUT.txt | 1 | 199 |

## Block details

`ModBlocks` registers 24 iron `BlockPipe` variants. The port uses `RotatedPillarBlock` for face placement and structure rotation (Y = 0, X = 4, Z = 8). All inherit full selection and collision, have no neighbor connections or block entity, emit no light, and use no occlusion. Strength follows the port convention of copying the registration arguments. The original tooltip reads “Purely decorative”.

| ID | Class | Mesh | Axis, bounds, connections | Hardness / resistance | Sound | Light | Drop |
|---|---|---|---|---|---|---|---|
| `deco_pipe` | DecoPipeBlock | single | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_rusted` | DecoPipeBlock | single | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_green` | DecoPipeBlock | single | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_green_rusted` | DecoPipeBlock | single | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_red` | DecoPipeBlock | single | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_marked` | DecoPipeBlock | single | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_rim` | DecoPipeBlock | rim | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_rim_rusted` | DecoPipeBlock | rim | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_rim_green` | DecoPipeBlock | rim | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_rim_green_rusted` | DecoPipeBlock | rim | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_rim_red` | DecoPipeBlock | rim | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_rim_marked` | DecoPipeBlock | rim | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_quad` | DecoPipeBlock | quad | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_quad_rusted` | DecoPipeBlock | quad | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_quad_green` | DecoPipeBlock | quad | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_quad_green_rusted` | DecoPipeBlock | quad | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_quad_red` | DecoPipeBlock | quad | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_quad_marked` | DecoPipeBlock | quad | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_framed` | DecoPipeBlock | framed | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_framed_rusted` | DecoPipeBlock | framed | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_framed_green` | DecoPipeBlock | framed | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_framed_green_rusted` | DecoPipeBlock | framed | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_framed_red` | DecoPipeBlock | framed | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |
| `deco_pipe_framed_marked` | DecoPipeBlock | framed | X/Y/Z, full, fixed | 2 / 5 | grate | 0 | self |

`RenderPipe` types 0/1/2/3 use pipe, rim, quad and rim plus frame respectively. Forge OBJ files translate the original vertices by half a block, bind materials and reindex the combined frame. Cutout rendering preserves the mesh holes. All 14 PNGs are byte-identical. `ModSoundTypes.grate` uses stone break/place and `step.metalBlock` at volume 0.5 and pitch 1.0. Hit and fall use the stone defaults.

## Integration and differences

- `DecoPipesRegistration.register(bus)` is guarded and called by the construct subscriber. Merge `#hbm:decopipes_mineable` into the vanilla pickaxe tag for tool speed. Until then the harvest check uses stone's basic pickaxe requirement.
- This checkout registered stairs before their base blocks. Forge failed to start on `asphalt`, then `brick_fire` when only the Deco2 dependency was moved. `Stairs1Registration` now binds its deferred registers at construct time after both dependencies. This separate startup fix can be omitted if the integration branch already orders those registrations correctly.
- Merge the ten language fragments by key. `fr_FR.lang` lacks all 24 names, so `fr_fr` uses original English fallback text.
- `CraftingManager` defines 28 crafting recipes. The six-pipe output needs two `STEEL.pipe()` inputs. This autogenerated material is absent here. Its recipe activates only with a populated `forge:pipes/steel` tag. The separate deprecated `pipes_steel` item was never registered as that ore dictionary input. Rust uses `hbm:powder_iron` because the port lacks an iron dust tag. Marked pipes use green dye on green pipes. Each of the 24 `ShredderRecipes` entries returns one steel powder.
