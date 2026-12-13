import re
import sys
import json

src = open(r'src\main\java\com\hbm\inventory\fluid\Fluids.java', encoding='utf-8').read()
lines = src.splitlines()
start = next(i for i, l in enumerate(lines) if re.search(r'NONE\s*=\s*new FluidType\(', l))
entries = []
for l in lines[start:]:
    if 'ADD NEW FLUIDS HERE' in l:
        break
    m = re.search(r'(\w+)\s*=\s*new FluidType\(', l)
    if not m:
        continue
    assign = m.group(1)
    if re.search(r'new FluidType\(\s*\d+,', l):
        mn = re.search(r'new FluidType\(\s*(\d+),\s*"([A-Z0-9_]+)",\s*(0x[0-9A-Fa-f]+)', l)
        forced, name, color = int(mn.group(1)), mn.group(2), mn.group(3)
    else:
        mn = re.search(r'new FluidType\("([A-Z0-9_]+)",\s*(0x[0-9A-Fa-f]+)', l)
        forced, name, color = None, mn.group(1), mn.group(2)
    temp = re.search(r'setTemp\(([0-9_]+)\)', l)
    entries.append({
        'ordinal': len(entries),
        'assign': assign,
        'name': name,
        'color': color,
        'forced': forced,
        'temp': int(temp.group(1).replace('_', '')) if temp else 20,
        'line': l.strip(),
    })
print(len(entries))
for e in entries:
    print(e['ordinal'], e['name'], e['color'], e['temp'], ('forced=' + str(e['forced'])) if e['forced'] else '')
json.dump(entries, open(r'merge\fluids\original_fluids.json', 'w', encoding='utf-8'), indent=1)
