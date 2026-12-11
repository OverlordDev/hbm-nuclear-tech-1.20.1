# Heater Oven / Ash Pit port notes

## Added

Java (`port-1.20.1/src/main/java/com/hbm/port/...`)

- `machine/firebox/HeaterOvenEntity.java` – `TileEntityHeaterOven` values and heat pull.
- `machine/firebox/HeaterOvenMenu.java` – same slots as `ContainerFirebox`, own menu type.
- `machine/firebox/HeaterOvenScreen.java` – `gui_heating_oven.png`, white title.
- `machine/ashpit/AshType.java` – the five ported `EnumAshType` values (FULLERENE absent).
- `machine/ashpit/AshpitEntity.java` – `TileEntityAshpit` counters, thresholds, outputs, save/load.
- `machine/ashpit/AshpitMenu.java` – five take-only slots + player inventory.
- `machine/ashpit/AshpitScreen.java` – `gui_ashpit.png`.
- `machine/oven/OvenMachineBlock.java` – shared 3x3x1 shell (placement, GUI, dismantle).
- `machine/oven/HeaterOvenBlock.java` – core with `FACING` + `LIT`.
- `machine/oven/AshpitBlock.java` – core with `FACING`.
- `machine/oven/OvenPartBlock.java` – invisible dummy used by both machines.
- `machine/oven/OvenMultiblock.java` – creates/removes the eight parts, reusing `FireboxLayout`.
- `machine/oven/OvenBlockItem.java` – original offset-1 placement logic.
- `machine/oven/OvenClient.java` – client screen registration.
- `machine/oven/OvenRegistration.java` – combined registration for both machines, the shared part and `ash_fly`/`ash_soot`.
- `machine/oven/OvenGameTests.java` – 9 game tests.

Resources (`port-1.20.1/src/main/resources/...`)

- `assets/hbm/blockstates/heater_oven.json`, `machine_ashpit.json`.
- `assets/hbm/models/block/heater_oven_off.json`, `heater_oven_on.json`, `machine_ashpit.json`.
- `assets/hbm/models/item/heater_oven.json`, `machine_ashpit.json`, `ash_fly.json`, `ash_soot.json`.
- `assets/hbm/models/machines/heating_oven_off.obj`, `heating_oven_on.obj`, `ashpit.obj`, plus `heating_oven.mtl`, `ashpit.mtl`.
- Textures copied from the original: `textures/models/machines/heating_oven.png`, `ashpit.png`, `textures/gui/machine/gui_heating_oven.png`, `gui_ashpit.png`, `textures/item/ash_fly.png` (`powder_ash.fly.png`), `textures/item/ash_soot.png` (`powder_ash.soot.png`).
- Loot tables `data/hbm/loot_tables/blocks/heater_oven.json`, `machine_ashpit.json`.
- `merge/oven/lang_<code>.json` for de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn. Missing locale keys fall back to en_US per key.
- `merge/oven/TEST_OUTPUT.txt`, this file.

## Changed

- `FireboxEntity` – subclass hooks `getModule()`, `getBaseHeat()`, `getTimeMult()`, `getMaxHeat()`, `pullHeat(Level, BlockPos)`; tick now uses them and adds `getAshFromFuel`/ash-pit feeding. `maxHeat` added to `ContainerData` slots 9/10 (count 9 → 11) so the heater oven GUI can read its 500,000 TU capacity.
- `FireboxMenu` – data count 11, `maxHeat()` helper, protected constructor taking a `MenuType` for the heater oven subtype. Firebox slot layout unchanged.
- `FireboxScreen` / `FireboxClient` – configurable texture + title colour and explicit screen constructor; firebox appearance unchanged.
- `AnvilRecipes` – two construction recipes added (original lines 266 and 273).

## Values taken from the original

- Heater oven: base heat 500, time multiplier 0.125, capacity 500,000, heat pull efficiency 0.5; burn module time mods lignite/coal/coke 1.25, solid 1.5, rocket 1.5, balefire 0.5 and heat mods 2/2/2/3/5/15.
- Ash pit: thresholds 2000/2000/2000/2000/8000; one ash per type per tick, first empty slot then matching stacks below max stack size; counters and inventory saved; `isFull` = any slot non-empty.
- Ash mapping: coke/coal/lignite tags → COAL, logs/planks/saplings → WOOD, charcoal → WOOD, everything else MISC.
- Anvil: heater oven 16 firebricks + 4 steel plates + 8 copper ingots, tier 2; ash pit 8 stone + 2 steel plates + 4 iron ingots, tier 2.

## Omitted (documented dependencies)

- Pollution (`PollutionHandler`/SOOT), smoke ports and `IFluidStandardSenderMK2`: not ported.
- Muffler flag and fire sound loop.
- Door animation (`doorAngle`/`prevDoorAngle`) on both machines; the door is rendered closed.
- Ash pit client network packet. `isFull` is not needed for a renderer because the full-state `InnerBurning` swap was omitted.
- Heater oven / ash pit config files (`IConfigurableMachine`): the compiled-in original defaults are used as constants.
- `EnumAshType.FULLERENE` and its item/production chain.
- The ash pit model uses the `Inner` (empty) part only; the original swapped to `InnerBurning` while full.

## Deviations

- `TileEntityAshpit.processAsh` subtracts the threshold inside the method and again in `updateEntity` when an empty slot is filled (a double subtraction). The port subtracts the threshold exactly once per produced ash; otherwise the counter would lose two thresholds for the first ash and none for stacked ash. Counter accumulation and one-ash-per-threshold behavior are otherwise unchanged.
- Ash items are registered in the `INGREDIENTS` creative tab, matching the existing `ash_wood`/`ash_coal`/`ash_misc`; the two machine block items are in `FUNCTIONAL_BLOCKS`.
- Registration is bootstrapped with `@Mod.EventBusSubscriber` on `OvenRegistration` and an `FMLConstructModEvent` handler because `HbmPort.java` must not be edited. `OvenRegistration.register(IEventBus)` is idempotent and can be called from `HbmPort` later without double registration.
- The shared dummy block is registered once as `hbm:machine_oven_part` for both machines (the original used unregistered dummy metadata).
- Heater oven GUI uses the required 176x166 image height; the source texture is 176x168 (the firebox screen already used 166). Ash pit uses 176x168.

## Verification

Command run from `port-1.20.1`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (full log in `merge/oven/TEST_OUTPUT.txt`):

```
========= 72 GAME TESTS COMPLETE ======================
All 72 required tests passed :)
====================================================
BUILD SUCCESSFUL
```

63 pre-existing tests + 9 new tests in `OvenGameTests`.
