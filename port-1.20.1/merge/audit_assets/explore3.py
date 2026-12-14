import pathlib, collections, json
BASE = pathlib.Path(r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1")
res = BASE / r"src\main\resources"
for sub in ["assets/hbm/models/item", "assets/hbm/models/block", "assets/hbm/textures/item", "assets/hbm/textures/block", "assets/hbm/blockstates"]:
    d = res / sub
    c = collections.Counter()
    tot = 0
    for p in d.rglob("*"):
        if p.is_file():
            tot += 1
            rel = p.relative_to(d)
            c[rel.parts[0] if len(rel.parts) > 1 else "(root)"] += 1
    print(sub, tot, dict(c.most_common()))

# sample models
for rel in ["assets/hbm/models/item/ingot_steel.json", "assets/hbm/models/block/block_steel.json", "assets/hbm/blockstates/block_steel.json"]:
    p = res / rel
    print("\n---", rel, p.exists())
    if p.exists():
        print(p.read_text(encoding="utf-8", errors="ignore")[:800])

# a block item model sample: find machine_chemical_factory
for name in ["machine_chemical_factory", "machine_crucible", "fluid_tank_empty"]:
    for sub in ["assets/hbm/models/item", "assets/hbm/blockstates", "data/hbm/loot_tables/blocks"]:
        p = res / sub / (name + ".json")
        print(name, sub, p.exists(), p.read_text(encoding="utf-8", errors="ignore")[:300] if p.exists() else "")

lang = json.loads((res / "assets/hbm/lang/en_us.json").read_text(encoding="utf-8"))
bk = [k for k in lang if k.startswith("block.hbm.")]
ik = [k for k in lang if k.startswith("item.hbm.")]
print("\nlang total", len(lang), "block.hbm", len(bk), "item.hbm", len(ik))
print(bk[:5], ik[:5])
