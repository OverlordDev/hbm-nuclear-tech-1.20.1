"""Generates the pyro oven / coker assets from the 1.7.10 sources.

Run from port-1.20.1:  python build_pyrocoker_assets.py
"""
import gzip
import json
import os
import shutil
import struct

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.abspath(os.path.join(HERE, "..", "src", "main", "resources", "assets", "hbm"))
RES = os.path.join(HERE, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "hbm")
DATA = os.path.join(RES, "data", "hbm")

MACHINES = [
    ("machine_pyrooven", "block_steel"),
    ("machine_coker", "block_steel"),
]


def write(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(value, handle, indent=2)
        handle.write("\n")


def copy_texture(source, target):
    os.makedirs(os.path.dirname(target), exist_ok=True)
    shutil.copyfile(source, target)


def blockstates():
    for name, texture in MACHINES:
        write(os.path.join(ASSETS, "blockstates", name + ".json"), {
            "variants": {facing: {"model": "hbm:block/" + name}
                         for facing in ("north", "east", "south", "west")}
        })
        write(os.path.join(ASSETS, "blockstates", name + "_part.json"), {
            "variants": {"": {"model": "minecraft:block/air"}}
        })
        write(os.path.join(ASSETS, "models", "block", name + ".json"), {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": "hbm:block/" + texture}
        })
        write(os.path.join(ASSETS, "models", "block", name + "_part.json"), {
            "parent": "minecraft:block/air"
        })
        write(os.path.join(ASSETS, "models", "item", name + ".json"), {
            "parent": "hbm:block/" + name
        })
        write(os.path.join(DATA, "loot_tables", "blocks", name + ".json"), {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]
            }]
        })


def items():
    for variant in ("coal", "lignite", "petroleum"):
        write(os.path.join(ASSETS, "models", "item", "coke_" + variant + ".json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": "hbm:item/coke_" + variant}
        })
        copy_texture(os.path.join(SRC, "textures", "items", "coke." + variant + ".png"),
                     os.path.join(ASSETS, "textures", "item", "coke_" + variant + ".png"))


def gui():
    for name in ("gui_pyrooven.png", "gui_coker.png"):
        copy_texture(os.path.join(SRC, "textures", "gui", "processing", name),
                     os.path.join(ASSETS, "textures", "gui", "processing", name))


def tags():
    write(os.path.join(DATA, "tags", "blocks", "pyrocoker_mineable.json"), {
        "replace": False,
        "values": [
            "hbm:machine_pyrooven",
            "hbm:machine_pyrooven_part",
            "hbm:machine_coker",
            "hbm:machine_coker_part",
        ]
    })
    path = os.path.join(RES, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    with open(path, encoding="utf-8") as handle:
        pickaxe = json.load(handle)
    if "#hbm:pyrocoker_mineable" not in pickaxe["values"]:
        pickaxe["values"].append("#hbm:pyrocoker_mineable")
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(pickaxe, handle, indent=2)
            handle.write("\n")


def nbt_string(value):
    raw = value.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def structure():
    """17 x 32 x 17 all-air template, core at (8, 0, 8)."""
    payload = b"\x0a\x00\x00"
    payload += b"\x03" + nbt_string("DataVersion") + struct.pack(">i", 3465)
    payload += b"\x09" + nbt_string("size") + b"\x03" + struct.pack(">i", 3) + struct.pack(">iii", 17, 32, 17)
    payload += b"\x09" + nbt_string("palette") + b"\x0a" + struct.pack(">i", 1)
    payload += b"\x08" + nbt_string("Name") + nbt_string("minecraft:air") + b"\x00"
    payload += b"\x09" + nbt_string("blocks") + b"\x0a" + struct.pack(">i", 0)
    payload += b"\x09" + nbt_string("entities") + b"\x0a" + struct.pack(">i", 0)
    payload += b"\x00"
    path = os.path.join(DATA, "structures", "pyrocoker_layout.nbt")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as handle:
        handle.write(gzip.compress(payload))


if __name__ == "__main__":
    blockstates()
    items()
    gui()
    tags()
    structure()
    print("pyrocoker assets written")
