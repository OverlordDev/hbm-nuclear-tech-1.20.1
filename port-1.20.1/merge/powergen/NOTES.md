# Power generation slice: combustion engine + turbofan (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.machine.powergen`.
Source classes: `com.hbm.blocks.machine.MachineCombustionEngine`,
`com.hbm.tileentity.machine.TileEntityMachineCombustionEngine`,
`com.hbm.blocks.machine.MachineTurbofan`,
`com.hbm.tileentity.machine.TileEntityMachineTurbofan`,
`com.hbm.items.machine.ItemPistons`, plus the `FT_Combustible` entries of
`com.hbm.inventory.fluid.Fluids`.

## Files

New (all under `port-1.20.1/src/main/java/com/hbm/port/machine/powergen`):

- `CombustionEngineBlock.java` - multiblock core, facing, placement, GUI, dismantle.
- `CombustionEngineEntity.java` - fuel/piston/throttle logic, power buffer, pollution, NBT.
- `CombustionEnginePartBlock.java` / `CombustionEnginePartEntity.java` - 23-cell shell and the
  four port proxies.
- `CombustionEngineLayout.java` - dimensions, volume, ports, placement check.
- `CombustionEngineMenu.java` / `CombustionEngineScreen.java` - original slots and GUI.
- `TurbofanBlock.java` - multiblock core, facing, placement, GUI, dismantle.
- `TurbofanEntity.java` - fuel/afterburner/redstone logic, exhaust, gore tank, NBT.
- `TurbofanPartBlock.java` / `TurbofanPartEntity.java` - 62-cell shell and the four port proxies.
- `TurbofanLayout.java` - dimensions, volume, ports, placement check.
- `TurbofanMenu.java` / `TurbofanScreen.java` - original slots and GUI.
- `ItemPistonSet.java` - the four `piston_set` metadata values as four items.
- `PowerGenRegistration.java` - blocks, items, block entity types, menus, creative entries.
- `PowerGenAutoRegistration.java` - mod-bus subscriber that calls `register` from
  `FMLConstructModEvent` (`HbmPort` is not edited).
- `PowerGenClientSetup.java` - `MenuScreens` registration for both menus.
- `PowerGenGameTests.java` - 18 game tests.

New assets (script `port-1.20.1/build_powergen_assets.py` generates them):

- `assets/hbm/blockstates/machine_combustion_engine.json`, `machine_turbofan.json` and the two
  `*_part.json` air states; `models/block` + `models/item` for both machines; item models for the
  four piston sets and three afterburner upgrades.
- `textures/item/piston_set_{steel,dura,desh,starmetal}.png` and
  `textures/item/upgrade_afterburn_{1,2,3}.png` copied from the 1.7.10 assets.
- `textures/gui/generators/gui_combustion.png`, `gui_turbofan.png` and
  `textures/gui/gauges/small_round.png` copied from the 1.7.10 assets.
- `data/hbm/loot_tables/blocks/machine_combustion_engine.json`, `machine_turbofan.json`.
- `data/hbm/tags/blocks/powergen_mineable.json` (slice-local pickaxe list) and one reference line
  `#hbm:powergen_mineable` appended to `data/minecraft/tags/blocks/mineable/pickaxe.json`, exactly
  the way the fusion slices reference `#hbm:fusion_mineable`. **Merge note:** the single reference
  line is the only edit to a shared tag; the block ids themselves stay in the slice-local file.
- `data/hbm/structures/powergen_layout.nbt` - 17 x 10 x 17 all-air template (core at 8, 2, 8).
- `merge/powergen/lang_<code>.json` for all ten locales (11 keys each, original values).

Edited port files (small, wiring only):

- `api/fluid/HbmFluids.java` - appended `BLOOD` (id 50, colour 0xB22424, LIQUID + VISCOUS) for the
  turbofan gore tank, after the existing smoke buffers so every earlier id stays stable.
- `machine/assembly/MachineUpgradeItem.java` - added the `AFTERBURN` enum constant (the original
  `UpgradeType` value used by `upgrade_afterburn_1..3`).

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any existing lang JSON, any original source.

## Exact values transferred

### Combustion engine (`TileEntityMachineCombustionEngine`)

- `maxPower = 2,500,000`; tank `DIESEL`, 24,000 mB.
- `super(5, 50)`: 5 slots, 50 mB per smoke tank.
- Slots: 0 fluid container in, 1 emptied container out, 2 piston set, 3 battery, 4 fluid identifier.
- Burn per tick: `fill = tankFill * 10 + tenth`,
  `toBurn = min(fill, setting * 2)` tenths of a mB,
  `power += toBurn * combustionEnergy / 10,000 * efficiency`.
  In whole units: `setting * 0.2 mB/t` and `setting * 0.2 * energy / 1,000 * efficiency` HE/t,
  which is exactly the GUI tooltip formula. The core is left in the tank as `tenth`.
- Throttle 0..30, no air intake, no RPM, no heat, no warm-up or cool-down. The original machine has
  no such fields or inputs; this slice does not invent them (see "Task-spec discrepancies").
- Piston efficiency table (`EnumPistonType.eff`, indexed LOW, MEDIUM, HIGH, AERO, GAS):

  | piston | LOW | MEDIUM | HIGH | AERO | GAS |
  |---|---|---|---|---|---|
  | STEEL | 1.00 | 0.75 | 0.25 | 0.00 | 0.00 |
  | DURA | 0.50 | 1.00 | 0.90 | 0.50 | 0.00 |
  | DESH | 0.00 | 0.50 | 1.00 | 0.75 | 0.00 |
  | STARMETAL | 0.50 | 0.75 | 1.00 | 0.90 | 0.50 |

- Any fluid with `FT_Combustible` is accepted; the yield per mB is `energy / 1,000 * efficiency`.
  Reference values at full throttle (30):
  DIESEL (HIGH, 500,000) with DESH = 3,000 HE/t and 6 mB/t;
  HEAVYOIL (LOW, 25,000) with STEEL = 150 HE/t;
  KEROSENE (AERO, 1,250,000) with DESH = 5,625 HE/t.
- Pollution: every fifth world tick while burning, `pollute(type, BURN, toBurn * 0.5F)` through
  `TileEntityMachinePolluting`; with the `P_FUEL` maps of DIESEL that is 3 mB of SOOT per gate.
- NBT: `setting`, `power`, `isOn`, `tank`/`tank_max`/`tank_type`/`tank_p`, `tenth`, items, plus
  the inherited `smoke0`/`smoke1`/`smoke2`.
- GUI: 176 x 203 `gui_combustion.png`; slots (17,17) (17,53) (88,71) (143,71) (35,71); power bar
  (143,16) 16 x 53, tank gauge (35,17) 16 x 52, ignition button (79,13) 35 x 15, throttle slider
  (79,38) 4 x 8 over 32 px, piston indicator (80,51) 25 x 12. No title is drawn (the original GUI
  does not draw one); only `container.inventory`.
- Container title: `container.hbm.combustionEngine` (see lang note).

### Turbofan (`TileEntityMachineTurbofan`)

- `maxPower = 1,000,000`; `tank` KEROSENE 24,000 mB; `blood` BLOOD 24,000 mB.
- `super(5, 150)`: 5 slots, 150 mB per smoke tank.
- Slots: 0 fluid container in, 1 emptied container out, 2 afterburner upgrade, 3 battery,
  4 fluid identifier.
- Only `FT_Combustible` grade AERO produces power: `burnValue = energy / 1,000`.
- `amount = 1 + afterburner` mB/t; `output = burnValue * amountToBurn *
  (1 + min(afterburner / 3, 4))`; `power += output` capped at 1,000,000.
- KEROSENE (AERO, 1,250,000): 1,250 HE/mB. Afterburner 0: 1 mB/t, 1,250 HE/t.
  Afterburner 1: 2 mB/t x 1.333 = 3,333 HE/t. Afterburner 2: 3 mB/t x 1.667 = 6,250 HE/t.
  Afterburner 3: 4 mB/t x 2 = 10,000 HE/t. The multiplier caps at 5x at level 12.
- A non-AERO combustible (and even a non-combustible fluid) is still consumed 1 mB/t with no power,
  exactly like the original; a redstone signal at any of the four `getConPos()` cells stops the
  burn completely (no fuel, no pollution).
- Pollution: every 20th world tick, `pollute(type, BURN, amountToBurn * 5)`; KEROSENE with the
  afterburner at 3 gives 3 mB of SOOT per gate.
- Exhaust: afterburner fire (5 damage, 5 s fire) and push in the 16-block exhaust corridor, push in
  the 5-block intake corridor, 1,000 damage + cobweb in the 3.5..3.75 blade plane. A dying living
  entity adds 50 mB to `blood` and sets `showBlood`.
- NBT: `powerTime`, `fuel`/`fuel_max`/`fuel_type`/`fuel_p`, `blood`/`blood_max`/`blood_type`/
  `blood_p`, `showBlood`, items, plus `smoke0..2`.
- GUI: 176 x 203 `gui_turbofan.png`; slots (17,17) (17,53) (98,71) (143,71) (44,71); power bar
  (143,16) 16 x 53, tank gauge (35,17) 34 x 52, afterburner indicator (98,44) 16 x 16 with the
  original `(level - 1) * 16` frame, round gore gauge (97,16) 18 x 18 from the 13-frame
  `small_round.png` strip. Title centred at x 43, y 6; `container.inventory` at y 109.

### Ports and multiblocks

- Combustion engine: dimensions `{1, 0, 1, 0, 3, 2}`, offset 0, volume 24 (2 high, 2 deep, 6 wide).
  Ports (core-relative): `+lateral`, `-lateral`, `-facing +lateral`, `-facing -lateral`, with the
  sides `facing`, `facing`, `-facing`, `-facing` - exactly the rotated `getAllPorts` table.
- Turbofan: dimensions `{2, 0, 1, 1, 3, 3}`, offset 1, volume 63 (3 high, 3 deep, 7 wide).
  Ports (core-relative): `+facing`, `+facing -lateral`, `-facing`, `-facing -lateral`, with the
  sides `facing`/`facing`/`-facing`/`-facing`.
- Both machines give a block entity only to the four original `makeExtra` port cells; those
  proxies resolve to the core through `IFluidProxy`/`IEnergyProxy`.
- Combustion engine `canConnect`: every side except `DOWN` (original `dir != DOWN` for both the
  energy and the fluid connector). Turbofan: default, every side.

## Task-spec discrepancies (no invention)

The task text mentions "air requirement", "RPM/heat" and "warm-up/cool-down" for the combustion
engine and "thrust/power" for the turbofan. The 1.7.10 sources contain none of these for the
combustion engine:

- `TileEntityMachineCombustionEngine` has exactly `isOn`, `power`, `playersUsing`, `setting`,
  `wasOn`, `doorAngle`, `prevDoorAngle`, `tank`, `tenth`. There is no air tank, no heat field, no
  RPM field, no warm-up counter and no cooldown.
- Its only inputs are the fuel in `tank`, the piston set's grade efficiency and the 0..30 throttle.
  The only "air" in the class is the `isOn` ignition switch.
- The turbofan has `output`/`consumption` (HE/t and mB/t), `afterburner` and the entity push/damage
  "thrust" effect; there is no heat or RPM either.

The port therefore transfers the original mechanics only and does not add an air tank, heat, RPM or
warm-up. `PowerGenGameTests.combustionEngineNeedsFuelPistonAndThrottle` asserts the real contract
(one fuel tank, three smoke tanks, linear power in the throttle, no other input).

## Recipes

Both machines are assembly-machine recipes in the original (`AssemblyMachineRecipes`):

- `ass.combustiongen`, 300 ticks / 100 HE/t: steel plate 16, copper ingot 12, dense gold wire 8,
  `canister_empty` 4, basic circuit 1. Hard-mode variant adds 2 heavy frames, 16 dense gold wire,
  4 canisters and 1 circuit.
- `ass.turbofan`, 300 ticks / 100 HE/t: titanium shell 8, durable pipe 4, any plastic ingot 12,
  tungsten turbine 1, dense gold wire 12, basic circuit 3. Hard-mode variant adds 3 heavy frames,
  16 plastic, 3 turbines, 16 dense wire and 3 circuits.

Status in the port:

- Every normal-variant combustion engine ingredient exists (`forge:plates/steel`,
  `forge:ingots/copper`, `forge:wires/dense/gold`, `hbm:canister_empty`, `hbm:circuit_basic`), but
  the port's assembly data tests pin the total recipe count at 16
  (`AssemblyDataGameTests`/`AssemblyGameTests`), so adding a 17th JSON would break the existing
  suite. The engine is therefore creative-only in this slice; the recipe can be added at merge time
  together with a count update.
- The turbofan recipe is not portable yet: the port has no durable-steel pipe and no "any plastic"
  ingot tag, and no `forge:pipes/*` tags at all. It stays creative-only.
- The ready-to-add engine JSON (merge time only):

```json
{
  "type": "hbm:assembly_factory",
  "inputs": [
    {"ingredient": {"tag": "forge:plates/steel"}, "count": 16},
    {"ingredient": {"tag": "forge:ingots/copper"}, "count": 12},
    {"ingredient": {"tag": "forge:wires/dense/gold"}, "count": 8},
    {"ingredient": {"item": "hbm:canister_empty"}, "count": 4},
    {"ingredient": {"item": "hbm:circuit_basic"}, "count": 1}
  ],
  "output": {"item": "hbm:machine_combustion_engine"},
  "duration": 300,
  "power": 100
}
```

## Language fragments

`merge/powergen/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua, zh_cn`, generated with Python UTF-8 from the original `assets/hbm/lang/*.lang`. The canonical
location is the worktree-root `merge/powergen/` named by the task; an identical copy sits in
`port-1.20.1/merge/powergen/` next to this file. Keys:

- `block.hbm.machine_combustion_engine` <- `tile.machine_combustion_engine.name`
- `block.hbm.machine_turbofan` <- `tile.machine_turbofan.name`
- `container.hbm.combustionEngine` <- `tile.machine_combustion_engine.name` (the original GUI draws
  no title and has no `container.*` key for this machine, so the port uses the block name)
- `container.hbm.machineTurbofan` <- `container.machineTurbofan`
- `item.hbm.piston_set_{steel,dura,desh,starmetal}` <- `item.piston_set_*.name`
- `item.hbm.upgrade_afterburn_{1,2,3}` <- `item.upgrade_afterburn_*.name`

en_US is used only when a locale misses a key (the script falls back per key). No existing lang JSON
is edited; the merge step has to append these fragments.

## Deviations summary

- Battery slots 3 (both machines) are inert: the port has no `IBatteryItem` API, so the original
  `Library.chargeItemsFromTE` call is omitted, like the already-ported diesel/flare.
- The audio loops (`igeneratorOperate`, `TURBOFAN_LOOP`), the combustion engine door animation, the
  TESRs (`RenderCombustionEngine`, `RenderTurbofan`), the gas-fire/giblet particles and the
  `UDF`/`BUD`/`flame_pony` easter egg (item not ported) are omitted.
- OpenComputers, redstone-over-radio, EnergyControl info and the copier hooks are not ported
  (consistent with the other machine slices).
- The turbofan legacy `getBlockMetadata() < 12` multiblock migration is omitted (no legacy worlds).
- The turbofan blade damage uses `damageSources().genericKill()` with the original 1,000 damage
  because `ModDamageSource.turbofan` ("blender", absolute + armor bypass) has no 1.20.1 damage type
  in the port; the absolute/armor-bypassing behaviour is preserved by `genericKill`.
- The client-side duplicate exhaust motion of the original (a 1.7.10 workaround for unsynced motion)
  is not repeated; 1.20.1 syncs `setDeltaMovement` from the server.
- `canPlaceItem` is left at the 1.20.1 default so the GUI can be filled by hand. The original
  `isItemValidForSlot` returned false for automation; the port expresses that by not implementing
  `WorldlyContainer`/`IItemHandler` at all, so there is no automation path.
- The original `tank.setType(4, slots)` and the smoke-buffer conversion are ported unchanged; the
  vent sound is the port's `FIRE_EXTINGUISH` stand-in inherited from `TileEntityMachinePolluting`.

## Tests

`PowerGenGameTests`, 18 tests, template `powergen_layout` (17 x 10 x 17, core at 8/2/8) or `empty`:

1. `registrationsAndBlockValues` - hardness 5 / resistance 10 / pickaxe tag / loot / BlockItem for
   both machines and shells, dimensions, offsets, volumes, menus, block entity types, piston and
   upgrade items.
2. `pistonSetsCarryOriginalEfficiencyTable` - the 4 x 5 table.
3. `combustionEngineBuildsAndDismantlesMultiblock` - 24 cells, 4 port proxies, exact ports,
   dismantle from a shell and from the core.
4. `combustionEngineBurnsDieselAtOriginalRate` - DIESEL + DESH: 6 mB and 3,000 HE per tick at
   throttle 30, the `tenth` accumulator at throttle 1 (1 mB per 5 ticks, 100 HE/t).
5. `combustionEnginePistonGradesMatchOriginal` - STEEL/DURA/DESH over LOW/HIGH/AERO, including
   efficiency 0 refusing to burn.
6. `combustionEngineNeedsFuelPistonAndThrottle` - no piston, throttle 0, switched off, WATER, empty
   tank, refuel, tank layout, linear power.
7. `combustionEnginePollutionMatchesOriginal` - 3 mB SOOT on a real `% 5` gate, 3,000 HE, no other
   smoke types.
8. `combustionEngineSavesAndLoadsOriginalKeys` - NBT keys and round trip.
9. `turbofanBuildsAndDismantlesMultiblock` - 63 cells, 4 port proxies, exact ports, dismantle.
10. `turbofanBurnsKeroseneAtOriginalRate` - 1,250 HE/mB, 10 ticks, afterburner 3 (4 mB, 10,000
    HE/t) and the multiplier formula.
11. `turbofanPollutionMatchesOriginal` - 3 mB SOOT on a real `% 20` gate.
12. `turbofanRequiresAeroFuelAndRedstone` - HIGH and WATER are consumed without power, redstone at a
    port cell stops the burn, removing it restores the burn.
13. `turbofanUpgradeSlotDrivesAfterburner` - tiers 1..3, non-upgrade item ignored, cap 3.
14. `turbofanSavesAndLoadsOriginalKeys` - NBT keys and round trip.
15. `combustionEngineMenuKeepsOriginalSlotsAndThrottle` - 41 slots, original coordinates, title,
    ignition and throttle buttons, shift-click routing.
16. `turbofanMenuKeepsOriginalSlots` - 41 slots, original coordinates, title, shift-click routing.
17. `powerFlowsThroughPortIntoPowerNet` - 500 HE through a cable at an engine port.
18. `keroseneFlowsThroughPortIntoReceiverTank` - 800 mB through a duct at a turbofan port.

## Final verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 996 required tests passed :)` and `BUILD SUCCESSFUL in 3m 28s`.
That is the 978 pre-existing tests plus the 18 tests of this slice. The tail is in
`TEST_OUTPUT.txt`.
