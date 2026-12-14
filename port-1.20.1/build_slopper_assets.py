"""Generates the block/item assets of the ore slopper + radiolysis slice.

Inputs are the original 1.7.10 resources under `../src/main/resources/assets/hbm`.
Run from `port-1.20.1`:  python build_slopper_assets.py
"""
import json
import os
import shutil

from PIL import Image

ROOT = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(ROOT, "..", "src", "main", "resources", "assets", "hbm")
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "hbm")
DATA = os.path.join(RES, "data")

BEDROCK_TYPES = [
    ("light", 0xFFFFFF, 0x353535),
    ("heavy", 0x868686, 0x000000),
    ("rare", 0xE6E6B6, 0x1C1C00),
    ("actinide", 0xC1C7BD, 0x2B3227),
    ("nonmetal", 0xAFAFAF, 0x0F0F0F),
    ("crystal", 0xE2FFFA, 0x1E8A77),
]

PELLETS = [
    "pellet_rtg_radium",
    "pellet_rtg_weak",
    "pellet_rtg",
    "pellet_rtg_strontium",
    "pellet_rtg_cobalt",
    "pellet_rtg_actinium",
    "pellet_rtg_americium",
    "pellet_rtg_polonium",
    "pellet_rtg_gold",
    "pellet_rtg_lead",
]

DEPLETED = ["bismuth", "mercury", "neptunium", "lead", "zirconium", "nickel"]


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(value, handle, indent=2)
        handle.write("\n")


def copy(src, dst):
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(src, dst)


def blockstates():
    for machine in ("machine_ore_slopper", "machine_radiolysis"):
        variants = {}
        for facing, y in (("north", 0), ("east", 0), ("south", 0), ("west", 0)):
            variants["facing=" + facing] = {"model": "hbm:block/" + machine, "y": y}
        write_json(os.path.join(ASSETS, "blockstates", machine + ".json"), {"variants": variants})
        write_json(os.path.join(ASSETS, "blockstates", machine + "_part.json"),
                   {"variants": {"": {"model": "minecraft:block/air"}}})


def block_models():
    write_json(os.path.join(ASSETS, "models", "block", "machine_ore_slopper.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/block_steel"}})
    write_json(os.path.join(ASSETS, "models", "block", "machine_radiolysis.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/block_steel_machine"}})
    for machine in ("machine_ore_slopper", "machine_radiolysis"):
        write_json(os.path.join(ASSETS, "models", "item", machine + ".json"),
                   {"parent": "hbm:block/" + machine})


def bedrock_textures():
    template = Image.open(os.path.join(SRC, "textures", "items", "bedrock_ore_base_light.png")).convert("RGBA")
    for name, light, dark in BEDROCK_TYPES:
        image = template.copy()
        pixels = image.load()
        for x in range(image.width):
            for y in range(image.height):
                r, g, b, a = pixels[x, y]
                if a == 0:
                    continue
                factor = max(0.0, min(1.0, (r - 0x50) / (0xFF - 0x50)))
                pixels[x, y] = tuple(
                    int(round(((light >> shift) & 0xFF) + (((dark >> shift) & 0xFF) - ((light >> shift) & 0xFF)) * factor))
                    for shift in (16, 8, 0)) + (a,)
        image.save(os.path.join(ASSETS, "textures", "item", "bedrock_ore_base_" + name + ".png"))


def bedrock_models():
    copy(os.path.join(SRC, "textures", "items", "bedrock_ore_new.png"),
         os.path.join(ASSETS, "textures", "item", "bedrock_ore_new.png"))
    write_json(os.path.join(ASSETS, "models", "item", "bedrock_ore_base.json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/bedrock_ore_new"}})
    overrides = []
    for index, (name, _, _) in enumerate(BEDROCK_TYPES):
        if index != 0:
            overrides.append({"predicate": {"custom_model_data": index}, "model": "hbm:item/bedrock_ore_" + name})
            write_json(os.path.join(ASSETS, "models", "item", "bedrock_ore_" + name + ".json"),
                       {"parent": "minecraft:item/generated",
                        "textures": {"layer0": "hbm:item/bedrock_ore_base_" + name}})
    model = {"parent": "minecraft:item/generated",
             "textures": {"layer0": "hbm:item/bedrock_ore_base_light"}}
    if overrides:
        model["overrides"] = overrides
    write_json(os.path.join(ASSETS, "models", "item", "bedrock_ore.json"), model)


def pellet_assets():
    for pellet in PELLETS:
        copy(os.path.join(SRC, "textures", "items", pellet + ".png"),
             os.path.join(ASSETS, "textures", "item", pellet + ".png"))
        write_json(os.path.join(ASSETS, "models", "item", pellet + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/" + pellet}})

    overrides = []
    for index, material in enumerate(DEPLETED):
        source = "pellet_rtg_depleted." + material + ".png"
        texture = "pellet_rtg_depleted_" + material
        copy(os.path.join(SRC, "textures", "items", source),
             os.path.join(ASSETS, "textures", "item", texture + ".png"))
        write_json(os.path.join(ASSETS, "models", "item", texture + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/" + texture}})
        if index != 0:
            overrides.append({"predicate": {"custom_model_data": index},
                              "model": "hbm:item/" + texture})
    model = {"parent": "minecraft:item/generated",
             "textures": {"layer0": "hbm:item/pellet_rtg_depleted_bismuth"}}
    if overrides:
        model["overrides"] = overrides
    write_json(os.path.join(ASSETS, "models", "item", "pellet_rtg_depleted.json"), model)


def gui_textures():
    copy(os.path.join(SRC, "textures", "gui", "processing", "gui_ore_slopper.png"),
         os.path.join(ASSETS, "textures", "gui", "processing", "gui_ore_slopper.png"))
    copy(os.path.join(SRC, "textures", "gui", "gui_radiolysis.png"),
         os.path.join(ASSETS, "textures", "gui", "gui_radiolysis.png"))


def loot_tables():
    for machine in ("machine_ore_slopper", "machine_radiolysis"):
        write_json(os.path.join(DATA, "hbm", "loot_tables", "blocks", machine + ".json"), {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "hbm:" + machine}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
        })


def pickaxe_tag():
    write_json(os.path.join(DATA, "hbm", "tags", "blocks", "slopper_radiolysis_mineable.json"), {
        "replace": False,
        "values": [
            "hbm:machine_ore_slopper",
            "hbm:machine_ore_slopper_part",
            "hbm:machine_radiolysis",
            "hbm:machine_radiolysis_part",
        ],
    })
    path = os.path.join(DATA, "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    with open(path, encoding="utf-8") as handle:
        tag = json.load(handle)
    entry = "#hbm:slopper_radiolysis_mineable"
    if entry not in tag["values"]:
        tag["values"].append(entry)
    write_json(path, tag)


def main():
    blockstates()
    block_models()
    bedrock_textures()
    bedrock_models()
    pellet_assets()
    gui_textures()
    loot_tables()
    pickaxe_tag()
    print("slopper/radiolysis assets written")


if __name__ == "__main__":
    main()
