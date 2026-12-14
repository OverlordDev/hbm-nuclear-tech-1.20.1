# Lighting 1

The request lists 13 IDs. The three remaining audit entries are excluded. Call `LightingRegistration.register(modBus)` at integration time if desired. The guarded `FMLConstructModEvent` entry point already registers the blocks, block items and old lantern block entity. The slice tag `hbm:lighting_mineable` is ready to include in the shared pickaxe tag. Merge the ten `lang_*.json` fragments into their respective assets.

## Original values and implementation

`ModBlocks.java` lines 1479–1493 and the original block constructors set hardness only. Legacy `setHardness(h)` establishes internal resistance `5h` and `getExplosionResistance` divides by five. The table shows effective resistance. Spotlights retain the default stone step sound. No fixture draws HE, consumes operating fluid, outputs redstone or has a manual on/off switch.

| Registry ID | Original class | Hardness | Resistance | Sound | Light | Operation |
|---|---|---:|---:|---|---:|---|
| `lamp_tritium_blue_off` | TritiumLamp | 3 | 3 | Glass | 0 | Power turns on immediately |
| `lamp_tritium_blue_on` | TritiumLamp | 3 | 3 | Glass | 15 | Recheck power loss after 4 ticks |
| `lamp_tritium_green_off` | TritiumLamp | 3 | 3 | Glass | 0 | Power turns on immediately |
| `lamp_tritium_green_on` | TritiumLamp | 3 | 3 | Glass | 15 | Recheck power loss after 4 ticks |
| `lantern` | BlockLantern | 3 | 3 | Metal | 15 | Five vertical parts, glyphid blindness |
| `lantern_behemoth` | BlockLanternBehemoth | 3 | 3 | Metal | 0 | Five vertical parts, torch repair and supply call |
| `lamp_demon` | DemonLamp | 3 | 3 | Metal | 15 | Clicked face, continuous radiation |
| `spotlight_fluoro` | SpotlightModular | 0.5 | 0.5 | Stone | 15 | Powered for 4 ticks turns off, modular, length 8 |
| `spotlight_fluoro_off` | SpotlightModular | 0.5 | 0.5 | Stone | 0 | Unpowered turns on immediately unless broken |
| `spotlight_halogen` | Spotlight | 0.5 | 0.5 | Stone | 15 | Powered for 4 ticks turns off, length 32 |
| `spotlight_halogen_off` | Spotlight | 0.5 | 0.5 | Stone | 0 | Unpowered turns on immediately unless broken |
| `spotlight_incandescent` | Spotlight | 0.5 | 0.5 | Stone | 15 | Powered for 4 ticks turns off, length 2 |
| `spotlight_incandescent_off` | Spotlight | 0.5 | 0.5 | Stone | 0 | Unpowered turns on immediately unless broken |

Spotlights use six-face placement, sturdy backing, no collision and the original direction-dependent selection boxes. Half-extents in local XYZ are `(0.25,0.2,0.15)` for incandescent, `(0.5,0.5,0.1)` for fluorescent and `(0.35,0.25,0.2)` for halogen. Right-click repairs contiguous broken bulbs of the same ID. Fluorescent connections select the first perpendicular neighbour and check the opposite end for a middle piece. `Spotlight.Type.FLUORO` implements `SpotlightModular` in the common spotlight class.

Both lanterns span the base through Y+4, offset 0. Every 20 ticks the regular lantern applies blindness I for 100 ticks to glyphids within a box centred at `(x+0.5,y+5.5,z+0.5)` with half-width 7.5. The old lantern starts intact and dark. A torch repair uses two steel plates and one basic circuit through the port's specialty tool API. It records the previous reputation and starts the 400 countdown. Near and far single horns play at 360 and 280, dual horns at 220 and 100, with respective volumes 10 and 10000 and pitch 1. The crate at zero spawns at Y=300 with Gaussian X/Z offsets scaled by 10. It carries 4–7 basic and 4–5 advanced circuits, max(1, reputation) tokens, one alexandrite at reputation ≥10 or 6–11 diamonds otherwise, and a poppy. Repair increments reputation up to 25. Removing the core decrements reputation down to −25 within the base box expanded by 50.

The demon lamp uses the port's creative contamination type every server tick. The original 100000 value is divided by accumulated resistance (minimum 1) along whole-block steps to the eyes and by squared eye distance. The search box has half-width 25. Distance below 2 also applies 100 in-fire damage. At exactly zero distance the port skips division by zero. `radiation/source/HazardRegistry.java` has a single additional lookup for the original 100000 item hazard.

## Crafting

`CraftingManager.java` lines 435–440 and `WeaponRecipes.java` line 317 provide seven recipes. The two shapeless tritium recipes take any glass, red phosphorus (`powder_fire`), a 1000 mB tritium cell and sulfur for green or aluminium dust for blue. Each makes one off lamp. The cell's existing crafting remainder supplies the empty cell. Lantern uses `PGP /  S  /  S ` with glass panes, glowstone dust and steel beams. Demon uses ` D  / S S` with a closed demon core and steel ingots. Each spotlight recipe makes eight from a vertical column starting with a glass pane. The remaining inputs are fine tungsten wire and iron ingot, mercury ingot and aluminium plate, or bromine powder and steel plate respectively for incandescent, fluorescent and halogen. No old lantern recipe exists.

## Scope and deviations

- `floodlight`, `floodlight_beam` and `spotlight_beam` are out of scope. No projected light blocks are placed. Legacy beams require shared incoming-direction tracking, obstruction updates and back-propagation. Tritium originally projects in six directions with length 8 and colour metadata 1 green or 2 blue. Spotlights use yellow metadata 0 along the facing. Legacy propagation decrements length before placing each cell.
- Per request, loot tables drop the exact ID. Legacy tritium drops the off form, spotlights the on form and old lanterns nothing. Pick-block also uses the registered item. Parts share one footprint teardown. The pickaxe tag remains slice-local.
- Server scheduled ticks replace the stateless lantern and demon tile entities. The old lantern stores broken state on its base, communication data on its block entity and reputation on player persistent data. The original player property service and custom kit are absent. A named vanilla bundle holds the original supplies. No repair HUD, structure generation, automatic broken structure conversion or creative tab edits are included.
- Forge OBJ models use the original meshes transformed into block coordinates and split by fluorescent part. The lantern inventory mesh is scaled to fit. All 14 added PNGs and the two reused steel/rust PNGs were byte-compared to the originals. Static models omit the original pulsing lantern light and demon render effects. Client rendering has not been visually verified.
- Missing off spotlight names use their localized on names. French falls back to original English for all fixtures. Polish uses original English for the lanterns and spotlights. No existing locale files are needed for the fragment generation.

## Verification

`LightingGameTests` has nine tests in batch `lighting`. Coverage includes all 13 registry and item pairs, strength, light, sound, power delays, facing, support, modular click repair, lantern footprint and blindness, old lantern repair and capabilities, demon hazard and scheduling, and all seven recipes. See `TEST_OUTPUT.txt` for the latest full clean-world run of `gradlew.bat build runGameTestServer --console=plain`.

All nine lighting tests passed twice. The first 1593-test run failed only `custommissilefliesanddetonateswiththewarhead`. The clean-world retry passed 1591 of 1593, failing that same test and `landminetriggersonlywhenprimed`. An earlier 1592-test run before the ninth lighting test failed only `fragmentcoverage`. Concurrent changes to `merge/assets2`, `AssetGapContentGameTests` and `LaunchTableGameTests` are outside the lighting changes.
