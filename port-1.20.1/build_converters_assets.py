"""Generates the assets of the converter slice (UTF-8, no BOM)."""
import io
import json
import os
import shutil

WT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-converters"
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
for name in ["machine_converter_he_rf.png", "machine_converter_rf_he.png",
             "machine_funnel_top.png", "machine_funnel_side.png", "machine_funnel_bottom.png",
             "oil_spill.png"]:
    copy(os.path.join(SRC_ASSETS, "textures", "blocks", name), os.path.join(TEXTURE_BLOCK, name))
copy(os.path.join(SRC_ASSETS, "textures", "models", "machines", "drain.png"),
     os.path.join(TEXTURE_BLOCK, "machine_drain.png"))
copy(os.path.join(SRC_ASSETS, "textures", "gui", "processing", "gui_funnel.png"),
     os.path.join(TEXTURE_GUI, "gui_funnel.png"))

# --- blockstates and models ----------------------------------------------------------------------
FACINGS = {"north": 0, "east": 90, "south": 180, "west": 270}
MACHINES = ["machine_converter_he_rf", "machine_converter_rf_he", "machine_funnel"]

for name in MACHINES:
    write_json(os.path.join(BLOCKSTATE, name + ".json"),
               {"variants": {"": {"model": "hbm:block/" + name}}})
    write_json(os.path.join(MODEL_ITEM, name + ".json"), {"parent": "hbm:block/" + name})

for name in ["machine_converter_he_rf", "machine_converter_rf_he"]:
    write_json(os.path.join(MODEL_BLOCK, name + ".json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/" + name}})

write_json(os.path.join(MODEL_BLOCK, "machine_funnel.json"), {
    "parent": "minecraft:block/cube_bottom_top",
    "textures": {
        "top": "hbm:block/machine_funnel_top",
        "bottom": "hbm:block/machine_funnel_bottom",
        "side": "hbm:block/machine_funnel_side",
    },
})

write_json(os.path.join(BLOCKSTATE, "machine_drain.json"), {
    "variants": {f"facing={facing}": {"model": "hbm:block/machine_drain", "y": rotation}
                 for facing, rotation in FACINGS.items()},
})
write_json(os.path.join(MODEL_BLOCK, "machine_drain.json"),
           {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/machine_drain"}})
write_json(os.path.join(MODEL_ITEM, "machine_drain.json"), {"parent": "hbm:block/machine_drain"})

# The original BlockLayering renders 2 pixels per metadata step; eight layer models are the 1.20.1
# equivalent of that height metadata (LAYERS 1..8).
oil_variants = {}
for layers in range(1, 9):
    height = layers * 2
    model = f"hbm:block/oil_spill_height{height}"
    oil_variants[f"layers={layers}"] = {"model": model}
    faces = {face: {"texture": "#all"} for face in ["down", "up", "north", "south", "west", "east"]}
    write_json(os.path.join(MODEL_BLOCK, f"oil_spill_height{height}.json"), {
        "textures": {"particle": "hbm:block/oil_spill", "all": "hbm:block/oil_spill"},
        "elements": [{"from": [0, 0, 0], "to": [16, height, 16], "faces": faces}],
    })
write_json(os.path.join(BLOCKSTATE, "oil_spill.json"), {"variants": oil_variants})

# --- loot tables ----------------------------------------------------------------------------------
for name in ["machine_converter_he_rf", "machine_converter_rf_he", "machine_drain", "machine_funnel"]:
    write_json(os.path.join(LOOT, name + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })

# --- pickaxe tag ----------------------------------------------------------------------------------
write_json(os.path.join(TAG, "converters_mineable.json"), {
    "replace": False,
    "values": ["hbm:machine_converter_he_rf", "hbm:machine_converter_rf_he",
               "hbm:machine_drain", "hbm:machine_funnel"],
})

pickaxe = os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
with io.open(pickaxe, "r", encoding="utf-8") as handle:
    tag = json.load(handle)
if "#hbm:converters_mineable" not in tag["values"]:
    tag["values"].append("#hbm:converters_mineable")
    write_json(pickaxe, tag)
    print("pickaxe tag updated")
