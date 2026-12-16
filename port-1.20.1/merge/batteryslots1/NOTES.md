# batteryslots1 — `Library.chargeTEFromItems` / `chargeItemsFromTE` port

Slice: machine battery slots stop being inert. Originals read: `com.hbm.lib.Library`
(lines 233–274), `api.hbm.energymk2.IBatteryItem`, `ItemBattery` / `ItemBatteryPack` /
`ItemBatteryCreative`, and every `chargeTEFromItems` / `chargeItemsFromTE` call site under
`src/main/java/com/hbm` (71 call sites + 2 definitions). Port API used:
`com.hbm.port.api.energy.IBatteryItem` and the twelve `ItemBatteryPack` variants from `batt1`.

## Helper API (new: `port/api/energy/BatterySlots.java`, 100 lines)

`com.hbm.port.api.energy.BatterySlots`, final utility class, exact original formulas:

- `chargeTEFromItems(stack, power, maxPower)` — battery supplies machine:
  creative battery (`ItemBatteryCreative`, the port `battery_creative`) returns `maxPower`
  outright; any other `IBatteryItem` discharges
  `min(min(maxPower - power, dischargeRate), charge)`. No other clamping (with
  `power > maxPower` the original passes a negative amount to `dischargeBattery`; mirrored).
  The stack is **not** replaced when it empties — the same (now empty) battery item stays in
  its slot, exactly like the original. Empty/null/non-battery stacks return `power` unchanged.
- `chargeItemsFromTE(stack, power, maxPower)` — machine supplies battery:
  `power < 0` collapses to 0 and `power > maxPower` collapses to `maxPower` **before** the
  slot is examined; a creative battery returns 0 without accepting charge; any other battery
  charges by `min(min(power, chargeRate), maxCharge - charge)`.
- Overloads for `ItemStack[]`, `NonNullList<ItemStack>` and `Container` inventories mirroring
  the original `(slots, index, power, maxPower)` signature, plus `isBatteryItem(stack)` /
  `mayPlace(stack)` slot-acceptance helpers.
- `BatteryEntity.chargeTEFromItems` / `chargeItemsFromTE` (the pre-existing static copies used
  by the battery blocks, microwave, custom machine, tracking radar, PA entities, computation,
  gas turbine, derrick, machine battery/redd) now delegate to `BatterySlots`; behaviour is
  byte-for-byte the same formulas, verified by the existing `batt1`/`batteries` tests.

No registration or event hook is added: the helper is a plain utility and the tests are
discovered by the existing `@GameTestHolder` scanning. **HbmPort needs no change.**

## Per-machine migration

Wired in this slice (chargeTE = battery→machine, chargeItems = machine→battery; slot is the
original index, tick position mirrors the original call site relative to port setup,
maxPower recompute, upgrades and processing):

| Machine (port entity) | Dir | Slot | Original position mirrored |
|---|---|---:|---|
| Autocrafter (`machine/ammopress/AutocrafterEntity`, was inert) | TE | 20 | Head of tick, before the recipe/power gate (gate moved after the charge) |
| Assembly machine (`machine/assembly/AssemblyEntity`) | TE | 0 | After maxPower recompute |
| Assembly factory (`machine/assemblyfactory/AssemblyFactoryEntity`) | TE | 0 | After maxPower recompute |
| Centrifuge (`machine/centrifuge/CentrifugeEntity`) | TE | 1 | After port pass, before upgrades |
| Chemical plant (`machine/chemical/ChemicalPlantEntity`) | TE | 0 | After maxPower recompute |
| Chemical factory (`machine/chemfactory/ChemFactoryEntity`) | TE | 0 | After maxPower recompute |
| Cyclotron (`machine/cyclotron/CyclotronEntity`) | TE | 9 | After port pass, before upgrades/processing |
| PUREX (`machine/cyclotron/PurexEntity`) | TE | 0 | After maxPower recompute |
| Diesel (`machine/diesel/DieselEntity`) | Items | 2 | `chargeItemsFromTE(slots, 2, power, powerCap)` before `generate()` |
| Electric furnace (`machine/electricfurnace/ElectricFurnaceEntity`) | TE | 0 | After port receive, before upgrades |
| Electrolyser (`machine/electrolyser/ElectrolyserEntity`) | TE | 0 | Tick start, before tank loads |
| FEL (`machine/fel/FelEntity`) | TE | 0 | Tick start (was a placeholder comment) |
| Gas flare (`machine/flare/FlareEntity`) | Items | 0 | After the burn pass |
| Compressor normal+compact (`machine/fluidutil/CompressorEntity`) | TE | 1 | Tick start (shared base tick; both subclasses delegate to it) |
| Fusion klystron (`machine/fusion/FusionKlystronEntity`) | TE | 0 | After maxPower recompute (single-slot inventory) |
| Fusion plasma forge (`machine/fusion/FusionPlasmaForgeEntity`) | TE | 0 | After maxPower recompute |
| Fusion torus (`machine/fusion/FusionTorusEntity`) | TE | 0 | After temperature tick, before receiver counting |
| Gas centrifuge (`machine/gascent/GasCentEntity`) | TE | 4 | Tick start (was a placeholder comment) |
| Mixer (`machine/mixer/MixerEntity`) | TE | 0 | After port pass, before upgrades |
| Liquefactor (`machine/oil/LiquefactorEntity`) | TE | 1 | After port pass, before upgrades |
| Pumpjack (`machine/oil/PumpjackEntity`) | TE | 0 | `TileEntityOilDrillBase`: after afterburner burn, before run check |
| Refinery (`machine/oil/RefineryEntity`) | TE | 0 | Inside the unexploded branch, before refining |
| Solidifier (`machine/oil/SolidifierEntity`) | TE | 1 | After port pass, before upgrades |
| Precassembler / orbus precass (`machine/orbusprecass/PrecAssEntity`) | TE | 0 | After maxPower recompute |
| Arc furnace large (`machine/oreproc/ArcFurnaceEntity`) | TE | 3 | After port pass, before lid/processing |
| Crystallizer (`machine/oreproc/CrystallizerEntity`) | TE | 1 | After port pass, before tank loads |
| Combustion engine (`machine/powergen/CombustionEngineEntity`) | Items | 3 | `chargeItemsFromTE(slots, 3, power, power)` after burn, before maxPower clamp |
| Turbofan (`machine/powergen/TurbofanEntity`) | Items | 3 | `chargeItemsFromTE(slots, 3, power, power)` after burn |
| Pyro oven (`machine/pyrocoker/PyroOvenEntity`) | TE | 0 | After port pass, before tank type/upgrades |
| Radar NT (`machine/satellite/RadarEntity`) | TE | 9 then 0 | Both original calls, in order (9 first, then 0) |
| Shredder (`machine/shredder/ShredderEntity`) | TE | 29 | After port pass (oldPower capture kept, so `setChanged` still fires) |
| Large turbine (`machine/turbinereformer/LargeTurbineEntity`) | Items | 4 | Before the `power *= 0.95` drain, like the original |
| Catalytic reformer (`machine/turbinereformer/ReformerEntity`) | TE | 0 | After port/tank pass, before `reform()` |
| All turrets (`machine/turret/TurretEntity`) | TE | 10 | After firing pass, exactly like `TileEntityTurretBaseNT` |
| Artillery turrets (`machine/turret/TurretArtilleryEntity`) | TE | 10 | Own tick copy (does not call `super.tick()`), after firing pass, like `TileEntityTurretArty` |
| HIMARS (`machine/turret/TurretHimarsEntity`) | TE | 10 | Own tick copy, after firing pass, like `TileEntityTurretHIMARS` |
| Fracking tower (`machine/utilmachines/FrackingTowerEntity`) | TE | 0 | `TileEntityOilDrillBase`: after afterburner burn, before run check |
| Arc welder (`machine/welder/ArcWelderEntity`) | TE | 4 | `chargeTEFromItems(slots, 4, this.getPower(), this.getMaxPower())` before the recipe pass (clamped getter, like the original) |
| Wood burner (`machine/woodburner/WoodBurnerEntity`) | Items | 5 | Before the burn pass, like the original |
| Soldering station (`machine/workshop/SolderingStationEntity`) | TE | 7 | `chargeTEFromItems(slots, 7, this.getPower(), this.getMaxPower())` before the recipe pass |
| Launch pad (`missile/LaunchPadEntity`) | TE | 2 | `TileEntityLaunchPadBase`: before tank loads |
| Launch pad large (`missile/LaunchPadLargeEntity`) | TE | 2 | Same base-class call, before the erector pass |
| Compact launcher (`missile/assembly/CompactLauncherEntity`) | TE | 5 | After tank loads, before solid-fuel consumption |
| Launch table (`missile/assembly/LaunchTableEntity`) | TE | 5 | After tank loads, before solid-fuel consumption |

Already wired before this slice (verified, now routed through `BatterySlots` where they used
the `BatteryEntity` statics): machine battery + REDD battery (both directions), battery socket
(item-as-buffer design), force field, E-press, exposure chamber, excavator, hydrotreater,
mining laser, ore slopper, radiolysis (Items direction), microwave, custom machine, tracking
radar, all PA machines (shared `PAEntity`), supercomputer (`Computation`), gas turbine
(Items), oil derrick, rock mill / foundry (`machines3`), vacuum still (`machines5`).

Skipped, with reasons:

- **Ammo press** (`AmmoPressEntity`): the original `TileEntityMachineAmmoPress` has no
  `chargeTEFromItems` call and no battery slot; the powered ammo machine is the autocrafter
  (wired above).
- **Orbus** (`OrbusEntity` / `TileEntityMachineOrbus`): no power buffer and no battery slot in
  the original either; the orbus-precass battery slot is the precassembler (wired above).
- **Radar-command turret** (`TileEntityTurretRadarCommandBase`): in the port the radar-command
  role is the artillery/HIMARS tick family above; the base `TurretEntity` wiring plus the two
  own-tick copies cover every port turret subclass (the rest call `super.tick()`).
- **Soyuz / lambda pads** (`block/soyuz/PadEntity`, incl. `TileEntitySoyuzLauncher` slot 8 and
  `TileEntityLaunchpadLambda` slot 6): already wired inline before this slice; untouched.
- No other original call site lacks a wired port counterpart: the inventory above accounts for
  all 71 original call sites (65 TE + 6 Items outside the already-wired set, plus the
  battery-block pair).

Slot acceptance (`canPlaceItem` / menu `mayPlace`): where the original `isItemValidForSlot`
required `IBatteryItem` (centrifuge 1, electric furnace 0, crystallizer 1, shredder 29, diesel
2, solidifier 1, liquefactor 1, mixer 0 — the latter was `return true` for any item and is now
the battery check), the port slot now accepts exactly `IBatteryItem`s. Where the original
returned `true` for the battery slot (assembly, assembly factory, chemfactory, chemplant,
precass, PUREX, fusion trio), the existing `return true` was kept. Where the original rejected
the battery slot for automation (autocrafter 20, pyro oven 0, wood burner 5, electrolyser 0,
arc furnace 3, arc welder 4, soldering 7, refinery 0, launch pads via missile-only automation),
`canPlaceItem` was left rejecting it; the GUI slot is what matters there. Menus whose battery
slot explicitly rejected everything (`mayPlace == false`: centrifuge, diesel, electric furnace,
compressor, plasma forge, torus, klystron, gas centrifuge, arc furnace, crystallizer, radar NT,
shredder, launch pad, wood burner via its `inert()` helper) now accept `IBatteryItem`s; the
cyclotron menu, which delegated to the automation check, now uses the battery check directly.
Wood burner shift-clicking now routes battery items into slot 5. Laser/PA/force-field/etc.
menus already restricted correctly and were left alone.

`setChanged` handling: insertions sit before each machine's existing change tracking
(`oldPower` captures, `changed` flags), or mark the entity changed when the battery move
changes `power`, so battery charge loss persists like the original's periodic network pack.

## Test updates (existing tests, all strengthened or corrected to original values)

- `MissileGameTests.padAcceptsMissilesAndMapsTheirFuel`: failure text corrected; added a
  positive assertion that the launch-pad battery slot accepts a real `IBatteryItem`
  (potato battery). The pre-existing non-battery rejection checks are unchanged.
- `DieselGameTests` (menu test): failure text corrected; added positive `mayPlace` assertion
  for a potato battery in the diesel battery slot.
- `CentrifugeGameTests` (menu test): failure text corrected; added positive `mayPlace`
  assertion for a potato battery in centrifuge slot 1.
- `WoodBurnerGameTests` (menu test): added positive `mayPlace` assertion for a potato battery
  in slot 5 (the oak-log/diamond rejection loop is unchanged).
- `OreProcGameTests` (crystallizer menu): added positive `mayPlace` assertion for a potato
  battery; the redstone-rejection assertion is unchanged.
- `ArcWelderGameTests` + `WorkshopGameTests` (soldering): the original welder/soldering charge
  call passes the **clamped** `getPower()`, so a tick first clamps `power` to the previous
  tick's `maxPower`. Three welder tests and three soldering tests preset `power` far above the
  initial 2,000 HE `maxPower` and then tick expecting that power to be spent; they now also
  preset `maxPower` to the same value (the state the original reaches after its first
  maxPower recompute), keeping every subsequent exact assertion identical. The overdrive-III
  step in both upgrade-formula tests sets `power = 8,000` with `maxPower = 7,000` from the
  previous combined-upgrade step; the faithful expectation is therefore
  `7,000 − 800 = 6,200` (was 7,200, which encoded the missing clamp). Progress (+4) and
  consumption (800) assertions are unchanged.

No recipe/item counts changed (no new registrations), so no asserted recipe counts anywhere
were touched.

## New tests (`api/energy/BatterySlotsGameTests.java`, 282 lines, batch `batteryslots1`, 12 tests)

Helper API: discharge-rate bound; charge-clamped discharge with the emptied stack remaining in
place; headroom clamp and full-buffer no-op; non-battery/empty rejection; slot-index overload
discharging only the named slot; `chargeItemsFromTE` rate clamp (lead pack 10,000 HE/t),
capacity clamp, negative/over-max collapse, non-battery rejection; creative battery in both
directions. Real machines (one tick, full lithium pack unless noted, slot item and neighbour
slots asserted): autocrafter 20 (10,000 HE cap), chemfactory 0 (headroom clamp at
999,000/1,000,000), cyclotron 9, precassembler 0, combustion engine 3 (machine→battery,
50,000 HE), turbofan 3 (machine→battery, 50,000 HE), pyro oven 0, fracking tower 0 (redstone
pack, 100 HE/t — below the 5,000 HE/t drill requirement, so no drill consumption), sentry
turret 10 (clamped at its 1,000 HE maxPower).

## Lang / textures / registration

No new items, blocks, lang keys or textures: no `lang_*.json` fragments are needed for this
slice. No `HbmPort.java` change (helper + tests only; all machine classes already registered).

## Deviations

- Menu battery slots that used to reject everything now accept `IBatteryItem`s only. For the
  fusion trio the original `isItemValidForSlot` returned `true` (any item) and the original
  GUI slots were plain; restricting the GUI to batteries matches the port's other wired
  battery menus (E-press, exposure chamber, excavator) and cannot clog the slot with junk.
  Automation acceptance in the entities keeps the original values (see table notes above).
- The `BatteryEntity` static helpers now delegate to `BatterySlots`; signatures unchanged.
