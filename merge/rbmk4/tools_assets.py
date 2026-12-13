import json, io, os, shutil

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-rbmk4"
SRC_TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "textures", "blocks", "rbmk")
RES = os.path.join(ROOT, "port-1.20.1", "src", "main", "resources")
TEX = os.path.join(RES, "assets", "hbm", "textures", "block")
ASSETS = os.path.join(RES, "assets", "hbm")
DATA = os.path.join(RES, "data", "hbm")
LANG_SRC = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "lang")
MERGE = os.path.join(ROOT, "merge", "rbmk4")
os.makedirs(MERGE, exist_ok=True)

textures = [
    "rbmk_control_auto_side.png", "rbmk_control_auto_top.png",
    "rbmk_control_reasim_auto_side.png", "rbmk_control_reasim_auto_top.png", "rbmk_control_reasim_auto_bottom.png",
    "rbmk_control_reasim_side.png", "rbmk_control_reasim_top.png", "rbmk_control_reasim_bottom.png",
    "rbmk_element_reasim_side.png", "rbmk_element_reasim_top.png",
    "rbmk_element_reasim_mod_side.png", "rbmk_element_reasim_mod_top.png",
    "rbmk_debris.png", "rbmk_debris_burning.png", "rbmk_debris_digamma.png", "rbmk_debris_radiating.png",
]
for name in textures:
    shutil.copyfile(os.path.join(SRC_TEX, name), os.path.join(TEX, name))
print("textures copied:", len(textures))

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(obj, handle, indent=2, ensure_ascii=False)
        handle.write("\n")

blocks = {
    "rbmk_control_auto": ("rbmk_control_auto_side", "rbmk_control_auto_top", "rbmk_control_auto_top"),
    "rbmk_control_reasim": ("rbmk_control_reasim_side", "rbmk_control_reasim_top", "rbmk_control_reasim_bottom"),
    "rbmk_control_reasim_auto": ("rbmk_control_reasim_auto_side", "rbmk_control_reasim_auto_top", "rbmk_control_reasim_auto_bottom"),
    "rbmk_rod_reasim": ("rbmk_element_reasim_side", "rbmk_element_reasim_top", "rbmk_element_reasim_top"),
    "rbmk_rod_reasim_mod": ("rbmk_element_reasim_mod_side", "rbmk_element_reasim_mod_top", "rbmk_element_reasim_mod_top"),
    "pribris": ("rbmk_debris", "rbmk_debris", "rbmk_debris"),
    "pribris_burning": ("rbmk_debris_burning", "rbmk_debris_burning", "rbmk_debris_burning"),
    "pribris_radiating": ("rbmk_debris_radiating", "rbmk_debris_radiating", "rbmk_debris_radiating"),
    "pribris_digamma": ("rbmk_debris_digamma", "rbmk_debris_digamma", "rbmk_debris_digamma"),
}
for block_id, (side, top, bottom) in blocks.items():
    write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"),
               {"variants": {"": {"model": "hbm:block/" + block_id}}})
    if side == top == bottom:
        model = {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/" + side}}
    else:
        model = {"parent": "minecraft:block/cube_bottom_top",
                 "textures": {"side": "hbm:block/" + side, "top": "hbm:block/" + top, "bottom": "hbm:block/" + bottom}}
    write_json(os.path.join(ASSETS, "models", "block", block_id + ".json"), model)
    write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"), {"parent": "hbm:block/" + block_id})
    write_json(os.path.join(DATA, "loot_tables", "blocks", block_id + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + block_id}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]
        }]
    })
print("block assets written:", len(blocks))

write_json(os.path.join(DATA, "tags", "blocks", "rbmk_stage3.json"), {
    "replace": False,
    "values": [
        "hbm:rbmk_control_auto",
        "hbm:rbmk_control_reasim",
        "hbm:rbmk_control_reasim_auto",
        "hbm:rbmk_rod_reasim",
        "hbm:rbmk_rod_reasim_mod",
    ],
})

pickaxe_path = os.path.join(RES, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
with io.open(pickaxe_path, encoding="utf-8") as handle:
    pickaxe = json.load(handle)
if "#hbm:rbmk_stage3" not in pickaxe["values"]:
    pickaxe["values"].append("#hbm:rbmk_stage3")
    write_json(pickaxe_path, pickaxe)
print("pickaxe tag extended")

# Language fragments.
KEYS = [
    ("block.hbm.rbmk_control_auto", "tile.rbmk_control_auto.name"),
    ("block.hbm.rbmk_control_reasim", "tile.rbmk_control_reasim.name"),
    ("block.hbm.rbmk_control_reasim_auto", "tile.rbmk_control_reasim_auto.name"),
    ("block.hbm.rbmk_rod_reasim", "tile.rbmk_rod_reasim.name"),
    ("block.hbm.rbmk_rod_reasim_mod", "tile.rbmk_rod_reasim_mod.name"),
    ("block.hbm.pribris", "tile.pribris.name"),
    ("block.hbm.pribris_burning", "tile.pribris_burning.name"),
    ("block.hbm.pribris_digamma", "tile.pribris_digamma.name"),
    ("block.hbm.pribris_radiating", "tile.pribris_radiating.name"),
    ("container.rbmkControlAuto", "container.rbmkControlAuto"),
    ("container.rbmkControl", "container.rbmkControl"),
    ("container.rbmkReaSim", "container.rbmkReaSim"),
]

def read_lang(code):
    values = {}
    with io.open(os.path.join(LANG_SRC, code + ".lang"), encoding="utf-8") as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values

locales = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]
en = read_lang("en_US")
report = []
for locale in locales:
    values = read_lang(locale)
    fragment = {}
    missing = []
    for out_key, src_key in KEYS:
        if src_key in values:
            fragment[out_key] = values[src_key]
        else:
            fragment[out_key] = en[src_key]
            missing.append(out_key)
    name = "lang_" + locale.lower() + ".json"
    write_json(os.path.join(MERGE, name), fragment)
    report.append((name, len(fragment), missing))

for name, count, missing in report:
    print(name, count, "missing->en:", ",".join(missing) if missing else "none")
