# Chemical plant recipe batch 3 (`chemplant3`)

Source: `src/main/java/com/hbm/inventory/recipes/ChemicalPlantRecipes.java` (all 82 defaults).
Target: `port-1.20.1`, JSON schema `hbm:chemical_plant` (`ChemicalPlantRecipe`).

This batch re-audited the 70 entries that were still in `ChemicalPlantRecipes.SKIPPED_NAMES`
against the current port registries (items, blocks, item tags, and all 157 `HbmFluids`).
Every entry whose complete original input/output set now exists was ported with its exact
counts, fluid amounts, pressures, durations and HE/t. No new item, block, fluid or tag was
added. Existing `HbmPort.java`, original 1.7.10 sources, lang JSONs and `MaterialGameTests`
were not touched.

Result: **82 original = 59 loaded + 23 skipped** (12 pre-existing + 47 added; skip list
70 -> 23).

## Newly ported (47)

All files live in `src/main/resources/data/hbm/recipes/chemical_plant/` as
`chem_<suffix>.json`, matching the existing naming convention. `@N` after a fluid amount is
its original pressure (omitted in JSON when 0).

| recipe | t | HE/t | item inputs | fluid inputs | item outputs | fluid outputs |
| --- | --- | --- | --- | --- | --- | --- |
| `chem.hydrogencoke` | 20 | 400 | 1 any coke (array: `coke_coal`, `coke_lignite`, `coke_petroleum`) | `WATER` 8000 | - | `HYDROGEN` 500 |
| `chem.oxygen` | 20 | 400 | - | `AIR` 8000 | - | `OXYGEN` 500 |
| `chem.xenon` | 300 | 1000 | - | `AIR` 16000 | - | `XENON` 50 |
| `chem.xenonoxy` | 20 | 1000 | - | `AIR` 8000, `OXYGEN` 250 | - | `XENON` 50 |
| `chem.helium3` | 25 | 2000 | 1 `hbm:moon_turf` | - | - | `HELIUM3` 500 |
| `chem.cccentrifuge` | 200 | 100 | - | `CHLOROCALCITE_CLEANED` 500, `SULFURIC_ACID` 8000 | - | `POTASSIUM_CHLORIDE` 250, `CALCIUM_CHLORIDE` 250 |
| `chem.ethanol` | 50 | 100 | 10 `minecraft:sugar` | - | - | `ETHANOL` 1000 |
| `chem.biogas` | 60 | 100 | 16 `hbm:biomass` | `AIR` 4000 | - | `BIOGAS` 2000 |
| `chem.biofuel` | 60 | 100 | - | `BIOGAS` 1500, `ETHANOL` 250 | - | `BIOFUEL` 1000 |
| `chem.reoil` | 40 | 100 | - | `SMEAR` 1000 | - | `RECLAIMED` 800 |
| `chem.gasoline` | 40 | 100 | - | `NAPHTHA` 1000 | - | `GASOLINE` 800 |
| `chem.coallube` | 40 | 100 | - | `COALCREOSOTE` 1000 | - | `LUBRICANT` 1000 |
| `chem.heavylube` | 40 | 100 | - | `HEAVYOIL` 2000 | - | `LUBRICANT` 1000 |
| `chem.cobble` | 20 | 100 | - | `WATER` 1000, `LAVA` 25 | 1 `minecraft:cobblestone` | - |
| `chem.stone` | 60 | 500 | - | `WATER` 1000, `LAVA` 25, `AIR` 4000 | 1 `minecraft:stone` | - |
| `chem.obsidian` | 60 | 500 | - | `WATER` 1000, `LAVA` 500, `AIR` 4000 | 1 `minecraft:obsidian` | - |
| `chem.desh` | 100 | 100 | 1 `hbm:powder_desh_mix` | `LIGHTOIL` 200, `MERCURY` 200 | 1 `hbm:ingot_desh` | - |
| `chem.deshcracked` | 100 | 100 | 1 `hbm:powder_desh_mix` | `LIGHTOIL_CRACK` 500@1, `MERCURY` 100 | 1 `hbm:ingot_desh` | - |
| `chem.polymer` | 100 | 100 | 2 `#forge:dusts/coal`, 1 `#forge:dusts/fluorite` | `PETROLEUM` 1000@1 | 4 `hbm:ingot_polymer` | - |
| `chem.bakelite` | 100 | 100 | - | `AROMATICS` 500@1, `PETROLEUM` 500@1 | 1 `hbm:ingot_bakelite` | - |
| `chem.rubber` | 100 | 200 | 1 `#forge:dusts/sulfur` | `UNSATURATEDS` 500@2 | 2 `hbm:ingot_rubber` | - |
| `chem.hardplastic` | 100 | 1000 | - | `XYLENE` 500@2, `PHOSGENE` 500@2 | 1 `hbm:ingot_pc` | - |
| `chem.pvc` | 100 | 1000 | 1 `hbm:powder_cadmium` | `UNSATURATEDS` 250@2, `CHLORINE` 250@2 | 2 `hbm:ingot_pvc` | - |
| `chem.kevlar` | 60 | 300 | - | `AROMATICS` 200, `NITRIC_ACID` 100, `PHOSGENE` 100 | 4 `hbm:plate_kevlar` | - |
| `chem.epearl` | 100 | 300 | 1 `hbm:powder_diamond` | `XPJUICE` 500 | - | `ENDERJUICE` 100 |
| `chem.meatprocessing` | 200 | 200 | 3 glyphid meat (array: `glyphid_meat`, `glyphid_meat_grilled`) | `WATER` 1000 | 4 `hbm:sulfur`, 3 `hbm:niter` | `SALIENT` 250 |
| `chem.rustysteel` | 40 | 100 | 8 `hbm:deco_steel` | `WATER` 1000 | 8 `hbm:deco_rusty_steel` | - |
| `chem.biosolidfuel` | 40 | 100 | 4 `hbm:biomass_compressed` | - | 1 `hbm:solid_fuel` | - |
| `chem.biooilsolidfuel` | 40 | 100 | 2 `hbm:biomass_compressed` | `HEATINGOIL` 100 | 1 `hbm:solid_fuel` | - |
| `chem.oilelectrodes` | 600 | 100 | - | `HEATINGOIL` 4000 | 1 `hbm:arc_electrode` | - |
| `chem.lubeelectrodes` | 600 | 100 | - | `LUBRICANT` 8000 | 1 `hbm:arc_electrode` | - |
| `chem.sulfuricacid` | 50 | 100 | 1 `#forge:dusts/sulfur` | `PEROXIDE` 1000, `WATER` 1000 | - | `SULFURIC_ACID` 2000 |
| `chem.nitricacid` | 50 | 100 | 1 `#forge:dusts/saltpeter` | `SULFURIC_ACID` 500 | - | `NITRIC_ACID` 1000 |
| `chem.birkeland` | 200 | 5000 | - | `AIR` 8000, `WATER` 2000 | - | `NITRIC_ACID` 1000 |
| `chem.schrabidic` | 60 | 5000 | 1 `hbm:pellet_charged` | `SAS3` 2000, `PEROXIDE` 2000 | - | `SCHRABIDIC` 2000 |
| `chem.schrabidate` | 150 | 5000 | 1 `hbm:powder_iron` | `SCHRABIDIC` 250 | 1 `hbm:powder_schrabidate` | - |
| `chem.cordite` | 40 | 100 | 2 `#forge:dusts/saltpeter`, 2 `hbm:powder_sawdust` | `GAS` 200 | 4 `hbm:cordite` | - |
| `chem.rocketfuel` | 200 | 100 | 2 `hbm:solid_fuel` | `PETROLEUM` 200@1, `NITRIC_ACID` 100 | 4 `hbm:rocket_fuel` | - |
| `chem.dynamite` | 50 | 100 | 1 `minecraft:sugar`, 1 `#forge:dusts/saltpeter`, 1 `#forge:sand` | - | 2 `hbm:ball_dynamite` | - |
| `chem.tnt` | 100 | 1000 | 1 `#forge:dusts/saltpeter` | `AROMATICS` 500@1 | 4 `hbm:ball_tnt` | - |
| `chem.tatb` | 50 | 5000 | 1 `hbm:ball_tnt` | `SOURGAS` 200@1, `NITRIC_ACID` 10 | 1 `hbm:ball_tatb` | - |
| `chem.napalm` | 40 | 100 | 1 `hbm:canister_empty` | `GASOLINE` 100, `AROMATICS` 50 | 1 `hbm:canister_napalm` | - |
| `chem.laminate` | 20 | 100 | 1 `#forge:glass`, 4 `#forge:bolts/steel` | `XYLENE` 50, `PHOSGENE` 50 | 1 `hbm:reinforced_laminate` | - |
| `chem.sas3` | 200 | 5000 | 1 `hbm:powder_schrabidium`, 2 `#forge:dusts/sulfur` | `PEROXIDE` 2000 | - | `SAS3` 1000 |
| `chem.balefire` | 100 | 10000 | 1 `hbm:egg_balefire_shard` | `KEROSENE` 6000 | 1 `hbm:powder_balefire` | `BALEFIRE` 8000 |
| `chem.dhc` | 400 | 500 | - | `DEUTERIUM` 500, `REFORMGAS` 250, `SYNGAS` 250 | - | `DHC` 500 |
| `chem.osmiridiumdeath` | 240 | 1000 | 1 `hbm:powder_paleogenite`, 8 `#forge:dusts/fluorite`, 4 `hbm:nugget_bismuth` | `PEROXIDE` 1000@5 | - | `DEATH` 1000 |

## Remaining skipped (23)

| recipe | blocker(s) in the current port |
| --- | --- |
| `chem.ticl4` | `ILMENITE.ingot()` is `chunk_ore` meta ILMENITE; `chunk_ore` is not registered |
| `chem.tarsand` | `ANY_TAR.any()` needs all four tar subtypes; the port has only the crude `hbm:oil_tar` item without metadata/tag (`ChemicalPlantAudit2GameTests` also pins this entry as skipped) |
| `chem.tel` | `ANY_TAR.any()`; `fuel_additive` ANTIKNOCK not registered |
| `chem.deicer` | `fuel_additive` DEICER not registered |
| `chem.concrete` | `powder_cement` not registered |
| `chem.concreteasbestos` | `powder_cement` not registered |
| `chem.ducrete` | `powder_cement` not registered (FERRO ingot tag exists) |
| `chem.liquidconk` | `powder_cement` not registered (`CONCRETE` fluid now exists) |
| `chem.batterylead` | `battery_pack` not registered |
| `chem.batterylithium` | `battery_pack` not registered |
| `chem.batterysodium` | `battery_pack` not registered |
| `chem.batteryschrabidium` | `battery_pack` not registered (and no bismoid-bronze cast plate) |
| `chem.batteryquantum` | `battery_pack`, BSCCO dense wire not registered |
| `chem.lightconstruction` | `part_generic` ALCLAD not registered |
| `chem.carboncarbon` | `part_generic` ALCLAD not registered (coke and both fluids now exist) |
| `chem.meth` | `chocolate` not registered |
| `chem.c4` | `ingot_c4` not registered |
| `chem.polarized` | `part_generic` GLASS_POLARIZED not registered |
| `chem.agar` | `bacteria` not registered |
| `chem.anthraxrecycling` | `bacteria` not registered |
| `chem.growinertanthrax` | `bacteria` not registered |
| `chem.growmutatedanthrax` | `bacteria` not registered |
| `chem.mutateanthrax` | `bacteria` not registered |

## Ore-dictionary mapping notes

Where a Forge item tag exists in the port, the recipe uses it (`forge:dusts/coal`,
`forge:dusts/fluorite`, `forge:dusts/sulfur`, `forge:dusts/saltpeter`, `forge:bolts/steel`,
the Forge built-in `forge:sand` and `forge:glass`). Where the original ore-dictionary name has
no Forge tag in the port but resolves to existing port items, the concrete item(s) are used,
following the cyclotron/PUREX convention ("plain id is the single item HBM registered under
that ore name"):

* `ANY_COKE.gem()` -> item array `[hbm:coke_coal, hbm:coke_lignite, hbm:coke_petroleum]`.
* `KEY_GLYPHID_MEAT` -> item array `[hbm:glyphid_meat, hbm:glyphid_meat_grilled]`.
* `CD.dust()` -> `hbm:powder_cadmium`; `DIAMOND.dust()` -> `hbm:powder_diamond`;
  `IRON.dust()` -> `hbm:powder_iron`; `SA326.dust()` -> `hbm:powder_schrabidium`.

## Config-default variants

The JSON uses the original default branches:

* `GeneralConfig.enable528PressurizedRecipes = true` (default): `polymer` `PETROLEUM` 1000@1;
  `bakelite` `AROMATICS` 500@1 + `PETROLEUM` 500@1; `rubber` `UNSATURATEDS` 500@2;
  `hardplastic` `XYLENE` 500@2 + `PHOSGENE` 500@2; `pvc` `UNSATURATEDS` 250@2 + `CHLORINE` 250@2;
  `kevlar` uses `PHOSGENE` 100 (not `CHLORINE`); `rocketfuel` `PETROLEUM` 200@1;
  `tnt` `AROMATICS` 500@1.
* `GeneralConfig.enableLBSM = false` (default, and forced off in 528 mode):
  `desh` uses `LIGHTOIL` 200 + `MERCURY` 200; `deshcracked` uses `LIGHTOIL_CRACK` 500@1 +
  `MERCURY` 100; `cordite` uses `GAS` 200.
* Unconditional original pressure values kept: `tatb` `SOURGAS` 200@1;
  `osmiridiumdeath` `PEROXIDE` 1000@5.

## Deviations

1. **Blueprint pools omitted.** The original `.setPools(...)` calls on `chem.xenonoxy`
   (`alt.xenonoxy`), `chem.coallube`/`chem.heavylube` (`alt.lube`), `chem.stone`/`chem.obsidian`
   (`discover.stone`), `chem.biosolidfuel`/`chem.biooilsolidfuel` (`alt.biosolidfuel`),
   `chem.oilelectrodes`/`chem.lubeelectrodes` (`alt.electrodes`) and `chem.birkeland`
   (`alt.birkeland`) are not written to the JSON (`pool` absent, i.e. `null`). This matches the
   pre-existing `chem.aggregate` port (whose original `discover.stone` pool was already omitted)
   and the existing port tests that require every loaded recipe to have `pool == null`.
2. **Multi-item ore-dictionary ingredient arrays.** `hydrogencoke`, `meatprocessing` use a JSON
   ingredient array (the same format already used by the assembly recipes). Ingredients remain
   positional as in the original.
3. **Extra exact-count test update.** `ChemFactoryGameTests.java` line 118 also asserted
   `ChemicalPlantRecipes.all(...).size() != 12`; it was updated to `59` (same line, message
   updated) because the chemical factory shares the `hbm:chemical_plant` recipe set and the build
   cannot pass otherwise. No other factory assertions were changed.
4. **Skip-probe names refreshed.** In `ChemicalPlantGameTests.skippedRecipesAreAbsent` the
   negative id probe moved from `chem_nitricacid` (now ported) to `chem_tarsand`. In
   `Uf6GameTests.portedAndSkippedProbesStayCorrect` the skipped probes moved from the now-ported
   `chem.sas3`, `chem.balefire`, `chem.dhc` to still-skipped `chem.c4`, `chem.polarized`,
   `chem.concrete` (id probe `chem_c4`). `ChemicalPlantAudit2GameTests` was left untouched and
   still passes because `chem.tarsand` and `chem.concrete` remain skipped.

## Changed files and lines

* 47 new files in `port-1.20.1/src/main/resources/data/hbm/recipes/chemical_plant/`
  (`chem_*` JSON; 12 pre-existing remain unchanged, 59 total).
* `port-1.20.1/src/main/java/com/hbm/port/machine/chemical/ChemicalPlantRecipes.java`
  lines 59-65: `SKIPPED_NAMES` reduced from 70 to 23 entries.
* `port-1.20.1/src/main/java/com/hbm/port/machine/chemical/ChemicalPlantGameTests.java`
  line 38 (javadoc counts 59/23), lines 487-489 (`59` loaded, `23` skip list), line 499
  (negative id probe `chem_tarsand`), lines 502-505 (comment and `available(null)` count `59`).
* `port-1.20.1/src/main/java/com/hbm/port/material/uf6/Uf6GameTests.java`
  line 118 (`59` loaded), lines 248-249 (`23` skip list), line 261 (skip probes), line 266
  (`chem_c4` id probe), lines 269-270 (comment).
* `port-1.20.1/src/main/java/com/hbm/port/machine/chemfactory/ChemFactoryGameTests.java`
  lines 118-119 (shared recipe count `59`).
* `port-1.20.1/merge/chemplant3/NOTES.md`, `port-1.20.1/merge/chemplant3/TEST_OUTPUT.txt`.

No commit was created.

## Verification

Command (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 1460 required tests passed :)` and `BUILD SUCCESSFUL in 5m 38s`
(1460 pre-existing tests, no tests added). Tail saved in `TEST_OUTPUT.txt`.
