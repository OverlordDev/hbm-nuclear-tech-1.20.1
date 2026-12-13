import re

src = open(r'port-1.20.1\src\main\java\com\hbm\port\api\fluid\HbmFluids.java', encoding='utf-8').read()
start = src.index('// Constructor-table traits of the appended fluids')
end = src.index('private HbmFluids()')
raw = src[start:end]

# join statements terminated by ';'
statements = []
buf = ''
for line in raw.splitlines():
    line = line.strip()
    if line.startswith('//'):
        continue
    buf += ' ' + line
    if buf.strip().endswith(';'):
        statements.append(buf.strip())
        buf = ''

MARK = {'LIQUID': 'FT_Liquid', 'VISCOUS': 'FT_Viscous', 'GASEOUS': 'FT_Gaseous', 'EVAP': 'FT_Gaseous_ART',
        'NOCON': 'FT_NoContainer', 'NOID': 'FT_NoID', 'PLASMA': 'FT_Plasma', 'ANTI': 'FT_Amat',
        'LEADCON': 'FT_LeadContainer', 'DELICIOUS': 'FT_Delicious', 'UNSIPHONABLE': 'FT_Unsiphonable'}
P = {'P_OIL': 'FT_Polluting', 'P_FUEL': 'FT_Polluting', 'P_GAS': 'FT_Polluting',
     'P_FUEL_LEADED': 'FT_Polluting', 'P_LIQUID_GAS': 'FT_Polluting'}

actual = {}
for st in statements:
    m = re.match(r'([A-Z0-9_]+)\.addTraits?\((.*)\);$', st)
    if not m:
        continue
    name, args = m.group(1), m.group(2)
    classes = actual.setdefault(name, set())
    parts = re.split(r',\s*(?![^()]*\))', args)
    for part in parts:
        part = part.strip()
        if part in MARK:
            classes.add(MARK[part])
        elif part in P:
            classes.add(P[part])
        elif part.startswith('new '):
            classes.add(part[3:].split('(')[0].strip())

rows = {}
for line in open(r'merge\fluids\gen_test_rows.txt', encoding='utf-8'):
    m = re.search(r'HbmFluids\.(\w+), "\w+", 0x[0-9A-F]+, [^,]+, (?:true|false), "([^"]*)"', line)
    if m:
        rows[m.group(1)] = set(m.group(2).split(','))

bad = 0
for name, expected in rows.items():
    got = actual.get(name, set())
    if got != expected:
        bad += 1
        print('MISMATCH', name, 'source', sorted(got), 'test', sorted(expected), 'xor', got ^ expected)
print('checked', len(rows), 'mismatches', bad)
