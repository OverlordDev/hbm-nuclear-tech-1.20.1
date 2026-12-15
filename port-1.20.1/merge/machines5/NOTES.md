# Machines 5 · Forge 1.20.1

`Machines5Registration` installs the five blocks and items, two block entity types and the vacuum menu once through `FMLConstructModEvent`. The guarded `register(IEventBus)` also supports central registration. The items appear under Functional Blocks. `MachineBlock` uses `cell=0` for the bottom center, with the center shifted forward from the clicked cell by the offset below. Each occupied cell has full cube collision, STONE sound and zero light. All five use `#hbm:machines5_mineable` through the Minecraft pickaxe tag.

| ID | W × H × D | Offset | Hardness / resistance | Ports relative to center |
|---|---|---|---|---|
| `machine_tower_large` | 9 × 13 × 9 | 4 | 5 / 10 | 12 at y=0, x/z permutations of (±4, 0) and (±4, ±3) |
| `machine_tower_small` | 5 × 19 × 5 | 2 | 5 / 10 | 4 at y=0, (±2, 0) and (0, ±2) |
| `machine_vacuum_distill` | 3 × 9 × 3 | 1 | 5 / 20 | 4 HE and fluid corners at y=0, (±1, ±1), excluding downward connections |
| `fraction_spacer` | 3 × 1 × 3 | 1 | 5 / 10 | None |
| `machine_hephaestus` | 3 × 12 × 3 | 1 | 10 / 10 | 4 horizontal cardinal ports each at y=0 and 11, radius 1 |

`MachineEntity` handles the core. `MachinePort` proxies the network interfaces. The shared cell property spans 0–1052, with placement using only the actual volume. Breaking a part tears down the matching structure. Only the core supplies a machine item. The refinery spills its inventory separately and stores nonempty tank contents on the drop under `tanks` with numeric keys. The spacer is a passive render core with no ticking, tanks, inventory or processing.

## Processing

- `TileEntityTowerLarge` and `TileEntityTowerSmall` use `TileEntityCondenser` logic. Each tank holds 10,000 mB large or 1,000 mB small. Each tick converts the lesser of spent steam and free water capacity 1:1, resetting the water timer to 20 on conversion. Save prefixes are `water` and `steam`. Large particles spawn every 4 ticks at y+1 with lifetime 750–999, small every 2 at y+18 with lifetime 250–499.
- `TileEntityMachineVacuumDistill` holds 1,000,000 HE. The pressure-2 input holds 64,000 mB and each output holds 24,000 mB. One tick consumes 100 mB and 10,000 HE only if all four outputs fit. OIL makes 40 mB HEAVYOIL_VACUUM, 25 REFORMATE, 20 LIGHTOIL_VACUUM and 15 SOURGAS. OIL_DS substitutes 15 REFORMGAS. Save prefixes are `input`, `heavy`, `reformate`, `light`, `gas`.
- `VacuumMenu` checks identity and a 12-block radius. The 176 × 238 screen has 16 × 52 hover regions at y=18 and x=26 for HE, 44 for input and 80/98/116/134 for outputs. The original HE scale is 54. Slot 0 is power at (26,90), slots 1–2 deprecated at x=44, slots 3–10 container pairs at the output columns, and 11 the identifier at (26,108). Rows use y=90/108 with take-only slots 4/6/8/10. Player rows start at (8,156), hotbar at (8,214).
- `TileEntityMachineHephaestus` starts with OIL and HOTOIL, 24,000 mB each, keys `0` and `1`. The identifier sets input. World time modulo 10 selects one 15 × 15 layer 1–10 blocks down, stopping below y=0. Cached layer sums give 5 TU per lava, 150 per volcanic or radioactive lava, 300 per fissure. Multiply by 3 when fewer than 20 ticks have elapsed since the fissure timestamp. Heat does not accumulate. The first enabled HEATEXCHANGER step runs as many times as input, output space and integer heat division permit. The local CRACKOIL → HOTCRACKOIL and BLOOD → BLOOD_HOT steps cost 10 and 500 TU respectively, both 1:1, matching `Fluids.java` without changing other machines. Invalid selections reset both types to NONE.

## Construction and integration

- `AnvilRecipes` appends both towers to the selectable list. Tier 3 small takes 64 concrete bricks, 128 iron bars and 4 condensers. Tier 4 large takes 128 smooth concrete, 32 steel scaffolds, 16 condensers and 8 steel pipes.
- The spacer uses a single shaped row of iron bars, steel shell, iron bars.
- Both assembly recipes use the existing `hbm:pile_assembly` supplemental serializer and `AssemblyRecipes.available`, 200 ticks at 100 HE/tick. The refinery takes 16 cast steel plates, 16 copper plates, 4 TC/CD alloy ingots, 1 steel sphere, 12 steel pipes, 3 Desh motors and 4 bismoid chips. The exchanger takes 12 steel pipes, 24 steel ingots, 24 copper plates, 4 niobium ingots, 12 rubber ingots and 16 quartz glass.

## Differences and verification limits

- Original default capacities and `VacuumRefineryRecipes` defaults are fixed here. The legacy configuration loader and expensive assembly mode are absent. The port uses modern containers, block entity packets, cell states and network proxies. Matching tank prefixes do not imply old-world compatibility.
- `hbm:volcanic_lava_block`, `hbm:rad_lava_block` and `hbm:ore_volcano` are absent from this registry. Their lookup and heat calculations are implemented but cannot be exercised in this world.
- Merge the ten `lang_*.json` fragments into the corresponding locales during integration. The French source omits all six keys, so its fragment uses the English source strings.
- Five OBJ files and nine PNGs come from the original assets. The port draws the models through Forge, uses fluid catalog colors for the GUI bars and client sound attenuation for `block.boiler` (0.25) and `block.hephaestusRunning` (0.75). Server GameTests do not verify client appearance, particles or sound playback.

## Test results

After removing `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` passed all 1,868 required tests in 9m 18s. This includes 11 machines5 tests and 1,857 existing tests. See `TEST_OUTPUT.txt` lines 172–191. The geothermal test places the fixture above the original y=0 cutoff and explicitly replaces lava with air to test cache invalidation. Two earlier failures in existing placement and landmine tests cleared on the clean rerun without changes to those tests.
