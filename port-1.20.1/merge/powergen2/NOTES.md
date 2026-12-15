# Power and heat machines for Forge 1.20.1

## Merge

`com.hbm.port.block.powergen2.Powergen2Registration` subscribes to `FMLConstructModEvent` and calls its guarded `register(IEventBus)`. All six cores have block items in Functional Blocks. `powergen2_part` is the invisible multiblock shell. Only port cells create proxy entities.

Merge each `lang_<code>.json` fragment into `assets/hbm/lang/<code>.json` by key. The active locale files have not been edited. Keep the `EngineRecipes.appendTo` call at the end of `AnvilRecipes.Available.withMachines()` to preserve earlier recipe indices. Keep `#hbm:powergen2_mineable` in the Minecraft pickaxe tag. No central mod entry point change is needed.

## Original classes and values

Original sources live under `src/main/java/com/hbm` in the 1.7.10 tree. The table pairs `blocks/machine` with `tileentity/machine`. All cores use `MachineBlock`, hardness 5, resistance 10, stone sound, light 0, pickaxe harvesting and placement offset 1. `Machine` rotates the original dimensions from SOUTH. Sizes below are width × height × depth.

| Block | Legacy block / tile entity | Port entity | Footprint and behavior |
| --- | --- | --- | --- |
| `machine_steam_engine` | `MachineSteamEngine` / `TileEntitySteamEngine` | `Engine` | 3×2×7, three shared ports. Tanks hold 2,000 mB steam and 20 mB spent steam. Each 100 mB produces 1 mB exhaust and 170 HE with the 0.85 multiplier. The buffer resets every tick. Speed changes by 0.1 per tick, clamped to 0–40. |
| `machine_stirling` | `MachineStirling` / `TileEntityStirling` | `Engine` | 3×2×3, four power ports. Takes 10% of stored heat below, converts 50%, overspeeds above 300 TU drawn. Repairs with `gear_large`. |
| `machine_stirling_steel` | `MachineStirling` / `TileEntityStirling` | `Engine` | 3×2×3, same draw and efficiency, overspeeds above 1,500 TU drawn. Repairs with `gear_large_steel`. |
| `machine_stirling_creative` | `MachineStirling` / `TileEntityStirling` | `Engine` | 3×2×3, takes 10% and converts 100%. Requires heat, bypasses overspeed and caps visual speed at 45 degrees per tick. |
| `machine_turbinegas` | `MachineTurbineGas` / `TileEntityMachineTurbineGas` | `GasTurbine` | 10×3×3, five fluid ports and one power port. Buffer 1,000,000 HE. Gas, lubricant, water and hot steam capacities are 100,000 / 16,000 / 16,000 / 160,000 mB. Startup takes 580 ticks to idle at 10 RPM units and 300 degrees. Shutdown coasts to idle before a 225-tick countdown. |
| `heater_heatex` | `HeaterHeatex` / `TileEntityHeaterHeatex` | `HeatExchanger` | 3×1×3, four corner ports. Two 24,000 mB tanks. Integer heat decays by multiplying by 0.999 before conversion. Defaults to 24,000 operations every tick. Uses world time modulo delay and the fluid's exchanger efficiency. Hot coolant yields 300 TU/mB. Steam uses 0.5 efficiency. |

Both ordinary Stirlings warn on tick 61 with a 100-tick cooldown. Continuous overspeed ejects the gear on tick 301 with a strength-5 effect that leaves blocks intact. A missing gear disables delivery and the residual buffer falls by one per tick. `MissingCog` item NBT replaces metadata 1 for loot, placement, inventory appearance and recycling.

The turbine uses a 0–60 slider, integer throttle percentage, one-step automatic adjustment, low-fuel scaling at or below 10%, battery charging, burn pollution and 10 mB hot steam per mB water. It consumes 5% idle fuel plus the throttle fraction, with nominal rates of 50 mB/t for gas, 10 for syngas, 100 for oxyhydrogen and 5 otherwise. Lubricant consumption is 1 mB every 10 world ticks. Readiness checks finish the selected phase tick. The original SOUTH footprint extends four blocks west and five east because `ForgeDirection.SOUTH.getRotation(UP)` was WEST.

## Recipes and missing dependencies

`EngineRecipes` ports seven tier-2 anvil entries from `inventory/recipes/anvil/AnvilRecipes.java`. The steam engine and two ordinary Stirlings have construction recipes. Each ordinary Stirling has separate intact and broken recycling recipes. Only intact recycling returns a gear. The original has no creative Stirling recipe.

* The tier-3 heater needs 4 rubber ingots, 16 copper ingots, 16 steel plates and 3 steel pipes. Rubber ingots and steel pipe ingredients are unavailable in this port. This recipe is omitted.
* `inventory/recipes/AssemblyMachineRecipes.java` defines `ass.gasturbine` with `setup(400, 100)`. Normal inputs are 10 steel shells, 12 dense gold wires, 4 DURA pipes, 4 steel pipes, 1 tungsten turbine, 12 rubber ingots and 3 basic circuits. Expensive inputs are 4 heavy frames, 16 dense gold wires, 16 DURA pipes, 2 tungsten turbines and 3 expensive circuits. The missing pipe ingredients block both variants. Neither is registered.

## Compatibility and verification limits

* The port lacks some GAS-grade traits. `GasTurbine.energy` prefers registered GAS traits and otherwise uses the rounded results of the original `Fluids.registerCalculatedFuel` in HE/bucket. GAS 75,000, GAS_COKER 93,700, PETROLEUM 2,470,000, REFORMGAS 15,700,000, BIOGAS 78,100, SYNGAS 2,060,000 and OXYHYDROGEN 15,000. This fallback is local to the turbine.
* A launched `ItemEntity` carries the original gear and velocity. Legacy `EntityCog` behavior and the creative metadata-2 gear are unavailable. Creative engines cannot overspeed. Shells use full-cell collision and the port's energy and fluid proxy interfaces.
* The original OBJ meshes are transformed into the SOUTH frame and use Forge material overrides. Engine parts use visibility masks and `EngineRenderer` for world animation. Inventory models are static. Engine clients interpolate locally between updates. Turbine running audio follows RPM using Minecraft's looping sound implementation.
* `MachineMenu` and `MachineScreen` use vanilla menu data and button packets. Tank graphics and startup digits are simplified. Legacy look overlays, external computer and remote control integrations, and configurable machine overrides are absent. The implementation uses original defaults.
* `Powergen2GameTests` covers registry properties and loot, steam conversion and backpressure, duct and cable transfer, both overspeed thresholds, drops and repair, creative heat requirements, exchanger timing and persistence, turbine phases and recovery, rotated ports and teardown, and anvil recipes. See `TEST_OUTPUT.txt` for the server run. Server tests do not verify client rendering, audio or interactive screens.
* All eight PNGs were compared byte for byte to the original assets. Static checks parsed the 56 new JSON files and verified OBJ face references, part names and model paths.
