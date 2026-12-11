# Industrial Liquefaction Machine / Industrial Solidification Machine — port notes

Slice: `machine_liquefactor` + `machine_solidifier`, their recipe types, menus, screens and data.
Originals: `com/hbm/blocks/machine/MachineLiquefactor.java`, `MachineSolidifier.java`,
`tileentity/machine/oil/TileEntityMachineLiquefactor.java` (217 lines),
`TileEntityMachineSolidifier.java` (241 lines), `inventory/container/ContainerLiquefactor.java`,
`ContainerSolidifier.java`, `inventory/gui/GUILiquefactor.java`, `GUISolidifier.java`,
`inventory/recipes/LiquefactionRecipes.java`, `SolidificationRecipes.java`.

Everything is in `com.hbm.port.machine.oil` (Java) and the hbm data pack (resources). No existing
source, lang JSON, `MaterialGameTests.java` or original 1.7.10 file was modified.

## 1. Blocks and multiblock

| | liquefactor | solidifier |
|---|---|---|
| block id | `hbm:machine_liquefactor` | `hbm:machine_solidifier` |
| part id | `hbm:machine_liquefactor_part` | `hbm:machine_solidifier_part` |
| dimensions | `{3, 0, 1, 1, 1, 1}` | same |
| placement offset | `1` (core one block behind the clicked block) | same |
| footprint | 3 x 4 x 3 = 36 cells, 1 core + 35 invisible parts | same |
| hardness / resistance | 10 / 20 | same |
| texture | `hbm:block_steel_machine` (`block_steel_machine.png`) | same |
| mining | pickaxe tag, correct tool required | same |

Ports are `TilePortShapes.liquefactor(x, y, z)` in `getAllPorts` order, as absolute offsets from
the core: `(0,3,0) UP`, `(0,0,0) DOWN` (the core itself), `(1,1,0) EAST`, `(-1,1,0) WEST`,
`(0,1,1) SOUTH`, `(0,1,-1) NORTH`. All six are symmetric around the core, so rotation through
`getAllPorts(ForgeDirection)` yields the same set for every facing. The five part cells carry an
`IFluidProxy`/`IEnergyProxy` block entity, matching the original `makeExtra` upgrade to
`TileEntityProxyCombo(true, true, true)`; every other shell is a block without a block entity.
Breaking any shell destroys the core (loot + inventory) and the whole footprint; breaking the core
removes the shells.

## 2. Block entities

Both keep the original fields and per-tick order.

| value | original | port |
|---|---|---|
| `maxPower` | 100,000 HE | 100,000 HE |
| `usageBase` | 250 HE/t | 250 HE/t |
| `processTimeBase` | 60 ticks | 60 ticks |
| tank | `new FluidTank(Fluids.NONE, 24_000)` | `HbmFluidTank(HbmFluids.NONE, 24_000)` |
| upgrade formula | `processTime = 60 - (60 / 4) * speed` | identical |
| usage formula | `usage = (250 + 250 * speed) / (powerLevel + 1)` | identical |
| upgrade caps | SPEED 3, POWER 3 (`getValidUpgrades`) | identical |
| liquefactor slots | 4: input, battery, 2 upgrades | 4: input, battery, 2 upgrades |
| solidifier slots | 5: output, battery, 2 upgrades, fluid identifier | same |
| NBT | `tank`, `tank_max`, `tank_type`, `tank_p`, `power`, `progress`, `items`/`slot` | same key names except the 1.20 item list (`Items`/`Slot`/`id`/`Count`) |

Liquefactor tick: apply upgrades → `canProcess()` ? `process()` : `progress = 0`. `canProcess` is
power ≥ usage, an input with a recipe, the tank empty or already the recipe's fluid, and enough
tank room. `process` drains usage, increments progress and, at the process time, sets the tank type,
adds the recipe amount, consumes exactly one input and resets progress.

Solidifier tick: `tank.setType(4, slots)` (fluid identifier in slot 4, voiding the tank when the
type changes) → apply upgrades → `canProcess()` ? `process()` : `progress = 0`. `canProcess` is
power ≥ usage, a solidification recipe for the current tank type, enough fluid, and an output slot
that is empty or holds the same item/damage with room for the product. `process` drains usage,
increments progress and, at the process time, removes the recipe amount and adds the product stack.

`IFluidStandardSender` (liquefactor) / `IFluidStandardReceiver` (solidifier) and `IEnergyReceiver`
are implemented exactly like the originals; `isLoaded()` is the `TileEntityLoadedBase` cleanup
(field plus `onChunkUnloaded`/`setRemoved`). `getPorts()` returns the six port cells.

## 3. Recipes

Types `hbm:liquefactor` and `hbm:solidifier` (`RecipeType` + `RecipeSerializer` in
`LiquefactorRegistration`), JSON in `data/hbm/recipes/liquefactor/` and
`data/hbm/recipes/solidifier/`. Item inputs use normal `Ingredient`s (stack size ignored, one item
consumed), fluid inputs/outputs are resolved by the original internal name (`WATER`, `OIL`, ...).
There are no chance outputs; every entry is deterministic, as in the original.

### Liquefaction — ported (4 of 34)

| recipe | input | output |
|---|---|---|
| `liquefactor/snowball_to_water` | `minecraft:snowball` | 125 mB `WATER` |
| `liquefactor/snow_to_water` | `minecraft:snow` | 500 mB `WATER` |
| `liquefactor/ice_to_water` | `minecraft:ice` | 1000 mB `WATER` |
| `liquefactor/packed_ice_to_water` | `minecraft:packed_ice` | 1000 mB `WATER` |

### Liquefaction — skipped (30), with the missing id

All inputs exist in the port unless noted; every entry is blocked by a fluid that is not ported.

| # | original input | output | missing id |
|---|---|---|---|
| 1 | `COAL.gem()` (`minecraft:coal`) | 250 mB COALOIL | fluid `hbm:coaloil` |
| 2 | `COAL.dust()` (`hbm:powder_coal`) | 250 mB COALOIL | fluid `hbm:coaloil` |
| 3 | `LIGNITE.gem()` (`hbm:lignite`) | 150 mB COALOIL | fluid `hbm:coaloil` |
| 4 | `LIGNITE.dust()` (`hbm:powder_lignite`) | 150 mB COALOIL | fluid `hbm:coaloil` |
| 5 | `KEY_OIL_TAR` (ore dict `oilTar`) | 75 mB BITUMEN | fluid `hbm:bitumen` |
| 6 | `KEY_CRACK_TAR` (ore dict `crackTar`) | 100 mB BITUMEN | fluid `hbm:bitumen` |
| 7 | `KEY_COAL_TAR` (ore dict `coalTar`) | 50 mB BITUMEN | fluid `hbm:bitumen` |
| 8 | `KEY_LOG` (ore dict `logWood`) | 100 mB MUG | fluid `hbm:mug` |
| 9 | `NA.dust()` (ore dict `dusts/sodium`) | 100 mB SODIUM | fluid `hbm:sodium`, item `hbm:powder_sodium` |
| 10 | `PB.ingot()` (ore dict `ingots/lead`) | 100 mB LEAD | fluid `hbm:lead` |
| 11 | `PB.dust()` (ore dict `dusts/lead`) | 100 mB LEAD | fluid `hbm:lead` |
| 12 | `PB.block()` (ore dict `blocks/lead`) | 900 mB LEAD | fluid `hbm:lead` |
| 13 | `minecraft:netherrack` | 250 mB LAVA | fluid `hbm:lava` |
| 14 | `minecraft:cobblestone` | 250 mB LAVA | fluid `hbm:lava` |
| 15 | `minecraft:stone` | 250 mB LAVA | fluid `hbm:lava` |
| 16 | `minecraft:obsidian` | 500 mB LAVA | fluid `hbm:lava` |
| 17 | `minecraft:ender_pearl` | 100 mB ENDERJUICE | fluid `hbm:enderjuice` |
| 18 | `hbm:ore_oil_sand` | 100 mB BITUMEN | fluid `hbm:bitumen` |
| 19 | `minecraft:sugar` | 100 mB ETHANOL | fluid `hbm:ethanol` |
| 20 | `minecraft:melon` | 100 mB ETHANOL | fluid `hbm:ethanol` |
| 21 | `hbm:plant_flower:3` | 100 mB ETHANOL | item `hbm:plant_flower`, fluid `hbm:ethanol` |
| 22 | `hbm:plant_flower:4` | 50 mB ETHANOL | item `hbm:plant_flower`, fluid `hbm:ethanol` |
| 23 | `hbm:biomass` | 125 mB BIOGAS | item `hbm:biomass`, fluid `hbm:biogas` |
| 24 | `hbm:glyphid_gland_empty` | 2000 mB BIOGAS | item `hbm:glyphid_gland_empty`, fluid `hbm:biogas` |
| 25 | `minecraft:fish` (wildcard) | 100 mB FISHOIL | fluid `hbm:fishoil` |
| 26 | `minecraft:double_plant:0` | 100 mB SUNFLOWEROIL | fluid `hbm:sunfloweroil` |
| 27 | `minecraft:wheat_seeds` | 50 mB SEEDSLURRY | fluid `hbm:seedslurry` |
| 28 | `minecraft:tallgrass:1` | 100 mB SEEDSLURRY | fluid `hbm:seedslurry` |
| 29 | `minecraft:tallgrass:2` | 100 mB SEEDSLURRY | fluid `hbm:seedslurry` |
| 30 | `minecraft:vine` | 100 mB SEEDSLURRY | fluid `hbm:seedslurry` |

(The original `ItemFood` fallback to SALIENT is not a table entry and is not ported: no ported
food item can be liquefied because `hbm:salient` does not exist.)

### Solidification — ported (2 of 47 distinct entries, 48 registration calls)

| recipe | input | output |
|---|---|---|
| `solidifier/water_to_ice` | 1000 mB `WATER` | `minecraft:ice` |
| `solidifier/oil_to_oil_tar` | 200 mB `OIL` | `hbm:oil_tar` (original `EnumTarType.CRUDE`, meta 0) |

`hbm:oil_tar` in the port is the single crude subtype; the crack/coal/wood/paraffin metadata
variants do not exist, so `DictFrame.fromOne(oil_tar, CRUDE)` is the only representable tar entry.

### Solidification — skipped (45 distinct), with the missing id

Explicit `registerRecipe` entries (19 skipped):

| # | fluid | amount | output | missing id |
|---|---|---|---|---|
| 1 | LAVA | 1000 | `minecraft:obsidian` | fluid `hbm:lava` |
| 2 | MERCURY | 125 | `hbm:ingot_mercury` | fluid `hbm:mercury`, item `hbm:ingot_mercury` |
| 3 | BIOGAS | 250 | `hbm:biomass_compressed` | fluid `hbm:biogas`, item `hbm:biomass_compressed` |
| 4 | SALIENT | 1280 | `hbm:bio_wafer` | fluid `hbm:salient`, item `hbm:bio_wafer` |
| 5 | ENDERJUICE | 100 | `minecraft:ender_pearl` | fluid `hbm:enderjuice` |
| 6 | WATZ | 1000 | `hbm:ingot_mud` | fluid `hbm:true_watz`/WATZ, item `hbm:ingot_mud` |
| 7 | REDMUD | 450 | `minecraft:iron_ingot` | fluid `hbm:redmud` |
| 8 | SODIUM | 100 | `hbm:powder_sodium` | fluid `hbm:sodium`, item `hbm:powder_sodium` |
| 9 | LEAD | 100 | `hbm:ingot_lead` | fluid `hbm:lead` |
| 10 | SLOP | 250 | `hbm:ore_oil_sand` | fluid `hbm:slop` |
| 11 | CRACKOIL | 200 | `hbm:oil_tar` CRACK | fluid `hbm:crackoil`, tar subtype CRACK |
| 12 | COALOIL | 200 | `hbm:oil_tar` COAL | fluid `hbm:coaloil`, tar subtype COAL |
| 13 | HEAVYOIL | 150 | `hbm:oil_tar` CRUDE | fluid `hbm:heavyoil` |
| 14 | HEAVYOIL_VACUUM | 150 | `hbm:oil_tar` CRUDE | fluid `hbm:heavyoil_vacuum` |
| 15 | BITUMEN | 100 | `hbm:oil_tar` CRUDE | fluid `hbm:bitumen` |
| 16 | COALCREOSOTE | 200 | `hbm:oil_tar` COAL | fluid `hbm:coalcreosote`, tar subtype COAL |
| 17 | WOODOIL | 1000 | `hbm:oil_tar` WOOD | fluid `hbm:woodoil`, tar subtype WOOD |
| 18 | LUBRICANT | 100 | `hbm:oil_tar` PARAFFIN | fluid `hbm:lubricant`, tar subtype PARAFFIN |
| 19 | BALEFIRE | 250 | `hbm:solid_fuel_bf` | fluid `hbm:balefire`, item `hbm:solid_fuel_bf` |

`registerSFAuto` entries (26 skipped; all produce `hbm:solid_fuel`, which does not exist):

| # | fluid | required fluid id | output item |
|---|---|---|---|
| 20 | SMEAR | `hbm:smear` | `hbm:solid_fuel` |
| 21 | HEATINGOIL | `hbm:heatingoil` | `hbm:solid_fuel` |
| 22 | HEATINGOIL_VACUUM | `hbm:heatingoil_vacuum` | `hbm:solid_fuel` |
| 23 | RECLAIMED | `hbm:reclaimed` | `hbm:solid_fuel` |
| 24 | PETROIL | `hbm:petroil` | `hbm:solid_fuel` |
| 25 | NAPHTHA | `hbm:naphtha` | `hbm:solid_fuel` |
| 26 | NAPHTHA_CRACK | `hbm:naphtha_crack` | `hbm:solid_fuel` |
| 27 | DIESEL | present in port | `hbm:solid_fuel` |
| 28 | DIESEL_REFORM | `hbm:diesel_reform` | `hbm:solid_fuel` |
| 29 | DIESEL_CRACK | `hbm:diesel_crack` | `hbm:solid_fuel` |
| 30 | DIESEL_CRACK_REFORM | `hbm:diesel_crack_reform` | `hbm:solid_fuel` |
| 31 | LIGHTOIL | `hbm:lightoil` | `hbm:solid_fuel` |
| 32 | LIGHTOIL_CRACK | `hbm:lightoil_crack` | `hbm:solid_fuel` |
| 33 | LIGHTOIL_VACUUM | `hbm:lightoil_vacuum` | `hbm:solid_fuel` |
| 34 | KEROSENE | `hbm:kerosene` | `hbm:solid_fuel` |
| 35 | KEROSENE_REFORM | `hbm:kerosene_reform` | `hbm:solid_fuel` |
| 36 | SOURGAS | `hbm:sourgas` | `hbm:solid_fuel` |
| 37 | REFORMGAS | `hbm:reformgas` | `hbm:solid_fuel` |
| 38 | SYNGAS | `hbm:syngas` | `hbm:solid_fuel` |
| 39 | PETROLEUM | `hbm:petroleum` | `hbm:solid_fuel` |
| 40 | LPG | `hbm:lpg` | `hbm:solid_fuel` |
| 41 | BIOFUEL | `hbm:biofuel` | `hbm:solid_fuel` |
| 42 | AROMATICS | `hbm:aromatics` | `hbm:solid_fuel` |
| 43 | UNSATURATEDS | `hbm:unsaturateds` | `hbm:solid_fuel` |
| 44 | REFORMATE | `hbm:reformate` | `hbm:solid_fuel` |
| 45 | XYLENE | `hbm:xylene` | `hbm:solid_fuel` |

(The second `registerSFAuto(BALEFIRE, 24_000_000, solid_fuel_bf)` call overrides entry 19 and is
counted once there. `registerSFAuto(GAS)` and `registerSFAuto(BIOGAS)` are commented out in the
original and therefore not skipped entries.)

Totals: 6 ported recipe entries (4 liquefaction, 2 solidification), 75 skipped entries
(30 liquefaction, 45 solidification).

## 4. Menus and screens

`LiquefactorMenu`: machine slots input (35, 54), battery (134, 72), upgrades (98, 36)/(98, 54);
`SolidifierMenu`: output (71, 45), battery (134, 72), upgrades (98, 36)/(98, 54), identifier
(71, 72). Both use the original 176 x 204 player inventory at (8, 122) and (8, 180). Slot validity
comes from the tile entity (`canPlaceItem`), matching `SlotNonRetarded`/`SlotCraftingOutput`.
`ContainerData` (split low/high shorts for HE and mB) syncs power, progress, process time, usage,
tank fill and tank type. Screens use `textures/gui/processing/gui_liquefactor.png` and
`gui_solidifier.png` with the original gauge coordinates: tank (71, 36)/(35, 36) 16 x 52, energy
(134, 18) 16 x 52, progress (42, 17) 42 x 35, charge lamp (138, 4) 9 x 12. Titles are
`container.hbm.machineLiquefactor` / `container.hbm.machineSolidifier`.

## 5. Deviations (all deliberate, no invented values)

1. **Registration is self-wiring.** `HbmPort.java` must not be edited, so
   `LiquefactorRegistration` is a `@Mod.EventBusSubscriber` (MOD bus) whose static initializer calls
   `register(FMLJavaModLoadingContext.get().getModEventBus())`; `register(IEventBus)` is still the
   public entry point and is idempotent. Forge loads the class during mod construction, before the
   registry events (verified by the game tests resolving the blocks).
2. **Battery slot is inert.** The port has no `IBatteryItem` API, so `Library.chargeTEFromItems` is
   omitted and the battery slot accepts nothing (same deviation as the pumpjack/diesel ports).
3. **Ports are passive proxies.** `TilePort`/`setupAllPorts`/`updatePortPIFIFO` are replaced by the
   five proxy part entities that the port's nodespace resolves to the core; the core's DOWN port is
   the core block itself.
4. **GUI sync uses `ContainerData`** instead of `networkPackNT`. The original `RenderLiquefactor` /
   `RenderSolidifier` TESRs are not ported; the core renders a `block_steel_machine` cube like the
   other ported machines.
5. **Not ported machine hooks:** `IUpgradeInfoProvider` info panel, `IInfoProviderEC`/Energy Control,
   `IFluidCopiable` tank copying and the audio loop. The upgrade slots themselves are functional
   (speed/power formulas are applied); only their GUI info panel is absent.
6. **Inventory NBT** uses the 1.20 `ContainerHelper` item list (`Items`/`Slot`/`id`/`Count`) instead
   of the 1.7.10 `items`/`slot` list; `power`, `progress` and the `tank` prefix keys are unchanged.
7. **Part blocks** are separate registered blocks (`*_part`, invisible, no loot table, no item),
   because 1.20 has no dummy metadata; every shell is `RenderShape.INVISIBLE`.
8. **Recipe storage** is the 1.20 recipe manager instead of `SerializableRecipe` JSON
   (`hbmLiquefactor.json`/`hbmSolidifier.json`); the recipe shapes and amounts are the originals.
   Solidifier matching is by fluid identity, so `matches(Container)` is intentionally `false`.
9. **Solidifier output compatibility** compares `ItemStack.getDamageValue()` (1.20 equivalent of
   `getItemDamage()`); no ported output is damageable, so behaviour is identical.
10. The original liquefactor's `isItemValidForSlot` tests a slot 4 that never existed (only 4 slots
    0..3); the port keeps the same four slots and does not invent a fifth.

## 6. Language fragments

`lang_<code>.json` for `en_us`, `de_de`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`,
`uk_ua`, `zh_cn`, with the original values and en_US fallback only where a locale lacks a key
(de_DE lacks `tile.machine_liquefactor.name`; fr_FR has none of them). Keys per locale:
`tile.machine_liquefactor.name`, `tile.machine_solidifier.name`, `container.machineLiquefactor`,
`container.machineSolidifier` (original keys) plus the 1.20 names actually used by the blocks and
screens: `block.hbm.machine_liquefactor`, `block.hbm.machine_solidifier`,
`container.hbm.machineLiquefactor`, `container.hbm.machineSolidifier`.

## 7. Tests

14 game tests in `LiquefactorGameTests` (template `oil_layout`, ticks driven directly):

1. `blocksKeepOriginalPropertiesAndLoot` — hardness 10/resistance 20, pickaxe tag, loot tables,
   description ids.
2. `buildsAndDismantlesMultiblock` — dimensions/offset, 36 cells, the literal six ports, five proxy
   parts, part→core links, shell break removes everything, core break removes everything.
3. `liquefiesSnowIntoExactWater` — snow → 500 mB WATER after exactly 60 ticks, 250 HE/t, one input
   consumed, progress reset.
4. `insufficientPowerStopsLiquefaction` — 249 HE never processes.
5. `missingInputStopsLiquefaction` — empty slot never processes; input slot accepts only recipes.
6. `fullTankStopsLiquefaction` — 24,000 mB tank blocks the process.
7. `solidifiesWaterIntoExactIce` — 1000 mB WATER → one ice after 60 ticks, output stacks.
8. `solidifierStopsWithoutPowerFluidOrSpace` — power, 999 mB, full output, fluid without recipe.
9. `savesAndLoadsOriginalKeys` — `power`/`progress`/`tank*` keys round-trip for both machines.
10. `liquefactorSendsThroughTopPort` — WATER flows out through the top port into a barrel.
11. `solidifierReceivesThroughTopPort` — WATER flows in through the top port from a barrel.
12. `portsAcceptPowerFromCables` — power flows through the top port from a cable/provider.
13. `onlyPortedRecipesExist` — exactly 4 + 2 recipes, skipped inputs/fluids absent, exact amounts.
14. `menusKeepOriginalSlotsAndValues` — slot counts/positions, data recombination, shift-click.

Verification (fresh `run/world`, from `port-1.20.1`):

```
.\gradlew.bat build runGameTestServer --console=plain
...
========= 363 GAME TESTS COMPLETE ======================
All 363 required tests passed :)
====================================================
BUILD SUCCESSFUL in 54s
```

363 = the 349 pre-existing tests + 14 new ones. The tail is saved in `TEST_OUTPUT.txt`.
