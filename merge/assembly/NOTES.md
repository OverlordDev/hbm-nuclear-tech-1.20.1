# Assembly Machine port (HBM 1.7.10 -> 1.20.1 / Forge 47.4.29)

Feature package: `com.hbm.port.machine.assembly` (worktree `port-1.20.1`).

## Original sources read

- `com/hbm/tileentity/machine/TileEntityMachineAssemblyMachine.java`
- `com/hbm/blocks/machine/MachineAssemblyMachine.java`
- `com/hbm/inventory/container/ContainerMachineAssemblyMachine.java`
- `com/hbm/inventory/gui/GUIMachineAssemblyMachine.java`
- `com/hbm/module/machine/ModuleMachineAssembler.java` and `ModuleMachineBase.java`
- `com/hbm/inventory/UpgradeManagerNT.java`
- `com/hbm/inventory/recipes/AssemblyMachineRecipes.java`
- `com/hbm/items/machine/ItemMachineUpgrade.java`, `ItemBlueprints.java`, `ItemMetaUpgrade.java`
- `com/hbm/inventory/recipes/anvil/AnvilRecipes.java` (the assembly machine is an anvil tier-2 craft in the original, not an assembly recipe)
- `com/hbm/render/tileentity/RenderAssemblyMachine.java` and `main/ResourceManager.java`
- `MainRegistry` / `ModItems` / `ModBlocks` texture registrations and all ten `assets/hbm/lang/*.lang` files

## Files added

Java (`port-1.20.1/src/main/java/com/hbm/port/machine/assembly/`):

- `AssemblyRegistration.java` - blocks/items/BE/menu/recipe serializer/type/creative/client screen
- `AssemblyBlock.java` - single block, horizontal `FACING`, menu provider, contents drop
- `AssemblyEntity.java` - 17 slots, `IEnergyReceiver`, original tick/power/progress math, save/load, sided rules
- `AssemblyMenu.java` - original slot coordinates, 8 `ContainerData` values, shift-click rules, selector button
- `AssemblyScreen.java` - 176 x 256 GUI, power bar, 70 px progress bar, selector button
- `AssemblyClient.java` - screen registration
- `AssemblyRecipe.java` - `hbm:assembly` recipe type + serializer, positional inputs with counts, one output, duration, power, optional pool/group
- `AssemblyRecipes.java` - deterministic (id-sorted) recipe lookup and blueprint-pool filtering
- `MachineUpgradeItem.java` - port of `ItemMachineUpgrade` with separate item ids per subtype/tier
- `BlueprintItem.java` - port of `ItemBlueprints` (NBT "pool", copy on right-click with paper)
- `AssemblyGameTests.java` - 12 game tests

Resources:

- `assets/hbm/blockstates/machine_assembly_machine.json`
- `assets/hbm/models/block/machine_assembly_machine.json`
- `assets/hbm/models/item/machine_assembly_machine.json`
- `assets/hbm/models/item/{blueprints,upgrade_template,upgrade_*}.json`
- `assets/hbm/textures/gui/processing/gui_assembly_machine.png`
- `assets/hbm/textures/item/{blueprints,upgrade_template,upgrade_*}.png`
- `data/hbm/loot_tables/blocks/machine_assembly_machine.json`
- `data/hbm/recipes/assembly/{plate_aluminium,plate_copper,plate_lead,plate_steel,plate_titanium}.json`
- `merge/assembly/lang_<code>.json` for all ten locales

## Ported behavior and values

Slots (verified from `super(17)` + container/GUI):

| index | purpose | container position |
| --- | --- | --- |
| 0 | battery (inert in this port) | 152, 81 |
| 1 | blueprint / template (not consumed) | 35, 126 |
| 2, 3 | two machine upgrades (not three) | 152, 108 / 152, 126 |
| 4..15 | 12 recipe inputs | 3 columns x 4 rows at 8/26/44, 18/36/54/72 |
| 16 | output | 98, 45 |

Power:

- Base `maxPower` field = `100_000` HE.
- Every tick: if a recipe is selected, `maxPower = recipe.power * 100`, then
  `maxPower = max(power, maxPower, 100_000)`.
- Processing drains `recipe.power` (or `(long)(recipe.power * multiplier)`) every processed tick.
- `IEnergyReceiver.transferPower` clamps to `getMaxPower()`; `getReceiverSpeed()` is `maxPower`;
  priority `NORMAL`; `isLoaded()` follows the port's `loaded && !isRemoved()` convention.

Progress (from `ModuleMachineBase`):

- `progress += min(speed / duration, 1)` per processed tick.
- Completion at `progress >= 1`: consume inputs and produce the output, then re-run
  `canProcess`; if it still passes keep `progress - 1`, otherwise reset to 0.
- If `canProcess` fails, progress is reset to 0 and no power is drained.

Upgrades (`UpgradeManagerNT` levels 0..3, slots 2 and 3, tiers summed then capped at 3):

- `speed = 1 + speedLevel/3 + overdriveLevel`
- `power = 1 - powerLevel*0.25 + speedLevel + overdriveLevel*10/3`
- SPEED/POWER/OVERDRIVE are the machine's valid upgrades. EFFECT upgrades are accepted by the
  slot but ignored, exactly as in the original. `upgrade_stack` (`ItemMetaUpgrade`, type SPECIAL)
  is not accepted by the original machine and is not ported.

Recipes ported (all values from `AssemblyMachineRecipes`; only ingredients AND outputs existing
in the port were used):

| port id | original id | output | duration | power | pool / group |
| --- | --- | --- | --- | --- | --- |
| `hbm:assembly/plate_copper` | `ass.platecopper` | `hbm:plate_copper` | 60 | 100 | `alt.plates` / `autoswitch.plates` |
| `hbm:assembly/plate_steel` | `ass.platesteel` | `hbm:plate_steel` | 60 | 100 | same |
| `hbm:assembly/plate_aluminium` | `ass.platealu` | `hbm:plate_aluminium` | 60 | 100 | same |
| `hbm:assembly/plate_titanium` | `ass.platetitanium` | `hbm:plate_titanium` | 60 | 100 | same |
| `hbm:assembly/plate_lead` | `ass.platelead` | `hbm:plate_lead` | 60 | 100 | same |

No other original entry has all of its inputs and output in this port. In particular the
assembly-machine anvil craft (8 steel ingots, 4 copper plates, 2 motors, 2 analog / 4 vacuum-tube
circuits) is missing motors and circuits, so the machine remains creative-only; the same applies
to every upgrade craft (soldering station / precass, both unported).

Blueprints keep the original pool rule: a pooled recipe only runs when slot 1 holds a blueprint
whose NBT `pool` equals the recipe pool. The only ported pool is `alt.plates`; a creative
blueprint variant is registered for it. The item is not consumed.

## Game tests (12, all passing)

`AssemblyGameTests`: block placement/facing/loot; menu slots and data; recipe matching/counts and
serializer round-trip; insufficient power; 60-tick completion and single consumption; output
blocking; speed III / power III / overdrive I effects; blueprint pool gating; sided automation;
save/load; PowerNet provider transfer; deterministic recipe cycling.

## Deviations / notes

1. **Single block.** The original is a 3x3x3 `BlockDummyable` multiblock with 12 extra ports.
   The task requires a single block, so the core block is the whole machine; dummy parts,
   proxy combo, fluid/power ports and port PIFIFO are not ported.
2. **Block model/texture.** The original block itself declares only `hbm:block_steel`; the
   machine body is a `TileEntitySpecialRenderer` wavefront model spanning 3x3x3. There are no
   `machine_assembly_machine_*.png` block textures in the original (the task text assumes they
   exist). The port uses a `block_steel` cube plus the original blockstate rotation; the 3x3x3
   TESR/OBJ, arms, ring animation and audio are not ported.
3. **GUI texture name.** The original file is `textures/gui/processing/gui_assembler.png`.
   It was copied byte-for-byte to `gui_assembly_machine.png` (the filename requested by the
   task) and the original 176 x 256 layout, slot coordinates, power bar and progress bar were
   kept. LEDs, ghost input icons and tooltip recipe lists are simplified.
4. **Recipe selection.** The original stores a recipe name and opens a scrollable
   `GUIScreenRecipeSelector`. The port keeps the stored name, the blueprint pool and the
   auto-switch group, but exposes a deterministic 18x18 cycle button at the original selector
   position (7,125; left click next, right click previous) and auto-selects the first pool
   recipe when a blueprint is inserted. This is the only interaction-level adaptation.
5. **Fluids.** `GenericRecipe`/`AssemblyMachineRecipes` allow one fluid input and one fluid
   output (limit 1 each), but none of the recipes whose items exist in the port uses a fluid.
   No `HbmFluidTank`, fluid ports or fluid GUI bars were added; the recipe type deliberately
   has no fluid fields.
6. **Battery charging.** `Library.chargeTEFromItems(slots, 0, ...)` needs `IBatteryItem`, which
   is not ported. Slot 0 still exists and accepts items like the original plain slot, but it
   does not charge the machine.
7. **Not ported:** pollution, `networkPackNT` (replaced by menu data + BE update tag), assembler
   arms/ring interpolation, looped audio, ROR functions, upgrade-info tooltips, the meteorite
   sword conversion, and `ItemStack`-damage-only output comparison (1.20.1 compares item + tags
   via `isSameItemSameTags`).
8. **Registration.** `HbmPort.java` is untouched. `AssemblyRegistration` is annotated
   `@Mod.EventBusSubscriber(modid = "hbm", bus = MOD)` and calls `register(...)` on
   `FMLConstructModEvent`, with an idempotent guard so a future `HbmPort` call is harmless.
9. **Upgrade stack item.** `upgrade_stack_1..3` are `ItemMetaUpgrade` (stack ejection, type
   SPECIAL). The assembly machine never used them, so they are not registered.
10. **Original tooltip inconsistency.** `provideInfo` prints "+50% consumption per speed level"
    but the actual code adds `1.0 * level` (i.e. +100%). The port follows the code, as required
    for behavior.
11. **Recipe ids** use the port's data-driven names (`hbm:assembly/plate_*`) instead of the
    original internal names (`ass.plate*`); the five ids are listed in the table above.

## Build/test

From `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `193 GAME TESTS COMPLETE`, `All 193 required tests passed :)`,
`BUILD SUCCESSFUL`. The 181 pre-existing tests are unchanged; 12 assembly tests were added.
The tail is saved in `merge/assembly/TEST_OUTPUT.txt`.
