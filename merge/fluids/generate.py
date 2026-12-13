"""Emit the Java field/trait/step snippets, the test rows and the 10 lang fragments."""
import json
import os

T = json.load(open(r'merge\fluids\added_fluids.json', encoding='utf-8'))

MARKERS = {
    'FT_Liquid': 'LIQUID', 'FT_Viscous': 'VISCOUS', 'FT_Gaseous': 'GASEOUS',
    'FT_Gaseous_ART': 'EVAP', 'FT_NoContainer': 'NOCON', 'FT_NoID': 'NOID',
    'FT_Plasma': 'PLASMA', 'FT_Amat': 'ANTI', 'FT_LeadContainer': 'LEADCON',
    'FT_Delicious': 'DELICIOUS', 'FT_Unsiphonable': 'UNSIPHONABLE',
}


def num(text):
    return text


def trait_expr(tok):
    parts = tok.split(':')
    kind = parts[0]
    if kind in MARKERS:
        return MARKERS[kind]
    if kind == 'FT_Flammable':
        return 'new FT_Flammable(%s)' % num(parts[1])
    if kind == 'FT_Combustible':
        return 'new FT_Combustible(FuelGrade.%s, %s)' % (parts[1], num(parts[2]))
    if kind == 'FT_Corrosive':
        return 'new FT_Corrosive(%s)' % num(parts[1])
    if kind == 'FT_Poison':
        return 'new FT_Poison(%s, %s)' % (parts[1], num(parts[2]))
    if kind == 'FT_VentRadiation':
        return 'new FT_VentRadiation(%s)' % num(parts[1])
    if kind == 'FT_Pheromone':
        return 'new FT_Pheromone(%s)' % num(parts[1])
    if kind == 'FT_Polluting':
        if len(parts) == 2:
            return parts[1]
        out = 'new FT_Polluting()'
        for s in tok.split(':', 1)[1].split(','):
            b = s.split(':')
            if len(b) != 3:
                raise ValueError(tok)
            out += '.%s(PollutionType.%s, %s)' % (b[0], b[1], num(b[2]))
        return out
    raise ValueError(tok)


def step_exprs(fluid, step):
    if step.startswith('HEATABLE:'):
        effs, rest = step[len('HEATABLE:'):].split(';')
        heat, req, prod, amount = rest.split(':')
        out = 'new FT_Heatable()'
        for eff in effs.split(','):
            k, v = eff.split('=')
            out += '.setEff(HeatingType.%s, %sD)' % (k, v)
        out += '.addStep(%s, %s, HbmFluids.%s, %s)' % (heat, req, prod, amount)
        return [out]
    if step.startswith('COOLABLE:'):
        bits = step[len('COOLABLE:'):].split(':')
        prod, req, amount, heat = bits[0], bits[1], bits[2], bits[3]
        effs = bits[4]
        out = 'new FT_Coolable(HbmFluids.%s, %s, %s, %s)' % (prod, req, amount, heat)
        for eff in effs.split(','):
            k, v = eff.split('=')
            out += '.setEff(CoolingType.%s, %sD)' % (k, v)
        return [out]
    if step.startswith('PWRMOD:'):
        return ['new FT_PWRModerator(%sD)' % step[len('PWRMOD:'):]]
    raise ValueError(step)


def color(text):
    return '0x%06X' % text


def temp(text):
    return 'HbmFluid.ROOM_TEMPERATURE' if text == 20 else '{:,}'.format(text).replace(',', '_')


# ordinal->family, from the original metaOrder comment groups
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
        assert name not in family_of, name
        family_of[name] = family
orig = json.load(open(r'merge\fluids\original_fluids.json', encoding='utf-8'))
assert set(family_of) == {e['name'] for e in orig}, set(family_of) ^ {e['name'] for e in orig}

# ---- field declarations ----
fields = []
for e in T:
    suffix = '.withAcid()' if e['acid'] else ''
    fields.append('    public static final HbmFluid %s = create("%s", %s, %s)%s;'
                  % (e['name'], e['name'], color(e['color']), temp(e['temp']), suffix))

# ---- trait applications ----
trait_lines = []
for e in T:
    args = ', '.join(trait_expr(tok) for tok in e['traits'])
    trait_lines.append('        %s.addTraits(%s);' % (e['name'], args))
    for step in e['steps']:
        for expr in step_exprs(e['name'], step):
            trait_lines.append('        %s.addTrait(%s);' % (e['name'], expr))

# ---- test rows ----
def trait_names(e):
    names = set()
    for tok in e['traits']:
        names.add(tok.split(':')[0])
    for step in e['steps']:
        names.add({'HEATABLE': 'FT_Heatable', 'COOLABLE': 'FT_Coolable', 'PWRMOD': 'FT_PWRModerator'}[step.split(':')[0]])
    return ','.join(sorted(names))

rows = []
for e in T:
    rows.append('        expectFluid(helper, %d, HbmFluids.%s, "%s", %s, %s, %s, "%s");'
                % (e['id'], e['name'], e['name'], color(e['color']), temp(e['temp']),
                   'true' if 'FT_Gaseous' in e['traits'] else 'false', trait_names(e)))

counts = {}
for e in T:
    f = family_of[e['name']]
    counts[f] = counts.get(f, 0) + 1
count_rows = ' '.join('%s=%d' % (k, v) for k, v in counts.items())

open(r'merge\fluids\gen_fields.txt', 'w', encoding='utf-8', newline='\n').write('\n'.join(fields) + '\n')
open(r'merge\fluids\gen_traits.txt', 'w', encoding='utf-8', newline='\n').write('\n'.join(trait_lines) + '\n')
open(r'merge\fluids\gen_test_rows.txt', 'w', encoding='utf-8', newline='\n').write('\n'.join(rows) + '\n')
print('fields', len(fields), 'trait lines', len(trait_lines), 'rows', len(rows))
print('added family counts:', counts)
print('declared families:', {f: len(n.split()) for f, n in FAMILIES})

# ---- lang fragments ----
lang_dir = r'src\main\resources\assets\hbm\lang'
locales = ['en_US', 'de_DE', 'fr_FR', 'it_IT', 'ja_JP', 'pl_PL', 'pt_BR', 'ru_RU', 'uk_UA', 'zh_CN']


def read_lang(code):
    data = {}
    with open(os.path.join(lang_dir, code + '.lang'), encoding='utf-8') as f:
        for line in f:
            line = line.rstrip('\n')
            if not line or line.startswith('#') or '=' not in line:
                continue
            k, v = line.split('=', 1)
            data[k.strip()] = v
    return data


langs = {code: read_lang(code) for code in locales}
en = langs['en_US']
report = []
for code in locales:
    out = {}
    fallback = []
    for e in T:
        key = 'hbmfluid.' + e['name'].lower()
        if key in langs[code]:
            out[key] = langs[code][key]
        else:
            out[key] = en[key]
            fallback.append(key)
    path = r'merge\fluids\lang_%s.json' % code
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
        f.write('\n')
    report.append('%s: %d keys, %d en_US fallbacks%s' % (code, len(out), len(fallback),
                                                         ('' if not fallback else ' -> ' + ', '.join(fallback))))
open(r'merge\fluids\lang_fallback_report.txt', 'w', encoding='utf-8', newline='\n').write('\n'.join(report) + '\n')
print('\n'.join(report))
