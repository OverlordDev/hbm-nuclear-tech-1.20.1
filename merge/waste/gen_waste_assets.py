"""Generate the waste item models, recipes and lang fragments.

Every table below is a direct copy of the 1.7.10 source:
  - MineralRecipes.add1To9PairSameMeta loops for the four waste families
  - MineralRecipes.addBillet(billet_nuclear_waste, nuclear_waste, nuclear_waste_tiny)
  - MineralRecipes nuclear_waste <-> nuclear_waste_tiny pair
  - RodRecipes lines 39-47, the nine ZIRNOX depleted-rod recycling recipes
Run from the repository root: python merge/waste/gen_waste_assets.py
"""
import io
import json
import os
import shutil

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
PORT = os.path.join(ROOT, "port-1.20.1")
MODELS = os.path.join(PORT, "src", "main", "resources", "assets", "hbm", "models", "item")
TEXTURES = os.path.join(PORT, "src", "main", "resources", "assets", "hbm", "textures", "item")
ORIGINAL_TEXTURES = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "textures", "items")
RECIPES = os.path.join(PORT, "src", "main", "resources", "data", "hbm", "recipes")
ORIGINAL_LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.dirname(os.path.abspath(__file__))

LONG = ["uranium235", "uranium233", "neptunium", "thorium", "schrabidium"]
SHORT = ["uranium235", "uranium233", "neptunium", "plutonium239", "plutonium240",
         "plutonium241", "americium242", "schrabidium"]
DEPLETED = ["waste_natural_uranium", "waste_uranium", "waste_thorium", "waste_mox",
            "waste_plutonium", "waste_u233", "waste_u235", "waste_schrabidium", "waste_zfb_mox"]
RODS = [
    ("waste_natural_uranium", "rod_zirnox_natural_uranium_fuel_depleted"),
    ("waste_uranium", "rod_zirnox_uranium_fuel_depleted"),
    ("waste_thorium", "rod_zirnox_thorium_fuel_depleted"),
    ("waste_mox", "rod_zirnox_mox_fuel_depleted"),
    ("waste_plutonium", "rod_zirnox_plutonium_fuel_depleted"),
    ("waste_u233", "rod_zirnox_u233_fuel_depleted"),
    ("waste_u235", "rod_zirnox_u235_fuel_depleted"),
    ("waste_schrabidium", "rod_zirnox_les_fuel_depleted"),
    ("waste_zfb_mox", "rod_zirnox_zfb_mox_depleted"),
]

# item id -> original sprite name below textures/items
def item_textures():
    textures = {
        "nuclear_waste": "nuclear_waste",
        "nuclear_waste_tiny": "nuclear_waste_tiny",
        "billet_nuclear_waste": "billet_nuclear_waste",
        "waste_natural_uranium": "waste_uranium",
        "waste_uranium": "waste_uranium",
        "waste_u233": "waste_uranium",
        "waste_u235": "waste_uranium",
        "waste_thorium": "waste_thorium",
        "waste_mox": "waste_mox",
        "waste_plutonium": "waste_plutonium",
        "waste_schrabidium": "waste_schrabidium",
        "waste_zfb_mox": "waste_zfb_mox",
    }
    for name in DEPLETED:
        textures[name + "_hot"] = textures[name]
    for suffix, sprite in [("", "nuclear_waste_long"), ("_tiny", "nuclear_waste_long_tiny"),
                           ("_depleted", "nuclear_waste_long_depleted"),
                           ("_depleted_tiny", "nuclear_waste_long_depleted_tiny")]:
        for subtype in LONG:
            textures["nuclear_waste_long" + suffix + "_" + subtype] = sprite
    for suffix, sprite in [("", "nuclear_waste_short"), ("_tiny", "nuclear_waste_short_tiny"),
                           ("_depleted", "nuclear_waste_short_depleted"),
                           ("_depleted_tiny", "nuclear_waste_short_depleted_tiny")]:
        for subtype in SHORT:
            textures["nuclear_waste_short" + suffix + "_" + subtype] = sprite
    return textures


def write_json(path, data):
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(data, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def shaped(pattern, key, result, count=1):
    recipe = {
        "type": "minecraft:crafting_shaped",
        "pattern": pattern,
        "key": {"#": {"item": "hbm:" + key}},
        "result": {"item": "hbm:" + result},
    }
    if count != 1:
        recipe["result"]["count"] = count
    return recipe


def shapeless(ingredients, result, count=1):
    recipe = {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": "hbm:" + name} for name in ingredients],
        "result": {"item": "hbm:" + result},
    }
    if count != 1:
        recipe["result"]["count"] = count
    return recipe


def recipes():
    out = {}
    families = []
    for subtype in LONG:
        families.append(("nuclear_waste_long_" + subtype, "nuclear_waste_long_tiny_" + subtype))
        families.append(("nuclear_waste_long_depleted_" + subtype,
                         "nuclear_waste_long_depleted_tiny_" + subtype))
    for subtype in SHORT:
        families.append(("nuclear_waste_short_" + subtype, "nuclear_waste_short_tiny_" + subtype))
        families.append(("nuclear_waste_short_depleted_" + subtype,
                         "nuclear_waste_short_depleted_tiny_" + subtype))
    for big, tiny in families:
        out[big + "_from_tiny"] = shaped(["###", "###", "###"], tiny, big)
        out[tiny + "_from_big"] = shaped(["#"], big, tiny, 9)
    out["nuclear_waste_from_tiny"] = shaped(["###", "###", "###"], "nuclear_waste_tiny", "nuclear_waste")
    out["nuclear_waste_tiny_from_big"] = shaped(["#"], "nuclear_waste", "nuclear_waste_tiny", 9)
    # addBillet(billet_nuclear_waste, nuclear_waste, nuclear_waste_tiny)
    out["billet_nuclear_waste_from_tinies"] = shaped(["###", "###"], "nuclear_waste_tiny", "billet_nuclear_waste")
    out["nuclear_waste_tiny_from_billet"] = shapeless(["billet_nuclear_waste"], "nuclear_waste_tiny", 6)
    out["billet_nuclear_waste_from_waste"] = shaped(["##"], "nuclear_waste", "billet_nuclear_waste", 3)
    out["nuclear_waste_from_billets"] = shapeless(
        ["billet_nuclear_waste", "billet_nuclear_waste", "billet_nuclear_waste"], "nuclear_waste", 2)
    # RodRecipes: one depleted rod -> two hot wastes
    for waste, rod in RODS:
        out["waste_" + waste[len("waste_"):] + "_hot_from_" + rod] = shapeless([rod], waste + "_hot", 2)
    return out


def lang_keys():
    keys = {}
    keys["nuclear_waste"] = "item.nuclear_waste.name"
    keys["nuclear_waste_tiny"] = "item.nuclear_waste_tiny.name"
    keys["billet_nuclear_waste"] = "item.billet_nuclear_waste.name"
    for name, original in [("nuclear_waste_long", "item.nuclear_waste_long.name"),
                           ("nuclear_waste_long_tiny", "item.nuclear_waste_long_tiny.name"),
                           ("nuclear_waste_long_depleted", "item.nuclear_waste_long_depleted.name"),
                           ("nuclear_waste_long_depleted_tiny", "item.nuclear_waste_long_depleted_tiny.name")]:
        for subtype in LONG:
            keys[name + "_" + subtype] = original
    for name, original in [("nuclear_waste_short", "item.nuclear_waste_short.name"),
                           ("nuclear_waste_short_tiny", "item.nuclear_waste_short_tiny.name"),
                           ("nuclear_waste_short_depleted", "item.nuclear_waste_short_depleted.name"),
                           ("nuclear_waste_short_depleted_tiny", "item.nuclear_waste_short_depleted_tiny.name")]:
        for subtype in SHORT:
            keys[name + "_" + subtype] = original
    for name in DEPLETED:
        keys[name] = "item." + name + ".name"
        keys[name + "_hot"] = "item." + name + ".name"
    return keys


def read_lang(path):
    values = {}
    if not os.path.exists(path):
        return values
    with io.open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def generate_lang():
    keys = lang_keys()
    fallback = read_lang(os.path.join(ORIGINAL_LANG, "en_US.lang"))
    for code in ["de_DE", "en_US", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]:
        locale = read_lang(os.path.join(ORIGINAL_LANG, code + ".lang"))
        fragment = {}
        for item_id, original_key in keys.items():
            value = locale.get(original_key) or fallback.get(original_key)
            if value is None:
                raise SystemExit("Missing original lang value for " + original_key)
            fragment["item.hbm." + item_id] = value
        fragment["desc.item.wasteCooling"] = locale.get("desc.item.wasteCooling") or fallback["desc.item.wasteCooling"]
        write_json(os.path.join(OUT, "lang_" + code.lower() + ".json"), fragment)


def generate_models_and_recipes():
    textures = item_textures()
    for item_id, sprite in textures.items():
        write_json(os.path.join(MODELS, item_id + ".json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": "hbm:item/" + sprite},
        })
    for name in sorted(set(textures.values())):
        source = os.path.join(ORIGINAL_TEXTURES, name + ".png")
        shutil.copyfile(source, os.path.join(TEXTURES, name + ".png"))
    for recipe_id, recipe in recipes().items():
        write_json(os.path.join(RECIPES, recipe_id + ".json"), recipe)
    print("items", len(textures), "recipes", len(recipes()))


if __name__ == "__main__":
    generate_models_and_recipes()
    generate_lang()
