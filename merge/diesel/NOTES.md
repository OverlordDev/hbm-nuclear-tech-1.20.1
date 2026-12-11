# Diesel Generator (`machine_diesel`) + DIESEL

## Originals read

- `com/hbm/tileentity/machine/TileEntityMachineDiesel.java`
- `com/hbm/blocks/machine/MachineDiesel.java`
- `com/hbm/inventory/container/ContainerMachineDiesel.java`
- `com/hbm/inventory/gui/GUIMachineDiesel.java`
- `com/hbm/inventory/fluid/Fluids.java` (DIESEL line)
- `com/hbm/tileentity/TileEntityMachinePolluting.java` / `TilePortShapes.around`

## Values transferred

- Fluid: `DIESEL`, colour `0xf2eed5`, room temperature (20), id **8** (appended after GAS; no existing id renumbered).
  Traits: `FT_Flammable(200_000)`, `FT_Combustible(FuelGrade.HIGH, 500_000)`, `LIQUID`, `P_FUEL`
  (P_FUEL = SOOT burn `0.001`, POISON release `0.00005`).
- Tank: `HbmFluidTank(DIESEL, 16_000)`.
- Power: `maxPower = 50_000`, default `powerCap = 50_000`.
- Inventory: 4 slots - 0 fuel container in (17, 17), 1 emptied container out (17, 53, take-only),
  2 battery (141, 71), 3 fluid identifier (35, 71).
- Efficiency map: MEDIUM `0.5`, HIGH `0.75`, AERO `0.1`; every other grade, including LOW, is
  rejected by the `grade != LOW` check.
- `getHEFromFuel(type)`: `combustionEnergy / 1_000L * efficiency`, cast to `long`.
  DIESEL: `500_000 / 1_000 * 0.75 = 375 HE/mB`.
- `generate()`: one mB per tick, after the `isOn`, redstone, acceptable-fuel and non-empty gates;
  the buffer is clamped at `powerCap`; a full buffer still consumes fuel (original behaviour).
- Ports: `TilePortShapes.around` = one generic group on all six faces. The port exposes six
  `DieselEntity.Port` entries and accepts the current tank type on every side.
- NBT: `isOn`, `powerTime`, `powerCap`, tank prefix `fuel` (`fuel`, `fuel_max`, `fuel_type`,
  `fuel_p`).
- GUI: 176 x 203 original `gui_diesel.png`, tank gauge (35, 69 bottom, 16 x 52), power gauge
  (141, 69 bottom, 16 x 52, `(power * i) / powerCap`), switch overlay (79, 61, 35 x 14),
  click area (89, 61, 16 x 14), running lamp (89, 42, 16 x 16), player inventory (8, 121) and
  (8, 179). Title key `container.hbm.machineDiesel`.
- Block: single block, `Material.iron`, hardness 5, resistance 10, `block_steel` texture,
  pickaxe tag, own loot table, BlockItem, creative tab entry.

## Files

New package `com.hbm.port.machine.diesel`:

- `DieselBlock.java`
- `DieselEntity.java`
- `DieselMenu.java`
- `DieselScreen.java`
- `DieselRegistration.java`
- `DieselClientSetup.java`
- `DieselGameTests.java` (11 tests)

Resources:

- `assets/hbm/blockstates/machine_diesel.json`
- `assets/hbm/models/block/machine_diesel.json` (`cube_all` -> `hbm:block/block_steel`)
- `assets/hbm/models/item/machine_diesel.json`
- `assets/hbm/textures/gui/generators/gui_diesel.png` (copied from the 1.7.10 tree)
- `data/hbm/loot_tables/blocks/machine_diesel.json`
- `data/minecraft/tags/blocks/mineable/pickaxe.json` (added `hbm:machine_diesel`)

Lang fragments (not merged into the port's JSON files):

- `merge/diesel/lang_de_de.json`, `lang_en_us.json`, `lang_fr_fr.json`, `lang_it_it.json`,
  `lang_ja_jp.json`, `lang_pl_pl.json`, `lang_pt_br.json`, `lang_ru_ru.json`,
  `lang_uk_ua.json`, `lang_zh_cn.json`
- Keys: `block.hbm.machine_diesel`, `container.hbm.machineDiesel`, `hbmfluid.diesel`.
  All ten locales have the original values, so the en_US fallback was not needed.
  `pl_PL` keeps the original English `tile.machine_diesel.name` value ("Diesel Generator").

## Deviations / omissions (documented, no invented behaviour)

1. **DIESEL id**: appended as id 8 instead of its original position between NAPHTHA and LIGHTOIL,
   per the task ("append id, do not renumber").
2. **No crafting recipe** in this slice; there is no recipe JSON and none was invented.
3. **Battery slot is inert**: the port has no `IBatteryItem` API, so slot 2 rejects items and the
   original `Library.chargeItemsFromTE(slots, 2, power, powerCap)` call is omitted.
   `canTakeItemThroughFace` likewise cannot require a charged battery.
4. **No pollution/smoke system**: the original `super.pollute(tank.getTankType(), BURN, 5F)` every
   five world ticks and the three smoke tanks are not ported. `getSendingTanks()` therefore returns
   `HbmFluidTank.EMPTY_ARRAY` (the original returned its smoke tanks via `getSmokeTanks()`).
5. **Client model**: the original is a TESR (`RenderDieselGen`) with a rotating block model; this
   slice uses a `cube_all` steel model with the original `block_steel` texture, as specified.
   Random smoke particles and the look-overlay tooltip (fuel-efficiency list) are not ported.
6. **Canister**: the original `CD_Canister(0xFF2C2C)` has no per-fluid item here. The generic
   `canister_full` item is registered as a fourth DIESEL container in common setup, after
   `FluidContainerRegistry.init()` has added the automatic tank / lead tank / barrel entries.
   Its tint follows the fluid colour `0xf2eed5`, not the original canister overlay `0xFF2C2C`.
7. **Registration**: `HbmPort.java` is untouched. `DieselRegistration` is annotated
   `@Mod.EventBusSubscriber` and calls its own `register(IEventBus)` from
   `FMLConstructModEvent`, which runs before the registry events. The guard keeps a future explicit
   integration call safe.
8. **Formula helper**: `getHEFromFuel(HbmFluid)` delegates to `getHEFromGrade(FuelGrade, long)`.
   The arithmetic is byte-for-byte the original (`combustionEnergy / 1_000L * efficiency`,
   LOW rejected), split only so the LOW branch is directly testable.
9. **Redstone gate**: 1.20 `Level.hasNeighborSignal(pos)` is the equivalent of the 1.7.10
   `World.isBlockIndirectlyGettingPowered(x, y, z)`.
10. Audio loop, `IControlReceiver`/OpenComputers/EnergyControl info hooks and legacy packet
    serialization are replaced by the 1.20 menu `ContainerData` + `clickMenuButton` channel.

## Tests

Command, from `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: **All 349 required tests passed** (338 existing + 11 new) and **BUILD SUCCESSFUL**.
The tail is in `merge/diesel/TEST_OUTPUT.txt`.

New tests cover: DIESEL traits/colour/id/containers, block hardness/resistance/loot/item/tag, tank
and power values, six ports and connection filtering, exact 375 HE/mB for HIGH, the MEDIUM/AERO/LOW
formula, off/redstone/empty/unsupported-fuel gates, the 50,000 HE cap (including fuel waste at the
cap), DIESEL flow through a real duct net, power flow through a real cable net, NBT round-trip with
the original keys, and the original 40-slot menu with the on/off button.
