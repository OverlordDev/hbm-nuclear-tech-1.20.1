import re
import json

orig = json.load(open(r'merge\fluids\original_fluids.json', encoding='utf-8'))
for e in orig:
    m = re.search(r'setTemp\((-?[0-9_]+)\)', e['line'])
    if m:
        e['temp'] = int(m.group(1).replace('_', ''))

port_src = open(r'port-1.20.1\src\main\java\com\hbm\port\api\fluid\HbmFluids.java', encoding='utf-8').read()
port = []
for m in re.finditer(r'public static final HbmFluid (\w+) = create\("(\w+)",\s*(0x[0-9A-Fa-f]+),\s*([^)]+)\)', port_src):
    temp = m.group(4).strip()
    temp = 20 if 'ROOM_TEMPERATURE' in temp else int(temp.replace('_', ''))
    port.append({'field': m.group(1), 'name': m.group(2), 'color': int(m.group(3), 16), 'temp': temp})

print('port count', len(port), 'orig count', len(orig))
port_names = {p['name'] for p in port}
missing = [e for e in orig if e['name'] not in port_names]
extra = [p for p in port if p['name'] not in {e['name'] for e in orig}]
print('MISSING', len(missing))
print(', '.join(e['name'] for e in missing))
print('EXTRA', [p['name'] for p in extra])
# verify port values match original
byname = {e['name']: e for e in orig}
bad = []
for p in port:
    o = byname.get(p['name'])
    if not o:
        continue
    if o['color'].lower() != hex(p['color']).lower():
        bad.append((p['name'], 'color', o['color'], hex(p['color'])))
    if o['temp'] != p['temp']:
        bad.append((p['name'], 'temp', o['temp'], p['temp']))
print('MISMATCH', bad)
json.dump({'orig': orig, 'port': port, 'missing': missing, 'extra': extra}, open(r'merge\fluids\diff.json', 'w', encoding='utf-8'), indent=1)
