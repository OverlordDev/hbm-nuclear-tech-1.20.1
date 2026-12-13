import re
import json

src = open(r'port-1.20.1\src\main\java\com\hbm\port\api\fluid\HbmFluids.java', encoding='utf-8').read()
fields = re.findall(r'public static final HbmFluid (\w+) = create\("(\w+)",\s*(0x[0-9A-Fa-f]+),\s*([^)]+)\)', src)
names = [f[0] for f in fields]
print('declared fields', len(fields), 'unique', len(set(names)))
for i, f in enumerate(fields):
    if f[0] != f[1]:
        print('FIELD/NAME MISMATCH', i, f[0], f[1])
added = json.load(open(r'merge\fluids\added_fluids.json', encoding='utf-8'))
expected_tail = [(e['name'], '0x%06X' % e['color']) for e in added]
actual_tail = [(f[1], f[2].upper().replace('0X', '0x')) for f in fields[60:]]
print('tail matches table:', actual_tail == expected_tail)
if actual_tail != expected_tail:
    for a, b in zip(actual_tail, expected_tail):
        if a != b:
            print('first diff', a, b)
            break
print('ids', fields[0][1], fields[59][1], fields[60][1], fields[-1][1], len(fields))
