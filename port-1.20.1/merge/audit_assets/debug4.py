import json, pathlib, re
BASE = pathlib.Path(r"C:\Users\negrozoido\Desktop\HBM 1.20.1\hbm-nuclear-tech-1.20.1\port-1.20.1")
data = json.loads((BASE / r"merge\audit_assets\audit_data.json").read_text(encoding="utf-8"))
blocks = set(data['blocks']); items = set(data['items'])
res = BASE / r"src\main\resources"
def ids_in(sub, suffix='.json'):
    d = res / sub
    return {p.stem for p in d.rglob('*' + suffix) if p.is_file()}
bstates = ids_in('assets/hbm/blockstates')
imodels = ids_in('assets/hbm/models/item')
bmodels = ids_in('assets/hbm/models/block')
lang = json.loads((res / 'assets/hbm/lang/en_us.json').read_text(encoding='utf-8'))
lang_b = {k[len('block.hbm.'):] for k in lang if k.startswith('block.hbm.')}
lang_i = {k[len('item.hbm.'):] for k in lang if k.startswith('item.hbm.')}
loot = ids_in('data/hbm/loot_tables/blocks')

def show(label, s, n=40):
    s = sorted(s)
    print(f"\n{label}: {len(s)}")
    for x in s[:n]: print(" ", x)
    if len(s) > n: print(f"  ... (+{len(s)-n} more)")

show("blockstates NOT in extracted blocks", bstates - blocks)
show("extracted blocks NOT in blockstates", blocks - bstates)
show("item models NOT in extracted items", imodels - items)
show("lang block keys NOT in extracted blocks", lang_b - blocks)
show("lang item keys NOT in extracted items", lang_i - items)
show("loot tables NOT in extracted blocks", loot - blocks)
show("block models (same-id) NOT in extracted blocks [sample]", bmodels - blocks)

# suspicious extracted ids
bad = [x for x in sorted(blocks | items) if not re.fullmatch(r'[a-z0-9_./-]+', x or '')]
show("extracted ids not matching [a-z0-9_./-]+", bad)
long_ids = [x for x in sorted(blocks | items) if len(x) > 45]
show("extracted ids len>45", long_ids)

# spot checks
spot = ["machine_chemical_factory", "pollution_detector", "fluid_tank_empty", "cmb_sword", "desh_hoe",
        "mp_thruster_10_kerosene", "mp_c_1", "circuit_vacuum_tube", "ore_gneiss_iron", "rod_quad_lead",
        "rod_lithium", "rod_dual_uranium", "paa_plate", "zirconium_legs", "cell_empty", "ingot_desh",
        "ingot_cobalt", "ore_nether_uranium", "ore_tungsten", "block_steel", "trapdoor_steel",
        "concrete_colored_red", "machine_crucible", "slag", "nuke_gadget", "missile_generic",
        "ammo_arty", "rbmk_console", "rbmk_key_pad", "ore_uranium_scorched", "stamp_obsidian_plate"]
for x in spot:
    print(x, "block" if x in blocks else "-", "item" if x in items else "-")
