# Power distribution for Forge 1.20.1

`com.hbm.port.energy.wiring2.Wiring2Registration` subscribes to `FMLConstructModEvent` and calls guarded `register(IEventBus)`. The entry point needs no edit. Merge the ten `lang_<code>.json` fragments into matching `assets/hbm/lang` dictionaries. They use legacy `tile.<id>.name` values with English fallback. Include `hbm:wiring2_mineable` in the aggregate mining tag during integration. The creative entries use Functional Blocks.

## Source and values

Original classes are in `com.hbm.blocks.network` and `com.hbm.tileentity.network`. `ModBlocks.java` lines 1863–1877 specify hardness 5 and resistance 10 for every entry, with no step sound override. The port uses `.strength(5, 10)` and the legacy default `SoundType.STONE`. Each drops one matching item. Breaking any pylon part removes the structure. Box loot retains size.

| ID | Original block / tile | Port block / entity | Geometry and behavior |
|---|---|---|---|
| `red_pylon_large` | PylonLarge / TileEntityPylonLarge | Pylon / Pylon.Entity | 3×14×3, offset 0, quadruple 100 m, wire only, connects to substations |
| `red_pylon_medium_steel` | PylonMedium / TileEntityPylonMedium | Pylon / Pylon.Entity | Steel, 1×7×1, offset 0, triple 45 m, wire only |
| `red_pylon_medium_steel_transformer` | PylonMedium / TileEntityPylonMedium | Pylon / Pylon.Entity | Steel, 1×7×1, offset 0, triple 45 m, one rear HE port |
| `red_pylon_medium_wood` | PylonMedium / TileEntityPylonMedium | Pylon / Pylon.Entity | Wood, 1×7×1, offset 0, triple 45 m, wire only |
| `red_pylon_medium_wood_transformer` | PylonMedium / TileEntityPylonMedium | Pylon / Pylon.Entity | Wood, 1×7×1, offset 0, triple 45 m, one rear HE port |
| `red_cable_box` | PowerCableBox / TileEntityCableBaseNT | BranchCable / DistributionEntity | Sizes 0–4 inset (2 + size)/16. One connection extends both ends. Bent branches use union collision and bounding selection. |
| `red_cable_gauge` | BlockCableGauge / TileEntityCableGauge | DistributionBlock.Gauge / DistributionEntity.Gauge | Full cube, six display orientations, HE/t and last complete HE/s, no comparator |
| `red_cable_paintable` | BlockCablePaintable / TileEntityCablePaintable | DistributionBlock.Paint / DistributionEntity | Full cube, non-consuming paint, screwdriver clears, defuser toggles overlay |
| `red_wire_coated` | WireCoated / TileEntityCableBaseNT | DistributionBlock / DistributionEntity | Full cube, connected texture quadrants join the same block only |
| `red_cable_classic` | BlockCable / TileEntityCableBaseNT | BranchCable / DistributionEntity | 5.5–10.5/16 core with connected arms only, bounding collision |

Medium mounts start at the bottom center plus Y 7.5, extending 0, 1 and 2 blocks along facing. Large mounts start at the bottom center plus X ±3.375 and Y 11.5 ±0.8125, rotated about Y by 0/45/90/135 degrees for N/W/S/E. Model rotations in that order are 180/270/0/90 for medium and 90/135/0/45 for large. The drum checks equal connection types, distinct endpoints and inclusive Euclidean distance between connection points against the shorter range. Pylons use mount 0. Substations use Y 5.25 and limit the link to 20 m.

## UNINOS mapping

`TileEntityPylonBase` links map to `WiringEntity` saved positions and reciprocal `PowerNode.wireLinks` in `UniNodespace`. Plain pylons omit adjacent node connections. Large still advertises all six visual sides. Transformers add only the opposite-facing adjacent node connection with no conversion or throughput cap. Shared wiring code handles drum use, dye, teardown and wire rendering. `part` stores the core-relative index, with 0 for the core and up to 125 for the large structure.

`TileEntityCableBaseNT` maps to `CableEntity` with six adjacent directions and inherited node cleanup. Branches query connectors and proxies on the opposing face. Gauge reads `PowerNet.energyTracker` as a long, rolls the previous sum before adding the sample at game time divisible by 20 and supplies `VAL:deltatick` and `VAL:deltasecond` through `RadioEndpoint.Provider`.

## Recipes

`CraftingManager.java` lines 233–252 supply the crafting recipes. Medium pairs use `CCW/IIW/  S` with copper coils, polymer plates, planks or steel pipes, and cobblestone. A base plus polymer plate and copper coil makes its transformer. Coated and paintable batches of 16 use `WRW/RIR/WRW` with polymer or steel plates, mingrade fine wire and a mingrade ingot. Classic exchanges 1 for 1 with red cable. Gauge takes coated cable, steel ingot and basic circuit. A lever or redstone dust above coated cable makes the switch or detector.

Legacy `inventory/recipes/anvil/AnvilRecipes.java` lines 472–479 and 573–575 map to eleven selectable tier-2 recipes appended by `AnvilRecipes.Available.withMachines()`. Large takes 2 concrete (existing `hbm:machines3_concrete` tag), 8 steel scaffolds, 8 polymer plates and 4 copper coils. Each box size takes one mingrade ingot and one polymer plate for 16. Recycling 16 of one size returns one red copper ingot and one polymer plate. Size 0 is untagged. Sizes 1–4 use `BlockStateTag.size` strings for placement, matching and drops.

## Adaptations and limits

The 22 new PNGs and reused `red_pylon` and `deco_red_copper` textures match original bytes. Forge OBJ files add material bindings. The plain medium model omits transformer faces. Inventory transforms are adapted for Forge. Client rendering and HUD appearance have not been checked in a running client.

Paint saves registry IDs and renders the default state of eligible opaque full models without block entities. Legacy numeric metadata variants are not separately retained. Grass and self are excluded. Settings methods and the defuser callback are implemented, but the port lacks the original shared copy tool and defuser item. OpenComputers integration is absent.

## Verification

Removed `run/world` before running `.\gradlew.bat build runGameTestServer --console=plain` in `port-1.20.1`. The final run passed all 1,895 required tests in 8m 57s. See `TEST_OUTPUT.txt`. Earlier runs had individual failures in exposure chamber, placement facing, blast radius and landmine tests. No existing tests were edited.

The dedicated `wiring2` batch contains nine tests covering the registry and drops, medium mounts and limits, large structure and substation links, transformer transfer and teardown, box variants, classic and coated networking, gauge timing and radio, paint tools and settings, and crafting and anvil recipes.
