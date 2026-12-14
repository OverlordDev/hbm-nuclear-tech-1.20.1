"""Builds the battery slice assets from the 1.7.10 resources and the port's conventions.

Run from port-1.20.1:

    python build_batteries_assets.py

Adds (never overwrites an existing port file):
- block textures for the five single-block batteries and the three machine cubes,
- item textures for the ported battery items,
- the three original storage GUIs,
- blockstates and models for the eight machine blocks and the shared shell,
- item models, loot tables, the slice-local pickaxe tag and the two socket recipes.

The pickaxe reference line in minecraft:mineable/pickaxe is the only edit to a shared file; the
block ids stay in data/hbm/tags/blocks/battery_mineable.json.
"""
import json
import os
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, ".."))
SRC = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm")
RES = os.path.join(HERE, "src", "main", "resources")
DATA = os.path.join(RES, "data")

BLOCK_TEX = ["battery_front_alt", "battery_top", "battery_side_alt",
             "battery_potato_front", "battery_potato_top", "battery_potato_side",
             "battery_lithium_front", "battery_lithium_top", "battery_lithium_side",
             "battery_schrabidium_front", "battery_schrabidium_top", "battery_schrabidium_side",
             "battery_dineutronium_front", "battery_dineutronium_top", "battery_dineutronium_side"]

SC_NAMES = ["empty", "waste", "ra226", "tc99", "co60", "pu238", "po210", "au198", "pb209", "am241"]

# id -> (front, top, side) block textures
BATTERIES = {
    "machine_battery": ("battery_front_alt", "battery_top", "battery_side_alt"),
    "machine_battery_potato": ("battery_potato_front", "battery_potato_top", "battery_potato_side"),
    "machine_lithium_battery": ("battery_lithium_front", "battery_lithium_top", "battery_lithium_side"),
    "machine_schrabidium_battery": ("battery_schrabidium_front", "battery_schrabidium_top", "battery_schrabidium_side"),
    "machine_dineutronium_battery": ("battery_dineutronium_front", "battery_dineutronium_top", "battery_dineutronium_side"),
}
MULTIBLOCKS = ["machine_battery_socket", "machine_battery_redd", "machine_bat9000"]

DISPLAY = {
    "gui": {"rotation": [20, 45, 0], "translation": [0, -8, 0], "scale": [0.18, 0.18, 0.18]},
    "ground": {"scale": [0.12, 0.12, 0.12]},
    "fixed": {"scale": [0.12, 0.12, 0.12]},
}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(data, handle, indent=2)
        handle.write("\n")


def copy_texture(source, target):
    os.makedirs(os.path.dirname(target), exist_ok=True)
    if os.path.exists(target):
        raise SystemExit("refusing to overwrite existing asset " + target)
    shutil.copyfile(source, target)


def main():
    block_tex_dir = os.path.join(RES, "assets", "hbm", "textures", "block")
    item_tex_dir = os.path.join(RES, "assets", "hbm", "textures", "item")
    gui_dir = os.path.join(RES, "assets", "hbm", "textures", "gui", "storage")

    for name in BLOCK_TEX:
        copy_texture(os.path.join(SRC, "textures", "blocks", name + ".png"),
                     os.path.join(block_tex_dir, name + ".png"))

    copy_texture(os.path.join(SRC, "textures", "items", "battery_potato.png"),
                 os.path.join(item_tex_dir, "battery_potato.png"))
    copy_texture(os.path.join(SRC, "textures", "items", "battery_creative_new.png"),
                 os.path.join(item_tex_dir, "battery_creative_new.png"))
    copy_texture(os.path.join(SRC, "textures", "items", "cube_power.png"),
                 os.path.join(item_tex_dir, "cube_power.png"))
    for name in SC_NAMES:
        copy_texture(os.path.join(SRC, "textures", "items", "battery_sc." + name + ".png"),
                     os.path.join(item_tex_dir, "battery_sc_" + name + ".png"))

    for gui in ["gui_battery", "gui_battery_socket", "gui_battery_redd"]:
        copy_texture(os.path.join(SRC, "textures", "gui", "storage", gui + ".png"),
                     os.path.join(gui_dir, gui + ".png"))

    # blockstates + models
    for block_id, (front, top, side) in BATTERIES.items():
        write(os.path.join(RES, "assets", "hbm", "blockstates", block_id + ".json"), {
            "variants": {
                "facing=north": {"model": "hbm:block/" + block_id},
                "facing=east": {"model": "hbm:block/" + block_id, "y": 90},
                "facing=south": {"model": "hbm:block/" + block_id, "y": 180},
                "facing=west": {"model": "hbm:block/" + block_id, "y": 270},
            }
        })
        write(os.path.join(RES, "assets", "hbm", "models", "block", block_id + ".json"), {
            "parent": "minecraft:block/orientable_with_bottom",
            "textures": {
                "front": "hbm:block/" + front,
                "top": "hbm:block/" + top,
                "bottom": "hbm:block/" + top,
                "side": "hbm:block/" + side,
            }
        })
        write(os.path.join(RES, "assets", "hbm", "models", "item", block_id + ".json"),
              {"parent": "hbm:block/" + block_id, "display": DISPLAY})

    for block_id in MULTIBLOCKS:
        write(os.path.join(RES, "assets", "hbm", "blockstates", block_id + ".json"), {
            "variants": {
                "facing=north": {"model": "hbm:block/" + block_id},
                "facing=east": {"model": "hbm:block/" + block_id, "y": 90},
                "facing=south": {"model": "hbm:block/" + block_id, "y": 180},
                "facing=west": {"model": "hbm:block/" + block_id, "y": 270},
            }
        })
        write(os.path.join(RES, "assets", "hbm", "models", "block", block_id + ".json"), {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": "hbm:block/block_steel"},
        })
        write(os.path.join(RES, "assets", "hbm", "models", "item", block_id + ".json"),
              {"parent": "hbm:block/" + block_id, "display": DISPLAY})

    write(os.path.join(RES, "assets", "hbm", "blockstates", "battery_part.json"),
          {"multipart": [{"apply": {"model": "hbm:block/battery_part"}}]})
    write(os.path.join(RES, "assets", "hbm", "models", "block", "battery_part.json"), {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": "hbm:block/block_steel"},
    })

    # item models
    items = {
        "battery_potato": "battery_potato",
        "battery_creative": "battery_creative_new",
        "cube_power": "cube_power",
    }
    for name in SC_NAMES:
        items["battery_sc_" + name] = "battery_sc_" + name
    for item_id, texture in items.items():
        write(os.path.join(RES, "assets", "hbm", "models", "item", item_id + ".json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": "hbm:item/" + texture},
        })

    # loot tables
    for block_id in list(BATTERIES) + MULTIBLOCKS:
        write(os.path.join(DATA, "hbm", "loot_tables", "blocks", block_id + ".json"), {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "hbm:" + block_id}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
        })

    # slice-local pickaxe tag
    write(os.path.join(DATA, "hbm", "tags", "blocks", "battery_mineable.json"), {
        "replace": False,
        "values": ["hbm:" + block_id for block_id in list(BATTERIES) + MULTIBLOCKS + ["battery_part"]],
    })

    # one reference line in the shared pickaxe tag, only once
    pickaxe_path = os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    with open(pickaxe_path, encoding="utf-8") as handle:
        pickaxe = json.load(handle)
    if "#hbm:battery_mineable" not in pickaxe["values"]:
        pickaxe["values"].append("#hbm:battery_mineable")
        write(pickaxe_path, pickaxe)
        print("pickaxe tag: appended #hbm:battery_mineable")

    # socket recipes (the only crafting recipes the original has for this family)
    write(os.path.join(DATA, "hbm", "recipes", "machine_battery_socket_from_polymer_plate.json"), {
        "type": "minecraft:crafting_shaped",
        "pattern": ["I I", "I I", "IRI"],
        "key": {
            "I": {"item": "hbm:plate_polymer"},
            "R": {"item": "hbm:coil_copper"},
        },
        "result": {"item": "hbm:machine_battery_socket"},
    })
    write(os.path.join(DATA, "hbm", "recipes", "machine_battery_socket_from_steel_plate.json"), {
        "type": "minecraft:crafting_shaped",
        "pattern": ["PRP"],
        "key": {
            "P": {"tag": "forge:plates/steel"},
            "R": {"tag": "forge:ingots/mingrade"},
        },
        "result": {"item": "hbm:machine_battery_socket"},
    })
    print("battery assets written")


if __name__ == "__main__":
    main()
