import json
import os

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-foundry\port-1.20.1\src\main\resources"
ASSETS = os.path.join(ROOT, "assets", "hbm")
DATA = os.path.join(ROOT, "data")


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(obj, handle, indent=2)
        handle.write("\n")


def blockstate(name, facing=False):
    model = "hbm:block/" + name
    if not facing:
        write(os.path.join(ASSETS, "blockstates", name + ".json"),
              {"variants": {"": {"model": model}}})
        return
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
        "facing=north": {"model": model, "y": 90},
        "facing=east": {"model": model, "y": 180},
        "facing=south": {"model": model, "y": 270},
        "facing=west": {"model": model},
    }})


def cube_all(name, texture):
    write(os.path.join(ASSETS, "models", "block", name + ".json"),
          {"parent": "minecraft:block/cube_all", "textures": {"all": texture}})


def cube_bottom_top(name, top, side, bottom):
    write(os.path.join(ASSETS, "models", "block", name + ".json"),
          {"parent": "minecraft:block/cube_bottom_top",
           "textures": {"top": top, "side": side, "bottom": bottom}})


def slab_model(name, height, top, side, bottom):
    write(os.path.join(ASSETS, "models", "block", name + ".json"), {
        "textures": {"particle": side, "top": top, "side": side, "bottom": bottom},
        "elements": [{
            "from": [0, 0, 0],
            "to": [16, height, 16],
            "faces": {
                "down": {"texture": "#bottom"},
                "up": {"texture": "#top"},
                "north": {"texture": "#side"},
                "south": {"texture": "#side"},
                "west": {"texture": "#side"},
                "east": {"texture": "#side"},
            },
        }],
    })


def loot(name):
    write(os.path.join(DATA, "hbm", "loot_tables", "blocks", name + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })


def item_model(name):
    write(os.path.join(ASSETS, "models", "item", name + ".json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/" + name}})


# Block states
for name, facing in [("machine_crucible", True), ("machine_crucible_part", False), ("foundry_mold", False),
                     ("foundry_basin", False), ("foundry_channel", False), ("foundry_tank", False),
                     ("foundry_outlet", True), ("foundry_slagtap", True), ("slag", False)]:
    blockstate(name, facing)

# Block models
cube_all("machine_crucible", "hbm:block/brick_fire")
cube_all("machine_crucible_part", "hbm:block/brick_fire")
slab_model("foundry_mold", 8, "hbm:block/foundry_mold_top", "hbm:block/foundry_mold_side", "hbm:block/foundry_mold_bottom")
slab_model("foundry_basin", 15, "hbm:block/foundry_basin_top", "hbm:block/foundry_basin_side", "hbm:block/foundry_basin_bottom")
slab_model("foundry_channel", 8, "hbm:block/foundry_channel_top", "hbm:block/foundry_channel_side", "hbm:block/foundry_channel_bottom")
cube_bottom_top("foundry_tank", "hbm:block/foundry_tank_top", "hbm:block/foundry_tank_side", "hbm:block/foundry_tank_bottom")
slab_model("foundry_outlet", 8, "hbm:block/foundry_outlet_top", "hbm:block/foundry_outlet_side", "hbm:block/foundry_outlet_bottom")
slab_model("foundry_slagtap", 8, "hbm:block/foundry_slagtap_top", "hbm:block/foundry_slagtap_side", "hbm:block/foundry_slagtap_bottom")
cube_all("slag", "hbm:block/block_slag")

# Loot tables
for name in ["machine_crucible", "foundry_mold", "foundry_basin", "foundry_channel", "foundry_tank",
             "foundry_outlet", "foundry_slagtap"]:
    loot(name)

# Item models
for name in ["scraps", "ingot_dura_steel", "ingot_ferrouranium", "ingot_tcalloy", "ingot_bismuth_bronze"]:
    item_model(name)

molds = [("nugget", 0, 0.00), ("billet", 1, 0.01), ("ingot", 2, 0.02), ("plate", 3, 0.03),
         ("wire", 4, 0.04), ("plate_cast", 19, 0.19), ("wire_dense", 20, 0.20), ("shell", 8, 0.08),
         ("pipe", 9, 0.09), ("ingots", 10, 0.10), ("plates", 11, 0.11), ("plates_cast", 13, 0.13),
         ("wires_dense", 21, 0.21), ("block", 12, 0.12)]
for name, _, _ in molds:
    item_model("mold_" + name)

write(os.path.join(ASSETS, "models", "item", "mold.json"), {
    "parent": "minecraft:item/generated",
    "textures": {"layer0": "hbm:item/mold_nugget"},
    "overrides": [{"predicate": {"hbm:mold": value}, "model": "hbm:item/mold_" + name} for name, _, value in molds],
})

# Crafting recipes
def shaped(name, pattern, key, result, count=1):
    write(os.path.join(DATA, "hbm", "recipes", name + ".json"), {
        "type": "minecraft:crafting_shaped",
        "pattern": pattern,
        "key": key,
        "result": {"item": result, "count": count},
    })


def shapeless(name, ingredients, result):
    write(os.path.join(DATA, "hbm", "recipes", name + ".json"), {
        "type": "minecraft:crafting_shapeless",
        "ingredients": ingredients,
        "result": {"item": result, "count": 1},
    })


brick = {"item": "hbm:ingot_firebrick"}
slab = {"item": "minecraft:smooth_stone_slab"}
shaped("foundry_mold", ["B B", "BSB"], {"B": brick, "S": slab}, "hbm:foundry_mold")
shaped("foundry_basin", ["B B", "B B", "BSB"], {"B": brick, "S": slab}, "hbm:foundry_basin")
shaped("foundry_channel", ["B B", " S "], {"B": brick, "S": slab}, "hbm:foundry_channel", 4)
shaped("foundry_tank", ["B B", "I I", "BSB"], {"B": brick, "I": {"item": "hbm:ingot_steel"}, "S": slab}, "hbm:foundry_tank")
shapeless("foundry_outlet", [{"item": "hbm:foundry_channel"}, {"item": "hbm:plate_steel"}], "hbm:foundry_outlet")
shapeless("foundry_slagtap", [{"item": "hbm:foundry_channel"}, {"item": "minecraft:stone_bricks"}], "hbm:foundry_slagtap")

# Tags: new alloy ingots and the slice-local pickaxe fragment
for name in ["dura_steel", "ferrouranium", "tcalloy", "bismuth_bronze"]:
    tag = name
    if name == "dura_steel":
        tag = "durasteel"
    elif name == "bismuth_bronze":
        tag = "bismuthbronze"
    write(os.path.join(DATA, "forge", "tags", "items", "ingots", tag + ".json"),
          {"replace": False, "values": ["hbm:ingot_" + name]})

write(os.path.join(DATA, "hbm", "tags", "blocks", "foundry_mineable.json"), {
    "replace": False,
    "values": [
        "hbm:machine_crucible",
        "hbm:machine_crucible_part",
        "hbm:foundry_mold",
        "hbm:foundry_basin",
        "hbm:foundry_channel",
        "hbm:foundry_tank",
        "hbm:foundry_outlet",
        "hbm:foundry_slagtap",
    ],
})

print("assets and data written")
