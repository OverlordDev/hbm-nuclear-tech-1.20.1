#!/usr/bin/env python3
"""Generate the parts2 resources and lang fragments.

Reads the 1.7.10 textures and lang files, writes the 1.20.1 item models, item tags, recipes,
textures and the per-locale lang fragments under merge/parts2. Everything is UTF-8.
"""
import io
import json
import os
import shutil
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PORT = os.path.join(ROOT, "port-1.20.1")
SRC = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm")
OUT = os.path.join(ROOT, "merge", "parts2")
MODEL_DIR = os.path.join(PORT, "src", "main", "resources", "assets", "hbm", "models", "item")
TEX_DIR = os.path.join(PORT, "src", "main", "resources", "assets", "hbm", "textures", "item")
TAG_DIR = os.path.join(PORT, "src", "main", "resources", "data", "forge", "tags", "items")
RECIPE_DIR = os.path.join(PORT, "src", "main", "resources", "data", "hbm", "recipes")

BOLTS = [
    ("bolt_tungsten", "tungsten"),
    ("bolt_lead", "lead"),
    ("bolt_steel", "steel"),
]
CAST_PLATES = [
    ("plate_cast_iron", "iron"),
    ("plate_cast_gold", "gold"),
    ("plate_cast_titanium", "titanium"),
    ("plate_cast_copper", "copper"),
    ("plate_cast_tungsten", "tungsten"),
    ("plate_cast_aluminium", "aluminum"),
    ("plate_cast_lead", "lead"),
    ("plate_cast_steel", "steel"),
]
SHELLS = [
    ("shell_titanium", "titanium"),
    ("shell_copper", "copper"),
    ("shell_aluminium", "aluminum"),
    ("shell_steel", "steel"),
]
GOLD_WIRES = [("wire_fine_gold", "wire_gold"), ("wire_dense_gold", "wire_dense_gold")]
COMPONENTS = ["coil_gold", "coil_gold_torus", "crt_display", "centrifuge_element", "turbine_titanium"]

LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(value, handle, ensure_ascii=False, indent=2)
        handle.write("\n")


def model(name, texture):
    write_json(os.path.join(MODEL_DIR, name + ".json"), {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "hbm:item/" + texture},
    })


def item_values(*paths):
    return {"replace": False, "values": list(paths)}


def shaped(pattern, keys, result, count):
    return {
        "type": "minecraft:crafting_shaped",
        "pattern": pattern,
        "key": keys,
        "result": {"item": result, "count": count},
    }


def tag_ingredient(path):
    return {"tag": path}


def item_ingredient(item):
    return {"item": item}


def append_tag_values(path, values):
    with io.open(path, encoding="utf-8") as handle:
        data = json.load(handle)
    for value in values:
        if value not in data["values"]:
            data["values"].append(value)
    write_json(path, data)


def remap(source, light, dark):
    image = Image.open(source).convert("RGBA")
    pixels = []
    for r, g, b, a in image.getdata():
        def shift(value, target_light, target_dark):
            fraction = (value - 255) / (80 - 255)
            return int(target_light + fraction * (target_dark - target_light)) & 0xFF
        pixels.append((shift(r, (light >> 16) & 0xFF, (dark >> 16) & 0xFF),
                       shift(g, (light >> 8) & 0xFF, (dark >> 8) & 0xFF),
                       shift(b, light & 0xFF, dark & 0xFF), a))
    image.putdata(pixels)
    return image


def copy_texture(name):
    source = os.path.join(SRC, "textures", "items", name + ".png")
    target = os.path.join(TEX_DIR, name + ".png")
    os.makedirs(TEX_DIR, exist_ok=True)
    shutil.copyfile(source, target)


def read_lang(name):
    values = {}
    with io.open(os.path.join(SRC, "lang", name + ".lang"), encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n")
            if "=" in line and not line.startswith("#"):
                key, value = line.split("=", 1)
                values[key] = value
    return values


def build_lang_values(locale, english):
    def lookup(key):
        return locale.get(key) or english[key]

    def composed(pattern_key, material_key):
        pattern = lookup(pattern_key)
        material = lookup(material_key)
        return pattern.replace("%s", material, 1).strip()

    values = {}
    for item, tag in BOLTS:
        values["item.hbm." + item] = composed("item.boltntm.name", "hbmmat." + tag)
    for item, tag in CAST_PLATES:
        values["item.hbm." + item] = composed("item.plate_cast.name", "hbmmat." + tag)
    for item, tag in SHELLS:
        values["item.hbm." + item] = composed("item.shellntm.name", "hbmmat." + tag)
    values["item.hbm.wire_fine_gold"] = composed("item.wire_fine.name", "hbmmat.gold")
    values["item.hbm.wire_dense_gold"] = composed("item.wire_dense.name", "hbmmat.gold")
    for item in COMPONENTS:
        values["item.hbm." + item] = lookup("item." + item + ".name").strip()
    return values


def main():
    os.makedirs(OUT, exist_ok=True)

    # ---- textures ---------------------------------------------------------
    for name in ["bolt", "plate_cast", "shell", "wire_gold", "coil_gold", "coil_gold_torus",
                 "crt_display", "centrifuge_element", "turbine_titanium", "plate_cast_bismuth"]:
        copy_texture(name)
    remap(os.path.join(SRC, "textures", "items", "wire_dense.png"), 0xFFFF8B, 0xC26E00).save(
        os.path.join(TEX_DIR, "wire_dense_gold.png"))

    # ---- item models ------------------------------------------------------
    for item, _tag in BOLTS:
        model(item, "bolt")
    for item, _tag in CAST_PLATES:
        model(item, "plate_cast")
    for item, _tag in SHELLS:
        model(item, "shell")
    for item, texture in GOLD_WIRES:
        model(item, texture)
    for item in COMPONENTS:
        model(item, item)

    # ---- item tags --------------------------------------------------------
    write_json(os.path.join(TAG_DIR, "bolts.json"),
               item_values(*["hbm:" + item for item, _tag in BOLTS]))
    for item, tag in BOLTS:
        write_json(os.path.join(TAG_DIR, "bolts", tag + ".json"), item_values("hbm:" + item))

    write_json(os.path.join(TAG_DIR, "plates", "cast.json"),
               item_values(*["hbm:" + item for item, _tag in CAST_PLATES]))
    for item, tag in CAST_PLATES:
        write_json(os.path.join(TAG_DIR, "plates", "cast_" + tag + ".json"), item_values("hbm:" + item))

    write_json(os.path.join(TAG_DIR, "shells.json"),
               item_values(*["hbm:" + item for item, _tag in SHELLS]))
    for item, tag in SHELLS:
        write_json(os.path.join(TAG_DIR, "shells", tag + ".json"), item_values("hbm:" + item))

    write_json(os.path.join(TAG_DIR, "wires", "fine", "gold.json"), item_values("hbm:wire_fine_gold"))
    write_json(os.path.join(TAG_DIR, "wires", "dense", "gold.json"), item_values("hbm:wire_dense_gold"))
    append_tag_values(os.path.join(TAG_DIR, "wires", "fine.json"), ["hbm:wire_fine_gold"])
    append_tag_values(os.path.join(TAG_DIR, "wires", "dense.json"), ["hbm:wire_dense_gold"])

    # ---- recipes ----------------------------------------------------------
    for item, tag in BOLTS:
        write_json(os.path.join(RECIPE_DIR, item + "_from_ingots.json"), shaped(
            ["#", "#"], {"#": tag_ingredient("forge:ingots/" + tag)}, "hbm:" + item, 16))

    write_json(os.path.join(RECIPE_DIR, "plate_cast_iron_from_steel_bolts.json"), shaped(
        ["BPB", "BPB", "BPB"],
        {"B": tag_ingredient("forge:bolts/steel"), "P": tag_ingredient("forge:plates/iron")},
        "hbm:plate_cast_iron", 1))

    for metal, ingot in [("iron", "iron"), ("steel", "steel")]:
        write_json(os.path.join(RECIPE_DIR, "coil_gold_from_" + ingot + "_ingot.json"), shaped(
            ["WWW", "WIW", "WWW"],
            {"W": tag_ingredient("forge:wires/fine/gold"), "I": tag_ingredient("forge:ingots/" + ingot)},
            "hbm:coil_gold", 1))
        write_json(os.path.join(RECIPE_DIR, "coil_gold_torus_from_" + metal + "_plate.json"), shaped(
            [" C ", "CPC", " C "],
            {"C": item_ingredient("hbm:coil_gold"), "P": tag_ingredient("forge:plates/" + metal)},
            "hbm:coil_gold_torus", 2))

    write_json(os.path.join(RECIPE_DIR, "gold_ingot_from_wire_fine.json"), shaped(
        ["###", "###", "###"], {"#": tag_ingredient("forge:wires/fine/gold")},
        "minecraft:gold_ingot", 1))

    write_json(os.path.join(RECIPE_DIR, "crt_display.json"), shaped(
        [" A ", "SGS", " T "],
        {"A": tag_ingredient("forge:dusts/aluminum"), "S": tag_ingredient("forge:plates/steel"),
         "G": tag_ingredient("forge:glass_panes"), "T": item_ingredient("hbm:circuit_vacuum_tube")},
        "hbm:crt_display", 4))

    # ---- lang fragments ---------------------------------------------------
    english = read_lang("en_US")
    for name in LOCALES:
        locale = read_lang(name)
        values = build_lang_values(locale, english)
        assert len(values) == len(BOLTS) + len(CAST_PLATES) + len(SHELLS) + len(GOLD_WIRES) + len(COMPONENTS)
        for key, value in values.items():
            assert value, "empty value for " + key + " in " + name
        write_json(os.path.join(OUT, "lang_" + name.lower() + ".json"), values)

    print("parts2 assets generated:",
          len(BOLTS) + len(CAST_PLATES) + len(SHELLS) + len(GOLD_WIRES) + len(COMPONENTS), "items,",
          len(LOCALES), "locales")


if __name__ == "__main__":
    main()
