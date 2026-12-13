"""Generates the static block/item models, blockstates, loot tables and the slice-local
pickaxe tag for conventional explosives stage 1. Run from port-1.20.1 with Python 3 (UTF-8)."""
import json
import os

ROOT = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm")
DATA = os.path.join(ROOT, "src", "main", "resources", "data")


def write(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(value, handle, indent=2)
        handle.write("\n")


def blockstate(name, value):
    write(os.path.join(ASSETS, "blockstates", name + ".json"), value)


def block_model(name, value):
    write(os.path.join(ASSETS, "models", "block", name + ".json"), value)


def item_model(name, value):
    write(os.path.join(ASSETS, "models", "item", name + ".json"), value)


def loot(name):
    write(os.path.join(DATA, "hbm", "loot_tables", "blocks", name + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })


# --- TNT family: cube_bottom_top with the original side/top/bottom textures and armed variants.
for name in ("tnt_ntm", "dynamite", "c4", "semtex"):
    block_model(name, {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {
            "side": "hbm:block/%s_side" % name,
            "top": "hbm:block/%s_top" % name,
            "bottom": "hbm:block/%s_bottom" % name,
        },
    })
    blockstate(name, {"variants": {
        "armed=false": {"model": "hbm:block/" + name},
        "armed=true": {"model": "hbm:block/" + name},
    }})
    item_model(name, {"parent": "hbm:block/" + name})
    loot(name)

# The block id is tnt_ntm but the texture set is "tnt"; patch that one file.
block_model("tnt_ntm", {
    "parent": "minecraft:block/cube_bottom_top",
    "textures": {
        "side": "hbm:block/tnt_side",
        "top": "hbm:block/tnt_top",
        "bottom": "hbm:block/tnt_bottom",
    },
})

# --- Plastic explosive blocks: orientable front texture, four horizontal facings.
for name in ("block_c4", "block_semtex"):
    model_name = name
    block_model(model_name, {
        "parent": "minecraft:block/orientable",
        "textures": {
            "top": "hbm:block/" + name,
            "bottom": "hbm:block/" + name,
            "side": "hbm:block/" + name,
            "front": "hbm:block/" + name + "_front",
        },
    })
    blockstate(name, {"variants": {
        "facing=north": {"model": "hbm:block/" + model_name},
        "facing=east": {"model": "hbm:block/" + model_name, "y": 90},
        "facing=south": {"model": "hbm:block/" + model_name, "y": 180},
        "facing=west": {"model": "hbm:block/" + model_name, "y": 270},
    }})
    item_model(name, {"parent": "hbm:block/" + model_name})
    loot(name)

# --- Timed charges: a 6/16 plate against the side opposite the clicked face.
CHARGE_ROTATION = {
    "north": {},
    "south": {"y": 180},
    "east": {"y": 270},
    "west": {"y": 90},
    "up": {"x": 270},
    "down": {"x": 90},
}
for name in ("charge_dynamite", "charge_miner", "charge_c4", "charge_semtex"):
    model = "hbm:block/" + name + "_plate"
    block_model(name + "_plate", {
        "textures": {"particle": "hbm:block/" + name, "plate": "hbm:block/" + name},
        "elements": [{
            "from": [0, 0, 10],
            "to": [16, 16, 16],
            "faces": {
                "down": {"texture": "#plate"},
                "up": {"texture": "#plate"},
                "north": {"texture": "#plate"},
                "south": {"texture": "#plate"},
                "west": {"texture": "#plate"},
                "east": {"texture": "#plate"},
            },
        }],
    })
    variants = {}
    for facing, rotation in CHARGE_ROTATION.items():
        variant = {"model": model}
        variant.update(rotation)
        variants["facing=" + facing] = variant
    blockstate(name, {"variants": variants})
    item_model(name, {"parent": model})

# --- Landmines: flat custom boxes from the original setBlockBoundsBasedOnState.
MINES = {
    "mine_ap": ([5, 0, 5], [11, 1, 11]),
    "mine_he": ([4, 0, 4], [12, 2, 12]),
    "mine_shrap": ([5, 0, 5], [11, 1, 11]),
    "mine_fat": ([5, 0, 4], [11, 6, 12]),
    "mine_naval": ([0, 0, 0], [16, 16, 16]),
}
for name, (start, end) in MINES.items():
    block_model(name, {
        "textures": {"particle": "hbm:block/" + name, "all": "hbm:block/" + name},
        "elements": [{
            "from": start,
            "to": end,
            "faces": {
                "down": {"texture": "#all", "cullface": "down"},
                "up": {"texture": "#all", "cullface": "up"},
                "north": {"texture": "#all"},
                "south": {"texture": "#all"},
                "west": {"texture": "#all"},
                "east": {"texture": "#all"},
            },
        }],
    })
    blockstate(name, {"variants": {"": {"model": "hbm:block/" + name}}})
    item_model(name, {"parent": "hbm:block/" + name})

# --- Detonator items.
for name in ("detonator", "detonator_multi"):
    item_model(name, {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "hbm:item/" + name},
    })

# --- Slice-local pickaxe group (metal-cased blocks only; the TNT family used Material.tnt).
PICKAXE = ["block_c4", "block_semtex", "charge_dynamite", "charge_miner", "charge_c4",
           "charge_semtex", "mine_ap", "mine_he", "mine_shrap", "mine_fat", "mine_naval"]
write(os.path.join(DATA, "hbm", "tags", "blocks", "explosives_mineable.json"),
      {"replace": False, "values": ["hbm:" + name for name in PICKAXE]})

pickaxe_path = os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
with open(pickaxe_path, "r", encoding="utf-8") as handle:
    pickaxe = json.load(handle)
if "#hbm:explosives_mineable" not in pickaxe["values"]:
    pickaxe["values"].append("#hbm:explosives_mineable")
    write(pickaxe_path, pickaxe)
print("explosives assets written")
