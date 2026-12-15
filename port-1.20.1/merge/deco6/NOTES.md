# Deco6 for Forge 1.20.1

The clean-world build succeeded in 16m 11s. All 1,952 required GameTests passed, including 11 Deco6 tests. The beam test checks glass and stone in the structure and the 100-block limit above the world surface to avoid incidental obstructions.

Seven legacy blocks map to 14 block and item IDs in `com.hbm.port.block.deco6`. All use stone sound, emit zero block light, have full cube collision and drop one matching item on harvest. The roof can be harvested by hand. The other 13 IDs use `#hbm:deco6_mineable` through the vanilla pickaxe tag.

| Legacy ID | Port class | Hardness | Resistance | Occludes | Behavior |
| --- | --- | ---: | ---: | --- | --- |
| `concrete_colored_ext` | `BlockConcreteColoredExt` extends `NoSpawnBlock` | 15 | 140 | Yes | Eight variants prevent spawning. Stripe uses machine caps. The red no-spawn line precedes the gold legacy blast readout of 84.0. |
| `deco_asbestos` | `BlockOutgas` | 5 | 10 | Yes | Cloth roof, no Fortune bonus, asbestos gas hooks. |
| `brick_asbestos` | `BlockOutgas` | 5 | 1000 | Yes | Same gas hooks. Each carried stack adds one exposure per tick or wears the fine-particle filter by one. |
| `deco_emitter` | `BlockEmitter` with `EmitterEntity` | 5 | 20 | No | Six directions, 100-block scan every 20 ticks, legacy dye palette, cycling default color and five beam modes. |
| `part_emitter` | `PartEmitter` with `EmitterEntity` | 5 | 20 | Yes | Hand drill cycles off, flame, dark plume and large plume. Range 150. |
| `pole_satellite_receiver` | `SatelliteDish` | 5 | 15 | No | Four horizontal states, independent of neighboring blocks. |
| `pole_top` | `Block` | 5 | 15 | No | Fixed antenna without support or connection checks. |

Concrete metadata 0–7 maps to `concrete_colored_ext` (machine), then suffixes `_machine_stripe`, `_indigo`, `_purple`, `_pink`, `_hazard`, `_sand`, `_bronze`. The displayed legacy blast value uses the 1.7.10 getter conversion of 3/5. The registered resistance uses the original setter argument.

## Integration

- `Deco6Registration.register(IEventBus)` is guarded and called by the `FMLConstructModEvent` subscriber. No entry point edit is needed.
- Merge the ten `lang_<code>.json` fragments into the corresponding HBM languages. Each contains 14 names, `tile.nospawn` and `trait.asbestos`. Missing legacy entries use original English in German, French, Italian, Japanese and Polish. French lacks all names except the two poles. German lacks the particle emitter. Polish lacks sand and bronze. French, Italian, Japanese and Polish lack the no-spawn label. French also lacks the asbestos label.
- Thirteen crafting JSONs cover the eight six-block concrete outputs, shapeless smooth concrete recovery, brick pair, light emitter and both poles. No original crafting recipes were found for the roof or particle emitter. `AnvilRecipes` appends tier 1 roof and tier 2 pole recycling to the selectable list, preserving earlier indices.
- The previous `Deco2GameTests` assertion required `brick_asbestos` to be absent until outgassing existed. Its replacement requires a registered, randomly ticking `deco6.BlockOutgas`. The existing block identity checks remain in place.

## Adaptations and verification

- Random ticks try one adjacent air block. Walking gives a 1/10 server chance above the block and five client particles. Non-silk harvest releases gas into air. The original tick rate of five did not schedule a repeating tick. Brick inventory effects use the existing `GasExposure` and `GasProtection` APIs, including the modern offhand.
- Both emitter types synchronize settings through block entity updates. Beam length is transient. The hand drill cycles effects, the screwdriver widens and `DEFUSER` narrows in 0.125 steps from 0.5 with a 0.125 minimum. The tool hook exists, but no registered defuser item was found. Client ticks generate particles locally, so individual random positions can differ between viewers.
- Forge OBJ models replace render-only pole tiles. The antenna mesh is translated to block coordinates. The dish uses the nine original Techne boxes, UVs and rotations. The server suite does not exercise client rendering, particle appearance or model baking.
- The 15 added PNGs match the legacy bytes. One existing texture was reused. JSON parsing and resource references were checked separately from the server suite.
- `Deco6GameTests` covers registration, harvesting, loot, concrete, both gas blocks, carried brick, beam scan and dye, both tool cycles, both poles and recipes. See `TEST_OUTPUT.txt` for the clean-world `gradlew.bat build runGameTestServer --console=plain` run.
