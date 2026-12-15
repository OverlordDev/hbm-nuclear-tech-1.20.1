# Universal ducts for Forge 1.20.1

## Verification

After deleting `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` completed successfully in 29m 49s. All 1,938 required tests passed, including nine `DuctsGameTests`. The complete log is in `TEST_OUTPUT.txt`. All 54 new JSON files parsed and all 36 distinct local model and texture references checked resolved.

## Merge steps

`DuctsRegistration.register(IEventBus)` is guarded and invoked from `FMLConstructModEvent`. A later central registration call is safe. The only shared source edit appends the 40 tier-2 anvil recipes to `AnvilRecipes.Available.withMachines()` after the existing entries. Preserve that call when merging. Include `#hbm:ducts1_mineable` in the merged pickaxe tag and merge the ten language fragments.

## Source and values

`ModBlocks.java` lines 1885–1887 and 1891–1892 use iron material, hardness 5.0 and resistance 10.0 for all five. All require the right tool. Each drops one corresponding item. Only the two box variants carry metadata into loot. No duct stores fluid or imposes a throughput limit.

| Registry path | Original class and tile | Port block | Sound | Shape and behavior |
|---|---|---|---|---|
| `fluid_duct_box` | `FluidDuctBox`, `TileEntityPipeBaseNT` | `DuctBlock.Box` | pipe 0.85/0.85 | Non-occluding, metadata 0–14, one selected fluid, six faces. Silver, copper and white in that order per size. White uses the selected color lightened by 25%. |
| `fluid_duct_exhaust` | `FluidDuctBoxExhaust`, `TileEntityPipeExhaust` | `DuctBlock.Exhaust` | pipe 0.85/0.85 | Non-occluding, metadata 0, 3, 6, 9, 12. Three independent smoke nodes on all faces. |
| `fluid_duct_gauge` | `FluidDuctGauge`, nested `TileEntityPipeGauge` | `DuctBlock.Gauge` | stone 1/1 | Opaque full cube. Six piston orientations. One selected fluid. Signed long mB/t and last completed 20-tick mB/s. |
| `fluid_duct_paintable` | `FluidDuctPaintable`, nested `TileEntityPipePaintable` | `DuctBlock.Paint(false)` | stone 1/1 | Opaque full cube, one selected fluid, bare fluid-color overlay, optional copied surface. |
| `fluid_duct_paintable_block_exhaust` | `FluidDuctPaintableBlockExhaust`, nested `TileEntityPipeExhaustPaintable` | `DuctBlock.Paint(true)` | stone 1/1 | Opaque full cube, three independent smoke nodes, bare exhaust texture, optional copied surface. |

Box size `s = floor(meta / 3)` runs from 0 through 4. In sixteenths the arm inset is `2 + s` and the junction inset is `1 + s`. Straight widths are 12, 10, 8, 6, 4. Junction widths are 14, 12, 10, 8, 6. No connections gives a junction. One or two collinear connections span the entire axis. Elbows use an arm-width center. Branches use the larger center. Collision is the union of the parts and selection is its bounding box. Exhaust stores `variant = s`, box stores `variant = meta`. Default stacks omit `BlockStateTag` for exact anvil matching.

## Network and interaction mapping

* `DuctEntity.Universal` implements `IFluidPipe`. `FluidValves.handleIdentifier` applies the primary type to one pipe or uses its 64-step matching-type recursion on sneak. The Forge right-click hook permits that sneak interaction. `type` uses the port's stable integer fluid ID. Retyping immediately destroys the previous node.
* `DuctEntity` for exhaust implements `IFluidConnector` only. `SMOKE`, `SMOKE_LEADED` and `SMOKE_POISON` each have a `FluidNode` at the same position. The original `UniNodespace` lookup, reuse, creation and invalidation map to `FluidNodespace`. Each node has the standard six connections. Visual connections query the adjacent connector's facing side. A single supported smoke is sufficient.
* `FluidNetMK2.fluidTracker` maps to `FluidNet.fluidTracker`. The gauge snapshots the running sum before adding the current tick when world time is divisible by 20. The readings are transient, clamped nonnegative on receipt, and displayed using US grouping. The client overlay also lists the selected type or three smokes.
* `BlockCablePaintable.allowedPaint` has no fixed coating list. It allows normal-render blocks except grass and the same block. Following the port's wiring implementation, the test is a full collision cube with a normal model, occlusion, no block entity, excluding grass block and self. A block item sets an empty coating without consumption. The screwdriver clears it and the defuser toggles the painted port overlay. The `hidden` property maps metadata 0/1. Block states replace numeric paint ID and metadata. `getSettings` and `pasteSettings` carry a `paintblock` compound.

## Recipes and resources

* `AnvilRecipes.java` lines 561–570 give one box for one iron, copper or aluminium plate for each size. One iron plate plus one polymer plate yields eight exhaust pipes of the chosen size. Reverse recipes return the same inputs. All use minimum tier 2.
* `CraftingManager.java` lines 568–572 give eight painted ducts from four steel ingots and four aluminium plates, or eight painted exhausts from four iron ingots and four polymer plates. Both use `SAS / A A / SAS`. The shapeless gauge takes one painted universal duct, one steel ingot and one basic circuit. A lever or redstone dust above the painted universal duct makes the valve or switch.
* All 50 new PNGs match the original bytes. These include 44 directional and junction textures, the legacy `boxduct_white_curve.png`, four paint textures and `pipe_gauge.png`. `deco_steel.png` already exists with identical bytes. Block entity rendering handles connections and coatings. Block and item models cover all 20 box variants plus the three full blocks.
* The source lacks all five French names and the coated exhaust name in Italian and Polish. Those seven keys use the original English strings. The remaining 43 names come from their corresponding legacy locale files.

## Port differences

The existing fluid API disables `NONE` until configured. Sneak is the port's recursive shortcut. The original independent Ctrl/Alt key state, Alt sampling, external copy-tool integration, analyzer, OpenComputers and ROR integrations are absent. The pipe sound follows `FluidValvesRegistration` with `block.pipePlaced` for break and place and stone step, hit and fall. The original per-action random pitch envelope is absent. Gauge readings use changed-value block entity updates to chunk watchers in place of the original 25-block tick packet. Coating eligibility approximates legacy normal rendering and can exclude some special full cubes. Forge GameTests run headless and do not verify client rendering or audio playback.
