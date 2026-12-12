# Chemical plant recipe audit 2 (chem2)

Source: `src/main/java/com/hbm/inventory/recipes/ChemicalPlantRecipes.java` (all 82 defaults).
Target: `port-1.20.1`, JSON schema `hbm:chemical_plant` (`ChemicalPlantRecipe`).

This audit re-checked all 76 entries that were still on `ChemicalPlantRecipes.SKIPPED_NAMES`
after the coltan integration. Every item id/ore-dict tag and every fluid id was compared against
the ported registry; an entry was ported only when the complete original input and output set
(item + fluid, with the original counts, amounts, pressure, duration, power and chance) exists.
Nothing was added or substituted: no new item, block, machine, fluid or tag was introduced.

## Newly ported (1)

### `chem.asphalt` -> `data/hbm/recipes/chemical_plant/chem_asphalt.json`

| field | original `ChemicalPlantRecipes` | port |
| --- | --- | --- |
| duration / power | `setup(100, 100)` | `100` ticks / `100` HE/t |
| item input 1 | `ComparableStack(Blocks.gravel, 2)` | `minecraft:gravel` x2 |
| item input 2 | `OreDictStack(KEY_SAND, 6)` | `forge:sand` x6 |
| fluid input | `BITUMEN 1,000` (pressure 0) | `BITUMEN 1,000` (pressure 0) |
| item output | `ItemStack(ModBlocks.asphalt, 16)` | `hbm:asphalt` x16 |
| fluid output | none | none |
| pool / icon | none | none (`pool` absent) |

`KEY_SAND` (`"sand"`) is already mapped to `forge:sand` by the port's blast furnace recipes
(`blast_steel_from_dust/ingot/ore.json`), and the Forge tag resolves to `minecraft:sand` and
`minecraft:red_sand`, i.e. the two 1.7.10 sand variants. `hbm:asphalt` is the ported
`Deco2Registration.ASPHALT` block item.

## Remaining skipped (75)

A blocker listed here means the id/tag/fluid does not exist in the port at all. Recipes whose
inputs exist but whose output is missing are listed with the missing output only.

| # | original id | blocker(s) |
| --- | --- | --- |
| 1 | `chem.hydrogencoke` | item `gemAnyCoke` (no coke item/tag) |
| 2 | `chem.oxygen` | fluid `AIR` |
| 3 | `chem.xenon` | fluid `AIR`; fluid `XENON` |
| 4 | `chem.xenonoxy` | fluid `AIR`; fluid `XENON` |
| 5 | `chem.helium3` | block `moon_turf`; fluid `HELIUM3` |
| 6 | `chem.co2` | fluid `CARBONDIOXIDE` |
| 7 | `chem.perfluoromethyl` | fluid `PERFLUOROMETHYL` |
| 8 | `chem.cccentrifuge` | fluids `CHLOROCALCITE_CLEANED`, `SULFURIC_ACID`, `POTASSIUM_CHLORIDE`, `CALCIUM_CHLORIDE` |
| 9 | `chem.ticl4` | item `ILMENITE` ingot; fluid `CHLORINE`; fluid `TITANIUM_TETRACHLORIDE` |
| 10 | `chem.ethanol` | fluid `ETHANOL` |
| 11 | `chem.biogas` | item `biomass`; fluid `AIR`; fluid `BIOGAS` |
| 12 | `chem.biofuel` | fluids `BIOGAS`, `ETHANOL`, `BIOFUEL` |
| 13 | `chem.reoil` | fluid `RECLAIMED` |
| 14 | `chem.gasoline` | fluid `GASOLINE` |
| 15 | `chem.coallube` | fluid `COALCREOSOTE`; fluid `LUBRICANT` |
| 16 | `chem.heavylube` | fluid `LUBRICANT` |
| 17 | `chem.tarsand` | item `anyTar` (only crude `hbm:oil_tar` exists and it carries no `anyTar` tag; `SteelFurnaceEntity` documents the same gap) |
| 18 | `chem.tel` | item `anyTar`; item `fuel_additive` ANTIKNOCK (`EnumFuelAdditive.ANTIKNOCK`) |
| 19 | `chem.deicer` | item `fuel_additive` DEICER (`EnumFuelAdditive.DEICER`) |
| 20 | `chem.cobble` | fluid `LAVA` |
| 21 | `chem.stone` | fluids `LAVA`, `AIR` |
| 22 | `chem.obsidian` | fluids `LAVA`, `AIR` |
| 23 | `chem.concrete` | item `powder_cement` |
| 24 | `chem.concreteasbestos` | item `powder_cement` |
| 25 | `chem.ducrete` | item `powder_cement`; item `FERRO` ingot |
| 26 | `chem.liquidconk` | item `powder_cement`; fluid `CONCRETE` |
| 27 | `chem.batterylead` | fluid `SULFURIC_ACID`; item `battery_pack` |
| 28 | `chem.batterylithium` | item `LI` dust; item `AnyPlastic` ingot; item `battery_pack` |
| 29 | `chem.batterysodium` | item `NA` dust; item `IRON` dust; item `AnyHardPlastic` ingot; item `battery_pack` |
| 30 | `chem.batteryschrabidium` | item `SA326` dust; item `AnyBismoidBronze` cast plate; fluid `HELIUM4`; item `battery_pack` |
| 31 | `chem.batteryquantum` | item `BSCCO` dense wire; item `pellet_charged`; item `ingot_cft`; fluids `PERFLUOROMETHYL_COLD`, `PERFLUOROMETHYL`; item `battery_pack` |
| 32 | `chem.desh` | item `powder_desh_mix`; item `ingot_desh`; fluid `MERCURY` (non-LBSM default variant) |
| 33 | `chem.deshcracked` | item `powder_desh_mix`; item `ingot_desh`; fluid `LIGHTOIL_CRACK`; fluid `MERCURY` |
| 34 | `chem.polymer` | item `ingot_polymer` (inputs `COAL` dust, `F` dust, `PETROLEUM` exist) |
| 35 | `chem.bakelite` | item `ingot_bakelite` (fluids `AROMATICS`, `PETROLEUM` exist) |
| 36 | `chem.rubber` | item `ingot_rubber` (item `S` dust, fluid `UNSATURATEDS` exist) |
| 37 | `chem.hardplastic` | fluids `XYLENE`, `PHOSGENE`; item `ingot_pc` |
| 38 | `chem.pvc` | item `CD` dust; fluid `CHLORINE`; item `ingot_pvc` |
| 39 | `chem.kevlar` | fluid `CHLORINE` (or `PHOSGENE`); item `plate_kevlar` |
| 40 | `chem.lightconstruction` | item `DURA` plate; fluids `XYLENE`, `PHOSGENE`, `SOURGAS`; item `part_generic` ALCLAD |
| 41 | `chem.carboncarbon` | item `gemAnyCoke`; fluids `HEAVYOIL_VACUUM`, `SYNGAS`; item `part_generic` ALCLAD |
| 42 | `chem.meth` | fluid `LUBRICANT`; item `chocolate` |
| 43 | `chem.epearl` | item `DIAMOND` dust; fluids `XPJUICE`, `ENDERJUICE` |
| 44 | `chem.meatprocessing` | item `KEY_GLYPHID_MEAT`; fluid `SALIENT` |
| 45 | `chem.rustysteel` | blocks `deco_steel`, `deco_rusty_steel` |
| 46 | `chem.biosolidfuel` | items `biomass_compressed`, `solid_fuel` |
| 47 | `chem.biooilsolidfuel` | items `biomass_compressed`, `solid_fuel`; fluid `HEATINGOIL` |
| 48 | `chem.oilelectrodes` | fluid `HEATINGOIL`; item `arc_electrode` |
| 49 | `chem.lubeelectrodes` | fluid `LUBRICANT`; item `arc_electrode` |
| 50 | `chem.sulfuricacid` | fluid `SULFURIC_ACID` (S dust, `PEROXIDE`, `WATER` exist) |
| 51 | `chem.nitricacid` | fluid `SULFURIC_ACID` (`NITRIC_ACID` output exists) |
| 52 | `chem.birkeland` | fluid `AIR` |
| 53 | `chem.schrabidic` | item `pellet_charged`; fluids `SAS3`, `SCHRABIDIC` |
| 54 | `chem.schrabidate` | item `IRON` dust; fluid `SCHRABIDIC`; item `powder_schrabidate` |
| 55 | `chem.cordite` | item `cordite` (KNO dust, sawdust, `GAS` exist) |
| 56 | `chem.rocketfuel` | item `solid_fuel`; item `rocket_fuel` |
| 57 | `chem.dynamite` | item `ball_dynamite` (sugar, KNO dust, sand exist) |
| 58 | `chem.tnt` | item `ball_tnt` (KNO dust, `AROMATICS` exist) |
| 59 | `chem.tatb` | item `ball_tnt`; fluid `SOURGAS`; item `ball_tatb` |
| 60 | `chem.c4` | item `ingot_c4` (KNO dust, `UNSATURATEDS` exist) |
| 61 | `chem.napalm` | fluid `GASOLINE`; item `canister_napalm` (empty canister, `AROMATICS` exist) |
| 62 | `chem.laminate` | fluids `XYLENE`, `PHOSGENE` (`reinforced_laminate` and steel bolts exist) |
| 63 | `chem.polarized` | item `part_generic` GLASS_POLARIZED (`PETROLEUM`, `forge:glass_panes` exist) |
| 64 | `chem.yellowcake` | item `powder_yellowcake`; tag `forge:billets/uranium` (no billets tag tree) |
| 65 | `chem.uf6` | item `powder_yellowcake`; fluid `UF6` |
| 66 | `chem.puf6` | fluid `PUF6` (PU dust, F dust, `WATER` exist) |
| 67 | `chem.sas3` | item `SA326` dust; fluid `SAS3` |
| 68 | `chem.balefire` | items `egg_balefire_shard`, `powder_balefire`; fluid `BALEFIRE` (`KEROSENE` exists) |
| 69 | `chem.dhc` | fluids `DEUTERIUM`, `REFORMGAS`, `SYNGAS`, `DHC` |
| 70 | `chem.agar` | fluid `SALIENT`; item `bacteria` |
| 71 | `chem.anthraxrecycling` | fluid `SALIENT`; item `bacteria` |
| 72 | `chem.growinertanthrax` | item `bacteria` |
| 73 | `chem.growmutatedanthrax` | item `bacteria` |
| 74 | `chem.mutateanthrax` | item `bacteria`; item `nuclear_waste_tiny` (`CO60` nugget exists) |
| 75 | `chem.osmiridiumdeath` | item `powder_paleogenite`; fluid `DEATH` (F dust, bismuth nugget, `PEROXIDE` exist) |

After this audit: 7 loaded recipes (`chem.hydrogen`, `chem.aggregate`, the three coltan entries,
`chem.peroxide`, `chem.asphalt`) and 75 skipped entries.

## Tests

* `ChemicalPlantGameTests`: recipe count 6 -> 7, skip list 76 -> 75, javadoc updated.
* New `com.hbm.port.recipe.ChemicalPlantAudit2GameTests`:
  * `portedRecipesKeepExactValues` validates `chem.asphalt` against the table above: id, name,
    duration, power, both item inputs (ids resolved from `forge:sand` and their counts), the
    `BITUMEN` fluid input, the asphalt item output and the empty fluid output/pool.
  * `representativeSkippedRecipesStayAbsent` asserts `chem.tarsand` (closest skipped entry, only
    the `anyTar` input missing) and `chem.concrete` stay out of the recipe manager and on
    `SKIPPED_NAMES`, while `chem.asphalt` left the skip list.
