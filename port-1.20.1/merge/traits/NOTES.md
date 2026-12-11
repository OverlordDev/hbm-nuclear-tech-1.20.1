# Fluid trait framework port

Port of `com.hbm.inventory.fluid.trait.*` into `com.hbm.port.api.fluid.trait`, with the original
trait data applied to the eight fluids that already exist in the port. No new fluids, no Forge
registries, no changes to `MaterialGameTests.java`.

## Files

Added:

- `src/main/java/com/hbm/port/api/fluid/trait/FluidTrait.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FluidTraitSimple.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FT_Flammable.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FT_Combustible.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FT_Heatable.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FT_Coolable.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FT_Corrosive.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FT_Poison.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FT_VentRadiation.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FT_Polluting.java`
- `src/main/java/com/hbm/port/api/fluid/trait/PollutionType.java`
- `src/main/java/com/hbm/port/api/fluid/trait/FluidTraitGameTests.java`
- `merge/traits/TEST_OUTPUT.txt`
- `merge/traits/NOTES.md`

Changed:

- `src/main/java/com/hbm/port/api/fluid/HbmFluid.java` (trait map)
- `src/main/java/com/hbm/port/api/fluid/HbmFluids.java` (original trait table)
- `src/main/java/com/hbm/port/machine/boiler/HeatBoilerEntity.java` (trait driven)
- `src/main/java/com/hbm/port/machine/turbine/IndustrialTurbineEntity.java` (trait driven)

## Trait table applied

Source of truth: `com/hbm/inventory/fluid/Fluids.java`, constructor table (lines 261-416) and the
`setupCustom` pass (lines 624-642); pollution rates from `PollutionHandler`
(`SOOT_PER_SECOND = 1/25`, `POISON_PER_SECOND = 1/50`).

| Fluid | Traits (original values) |
| --- | --- |
| NONE | none |
| AIRBLAST | `GASEOUS` |
| FLUE | `FT_Flammable(25_000)`, `GASEOUS`, `FT_Polluting` burn SOOT `SOOT_GAS` (0.0002), release SOOT `SOOT_GAS * 5` (0.0009999999) |
| WATER | `LIQUID`, `UNSIPHONABLE`, `FT_Heatable` BOILER 1.0 / HEATEXCHANGER 0.25, first step 200 TU per 1 mB -> 100 mB STEAM |
| STEAM | `GASEOUS`, `UNSIPHONABLE`, `FT_Coolable(SPENTSTEAM, 100, 1, 200)` TURBINE 1.0 / HEATEXCHANGER 0.5 |
| SPENTSTEAM | `NOCON`, `GASEOUS` |
| OIL | `FT_Flammable(10_000)`, `LIQUID`, `VISCOUS`, `P_OIL` (burn SOOT 0.004, release POISON 0.00005), `FT_Heatable` BOILER 1.0 / HEATEXCHANGER 1.0, no ported step |
| GAS | `FT_Flammable(10_000)`, `GASEOUS`, `P_GAS` (burn SOOT 0.0002, release POISON 0.00005) |

`P_FUEL` (burn SOOT 0.001, release POISON 0.00005) is defined as in the original for future
fluids, but no ported fluid uses it.

## Machine refactor

- `HeatBoilerEntity` now reads `FT_Heatable.getFirstStep()` and `getEfficiency(BOILER)` in
  `setupTanks()`/`tryConvert()` and derives the steam tank size from the step
  (16,000 * 100 / 1 = 1,600,000). `isBoilable()` requires a positive BOILER efficiency and a
  non-null first step. Behaviour for WATER is unchanged: 200 TU per 1 mB -> 100 mB STEAM.
- `IndustrialTurbineEntity` now reads `FT_Coolable.coolsTo/amountReq/amountProduced/heatEnergy`
  and `getEfficiency(TURBINE)` instead of the hardcoded 100/1/200. Behaviour for STEAM is
  unchanged: 100 mB -> 1 mB SPENTSTEAM and 200 HE per operation, maximum 300,000 HE per tick at a
  full 750,000 mB tank.
- The removed per-machine constants (`WATER_PER_OPERATION`, `STEAM_PER_OPERATION`,
  `HEAT_PER_OPERATION`, `BOILER_EFFICIENCY`, `SPENTSTEAM_PER_OPERATION`,
  `TURBINE_EFFICIENCY`) had no external references; tank capacities stay as original constants
  (16,000 boiler input, 750,000/3,000,000 turbine tanks).

## Deviations and omissions

1. **AIRBLAST has no heatable trait.** The original `5 TU / 1 mB -> 1 mB AIRBLAST` step is added
   to `Fluids.AIR` (`AIR.addTraits(...addStep(5, 1, AIRBLAST, 1))`), not to AIRBLAST. `AIR` is not
   ported, so the trait cannot be transferred without inventing an AIRBLAST self-step. AIRBLAST
   is `GASEOUS` only, exactly like the original definition.
2. **Water steps omitted.** Only `200 TU / 1 mB -> 100 mB STEAM` is ported. The original also has
   `220 -> HOTSTEAM/10`, `238 -> SUPERHOTSTEAM/1` and `2500/10 -> ULTRAHOTSTEAM/1`; those target
   fluids do not exist in the port. Efficiencies (BOILER 1.0, HEATEXCHANGER 0.25) are kept.
3. **Oil step omitted.** `OIL` keeps the original BOILER/HEATEXCHANGER efficiency 1.0 but its
   `10 TU / 1 mB -> HOTOIL` step is omitted because HOTOIL is not ported. `FT_Heatable` can hold
   the step once HOTOIL exists.
4. **`FT_Heatable.getFirstStep()` returns `null`** for an empty heatable trait instead of
   throwing `IndexOutOfBoundsException`; the port needs this for the omitted steps above. The
   boiler treats such a fluid as not boilable, so OIL does not accidentally convert into nothing.
5. **Pollution world effects not ported.** `FT_Polluting` carries the original release/burn maps
   and units but does not increment pollution. `FT_VentRadiation` carries `radPerMB` but does not
   add chunk radiation. This is deliberate; the data is ready for the gas flare and future spill
   handling.
6. **Tooltips, JSON config and release dispatch not ported.** `addInfo`/`addInfoHidden`,
   `onFluidRelease`/`FluidReleaseType`, `serializeJSON`/`deserializeJSON` and the original
   trait-name registry are omitted. The original config-driven trait overrides are therefore not
   available; traits are static data on `HbmFluids`.
7. **No lang keys added.** `FuelGrade`, `HeatingType` and `CoolingType` keep their enum constants
   but not the original localized names/keys, per the "skip and document" rule.
8. **`PollutionType` moved.** The original nested enum lives in
   `PollutionHandler.PollutionType`; the port defines the same constants in the same order in
   `com.hbm.port.api.fluid.trait.PollutionType` because the pollution handler itself is not
   ported.
9. **Unused traits not ported.** `FT_Toxin`, `FT_Pheromone` and `FT_PWRModerator` are not used by
   any ported fluid or machine and are omitted, along with their supporting hazard-effect types.
10. `FT_Coolable` has no no-argument constructor (the original needed one only for JSON
    deserialization). `FT_Poison` is marked deprecated like the original.
11. `HbmFluid` gained `addTrait`/`addTraits`/`hasTrait`/`getTrait`/`getTraits`; traits are keyed
    by their exact class, matching the original `HashMap<Class, FluidTrait>`. `addTrait` is the
    requested singular form, `addTraits(FluidTrait...)` keeps the original name.
12. `generatePower` returns early if the input has no `FT_Coolable`; `tick()` never calls it in
    that state, so the turbine behaviour is unchanged.

## Tests

Three new game tests in `FluidTraitGameTests`:

- `traitTableMatchesTheOriginalFluids` - exact trait class set and values for all eight fluids,
  pollution map entries and sizes, heatable/coolable first step and efficiencies, and null/false
  for fluids without a trait.
- `boilerStillConverts200TuPerMb` - builds the real boiler multiblock, converts 1 mB WATER into
  100 mB STEAM for 200 TU (after the one TU decay), checks the derived 1,600,000 mB steam tank.
- `turbineStillConsumes100To1For200He` - runs the turbine entity, consumes 100 mB STEAM into
  1 mB SPENTSTEAM, reports 200 HE and the 300,000 HE ceiling.

Verification (`run/world` deleted first):

```
gradlew.bat build runGameTestServer --console=plain
```

Result: **327 game tests complete, all 327 required tests passed, BUILD SUCCESSFUL** (324
existing + 3 new). See `merge/traits/TEST_OUTPUT.txt`.
