import json, os, glob

ROOT = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(ROOT, "src", "main", "resources")
ORIG = os.path.join(ROOT, "..", "src", "main", "resources", "assets", "hbm", "lang")

def dump(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")

def bs(name, variants):
    dump(os.path.join(RES, "assets/hbm/blockstates", name + ".json"), {"variants": variants})

def bmodel(name, obj):
    dump(os.path.join(RES, "assets/hbm/models/block", name + ".json"), obj)

def imodel(name, obj):
    dump(os.path.join(RES, "assets/hbm/models/item", name + ".json"), obj)

def loot(name, obj):
    dump(os.path.join(RES, "data/hbm/loot_tables/blocks", name + ".json"), obj)

def recipe(name, obj):
    dump(os.path.join(RES, "data/hbm/recipes", name + ".json"), obj)

def cube_all(tex):
    return {"parent": "minecraft:block/cube_all", "textures": {"all": tex}}

# --- slab families: (single, double, [(baseid, texture), ...]) ---
FAMILIES = [
    ("brick_slab", "brick_double_slab", [
        ("reinforced_stone", "reinforced_stone"), ("reinforced_brick", "reinforced_brick"),
        ("brick_obsidian", "brick_obsidian"), ("brick_light", "brick_light"),
        ("brick_compound", "brick_compound"), ("brick_asbestos", "brick_asbestos"),
        ("brick_fire", "brick_fire")]),
    ("concrete_brick_slab", "concrete_brick_double_slab", [
        ("brick_concrete", "brick_concrete"), ("brick_concrete_mossy", "brick_concrete_mossy"),
        ("brick_concrete_cracked", "brick_concrete_cracked"), ("brick_concrete_broken", "brick_concrete_broken"),
        ("brick_ducrete", "brick_ducrete")]),
    ("concrete_slab", "concrete_double_slab", [
        ("concrete_smooth", "concrete"), ("concrete", "concrete_tile"),
        ("concrete_asbestos", "concrete_asbestos"), ("ducrete_smooth", "ducrete"),
        ("ducrete", "ducrete_tile"), ("asphalt", "asphalt")]),
]

for single, double, bases in FAMILIES:
    variants = {}
    dvariants = {}
    for i, (base, tex) in enumerate(bases):
        bmodel(f"{single}_{i}", {"parent": "minecraft:block/slab",
                                 "textures": {"bottom": f"hbm:block/{tex}", "top": f"hbm:block/{tex}", "side": f"hbm:block/{tex}"}})
        bmodel(f"{single}_{i}_top", {"parent": "minecraft:block/slab_top",
                                     "textures": {"bottom": f"hbm:block/{tex}", "top": f"hbm:block/{tex}", "side": f"hbm:block/{tex}"}})
        bmodel(f"{single}_{i}_double", cube_all(f"hbm:block/{tex}"))
        for t in ("bottom", "top", "double"):
            model = f"hbm:block/{single}_{i}" + ("_top" if t == "top" else "_double" if t == "double" else "")
            for w in ("false", "true"):
                variants[f"type={t},variant={i},waterlogged={w}"] = {"model": model}
        dvariants[f"variant={i}"] = {"model": f"hbm:block/{single}_{i}_double"}
    # the shared variant property spans 0..6 for every family; unused states reuse the last model
    last = len(bases) - 1
    for i in range(len(bases), 7):
        for t in ("bottom", "top", "double"):
            model = f"hbm:block/{single}_{last}" + ("_top" if t == "top" else "_double" if t == "double" else "")
            for w in ("false", "true"):
                variants[f"type={t},variant={i},waterlogged={w}"] = {"model": model}
        dvariants[f"variant={i}"] = {"model": f"hbm:block/{single}_{last}_double"}
    bs(single, variants)
    bs(double, dvariants)
    # item models with variant overrides
    def item_model(base_model, n):
        ov = []
        for i in range(1, n):
            ov.append({"predicate": {"hbm:variant": i / (n - 1)}, "model": f"hbm:block/{base_model}_{i}"})
        return {"parent": f"hbm:block/{base_model}_0", "overrides": ov}
    imodel(single, item_model(single, len(bases)))
    # double item: parent is the double cube of variant 0; overrides point at double cubes
    ov = [{"predicate": {"hbm:variant": i / (len(bases) - 1)}, "model": f"hbm:block/{single}_{i}_double"}
          for i in range(1, len(bases))]
    imodel(double, {"parent": f"hbm:block/{single}_0_double", "overrides": ov})
    # loot: single drops 1 (2 for native double state), double drops 2; variant via copy_state
    def slab_loot(block, item, vprop_block):
        return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"hbm:{item}", "functions": [
                {"function": "minecraft:set_count", "count": 2, "conditions": [
                    {"condition": "minecraft:block_state_property", "block": f"hbm:{block}",
                     "properties": {"type": "double"}}]},
                {"function": "minecraft:copy_state", "block": f"hbm:{vprop_block}", "properties": ["variant"]},
                {"function": "minecraft:explosion_decay"}]}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
    loot(single, slab_loot(single, single, single))
    dl = {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": f"hbm:{single}", "functions": [
            {"function": "minecraft:set_count", "count": 2},
            {"function": "minecraft:copy_state", "block": f"hbm:{double}", "properties": ["variant"]},
            {"function": "minecraft:explosion_decay"}]}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
    loot(double, dl)
    # recipes: ### of base -> 6 single slabs with the variant tag
    for i, (base, tex) in enumerate(bases):
        recipe(f"{single}_{i}", {
            "type": "minecraft:crafting_shaped", "category": "building",
            "pattern": ["###"], "key": {"#": {"item": f"hbm:{base}"}},
            "result": {"item": f"hbm:{single}", "count": 6,
                       "nbt": "{BlockStateTag:{variant:\"%d\"}}" % i} if i else
                      {"item": f"hbm:{single}", "count": 6}})

# --- standalone blocks ---
bs("dungeon_spawner", {"": {"model": "hbm:block/dungeon_spawner"}})
bmodel("dungeon_spawner", cube_all("hbm:block/dungeon_spawner"))
imodel("dungeon_spawner", {"parent": "hbm:block/dungeon_spawner"})
loot("dungeon_spawner", {"type": "minecraft:block", "pools": []})

bs("meteor_spawner", {"": {"model": "hbm:block/meteor_spawner"}})
bmodel("meteor_spawner", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "bottom": "hbm:block/meteor_polished", "top": "hbm:block/meteor_spawner_top",
    "side": "hbm:block/meteor_spawner_side"}})
imodel("meteor_spawner", {"parent": "hbm:block/meteor_spawner"})
loot("meteor_spawner", {"type": "minecraft:block", "pools": []})  # original getItemDropped -> null

bs("event_tester", {"": {"model": "hbm:block/event_tester"}})
bmodel("event_tester", cube_all("hbm:block/event_tester"))
imodel("event_tester", {"parent": "hbm:block/event_tester"})
loot("event_tester", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
    {"type": "minecraft:item", "name": "hbm:event_tester"}]}]})

obj_variants = {f"facing={d}": {"model": "hbm:block/obj_tester"} for d in ("north", "east", "south", "west")}
bs("obj_tester", obj_variants)
bmodel("obj_tester", cube_all("hbm:block/test_render"))
imodel("obj_tester", {"parent": "hbm:block/obj_tester"})
loot("obj_tester", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
    {"type": "minecraft:item", "name": "hbm:obj_tester"}]}]})

# --- wood barrier: multipart panels (post + two rails) and top frame ---
def barrier_panel(side):
    t = "hbm:block/wood_barrier"
    if side == "north":
        els = [[7, 0, 0, 9, 16, 2], [0, 1, 0, 16, 7, 2], [0, 9, 0, 16, 15, 2]]
    elif side == "south":
        els = [[7, 0, 14, 9, 16, 16], [0, 1, 14, 16, 7, 16], [0, 9, 14, 16, 15, 16]]
    elif side == "west":
        els = [[0, 0, 7, 2, 16, 9], [0, 1, 0, 2, 7, 16], [0, 9, 0, 2, 15, 16]]
    else:
        els = [[14, 0, 7, 16, 16, 9], [14, 1, 0, 16, 7, 16], [14, 9, 0, 16, 15, 16]]
    return {"textures": {"all": t},
            "elements": [{"from": e[:3], "to": e[3:], "faces": {d: {"texture": "#all"} for d in
                        ("north", "south", "east", "west", "up", "down")}} for e in els]}

for s in ("north", "south", "west", "east"):
    bmodel(f"wood_barrier_panel_{s}", barrier_panel(s))

top = {"textures": {"all": "hbm:block/wood_barrier"},
       "elements": [{"from": e[:3], "to": e[3:], "faces": {d: {"texture": "#all"} for d in
                     ("north", "south", "east", "west", "up", "down")}}
                    for e in ([0, 14, 0, 2, 15, 16], [14, 14, 0, 16, 15, 16],
                              [0, 15, 1, 16, 16, 7], [0, 15, 9, 16, 16, 15])]}
bmodel("wood_barrier_top", top)

opp = {"north": "south", "south": "north", "west": "east", "east": "west"}
parts = []
for s in ("north", "south", "west", "east"):
    parts.append({"when": {s: "true"}, "apply": {"model": f"hbm:block/wood_barrier_panel_{s}"}})
    parts.append({"when": {"facing": opp[s]}, "apply": {"model": f"hbm:block/wood_barrier_panel_{s}"}})
parts.append({"when": {"up": "true"}, "apply": {"model": "hbm:block/wood_barrier_top"}})
dump(os.path.join(RES, "assets/hbm/blockstatespk/wood_barrier.json"), {"multipart": parts})  # placeholder removed below
mp_path = os.path.join(RES, "assets/hbm/blockstates/wood_barrier.json")
dump(mp_path, {"multipart": parts})
placeholder = os.path.join(RES, "assets/hbm/blockstatespk/wood_barrier.json")
if os.path.exists(placeholder):
    os.remove(placeholder)
    os.rmdir(os.path.dirname(placeholder))

# item model follows the original inventory render bounds (centre post + two rails)
inv_els = [[7, 0, 7, 9, 16, 9], [8, 1, 0, 9, 7.56, 16], [8, 9, 0, 9, 15, 16]]
bmodel("wood_barrier_item", {"textures": {"all": "hbm:block/wood_barrier"},
       "elements": [{"from": e[:3], "to": e[3:], "faces": {d: {"texture": "#all"} for d in
                     ("north", "south", "east", "west", "up", "down")}} for e in inv_els]})
imodel("wood_barrier", {"parent": "hbm:block/wood_barrier_item"})
loot("wood_barrier", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
    {"type": "minecraft:item", "name": "hbm:wood_barrier"}]}]})
recipe("wood_barrier", {
    "type": "minecraft:crafting_shaped", "category": "building",
    "pattern": ["SFS", "SFS"],
    "key": {"S": {"tag": "minecraft:wooden_slabs"}, "F": {"item": "minecraft:oak_fence"}},
    "result": {"item": "hbm:wood_barrier", "count": 8}})

# --- pickaxe tag (merge #hbm:final1_mineable into the shared pickaxe tag) ---
dump(os.path.join(RES, "data/hbm/tags/blocks/final1_mineable.json"), {
    "replace": False,
    "values": ["hbm:brick_slab", "hbm:brick_double_slab", "hbm:concrete_brick_slab",
               "hbm:concrete_brick_double_slab", "hbm:concrete_slab", "hbm:concrete_double_slab",
               "hbm:dungeon_spawner", "hbm:meteor_spawner", "hbm:event_tester", "hbm:obj_tester"]})

# --- language fragments for the 10 locales ---
LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

def lang_map(code):
    name = code.upper().replace("_", "_")
    # files: de_DE.lang, en_US.lang, pt_BR.lang ...
    parts = code.split("_")
    fname = parts[0] + "_" + parts[1].upper() + ".lang"
    path = os.path.join(ORIG, fname)
    out = {}
    if not os.path.exists(path):
        return out
    with open(path, encoding="utf-8", errors="replace") as f:
        for line in f:
            line = line.rstrip("\n")
            if "=" in line and not line.startswith("#"):
                k, v = line.split("=", 1)
                out[k.strip()] = v.strip()
    return out

en = lang_map("en_us")
DEBUG = {"dungeon_spawner": "Dungeon Spawner (DEBUG)", "event_tester": "Event Tester (DEBUG)",
         "obj_tester": "Obj Tester (DEBUG)"}

for code in LOCALES:
    loc = lang_map(code)
    frag = {}
    for single, double, bases in FAMILIES:
        for base, tex in bases:
            k = f"tile.{single}.{base}.name"
            frag[f"block.hbm.{single}.variant.{base}"] = loc.get(k) or en.get(k, "")
        v0 = f"tile.{single}.{bases[0][0]}.name"
        frag[f"block.hbm.{single}"] = loc.get(v0) or en.get(v0, "")
        frag[f"block.hbm.{double}"] = frag[f"block.hbm.{single}"]
    frag["block.hbm.meteor_spawner"] = loc.get("tile.meteor_spawner.name") or en.get("tile.meteor_spawner.name", "")
    frag["block.hbm.wood_barrier"] = loc.get("tile.wood_barrier.name") or en.get("tile.wood_barrier.name", "")
    for bid, en_name in DEBUG.items():
        frag[f"block.hbm.{bid}"] = loc.get(f"tile.{bid}.name") or en_name
    dump(os.path.join(ROOT, "merge", "final1", f"lang_{code}.json"), frag)
    print(code, len(frag), "keys")

print("done")
