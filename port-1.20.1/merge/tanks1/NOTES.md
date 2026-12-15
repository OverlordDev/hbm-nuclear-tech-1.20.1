# Tanks 1

## Verification

After removing `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` passed all 1,929 required tests in 9m 25s. `TEST_OUTPUT.txt` contains the full final run. The 12 TanksGameTests cover registration and loot, four barrel materials, steel conversion, station facings and equipment, the seal and each vent. Both OBJ files passed face-index checks and all model and texture references resolved. No client visual check was performed.

## Integration

`com.hbm.port.block.tanks.TanksRegistration.register(IEventBus)` is guarded. The MOD subscriber invokes it at `FMLConstructModEvent`. `HbmPort.java` needs no edit for the worktree. Keep the shared `machine/storage/BarrelEntity.java` change for variant capacity, type, tick reactions and sided container validation. The existing steel barrel uses the same reactions.

At merge, include `#hbm:tanks1_mineable` in the pickaxe tag and merge the ten `lang_*.json` fragments. Only the slice tag is supplied here. Original `tile.*.name` strings are preserved, including Safe Barrel™. English fills missing French keys and the missing German, Italian and Polish refueler names.

## Block contracts

Values follow `ModBlocks` and the existing steel port's direct mapping of hardness and resistance. All nine have light emission 0. Barrel collision and outline run from (2,0,2) to (14,16,14) in sixteenths. The station occupies the back 4/16 of the block. Vents and seal are full cubes. Stone is the original default sound when `setStepSound` was omitted.

| ID | Original → port | Hardness / resistance | Sound | Behavior and drops |
|---|---|---|---|---|
| `barrel_antimatter` | BlockFluidBarrel → FluidBarrelBlock | 2 / 5 | metal | 16,000 mB. Accepts antimatter, hot and highly corrosive fluids. Drops self. |
| `barrel_corroded` | BlockFluidBarrel → FluidBarrelBlock | 2 / 5 | metal | 16,000 mB. Each filled tick rolls 1/3 to spill 1 mB and independently 1/3,600 to disappear. No GUI, creative entry or slot drops. Drops self when mined. |
| `barrel_plastic` | BlockFluidBarrel → FluidBarrelBlock | 2 / 5 | stone | 12,000 mB. Any FT_Corrosive or temperature ≥100 removes it with fizz 1/1. Drops self when mined. |
| `barrel_tcalloy` | BlockFluidBarrel → FluidBarrelBlock | 2 / 5 | metal | 24,000 mB. Withstands heat and high corrosion. Drops self. |
| `refueler` | BlockRefueler → RefuelerBlock + RefuelerEntity | 5 / 10 | stone | 100 mB KEROSENE, rear input, matching type and pressure. Player equipment in lower half of block. Drops self. |
| `vent_chlorine` | BlockVent → VentBlock + VentCloud | 5 / 10 | stone | Gaussian width 1.5, 700–800 ticks, chlorine effects. No drops. |
| `vent_cloud` | BlockVent → VentBlock + VentCloud | 5 / 10 | stone | Width 1.75, 900–1,200 ticks, 25 wear per armor piece and 5 cloud damage unless protected. No drops. |
| `vent_pink_cloud` | BlockVent → VentBlock + VentCloud | 5 / 10 | stone | Width 2, 900–1,200 ticks, 25 wear per armor piece and 5 pc damage even with hazmat. No drops. |
| `vent_chlorine_seal` | BlockClorineSeal → VentBlock, SEAL | 5 / 10 | stone | Each powered tick walks from index 0 through 50, choosing one of six neighbors uniformly. Fills replaceable cells, continues through chlorine or seals, stops at obstructions. Drops self. |

`TileEntityBarrel` starts at NONE. Slots 0→1 select fluid, 2→3 drain containers, 4→5 fill containers. All sides expose 2–5. The original four modes receive, both at LOW priority, send and disabled use 1,000,000,000 mB/t when enabled. Comparator output is 0 when empty, otherwise floor(15 × fill / capacity) + 1 capped at 15. Only filled drops carry `persistent` tank and `mode`. Placement reads `nbt` as in the original, resetting mode. Ordinary chunk save/load preserves it. There is no durability counter. Nonmagnetic barrels containing FT_Amat disappear and cause a strength-5 fiery block explosion. Steel with corrosion rating >50 becomes corroded with type and amount preserved. Spill dispatch uses the port's `FluidTrait.onRelease`.

`TileEntityRefueler` operates every server tick on the main hand, feet, legs, chest and head in order. The item determines accepted amount. The port supports blowtorch, acetylene torch, chainsaw, dieselsuit (DIESEL or DIESEL_CRACK) and Desh (STEAM). Non-sneaking identifier use changes type. Active fizz plays at 0.2 volume and 0.5 pitch every 20 operating ticks starting at 0. The original has no GUI, energy, vehicle or non-player target. Fill gauge interpolates by 0.1 or 0.01 while draining. The client uses chunk updates for the tank and operating flag.

`TileEntityVent` makes one attempt per powered tick, truncates each offset toward zero, excludes normal cubes and adds half the unrounded vector to the original randomized motion. Each cloud rolls 1/50 per tick within radius 2 around truncated coordinates. Drag is 0.76, ground X/Z factor 0.7, exposed rain subtracts 0.01 Y. Four movement subdivisions stop at cubes with 4/5 removal. Chlorine applies blindness 100/0, poison 400/2, wither 20/1, slowness 600/1 and mining fatigue 600/2 (ticks/amplifier). Lung protection or cloud-only blistering protection costs one filter point. The seal uses `hbm:chlorine_gas` when registered. Standalone `hbm:seal_chlorine_gas` is an itemless BlockGasClorine fallback. It starts after 10 ticks, rolls 1/10 removal, tries up 1/5 or down 4/5, then a horizontal neighbor, retrying after 2 ticks if blocked.

## Recipes and limits

`CraftingManager` lines 607–608, 705–708 and 842 define six recipes. The plastic, technetium and chlorine vent recipes use the original patterns and corresponding Forge tags or items. Dense BSCCO wire, chlorine pinwheel and hydraulic piston are unavailable, so the magnetic barrel, seal and station recipes are omitted. No recipe was found for the corroded barrel or other two vents.

* No `TomSaveData` firestorm source exists for the water explosion (fire > 1e-5 and skylight >7). The port lacks original OpenComputers and radio callbacks, the armor-mod socket API, jetpack fillable items, mutation potion and radiorec → broadcaster_pc pair. Cloud mutation conversion, mutation immunity and pink radio conversion are omitted.
* Forge uses `isRedstoneConductor` for the legacy normal-cube check. A single synchronized transient entity represents all three FX types. The gas fallback omits the ash-glasses-only visual. Forge uses chunk tracking in place of the old 50/150 block tile packet ranges.
* The OBJ files center the original Barrel and Fueler groups, rotating Fueler 90° for north. The gauge uses the original Fluid cross-section and a clipped bottom. The colored crit particle uses the modern default sprite. Dynamic barrel connectors and hazard decals are omitted, as in the steel port. All supplied PNGs were copied and byte-compared with the originals. Client rendering has not been visually tested.
