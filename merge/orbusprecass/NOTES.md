# Orbus (heavy magnetic storage) and PrecAss (precision assembly machine)

Package: `com.hbm.port.machine.orbusprecass`.

Original sources: `com.hbm.blocks.machine.MachineOrbus`, `MachinePrecAss`,
`MachineAssemblyMachine`; `com.hbm.tileentity.machine.storage.TileEntityMachineOrbus`,
`TileEntityBarrel`; `com.hbm.tileentity.machine.TileEntityMachinePrecAss`;
`com.hbm.module.machine.ModuleMachinePrecAss`, `ModuleMachineBase`;
`com.hbm.inventory.recipes.PrecAssRecipes` and `loader.GenericRecipes` (chance outputs);
`com.hbm.items.BrokenItem`; `com.hbm.inventory.container.ContainerMachinePrecAss` and the inherited
`ContainerBarrel`; `com.hbm.inventory.gui.GUIMachinePrecAss` and `GUIBarrel`; the two `ModBlocks`
registrations.

## Files

New Java (all under `port-1.20.1/src/main/java/com/hbm/port/machine/orbusprecass`):

- `OrbusPrecassRegistration` - blocks, items, four block entity types, two menus, the creative
  entries and the required `register(IEventBus)` entry point.
- `OrbusPrecassAutoRegistration` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent`, so this slice needs no edit of `HbmPort`. The call is idempotent, so a
  later direct call from `HbmPort` stays a no-op.
- `OrbusPrecassClientSetup` - `MenuScreens` wiring.
- `OrbusLayout`, `OrbusBlock`, `OrbusPartBlock`, `OrbusPartEntity`, `OrbusEntity`, `OrbusMenu`,
  `OrbusScreen` - the 4 x 5 x 4 multiblock, its block entity, menu and screen.
- `PrecAssLayout`, `PrecAssBlock`, `PrecAssPartBlock`, `PrecAssPartEntity`, `PrecAssEntity`,
  `PrecAssMenu`, `PrecAssScreen` - the 3 x 3 x 3 multiblock, its block entity, menu and screen.
- `PrecAssRecipe`, `PrecAssRecipes` - the ported recipe table, the weighted faulty-product pair
  outputs and the recycling recipes.
- `BrokenItem` - the `broken_item` item with the original NBT (`itemID`, `itemMeta`) and the
  `.prefix` name format.
- `OrbusPrecassGameTests` - 12 game tests.

New assets and data:

- `assets/hbm/blockstates/{machine_orbus,machine_orbus_part,machine_precass,machine_precass_part}.json`.
- `assets/hbm/models/block/{machine_orbus,machine_precass}.json` (`cube_all` with `block_steel`,
  the original texture name) and `assets/hbm/models/item/{machine_orbus,machine_precass,broken_item}.json`.
- `assets/hbm/textures/gui/processing/gui_precass.png` and `assets/hbm/textures/item/broken_item.png`,
  copied from the original pack. `gui_barrel.png` and `block_steel.png` already existed.
- `data/hbm/loot_tables/blocks/{machine_orbus,machine_precass}.json`. The Orbus drop copies the
  original persistent keys (`mode`, `tank`, `tank_max`, `tank_type`, `tank_p`) into the item, which
  is what `IPersistentNBT.getDrops` did in 1.7.10.
- `data/hbm/tags/blocks/orbusprecass_mineable.json` (slice-local pickaxe list) and one reference
  line `#hbm:orbusprecass_mineable` added to `data/minecraft/tags/blocks/mineable/pickaxe.json`.

Helper scripts: `build_orbusprecass_lang.py` (ten lang fragments), `patch_pickaxe.py` (the one tag
reference). Run `orbusprecass_test_run.log` holds the full verification output.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Exact values transferred

### Orbus (`MachineOrbus` / `TileEntityMachineOrbus`)

- Block id `machine_orbus`: `Material.iron`, hardness 5, resistance 10, `block_steel` on all faces.
- `getDimensions() = {4, 0, 2, 1, 2, 1}`, offset 1: a 4 x 5 x 4 volume (80 cells) with the core two
  cells from the back, one from the front, two from the left and one from the right. The long axis
  follows the facing. 79 invisible shell cells.
- `super(512000)`: one 512,000 mB tank, `Fluids.NONE` by default.
- Six barrel slots: identifier (8, 17), emptied identifier (8, 53), drain input (35, 17), emptied
  drain (35, 53), fill input (125, 17), filled output (125, 53); GUI 176 x 166 with the player
  inventory at y = 84 and the hotbar at y = 142.
- Modes 0..3 unchanged: 0 receive only, 1 both at `ConnectionPriority.LOW`, 2 send only, 3 disabled.
- `getDemand`: 0 in modes 2/3, 0 on a pressure mismatch, otherwise `max - fill` for the stored type.
  `getFluidAvailable`: 0 in modes 0/3, 0 on a pressure mismatch, otherwise `fill`.
- `getReceiverSpeed = (mode 0 or 1) ? max(1_000, (max - fill) / 100) : 0`;
  `getProviderSpeed = (mode 1 or 2) ? max(1_000, fill / 100) : 0`. This is the only behaviour the
  Orbus overrides on the barrel, together with the name and the empty `checkFluidInteraction`.
- `checkFluidInteraction` is an empty override in the original ("NO!"), so hot, highly corrosive and
  antimatter fluids are stored without any reaction. The barrel's reaction code is not ported at
  all, so nothing happens in either direction.
- Comparator output `clamp(fill / max * 15 + 1, 0, 15)`, 0 when empty, exactly `getComparatorPower`.
- NBT: short `mode`, tank prefix `tank` (`tank`, `tank_max`, `tank_type`, `tank_p`), plus the six
  item stacks.

### Precision assembly machine (`MachinePrecAss` / `TileEntityMachinePrecAss`)

- Block id `machine_precass`: `Material.iron`, hardness 5, resistance 30, `block_steel`.
- `MachineAssemblyMachine.getDimensions() = {2, 0, 1, 1, 1, 1}`, offset 1: a 3 x 3 x 3 volume
  (27 cells). The eight core-level ring cells are the original `TilePortShapes.assembler` port cells
  and carry the proxy entity (`IFluidProxy` + `IEnergyProxy`); the remaining 18 cells are plain
  invisible shells.
- `super(22)`: slot 0 battery, 1 blueprint, 2/3 upgrades, 4..12 the nine recipe inputs, 13..21 the
  nine recipe outputs.
- Tanks: `inputTank`/`outputTank` of 4,000 mB, conformed every tick to the selected recipe and
  resized to `max(fill, 2 * recipe fill, 4_000)` exactly like `ModuleMachinePrecAss.setupTanks`.
- Power: base `maxPower = 100_000`, then `recipe.power * 100`, then
  `max(power, maxPower, 100_000)`; one draw of `recipe.power` (or `power * multiplier`) per tick.
  Speed: `1 + min(speed, 3)/3 + min(overdrive, 3)`; power multiplier:
  `1 - min(power, 3) * 0.25 + min(speed, 3) + min(overdrive, 3) * 10/3`.
- Progress `min(speed / duration, 1)` per tick, one recipe at most per tick, inputs consumed and
  outputs produced at completion, then the recipe restarts if it can run again.
- `didProcess`, the pool gate on the blueprint slot, the auto-restart of clogged slots and the 0.25x
  restricted-mode speed penalty are the original `ModuleMachineBase` behaviour.
- Automation: accessible slots 4..21; outputs and clogged input slots are extractable.
- `isItemValidForSlot`: battery free, blueprint must be `blueprints`, upgrades must be machine
  upgrades, recipe slots only accept the selected recipe's item (stack size ignored).
- NBT: `power`, `maxPower`, `progress0`, `recipe0`, `restrictedMode`, tanks `i`/`o`, item stacks.
- GUI: 176 x 256 `gui_precass.png`; power bar (152, 18) 16 x 61; input tank (8, 115) and output tank
  (80, 115) 52 x 16; progress (62, 126) 70 x 16; LEDs (51, 121)/(56, 121); recipe slot (8, 126).

### Recipe table (16 recipes)

The original has 16 `registerPair` recipes plus five plain ones. Eight pairs plus their eight
recycling recipes are ported. "Faulty" is the original `registerPair` chance: a weighted output slot
that produces the real stack at that percentage and `BrokenItem.make(output)` for the rest; nothing
is produced only if the weighted pick lands on a zero-count collapse, which cannot happen here
because both weights are positive.

| # | Recipe | Ticks | HE/t | Inputs (positional, slot 4..) | Output | Faulty | Reclaim |
|---|--------|-------|------|-------------------------------|--------|--------|---------|
| 1 | `precass.chip` (528) | 100 | 200 | `circuit_silicon` x1, `plate_polymer` x3, `wire_fine_gold` x4 | `circuit_chip` | 90% | 90% |
| 2 | `precass.upgrade_speed_ii` (528) | 300 | 10,000 | `circuit_chip` x8, `circuit_capacitor_tantalium` x4, `upgrade_speed_1` x1, any plastic ingot x4 | `upgrade_speed_2` | 50% | 75% |
| 3 | `precass.upgrade_effect_ii` (528) | 300 | 10,000 | `circuit_chip` x8, `circuit_capacitor_tantalium` x4, `upgrade_effect_1` x1, any plastic ingot x4 | `upgrade_effect_2` | 50% | 75% |
| 4 | `precass.upgrade_power_ii` (528) | 300 | 10,000 | `circuit_chip` x8, `circuit_capacitor_tantalium` x4, `upgrade_power_1` x1, any plastic ingot x4 | `upgrade_power_2` | 50% | 75% |
| 5 | `precass.upgrade_ab_ii` (528) | 300 | 10,000 | `circuit_chip` x8, `circuit_capacitor_tantalium` x4, `upgrade_afterburn_1` x1, any plastic ingot x4 | `upgrade_afterburn_2` | 50% | 75% |
| 6 | `precass.upgrade_overdive_i` | 200 | 1,000 | `upgrade_speed_3`, `upgrade_effect_3`, `ingot_saturnite` x16, any hard plastic ingot x16, `circuit_advanced` x16 | `upgrade_overdrive_1` | 50% | 75% |
| 7 | `precass.upgrade_overdive_ii` | 600 | 5,000 | `upgrade_overdrive_1`, `upgrade_speed_3`, `upgrade_effect_3`, `ingot_saturnite` x16, `ingot_cft` x8, `circuit_capacitor_board` x16 | `upgrade_overdrive_2` | 50% | 75% |
| 8 | `precass.upgrade_overdive_iii` | 1,200 | 100,000 | `upgrade_overdrive_2`, `upgrade_speed_3`, `upgrade_effect_3`, any bismoid bronze ingot x16, `ingot_cft` x16, `circuit_bismoid` x16 | `upgrade_overdrive_3` | 25% | 75% |

Each pair also registers `<name>.recycle` with the same duration and power, the broken output as its
only input (`NBTStack` in the original) and every input stack returned with the reclaim chance per
item (`fReclaim = reclaim / 100`, applied per item by `ChanceOutput.collapse`). The 528 recipes are
hidden unless `PrecAssRecipes.ENABLE_528` is set, exactly like `GeneralConfig.enable528 = false`.

Ore dictionary groups are expanded to the concrete port items of the same group:
`ANY_PLASTIC.ingot` -> `ingot_polymer`/`ingot_bakelite`, `ANY_HARDPLASTIC.ingot` ->
`ingot_pc`/`ingot_pvc`, `ANY_BISMOIDBRONZE.ingot` -> `ingot_bismuth_bronze`/`ingot_arsenic_bronze`.
Matching is by item identity; a group member that the port does not register simply drops out.

The original also has expensive-mode variants for the two orbital recipes and a 50% reclaim variant
for 528; the port has no config and those recipes are not ported, so the default (non-expensive)
values are used everywhere.

### Recipes that stay unported

Each needs content the port does not register; `PrecAssRecipes.SKIPPED` lists them.

| Original recipe | Missing content |
|---|---|
| `precass.crystalcircuit`, `precass.singularity` | output `orbital_assembly` (`CRYSTAL_CIRCUIT`, `SINGULARITY`); `singularity` (`PROTO`), `plate_welded_tcalloy`/`plate_welded_cdalloy`, `wire_dense_bscco` |
| `precass.chip_bismoid`, `precass.controller`, `precass.controller_advanced` | input fluid `PERFLUOROMETHYL` |
| `precass.chip_quantum` | input fluid `HELIUM4`, `wire_dense_bscco`, `nugget_arsenic`+`ingot_pc`/`pvc` are present but the fluid is not |
| `precass.controller_quantum` | input fluid `PERFLUOROMETHYL_COLD` |
| `precass.atomic_clock` | `wire_fine_zirconium` |
| `precass.upgrade_fortune_ii`, `precass.upgrade_fortune_iii`, `precass.upgrade_speed_iii`, `precass.upgrade_effect_iii`, `precass.upgrade_power_iii`, `precass.upgrade_ab_iii` | the fortuna/ab/speed/effect/power base upgrades are present, but the second-tier recipes need `SOLVENT` (500 mB); `upgrade_fortune_1/2` are not registered at all |
| `precass.blueprints`, `precass.beigeprints` | output `blueprint_folder` (0 and 1) |
| `precass.rpahelmet`, `precass.rpaplate`, `precass.rpalegs`, `precass.rpaboots` | `plateCastSaturnite`/`mechanismSaturnite`, which the original `OreDictManager` never registers either, so these four recipes cannot match in 1.7.10; `parts_legendary` is also absent |

No crafting recipe exists for either machine in the original (`CraftingManager` has no entry), so
both stay creative-only, exactly like 1.7.10.

## Deviations

1. No TESRs. `RenderOrbus` and the precision assembler's ring/arm/striker animation, the assembler
   strike/start/stop sounds and the motor loop are not ported; both cores render the original
   `block_steel` cube and the shell cells are invisible like the original dummies. The animation
   state fields (`ring*`, `armAngles`, `strikers`, `frame`) were therefore omitted; `didProcess`
   remains because the GUI LEDs use it.
2. The `TilePort` layer is not ported. Fluid and energy reach the core through shell proxies
   (`IFluidProxy`/`IEnergyProxy`), the same contract the ported chemical plant and machine tank use.
   The Orbus gives every shell cell a proxy (the original gives every dummy cell a
   `TileEntityProxyCombo`); the precision assembler proxies its eight core-level ring cells, which
   are the original `TilePortShapes.assembler` cells.
3. `Library.chargeTEFromItems` is omitted because the port has no `IBatteryItem`; the battery slot is
   inert, as in the other ported machines. Power arrives through `IEnergyReceiver`/`PowerNet`.
4. `BrokenItem` cannot render the stored item icon under its own broken overlay with a 1.20 item
   model; the port keeps the single `broken_item` sprite and lists the stored item in the tooltip.
   The `itemID`/`itemMeta` NBT and the `.prefix` name format are unchanged.
5. The original `GUIScreenRecipeSelector` is replaced by a deterministic cycle button at the same
   position (8, 126), like the ported assembly machine and chemical plant; `receiveControl` becomes
   `AbstractContainerMenu.clickMenuButton`. Ghost recipe icons inside empty slots are not drawn.
6. The fluid gauges are drawn as colour fills over the original windows instead of the 1.7.10 fluid
   texture atlas, because the port has no fluid texture sheet.
7. `GeneralConfig.enable528` is `PrecAssRecipes.ENABLE_528` (default `false`); the expensive-mode
   alternates are not ported (no config system in the port).
8. The Orbus `IPersistentInfoProvider` item tooltip ("512,000mB ...") is not ported; the tank
   contents survive breaking through the loot table `copy_nbt` instead of `IPersistentNBT`.
9. The original NEI handlers for the precision assembler are not ported (the port has no NEI
   integration); the ported recipe list covers the same recipes.

## Lang fragments

`merge/orbusprecass/lang_<code>.json` (also copied to `port-1.20.1/merge/orbusprecass`) contains the
same nine keys for all ten port locales:

- `block.hbm.machine_orbus`, `block.hbm.machine_precass`
- `container.hbm.orbus`, `container.hbm.machine_precass`
- `item.hbm.broken_item`, `item.hbm.broken_item.prefix`, `precass.recycle`
- `tile.machine_orbus.name`, `tile.machine_precass.name`

Values are the original `en_US.lang`/`de_DE.lang`/`ja_JP.lang`/`pt_BR.lang`/`ru_RU.lang`/
`uk_UA.lang`/`zh_CN.lang` entries. `fr_FR` has none of them and uses en_US; `it_IT` and `pl_PL`
only have the Orbus entries, so the precision assembler keys fall back to en_US and the Orbus keys
keep their original values. No value was invented.

## Verification

Command, from `port-1.20.1`, after deleting `run/world`:

    .\gradlew.bat build runGameTestServer --console=plain

Result: `All 1378 required tests passed :)` and `BUILD SUCCESSFUL in 7m 9s`. The 1378 tests are the
1366 pre-existing tests plus the 12 `OrbusPrecassGameTests` of this slice, which run in their own
`orbusprecass` batch so the default batches keep their baseline composition. The full tail is in
`merge/orbusprecass/TEST_OUTPUT.txt`; the complete log is `port-1.20.1/orbusprecass_test_run.log`.

During tuning, three intermediate runs hit pre-existing random tests of other slices
(`fusevaluesandtriggersmatchoriginal` twice, `custommissilefliesanddetonateswiththewarhead`,
`landminetriggersonlywhenprimed`, `redstoneacrossthedecklaunchesthroughthedesignator` once each);
none of them touches this slice, and rerunning produced the green run above.
