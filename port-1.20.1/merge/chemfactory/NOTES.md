# Chemical factory slice (`machine_chemical_factory`, TE 515)

Port of `com.hbm.blocks.machine.MachineChemicalFactory` and
`com.hbm.tileentity.machine.TileEntityMachineChemicalFactory` (block id 515) to 1.20.1 / Forge
47.4.29, package `com.hbm.port.machine.chemfactory`.

## Files

| file | role |
| --- | --- |
| `ChemFactoryBlock.java` | dummyable multiblock core block (`machine_chemical_factory`) |
| `ChemFactoryPartBlock.java` | invisible shell, stores the core offset and the port flag |
| `ChemFactoryPartEntity.java` | port proxy (`IFluidProxy` / `IEnergyProxy`) |
| `ChemFactoryEntity.java` | block entity: 32 slots, 26 tanks, 4 modules, power, NBT, menu data |
| `ChemFactoryLayout.java` | original dimensions, 75 cells, the 30 port definitions |
| `ChemFactoryMenu.java` | 32 machine slots + 36 player slots at the original coordinates |
| `ChemFactoryScreen.java` | 248 x 216 `gui_chemical_factory.png` |
| `ChemFactoryItem.java` | block item with the original `tile.machine_chemical_factory.desc` lines |
| `ChemFactoryRegistration.java` | registry entries + `register(IEventBus)` |
| `ChemFactoryHook.java` | self-wiring `@EventBusSubscriber` (HbmPort is not edited) |
| `ChemFactoryClient.java` | screen binding |
| `ChemFactoryGameTests.java` | 14 game tests |
| `build_chemfactory_lang.py` | generates the ten lang fragments from the original `.lang` files |

Assets: `assets/hbm/blockstates/machine_chemical_factory[_part].json`,
`assets/hbm/models/block|item/machine_chemical_factory.json`,
`assets/hbm/textures/gui/processing/gui_chemical_factory.png` (copied from the original),
`data/hbm/loot_tables/blocks/machine_chemical_factory.json`.

## Original values

* `machine_chemical_factory`: `Material.iron`, hardness 5, resistance 30, texture `block_steel`,
  `getDimensions() = {2, 0, 2, 2, 2, 2}`, `getOffset() = 2` -> 5 x 3 x 5 = **75 cells**, the core at
  the centre of the bottom layer.
* `getAllPorts()`: **30 port connections on 26 cells** - the whole core-level ring (16 cells, the
  four corners twice) plus the two roof edges at `y + 2` (10 cells). The 26 cells carry a proxy;
  the other 48 shells are plain dummy cells.
* Slots (`super(32)`): 0 battery, 1-3 upgrades (speed, power, overdrive), and per module
  `i = 0..3`: `4 + 7i` blueprint, `5 + 7i .. 7 + 7i` item inputs, `8 + 7i .. 10 + 7i` item outputs.
* Tanks: 12 recipe input tanks x 24,000 mB, 12 recipe output tanks x 24,000 mB, `water` x 4,000 mB
  (typed `WATER`), `lps` x 4,000 mB (typed `SPENTSTEAM`).
* Power: `maxPower = max(power, sum(recipe.power * 100), 1_000_000)`; the original
  `if(maxPower <= 0) maxPower = 10_000_000` guard is kept.
* Four `ModuleMachineChemplant` instances driven with `update(speed * 2, pow * 2, canCool(), blueprint)`:
  an operation takes `duration / (2 * speed)` ticks and draws `recipe.power * 2 * pow` HE per tick,
  i.e. **half the chemical plant's time at twice its per-tick power**. Note that this is the exact
  original double arithmetic: `progress += 0.1` ten times sums to `0.9999999999999999`, so a 20-tick
  recipe completes on the eleventh tick, and a 320-tick recipe on the 161st. The port keeps that
  behaviour instead of rounding progress.
* Coolant: every tick a module actually processes, `water -= 100` and `lps += 100`. `canCool()` is
  `water >= 100 && lps <= 4000 - 100`.
* Upgrades, original formulas: `speed = 1 + min(speed,3)/3 + min(overdrive,3)`,
  `pow = 1 - min(power,3)*0.25 + min(speed,3) + min(overdrive,3)*10/3`.
* Internal fluid sharing: every input tank is refilled from a same-fluid, same-pressure output tank
  by up to 50 mB per tick (all 144 combinations).
* NBT keys: `i0..i11`, `o0..o11` (`<prefix>`, `_max`, `_type`, `_p`), `w`, `s`, `power`, `maxPower`,
  `progress0..progress3`, `recipe0..recipe3`, `restrictedMode`.
* Menu: `container.machineChemicalFactory`; GUI 248 x 216.

## Recipes

The chemical factory has **no recipe set of its own** in the original either: its modules are
`ModuleMachineChemplant` and `getRecipeSet()` returns `ChemicalPlantRecipes.INSTANCE`. The port
therefore reuses the existing `hbm:chemical_plant` recipe type and the twelve recipes ported with
the chemical plant slice - nothing is duplicated and no new recipe type was added.

All twelve recipes visible to the factory (original values, shared with the chemical plant):

| recipe | duration | HE/t | item in | fluid in | item out | fluid out |
| --- | --- | --- | --- | --- | --- | --- |
| `chem.hydrogen` | 20 | 400 | 1 coal gem | 8,000 WATER | - | 500 HYDROGEN |
| `chem.co2` | 60 | 100 | - | 1,000 GAS | - | 1,000 CARBONDIOXIDE |
| `chem.perfluoromethyl` | 20 | 100 | 1 fluorite dust | 1,000 PETROLEUM + 500 UNSATURATEDS | - | 1,000 PERFLUOROMETHYL |
| `chem.aggregate` | 320 | 500 | 16 cobblestone | - | 8 gravel + 8 sand | - |
| `chem.asphalt` | 100 | 100 | 2 gravel + 6 sand | 1,000 BITUMEN | 16 asphalt | - |
| `chem.peroxide` | 50 | 100 | - | 1,000 WATER | - | 1,000 PEROXIDE |
| `chem.coltancleaning` | 60 | 100 | 2 coltan dust + 1 coal dust | 250 PEROXIDE + 500 HYDROGEN | 1 coltan powder + 1 niobium powder + 1 dust | 500 WATER |
| `chem.coltanpain` | 120 | 100 | 1 coltan powder + 1 fluorite dust | 1,000 GAS + 500 OXYGEN | - | 1,000 PAIN |
| `chem.coltancrystal` | 80 | 100 | - | 1,000 PAIN + 500 PEROXIDE | 1 tantalium gem + 3 dust | 250 WATER |
| `chem.yellowcake` | 250 | 500 | 2 uranium billet + 2 sulfur dust | 500 PEROXIDE | 1 yellowcake powder | - |
| `chem.uf6` | 100 | 500 | 1 yellowcake powder + 4 fluorite dust | 1,000 WATER | 2 sulfur | 1,200 UF6 |
| `chem.puf6` | 200 | 500 | 1 plutonium dust + 3 fluorite dust | 1,000 WATER | - | 900 PUF6 |

Skipped by the shared slice (70 recipes, ingredients or fluids do not exist in the port):
`chem.hydrogencoke, chem.oxygen, chem.xenon, chem.xenonoxy, chem.helium3, chem.cccentrifuge,
chem.ticl4, chem.ethanol, chem.biogas, chem.biofuel, chem.reoil, chem.gasoline, chem.coallube,
chem.heavylube, chem.tarsand, chem.tel, chem.deicer, chem.cobble, chem.stone, chem.obsidian,
chem.concrete, chem.concreteasbestos, chem.ducrete, chem.liquidconk, chem.batterylead,
chem.batterylithium, chem.batterysodium, chem.batteryschrabidium, chem.batteryquantum, chem.desh,
chem.deshcracked, chem.polymer, chem.bakelite, chem.rubber, chem.hardplastic, chem.pvc, chem.kevlar,
chem.lightconstruction, chem.carboncarbon, chem.meth, chem.epearl, chem.meatprocessing,
chem.rustysteel, chem.biosolidfuel, chem.biooilsolidfuel, chem.oilelectrodes, chem.lubeelectrodes,
chem.sulfuricacid, chem.nitricacid, chem.birkeland, chem.schrabidic, chem.schrabidate, chem.cordite,
chem.rocketfuel, chem.dynamite, chem.tnt, chem.tatb, chem.c4, chem.napalm, chem.laminate,
chem.polarized, chem.sas3, chem.balefire, chem.dhc, chem.agar, chem.anthraxrecycling,
chem.growinertanthrax, chem.growmutatedanthrax, chem.mutateanthrax, chem.osmiridiumdeath`.

The original `ass.chemfac` assembly-machine recipe is not ported, so the block is creative-only -
the same choice the chemical plant slice made (no `ass.chemplant` either).

## Deviations

1. **No new recipe type.** The original factory shares `ChemicalPlantRecipes` with the chemical
   plant, so the port uses `hbm:chemical_plant` and its `ChemicalPlantRecipe` serializer.
2. **Port grouping.** The original had a separate coolant `TilePort` on four diagonal ring cells
   exposing only water/spent steam, a power port group and recipe-fluid port groups on radius 2 and
   3 cells. The port folds all of these into the 26 block cells that can carry a proxy, so water and
   spent steam are reachable on every port cell instead of only on the coolant line. The four
   radius-3 fluid ports and the radius-2/3 power ports were outside the block footprint and cannot
   carry a block in 1.20; they are represented by the ring and roof port cells. This is the same
   simplification as the chemical plant port (`merge/chemplant`).
3. **Battery slot.** The original `Library.chargeTEFromItems(slots, 0, ...)` needs the
   `IBatteryItem` API, which this slice does not have; slot 0 accepts items but is inert.
4. **Sync.** `networkPackNT(100)` is replaced by a 69-entry `ContainerData`: power/maxPower in
   15-bit halves, 24 recipe tank fills + 24 type ids, water/spent-steam fill + type, per-module
   permille progress, recipe index and didProcess, and the restricted flag.
5. **Not ported (costly or absent):** the TESR (`RenderChemicalFactory`), the client flywheel
   animation, the `NTMSounds.CHEMPLANT_LOOP` audio loop, the upgrade-info provider, the
   redstone-over-radio value provider and the `ILookOverlay` port hints.
6. **Item IO at ports.** Port parts forward power and fluid; item access goes through the core
   (`WorldlyContainer` with the original 24 accessible slots), because a 1.20 hopper looks for a
   `Container` block entity and the port part is a proxy, exactly like the chemical plant slice.
7. **Recipe selection.** The original opened the global recipe selector and sent
   `{"index", "selection"}` over `IControlReceiver`; the port cycles per-module recipes with
   container button ids 0-3 (next) and 4-7 (previous) and stores the recipe id, like the chemical
   plant screen.
8. **GUI.** The original fluid atlas and the ghost items in empty input slots are not drawn; the
   gauges are filled with the fluid colour and the four recipe boxes can be clicked. All slot,
   gauge, bar and LED coordinates are the original ones.
9. **Dead guard kept.** `if(maxPower <= 0) maxPower = 10_000_000` is kept even though the previous
   tick recomputes `maxPower >= 1_000_000`.

## Lang

Fragments for all ten port locales are in `merge/chemfactory/lang_<code>.json` (generated by
`build_chemfactory_lang.py`, UTF-8). Keys: `block.hbm.machine_chemical_factory`,
`tile.machine_chemical_factory.name`, `block.hbm.machine_chemical_factory.desc`,
`tile.machine_chemical_factory.desc`, `container.machineChemicalFactory`,
`container.hbm.machineChemicalFactory`.

Original values per locale: en_US, de_DE, ja_JP, pt_BR, ru_RU, uk_UA, zh_CN have their own name;
fr_FR, it_IT and pl_PL have no chemical factory key and fall back to en_US. de_DE and ja_JP have no
description and fall back to the en_US description. `$` line breaks are stored as `\n`. The port's
`assets/hbm/lang/*.json` are not edited; they are merged from these fragments.

## Pickaxe entries

`data/hbm/tags/blocks/chemfactory_mineable.json` lists `hbm:machine_chemical_factory` and
`hbm:machine_chemical_factory_part`. Because `#hbm:chemfactory_mineable` also has to be reachable
from the vanilla tag, the reference was appended to
`data/minecraft/tags/blocks/mineable/pickaxe.json` (that file already aggregates every slice's
`#hbm:*_mineable` tag; it is the only shared file this slice touches).

## Tests

`ChemFactoryGameTests` (14 tests, `@GameTestHolder(HbmPort.MOD_ID)`, `@PrefixGameTestTemplate(false)`,
templates `empty` and `oil_layout`):

1. `blocksKeepOriginalPropertiesAndLoot` - hardness/resistance/pickaxe/loot/description/item/BE
   binding.
2. `registersOriginalIdsAndSharedRecipeType` - block, part, item, BE and menu ids; the shared
   `hbm:chemical_plant` type; 12 reachable recipes; no blueprint pools.
3. `buildsAndDismantlesMultiblock` - dimensions, offset, 75 cells, 30 ports on 26 cells, flags,
   core resolution, dismantle by shell and by core.
4. `recipesKeepTheirOriginalValues` - hydrogen and aggregate values plus ten more shared recipes.
5. `hydrogenRunsTwiceAsFastAtTwiceThePower` - 9 ticks = 90%, the tenth 0.1 step stays below 1,
   the eleventh completes at 8,800 HE with 1,100 mB coolant turned into spent steam.
6. `modulesProcessIndependently` - hydrogen in module 0 and aggregate in module 3 in parallel (160
   ticks below 1, the 161st completes).
7. `insufficientPowerStopsProcessing` - 799 HE idle, 800 HE starts, 0 HE resets progress.
8. `missingInputStopsProcessing` - 7,999 mB water and a missing coal item.
9. `coolantIsRequiredAndProduced` - 99 mB idle, 100 mB one tick, empty water stops, nearly full
   steam stops.
10. `fullOutputStopsProcessing` - full hydrogen tank and full gravel slot.
11. `upgradesUseTheOriginalFormulas` - speed 3 finishes in 5 ticks for 16,000 HE; power 3 costs
    2,200 HE over 11 ticks.
12. `nbtKeepsOriginalKeys` - `i/o/w/s`, `power/maxPower`, `progress0..3`, `recipe0..3`,
    `restrictedMode`, save + reload.
13. `menuKeepsOriginalSlotsAndValues` - 68 slots at the original coordinates, take-only outputs,
    data accessors, shift-clicking.
14. `portsConnectThroughBothNodespaces` - spent steam drains into a barrel and power into the
    receiver through the port proxies.

## Verification

Command (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 1267 required tests passed :)` and `BUILD SUCCESSFUL in 14m 7s` (1253 existing tests
plus the 14 chemical factory tests). The tail of the log is saved as `TEST_OUTPUT.txt` next to this
file.
