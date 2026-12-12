# Chemical Plant (`machine_chemical_plant`) – port notes

Slice root: `port-1.20.1`. Package: `com.hbm.port.machine.chemical`.
Original sources: `com/hbm/blocks/machine/MachineChemicalPlant.java`,
`com/hbm/tileentity/machine/TileEntityMachineChemicalPlant.java`,
`com/hbm/module/machine/ModuleMachineChemplant.java`,
`com/hbm/module/machine/ModuleMachineBase.java`,
`com/hbm/inventory/recipes/ChemicalPlantRecipes.java`,
`com/hbm/inventory/container/ContainerMachineChemicalPlant.java`,
`com/hbm/inventory/gui/GUIMachineChemicalPlant.java`.

## Block and multiblock

| Property | Original | Port |
|---|---|---|
| `getDimensions()` | `{2, 0, 1, 1, 1, 1}` | same (`ChemicalPlantLayout.DIMENSIONS`) |
| `getOffset()` | `1` | same |
| Footprint | 3 x 3 x 3 = 27 cells | same |
| Hardness / resistance | `5.0F` / `30.0F` | same |
| Material / sound | `Material.iron` / metal | `SoundType.METAL` |
| Texture | `hbm:block_steel` | same (`block_steel.png`) |
| Ports | `TilePortShapes.assembler` (8 cells, 12 connections) | same definitions in `ChemicalPlantLayout.ports` |
| Port proxies | `TileEntityProxyCombo().inventory().power().fluid()` | `ChemicalPlantPartEntity` (`IFluidProxy` + `IEnergyProxy`) |
| Loot / tool | own block, pickaxe | own loot table and `minecraft:mineable/pickaxe` |

The 26 non-core cells are invisible `machine_chemical_plant_part` blocks that store their offset
from the core (`dx/dy/dz`) and whether they are a port. The core layer ring (8 cells) carries the
proxy block entity; the other 18 cells do not. Breaking any cell or the core dismantles the whole
structure; breaking a shell drops the core through `destroyBlock`, like the refinery port.

## Block entity values

| Value | Original | Port |
|---|---|---|
| Inventory | `super(22)` | 22 |
| Input tanks | 3 x 24,000 mB `Fluids.NONE` | same (`inputTanks`) |
| Output tanks | 3 x 24,000 mB `Fluids.NONE` | same (`outputTanks`) |
| Power buffer | `maxPower = 100_000`; `recipe.power * 100`; `max(power, maxPower, 100_000)` | same, floor is always 100,000 HE |
| Process step | `min(speed / duration, 1)` per tick | same |
| Power draw | `recipe.power` per tick; `(long)(recipe.power * pow)` when `pow != 1` | same |
| Speed | `1 + min(speed,3)/3 + min(overdrive,3)` | same |
| Power multiplier | `1 - min(power,3)*0.25 + min(speed,3) + min(overdrive,3)*10/3` | same |
| Restricted mode | speed x0.25 | same |
| Item input rule | `stack.stackSize >= count`, consume `count` | same |
| Chance output | per-item roll, `collapse()` | same (`ItemOutput.collapse`) |
| Output blocking | item type/count + fluid capacity | same |

Slot map (original container coordinates): 0 battery (152,81), 1 blueprint (35,126), 2/3 upgrades
(152,108)/(152,126), 4..6 item inputs (8/26/44,99), 7..9 item outputs (80/98/116,99), 10..12 fluid
input cans (8/26/44,54), 13..15 emptied cans (8/26/44,72), 16..18 fluid output cans
(80/98/116,54), 19..21 filled cans (80/98/116,72). Player inventory at (8,174)/(8,232), GUI
176 x 256.

NBT keys are the original ones: `i0..i2`, `o0..o2` (with `_max`, `_type`, `_p`), `power`,
`maxPower`, `progress0`, `recipe0`, `restrictedMode`; items use the port's `ContainerHelper`
layout.

## Recipe type and ported entries

Type: `hbm:chemical_plant` (serializer and recipe type id `hbm:chemical_plant`). Recipes live in
`data/hbm/recipes/chemical_plant/`. The JSON keeps the original `name` (internal `chem.*` id),
`duration`, per-tick `power`, positional `item_inputs` with `count`, `fluid_inputs` with
`amount`/optional `pressure`, `item_outputs` with optional `chance` (default 1, per-item roll), and
`fluid_outputs` with `amount`/optional `pressure`. An optional `pool` implements the original
blueprint-pool gate; neither ported entry is pooled.

Ported entries (2):

| Name | Input | Output | Duration | Power |
|---|---|---|---|---|
| `chem.hydrogen` | 1x `forge:gems/coal` (`Items.COAL`), 8,000 mB WATER | 500 mB HYDROGEN | 20 | 400 HE/t |
| `chem.aggregate` | 16x cobblestone | 8x gravel + 8x sand | 320 | 500 HE/t |

`COAL.gem()` in 1.7.10 is `gemCoal`, which the original registers for `Items.coal`; the port uses
the existing `forge:gems/coal` tag whose only value is `minecraft:coal`. `chem.aggregate` is
vanilla-only. Nothing was substituted.

## Skipped recipes (80)

Every recipe below is absent because at least one item, fluid or block id it needs does not exist
in the port. `ChemicalPlantRecipes.SKIPPED_NAMES` lists the same 80 names in source order and the
game test asserts none of them is loaded.

| # | Recipe | Missing id(s) |
|---|---|---|
| 1 | `chem.hydrogencoke` | item `coke` (`ANY_COKE.gem`) |
| 2 | `chem.oxygen` | fluid `AIR` |
| 3 | `chem.xenon` | fluids `AIR`, `XENON` |
| 4 | `chem.xenonoxy` | fluids `AIR`, `XENON` |
| 5 | `chem.helium3` | block/item `moon_turf`, fluid `HELIUM3` |
| 6 | `chem.co2` | fluid `CARBONDIOXIDE` |
| 7 | `chem.perfluoromethyl` | fluids `UNSATURATEDS`, `PERFLUOROMETHYL` |
| 8 | `chem.cccentrifuge` | fluids `CHLOROCALCITE_CLEANED`, `SULFURIC_ACID`, `POTASSIUM_CHLORIDE`, `CALCIUM_CHLORIDE` |
| 9 | `chem.ticl4` | item `ingotIlmenite`, item `coke`, fluid `CHLORINE`, fluid `TITANIUM_TETRACHLORIDE` |
| 10 | `chem.ethanol` | fluid `ETHANOL` |
| 11 | `chem.biogas` | item `biomass`, fluid `AIR`, fluid `BIOGAS` |
| 12 | `chem.biofuel` | fluids `BIOGAS`, `ETHANOL`, `BIOFUEL` |
| 13 | `chem.reoil` | fluids `SMEAR`, `RECLAIMED` |
| 14 | `chem.gasoline` | fluid `GASOLINE` |
| 15 | `chem.coallube` | fluids `COALCREOSOTE`, `LUBRICANT` |
| 16 | `chem.heavylube` | fluid `LUBRICANT` |
| 17 | `chem.tarsand` | item `anyTar`, fluid `BITUMEN` |
| 18 | `chem.tel` | item `anyTar`, item `fuel_additive` |
| 19 | `chem.deicer` | item `fuel_additive` (DEICER) |
| 20 | `chem.cobble` | fluid `LAVA` |
| 21 | `chem.stone` | fluids `LAVA`, `AIR` |
| 22 | `chem.obsidian` | fluids `LAVA`, `AIR` |
| 23 | `chem.concrete` | item `powder_cement` |
| 24 | `chem.concreteasbestos` | item `powder_cement` |
| 25 | `chem.ducrete` | item `powder_cement`, item `ingotFerrouranium` |
| 26 | `chem.liquidconk` | item `powder_cement`, fluid `CONCRETE` |
| 27 | `chem.asphalt` | fluid `BITUMEN` |
| 28 | `chem.batterylead` | fluid `SULFURIC_ACID`, item `battery_pack` (BATTERY_LEAD) |
| 29 | `chem.batterylithium` | item `dustLithium`, item `plastic` (`ANY_PLASTIC.ingot`), item `battery_pack` (BATTERY_LITHIUM) |
| 30 | `chem.batterysodium` | item `dustSodium`, item `dustIron`, item `hardplastic` (`ANY_HARDPLASTIC.ingot`), item `battery_pack` (BATTERY_SODIUM) |
| 31 | `chem.batteryschrabidium` | item `dustSchrabidium`, item `bismoidbronze` (`ANY_BISMOIDBRONZE.plateCast`), fluid `HELIUM4`, item `battery_pack` (BATTERY_SCHRABIDIUM) |
| 32 | `chem.batteryquantum` | item `wireDenseBSCCO`, item `pellet_charged`, item `ingot_cft`, fluids `PERFLUOROMETHYL_COLD`, `PERFLUOROMETHYL`, item `battery_pack` (BATTERY_QUANTUM) |
| 33 | `chem.desh` | item `powder_desh_mix`, fluid `MERCURY`, item `ingot_desh` |
| 34 | `chem.deshcracked` | item `powder_desh_mix`, fluid `LIGHTOIL_CRACK`, fluid `MERCURY`, item `ingot_desh` |
| 35 | `chem.polymer` | item `ingot_polymer` |
| 36 | `chem.bakelite` | fluid `AROMATICS`, item `ingot_bakelite` |
| 37 | `chem.rubber` | fluid `UNSATURATEDS`, item `ingot_rubber` |
| 38 | `chem.hardplastic` | fluids `XYLENE`, `PHOSGENE`, item `ingot_pc` |
| 39 | `chem.pvc` | item `dustCadmium`, fluids `UNSATURATEDS`, `CHLORINE`, item `ingot_pvc` |
| 40 | `chem.kevlar` | fluid `AROMATICS`, fluids `PHOSGENE`/`CHLORINE`, item `plate_kevlar` |
| 41 | `chem.lightconstruction` | item `plateDuraSteel`, fluids `XYLENE`, `PHOSGENE`, `SOURGAS`, item `part_generic` (ALCLAD) |
| 42 | `chem.carboncarbon` | item `coke`, fluids `HEAVYOIL_VACUUM`, `SYNGAS`, item `part_generic` (ALCLAD) |
| 43 | `chem.meth` | fluids `LUBRICANT`, `PEROXIDE`, item `chocolate` |
| 44 | `chem.epearl` | item `dustDiamond`, fluids `XPJUICE`, `ENDERJUICE` |
| 45 | `chem.meatprocessing` | item `glyphid_meat`, fluid `SALIENT` |
| 46 | `chem.rustysteel` | blocks `deco_steel`, `deco_rusty_steel` |
| 47 | `chem.biosolidfuel` | item `biomass_compressed`, item `solid_fuel` |
| 48 | `chem.biooilsolidfuel` | item `biomass_compressed`, fluid `HEATINGOIL`, item `solid_fuel` |
| 49 | `chem.oilelectrodes` | fluid `HEATINGOIL`, item `arc_electrode` |
| 50 | `chem.lubeelectrodes` | fluid `LUBRICANT`, item `arc_electrode` |
| 51 | `chem.peroxide` | fluid `PEROXIDE` |
| 52 | `chem.sulfuricacid` | fluid `PEROXIDE`, fluid `SULFURIC_ACID` |
| 53 | `chem.nitricacid` | fluid `SULFURIC_ACID` (input is sulfuric acid, not water) |
| 54 | `chem.birkeland` | fluid `AIR` |
| 55 | `chem.schrabidic` | item `pellet_charged`, fluids `SAS3`, `PEROXIDE`, `SCHRABIDIC` |
| 56 | `chem.schrabidate` | item `dustIron`, fluid `SCHRABIDIC`, item `powder_schrabidate` |
| 57 | `chem.coltancleaning` | item `dustColtan`, fluid `PEROXIDE`, item `powder_coltan`, item `dust` |
| 58 | `chem.coltanpain` | item `powder_coltan`, fluid `PAIN` |
| 59 | `chem.coltancrystal` | fluids `PAIN`, `PEROXIDE`, item `gem_tantalium`, item `dust` |
| 60 | `chem.cordite` | item `cordite` |
| 61 | `chem.rocketfuel` | item `solid_fuel`, item `rocket_fuel` |
| 62 | `chem.dynamite` | item `ball_dynamite` |
| 63 | `chem.tnt` | fluid `AROMATICS`, item `ball_tnt` |
| 64 | `chem.tatb` | item `ball_tnt`, fluid `SOURGAS`, item `ball_tatb` |
| 65 | `chem.c4` | fluid `UNSATURATEDS`, item `ingot_c4` |
| 66 | `chem.napalm` | fluids `GASOLINE`, `AROMATICS`, item `canister_napalm` |
| 67 | `chem.laminate` | fluids `XYLENE`, `PHOSGENE`, tag `blockGlass` |
| 68 | `chem.polarized` | tag `paneGlass`, item `part_generic` (GLASS_POLARIZED) |
| 69 | `chem.yellowcake` | fluid `PEROXIDE`, item `powder_yellowcake` |
| 70 | `chem.uf6` | item `powder_yellowcake`, fluid `UF6` |
| 71 | `chem.puf6` | fluid `PUF6` |
| 72 | `chem.sas3` | item `dustSchrabidium`, fluid `PEROXIDE`, fluid `SAS3` |
| 73 | `chem.balefire` | item `egg_balefire_shard`, fluid `KEROSENE`, item `powder_balefire`, fluid `BALEFIRE` |
| 74 | `chem.dhc` | fluids `DEUTERIUM`, `REFORMGAS`, `SYNGAS`, `DHC` |
| 75 | `chem.agar` | fluid `SALIENT`, item `bacteria` (AGAR) |
| 76 | `chem.anthraxrecycling` | fluid `SALIENT`, item `bacteria` |
| 77 | `chem.growinertanthrax` | item `bacteria` (ANTHRAX_INERT/AGAR) |
| 78 | `chem.growmutatedanthrax` | item `bacteria` (ANTHRAX_MUTATED/AGAR) |
| 79 | `chem.mutateanthrax` | item `bacteria`, item `nuclear_waste_tiny` |
| 80 | `chem.osmiridiumdeath` | item `powder_paleogenite`, fluid `PEROXIDE`, fluid `DEATH` |

Notes on the checks: `KNO.dust()` (`dustSaltpeter`), `S.dust()` (`dustSulfur`), `F.dust()`
(`dustFluorite`), `PB.dust()` (`dustLead`), `CO.dust()` (`dustCobalt`), `STEEL.plate()`,
`TI.plate()`, `STEEL.bolt()`, `CO60.nugget()` and `U.billet()` all exist in the port, so they are
not listed as missing. `chem.polymer` is blocked only by its output `ingot_polymer`; its inputs
(`powder_coal`, fluorite dust, PETROLEUM) exist. `chem.nitricacid` is blocked only by
`SULFURIC_ACID`; its `NITRIC_ACID` output exists. The task's hint about coltan was checked against
the source: `chem.coltancleaning` needs `PEROXIDE`, not nitric acid, so it stays skipped.

## Deviations from the original

All are consequences of systems/items that do not exist in this slice; no recipe value was
invented or changed.

* **Battery charging**: `Library.chargeTEFromItems(slots, 0, ...)` and `IBatteryItem` are not
  ported, so slot 0 is an inert item slot (same compromise as the refinery/assembly ports).
* **Upgrade manager**: `UpgradeManagerNT.checkSlots(slots, 2, 3)` is not ported; the two upgrade
  slots are read directly with the original tier caps (3).
* **Ports**: the original active `TilePort`/`ModulePortMan` system is replaced by the port's
  passive proxy parts. `getPorts()` still returns the twelve original definitions so tests can
  assert the shape.
* **`networkPackNT`**: replaced by `ContainerData` (power/maxPower split into 15-bit words, six
  tank fills/types, permille progress, processed flag, recipe index/count, restricted flag).
* **Audio/animation**: the chemplant loop sound, client `anim`/`frame`, `createAudioLoop`,
  `getRenderBoundingBox` and the 65,536 render distance are not ported (no TESR/audio system).
* **Interfaces**: `IControlReceiver`, `IUpgradeInfoProvider`, `IRORValueProvider`,
  `IRORInteractive`, `IFluidCopiable` are not ported. The GUI recipe selector is replaced by a
  deterministic cycle button at the original selector position; left-click cycles forward,
  right-click backward (same UX as the port's assembly machine). A `pool` field and the blueprint
  gate are implemented but no ported entry is pooled.
* **Auto-switch groups**: `ModuleMachineBase`'s `autoSwitchGroup` handling is not ported; none of
  the two ported entries uses a group.
* **Meteorite sword easter egg**: `meteorite_sword_machined`/`treated` do not exist in the port.
* **GUI rendering**: the original draws the fluid atlas and ghost items; the port fills the six
  gauges with the tank colour and omits the ghost overlays (the progress/power/LED sprites and all
  coordinates are the original ones). The selector icon shows the first item output when the recipe
  has one; a fluid-only recipe such as `chem.hydrogen` shows no icon because the port has no fluid
  icon item. `gui_chemplant.png` was copied from the original resources.
* **Saving**: the original marks the chunk dirty only when an operation produces; the port calls
  `setChanged()` on every actual state change (tank retype, progress reset, power draw, output).
* **Registration**: `HbmPort.java` was not edited. `ChemicalPlantRegistration` is an
  `@Mod.EventBusSubscriber` and calls its own `register(IEventBus)` on `FMLConstructModEvent`;
  the `registered` guard makes a later explicit call from `HbmPort` harmless.

## Registration ids

`hbm:machine_chemical_plant`, `hbm:machine_chemical_plant_part`,
`hbm:machine_chemical_plant` (block entity), `hbm:machine_chemical_plant_part` (part block entity),
`hbm:chemical_plant` (menu), `hbm:chemical_plant` (recipe serializer and type).
Creative tab: Functional Blocks.

## Lang fragments

`merge/chemplant/lang_<code>.json` for all ten port locales. Keys:

* `tile.machine_chemical_plant.name`
* `block.hbm.machine_chemical_plant`
* `container.machineChemicalPlant`
* `container.hbm.machineChemicalPlant`

Original values: en_US `Chemical Plant`; de_DE `Chemiewerk`; ja_JP `化学プラント`;
pt_BR block `Planta Química`, container `Usina Química`; ru_RU `Химическая установка`;
uk_UA `Хімічний завод`; zh_CN `化工厂`. fr_FR, it_IT and pl_PL have no original entry, so they use
the en_US values. Files were written as UTF-8 with Python.

## Tests

`ChemicalPlantGameTests` adds 13 game tests on the existing `oil_layout` / `empty` templates:
block properties/loot, multiblock build/dismantle and port definitions, both recipe values, the
20-tick hydrogen completion and exact 8,000 HE, the 320-tick aggregate run, insufficient
power/input/output stops, NBT round-trip, fluid and power port flow, the 80-entry skip list, and
the 22-slot menu with shift-click routing. All ticks are driven directly on the block entity.

Full run: `gradlew.bat build runGameTestServer --console=plain` with `run/world` deleted.
Result: 406/406 required tests passed, BUILD SUCCESSFUL (393 pre-existing + 13 new). The log
tail is saved in `merge/chemplant/TEST_OUTPUT.txt`.
