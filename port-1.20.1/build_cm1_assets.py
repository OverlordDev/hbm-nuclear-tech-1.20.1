"""Build the cm1 slice resources (textures, blockstates, models, loot, tag, lang, recipes)."""
import hashlib
import json
import os
import shutil

PORT = os.path.dirname(os.path.abspath(__file__))
ORIGINAL = os.path.join(os.path.dirname(PORT), "src", "main", "resources",
                        "assets", "hbm", "textures", "blocks")
ASSETS = os.path.join(PORT, "src", "main", "resources", "assets", "hbm")
DATA = os.path.join(PORT, "src", "main", "resources", "data", "hbm")
ORIG_LANG = os.path.join(os.path.dirname(PORT), "src", "main", "resources",
                         "assets", "hbm", "lang")

# (base id, enum names, texture names, id suffixes). Index 0 keeps the original unsuffixed id.
FAMILIES = [
    ("cm_block", "cm_block", ["steel", "alloy", "desh", "tcalloy"],
     ["cm_block_steel", "cm_block_alloy", "cm_block_desh", "cm_block_tcalloy"]),
    ("cm_sheet", "cm_sheet", ["steel", "alloy", "desh", "tcalloy"],
     ["cm_sheet_steel", "cm_sheet_alloy", "cm_sheet_desh", "cm_sheet_tcalloy"]),
    ("cm_engine", "cm_engine", ["standard", "desh", "bismuth"],
     ["cm_engine_standard", "cm_engine_desh", "cm_engine_bismuth"]),
    ("cm_tank", "cm_tank", ["steel", "alloy", "desh", "tcalloy"],
     ["cm_tank_steel", "cm_tank_alloy", "cm_tank_desh", "cm_tank_tcalloy"]),
    ("cm_circuit", "cm_circuit", ["aluminium", "copper", "red_copper", "gold", "schrabidium"],
     ["cm_circuit_aluminium", "cm_circuit_copper", "cm_circuit_red_copper", "cm_circuit_gold",
      "cm_circuit_schrabidium"]),
    ("cm_port", "cm_port", ["steel", "alloy", "desh", "tcalloy"],
     ["cm_port_steel", "cm_port_alloy", "cm_port_desh", "cm_port_tcalloy"]),
]
PILLARS = [("cm_flux", "cm_flux_top", "cm_flux_side"), ("cm_heat", "cm_heat_top", "cm_heat_side")]
LOCALES = ["en_us", "de_de", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
ORIG_LOCALES = {code: code[:2] + "_" + code[3:].upper() for code in LOCALES}


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)


def dump(obj):
    return json.dumps(obj, ensure_ascii=False, indent=4) + "\n"


def sha(path):
    return hashlib.sha256(open(path, "rb").read()).hexdigest()


def specs():
    """Every registered block id with its texture / model description."""
    result = []
    for orig, base, enums, textures in FAMILIES:
        for index, enum in enumerate(enums):
            block_id = orig if index == 0 else orig + "_" + enum
            result.append({"id": block_id, "family": orig, "enum": enum, "texture": textures[index],
                           "kind": "tank" if orig == "cm_tank" else "port" if orig == "cm_port" else "cube"})
    for block_id, end, side in PILLARS:
        result.append({"id": block_id, "family": block_id, "enum": None, "texture": None,
                       "kind": "pillar", "end": end, "side": side})
    return result


SPECS = specs()
IDS = [spec["id"] for spec in SPECS]


def copy_textures():
    textures = []
    for spec in SPECS:
        if spec["kind"] == "pillar":
            textures += [spec["end"], spec["side"]]
        else:
            textures.append(spec["texture"])
    textures = list(dict.fromkeys(textures))
    assert len(textures) == 28, len(textures)
    for name in textures:
        source = os.path.join(ORIGINAL, name + ".png")
        target = os.path.join(ASSETS, "textures", "block", name + ".png")
        os.makedirs(os.path.dirname(target), exist_ok=True)
        shutil.copyfile(source, target)
        assert sha(source) == sha(target), name
    return textures


def build_models():
    for spec in SPECS:
        block_id = spec["id"]
        write(os.path.join(ASSETS, "blockstates", block_id + ".json"),
              dump({"variants": {"": {"model": "hbm:block/" + block_id}}}))
        if spec["kind"] == "pillar":
            model = {"parent": "minecraft:block/cube_column",
                     "textures": {"end": "hbm:block/" + spec["end"], "side": "hbm:block/" + spec["side"]}}
        elif spec["kind"] == "tank":
            model = {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/" + spec["texture"]},
                     "render_type": "minecraft:cutout"}
        else:
            model = {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/" + spec["texture"]}}
        write(os.path.join(ASSETS, "models", "block", block_id + ".json"), dump(model))
        write(os.path.join(ASSETS, "models", "item", block_id + ".json"),
              dump({"parent": "hbm:block/" + block_id}))
        loot = {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "hbm:" + block_id}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
        }
        write(os.path.join(DATA, "loot_tables", "blocks", block_id + ".json"), dump(loot))


def build_tag():
    write(os.path.join(DATA, "tags", "blocks", "cm1_mineable.json"),
          dump({"replace": False, "values": ["hbm:" + block_id for block_id in IDS]}))
    shared = os.path.join(PORT, "src", "main", "resources", "data", "minecraft", "tags", "blocks",
                          "mineable", "pickaxe.json")
    text = open(shared, encoding="utf-8").read()
    if "#hbm:cm1_mineable" not in text:
        marker = "\n  ]"
        index = text.rindex(marker)
        text = text[:index] + ',\n    "#hbm:cm1_mineable"' + text[index:]
        write(shared, text)
    assert '"#hbm:cm1_mineable"' in open(shared, encoding="utf-8").read()


def load_lang(orig_code):
    values = {}
    with open(os.path.join(ORIG_LANG, orig_code + ".lang"), encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def build_lang():
    originals = {code: load_lang(ORIG_LOCALES[code]) for code in LOCALES}
    english = originals["en_us"]
    report = {}
    for code in LOCALES:
        fragment = {}
        fallback = []
        for spec in SPECS:
            orig = spec["family"]
            key = "tile.%s.name" % orig if spec["enum"] is None else "tile.%s.%s.name" % (orig, spec["enum"])
            value = originals[code].get(key)
            if value is None:
                value = english[key]
                fallback.append(spec["id"])
            fragment["block.hbm." + spec["id"]] = value
        report[code] = fallback
        write(os.path.join(PORT, "merge", "cm1", "lang_" + code + ".json"), dump(fragment))
    return report


def shaped(pattern, keys, result, count):
    return {
        "type": "minecraft:crafting_shaped",
        "pattern": pattern,
        "key": {name: value for name, value in sorted(keys.items())},
        "result": {"item": "hbm:" + result, "count": count},
    }


def build_recipes():
    recipes = {}
    steel = {"tag": "forge:ingots/steel"}
    recipes["cm_block_steel"] = shaped([" I ", "IPI", " I "],
                                       {"I": steel, "P": {"tag": "forge:plates/cast_steel"}}, "cm_block", 4)
    variants = [("steel", "cm_block", "cm_sheet", "cm_tank", "cm_port"),
                ("alloy", "cm_block_alloy", "cm_sheet_alloy", "cm_tank_alloy", "cm_port_alloy"),
                ("desh", "cm_block_desh", "cm_sheet_desh", "cm_tank_desh", "cm_port_desh"),
                ("tcalloy", "cm_block_tcalloy", "cm_sheet_tcalloy", "cm_tank_tcalloy", "cm_port_tcalloy")]
    for variant, casing, sheet, tank, port in variants:
        recipes["cm_sheet_" + variant] = shaped(["BB", "BB"], {"B": {"item": "hbm:" + casing}}, sheet, 16)
        recipes["cm_tank_" + variant] = shaped([" B ", "BGB", " B "],
                                               {"B": {"item": "hbm:" + casing}, "G": {"tag": "forge:glass"}}, tank, 4)
        recipes["cm_port_" + variant] = shaped(["P", "B", "P"],
                                               {"P": {"tag": "forge:plates/iron"}, "B": {"item": "hbm:" + casing}}, port, 1)
    for variant, motor, result in [("standard", "motor", "cm_engine"), ("desh", "motor_desh", "cm_engine_desh"),
                                   ("bismuth", "motor_bismuth", "cm_engine_bismuth")]:
        recipes["cm_engine_" + variant] = shaped([" I ", "IMI", " I "],
                                                 {"I": steel, "M": {"item": "hbm:" + motor}}, result, 1)
    for variant, circuit, result in [("aluminium", "circuit_vacuum_tube", "cm_circuit"),
                                     ("copper", "circuit_analog", "cm_circuit_copper"),
                                     ("red_copper", "circuit_basic", "cm_circuit_red_copper"),
                                     ("gold", "circuit_advanced", "cm_circuit_gold"),
                                     ("schrabidium", "circuit_bismoid", "cm_circuit_schrabidium")]:
        recipes["cm_circuit_" + variant] = shaped([" I ", "IMI", " I "],
                                                  {"I": steel, "M": {"item": "hbm:" + circuit}}, result, 1)
    recipes["cm_heat"] = shaped(["PCP", "PCP", "PCP"],
                                {"P": {"item": "hbm:plate_polymer"}, "C": {"tag": "forge:ingots/copper"}}, "cm_heat", 1)
    assert len(recipes) == 22, len(recipes)
    for name, recipe in recipes.items():
        write(os.path.join(DATA, "recipes", "cm1", name + ".json"), dump(recipe))
    return sorted(recipes)


if __name__ == "__main__":
    copied = copy_textures()
    build_models()
    build_tag()
    fallback = build_lang()
    recipes = build_recipes()
    print("textures:", len(copied))
    print("blocks:", len(IDS), IDS)
    print("fallback per locale:", {k: len(v) for k, v in fallback.items()})
    print("recipes:", len(recipes), recipes)
