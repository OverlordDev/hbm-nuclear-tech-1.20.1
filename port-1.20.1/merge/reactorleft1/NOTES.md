# Reactor blocks for Forge 1.20.1

`com.hbm.port.block.reactorleft.ReactorLeftRegistration.register(IEventBus)` registers six blocks, six items, three block entity types and one menu. The guarded `FMLConstructModEvent` subscriber activates the slice independently. Only the loader appears in the functional blocks tab. The client setup subscriber binds the furnace screen.

## Merge steps

* Merge the nine keys in each `lang_<code>.json` into the matching `assets/hbm/lang/<code>.json`. The ten fragments use the original locale where available and fall back to `en_US`. The loader tooltip splits on the original `$` separator.
* Include `#hbm:reactorleft1_mineable` in `data/minecraft/tags/blocks/mineable/pickaxe.json` at integration. The slice tag lists the six registered IDs.
* Keep both integration changes. `FluidNodespace.refreshHandlers` resolves an adjacent loader to its column. `ZirnoxEntity.meltdown` preserves the facing, dismantles the reactor and builds the wreck before the existing power-12 explosion.

## Source behavior

The two numbers in the strength column are hardness and resistance from `ModBlocks`. All blocks use stone sounds and full cube collision. The tank and wreck are non-occluding. Only the lit furnace emits light.

| Original ID | Original class → port class | Strength | Behavior |
| --- | --- | --- | --- |
| `machine_controller` | `MachineReactorControl` → `ControllerBlock` | 5 / 10 | Four horizontal facings, distinct front and back, self drop. The original returns null from its tile factory. |
| `rbmk_loader` | `RBMKLoader` → `RbmkLoaderBlock` | 50 / 60 | UP accepts `FT_Heatable`. Other faces accept `FT_Coolable` or `PERFLUOROMETHYL`. Self drop. |
| `machine_uf6_tank` | `MachineUF6Tank` → `Uf6TankBlock` | 5 / 10 | Four facings, empty `Tank` entity matching `TileEntityMachineUF6Tank`, no inventory, fluid capacity, GUI or drops. |
| `machine_rtg_furnace_off` | `MachineRtgFurnace(false)` → `RtgFurnaceBlock` | 5 / 10 | `lit=false`, light 0, horizontal facing. Breaking scatters inventory without a block drop. |
| `machine_rtg_furnace_on` | `MachineRtgFurnace(true)` → `RtgFurnaceBlock` | 5 / 10 | `lit=true`, light 15, separate front model, smoke and flame. Uses the off registry entry like the port's brick furnace. No independent on ID. |
| `zirnox_destroyed` | `ZirnoxDestroyed` → `DestroyedZirnoxBlock` | 100 / 800 | 5 × 2 × 5, offset 2, dimensions `{1,0,2,2,2,2}`. One core entity, 49 indexed parts. Breaking any part dismantles the shell. |
| `fusion_heater` | `BlockPillar` → `Block` | 5 / 10 | Fixed vertical column, identical ends, self drop. The original has no fusion logic. |

The loader has no independent storage or block entity. It resolves a boiler, cooler, heater or outgasser one or two blocks above, prioritizing the loader two below a column. The column retains its own fluid checks.

The furnace uses smelting recipes. Top slot 0 takes input, side slots 1–3 hold pellets, bottom slot 4 holds output. The menu adds 36 player slots. The original 176 × 166 GUI uses a 24-pixel progress scale. Each tick sums the port's `RtgPelletItem` heat and advances decay even while blocked. Heat per tick is radium 3, weak 5, plutonium 10, strontium 15, cobalt 15, actinium 20, americium 20, polonium 50, gold 200 and lead 600. At 1,000 progress it consumes one input and resets to zero, discarding excess. Invalid processing resets progress. A powered furnace that can continue keeps its previous light at the batch boundary.

The wreck checks living entities in a box extending 100 blocks on each axis every server tick. Dose is `500000 / max(1, summed resistance) / distance²` while burning and `75000 / max(1, summed resistance) / distance²` when cold. Resistance samples follow the line to the eyes at unit intervals. Fire deals 2 damage below distance 5. Extinguishing has a 1/5000 chance each tick. Flames have a 1/4 chance on placement and recur every 50 world ticks while burning. Each cell schedules one update after 100–119 ticks, with two 1/10 gas rolls for air above and a 1/25 extinguish roll under foam.

Salvage is 6 `concrete_smooth`, 4 `pipes_steel`, 2 `steel_grate`, 6 `debris_metal`, 2 `debris_graphite` and 4 `fallout`.

## Compatibility and verification

* The original read and write keys differ. The port reads both `CookTime` and `cookTime`, and both `fire` and `onFire`. It writes `cookTime` and `onFire` so reloads preserve progress and fire state.
* The steel pipe substitute uses the available `hbm:pipes_steel` in place of `ModItems.pipe` with `Mats.MAT_STEEL.id`. `gas_meltdown`, `foam_layer` and `block_foam` are absent from this port. Their effects require those registry entries. Flame effects use vanilla particles in place of the custom 90-tick `rbmkflame`.
* Forge OBJ models use the original geometry translated by half a block on X and Z, with material mappings and scaled item views. All 14 added PNGs and the two shared textures match the original bytes. Client visuals have not been checked in game.
* `ReactorLeftGameTests` contains ten tests using `zirnox_layout`. They cover registration and properties, passive behavior and drops, tank capabilities, loader traits and duct subscription, furnace processing, decay, menu and persistence, wreck dose, salvage and dismantling. See `TEST_OUTPUT.txt` for the full Gradle run.
* Ran `.\gradlew.bat build runGameTestServer --console=plain` twice, removing `run/world` before each run. Both completed `:build` and 1,783 GameTests with one failure. `exposurechamberhullandbreak` reported “A clear footprint was rejected” in `EPressChamberGameTests.java:298` before placing the chamber. Both commands exited 1. The log contains the retry. No reactorleft test failed.
