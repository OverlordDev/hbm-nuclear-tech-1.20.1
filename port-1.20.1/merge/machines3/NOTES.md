# Machines 3 for Forge 1.20.1

`com.hbm.port.block.machines3.Machines3Registration` registers the six blocks and items, one shared block entity type and one menu type. `FMLConstructModEvent` calls the guarded `register(IEventBus)` entry point. The client setup and renderer subscribers run on the client distribution only.

## Original values and implementation

All six emit 0 light. The original `ModBlocks` declarations use iron material and inherit the default stone step sound. The port uses `SoundType.STONE` and the original `setHardness` and `setResistance` arguments. The slice tag `#hbm:machines3_mineable` is included in `#minecraft:mineable/pickaxe`.

| Registry path | Original classes | Port classes | Hardness / resistance | Occupied cells |
|---|---|---|---|---|
| `machine_rockmill` | `MachineRockMill`, `TileEntityMachineRockMill` | `MachineBlock`, `MachineEntity`, `RockRecipes`, `MachineMenu`, `MachineScreen` | 5 / 100 | 5 × 5 × 3, offset 2, 75 cells |
| `machine_strand_caster` | `MachineStrandCaster`, `TileEntityMachineStrandCaster` | `MachineBlock`, `MachineEntity`, `MachineMenu`, `MachineScreen` | 5 / 10 | 2 × 7 base plus two upper 2 × 2 layers, 22 cells |
| `machine_thresher` | `MachineThresher`, `TileEntityMachineThresher` | `MachineBlock`, `MachineEntity`, `Thresher` | 5 / 10 | 1 cell |
| `machine_intake` | `MachineIntake`, `TileEntityMachineIntake` | `MachineBlock`, `MachineEntity` | 10 / 20 | 2 × 2 × 1, 4 cells |
| `press_preheater` | `BlockBase`, burner press tile | `Block`, `PressEntity` | 5 / 10 | 1 cell |
| `vending_machine` | `BlockVendingMachine`, `TileEntityVendingMachine` | `MachineBlock`, `MachineEntity`, `VendingOffers` | 5 / 10 | 1 × 1 × 2, 2 cells |

`MachineBlock` stores horizontal facing, part status and the snack variant. Each part saves the core position. The core owns the inventory, fluids, energy and processing state. Breaking a part removes the linked structure and releases the core inventory and molten scraps. The six loot tables drop the corresponding block item. Vending drops copy `snacks=true` into `BlockStateTag`.

### Rock Mill

Eight bottom ports at horizontal offsets (±2, ±1) and (±1, ±2). Slots 0 and 1 hold battery and blueprint, 2–4 are inputs and 5–7 are outputs. The supported recipes use the first input and output positions. The baseline buffer is 2,500 HE. Each processing tick costs 25 HE. Each tank starts at 4,000 mB and the input expands to 5,000 mB for clay. Random output requires an empty slot. Crushing recipes switch by input. A failed processing check resets progress. The wheel accelerates or decelerates by 0.1° per tick up to 15° per tick. Processing plays the step sound every third tick at volume 1 and pitch 0.75.

| Recipe | Ticks | Input | Liquid output | Item output and relative weights |
|---|---:|---|---|---|
| `rock.cobble` | 100 | cobblestone + 250 mB water | 250 mB colloid | gravel 95, quartz powder 5 |
| `rock.gravel` | 100 | gravel + 250 mB water | 250 mB colloid | sand 75, flint 20, boron powder 5 |
| `rock.sand` | 100 | sand + 250 mB water | 250 mB colloid | dust 90, calcium powder 5, fluorite 5 |
| `rock.netherrack` | 100 | netherrack + 250 mB water | 100 mB lava | gravel 50, soul sand 25, glowstone dust 15, quartz powder 10 |
| `rock.soulsand` | 100 | soul sand + 250 mB water | 100 mB lava | sand 50, fire powder 25, uranium powder 15, blaze powder 5, nether wart 5 |
| `rock.schist` | 200 | graphitic schist + 250 mB water | 250 mB colloid | gravel 50, sand 10, lithium powder 25, niobium powder 5, uranium powder 5, gold powder 5 |
| `rock.basalt` | 200 | basalt + 250 mB water | 250 mB colloid | gravel 50, ash 25, quartz powder 15, obsidian gravel 10 |
| `rock.clay` | 200 | 2 sand + 2,500 mB colloid | none | 4 clay balls |
| `rock.colloid` | 100 | 1,000 mB colloid | none | 1 sand |

Missing inputs prevent the hematite and bauxite `stone_resource` recipes and the swamp dirt recipe. The two optional SIFT sculk grass variants are absent. The original tier-two mill construction requires 16 stone, 4 steel plates, 1 copper pipe and 1 motor. The port lacks the copper pipe item and `MoltenShapes.PIPE` has no output tag, so that recipe is omitted. The GUI cycles recipes with left and right clicks. The legacy recipe browser and restricted remote-control mode are absent.

### Strand Caster

Four upper pour cells accept molten material from above. Four lower side ports sit at distances 1 and 5 along the base. Slot 0 holds a mold, slots 1–6 hold cast products. Water and spent steam each have 64,000 mB capacity. The empty capacity is 50,000 quanta. With a mold, capacity is 10 × mold cost and the pour limit is 9 × cost. Each cast converts 5 × cost mB water to spent steam. Nine available casts run immediately. Smaller batches wait until world time reaches the saved progress tick plus 200. Product space, metal, water and steam space constrain the batch. A shovel retrieves scraps and a screwdriver removes the mold.

The no-blueprint assembly selector offers 1 caster for 16 firebricks, 6 cast steel plates, 2 welded copper plates, 2 steel shells and 8 concrete, over 200 ticks at 100 HE/t. `AssemblyRecipes.available` and `AssemblyEntity.getRecipe` expose this supplemental recipe outside the 177-entry data catalog. It is absent from the plate blueprint list and recipe-manager-only browsers. The expensive-mode alternative is omitted. `#hbm:machines3_concrete` lists the available concrete variants.

### Automatic Thresher

The 100 mB tank defaults to wood oil. A fluid identifier selects wood oil, ethanol, fish oil, heavy oil or coal tar creosote. A screwdriver toggles suspension. Consumption is 1 mB every 20 ticks. Each stroke covers 82.5° in 60 ticks and the return ends with a 200–299 tick delay. The sweep checks seven blocks, retracts against obstructions, collects mature crops, replants from drops and leaves cane or cactus bases. Sunflower and tall grass rolls are 1/250 and 1/100. The arm applies 100 `blender` damage and drops `nitra_small` on hostile kills.

The tier-two anvil selector uses 8 steel plates, 12 iron ingots, 2 copper ingots and 1 vacuum tube circuit. `AnvilScreen` and `AnvilCrafting` use `AnvilRecipes.selectableRecipes()` to append the thresher after the construction catalog and six recycling recipes. This preserves all existing packet indices and the size of `availableRecipes()`.

The port uses modern bonemeal, plant survival, enemy and loot APIs. Legacy custom tall plants and immature willow metadata have no matching implementation. Cane cutting checks that each upper block is the same plant. The original could remove unrelated blocks above it.

### Air Intake

Horizontal power and air connections share a 2,000 HE buffer. At 100 HE or more the intake spends 100 HE per tick and fills the air tank to 1,000 mB, even when already full. The fan advances 45° per powered client tick. Crafting rows are `GGG / PMP / PTP` with steel grate G, steel plate P, motor M and steel tank T.

### Burner Press Preheater

The ordinary block has no independent heat store, inventory or ticker. `PressEntity` checks all six neighbors. One or more preheaters change acceleration from +1 to +4 per eligible tick, capped at 400. Crafting rows are `CCC / SLS / TST` with copper plate C, stone S, lava bucket L and tungsten ingot T. The bucket represents the legacy 1,000 mB lava dictionary ingredient.

### Vending Machine

One `coin_token` buys one available item, ejected 0.75 blocks forward and 0.25 above the base. The bolt-open sound uses volume 1 and pitch 0.75. Soda weights are Nuka 10, Cherry 5, Quantum 1, Bepis 10, Luna 10, Mug 10 and Breen 1. Snack weights are definitelyfood 10, beef conserve 5, tube conserve 5, twinkie 10 and chocolate 10.

Only `definitelyfood` and `twinkie` are registered here. Selection filters missing items, leaving equal snack odds. The empty soda pool leaves the token untouched. The two 64-cap CHEMICS offers are omitted because the existing Bobmazon catalog is fixed. Both machine variants appear in the functional blocks tab.

## Assets, persistence and verification

`MachineRenderer` reads the five original OBJ meshes and textures for world and inventory rendering. The fallback block models use the original steel, machine steel and firebrick textures. The animated preheater texture and metadata and both processing GUI textures are copied directly. The OBJ faces, indices and source bytes were checked locally. The caster uses a clamped plate mesh and a tinted lava surface in place of the old OpenGL clip plane. Tank fills use fluid colors. Legacy look overlays, detailed material breakdowns, exact particle effects and audio attenuation differ. GameTest runs on the dedicated server and does not visually verify the client.

NBT uses the port's inventory, fluid and material serializers. Keys include `core`, `power`, `recipe0`, `progress0`, `i0`, `o0`, caster `type`, `amount`, `t`, `w`, `s`, intake `compair`, and thresher `t`, `isOn`, `isSuspended`, `angle`, `state`. This slice does not convert old worlds. The ten `lang_*.json` fragments use original translations with English fallback and convert description separators to newlines. Merge them by locale into the corresponding existing language files.

`Machines3GameTests` covers physical values and mining, placement and shared power, intake consumption, mill conversion and reload, caster timing and pouring, thresher motion and replanting, press acceleration, vending variants, assembly processing and menu layouts. `TEST_OUTPUT.txt` contains the full Gradle console output from `gradlew.bat build runGameTestServer --console=plain` after removing `run/world`.

The final build passed all 1,795 required tests in 8m 40s. The 13 new tests run together in the `machines3` batch to keep their placements separate from the default batch. Earlier runs exposed the fixed recycling catalog size and a recurring `exposurechamberhullandbreak` placement failure. Both tests passed in the final run without changes to existing tests.
