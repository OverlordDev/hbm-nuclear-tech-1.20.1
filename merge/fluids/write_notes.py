"""Builds merge/fluids/NOTES.md."""
import json

T = json.load(open(r'merge\fluids\added_fluids.json', encoding='utf-8'))
orig = json.load(open(r'merge\fluids\original_fluids.json', encoding='utf-8'))
ordinal = {e['name']: e['ordinal'] for e in orig}

FAMILIES = [
    ('vanilla', 'NONE AIR AIRBLAST WATER HEAVYWATER HEAVYWATER_HOT LAVA'),
    ('steams', 'STEAM HOTSTEAM SUPERHOTSTEAM ULTRAHOTSTEAM SPENTSTEAM'),
    ('coolants', 'CARBONDIOXIDE COOLANT COOLANT_HOT PERFLUOROMETHYL PERFLUOROMETHYL_COLD PERFLUOROMETHYL_HOT '
                 'CRYOGEL MUG MUG_HOT BLOOD BLOOD_HOT SODIUM SODIUM_HOT LEAD LEAD_HOT '
                 'THORIUM_SALT THORIUM_SALT_HOT THORIUM_SALT_DEPLETED'),
    ('elements', 'HYDROGEN DEUTERIUM TRITIUM HELIUM3 HELIUM4 OXYGEN XENON CHLORINE MERCURY'),
    ('oilsAndFuels', 'OIL OIL_DS CRACKOIL CRACKOIL_DS COALOIL OIL_COKER HOTOIL HOTOIL_DS HOTCRACKOIL '
                     'HOTCRACKOIL_DS HEAVYOIL HEAVYOIL_VACUUM NAPHTHA NAPHTHA_DS NAPHTHA_CRACK NAPHTHA_COKER '
                     'REFORMATE LIGHTOIL LIGHTOIL_DS LIGHTOIL_CRACK LIGHTOIL_VACUUM BITUMEN SMEAR HEATINGOIL '
                     'HEATINGOIL_VACUUM RECLAIMED LUBRICANT FLUE GAS GAS_COKER PETROLEUM SOURGAS LPG SYNGAS '
                     'OXYHYDROGEN AROMATICS UNSATURATEDS XYLENE REFORMGAS DIESEL DIESEL_REFORM DIESEL_CRACK '
                     'DIESEL_CRACK_REFORM KEROSENE KEROSENE_REFORM PETROIL PETROIL_LEADED GASOLINE '
                     'GASOLINE_LEADED COALGAS COALGAS_LEADED COALCREOSOTE WOODOIL BIOGAS BIOFUEL ETHANOL '
                     'FISHOIL SUNFLOWEROIL NITAN DHC BALEFIRE'),
    ('processing', 'SALIENT SEEDSLURRY COLLOID VITRIOL SLOP IONGEL PEROXIDE SULFURIC_ACID NITRIC_ACID SOLVENT '
                   'RADIOSOLVENT SCHRABIDIC UF6 PUF6 SAS3 PAIN DEATH WATZ REDMUD FULLERENE EGG CHOLESTEROL '
                   'CHLOROCALCITE_SOLUTION CHLOROCALCITE_MIX CHLOROCALCITE_CLEANED POTASSIUM_CHLORIDE '
                   'CALCIUM_CHLORIDE CALCIUM_SOLUTION SODIUM_ALUMINATE BAUXITE_SOLUTION ALUMINA '
                   'TITANIUM_TETRACHLORIDE CONCRETE'),
    ('solutions', 'FRACKSOL LYE'),
    ('toxins', 'PHOSGENE MUSTARDGAS ESTRADIOL NITROGLYCERIN'),
    ('antimatter', 'AMAT ASCHRAB'),
    ('waste', 'WASTEFLUID WASTEGAS'),
    ('garbage', 'XPJUICE ENDERJUICE'),
    ('stellar', 'STELLAR_FLUX'),
    ('plasma', 'PLASMA_DT PLASMA_HD PLASMA_HT PLASMA_DH3 PLASMA_XM PLASMA_BF'),
    ('smoke', 'SMOKE SMOKE_LEADED SMOKE_POISON'),
    ('pheromones', 'PHEROMONE PHEROMONE_M'),
]
family_of = {}
for family, names in FAMILIES:
    for name in names.split():
        family_of[name] = family

existing = ['NONE', 'AIRBLAST', 'FLUE', 'WATER', 'STEAM', 'SPENTSTEAM', 'OIL', 'GAS', 'DIESEL', 'HOTOIL',
            'HEAVYOIL', 'NAPHTHA', 'LIGHTOIL', 'PETROLEUM', 'HYDROGEN', 'OXYGEN', 'NITRIC_ACID', 'FRACKSOL',
            'BITUMEN', 'SMEAR', 'AROMATICS', 'UNSATURATEDS', 'KEROSENE', 'CRACKOIL', 'PEROXIDE', 'PAIN',
            'CARBONDIOXIDE', 'SUPERHOTSTEAM', 'COOLANT', 'COOLANT_HOT', 'UF6', 'PUF6', 'HOTSTEAM',
            'ULTRAHOTSTEAM', 'TRITIUM', 'PERFLUOROMETHYL', 'PERFLUOROMETHYL_COLD', 'PERFLUOROMETHYL_HOT',
            'AIR', 'DEUTERIUM', 'HELIUM3', 'HELIUM4', 'CHLORINE', 'DHC', 'BALEFIRE', 'AMAT', 'STELLAR_FLUX',
            'SMOKE', 'SMOKE_LEADED', 'SMOKE_POISON', 'BLOOD', 'OIL_COKER', 'NAPHTHA_COKER', 'GAS_COKER',
            'COALCREOSOTE', 'WOODOIL', 'MERCURY', 'LYE', 'SODIUM', 'ETHANOL']


def trait_text(e):
    out = []
    for tok in e['traits']:
        bits = tok.split(':')
        kind = bits[0]
        if kind == 'FT_Flammable':
            out.append('Flammable(%s)' % bits[1])
        elif kind == 'FT_Combustible':
            out.append('Combustible(%s, %s)' % (bits[1], bits[2]))
        elif kind == 'FT_Corrosive':
            out.append('Corrosive(%s)' % bits[1])
        elif kind == 'FT_Poison':
            out.append('Poison(%s, %s)' % (bits[1], bits[2]))
        elif kind == 'FT_VentRadiation':
            out.append('VentRadiation(%s)' % bits[1])
        elif kind == 'FT_Pheromone':
            out.append('Pheromone(%s)' % bits[1])
        elif kind == 'FT_Polluting':
            out.append('Polluting:%s' % ':'.join(bits[1:]))
        else:
            out.append(kind.replace('FT_', ''))
    for step in e['steps']:
        out.append(step.split(':')[0].title())
    return ', '.join(out)


rows = ['| port id | original ordinal | name | colour | temp | acid | traits | family |',
        '| --- | --- | --- | --- | --- | --- | --- | --- |']
for e in T:
    rows.append('| %d | %d | %s | 0x%06X | %d | %s | %s | %s |' % (
        e['id'], ordinal[e['name']], e['name'], e['color'], e['temp'], 'yes' if e['acid'] else 'no',
        trait_text(e), family_of[e['name']]))

total = {}
added = {}
for name, family in family_of.items():
    total[family] = total.get(family, 0) + 1
    if name not in existing:
        added[family] = added.get(family, 0) + 1
count_rows = ['| family | in the original | already ported | added now |', '| --- | --- | --- | --- |']
for family, _ in FAMILIES:
    count_rows.append('| %s | %d | %d | %d |' % (
        family, total.get(family, 0), total.get(family, 0) - added.get(family, 0), added.get(family, 0)))
count_rows.append('| **total** | **157** | **60** | **97** |')

notes = '''# Fluid table completion (1.20.1 / Forge 47.4.29)

## Result

The `com.hbm.port.api.fluid.HbmFluids` registry now holds all **157** `FluidType` rows of the
original 1.7.10 `com.hbm.inventory.fluid.Fluids`: the 60 ids the earlier port slices already used
(0..59, unchanged) plus **97 appended fluids** (60..156). Names, colours, temperatures and the
constructor-table traits are the original ones, verified programmatically against
`src/main/java/com/hbm/inventory/fluid/Fluids.java` (see `merge/fluids/verify_table.py`).

`TITANIUM_TETRACHLORIDE` keeps its original forced id 156; it is the last appended entry, so the
forced id and the append-only id agree.

## Family count table

{FAMILY_TABLE}

## Added fluids, ids and data

The port id is the new registry id (append-only). The original ordinal is the declaration index in
the original `Fluids.init()`, listed so the mapping can be audited even though the ids differ.

{ROWS}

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
'''

notes = notes.replace('{ROWS}', '\n'.join(rows)).replace('{FAMILY_TABLE}', '\n'.join(count_rows))
open(r'merge\fluids\NOTES.md', 'w', encoding='utf-8', newline='\n').write(notes)
print('notes written', len(notes))
