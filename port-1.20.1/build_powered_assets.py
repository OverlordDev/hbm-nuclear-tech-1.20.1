"""Builds the powered armor assets from the 1.7.10 resources.

Run from port-1.20.1:

    python build_powered_assets.py

Adds (never overwrites an existing port file):
- the original 1.7.10 item icons, including the shared t51 `armor.png` and the NCR Ranger
  reuse of the Remnants `rpa_*.png` icons,
- one generated item model per powered armor piece, the winged BJ chestplate and hev_battery,
- the four steam suit recipes, whose ingredients all exist in this port. Every electric powered
  armor recipe needs an ingredient this port does not have, so those stay creative-only.
"""
import json
import os
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, ".."))
SRC_ITEMS = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm", "textures", "items")
RES = os.path.join(HERE, "src", "main", "resources")
ITEM_TEX = os.path.join(RES, "assets", "hbm", "textures", "item")
ITEM_MODELS = os.path.join(RES, "assets", "hbm", "models", "item")
RECIPES = os.path.join(RES, "data", "hbm", "recipes")

PIECES = ["helmet", "plate", "legs", "boots"]

# set id -> texture prefix; "armor" is the shared t51 icon, NCRPA reuses the Remnants icons.
SET_TEXTURES = {
    "t51": "armor",
    "ajr": "ajr",
    "ajro": "ajro",
    "rpa": "rpa",
    "ncrpa": "rpa",
    "bj": "bj",
    "envsuit": "envsuit",
    "hev": "hev",
    "fau": "fau",
    "dns": "dns",
    "steamsuit": "steamsuit",
}

ITEMS = []
for set_id, prefix in SET_TEXTURES.items():
    for piece in PIECES:
        texture = "armor" if set_id == "t51" else prefix + "_" + piece
        ITEMS.append((set_id + "_" + piece, texture))
ITEMS.append(("bj_plate_jetpack", "bj_plate_jetpack"))
ITEMS.append(("hev_battery", "hev_battery"))


def write_model(item_id, texture):
    path = os.path.join(ITEM_MODELS, item_id + ".json")
    if os.path.exists(path):
        print("keep model " + item_id)
        return
    model = {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "hbm:item/" + texture},
    }
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(model, handle, indent=2)
        handle.write("\n")


def copy_texture(texture):
    target = os.path.join(ITEM_TEX, texture + ".png")
    if os.path.exists(target):
        print("keep texture " + texture)
        return
    source = os.path.join(SRC_ITEMS, texture + ".png")
    os.makedirs(os.path.dirname(target), exist_ok=True)
    shutil.copyfile(source, target)


RECIPE_DEFS = {
    "steamsuit_helmet": {
        "pattern": ["DCD", "CXC", " F "],
        "key": {"D": "hbm:ingot_desh", "C": "hbm:plate_copper",
                "X": "hbm:steel_helmet", "F": "hbm:gas_mask_filter"},
    },
    "steamsuit_plate": {
        "pattern": ["C C", "DXD", "CFC"],
        "key": {"D": "hbm:ingot_desh", "C": "hbm:plate_copper",
                "X": "hbm:steel_plate", "F": "hbm:tank_steel"},
    },
    "steamsuit_legs": {
        "pattern": ["CCC", "DXD", "C C"],
        "key": {"D": "hbm:ingot_desh", "C": "hbm:plate_copper", "X": "hbm:steel_legs"},
    },
    "steamsuit_boots": {
        "pattern": ["C C", "DXD"],
        "key": {"D": "hbm:ingot_desh", "C": "hbm:plate_copper", "X": "hbm:steel_boots"},
    },
    # ItemFusionCore's original two mirrored recipes, four batteries each.
    "hev_battery": {
        "pattern": [" W ", "IEI", "ICI"],
        "key": {"W": "hbm:wire_fine_gold", "I": "hbm:plate_polymer",
                "E": "minecraft:redstone", "C": "hbm:powder_cobalt"},
        "result": "hbm:hev_battery",
        "count": 4,
    },
    "hev_battery_alt": {
        "pattern": [" W ", "ICI", "IEI"],
        "key": {"W": "hbm:wire_fine_gold", "I": "hbm:plate_polymer",
                "E": "minecraft:redstone", "C": "hbm:powder_cobalt"},
        "result": "hbm:hev_battery",
        "count": 4,
    },
}


def write_recipe(item_id, definition):
    path = os.path.join(RECIPES, item_id + ".json")
    if os.path.exists(path):
        print("keep recipe " + item_id)
        return
    recipe = {
        "type": "minecraft:crafting_shaped",
        "pattern": definition["pattern"],
        "key": {char: {"item": item} for char, item in definition["key"].items()},
        "result": {"item": definition.get("result", "hbm:" + item_id), "count": definition.get("count", 1)},
    }
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(recipe, handle, indent=2)
        handle.write("\n")


def main():
    textures = set()
    for item_id, texture in ITEMS:
        textures.add(texture)
    for texture in sorted(textures):
        copy_texture(texture)
    for item_id, texture in ITEMS:
        write_model(item_id, texture)
    for item_id, definition in RECIPE_DEFS.items():
        write_recipe(item_id, definition)
    print("powered armor assets: " + str(len(ITEMS)) + " item models, " + str(len(textures))
          + " textures, " + str(len(RECIPE_DEFS)) + " recipes")


if __name__ == "__main__":
    main()
