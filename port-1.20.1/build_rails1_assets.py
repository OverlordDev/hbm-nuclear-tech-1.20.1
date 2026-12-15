import json
import os
import shutil
from pathlib import Path

PORT = Path(__file__).resolve().parent
ORIG = PORT.parent
ASSETS = PORT / "src/main/resources/assets/hbm"
DATA = PORT / "src/main/resources/data"
ORIG_ASSETS = ORIG / "src/main/resources/assets/hbm"
MERGE = PORT / "merge/rails1"
MERGE.mkdir(parents=True, exist_ok=True)


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")


def copy_exact(src, dst):
    dst.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(src, dst)


# ---- original textures (byte-identical) ----
TEXTURES = [
    "rail_booster", "rail_highspeed", "rail_narrow", "rail_narrow_turned", "rail_narrow_neo",
    "rail_standard_straight", "rail_standard_buffer", "rail_switch_sign", "rail_switch_sign_flipped",
    "rail_wood", "rail_wood_turned",
]
for name in TEXTURES:
    copy_exact(ORIG_ASSETS / "textures/blocks" / (name + ".png"), ASSETS / "textures/block" / (name + ".png"))

# ---- original OBJ models (byte-identical) ----
OBJS = [
    "rail_narrow", "rail_narrow_bend", "rail_standard", "rail_standard_short", "rail_standard_bend",
    "rail_standard_bend_wide", "rail_standard_bend_wide9", "rail_standard_ramp", "rail_standard_buffer",
    "rail_standard_switch", "rail_standard_switch_flipped",
]
for name in OBJS:
    copy_exact(ORIG_ASSETS / "models/blocks" / (name + ".obj"), ASSETS / "models/blocks" / (name + ".obj"))

# ---- four generic rails ----
GENERIC = [
    # id, straight texture, curve texture
    ("rail_wood", "rail_wood", "rail_wood_turned"),
    ("rail_narrow", "rail_narrow", "rail_narrow_turned"),
    ("rail_highspeed", "rail_highspeed", "rail_highspeed"),
    ("rail_booster", "rail_booster", "rail_booster"),
]
for rid, base, curve in GENERIC:
    write_json(ASSETS / "models/block" / (rid + ".json"),
               {"parent": "minecraft:block/rail_flat", "textures": {"rail": "hbm:block/" + base}})
    write_json(ASSETS / "models/block" / (rid + "_curved.json"),
               {"parent": "minecraft:block/rail_curved", "textures": {"rail": "hbm:block/" + curve}})
    write_json(ASSETS / "models/block" / (rid + "_raised_ne.json"),
               {"parent": "minecraft:block/template_rail_raised_ne", "textures": {"rail": "hbm:block/" + base}})
    write_json(ASSETS / "models/block" / (rid + "_raised_sw.json"),
               {"parent": "minecraft:block/template_rail_raised_sw", "textures": {"rail": "hbm:block/" + base}})
    write_json(ASSETS / "models/item" / (rid + ".json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:block/" + base}})
    write_json(ASSETS / "blockstates" / (rid + ".json"), {"variants": {
        "shape=ascending_east": {"model": "hbm:block/" + rid + "_raised_ne", "y": 90},
        "shape=ascending_north": {"model": "hbm:block/" + rid + "_raised_ne"},
        "shape=ascending_south": {"model": "hbm:block/" + rid + "_raised_sw"},
        "shape=ascending_west": {"model": "hbm:block/" + rid + "_raised_sw", "y": 90},
        "shape=east_west": {"model": "hbm:block/" + rid, "y": 90},
        "shape=north_east": {"model": "hbm:block/" + rid + "_curved", "y": 270},
        "shape=north_south": {"model": "hbm:block/" + rid},
        "shape=north_west": {"model": "hbm:block/" + rid + "_curved", "y": 180},
        "shape=south_east": {"model": "hbm:block/" + rid + "_curved"},
        "shape=south_west": {"model": "hbm:block/" + rid + "_curved", "y": 90},
    }})

# ---- eleven dummyable rails ----
DUMMY = [
    ("rail_narrow_straight", "rail_narrow_neo"),
    ("rail_narrow_curve", "rail_narrow_neo"),
    ("rail_large_straight", "rail_standard_straight"),
    ("rail_large_straight_short", "rail_standard_straight"),
    ("rail_large_curve", "rail_standard_straight"),
    ("rail_large_curve_7", "rail_standard_straight"),
    ("rail_large_curve_9", "rail_standard_straight"),
    ("rail_large_ramp", "rail_standard_straight"),
    ("rail_large_buffer", "rail_standard_buffer"),
    ("rail_large_switch", "rail_standard_straight"),
    ("rail_large_switch_flipped", "rail_standard_straight"),
]
DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
}
for rid, tex in DUMMY:
    model = "hbm:block/rail_empty_" + rid
    write_json(ASSETS / "models/block" / ("rail_empty_" + rid + ".json"),
               {"textures": {"particle": "hbm:block/" + tex}})
    variants = {}
    for part in ("false", "true"):
        for facing in ("down", "north", "south", "west", "east", "up"):
            variants["facing=" + facing + ",part=" + part] = {"model": model}
    write_json(ASSETS / "blockstates" / (rid + ".json"), {"variants": variants})
    write_json(ASSETS / "models/item" / (rid + ".json"),
               {"parent": "builtin/entity", "gui_light": "front",
                "textures": {"particle": "hbm:block/" + tex}, "display": DISPLAY})

# ---- all 15 block ids: loot tables, mineable lists, recipes ----
ALL = [rid for rid, _, _ in GENERIC] + [rid for rid, _ in DUMMY]
for rid in ALL:
    write_json(DATA / "hbm/loot_tables/blocks" / (rid + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + rid}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })

write_json(DATA / "hbm/tags/blocks/rails1_mineable.json",
           {"replace": False, "values": ["hbm:" + rid for rid in ALL]})
write_json(DATA / "hbm/tags/blocks/rails1_axe.json",
           {"replace": False, "values": ["hbm:rail_wood"]})
write_json(DATA / "minecraft/tags/blocks/rails.json",
           {"replace": False, "values": ["hbm:rail_wood", "hbm:rail_narrow", "hbm:rail_highspeed", "hbm:rail_booster"]})

for tag, ref in (("pickaxe.json", "#hbm:rails1_mineable"), ("axe.json", "#hbm:rails1_axe")):
    path = DATA / "minecraft/tags/blocks/mineable" / tag
    text = path.read_text(encoding="utf-8")
    if ref in text:
        continue
    marker = "\n  ]\n}"
    assert marker in text, tag
    text = text.replace(marker, ',\n    "' + ref + '"' + marker, 1)
    path.write_text(text, encoding="utf-8")


def recipe(count, pattern, key):
    return {"type": "minecraft:crafting_shaped", "pattern": pattern, "key": key,
            "result": {"item": "", "count": count}}


recipes = {
    "rail_wood": recipe(16, ["S S", "SRS", "S S"], {
        "S": {"item": "minecraft:stick"}, "R": {"item": "hbm:plant_item_rope"}}),
    "rail_narrow": recipe(64, ["S S", "S S", "S S"], {"S": {"item": "hbm:steel_beam"}}),
    "rail_highspeed": recipe(16, ["S S", "SIS", "S S"], {
        "S": {"tag": "forge:ingots/steel"}, "I": {"tag": "forge:plates/iron"}}),
    "rail_booster": recipe(6, ["S S", "CIC", "SRS"], {
        "S": {"tag": "forge:ingots/steel"}, "C": {"item": "hbm:coil_copper"},
        "I": {"tag": "forge:plates/iron"}, "R": {"tag": "forge:ingots/mingrade"}}),
}
for rid, obj in recipes.items():
    obj["result"]["item"] = "hbm:" + rid
    write_json(DATA / "hbm/recipes" / (rid + ".json"), obj)

# ---- language fragments ----
CODES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]
KEYS = [
    "rail_booster", "rail_highspeed", "rail_large_buffer", "rail_large_curve", "rail_large_curve_7",
    "rail_large_curve_9", "rail_large_ramp", "rail_large_straight", "rail_large_straight_short",
    "rail_large_switch", "rail_large_switch_flipped", "rail_narrow", "rail_narrow_curve",
    "rail_narrow_straight", "rail_wood",
]


def read_lang(code):
    out = {}
    for line in (ORIG_ASSETS / "lang" / (code + ".lang")).read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.startswith("#"):
            k, v = line.split("=", 1)
            out[k.strip()] = v.strip()
    return out


langs = {code: read_lang(code) for code in CODES}
for code in CODES:
    entries = {}
    for key in KEYS:
        full = "tile." + key + ".name"
        value = langs[code].get(full)
        if value is None:
            value = langs["en_US"].get(full)
        if value is None:
            value = langs["pt_BR"].get(full)
        entries["block.hbm." + key] = value
    path = MERGE / ("lang_" + code.lower() + ".json")
    path.write_text(json.dumps(entries, indent=4, ensure_ascii=False) + "\n", encoding="utf-8")
print("rails1 assets and language fragments written")
