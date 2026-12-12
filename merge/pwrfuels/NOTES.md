# PWR fuel family and reactivity framework

Ported from the 1.7.10 sources `com/hbm/items/machine/ItemPWRFuel.java`,
`com/hbm/util/function/Function.java`, `com/hbm/items/ModItems.java`,
`com/hbm/hazard/HazardRegistry.java` (PWR block) and `com/hbm/crafting/RodRecipes.java`
(lines 134-149). All values below are copied from those sources; nothing is invented.

## Fuel table

`com.hbm.port.material.pwr.PwrFuel` has one row per original `EnumPWRFuel` constant, in the
original ordinal order (the reactor and fuel-pool recipes are ordinal based). `PwrFuels.ALL`
holds the fifteen rows; `PwrFuels.BY_ID`, `BY_ITEM`, `BY_HOT_ITEM`, `BY_DEPLETED_ITEM` and
`byIndex(int)` expose them to the reactor stage.

| # | id | fresh item | heat/flux (TU) | yield | function | label | base rad |
|---|----|-----------|----------------|-------|----------|-------|----------|
| 0 | MEU | pwr_fuel_meu | 5.0 | 1,000,000,000 | log10, level 600, div 2500, off 1 | `log10(x / 2,500.0 + 1.0) * 600.0` | 0.5 |
| 1 | HEU233 | pwr_fuel_heu233 | 7.5 | 1,000,000,000 | sqrt, level 25 | `sqrt(x) * 25.000` | 5.0 |
| 2 | HEU235 | pwr_fuel_heu235 | 7.5 | 1,000,000,000 | sqrt, level 22.5 | `sqrt(x) * 22.500` | 1.0 |
| 3 | MEN | pwr_fuel_men | 7.5 | 1,000,000,000 | log10, level 675, div 2500, off 1 | `log10(x / 2,500.0 + 1.0) * 675.0` | 1.5 |
| 4 | HEN237 | pwr_fuel_hen237 | 7.5 | 1,000,000,000 | sqrt, level 27.5 | `sqrt(x) * 27.500` | 2.5 |
| 5 | MOX | pwr_fuel_mox | 7.5 | 1,000,000,000 | log10, level 600, div 2500, off 1 | `log10(x / 2,500.0 + 1.0) * 600.0` | 2.5 |
| 6 | MEP | pwr_fuel_mep | 7.5 | 1,000,000,000 | log10, level 675, div 2500, off 1 | `log10(x / 2,500.0 + 1.0) * 675.0` | 6.25 |
| 7 | HEP239 | pwr_fuel_hep239 | 10.0 | 1,000,000,000 | sqrt, level 22.5 | `sqrt(x) * 22.500` | 5.0 |
| 8 | HEP241 | pwr_fuel_hep241 | 10.0 | 1,000,000,000 | sqrt, level 25 | `sqrt(x) * 25.000` | 25.0 |
| 9 | MEA | pwr_fuel_mea | 7.5 | 1,000,000,000 | log10, level 750, div 2500, off 1 | `log10(x / 2,500.0 + 1.0) * 750.0` | 9.0 |
| 10 | HEA242 | pwr_fuel_hea242 | 10.0 | 1,000,000,000 | sqrt, level 25 | `sqrt(x) * 25.000` | 9.5 |
| 11 | HES326 | pwr_fuel_hes326 | 12.5 | 1,000,000,000 | sqrt, level 27.5 | `sqrt(x) * 27.500` | 15.0 |
| 12 | HES327 | pwr_fuel_hes327 | 12.5 | 1,000,000,000 | sqrt, level 30 | `sqrt(x) * 30.000` | 17.5 |
| 13 | BFB_AM_MIX | pwr_fuel_bfb_am_mix | 2.5 | 250,000,000 | sqrt, level 15 | `sqrt(x) * 15.000` | 4.5 |
| 14 | BFB_PU241 | pwr_fuel_bfb_pu241 | 2.5 | 250,000,000 | sqrt, level 15 | `sqrt(x) * 15.000` | 12.5 |

Every fresh rod maps to `pwr_fuel_hot_<id>` and then to `pwr_fuel_depleted_<id>` at the same
ordinal, exactly like `TileEntityPWRController` (fresh -> hot) and `FuelPoolRecipes`
(hot -> depleted). `PwrFuel.hotRadiation()`, `depletedRadiation()` and `hotHazard()` return the
original `baseRad * 10` and `HOT 5` entries.

## Function framework

`Function`, `Function.FunctionLogarithmic` and `Function.FunctionSqrt` keep the original
`div`/`off` handling and labels. `FunctionSqrt` uses the original `BobMathUtil.squirt` formula
`sqrt(x + 1/(x+2)^2) - 1/(x+2)`, not plain `sqrt`. Log labels use `%,.1f`, sqrt labels `%,.3f`,
both with `Locale.US`, so the grouping comma in `2,500.0` is preserved.

## Items and resources

- 45 items: `pwr_fuel_meu`, ..., `pwr_fuel_hot_meu`, ..., `pwr_fuel_depleted_bfb_pu241`.
  All stack to 64, none has a crafting container, matching the original default `Item` and
  `ItemEnumMulti` behaviour.
- Fresh rods use `PwrFuelItem` and reproduce the three original tooltip lines (gold label,
  heat per flux, reaction function, fuel type).
- 17 textures copied from `assets/hbm/textures/items`: the fifteen `pwr_fuel.<id>.png` plus the
  shared `pwr_fuel_hot.png` and `pwr_fuel_depleted.png`. The dotted fresh names are kept, as the
  port does for the `circuit.*` textures.
- 45 item models under `assets/hbm/models/item`, one per split item; hot and depleted models
  reuse their shared texture.
- Creative tab: tools and utilities (the original used the control tab, which this port does not
  have; the ZIRNOX rods made the same choice).

## Recipes

Ported (12), exact 1.7.10 patterns and counts, all 1 output:

| result | pattern | ingredients |
|--------|---------|-------------|
| pwr_fuel_meu | `F` / `I` / `F` | 2x billet_uranium_fuel, 1x plate_polymer |
| pwr_fuel_heu233 | `F` / `I` / `F` | 2x billet_u233, 1x plate_polymer |
| pwr_fuel_heu235 | `F` / `I` / `F` | 2x billet_u235, 1x plate_polymer |
| pwr_fuel_hen237 | `F` / `I` / `F` | 2x billet_neptunium, 1x plate_polymer |
| pwr_fuel_mox | `F` / `I` / `F` | 2x billet_mox_fuel, 1x plate_polymer |
| pwr_fuel_mep | `F` / `I` / `F` | 2x billet_pu_mix, 1x plate_polymer |
| pwr_fuel_hep239 | `F` / `I` / `F` | 2x billet_pu239, 1x plate_polymer |
| pwr_fuel_hep241 | `F` / `I` / `F` | 2x billet_pu241, 1x plate_polymer |
| pwr_fuel_mea | `F` / `I` / `F` | 2x billet_am_mix, 1x plate_polymer |
| pwr_fuel_hea242 | `F` / `I` / `F` | 2x billet_am242, 1x plate_polymer |
| pwr_fuel_bfb_am_mix | `NFN` / `NIN` / `NBN` | 6x nugget_plutonium_fuel, 1x billet_am_mix, 1x plate_polymer, 1x billet_bismuth |
| pwr_fuel_bfb_pu241 | `NFN` / `NIN` / `NBN` | 6x nugget_uranium_fuel, 1x billet_pu241, 1x plate_polymer, 1x billet_bismuth |

Skipped, with reason:

- `pwr_fuel_men`: the original uses `billet_neptunium_fuel`, which the port does not have (it
  has `billet_neptunium`, a different material).
- `pwr_fuel_hes326`: uses `SA326.billet()` (`billet_sa326`); schrabidium is not ported.
- `pwr_fuel_hes327`: uses `SA327.billet()` (`billet_sa327`); schrabidium is not ported.
- PWR block `pwr_fuel` and assembly recipe `ass.pwrfuel`: the block is the PWR multiblock pillar
  (`BlockPillarPWR`, reactor stage), and the assembly recipe needs 4x lead cast plate, 2x
  zirconium welded plate and 1x `item_expensive` lead plating. The port has `plate_cast_lead`
  but no zirconium plate/welded plate and no `item_expensive`, so both the block and the recipe
  are skipped. No blockstate, block model or block lang key was added.
- `pwr_printer` is outside this slice.
- Fuel-pool hot -> depleted recipes and PUREX recycling are outside this slice; the mapping and
  radiation values they need are exposed by `PwrFuels`/`PwrFuel`.

## Radiation

`HazardRegistry` gained `NPF` (1.5), `SA326` (15.0), `SA327` (17.5), `PWR_HOT` (5.0),
`getPwrFuelRadiation(String)` (the original `registerPWRFuel` base values) and path handling in
`getRadiation(ItemStack)` for `pwr_fuel_*`, `pwr_fuel_hot_*` and `pwr_fuel_depleted_*`
(base, base * 10, base * 10). There is still no item-in-inventory radiation system, so these are
exposed values only.

## Language fragments

`merge/pwrfuels/lang_<code>.json` contains all 45 item names for the ten port locales:
`en_us`, `de_de`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`.
Values come from the original legacy keys `item.pwr_fuel.<id>.name`,
`item.pwr_fuel_hot.<id>.name` and `item.pwr_fuel_depleted.<id>.name`. `de_DE`, `fr_FR` and
`pl_PL` have no PWR item keys at all in the original, so all 45 values there are the en_US
fallback; the other locales use their own translations. Existing port lang JSONs were not
edited. The fragments, models, recipes and texture copies can be regenerated with
`python merge/pwrfuels/gen_pwr_assets.py` from the repository root.

## Registration deviation

`HbmPort.java` was not edited, as instructed. `PwrFuelRegistration` is a
`@Mod.EventBusSubscriber(modid = "hbm", bus = MOD)` class whose `FMLConstructModEvent` handler
calls the required `register(IEventBus)` once at mod construction, before the registry events.
`register` is idempotent, so a later direct call from `HbmPort` in the merge commit is harmless.

## Tests

`com.hbm.port.material.pwr.PwrFuelGameTests` adds five game tests:

1. `pwrFuelItemsKeepOriginalStackSizesAndContainers`
2. `fuelTableMatchesTheOriginalEnum`
3. `pwrFuelRecipesMatchTheOriginalPatterns`
4. `skippedPwrFuelRecipesStayAbsent`
5. `hotAndDepletedMappingsFollowTheOriginalOrder`

Verification, from `port-1.20.1`, after deleting `run/world`:

```
gradlew.bat build runGameTestServer --console=plain
```

Result: `540 GAME TESTS COMPLETE`, `All 540 required tests passed :)`, `BUILD SUCCESSFUL`.
The 535 pre-existing tests are unchanged; the five new tests are the difference. The exact tail
is in `TEST_OUTPUT.txt`.
