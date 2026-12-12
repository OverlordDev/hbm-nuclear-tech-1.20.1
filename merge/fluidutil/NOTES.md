# Fluid utility slice — water pumps and compressors

Port of the four 1.7.10 fluid utility machines to Minecraft 1.20.1 / Forge 47.4.29.

Sources read:

- `com/hbm/blocks/machine/MachinePump.java`, `MachineCompressor.java`,
  `MachineCompressorCompact.java`
- `com/hbm/tileentity/machine/TileEntityMachinePumpBase.java`,
  `TileEntityMachinePumpElectric.java`, `TileEntityMachinePumpSteam.java`
- `com/hbm/tileentity/machine/TileEntityMachineCompressorBase.java`,
  `TileEntityMachineCompressor.java`, `TileEntityMachineCompressorCompact.java`
- `com/hbm/inventory/recipes/CompressorRecipes.java`
- `com/hbm/inventory/container/ContainerCompressor.java`,
  `com/hbm/inventory/gui/GUICompressor.java`
- `ModBlocks` registrations, `AnvilRecipes`/`AssemblyMachineRecipes` entries, language files

## Machine values

| Machine | Block | Hardness / resistance | Texture | Tanks | Energy | Production |
|---|---|---|---|---|---|---|
| `pump_electric` | `PumpBlock(steam=false)` | 5 / 10 | `block_steel` | WATER 1,000,000 mB | buffer 10,000 HE, 1,000 HE/tick | 10,000 mB water/tick |
| `pump_steam` | `PumpBlock(steam=true)` | 5 / 10 | `block_copper` | WATER 100,000; STEAM 1,000; SPENTSTEAM 10 | none | 100 mB steam → 1 mB spent steam + 1,000 mB water per tick |
| `machine_compressor` | `CompressorBlock(compact=false)` | 10 / 20 | `block_steel_machine` | input 16,000 @ pressure 0; output 16,000 @ recipe pressure | buffer 100,000 HE, 2,500 HE/tick base | base process 100 ticks, 3 ports |
| `machine_compressor_compact` | `CompressorBlock(compact=true)` | 10 / 20 | `block_steel_machine` | same | same | same, 6 condenser-shaped ports |

Pump ground scan (both pumps): `groundHeight = 70`, `groundDepth = 4`,
`steamSpeed = 1_000`, `electricSpeed = 10_000`. The scan covers the 3 x 3 x 4 column
under the core; the first layer must be fully solid (`isSolidRender`) and the counted
soil blocks must be at least half of all 36 cells. Ported valid blocks:
`minecraft:grass_block`, `minecraft:dirt`, `minecraft:sand`, `minecraft:mycelium`.
The six unported original entries are `waste_earth`, `dirt_dead`, `dirt_oily`,
`sand_dirty`, `sand_dirty_red` and `ModBlocks.dirt`; they are documented, not invented.

Compressor processing is the original instruction order: fluid identifier retype,
`setupTanks`, the SPEED/POWER/OVERDRIVE formulas, strict `power > powerRequirement`,
progress++ and the process at `progress >= processTime`. Without a matching recipe,
1,000 mB become 1,000 mB of the same fluid at input pressure + 1 and the original
speed-upgrade times 60/20/10 apply; with a recipe the time is
`duration / (speed + 1)`, then `/ (overdrive + 1)`, and the cost is
`2,500 / (power + 1) * (overdrive * 2 + 1)`. Valid upgrade levels: SPEED 3, POWER 3,
OVERDRIVE 9, summed from the two upgrade slots and capped exactly like
`UpgradeManagerNT.checkSlots(slots, 1, 3)`.

## Compressor recipes

| Input | Pressure | Output | Duration | Status |
|---|---|---|---|---|
| PETROLEUM 2,000 mB | 0 | PETROLEUM 2,000 mB @ 1 | 20 ticks | **ported** |
| PETROLEUM 2,000 mB | 1 | LPG 1,000 mB @ 0 | 20 ticks | skipped — LPG not in `HbmFluids` |
| BLOOD 1,000 mB | 3 | HEAVYOIL 250 mB @ 0 | 200 ticks | skipped — BLOOD not in `HbmFluids` |
| PERFLUOROMETHYL 1,000 mB | 0 | PERFLUOROMETHYL 1,000 mB @ 1 | 50 ticks | skipped — fluid not in `HbmFluids` |
| PERFLUOROMETHYL 1,000 mB | 1 | PERFLUOROMETHYL_COLD 1,000 mB @ 0 | 50 ticks | skipped — fluid not in `HbmFluids` |

Ported: 1. Skipped: 4. `CompressorRecipes.SKIPPED` carries the exact skipped rows.
Adding the four missing fluids to `HbmFluids` restores the full table.

## Shells, ports, rotation

- `PumpLayout`: dimensions `{3, 0, 1, 1, 1, 1}`, offset 1, 3 x 4 x 3 = 36 cells.
  Ports: the core's four horizontal neighbours on the bottom layer
  (`TilePortShapes.flare`).
- `CompressorLayout` normal: dimensions `{2, 0, 1, 2, 1, 1}` plus
  `{3, -3, 1, 1, 1, 1}` (the 3 x 3 cap at y+3) and `{8, -4, 0, 0, 1, 1}`
  (the 1 x 1 chimney at y+4..y+8); offset 2; 50 cells. Ports: the lateral cells and the
  cell behind the core at y0.
- `CompressorLayout` compact: dimensions `{2, 0, 1, 1, 3, 3}`, offset 1, 7 x 3 x 3 = 63
  cells. Ports: `TilePortShapes.condenser`, six cells at y+1.
- All shells use one invisible `fluidutil_part` block with DX/DY/DZ offsets biased by 3
  and a `PORT` flag. Only port cells create a `FluidUtilPartEntity`, which forwards
  fluid/energy participation to the core through `IFluidProxy`/`IEnergyProxy`. Breaking
  any shell or the core dismantles the whole machine; breaking a shell drops the core
  item and compressor contents once.
- Facing has four horizontal variants, exactly like the original metadata rotation.

## Registration

`FluidUtilRegistration.register(IEventBus)` registers blocks, BlockItems, block entity
types, the compressor menu and the creative tab entries. `HbmPort.java` is **not**
edited. Because the slice must run standalone in this worktree, `FluidUtilBootstrap`
is a `@Mod.EventBusSubscriber(modid = "hbm", bus = MOD)` class whose static initializer
calls `register(...)`; Forge loads it during mod construction before the registry
events. The merge may call `register(modBus)` from `HbmPort`; the guard makes the
second call a no-op, and `FluidUtilBootstrap` can then be deleted.

## Resources

- Blockstates/models: `pump_steam`, `pump_electric`, `machine_compressor`,
  `machine_compressor_compact`, `fluidutil_part` (`multipart` + air model).
- Loot tables for the four machine cores; the shell has `noLootTable`.
- `textures/gui/processing/gui_compressor.png` copied from the original.
- `data/hbm/structures/fluidutil_layout.nbt`: 14 x 14 x 14 air test structure for the
  multiblock game tests.
- `data/hbm/tags/blocks/fluidutil_pickaxe.json`: slice-local tag containing the four
  machine ids. **The shared `data/minecraft/tags/blocks/mineable/pickaxe.json` was not
  edited.** Merge `merge/fluidutil/pickaxe_tag_entries.json` into that file; until then
  the blocks require the correct tool but are not in the vanilla pickaxe tag.
- Language fragments in `merge/fluidutil/lang_<code>.json` for all ten locales. Keys:
  `block.hbm.pump_electric`, `block.hbm.pump_steam`,
  `block.hbm.machine_compressor`, `block.hbm.machine_compressor_compact`,
  `container.hbm.machineCompressor`, plus the original `tile.*` keys. Values come from
  the original locale; only missing entries fall back to `en_US`. Existing port lang
  JSONs were not modified.
- `merge/fluidutil/tools/`: Python scripts used to generate the assets, layout NBT and
  language fragments (UTF-8).

## Crafting recipes

Creative-only for all four machines; no recipe was added.

- `pump_steam` is an anvil tier-2 recipe (cobblestone 8, planks 16, copper plate 8,
  lead pipe 2). Lead pipe items are not ported.
- `pump_electric` is an anvil tier-3 recipe (stone bricks 8, steel plate 16, lead pipe 4,
  motor 2, vacuum-tube circuit 4). Lead pipe items are not ported.
- `machine_compressor_compact` is an assembly recipe with copper pipes; not ported.
- `machine_compressor` is an assembly recipe whose ingredients all exist
  (`forge:plates/cast_steel` 8, `forge:plates/copper` 4, `hbm:shell_steel` 2,
  `hbm:motor` 3, `hbm:circuit_analog` 1, 200 ticks, 100 HE/tick). It is left
  creative-only because `AssemblyDataGameTests` asserts exactly 11 assembly recipes and
  adding a twelfth would break the existing suite. The merge can add
  `data/hbm/recipes/machine_compressor.json` together with that audit update.

## Tests

`FluidUtilGameTests` (13 tests, `@GameTestHolder("hbm")`, `@PrefixGameTestTemplate(false)`,
template `fluidutil_layout` unless noted) covers:

- registrations, block hardness/resistance, BlockItems, block entity types, menu type,
  pump constants and the invisible shell;
- pump and compressor shell placement, part offsets, port proxies, core relocation and
  dismantling from the core and from a shell;
- pump ground scan: valid solid column, hole in the first layer, 25%/50% soil split,
  no ground;
- electric pump 10,000 mB per 1,000 HE, idle without power, 1,000,000 mB cap, no-ground
  stop; steam pump 100 mB → 1 mB spent + 1,000 mB water, full spent-steam tank, 99 mB
  below threshold, 100,000 mB cap;
- compressor recipe table (1 ported / 4 skipped), exact petroleum conversion
  (2,000 mB @ 0 → 2,000 mB @ 1 in 20 ticks at 2,500 HE), unknown-fluid fallback
  (WATER @ 2 → WATER @ 3, 100 ticks), no-power and full-output stops, speed/power/
  overdrive math, NBT and update-tag round trips, and the original 40-slot menu layout
  with the five pressure buttons.

Verification command from `port-1.20.1` (after deleting `run/`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result:

```
========= 678 GAME TESTS COMPLETE ======================
All 678 required tests passed :)
BUILD SUCCESSFUL in 2m 25s
```

678 = the existing 665 tests plus the 13 new tests. Tail saved in
`merge/fluidutil/TEST_OUTPUT.txt`.

## Deviations

1. `IConfigurableMachine` is not ported; the four config defaults are mutable public
   statics (`groundHeight`, `groundDepth`, `steamSpeed`, `electricSpeed`) fixed at the
   original defaults.
2. The unported HBM soil blocks are not invented; only the four vanilla valid blocks
   participate in the ground scan.
3. No TESR: the pump and compressor cores render their original block texture as a cube
   and the shell is invisible, like the other ported multiblocks. The original
   `RenderPump`, `RenderCompressor` and `RenderCompressorCompact` models and the pump
   loop/compressor piston sounds are not ported.
4. The battery slots of the compressor are inert because `IBatteryItem` and
   `Library.chargeTEFromItems` are not ported. Upgrades work through the port's
   `MachineUpgradeItem` items.
5. `IUpgradeInfoProvider`, `IFluidCopiable` and the look-overlay tooltips are not ported.
6. `IControlReceiver`/`NBTControlPacket` is replaced by the menu button channel: ids 0..4
   call `setCompression`; values outside 0..4 are rejected.
7. The pump had no NBT override in 1.7.10 (water and power were lost on reload). The port
   persists `water`/`steam`/`lps`/`power`; the original packet fields are kept in the
   update tag.
8. The shared shell block uses hardness 5 / resistance 10 for both machine families; the
   compressor core itself keeps 10 / 20.
9. The pickaxe tag and language entries are merge artifacts, not applied to the shared
   files, as required by the task. Until the merge the machines are not in the vanilla
   pickaxe tag and have no translated names.
10. `CompressorRecipes` is a static lookup table, not a datapack recipe type; the original
    was a `SerializableRecipe` registry with JSON loading, but no ported consumer needs
    the reload command yet.
11. `processTime` and `powerRequirement` stay transient and are recomputed every tick,
    exactly like the original fields.
