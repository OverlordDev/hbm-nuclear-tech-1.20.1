"""Assets of the door slice: textures, blockstates, models, loot tables, recipes, the slice-local
pickaxe tag and the three original sound files with their sounds.json entries.

Source assets are the original 1.7.10 resources of this worktree:
  src/main/resources/assets/hbm/textures/blocks/{door_<kind>_lower,door_<kind>_upper}.png
  src/main/resources/assets/hbm/textures/blocks/{trapdoor_steel,blast_door,block_steel}.png
  src/main/resources/assets/hbm/textures/items/door_<kind>.png
  src/main/resources/assets/hbm/sounds/block/{door_open_1,door_open_2,reactorStart,reactorStop}.ogg

Run from the port directory: python build_doors_assets.py
"""
import io
import json
import os
import struct

HERE = os.path.dirname(os.path.abspath(__file__))
ORIGINAL = os.path.join(HERE, "..", "src", "main", "resources", "assets", "hbm")
ASSETS = os.path.join(HERE, "src", "main", "resources", "assets", "hbm")
DATA = os.path.join(HERE, "src", "main", "resources", "data", "hbm")

DOORS = [
    ("door_metal", 5.0, 5.0),
    ("door_office", 10.0, 10.0),
    ("door_bunker", 10.0, 100.0),
    ("door_red", 10.0, 100.0),
]

BASE_ROTATION = {"east": 0, "south": 90, "west": 180, "north": 270}


def write(path, payload):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(payload)


def write_json(path, value):
    write(path, json.dumps(value, indent=2, ensure_ascii=False) + "\n")


def copy_binary(source, target):
    with io.open(source, "rb") as handle:
        payload = handle.read()
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with io.open(target, "wb") as handle:
        handle.write(payload)


def door_models(kind):
    lower = "hbm:block/%s_lower" % kind
    upper = "hbm:block/%s_upper" % kind
    for half in ("bottom", "top"):
        for hinge in ("left", "right"):
            for open_suffix in ("", "_open"):
                parent = "minecraft:block/door_%s_%s%s" % (half, hinge, open_suffix)
                name = "%s_%s_%s%s" % (kind, half, hinge, open_suffix)
                write_json(os.path.join(ASSETS, "models", "block", name + ".json"), {
                    "parent": parent,
                    "textures": {"bottom": lower, "top": upper},
                })


def door_blockstate(kind):
    variants = {}
    for facing, base in BASE_ROTATION.items():
        for half in ("lower", "upper"):
            model_half = "bottom" if half == "lower" else "top"
            for hinge in ("left", "right"):
                for is_open in (False, True):
                    key = "facing=%s,half=%s,hinge=%s,open=%s" % (facing, half, hinge, str(is_open).lower())
                    model = "hbm:block/%s_%s_%s%s" % (kind, model_half, hinge, "_open" if is_open else "")
                    rotation = base
                    if is_open:
                        rotation = (base + (90 if hinge == "left" else -90)) % 360
                    entry = {"model": model}
                    if rotation:
                        entry["y"] = rotation
                    variants[key] = entry
    write_json(os.path.join(ASSETS, "blockstates", kind + ".json"), {"variants": variants})


def door_loot(kind):
    write_json(os.path.join(DATA, "loot_tables", "blocks", kind + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + kind}],
            "conditions": [
                {"condition": "minecraft:survives_explosion"},
                # BlockModDoor.getItemDropped returned null for the upper half (meta & 8).
                {"condition": "minecraft:block_state_property", "block": "hbm:" + kind,
                 "properties": {"half": "lower"}},
            ],
        }],
    })


def simple_loot(name):
    write_json(os.path.join(DATA, "loot_tables", "blocks", name + ".json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })


def recipes():
    # CraftingManager: door_metal "II" "SS" "II" with iron plates and steel plates.
    write_json(os.path.join(DATA, "recipes", "door_metal.json"), {
        "type": "minecraft:crafting_shaped",
        "pattern": ["II", "SS", "II"],
        "key": {"I": {"tag": "forge:plates/iron"}, "S": {"tag": "forge:plates/steel"}},
        "result": {"item": "hbm:door_metal"},
    })
    # CraftingManager: door_office "II" "SS" "II" with planks and iron plates.
    write_json(os.path.join(DATA, "recipes", "door_office.json"), {
        "type": "minecraft:crafting_shaped",
        "pattern": ["II", "SS", "II"],
        "key": {"I": {"tag": "minecraft:planks"}, "S": {"tag": "forge:plates/iron"}},
        "result": {"item": "hbm:door_office"},
    })
    # CraftingManager: door_bunker "II" "SS" "II" with steel plates and lead (Pb) plates.
    write_json(os.path.join(DATA, "recipes", "door_bunker.json"), {
        "type": "minecraft:crafting_shaped",
        "pattern": ["II", "SS", "II"],
        "key": {"I": {"tag": "forge:plates/steel"}, "S": {"tag": "forge:plates/lead"}},
        "result": {"item": "hbm:door_bunker"},
    })
    # CraftingManager: addShapelessAuto(trapdoor_steel, Blocks.trapdoor, STEEL.ingot()).
    write_json(os.path.join(DATA, "recipes", "trapdoor_steel.json"), {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": "minecraft:oak_trapdoor"}, {"tag": "forge:ingots/steel"}],
        "result": {"item": "hbm:trapdoor_steel"},
    })


def sounds():
    for name in ("door_open_1.ogg", "door_open_2.ogg", "reactorStart.ogg", "reactorStop.ogg"):
        copy_binary(os.path.join(ORIGINAL, "sounds", "block", name),
                    os.path.join(ASSETS, "sounds", "block", name))

    path = os.path.join(ASSETS, "sounds.json")
    with io.open(path, encoding="utf-8") as handle:
        text = handle.read()
    entries = [
        ("block.open_door", ["block/door_open_1", "block/door_open_2"]),
        ("block.reactor_start", ["block/reactorStart"]),
        ("block.reactor_stop", ["block/reactorStop"]),
    ]
    added = []
    for key, files in entries:
        if '"%s"' % key in text:
            continue
        added.append((key, files))
    if not added:
        return
    block = []
    for key, files in added:
        block.append('  "%s": {\n    "category": "block",\n    "sounds": [\n%s\n    ]\n  }'
                     % (key, ",\n".join('      {\n        "name": "%s",\n        "stream": false\n      }' % f
                                        for f in files)))
    text = text.rstrip()
    assert text.endswith("}")
    body = text[:-1].rstrip()
    text = body + ",\n" + ",\n".join(block) + "\n}\n"
    write(path, text)


def main():
    for kind, _hardness, _resistance in DOORS:
        for suffix in ("lower", "upper"):
            copy_binary(os.path.join(ORIGINAL, "textures", "blocks", "%s_%s.png" % (kind, suffix)),
                        os.path.join(ASSETS, "textures", "block", "%s_%s.png" % (kind, suffix)))
        copy_binary(os.path.join(ORIGINAL, "textures", "items", kind + ".png"),
                    os.path.join(ASSETS, "textures", "item", kind + ".png"))
        door_models(kind)
        door_blockstate(kind)
        door_loot(kind)
        write_json(os.path.join(ASSETS, "models", "item", kind + ".json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": "hbm:item/" + kind},
        })

    copy_binary(os.path.join(ORIGINAL, "textures", "blocks", "trapdoor_steel.png"),
                os.path.join(ASSETS, "textures", "block", "trapdoor_steel.png"))
    for suffix, parent in (("bottom", "template_trapdoor_bottom"), ("top", "template_trapdoor_top"),
                           ("open", "template_trapdoor_open")):
        write_json(os.path.join(ASSETS, "models", "block", "trapdoor_steel_%s.json" % suffix), {
            "parent": "minecraft:block/" + parent,
            "textures": {"texture": "hbm:block/trapdoor_steel"},
        })
    trapdoor_variants = {}
    open_rotation = {"east": 90, "south": 180, "west": 270, "north": 0}
    for facing in BASE_ROTATION:
        for half in ("bottom", "top"):
            for is_open in (False, True):
                key = "facing=%s,half=%s,open=%s" % (facing, half, str(is_open).lower())
                if is_open:
                    entry = {"model": "hbm:block/trapdoor_steel_open"}
                    rotation = open_rotation[facing]
                    if rotation:
                        entry["y"] = rotation
                else:
                    entry = {"model": "hbm:block/trapdoor_steel_" + half}
                trapdoor_variants[key] = entry
    write_json(os.path.join(ASSETS, "blockstates", "trapdoor_steel.json"), {"variants": trapdoor_variants})
    write_json(os.path.join(ASSETS, "models", "item", "trapdoor_steel.json"),
               {"parent": "hbm:block/trapdoor_steel_bottom"})
    simple_loot("trapdoor_steel")

    copy_binary(os.path.join(ORIGINAL, "textures", "blocks", "blast_door.png"),
                os.path.join(ASSETS, "textures", "block", "blast_door.png"))
    copy_binary(os.path.join(ORIGINAL, "textures", "blocks", "block_steel.png"),
                os.path.join(ASSETS, "textures", "block", "block_steel.png"))
    write_json(os.path.join(ASSETS, "models", "block", "blast_door.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/blast_door"}})
    write_json(os.path.join(ASSETS, "models", "block", "blast_door_part.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/block_steel"}})
    write_json(os.path.join(ASSETS, "blockstates", "blast_door.json"), {
        "variants": {
            "facing=east": {"model": "hbm:block/blast_door"},
            "facing=north": {"model": "hbm:block/blast_door", "y": 90},
        }
    })
    write_json(os.path.join(ASSETS, "blockstates", "blast_door_part.json"), {
        "variants": {"part=%d" % i: {"model": "hbm:block/blast_door_part"} for i in range(1, 7)}
    })
    write_json(os.path.join(ASSETS, "models", "item", "blast_door.json"),
               {"parent": "hbm:block/blast_door"})
    simple_loot("blast_door")

    recipes()
    sounds()

    write_json(os.path.join(DATA, "tags", "blocks", "doors_pickaxe.json"), {
        "replace": False,
        "values": ["hbm:door_metal", "hbm:door_office", "hbm:door_bunker", "hbm:door_red",
                   "hbm:trapdoor_steel", "hbm:blast_door", "hbm:blast_door_part"],
    })
    print("door assets written")


if __name__ == "__main__":
    main()
