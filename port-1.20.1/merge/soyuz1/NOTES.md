# Soyuz port for Forge 1.20.1

`com.hbm.port.block.soyuz.SoyuzRegistration` subscribes to `FMLConstructModEvent`. Its synchronized `register(IEventBus)` guard also permits a central call during integration. The blocks use the `hbm` namespace. The eleven sound events use `hbm_soyuz` to keep the existing sound index intact.

## Integration

* Merge each `lang_<locale>.json` object into `assets/hbm/lang/<locale>.json`. The ten fragments live beside this file. Until merged, translation keys may appear in the client.
* Include `#hbm:soyuz1_mineable` in `data/minecraft/tags/blocks/mineable/pickaxe.json` at merge time. The new tag lists all seven blocks. They require the correct tool for drops, so this inclusion matters for survival harvesting.
* This package supplies `struct_launcher`, `struct_scaffold`, `missile_soyuz`, `missile_soyuz_1` and `missile_soyuz_2` for assembly, drops and rocket recovery. Reconcile these IDs if another port adds them. The three separate items replace rocket metadata 0 through 2.
* To enable pad assembly, extract the JAR's `soyuz1/` directory into `<world>/datapacks/soyuz1/` with `pack.mcmeta` directly inside, then reload the world. The same folder is under `src/main/resources`. Existing assembly tests assert exactly 184 recipes, 181 available recipes and fixed menu indices. Loading extra recipes by default broke five assertions. The standalone pack keeps the existing catalog stable. During central integration the two recipes can move into `data/hbm/recipes/assembly/` alongside an update of those catalog expectations.

## Mechanics

All five blocks have strength values 5 and 10, stone sound and zero emitted light. The multiblocks use full collision cubes at occupied XR cells. `Layout` records the inclusive directional boxes, including the distinct final clearance and fill boxes on the modern Soyuz. Each part remembers its core. Removing a part tears down the structure and the core supplies the drops.

| Block | Geometry and inventory | Behavior |
| --- | --- | --- |
| `launchpad_lambda` | 554 cells, offset 7, 7 slots | 1,000,000 HE capacity, 10,000 HE per powered tick including idle. Two 64,000 tanks. Uses 24,000 each of leaded gasoline and peroxide. Doors, erector, rotor and clamps prepare the rocket. Manual or automatic 200-tick countdown. Rejects payloads requiring an orbiter. |
| `launchpad_soyuz` | 2,173 cells, offset 2, 27 slots | Same power and idle drain. Two 128,000 tanks. Uses 100,000 each of reformulated kerosene and oxygen. Absent, loading, fueling for 300 ticks, ready, launching for 600 ticks. Cargo requires a destination and a nonempty hold. Gerald and lunar miner require the lander. |
| `soyuz_launcher` | 674 cells, east-facing, core 4 blocks up, 27 slots | 1,000,000 HE capacity, 750,000 HE per launch. Two 128,000 tanks. Uses 128,000 kerosene and oxygen for a satellite or `min(128000, 5000 + floor(distance))` each for cargo. Losing prerequisites resets the 600-tick countdown. The original checks the rocket twice and omits the oxygen gate. Both tanks are debited. |
| `soyuz_capsule` | One cell, 19 slots | Slots 0–17 hold cargo and slot 18 holds the matching rocket skin. Sided extraction, saved inventory, contents dropped on removal. `rusted=true` selects the texture formerly used by metadata 3. |
| `struct_soyuz_core` | One cell, checks the structure every 20 ticks | Requires 414 launcher components, 447 scaffolds and 294 concrete or smooth concrete. Forms the legacy platform. Breaking the platform returns those component counts, all concrete as smooth, plus one core. Loot pools split counts at 64 to avoid stack clamping. |

Flight deploys above Y=600. Satellite delivery uses `SatelliteRegistry.orbit` with the chip frequency. Cargo requests the destination chunk and creates the descending capsule at Y=600. There is no persistent chunk ticket, so descent depends on chunk ticking. Landing places the capsule above the first non-air block.

## Recipes and gaps

Both assembly recipes take 1,200 ticks at 5,000 HE/t. Lambda uses 64 reinforced concrete, 24 welded steel plates, 4 bismuth motors, an advanced controller and processed flight data. Soyuz uses 64 reinforced concrete, 48 welded steel plates, 12 welded resistant alloy plates, 24 hard plastic ingots, 24 motors and an advanced controller. Forge conditions leave Soyuz disabled until `plate_welded_tcalloy` or `plate_welded_cdalloy` exists. The optional item tag accepts either. Neither is registered in this checkout.

The two enabled shaped recipes yield eight structural components each. They use the port's `pipes_steel` and `fluid_duct`. `machines3_concrete` includes five base types and 16 of the original 32 colored variants. The Soyuz rocket assembly recipe needs 32 generic LDE parts with no registered equivalent here, so the rocket items have no new assembly recipe. Creative access is through Functional Blocks.

## Client and compatibility limits

The client reads original OBJ groups into cached meshes. The port uses cube block-item models, flat rocket icons, rectangular fluid gauges and Forge sound attenuation. It omits the original OpenGL clipping planes, some particle and exhaust effects, tracers, the `flame_pony` achievement and external control integrations. Sound loops start from the block renderer. The landed texture and in-flight sway use the original renderer transforms. Client appearance, controls and audio have not been exercised in a running client. The server tests cover selected transitions and landing, not an uninterrupted remote flight.

## Source references and verification

The 1.7.10 references are under `src/main/java/com/hbm/` at repository root. See `blocks/ModBlocks.java`, `blocks/machine/`, `tileentity/machine/TileEntityLaunchpadLambda.java`, `TileEntityLaunchpadSoyuz.java`, `TileEntitySoyuzLauncher.java`, `TileEntitySoyuzStruct.java`, `storage/TileEntitySoyuzCapsule.java`, `entity/missile/`, `render/tileentity/RenderCapsule.java` and `render/entity/rocket/RenderSoyuzCapsule.java`. Recipe sources are `inventory/recipes/AssemblyMachineRecipes.java` lines 951–956 and 965–973 and `main/CraftingManager.java` lines 661–662.

SHA-256 comparison matched all 12 OBJ, 63 PNG and 3 OGG files to original assets. The three audio copies use lowercase paths. All 48 JSON files and `pack.mcmeta` parsed. The `soyuz1` batch contains ten GameTests. The recipe test deserializes Lambda through the assembly serializer independently of world pack activation.

The full command from `port-1.20.1` after removing `run/world` was `.\gradlew.bat build runGameTestServer --console=plain`. See `TEST_OUTPUT.txt` for the latest run.

The clean-world retry completed 2,000 GameTests in the combined 7m 7s run. All ten `soyuz1` tests passed. The earlier `landminetriggersonlywhenprimed` failure cleared. `nukeentitiesbecomevisibleafterthechunkticks` failed in `defaultBatch:10` before the Soyuz batch ran. It saw zero explosions and zero clouds after five ticks. The same failure appears in `merge/machines7/TEST_OUTPUT.txt` and `merge/watz1/TEST_OUTPUT.txt`. Gradle produced the JAR and exited with code 1 at `runGameTestServer`.

## Java line counts

| File | Lines | File | Lines |
| --- | ---: | --- | ---: |
| Flight.java | 108 | LambdaPadEntity.java | 121 |
| Layout.java | 96 | PadEntity.java | 277 |
| PadPart.java | 57 | PadSound.java | 94 |
| SoyuzBlock.java | 126 | SoyuzGameTests.java | 206 |
| SoyuzInventory.java | 119 | SoyuzMenu.java | 85 |
| SoyuzPadEntity.java | 166 | SoyuzRegistration.java | 103 |
| SoyuzRenderer.java | 232 | SoyuzScreen.java | 91 |

Total across 14 files is 1,881 lines.
