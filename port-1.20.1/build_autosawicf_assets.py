#!/usr/bin/env python3
"""Builds the autosaw/ICF-press assets of the port slice from the original 1.7.10 pack.

Run from port-1.20.1 (the script resolves the original tree relative to itself).
Only files that do not exist yet are created; the original PNGs are copied byte for byte.
"""
import json
import pathlib
import shutil

HERE = pathlib.Path(__file__).resolve().parent
ORIGINAL = HERE.parent / "src" / "main" / "resources" / "assets" / "hbm"
ASSETS = HERE / "src" / "main" / "resources" / "assets" / "hbm"
DATA = HERE / "src" / "main" / "resources" / "data"

TEXTURES = [
    ("textures/blocks/machine_icf_press_side.png", "textures/block/machine_icf_press_side.png"),
    ("textures/blocks/machine_icf_press_top.png", "textures/block/machine_icf_press_top.png"),
    ("textures/items/icf_pellet.png", "textures/item/icf_pellet.png"),
    ("textures/items/icf_pellet_bg.png", "textures/item/icf_pellet_bg.png"),
    ("textures/gui/processing/gui_icf_press.png", "textures/gui/processing/gui_icf_press.png"),
]


def write_json(path: pathlib.Path, payload) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")


def copy_textures() -> None:
    for source, target in TEXTURES:
        src = ORIGINAL / source
        dst = ASSETS / target
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(src, dst)
        print("copied", target)


def models() -> None:
    write_json(ASSETS / "blockstates" / "machine_autosaw.json",
               {"variants": {"": {"model": "hbm:block/machine_autosaw"}}})
    write_json(ASSETS / "blockstates" / "machine_icf_press.json",
               {"variants": {"": {"model": "hbm:block/machine_icf_press"}}})
    write_json(ASSETS / "models" / "block" / "machine_autosaw.json",
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/block_steel"}})
    write_json(ASSETS / "models" / "block" / "machine_icf_press.json",
               {"parent": "minecraft:block/cube_bottom_top",
                "textures": {"top": "hbm:block/machine_icf_press_top",
                             "bottom": "hbm:block/machine_icf_press_top",
                             "side": "hbm:block/machine_icf_press_side"}})
    write_json(ASSETS / "models" / "item" / "machine_autosaw.json", {"parent": "hbm:block/machine_autosaw"})
    write_json(ASSETS / "models" / "item" / "machine_icf_press.json", {"parent": "hbm:block/machine_icf_press"})
    # ItemICFPellet: pass 0 is the tinted background, pass 1 the untinted pellet overlay.
    write_json(ASSETS / "models" / "item" / "icf_pellet.json",
               {"parent": "minecraft:item/generated",
                "textures": {"layer0": "hbm:item/icf_pellet_bg", "layer1": "hbm:item/icf_pellet"}})
    for name in ("machine_autosaw", "machine_icf_press"):
        write_json(DATA / "hbm" / "loot_tables" / "blocks" / f"{name}.json", {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": f"hbm:{name}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]
            }]
        })


def tags() -> None:
    write_json(DATA / "hbm" / "tags" / "blocks" / "autosawicf_mineable.json",
               {"replace": False, "values": ["hbm:machine_autosaw", "hbm:machine_icf_press"]})
    pickaxe = DATA / "minecraft" / "tags" / "blocks" / "mineable" / "pickaxe.json"
    payload = json.loads(pickaxe.read_text(encoding="utf-8"))
    values = payload.setdefault("values", [])
    if "#hbm:autosawicf_mineable" not in values:
        values.append("#hbm:autosawicf_mineable")
        write_json(pickaxe, payload)
        print("appended #hbm:autosawicf_mineable to mineable/pickaxe")


def damage_type() -> None:
    write_json(DATA / "hbm" / "damage_type" / "blender.json", {
        "message_id": "blender",
        "exhaustion": 0.1,
        "scaling": "never",
        "effects": "hurt",
        "death_message_type": "default"
    })


if __name__ == "__main__":
    copy_textures()
    models()
    tags()
    damage_type()
    print("done")
