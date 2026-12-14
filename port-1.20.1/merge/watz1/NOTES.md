# Watz Powerplant for Forge 1.20.1

## Merge

The Java package is `com.hbm.port.block.watz`. `WatzRegistration.register(IEventBus)` registers six blocks, 33 items, three block entity types and one menu. A guarded `FMLConstructModEvent` subscriber calls it automatically. A future central call from `HbmPort` is safe. The client screen and guide subscribe separately on the client mod bus.

Merge the keys from each `lang_<code>.json` into the corresponding `assets/hbm/lang/<code>.json`. Each fragment has 33 entries with English fallback for missing original strings. Include `#hbm:watz1_mineable` in the shared `minecraft:mineable/pickaxe` tag during integration. Until then the local tag alone does not assign vanilla pickaxe mining. Shared files were left untouched.

Copy `watz_assembly` into a world's `datapacks` directory and reload to enable the two normal-mode assembly recipes. For permanent integration, merge its `data/hbm/recipes/assembly` files into `src/main/resources/data/hbm/recipes/assembly`. `AssemblyDataGameTests` currently pins 177 recipes and 174 available to the plate pool. Adding the two unpooled recipes would change those counts to 179 and 176. The default test run excludes this pack.

## Block reference

All IDs below use `hbm`. `ModBlocks.java` lines 1976 and 2027–2031 use `Material.iron`, hardness 5 and resistance 10. The original constructors inherit the default stone step sound. The port uses `requiresCorrectToolForDrops`, `strength(5, 10)` and `SoundType.STONE`. Light is on the 0–15 scale.

| ID | Original → port | Hardness / resistance / light | Behavior and drops |
| --- | --- | --- | --- |
| `watz` | `Watz` → `WatzBlock` + `WatzEntity` + `WatzPort` | 5 / 10 / 0 | Offset 3, 7×3×7 bounds, 111 occupied cells, bottom center controller, nine proxies. Any broken cell dismantles the segment. Returns contents, 48 plain ends, 3×64 Dura bolts, 36 chambers, 26 coolers and one structure core. No assembled item drop. |
| `watz_element` | `BlockPillar` → `Block` | 5 / 10 / 0 | 12 per layer, 36 total. Fixed vertical end textures, self drop. |
| `watz_cooler` | `BlockPillar` → `Block` | 5 / 10 / 0 | Eight per layer plus two above the core, 26 total. Fixed vertical end textures, self drop. |
| `watz_end` | `BlockToolConversion` → `StabilityBlock` | 5 / 10 / 0 | 16 per layer, 48 total. Metadata 0/1 becomes `bolted=false/true`. A boltgun consumes four Dura bolts and plays `item.boltgun` at 1/1. The riveted item preserves its state on drop and placement. |
| `watz_pump` | `WatzPump` → `WatzPump` | 5 / 10 / 0 | Offset 0, 1×2×1, `top` selects the upper cell. Only the upper face supports redstone. Breaking either half removes both and yields one pump with the appropriate tool. |
| `struct_watz_core` | `BlockWatzStruct` → `WatzStructure` + `Checker` | 5 / 10 / 15 | Non-occluding, self drop. Checks on server world time divisible by 20. Shows 5/16-scale construction guides. |

Each layer uses `|x|, |z| <= 3` and `|x| + |z| <= 4`. S is riveted, E is a chamber, C is a cooler, K is the structure core at y=0 and a cooler at y=1,2. Dots are outside the footprint.

```text
..SSS..
.SCECS.
SCEEECS
SEEKEES
SCEEECS
.SCECS.
..SSS..
```

## Simulation and persistence

`Watz.java`, `TileEntityWatzStruct.java`, `TileEntityWatz.java`, `ItemWatzPellet.java` and `Function.java` provide the layout, update order and constants. Each end face exposes the center and four positions two blocks away on the axes. The core and nine proxies share 24 single-item slots. Automation inserts fresh pellets and extracts spent ones. Locking snapshots the allowed type per slot, including empty slots.

Only the top segment runs the stack. Cores are spaced three blocks vertically. A pump at y+3 and a downward signal greater than zero at y+5 enable reactions. Each segment contributes 64,000 mB each of coolant, hot coolant and Watz mud. Cooling runs bottom first with `min(floor(heat × 0.2 / 300), coolant, free hot capacity)` cycles. Each converts 1 mB to 1 mB for 300 TU. Reactions run top first. Empty slots accept falling pellets and fresh pellets below spent ones exchange places. Heat is displayed before the integer 1% decay. Fluids refill the bottom segment first. The machine produces hot coolant and mud without direct steam or electricity generation.

Fresh and spent stacks hold 16 outside the reactor. Each fresh pellet starts with 500,000,000 yield. Let `s(x) = sqrt(x + 1/(x+2)²) - 1/(x+2)` and `x = sum(passive) + previous reaction flux`. Divide each fuel's numerator by `s(heat + f²) × (1/f)`. Absorbers use the listed rate directly. Subtract each rate from yield and add `round(rate × mud)` per pellet. The table gives the effective mud values after the original division by two. Burn rates sum to the new reaction flux. Absorbers contribute one TU per absorbed unit. Shutdown clears both flux fields.

| Pellet | Passive | TU per unit | Numerator or absorption | f | Mud |
| --- | ---: | ---: | --- | ---: | ---: |
| Schrabidium | 2000 | 20 | 1.5x | 10 | .005 |
| HES | 1750 | 20 | 1.25x | 15 | .0025 |
| MES | 1500 | 15 | 1.15x | 15 | .00125 |
| LES | 1250 | 15 | x | 20 | .000625 |
| HEN | 0 | 10 | 100s(x) | 10 | .00025 |
| MEU | 0 | 10 | 75s(x) | 10 | .00025 |
| MEP | 0 | 15 | 150s(x) | 10 | .00025 |
| Lead | 0 | 1 | 10s(x) | — | .00125 |
| Boron | 0 | 1 | 10x | — | .00125 |
| DU | 0 | 1 | (x/100)² + 1 | — | .00125 |
| NQD | 2000 | 20 | 2x | 25 | .005 |
| NQR | 2500 | 30 | 1.5x | 25 | .005 |

Mud remaining after redistribution triggers failure. Exact capacity is safe. The top segment clears the 7×3×7 area at y+3 through y+5, leaves 2–3 riveted blocks or 1–3 interior blocks per outer or interior column respectively, adds 1,000 chunk radiation and plays `block.rbmk_explosion` at volume 50 and pitch 1. There is no heat threshold in the original.

NBT uses `heat`, `lastFluxB`, `lastFluxR`, `isLocked`, `locks` with `slot`, `t0`–`t2`, and pellet `yield`. Inventory and tank contents use the port's serializers. Legacy numeric item IDs and metadata need migration for old saves. The 176×229 screen uses 24 machine and 36 player slots. Fifteen 16-bit fields carry tank totals, capacity, pre-decay heat, double flux and flags.

## Recipes and dependencies

- Default crafting includes 16 Dura bolts from two vertical Dura ingots. Ten pellet recipes use four ingots around graphite. In table order the ingots are Schrabidium, HES, Schrabidium fuel, LES, neptunium, uranium fuel, Pu mix, lead, boron and U-238. Optional NQD and NQR inputs require enriched Naquadah and Naquadria.
- `AssemblyMachineRecipes.java` lines 616–627 give three chambers for two cast steel plates, two zirconium, two Saturnite and four hard plastic ingots (PC or PVC), or three coolers for two cast steel plates, four cast copper plates and two rubber ingots. Both take 200 ticks at 100 power. The pack covers the standard recipes. Expensive mode and the 528 `tcalloy` pool are absent.
- Three stability elements require one welded resistant alloy plate, three boron ingots and two welded steel plates at 100 ticks and 100 power. The resistant alloy plate is missing.
- `CraftingManager.java` lines 355 and 710 give pump `MPM/PCP/PSP` (Desh motor, cast resistant alloy plate, Bismoid circuit, Dura pipe) and core `CBC/BHB/CBC` (advanced circuit, cast resistant alloy plate, cooler). Cast resistant alloy plates and the Dura pipe are missing. `ToolRecipes.java` line 147 requires a missing pneumatic piston for the boltgun. Use creative inventory for unavailable components.
- `PurexRecipes` lists all twelve spent pellet recipes as skipped. The shared `HazardRegistry` has no Watz pellet cases. Carried pellet radiation, PUREX, OC, ROR and legacy fluid-copy integration remain outstanding. Local boltgun behavior covers the Watz conversion only. The legacy look overlay and tool animations are absent.

## Assets and verification

The seven component PNGs, two machine skins, GUI, boltgun, pellet base and shared steel texture match their source bytes. Pellet and bolt variants bake the legacy color remaps. OBJ positions are shifted by +0.5 on X and Z for the Forge block origin and use local MTL files. The pump and reactor use static OBJ models. The preview uses solid miniatures in empty cells in place of the original 0.75 alpha pass. The heat needle is pixel drawn and fluid bars use flat colors. Dedicated server tests do not check client rendering.

`hbm:mud_block` is looked up at failure time. Its absence leaves air where the original places world mud. The internal mud tank still functions. Legacy shrapnel, the scale-5 `rbmkmush` effect and achievements are absent.

`WatzGameTests` uses `zirnox_layout` for registration, assembly and teardown, riveting, pump signal and drop, direct placement, reaction feedback, cooling, stack order, lock/menu/NBT, all pellet types and overflow. `TEST_OUTPUT.txt` captures the clean-world `./gradlew.bat build runGameTestServer --console=plain` run.
