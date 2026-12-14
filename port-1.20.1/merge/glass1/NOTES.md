# Glass port for Forge 1.20.1

All eight registrations come from `ModBlocks.java` lines 1645–1652 and use `BlockNTMGlassCT` extending `BlockNTMGlass`. All use `SoundType.GLASS`, pass skylight, block zero light and hide shared faces only between identical blocks. Silk Touch returns one matching item for every row.

| ID | Port class | Hardness | Resistance property | Effective blast resistance | Light | Layer | Normal drops |
| --- | --- | ---: | ---: | ---: | ---: | --- | --- |
| glass_ash | GlassBlock | 3 | 3 | 3 | 0 | translucent | none |
| glass_boron | GlassBlock | 0.3 | 0.3 | 0.3 | 0 | cutout | none |
| glass_lead | GlassBlock | 0.3 | 0.3 | 0.3 | 0 | cutout | none |
| glass_polarized | GlassBlock | 0.3 | 0.3 | 0.3 | 0 | cutout | none |
| glass_polonium | GlassBlock | 0.3 | 0.3 | 0.3 | 5 | translucent | none |
| glass_quartz | GlassRegistration.QuartzGlass | 1 | 40 | 24 | 0 | cutout | 1 self |
| glass_trinitite | GlassBlock | 0.3 | 0.3 | 0.3 | 5 | translucent | none |
| glass_uranium | GlassBlock | 0.3 | 0.3 | 0.3 | 5 | translucent | none |

Legacy hardness alone gives effective resistance equal to hardness. Quartz uses packed ice material, `doesDrop=true` and explicit `setResistance(40F)`. Its Forge state hook returns `40 × 3 / 5 = 24` to reproduce the legacy explosion calculation. The property retains 40 for direct callers. Quartz uses the ice map color and normal glass movement. No original block class adds a custom explosion event or tint.

## Recipes and tags

`SmeltingRecipes.java` lines 127–133 provide three available furnace inputs. One `ash_digamma` yields one ash glass with 10 XP. Either `waste_trinitite` or `waste_trinitite_red` yields one Trinity Glass with 0.25 XP. All take the standard 200 ticks.

The port lacks uranium, polonium, boron and lead `sand_mix` inputs for smelting, quartz `sand_mix` for `ArcFurnaceRecipes.java:65`, and the polarized `part_generic` lens for the 2×2 recipe yielding four in `MineralRecipes.java:397`. Those six recipes are omitted.

`OreDictManager.java` lines 634–643 map to `forge:glass` for the six originals excluding quartz and polarized. Uranium, trinitite, polonium and ash also have yellow, lime, red and black item tags respectively.

## Rendering and merge

The legacy `CT.renderID` renderer stitches `_ct` fragments. Static `cube_all` models use the eight byte-identical base PNGs, preserving the original pass and baked colors. Connected borders and the separate polarized lodestar viewing effect in `ModEventHandlerClient` are absent. The server tests do not exercise client rendering.

`GlassRegistration` self-registers at `FMLConstructModEvent` with an idempotent `register(IEventBus)` entry point. Items appear in Building Blocks. During integration, include `#hbm:glass_mineable` in the shared pickaxe tag and merge the ten `lang_*.json` fragments. Legacy French lacks all eight names. Italian and Polish lack polarized. These ten entries use the original English strings.

## Verification

`GlassGameTests` covers registry and tool tags, strength, sound, light, effective resistance, opacity, culling, ordinary drops, Silk Touch and furnace results in seven tests. `TEST_OUTPUT.txt` captures the clean-world `gradlew.bat build runGameTestServer --console=plain` run.

The first run also failed `exposurechamberhullandbreak` and `blastradiiandblockdestruction`. Both passed after moving the seven glass tests to their own batch and deleting `run/world`. On the final run all seven glass tests passed, with only `custommissilefliesanddetonateswiththewarhead` failing among 1,646 tests. Gradle reported failure for `runGameTestServer`. Both built JARs contain byte-identical copies of all eight base textures.
