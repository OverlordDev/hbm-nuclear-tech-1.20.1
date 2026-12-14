"""Generates the crane slice assets: blockstates, cube models, item models, loot tables,
the slice-local pickaxe tag, and copies the original 1.7.10 textures.

Run from port-1.20.1:  python build_cranes_assets.py
"""

import json
import os
import shutil

ROOT = os.path.dirname(os.path.abspath(__file__))
ORIGINAL = os.path.join(os.path.dirname(ROOT), "src", "main", "resources", "assets", "hbm", "textures")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "hbm")

DIRECTIONS = ["down", "up", "north", "south", "west", "east"]
OPPOSITE = {"down": "up", "up": "down", "north": "south", "south": "north", "west": "east", "east": "west"}
HORIZONTAL = ["north", "south", "west", "east"]

# id -> (top, side, inSide, outSide, inTop, outTop)
MACHINES = {
    "crane_extractor": ("crane_top", "crane_side", "crane_side_in", "crane_side_out", "crane_in", "crane_out"),
    "crane_inserter": ("crane_in_top", "crane_side", "crane_side_in", "crane_side_out", "crane_in", "crane_out"),
    "crane_grabber": ("crane_grabber_top", "crane_side_pull", "crane_side_pull", "crane_side_out", "crane_pull", "crane_out"),
    "crane_boxer": ("crane_boxer_top", "crane_side_box", "crane_side_in", "crane_side_box", "crane_in", "crane_box"),
    "crane_unboxer": ("crane_unboxer_top", "crane_side_box", "crane_side_pull", "crane_side_box", "crane_pull", "crane_box"),
}

# id -> (top, bottom, front, back, left, right)
CONVEYORS = {
    "crane_splitter": ("crane_splitter_top_left", "crane_side", "crane_splitter_front_left",
                       "crane_splitter_back_left", "crane_splitter_left", "crane_splitter_right"),
    "crane_partitioner": ("crane_top", "crane_partitioner_side", "crane_splitter_belt",
                          "crane_partitioner_back", "crane_partitioner_side", "crane_partitioner_side"),
}

TEXTURES = [
    "crane_top", "crane_side", "crane_side_in", "crane_side_out", "crane_in", "crane_out",
    "crane_in_top", "crane_pull", "crane_side_pull", "crane_grabber_top", "crane_boxer_top",
    "crane_side_box", "crane_box", "crane_unboxer_top", "crane_splitter_top_left",
    "crane_splitter_front_left", "crane_splitter_back_left", "crane_splitter_left",
    "crane_splitter_right", "crane_partitioner_side", "crane_partitioner_back", "crane_splitter_belt",
]

GUIS = ["gui_crane_ejector", "gui_crane_grabber", "gui_crane_inserter",
        "gui_crane_boxer", "gui_crane_unboxer", "gui_crane_router"]

UPGRADES = ["upgrade_stack_1", "upgrade_stack_2", "upgrade_stack_3",
            "upgrade_ejector_1", "upgrade_ejector_2", "upgrade_ejector_3"]


def write_json(path, payload):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(payload, handle, indent=2)
        handle.write("\n")


def copy_texture(name, folder, target_folder):
    source = os.path.join(ORIGINAL, folder, name + ".png")
    target = os.path.join(ASSETS, "textures", target_folder, name + ".png")
    os.makedirs(os.path.dirname(target), exist_ok=True)
    shutil.copyfile(source, target)
    meta = source + ".mcmeta"
    if os.path.exists(meta):
        shutil.copyfile(meta, target + ".mcmeta")


def machine_model(facing, textures):
    top, side, in_side, out_side, in_top, out_top = textures
    faces = {direction: "hbm:block/" + side for direction in DIRECTIONS}
    faces["up"] = "hbm:block/" + top
    faces["down"] = "hbm:block/" + top
    faces[facing] = "hbm:block/" + (in_top if facing in ("up", "down") else in_side)
    faces[OPPOSITE[facing]] = "hbm:block/" + (out_top if facing in ("up", "down") else out_side)
    return {"parent": "minecraft:block/cube", "textures": dict(faces, particle="hbm:block/" + top)}


def conveyor_model(facing, textures):
    top, bottom, front, back, left, right = textures
    top, bottom, front, back, left, right = ("hbm:block/" + name for name in (top, bottom, front, back, left, right))
    if facing == "north":
        faces = {"up": top, "down": bottom, "north": front, "south": back, "west": left, "east": right}
    elif facing == "south":
        faces = {"up": top, "down": bottom, "south": front, "north": back, "east": left, "west": right}
    elif facing == "east":
        faces = {"up": top, "down": bottom, "east": front, "west": back, "north": left, "south": right}
    elif facing == "west":
        faces = {"up": top, "down": bottom, "west": front, "east": back, "south": left, "north": right}
    else:  # up/down: the horizontal north mapping keeps the block visible
        faces = {"up": top, "down": bottom, "north": front, "south": back, "west": left, "east": right}
    return {"parent": "minecraft:block/cube", "textures": dict(faces, particle=top)}


def loot_table(block_id):
    return {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + block_id}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    }


def main():
    for name in TEXTURES:
        copy_texture(name, "blocks", "block")
    for name in GUIS:
        copy_texture(name, os.path.join("gui", "storage"), os.path.join("gui", "storage"))
    for name in UPGRADES:
        copy_texture(name, "items", "item")

    for block_id, textures in MACHINES.items():
        variants = {}
        for facing in DIRECTIONS:
            model_name = block_id + ("" if facing == "north" else "_" + facing)
            write_json(os.path.join(ASSETS, "models", "block", model_name + ".json"), machine_model(facing, textures))
            variants["facing=" + facing] = {"model": "hbm:block/" + model_name}
        write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"), {"variants": variants})
        write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"),
                   {"parent": "hbm:block/" + block_id})
        write_json(os.path.join(DATA, "loot_tables", "blocks", block_id + ".json"), loot_table(block_id))

    for block_id, textures in CONVEYORS.items():
        variants = {}
        for facing in DIRECTIONS:
            model_name = block_id + ("" if facing == "north" else "_" + facing)
            write_json(os.path.join(ASSETS, "models", "block", model_name + ".json"), conveyor_model(facing, textures))
            variants["facing=" + facing] = {"model": "hbm:block/" + model_name}
        write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"), {"variants": variants})
        write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"),
                   {"parent": "hbm:block/" + block_id})
        write_json(os.path.join(DATA, "loot_tables", "blocks", block_id + ".json"), loot_table(block_id))

    write_json(os.path.join(ASSETS, "blockstates", "crane_router.json"),
               {"variants": {"facing=" + facing: {"model": "hbm:block/crane_router"} for facing in DIRECTIONS}})
    write_json(os.path.join(ASSETS, "models", "block", "crane_router.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/crane_in"}})
    write_json(os.path.join(ASSETS, "models", "item", "crane_router.json"),
               {"parent": "hbm:block/crane_router"})
    write_json(os.path.join(DATA, "loot_tables", "blocks", "crane_router.json"), loot_table("crane_router"))

    for item_id in UPGRADES:
        write_json(os.path.join(ASSETS, "models", "item", item_id + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/" + item_id}})

    write_json(os.path.join(DATA, "tags", "blocks", "cranes_mineable.json"),
               {"replace": False, "values": ["hbm:" + block_id for block_id in
                                             list(MACHINES) + ["crane_router"] + list(CONVEYORS)]})

    print("crane assets written")


if __name__ == "__main__":
    main()
