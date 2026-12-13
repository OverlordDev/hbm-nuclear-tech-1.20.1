"""Builds the appended fluid table, the Java snippets, the game-test rows and the lang fragments."""
import json
import os

# (name, color, temperature, acid, traits, extra trait statements)
# traits use the simple class names of the port; the Java expressions are generated from them.
T = []


def add(name, color, temp, traits, acid=False, steps=None):
    T.append({'name': name, 'color': color, 'temp': temp, 'acid': acid, 'traits': traits, 'steps': steps or []})


add('LAVA', 0xFF3300, 1200, ['FT_Liquid', 'FT_Viscous'])
add('HEATINGOIL', 0x211806, 20, ['FT_Flammable:150_000', 'FT_Combustible:LOW:100_000', 'FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'])
add('RECLAIMED', 0x332B22, 20, ['FT_Flammable:100_000', 'FT_Combustible:LOW:200_000', 'FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_FUEL'])
add('PETROIL', 0x44413D, 20, ['FT_Flammable:125_000', 'FT_Combustible:MEDIUM:300_000', 'FT_Liquid', 'FT_Polluting:P_FUEL'])
add('LUBRICANT', 0x606060, 20, ['FT_Liquid', 'FT_Polluting:P_OIL'])
add('LPG', 0x4747EA, 20, ['FT_Flammable:200_000', 'FT_Combustible:HIGH:400_000', 'FT_Liquid', 'FT_Polluting:P_LIQUID_GAS'])
add('BIOGAS', 0xBFD37C, 20, ['FT_Flammable:25_000', 'FT_Gaseous', 'FT_Polluting:P_GAS'])
add('BIOFUEL', 0xEEF274, 20, ['FT_Flammable:150_000', 'FT_Combustible:HIGH:400_000', 'FT_Liquid', 'FT_Polluting:P_FUEL'])
add('NITAN', 0x8018AD, 20, ['FT_Flammable:2_000_000', 'FT_Combustible:HIGH:5_000_000', 'FT_Liquid', 'FT_Polluting:P_FUEL'])
add('SAS3', 0x4FFFFC, 20, ['FT_VentRadiation:1F', 'FT_Corrosive:30', 'FT_Liquid'])
add('SCHRABIDIC', 0x006B6B, 20, ['FT_VentRadiation:1F', 'FT_Corrosive:75', 'FT_Poison:true:2', 'FT_Liquid'], acid=True)
add('ASCHRAB', 0xB50000, 20, ['FT_Amat', 'FT_Gaseous'])
add('WATZ', 0x86653E, 20, ['FT_Corrosive:60', 'FT_VentRadiation:0.1F', 'FT_Liquid', 'FT_Viscous',
                            'FT_Polluting:release:POISON:POISON_EXTREME'], acid=True)
add('CRYOGEL', 0x32FFFF, -170, ['FT_Liquid', 'FT_Viscous'])
add('XENON', 0xBA45E8, 20, ['FT_Gaseous'])
add('WASTEFLUID', 0x544400, 20, ['FT_VentRadiation:0.5F', 'FT_NoContainer', 'FT_Liquid', 'FT_Viscous'])
add('WASTEGAS', 0xB8B8B8, 20, ['FT_VentRadiation:0.5F', 'FT_NoContainer', 'FT_Gaseous'])
add('GASOLINE', 0x445772, 20, ['FT_Flammable:400_000', 'FT_Combustible:HIGH:1_000_000', 'FT_Liquid', 'FT_Polluting:P_FUEL'])
add('COALGAS', 0x445772, 20, ['FT_Flammable:75_000', 'FT_Combustible:MEDIUM:150_000', 'FT_Liquid', 'FT_Polluting:P_FUEL'])
add('PLASMA_DT', 0xF7AFDE, 3250, ['FT_NoContainer', 'FT_NoID', 'FT_Plasma'])
add('PLASMA_HD', 0xF0ADF4, 2500, ['FT_NoContainer', 'FT_NoID', 'FT_Plasma'])
add('PLASMA_HT', 0xD1ABF2, 3000, ['FT_NoContainer', 'FT_NoID', 'FT_Plasma'])
add('PLASMA_XM', 0xC6A5FF, 4250, ['FT_NoContainer', 'FT_NoID', 'FT_Plasma'])
add('PLASMA_BF', 0xA7F1A3, 8500, ['FT_NoContainer', 'FT_NoID', 'FT_Plasma'])
add('PLASMA_DH3', 0xFF83AA, 3480, ['FT_NoContainer', 'FT_NoID', 'FT_Plasma'])
add('DEATH', 0x717A88, 300, ['FT_Corrosive:80', 'FT_Poison:true:4', 'FT_LeadContainer', 'FT_Liquid', 'FT_Viscous'], acid=True)
add('HEAVYWATER', 0x00A0B0, 20, ['FT_Liquid'], steps=[
    'HEATABLE:PWR=1.0;300:1:HEAVYWATER_HOT:1', 'PWRMOD:1.25'])
add('COALOIL', 0x020202, 20, ['FT_Flammable:10_000', 'FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'])
add('HOTCRACKOIL', 0x300900, 350, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'], steps=[
    'COOLABLE:CRACKOIL:1:1:10:HEATEXCHANGER=1.0'])
add('NAPHTHA_CRACK', 0x595744, 20, ['FT_Flammable:125_000', 'FT_Combustible:MEDIUM:200_000', 'FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_FUEL'])
add('LIGHTOIL_CRACK', 0x8C7451, 20, ['FT_Flammable:200_000', 'FT_Combustible:MEDIUM:500_000', 'FT_Liquid', 'FT_Polluting:P_FUEL'])
add('DIESEL_CRACK', 0xF2EED5, 20, ['FT_Flammable:200_000', 'FT_Combustible:HIGH:450_000', 'FT_Liquid', 'FT_Polluting:P_FUEL'])
add('SALIENT', 0x457F2D, 20, ['FT_Delicious', 'FT_Liquid', 'FT_Viscous'])
add('XPJUICE', 0xBBFF09, 20, ['FT_Liquid', 'FT_Viscous'])
add('ENDERJUICE', 0x127766, 20, ['FT_Liquid'])
add('PETROIL_LEADED', 0x44413D, 20, ['FT_Flammable:125_000', 'FT_Combustible:MEDIUM:450_000', 'FT_Liquid', 'FT_Polluting:P_FUEL_LEADED'])
add('GASOLINE_LEADED', 0x445772, 20, ['FT_Flammable:400_000', 'FT_Combustible:HIGH:1_500_000', 'FT_Liquid', 'FT_Polluting:P_FUEL_LEADED'])
add('COALGAS_LEADED', 0x445772, 20, ['FT_Flammable:75_000', 'FT_Combustible:MEDIUM:250_000', 'FT_Liquid', 'FT_Polluting:P_FUEL_LEADED'])
add('SULFURIC_ACID', 0xB0AA64, 20, ['FT_Corrosive:50', 'FT_Liquid'], acid=True)
add('MUG', 0x4B2D28, 20, ['FT_Delicious', 'FT_Liquid'], steps=[
    'HEATABLE:HEATEXCHANGER=1.0,PWR=1.0,ICF=1.25;400:1:MUG_HOT:1', 'PWRMOD:1.15'])
add('MUG_HOT', 0x6B2A20, 500, ['FT_Delicious', 'FT_Liquid'], steps=[
    'COOLABLE:MUG:1:1:400:HEATEXCHANGER=1.0'])
add('SEEDSLURRY', 0x7CC35E, 20, ['FT_Liquid', 'FT_Viscous'])
add('SOLVENT', 0xE4E3EF, 20, ['FT_Liquid', 'FT_Corrosive:30'])
add('BLOOD_HOT', 0xF22419, 666, ['FT_Liquid', 'FT_Viscous'], steps=[
    'COOLABLE:BLOOD:1:1:500:HEATEXCHANGER=1.0'])
add('SYNGAS', 0x131313, 20, ['FT_Gaseous'])
add('OXYHYDROGEN', 0x483FC1, 20, ['FT_Gaseous'])
add('RADIOSOLVENT', 0xA4D7DD, 20, ['FT_Liquid', 'FT_Corrosive:50'])
add('HEAVYOIL_VACUUM', 0x131214, 20, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'])
add('REFORMATE', 0x835472, 20, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_FUEL'])
add('LIGHTOIL_VACUUM', 0x8C8851, 20, ['FT_Liquid', 'FT_Polluting:P_FUEL'])
add('SOURGAS', 0xC9BE0D, 20, ['FT_Gaseous', 'FT_Corrosive:10', 'FT_Poison:false:1',
                              'FT_Polluting:burn:SOOT:SOOT_GAS,release:POISON:POISON_EXTREME'], acid=True)
add('XYLENE', 0x5C4E76, 20, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_FUEL'])
add('HEATINGOIL_VACUUM', 0x211D06, 20, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'])
add('DIESEL_REFORM', 0xCDC3C6, 20, ['FT_Liquid', 'FT_Polluting:P_FUEL'])
add('DIESEL_CRACK_REFORM', 0xCDC3CC, 20, ['FT_Liquid', 'FT_Polluting:P_FUEL'])
add('KEROSENE_REFORM', 0xFFA5F3, 20, ['FT_Liquid', 'FT_Polluting:P_FUEL'])
add('REFORMGAS', 0x6362AE, 20, ['FT_Gaseous', 'FT_Polluting:P_GAS'])
add('COLLOID', 0x787878, 20, ['FT_Liquid', 'FT_Viscous'])
add('PHOSGENE', 0xCFC4A4, 20, ['FT_Gaseous', 'FT_Polluting:release:POISON:POISON_EXTREME'])
add('MUSTARDGAS', 0xBAB572, 20, ['FT_Gaseous', 'FT_Polluting:release:POISON:POISON_EXTREME'])
add('IONGEL', 0xB8FFFF, 20, ['FT_Liquid', 'FT_Viscous'])
add('EGG', 0xD2C273, 20, ['FT_Liquid'])
add('CHOLESTEROL', 0xD6D2BD, 20, ['FT_Liquid'])
add('ESTRADIOL', 0xCDD5D8, 20, ['FT_Liquid'])
add('FISHOIL', 0x4B4A45, 20, ['FT_Liquid', 'FT_Polluting:P_FUEL'])
add('SUNFLOWEROIL', 0xCBAD45, 20, ['FT_Liquid', 'FT_Polluting:P_FUEL'])
add('NITROGLYCERIN', 0x92ACA6, 20, ['FT_Liquid'])
add('REDMUD', 0xD85638, 20, ['FT_Liquid', 'FT_Viscous', 'FT_LeadContainer', 'FT_Corrosive:60',
                              'FT_Flammable:1_000', 'FT_Polluting:release:POISON:POISON_EXTREME'])
add('CHLOROCALCITE_SOLUTION', 0x808080, 20, ['FT_Liquid', 'FT_NoContainer', 'FT_Corrosive:60'])
add('CHLOROCALCITE_MIX', 0x808080, 20, ['FT_Liquid', 'FT_NoContainer', 'FT_Corrosive:60'])
add('CHLOROCALCITE_CLEANED', 0x808080, 20, ['FT_Liquid', 'FT_NoContainer', 'FT_Corrosive:60'])
add('POTASSIUM_CHLORIDE', 0x808080, 20, ['FT_Liquid', 'FT_NoContainer', 'FT_Corrosive:60'])
add('CALCIUM_CHLORIDE', 0x808080, 20, ['FT_Liquid', 'FT_NoContainer', 'FT_Corrosive:60'])
add('CALCIUM_SOLUTION', 0x808080, 20, ['FT_Liquid', 'FT_NoContainer', 'FT_Corrosive:60'])
add('HEAVYWATER_HOT', 0x4D007B, 600, ['FT_Liquid', 'FT_Viscous'], steps=[
    'COOLABLE:HEAVYWATER:1:1:300:HEATEXCHANGER=1.0'])
add('SODIUM_HOT', 0xE2ADC1, 1200, ['FT_Liquid', 'FT_Viscous'], steps=[
    'COOLABLE:SODIUM:1:1:400:HEATEXCHANGER=1.0'])
add('THORIUM_SALT', 0x7A5542, 800, ['FT_Liquid', 'FT_Viscous', 'FT_Corrosive:65'], steps=[
    'HEATABLE:PWR=1.0;400:1:THORIUM_SALT_HOT:1', 'PWRMOD:2.5'])
add('THORIUM_SALT_HOT', 0x3E3627, 1600, ['FT_Liquid', 'FT_Viscous', 'FT_Corrosive:65'], steps=[
    'COOLABLE:THORIUM_SALT_DEPLETED:1:1:400:HEATEXCHANGER=1.0'])
add('THORIUM_SALT_DEPLETED', 0x302D1C, 800, ['FT_Liquid', 'FT_Viscous', 'FT_Corrosive:65'])
add('FULLERENE', 0xFF7FED, 20, ['FT_Liquid', 'FT_Corrosive:65', 'FT_Polluting:release:POISON:POISON_MINOR'])
add('PHEROMONE', 0x5FA6E8, 20, ['FT_Liquid', 'FT_Pheromone:1'])
add('PHEROMONE_M', 0x48C9B0, 20, ['FT_Liquid', 'FT_Pheromone:2'])
add('OIL_DS', 0x121212, 20, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'], steps=[
    'HEATABLE:BOILER=1.0,HEATEXCHANGER=1.0;10:1:HOTOIL_DS:1'])
add('HOTOIL_DS', 0x3F180F, 350, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'], steps=[
    'COOLABLE:OIL_DS:1:1:10:HEATEXCHANGER=1.0'])
add('CRACKOIL_DS', 0x2A1C11, 20, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'], steps=[
    'HEATABLE:BOILER=1.0,HEATEXCHANGER=1.0;10:1:HOTCRACKOIL_DS:1'])
add('HOTCRACKOIL_DS', 0x3A1A28, 350, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_OIL'], steps=[
    'COOLABLE:CRACKOIL_DS:1:1:10:HEATEXCHANGER=1.0'])
add('NAPHTHA_DS', 0x63614E, 20, ['FT_Liquid', 'FT_Viscous', 'FT_Polluting:P_FUEL'])
add('LIGHTOIL_DS', 0x63543E, 20, ['FT_Liquid', 'FT_Polluting:P_FUEL'])
add('VITRIOL', 0x6E5222, 20, ['FT_Liquid', 'FT_Viscous'])
add('SLOP', 0x929D45, 20, ['FT_Liquid', 'FT_Viscous'])
add('LEAD', 0x666672, 350, ['FT_Liquid', 'FT_Viscous'], steps=[
    'HEATABLE:PWR=0.75,ICF=4.0;800:1:LEAD_HOT:1', 'PWRMOD:0.75'])
add('LEAD_HOT', 0x776563, 1500, ['FT_Liquid', 'FT_Viscous'], steps=[
    'COOLABLE:LEAD:1:1:680:HEATEXCHANGER=1.0'])
add('SODIUM_ALUMINATE', 0xFFD191, 20, ['FT_Corrosive:30', 'FT_Liquid'], acid=True)
add('BAUXITE_SOLUTION', 0xE2560F, 20, ['FT_Corrosive:40', 'FT_Liquid', 'FT_Viscous'], acid=True)
add('ALUMINA', 0xDDFFFF, 20, ['FT_Liquid'])
add('CONCRETE', 0xA2A2A2, 20, ['FT_Liquid'])
add('TITANIUM_TETRACHLORIDE', 0xDBF796, 20, ['FT_Liquid'])

assert len(T) == 97, len(T)
for i, entry in enumerate(T):
    entry['id'] = 60 + i

# sanity: declaration order must follow the original enum order
orig = json.load(open(r'merge\fluids\original_fluids.json', encoding='utf-8'))
after_ethanol = [e for e in orig if e['ordinal'] >= 7]
order = [e['name'] for e in after_ethanol if e['name'] not in
         {'WATER', 'STEAM', 'HOTSTEAM', 'SUPERHOTSTEAM', 'ULTRAHOTSTEAM', 'COOLANT', 'DEUTERIUM', 'TRITIUM',
          'OIL', 'HOTOIL', 'HEAVYOIL', 'BITUMEN', 'SMEAR', 'NAPHTHA', 'DIESEL', 'LIGHTOIL', 'KEROSENE', 'GAS',
          'PETROLEUM', 'UF6', 'PUF6', 'AMAT', 'PEROXIDE', 'PAIN', 'CARBONDIOXIDE', 'HYDROGEN', 'OXYGEN',
          'BALEFIRE', 'MERCURY', 'SPENTSTEAM', 'FRACKSOL', 'HELIUM3', 'ETHANOL', 'CRACKOIL', 'AROMATICS',
          'UNSATURATEDS', 'CHLORINE', 'HELIUM4', 'SODIUM', 'LYE', 'AIR', 'DHC', 'AIRBLAST', 'FLUE',
          'STELLAR_FLUX', 'OIL_COKER', 'NAPHTHA_COKER', 'GAS_COKER', 'COALCREOSOTE', 'WOODOIL',
          'SMOKE', 'SMOKE_LEADED', 'SMOKE_POISON', 'BLOOD', 'NONE', 'COOLANT_HOT', 'NITRIC_ACID',
          'PERFLUOROMETHYL', 'PERFLUOROMETHYL_COLD', 'PERFLUOROMETHYL_HOT'}]
ours = [e['name'] for e in T]
assert ours == order, (len(ours), len(order), [x for x in ours if x not in order], [x for x in order if x not in ours])
print('order ok', len(T))

json.dump(T, open(r'merge\fluids\added_fluids.json', 'w', encoding='utf-8'), indent=1)
print('total port ids', 60 + len(T) - 1)
