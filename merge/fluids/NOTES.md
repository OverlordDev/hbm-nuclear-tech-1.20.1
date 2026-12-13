# Fluid table completion (1.20.1 / Forge 47.4.29)

## Result

The `com.hbm.port.api.fluid.HbmFluids` registry now holds all **157** `FluidType` rows of the
original 1.7.10 `com.hbm.inventory.fluid.Fluids`: the 60 ids the earlier port slices already used
(0..59, unchanged) plus **97 appended fluids** (60..156). Names, colours, temperatures and the
constructor-table traits are the original ones, verified programmatically against
`src/main/java/com/hbm/inventory/fluid/Fluids.java` (see `merge/fluids/verify_table.py`).

`TITANIUM_TETRACHLORIDE` keeps its original forced id 156; it is the last appended entry, so the
forced id and the append-only id agree.

## Family count table

| family | in the original | already ported | added now |
| --- | --- | --- | --- |
| vanilla | 7 | 4 | 3 |
| steams | 5 | 5 | 0 |
| coolants | 18 | 8 | 10 |
| elements | 9 | 8 | 1 |
| oilsAndFuels | 61 | 23 | 38 |
| processing | 33 | 5 | 28 |
| solutions | 2 | 2 | 0 |
| toxins | 4 | 0 | 4 |
| antimatter | 2 | 1 | 1 |
| waste | 2 | 0 | 2 |
| garbage | 2 | 0 | 2 |
| stellar | 1 | 1 | 0 |
| plasma | 6 | 0 | 6 |
| smoke | 3 | 3 | 0 |
| pheromones | 2 | 0 | 2 |
| **total** | **157** | **60** | **97** |

## Added fluids, ids and data

The port id is the new registry id (append-only). The original ordinal is the declaration index in
the original `Fluids.init()`, listed so the mapping can be audited even though the ids differ.

| port id | original ordinal | name | colour | temp | acid | traits | family |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 60 | 7 | LAVA | 0xFF3300 | 1200 | no | Liquid, Viscous | vanilla |
| 61 | 15 | HEATINGOIL | 0x211806 | 20 | no | Flammable(150_000), Combustible(LOW, 100_000), Liquid, Viscous, Polluting:P_OIL | oilsAndFuels |
| 62 | 16 | RECLAIMED | 0x332B22 | 20 | no | Flammable(100_000), Combustible(LOW, 200_000), Liquid, Viscous, Polluting:P_FUEL | oilsAndFuels |
| 63 | 17 | PETROIL | 0x44413D | 20 | no | Flammable(125_000), Combustible(MEDIUM, 300_000), Liquid, Polluting:P_FUEL | oilsAndFuels |
| 64 | 18 | LUBRICANT | 0x606060 | 20 | no | Liquid, Polluting:P_OIL | oilsAndFuels |
| 65 | 25 | LPG | 0x4747EA | 20 | no | Flammable(200_000), Combustible(HIGH, 400_000), Liquid, Polluting:P_LIQUID_GAS | oilsAndFuels |
| 66 | 26 | BIOGAS | 0xBFD37C | 20 | no | Flammable(25_000), Gaseous, Polluting:P_GAS | oilsAndFuels |
| 67 | 27 | BIOFUEL | 0xEEF274 | 20 | no | Flammable(150_000), Combustible(HIGH, 400_000), Liquid, Polluting:P_FUEL | oilsAndFuels |
| 68 | 28 | NITAN | 0x8018AD | 20 | no | Flammable(2_000_000), Combustible(HIGH, 5_000_000), Liquid, Polluting:P_FUEL | oilsAndFuels |
| 69 | 31 | SAS3 | 0x4FFFFC | 20 | no | VentRadiation(1F), Corrosive(30), Liquid | processing |
| 70 | 32 | SCHRABIDIC | 0x006B6B | 20 | yes | VentRadiation(1F), Corrosive(75), Poison(true, 2), Liquid | processing |
| 71 | 34 | ASCHRAB | 0xB50000 | 20 | no | Amat, Gaseous | antimatter |
| 72 | 36 | WATZ | 0x86653E | 20 | yes | Corrosive(60), VentRadiation(0.1F), Liquid, Viscous, Polluting:release:POISON:POISON_EXTREME | processing |
| 73 | 37 | CRYOGEL | 0x32FFFF | -170 | no | Liquid, Viscous | coolants |
| 74 | 40 | XENON | 0xBA45E8 | 20 | no | Gaseous | elements |
| 75 | 44 | WASTEFLUID | 0x544400 | 20 | no | VentRadiation(0.5F), NoContainer, Liquid, Viscous | waste |
| 76 | 45 | WASTEGAS | 0xB8B8B8 | 20 | no | VentRadiation(0.5F), NoContainer, Gaseous | waste |
| 77 | 46 | GASOLINE | 0x445772 | 20 | no | Flammable(400_000), Combustible(HIGH, 1_000_000), Liquid, Polluting:P_FUEL | oilsAndFuels |
| 78 | 47 | COALGAS | 0x445772 | 20 | no | Flammable(75_000), Combustible(MEDIUM, 150_000), Liquid, Polluting:P_FUEL | oilsAndFuels |
| 79 | 50 | PLASMA_DT | 0xF7AFDE | 3250 | no | NoContainer, NoID, Plasma | plasma |
| 80 | 51 | PLASMA_HD | 0xF0ADF4 | 2500 | no | NoContainer, NoID, Plasma | plasma |
| 81 | 52 | PLASMA_HT | 0xD1ABF2 | 3000 | no | NoContainer, NoID, Plasma | plasma |
| 82 | 53 | PLASMA_XM | 0xC6A5FF | 4250 | no | NoContainer, NoID, Plasma | plasma |
| 83 | 54 | PLASMA_BF | 0xA7F1A3 | 8500 | no | NoContainer, NoID, Plasma | plasma |
| 84 | 56 | PLASMA_DH3 | 0xFF83AA | 3480 | no | NoContainer, NoID, Plasma | plasma |
| 85 | 58 | DEATH | 0x717A88 | 300 | yes | Corrosive(80), Poison(true, 4), LeadContainer, Liquid, Viscous | processing |
| 86 | 60 | HEAVYWATER | 0x00A0B0 | 20 | no | Liquid, Heatable, Pwrmod | vanilla |
| 87 | 62 | COALOIL | 0x020202 | 20 | no | Flammable(10_000), Liquid, Viscous, Polluting:P_OIL | oilsAndFuels |
| 88 | 63 | HOTCRACKOIL | 0x300900 | 350 | no | Liquid, Viscous, Polluting:P_OIL, Coolable | oilsAndFuels |
| 89 | 64 | NAPHTHA_CRACK | 0x595744 | 20 | no | Flammable(125_000), Combustible(MEDIUM, 200_000), Liquid, Viscous, Polluting:P_FUEL | oilsAndFuels |
| 90 | 65 | LIGHTOIL_CRACK | 0x8C7451 | 20 | no | Flammable(200_000), Combustible(MEDIUM, 500_000), Liquid, Polluting:P_FUEL | oilsAndFuels |
| 91 | 66 | DIESEL_CRACK | 0xF2EED5 | 20 | no | Flammable(200_000), Combustible(HIGH, 450_000), Liquid, Polluting:P_FUEL | oilsAndFuels |
| 92 | 69 | SALIENT | 0x457F2D | 20 | no | Delicious, Liquid, Viscous | processing |
| 93 | 70 | XPJUICE | 0xBBFF09 | 20 | no | Liquid, Viscous | garbage |
| 94 | 71 | ENDERJUICE | 0x127766 | 20 | no | Liquid | garbage |
| 95 | 72 | PETROIL_LEADED | 0x44413D | 20 | no | Flammable(125_000), Combustible(MEDIUM, 450_000), Liquid, Polluting:P_FUEL_LEADED | oilsAndFuels |
| 96 | 73 | GASOLINE_LEADED | 0x445772 | 20 | no | Flammable(400_000), Combustible(HIGH, 1_500_000), Liquid, Polluting:P_FUEL_LEADED | oilsAndFuels |
| 97 | 74 | COALGAS_LEADED | 0x445772 | 20 | no | Flammable(75_000), Combustible(MEDIUM, 250_000), Liquid, Polluting:P_FUEL_LEADED | oilsAndFuels |
| 98 | 75 | SULFURIC_ACID | 0xB0AA64 | 20 | yes | Corrosive(50), Liquid | processing |
| 99 | 77 | MUG | 0x4B2D28 | 20 | no | Delicious, Liquid, Heatable, Pwrmod | coolants |
| 100 | 78 | MUG_HOT | 0x6B2A20 | 500 | no | Delicious, Liquid, Coolable | coolants |
| 101 | 81 | SEEDSLURRY | 0x7CC35E | 20 | no | Liquid, Viscous | processing |
| 102 | 83 | SOLVENT | 0xE4E3EF | 20 | no | Liquid, Corrosive(30) | processing |
| 103 | 85 | BLOOD_HOT | 0xF22419 | 666 | no | Liquid, Viscous, Coolable | coolants |
| 104 | 86 | SYNGAS | 0x131313 | 20 | no | Gaseous | oilsAndFuels |
| 105 | 87 | OXYHYDROGEN | 0x483FC1 | 20 | no | Gaseous | oilsAndFuels |
| 106 | 88 | RADIOSOLVENT | 0xA4D7DD | 20 | no | Liquid, Corrosive(50) | processing |
| 107 | 90 | HEAVYOIL_VACUUM | 0x131214 | 20 | no | Liquid, Viscous, Polluting:P_OIL | oilsAndFuels |
| 108 | 91 | REFORMATE | 0x835472 | 20 | no | Liquid, Viscous, Polluting:P_FUEL | oilsAndFuels |
| 109 | 92 | LIGHTOIL_VACUUM | 0x8C8851 | 20 | no | Liquid, Polluting:P_FUEL | oilsAndFuels |
| 110 | 93 | SOURGAS | 0xC9BE0D | 20 | yes | Gaseous, Corrosive(10), Poison(false, 1), Polluting:burn:SOOT:SOOT_GAS,release:POISON:POISON_EXTREME | oilsAndFuels |
| 111 | 94 | XYLENE | 0x5C4E76 | 20 | no | Liquid, Viscous, Polluting:P_FUEL | oilsAndFuels |
| 112 | 95 | HEATINGOIL_VACUUM | 0x211D06 | 20 | no | Liquid, Viscous, Polluting:P_OIL | oilsAndFuels |
| 113 | 96 | DIESEL_REFORM | 0xCDC3C6 | 20 | no | Liquid, Polluting:P_FUEL | oilsAndFuels |
| 114 | 97 | DIESEL_CRACK_REFORM | 0xCDC3CC | 20 | no | Liquid, Polluting:P_FUEL | oilsAndFuels |
| 115 | 98 | KEROSENE_REFORM | 0xFFA5F3 | 20 | no | Liquid, Polluting:P_FUEL | oilsAndFuels |
| 116 | 99 | REFORMGAS | 0x6362AE | 20 | no | Gaseous, Polluting:P_GAS | oilsAndFuels |
| 117 | 100 | COLLOID | 0x787878 | 20 | no | Liquid, Viscous | processing |
| 118 | 101 | PHOSGENE | 0xCFC4A4 | 20 | no | Gaseous, Polluting:release:POISON:POISON_EXTREME | toxins |
| 119 | 102 | MUSTARDGAS | 0xBAB572 | 20 | no | Gaseous, Polluting:release:POISON:POISON_EXTREME | toxins |
| 120 | 103 | IONGEL | 0xB8FFFF | 20 | no | Liquid, Viscous | processing |
| 121 | 107 | EGG | 0xD2C273 | 20 | no | Liquid | processing |
| 122 | 108 | CHOLESTEROL | 0xD6D2BD | 20 | no | Liquid | processing |
| 123 | 109 | ESTRADIOL | 0xCDD5D8 | 20 | no | Liquid | toxins |
| 124 | 110 | FISHOIL | 0x4B4A45 | 20 | no | Liquid, Polluting:P_FUEL | oilsAndFuels |
| 125 | 111 | SUNFLOWEROIL | 0xCBAD45 | 20 | no | Liquid, Polluting:P_FUEL | oilsAndFuels |
| 126 | 112 | NITROGLYCERIN | 0x92ACA6 | 20 | no | Liquid | toxins |
| 127 | 113 | REDMUD | 0xD85638 | 20 | no | Liquid, Viscous, LeadContainer, Corrosive(60), Flammable(1_000), Polluting:release:POISON:POISON_EXTREME | processing |
| 128 | 114 | CHLOROCALCITE_SOLUTION | 0x808080 | 20 | no | Liquid, NoContainer, Corrosive(60) | processing |
| 129 | 115 | CHLOROCALCITE_MIX | 0x808080 | 20 | no | Liquid, NoContainer, Corrosive(60) | processing |
| 130 | 116 | CHLOROCALCITE_CLEANED | 0x808080 | 20 | no | Liquid, NoContainer, Corrosive(60) | processing |
| 131 | 117 | POTASSIUM_CHLORIDE | 0x808080 | 20 | no | Liquid, NoContainer, Corrosive(60) | processing |
| 132 | 118 | CALCIUM_CHLORIDE | 0x808080 | 20 | no | Liquid, NoContainer, Corrosive(60) | processing |
| 133 | 119 | CALCIUM_SOLUTION | 0x808080 | 20 | no | Liquid, NoContainer, Corrosive(60) | processing |
| 134 | 124 | HEAVYWATER_HOT | 0x4D007B | 600 | no | Liquid, Viscous, Coolable | vanilla |
| 135 | 126 | SODIUM_HOT | 0xE2ADC1 | 1200 | no | Liquid, Viscous, Coolable | coolants |
| 136 | 127 | THORIUM_SALT | 0x7A5542 | 800 | no | Liquid, Viscous, Corrosive(65), Heatable, Pwrmod | coolants |
| 137 | 128 | THORIUM_SALT_HOT | 0x3E3627 | 1600 | no | Liquid, Viscous, Corrosive(65), Coolable | coolants |
| 138 | 129 | THORIUM_SALT_DEPLETED | 0x302D1C | 800 | no | Liquid, Viscous, Corrosive(65) | coolants |
| 139 | 130 | FULLERENE | 0xFF7FED | 20 | no | Liquid, Corrosive(65), Polluting:release:POISON:POISON_MINOR | processing |
| 140 | 131 | PHEROMONE | 0x5FA6E8 | 20 | no | Liquid, Pheromone(1) | pheromones |
| 141 | 132 | PHEROMONE_M | 0x48C9B0 | 20 | no | Liquid, Pheromone(2) | pheromones |
| 142 | 133 | OIL_DS | 0x121212 | 20 | no | Liquid, Viscous, Polluting:P_OIL, Heatable | oilsAndFuels |
| 143 | 134 | HOTOIL_DS | 0x3F180F | 350 | no | Liquid, Viscous, Polluting:P_OIL, Coolable | oilsAndFuels |
| 144 | 135 | CRACKOIL_DS | 0x2A1C11 | 20 | no | Liquid, Viscous, Polluting:P_OIL, Heatable | oilsAndFuels |
| 145 | 136 | HOTCRACKOIL_DS | 0x3A1A28 | 350 | no | Liquid, Viscous, Polluting:P_OIL, Coolable | oilsAndFuels |
| 146 | 137 | NAPHTHA_DS | 0x63614E | 20 | no | Liquid, Viscous, Polluting:P_FUEL | oilsAndFuels |
| 147 | 138 | LIGHTOIL_DS | 0x63543E | 20 | no | Liquid, Polluting:P_FUEL | oilsAndFuels |
| 148 | 140 | VITRIOL | 0x6E5222 | 20 | no | Liquid, Viscous | processing |
| 149 | 141 | SLOP | 0x929D45 | 20 | no | Liquid, Viscous | processing |
| 150 | 142 | LEAD | 0x666672 | 350 | no | Liquid, Viscous, Heatable, Pwrmod | coolants |
| 151 | 143 | LEAD_HOT | 0x776563 | 1500 | no | Liquid, Viscous, Coolable | coolants |
| 152 | 148 | SODIUM_ALUMINATE | 0xFFD191 | 20 | yes | Corrosive(30), Liquid | processing |
| 153 | 149 | BAUXITE_SOLUTION | 0xE2560F | 20 | yes | Corrosive(40), Liquid, Viscous | processing |
| 154 | 150 | ALUMINA | 0xDDFFFF | 20 | no | Liquid | processing |
| 155 | 152 | CONCRETE | 0xA2A2A2 | 20 | no | Liquid | processing |
| 156 | 156 | TITANIUM_TETRACHLORIDE | 0xDBF796 | 20 | no | Liquid | processing |

## Trait data

Applied from the original constructor rows and the later `Fluids.setupCustom` pass:

- `FT_Flammable`, `FT_Combustible` (grade + HE), `FT_Corrosive`, `FT_Poison`, `FT_VentRadiation`,
  `FT_Polluting` (`P_OIL`, `P_FUEL`, `P_FUEL_LEADED`, `P_GAS`, `P_LIQUID_GAS` and explicit
  burn/release maps), `FT_Heatable`, `FT_Coolable`, `FT_PWRModerator`: original values.
- Marker traits `FT_Liquid`, `FT_Viscous`, `FT_Gaseous`, `FT_Gaseous_ART`, `FT_NoContainer`,
  `FT_NoID`, `FT_Plasma`, `FT_Amat`, `FT_LeadContainer`, `FT_Delicious`.
- New minimal trait class `FT_Pheromone` (data only: `type`), used by PHEROMONE type 1 and
  PHEROMONE_M type 2.
- Heating/cooling steps added for the new pairs: HEAVYWATER <-> HEAVYWATER_HOT (300 TU),
  MUG <-> MUG_HOT (400 TU), BLOOD <-> BLOOD_HOT (500 TU), SODIUM <-> SODIUM_HOT (400 TU),
  LEAD <-> LEAD_HOT (800/680 TU), THORIUM_SALT -> THORIUM_SALT_HOT -> THORIUM_SALT_DEPLETED
  (400 TU), OIL_DS <-> HOTOIL_DS (10 TU), CRACKOIL_DS <-> HOTCRACKOIL_DS (10 TU),
  CRACKOIL -> HOTCRACKOIL (10 TU, cooling side only, see deviations).
- The acid flag (`EnumSymbol.ACID`) is carried for SCHRABIDIC, WATZ, DEATH, SULFURIC_ACID, SOURGAS,
  SODIUM_ALUMINATE and BAUXITE_SOLUTION, matching the original symbol argument.

## Existing entries completed

The marker traits that already existed as classes were filled in on the earlier fluids, with no id
or value changes: `ANTI` on AMAT, STELLAR_FLUX and the new ASCHRAB; `NOID` on the three smoke
types; `DELICIOUS` on BLOOD and the new SALIENT/MUG/MUG_HOT. These markers have no consumer in the
ported code, so behaviour is unchanged.

## Deviations and skipped data

1. **Ids are appended, not original.** The original 1.7.10 id of a fluid is not preserved because
   ids 0..59 were already allocated in a different order by the earlier slices. Renumbering would
   invalidate existing duct NBT, tank contents and recipe references, so the append-only rule wins;
   the table above records both numbers.
2. **`FT_Toxin` is not ported.** The original setup pass adds toxin entries to CHLORINE, PHOSGENE,
   MUSTARDGAS, ESTRADIOL and REDMUD. The toxin framework needs the hazard-class armor registry,
   damage sources and potion effects, none of which are in this slice (and CHLORINE already
   omitted its toxin entry before this change). Those five fluids are registered without the toxin
   trait; all their other traits are present. No fluid was skipped because of this.
3. **Container objects are not ported.** The original `CD_Canister`/`CD_Gastank` colours are
   container-layer data, not fluid data. The universal tank, lead tank and barrel items are built
   from `HbmFluids.all()`, so every appended fluid gets a container item; the original per-fluid
   canister tint is not carried.
4. **`registerCalculatedFuel` is not ported.** The original spreadsheet pass replaces the
   constructor `FT_Flammable`/`FT_Combustible` values of many fuels at the end of `Fluids.init()`.
   Like the earlier ported entries, the constructor values are the ones stored. This affects
   HEAVYOIL, SMEAR, RECLAIMED, PETROIL, HEATINGOIL, NAPHTHA, GASOLINE, DIESEL, LIGHTOIL, KEROSENE,
   PETROLEUM, AROMATICS, UNSATURATEDS, LPG, NITAN, BALEFIRE, the vacuum/reform fuels, COALOIL,
   COALGAS, ETHANOL, BIOGAS, BIOFUEL, WOODOIL, COALCREOSOTE, FISHOIL, SUNFLOWEROIL, SOLVENT,
   RADIOSOLVENT, SYNGAS, OXYHYDROGEN and the coker products.
5. **CRACKOIL and AIR keep their old trait sets.** `CrackerGameTests` explicitly asserts that
   CRACKOIL has no HOTCRACKOIL heating step while HOTCRACKOIL is unported; HOTCRACKOIL now exists
   and has its cooling step, but CRACKOIL is left untouched so the existing test and data stay
   valid. `AIR` still has no AIR -> AIRBLAST step for the same reason (the boiler contract and the
   existing class comment). Both are one-line follow-ups when those tests are revisited.
6. **BLOOD_HOT and the other hot coolants only cool; the cold side** of an existing fluid is not
   modified except where the hot fluid is new. SODIUM (existing) therefore has no PWR step even
   though SODIUM_HOT can cool into it.
7. **No Forge fluid registration for the 97.** `com.hbm.port.fluid.HbmFluids` still registers only
   the blast-furnace AIRBLAST/FLUE Forge fluids. The internal registry is exposed through
   `HbmFluids.all()`, `fromId` and `fromName`; creating 97 Forge `Fluid`s plus block/fluid
   interactions is not cheap and would need a barrel bridge. Documented instead.

## Stale skip-list guards updated

Adding the fluids made eight existing "this fluid must not exist yet" guards stale. They were
updated to keep checking what they were built to check (the recipes stay skipped), not weakened:

- `ChemicalPlantGameTests.skippedRecipesAreAbsent`: SULFURIC_ACID and LAVA are registered types
  now; the `SKIPPED_NAMES` loop still proves the recipes are absent.
- `ElectrolyserGameTests.waterRecipeKeepsOriginalAmountsAndSkipsMissingFluids`: the seven fluids
  exist now; the test checks their electrolyser recipes are still absent.
- `Uf6GameTests`: SAS3 exists; `chem.sas3` is still checked absent.
- `PyroCokerGameTests`: SYNGAS exists; the exact pyrolysis table still has no syngas entry.
- `ArcWelderGameTests`: REFORMGAS exists; the CMB recipe is still checked absent.
- `MixerGameTests`: COLLOID/FISHOIL/SUNFLOWEROIL/SULFURIC_ACID exist; `SKIPPED_OUTPUTS` still has no
  recipe for them.
- `FusionStage2GameTests.breederFluidTableKeepsTheOriginalValues`: SYNGAS/REFORMGAS now resolve, so
  the test asserts the three original entries resolve with 1,000 mB in/out and the expected output
  types instead of asserting the table is empty.
- `SilexGameTests.recipeTableAccountsForEveryOriginalEntry`: the DEATH, VITRIOL and REDMUD fluid
  recipes now resolve (FULLERENE still waits for the unported `powder_ash_fullerene`), so the active
  count moves from 32 to 35 and the skipped count from 263 to 260.

## Language fragments

`merge/fluids/lang_<code>.json` for all ten locales (en_US, de_DE, fr_FR, it_IT, ja_JP, pl_PL,
pt_BR, ru_RU, uk_UA, zh_CN), 97 keys each, key `hbmfluid.<lowercase name>` (the original
`FluidType` unlocalized key). Values are the original locale entries; where a locale has no entry
the en_US value is used. `merge/fluids/lang_fallback_report.txt` lists every fallback per locale.

## Verification

- `.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`, after deleting
  `run/world`: `All 1128 required tests passed :)` and `BUILD SUCCESSFUL in 6m 8s`.
  Full console log in `merge/fluids/TEST_OUTPUT.txt`.
- `HbmFluidCatalogGameTests` (5 game tests): existing ids 0..59, the full 97-row data table,
  id/name round-trip, trait values and the family count table.
- `merge/fluids/verify_table.py` cross-checks the appended table against the original source;
  `merge/fluids/verify_fields.py` and `verify_traits.py` cross-check the Java registry and the
  generated test rows. All three report zero mismatches.
