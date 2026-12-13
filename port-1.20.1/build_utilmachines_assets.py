"""Generates the assets of the utility-machine slice (UTF-8, no BOM)."""
import gzip
import io
import json
import os
import shutil
import struct

WT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-utilmachines"
PORT = os.path.join(WT, "port-1.20.1")
ASSETS = os.path.join(PORT, "src", "main", "resources", "assets", "hbm")
DATA = os.path.join(PORT, "src", "main", "resources", "data")
SRC_ASSETS = os.path.join(WT, "src", "main", "resources", "assets", "hbm")

TEXTURE_BLOCK = os.path.join(ASSETS, "textures", "block")
TEXTURE_GUI = os.path.join(ASSETS, "textures", "gui", "processing")
MODEL_BLOCK = os.path.join(ASSETS, "models", "block")
MODEL_ITEM = os.path.join(ASSETS, "models", "item")
BLOCKSTATE = os.path.join(ASSETS, "blockstates")
LOOT = os.path.join(DATA, "hbm", "loot_tables", "blocks")
TAG = os.path.join(DATA, "hbm", "tags", "blocks")
STRUCT = os.path.join(DATA, "hbm", "structures")


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(obj, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def copy(src, dst):
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(src, dst)
    print("copied", os.path.basename(dst))


# --- textures -----------------------------------------------------------------------------------
copy(os.path.join(SRC_ASSETS, "textures", "blocks", "brick_light_alt.png"),
     os.path.join(TEXTURE_BLOCK, "brick_light_alt.png"))
copy(os.path.join(SRC_ASSETS, "textures", "blocks", "concrete_colored_ext.machine.png"),
     os.path.join(TEXTURE_BLOCK, "concrete_colored_ext_machine.png"))
copy(os.path.join(SRC_ASSETS, "textures", "gui", "processing", "gui_furnace_combination.png"),
     os.path.join(TEXTURE_GUI, "gui_furnace_combination.png"))

# --- blockstates --------------------------------------------------------------------------------
FACINGS = ["north", "east", "south", "west"]
MACHINES = {
    "furnace_combination": "brick_light_alt",
    "machine_fracking_tower": "block_steel",
    "chimney_brick": "brick_fire",
    "chimney_industrial": "concrete_colored_ext_machine",
}
PARTS = ["furnace_combination_part", "machine_fracking_tower_part",
         "chimney_brick_part", "chimney_industrial_part"]

for name, texture in MACHINES.items():
    write_json(os.path.join(BLOCKSTATE, name + ".json"),
               {"variants": {f"facing={facing}": {"model": f"hbm:block/{name}"} for facing in FACINGS}})
    write_json(os.path.join(MODEL_BLOCK, name + ".json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": f"hbm:block/{texture}"}})
    write_json(os.path.join(MODEL_ITEM, name + ".json"), {"parent": f"hbm:block/{name}"})
    write_json(os.path.join(LOOT, name + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": f"hbm:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })

for name in PARTS:
    write_json(os.path.join(BLOCKSTATE, name + ".json"), {"variants": {"": {"model": "minecraft:block/air"}}})

# --- pickaxe tag ---------------------------------------------------------------------------------
write_json(os.path.join(TAG, "utilmachines_mineable.json"),
           {"replace": False, "values": [f"hbm:{name}" for name in list(MACHINES) + PARTS]})

pickaxe = os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
with io.open(pickaxe, "r", encoding="utf-8") as handle:
    tag = json.load(handle)
if "#hbm:utilmachines_mineable" not in tag["values"]:
    tag["values"].append("#hbm:utilmachines_mineable")
    write_json(pickaxe, tag)
    print("pickaxe tag updated")

# --- all-air game test template ------------------------------------------------------------------
def tag_payload(tag_type, value):
    if tag_type == 3:  # int
        return struct.pack(">i", value)
    if tag_type == 8:  # string
        raw = value.encode("utf-8")
        return struct.pack(">H", len(raw)) + raw
    if tag_type == 9:  # list
        element_type, items = value
        out = struct.pack(">bi", element_type, len(items))
        for item in items:
            out += tag_payload(element_type, item)
        return out
    if tag_type == 10:  # compound
        out = b""
        for key, (child_type, child_value) in value.items():
            out += struct.pack(">b", child_type) + tag_payload(8, key) + tag_payload(child_type, child_value)
        return out + b"\x00"
    if tag_type == 11:  # int array
        return struct.pack(">i", len(value)) + b"".join(struct.pack(">i", v) for v in value)
    raise ValueError(tag_type)


root = {
    "DataVersion": (3, 3465),
    "size": (9, (3, [17, 40, 17])),
    "palette": (9, (10, [{"Name": (8, "minecraft:air")}])),
    "blocks": (9, (10, [])),
    "entities": (9, (10, [])),
}
payload = b"\x0a" + tag_payload(8, "") + tag_payload(10, root)
with gzip.open(os.path.join(STRUCT, "utilmachines_layout.nbt"), "wb") as handle:
    handle.write(payload)
print("template written", len(payload))
