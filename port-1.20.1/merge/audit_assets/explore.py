import pathlib, re, collections, json
BASE = pathlib.Path(r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1")
root = BASE / r"src\main\java\com\hbm\port"
files = list(root.rglob("*.java"))
print("java", len(files))

pat = re.compile(r'\b(BLOCKS|ITEMS|BLOCKS_REG|items)\.register\(\s*([^,\)]+)')
c = collections.Counter()
examples = {}
for p in files:
    t = p.read_text(encoding="utf-8", errors="ignore")
    for m in pat.finditer(t):
        arg = m.group(2).strip()
        islit = arg.startswith('"')
        key = (m.group(1), 'lit' if islit else 'nonlit', '' if islit else arg[:140])
        c[key] += 1
        examples.setdefault(key, []).append((str(p.relative_to(root)), arg[:140]))

for k, v in c.most_common(200):
    print(v, k)
    for e in examples[k][:2]:
        print("   ", e)

print("\n--- event.register patterns")
pat2 = re.compile(r'\b\w*[Rr]egister\w*\.register\s*\(([^;]{0,200})')
# simpler: lines containing .register( with event / RegisterEvent
for p in files:
    t = p.read_text(encoding="utf-8", errors="ignore")
    if "RegisterEvent" in t:
        for i, line in enumerate(t.splitlines(), 1):
            if ".register(" in line and ("ForgeRegistries" in line or "event" in line or "registry" in line.lower()):
                print(p.relative_to(root), i, line.strip()[:200])

print("\n--- resource counts")
res = BASE / r"src\main\resources"
for sub in ["assets/hbm/blockstates", "assets/hbm/models/item", "assets/hbm/models/block", "assets/hbm/textures/block", "assets/hbm/textures/item", "data/hbm/loot_tables/blocks", "assets/hbm/lang"]:
    d = res / sub
    if d.exists():
        js = list(d.rglob("*.json"))
        pngs = list(d.rglob("*.png"))
        print(sub, "json", len(js), "png", len(pngs))
    else:
        print(sub, "MISSING DIR")
