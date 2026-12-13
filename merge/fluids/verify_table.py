"""Cross-checks the hand-written appended table against the original Fluids constructor lines."""
import json
import re

T = {e['name']: e for e in json.load(open(r'merge\fluids\added_fluids.json', encoding='utf-8'))}
src = open(r'src\main\java\com\hbm\inventory\fluid\Fluids.java', encoding='utf-8').read().splitlines()

MARK = {'LIQUID': 'FT_Liquid', 'VISCOUS': 'FT_Viscous', 'GASEOUS': 'FT_Gaseous', 'EVAP': 'FT_Gaseous_ART',
        'ANTI': 'FT_Amat', 'LEADCON': 'FT_LeadContainer', 'NOCON': 'FT_NoContainer', 'NOID': 'FT_NoID',
        'PLASMA': 'FT_Plasma', 'DELICIOUS': 'FT_Delicious', 'UNSIPHONABLE': 'FT_Unsiphonable'}
P = {'P_OIL': 'FT_Polluting:P_OIL', 'P_FUEL': 'FT_Polluting:P_FUEL', 'P_GAS': 'FT_Polluting:P_GAS',
     'P_FUEL_LEADED': 'FT_Polluting:P_FUEL_LEADED', 'P_LIQUID_GAS': 'FT_Polluting:P_LIQUID_GAS'}

errors = []
for line in src:
    m = re.search(r'^\s*([A-Z0-9_]+)\s*=\s*new FluidType\(', line)
    if not m or m.group(1) not in T:
        continue
    name = m.group(1)
    entry = T[name]
    mn = re.search(r'new FluidType\(\s*(?:\d+,\s*)?"%s",\s*(0x[0-9A-Fa-f]+)' % name, line)
    color = int(mn.group(1), 16)
    if color != entry['color']:
        errors.append((name, 'color', hex(color), hex(entry['color'])))
    t = re.search(r'setTemp\((-?[0-9_]+)\)', line)
    temp = int(t.group(1).replace('_', '')) if t else 20
    if temp != entry['temp']:
        errors.append((name, 'temp', temp, entry['temp']))
    # traits region
    body = line[line.index('.addTraits(') if '.addTraits(' in line else len(line):]
    found = []
    for mark, cls in MARK.items():
        if re.search(r'(?<![A-Za-z_])%s(?![A-Za-z_])' % mark, body):
            found.append(cls)
    for pol, tok in P.items():
        if re.search(r'(?<![A-Za-z_])%s(?![A-Za-z_])' % pol, body):
            found.append(tok)
    for fm in re.finditer(r'new FT_Flammable\(([0-9_]+)\)', body):
        found.append('FT_Flammable:' + fm.group(1))
    for cm in re.finditer(r'new FT_Combustible\(FuelGrade\.(\w+),\s*([0-9_]+)\)', body):
        found.append('FT_Combustible:%s:%s' % (cm.group(1), cm.group(2)))
    for cm in re.finditer(r'new FT_Corrosive\(([0-9]+)\)', body):
        found.append('FT_Corrosive:' + cm.group(1))
    for cm in re.finditer(r'new FT_Poison\((true|false),\s*([0-9]+)\)', body):
        found.append('FT_Poison:%s:%s' % (cm.group(1), cm.group(2)))
    for cm in re.finditer(r'new FT_VentRadiation\(([0-9.]+F?)\)', body):
        found.append('FT_VentRadiation:' + cm.group(1))
    for cm in re.finditer(r'new FT_Pheromone\(([0-9]+)\)', body):
        found.append('FT_Pheromone:' + cm.group(1))
    for cm in re.finditer(r'new FT_Polluting\(\)\.release\(PollutionType\.(\w+),\s*(\w+)\)', body):
        found.append('FT_Polluting:release:%s:%s' % (cm.group(1), cm.group(2)))
    for cm in re.finditer(r'new FT_Polluting\(\)\.burn\(PollutionType\.(\w+),\s*(\w+)\)\.release\(PollutionType\.(\w+),\s*(\w+)\)', line):
        found.append('FT_Polluting:burn:%s:%s,release:%s:%s' % (cm.group(1), cm.group(2), cm.group(3), cm.group(4)))
    # acid flag
    has_acid = 'EnumSymbol.ACID' in line
    if has_acid != entry['acid']:
        errors.append((name, 'acid', has_acid, entry['acid']))
    # compare as sets of "class" plus exact values
    def norm(tokens):
        out = {}
        for tk in tokens:
            out.setdefault(tk.split(':')[0], set()).add(tk)
        return out
    a, b = norm(found), norm(entry['traits'])
    if set(a) != set(b):
        errors.append((name, 'classes', sorted(a), sorted(b)))
        continue
    for cls in a:
        if a[cls] != b[cls]:
            errors.append((name, cls, sorted(a[cls]), sorted(b[cls])))

print('errors:', len(errors))
for e in errors:
    print(e)
