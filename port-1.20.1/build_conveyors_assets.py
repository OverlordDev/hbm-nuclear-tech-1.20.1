"""Builds the conveyor slice assets: models, blockstates, item models, loot tables, the pickaxe
tag, the copied animated textures and the ten lang fragments.

Run from the port root: python build_conveyors_assets.py
"""

import json
import os
import shutil

ROOT = os.path.dirname(os.path.abspath(__file__))
ORIGINAL = os.path.join(ROOT, "..", "src", "main", "resources", "assets", "hbm")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm")
DATA = os.path.join(ROOT, "src", "main", "resources", "data")
MERGE = os.path.join(ROOT, "merge", "conveyors")
MERGE_ROOT = os.path.join(ROOT, "..", "merge", "conveyors")


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(value, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def texture(name):
    return "hbm:block/" + name


def belt_model(texture_name, curve=None):
    top = texture(texture_name + ("_curve_left" if curve == "left" else "_curve_right" if curve == "right" else ""))
    return {
        "parent": "block/block",
        "textures": {
            "particle": top,
            "top": top,
            "side": texture("conveyor_side"),
            "bottom": texture(texture_name),
        },
        "elements": [
            {
                "from": [0, 0, 0],
                "to": [16, 4, 16],
                "faces": {
                    "down": {"texture": "#bottom"},
                    "up": {"texture": "#top"},
                    "north": {"texture": "#side"},
                    "south": {"texture": "#side"},
                    "west": {"texture": "#side"},
                    "east": {"texture": "#side"},
                },
            }
        ],
    }


def box(x1, y1, z1, x2, y2, z2, faces):
    return {"from": [x1, y1, z1], "to": [x2, y2, z2], "faces": faces}


def all_faces(key):
    return {side: {"texture": key} for side in ("down", "up", "north", "south", "west", "east")}


def chute_model():
    concrete = "#concrete"
    grate = "#grate"
    belt = "#belt"
    elements = [
        box(0, 0, 0, 4, 16, 4, all_faces(concrete)),
        box(12, 0, 0, 16, 16, 4, all_faces(concrete)),
        box(0, 0, 12, 4, 16, 16, all_faces(concrete)),
        box(12, 0, 12, 16, 16, 16, all_faces(concrete)),
        box(2, 4, 4, 3, 16, 12, all_faces(grate)),
        box(13, 4, 4, 14, 16, 12, all_faces(grate)),
        box(4, 4, 2, 12, 16, 3, all_faces(grate)),
        box(4, 4, 13, 12, 16, 14, all_faces(grate)),
        box(4, 0, 4, 12, 4, 12, all_faces(belt)),
    ]
    return {
        "parent": "block/block",
        "textures": {
            "particle": texture("concrete"),
            "concrete": texture("concrete"),
            "grate": texture("grate_top"),
            "belt": texture("conveyor"),
        },
        "elements": elements,
    }


def lift_model():
    concrete = "#concrete"
    belt = "#belt"
    elements = [
        box(0, 0, 0, 4, 16, 4, all_faces(concrete)),
        box(12, 0, 0, 16, 16, 4, all_faces(concrete)),
        box(0, 0, 12, 4, 16, 16, all_faces(concrete)),
        box(12, 0, 12, 16, 16, 16, all_faces(concrete)),
        box(4, 0, 4, 12, 16, 5, all_faces(belt)),
        box(4, 0, 4, 12, 1, 12, {"down": {"texture": "#iron"}, "up": {"texture": "#iron"},
                                   "north": {"texture": "#iron"}, "south": {"texture": "#iron"},
                                   "west": {"texture": "#iron"}, "east": {"texture": "#iron"}}),
    ]
    return {
        "parent": "block/block",
        "textures": {
            "particle": texture("concrete"),
            "concrete": texture("concrete"),
            "belt": texture("conveyor"),
            "iron": "minecraft:block/iron_block",
        },
        "elements": elements,
    }


BELTS = {
    "conveyor": "conveyor",
    "conveyor_express": "conveyor_express",
    "conveyor_double": "conveyor_double",
    "conveyor_triple": "conveyor_triple",
}

FACINGS = [("north", 0), ("east", 90), ("south", 180), ("west", 270)]


def build_models():
    models = os.path.join(ASSETS, "models", "block")
    states = os.path.join(ASSETS, "blockstates")
    items = os.path.join(ASSETS, "models", "item")

    for block, texture_name in BELTS.items():
        write_json(os.path.join(models, block + ".json"), belt_model(texture_name))
        write_json(os.path.join(models, block + "_curve_left.json"), belt_model(texture_name, "left"))
        write_json(os.path.join(models, block + "_curve_right.json"), belt_model(texture_name, "right"))
        variants = {}
        for facing, y in FACINGS:
            variants["facing=%s,curve=straight" % facing] = {"model": "hbm:" + block, "y": y}
            variants["facing=%s,curve=left" % facing] = {"model": "hbm:" + block + "_curve_left", "y": y}
            variants["facing=%s,curve=right" % facing] = {"model": "hbm:" + block + "_curve_right", "y": y}
        write_json(os.path.join(states, block + ".json"), {"variants": variants})
        write_json(os.path.join(items, block + ".json"), {"parent": "hbm:" + block})

    write_json(os.path.join(models, "conveyor_chute.json"), chute_model())
    write_json(os.path.join(models, "conveyor_lift.json"), lift_model())
    for block in ("conveyor_chute", "conveyor_lift"):
        variants = {"facing=%s" % facing: {"model": "hbm:" + block, "y": y} for facing, y in FACINGS}
        write_json(os.path.join(states, block + ".json"), {"variants": variants})
        write_json(os.path.join(items, block + ".json"), {"parent": "hbm:" + block})


def build_loot():
    for block in list(BELTS) + ["conveyor_chute", "conveyor_lift"]:
        write_json(os.path.join(DATA, "hbm", "loot_tables", "blocks", block + ".json"), {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "hbm:" + block}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
        })


def build_tag():
    write_json(os.path.join(DATA, "hbm", "tags", "blocks", "conveyors_mineable.json"), {
        "replace": False,
        "values": ["hbm:conveyor", "hbm:conveyor_express", "hbm:conveyor_double",
                   "hbm:conveyor_triple", "hbm:conveyor_chute", "hbm:conveyor_lift"],
    })


def build_textures():
    source = os.path.join(ORIGINAL, "textures", "blocks")
    target = os.path.join(ASSETS, "textures", "block")
    os.makedirs(target, exist_ok=True)
    names = ["conveyor.png", "conveyor.png.mcmeta", "conveyor_side.png", "conveyor_side.png.mcmeta",
             "conveyor_express.png", "conveyor_express.png.mcmeta",
             "conveyor_double.png", "conveyor_double.png.mcmeta",
             "conveyor_triple.png", "conveyor_triple.png.mcmeta"]
    for variant in ("conveyor", "conveyor_express", "conveyor_double", "conveyor_triple"):
        for curve in ("left", "right"):
            name = "%s_curve_%s.png" % (variant, curve)
            names.append(name)
            names.append(name + ".mcmeta")
    for name in names:
        shutil.copyfile(os.path.join(source, name), os.path.join(target, name))


LANG_CODES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
ORIGINAL_CODES = {"de_de": "de_DE", "en_us": "en_US", "fr_fr": "fr_FR", "it_it": "it_IT",
                  "ja_jp": "ja_JP", "pl_pl": "pl_PL", "pt_br": "pt_BR", "ru_ru": "ru_RU",
                  "uk_ua": "uk_UA", "zh_cn": "zh_CN"}
BLOCKS = ["conveyor", "conveyor_express", "conveyor_double", "conveyor_triple",
          "conveyor_chute", "conveyor_lift"]


def read_lang(code):
    values = {}
    path = os.path.join(ORIGINAL, "lang", ORIGINAL_CODES[code] + ".lang")
    with open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


def build_lang():
    english = read_lang("en_us")
    fragments = {}
    for code in LANG_CODES:
        values = read_lang(code)
        fragment = {}
        for block in BLOCKS:
            for suffix in ("name", "desc"):
                key = "tile.%s.%s" % (block, suffix)
                value = values.get(key, english.get(key))
                if value is None:
                    continue
                fragment["block.hbm.%s%s" % (block, "" if suffix == "name" else ".desc")] = \
                    value.replace("$", "\n")
        fragments[code] = fragment
        write_json(os.path.join(MERGE, "lang_%s.json" % code), fragment)
        write_json(os.path.join(MERGE_ROOT, "lang_%s.json" % code), fragment)
    return fragments


if __name__ == "__main__":
    build_models()
    build_loot()
    build_tag()
    build_textures()
    fragments = build_lang()
    print("models, loot, tag and textures written")
    for code, fragment in fragments.items():
        print(code, len(fragment), "lang keys")
