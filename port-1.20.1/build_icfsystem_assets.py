#!/usr/bin/env python3
"""Builds the ICF-slice assets from the original 1.7.10 resource pack.

Run from port-1.20.1. The original textures are copied byte for byte; models, blockstates,
loot tables and the slice-local pickaxe tag are generated with the original ids and values.
"""
import json
import pathlib
import shutil

HERE = pathlib.Path(__file__).resolve().parent
ORIGINAL = HERE.parent / "src" / "main" / "resources" / "assets" / "hbm"
ASSETS = HERE / "src" / "main" / "resources" / "assets" / "hbm"
DATA = HERE / "src" / "main" / "resources" / "data"

TEXTURES = [
    ("textures/blocks/icf_block.png", "textures/block/icf_block.png"),
    ("textures/blocks/icf_block_port.png", "textures/block/icf_block_port.png"),
    ("textures/blocks/icf_capacitor_side.png", "textures/block/icf_capacitor_side.png"),
    ("textures/blocks/icf_capacitor_top.png", "textures/block/icf_capacitor_top.png"),
    ("textures/blocks/icf_casing.png", "textures/block/icf_casing.png"),
    ("textures/blocks/icf_cell.png", "textures/block/icf_cell.png"),
    ("textures/blocks/icf_component.png", "textures/block/icf_component.png"),
    ("textures/blocks/icf_component.vessel.png", "textures/block/icf_component.vessel.png"),
    ("textures/blocks/icf_component.vessel_welded.png", "textures/block/icf_component.vessel_welded.png"),
    ("textures/blocks/icf_component.structure.png", "textures/block/icf_component.structure.png"),
    ("textures/blocks/icf_component.structure_bolted.png", "textures/block/icf_component.structure_bolted.png"),
    ("textures/blocks/icf_controller.png", "textures/block/icf_controller.png"),
    ("textures/blocks/icf_emitter.png", "textures/block/icf_emitter.png"),
    ("textures/blocks/icf_port.png", "textures/block/icf_port.png"),
    ("textures/blocks/icf_turbocharger.png", "textures/block/icf_turbocharger.png"),
    ("textures/blocks/struct_icf_core.png", "textures/block/struct_icf_core.png"),
    ("textures/gui/reactors/gui_icf.png", "textures/gui/reactors/gui_icf.png"),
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
    write_json(ASSETS / "blockstates" / "icf.json", {
        "variants": {
            "facing=north": {"model": "hbm:block/icf"},
            "facing=east": {"model": "hbm:block/icf"},
            "facing=south": {"model": "hbm:block/icf"},
            "facing=west": {"model": "hbm:block/icf"},
        }
    })
    write_json(ASSETS / "blockstates" / "struct_icf_core.json", {
        "variants": {
            "facing=north": {"model": "hbm:block/struct_icf_core"},
            "facing=east": {"model": "hbm:block/struct_icf_core"},
            "facing=south": {"model": "hbm:block/struct_icf_core"},
            "facing=west": {"model": "hbm:block/struct_icf_core"},
        }
    })
    write_json(ASSETS / "blockstates" / "icf_controller.json", {
        "variants": {
            "facing=north": {"model": "hbm:block/icf_controller"},
            "facing=east": {"model": "hbm:block/icf_controller", "y": 90},
            "facing=south": {"model": "hbm:block/icf_controller", "y": 180},
            "facing=west": {"model": "hbm:block/icf_controller", "y": 270},
        }
    })
    write_json(ASSETS / "blockstates" / "icf_part.json", {
        "multipart": [{"apply": {"model": "hbm:block/icf_part"}}]
    })
    write_json(ASSETS / "blockstates" / "icf_block.json", {
        "variants": {
            "port=false": {"model": "hbm:block/icf_block"},
            "port=true": {"model": "hbm:block/icf_block_port"},
        }
    })

    component_variants = ["", "vessel", "vessel_welded", "structure", "structure_bolted"]
    component_states = {}
    for i, suffix in enumerate(component_variants):
        name = "icf_component" + ("_" + suffix if suffix else "")
        write_json(ASSETS / "models" / "block" / (name + ".json"),
                   {"parent": "minecraft:block/cube_all",
                    "textures": {"all": "hbm:block/icf_component" + ("." + suffix if suffix else "")}})
        component_states["variant=" + str(i)] = {"model": "hbm:block/" + name}
    write_json(ASSETS / "blockstates" / "icf_component.json", {"variants": component_states})

    laser_parts = [
        ("casing", "icf_casing", "icf_casing"),
        ("port", "icf_port", "icf_port"),
        ("cell", "icf_cell", "icf_cell"),
        ("emitter", "icf_emitter", "icf_emitter"),
        ("capacitor", "icf_capacitor_side", "icf_capacitor_top"),
        ("turbo", "icf_turbocharger", "icf_capacitor_top"),
    ]
    laser_states = {}
    for i, (suffix, side, top) in enumerate(laser_parts):
        name = "icf_laser_" + suffix
        write_json(ASSETS / "models" / "block" / (name + ".json"),
                   {"parent": "minecraft:block/cube_bottom_top",
                    "textures": {"top": "hbm:block/" + top, "bottom": "hbm:block/" + top,
                                 "side": "hbm:block/" + side}})
        laser_states["variant=" + str(i)] = {"model": "hbm:block/" + name}
    write_json(ASSETS / "blockstates" / "icf_laser_component.json", {"variants": laser_states})

    write_json(ASSETS / "models" / "block" / "icf.json",
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/block_steel"}})
    write_json(ASSETS / "models" / "block" / "icf_part.json",
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/block_steel"}})
    write_json(ASSETS / "models" / "block" / "struct_icf_core.json",
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/struct_icf_core"}})
    write_json(ASSETS / "models" / "block" / "icf_controller.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": "hbm:block/icf_casing", "front": "hbm:block/icf_controller",
                     "side": "hbm:block/icf_casing", "top": "hbm:block/icf_casing",
                     "bottom": "hbm:block/icf_casing"},
        "elements": [{
            "from": [0, 0, 0], "to": [16, 16, 16],
            "faces": {
                "down": {"texture": "#bottom", "cullface": "down"},
                "up": {"texture": "#top", "cullface": "up"},
                "north": {"texture": "#front", "cullface": "north"},
                "south": {"texture": "#side", "cullface": "south"},
                "west": {"texture": "#side", "cullface": "west"},
                "east": {"texture": "#side", "cullface": "east"}
            }
        }]
    })
    write_json(ASSETS / "models" / "block" / "icf_block.json",
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/icf_block"}})
    write_json(ASSETS / "models" / "block" / "icf_block_port.json",
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/icf_block_port"}})

    for name in ("icf", "icf_controller", "struct_icf_core", "icf_block"):
        write_json(ASSETS / "models" / "item" / (name + ".json"), {"parent": "hbm:block/" + name})
    write_json(ASSETS / "models" / "item" / "icf_component.json",
               {"parent": "hbm:block/icf_component"})
    write_json(ASSETS / "models" / "item" / "icf_laser_component.json",
               {"parent": "hbm:block/icf_laser_casing"})


def loot() -> None:
    def simple(name: str, copy_state: bool = False) -> None:
        payload = {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
        }
        if copy_state:
            payload["pools"][0]["entries"][0]["functions"] = [{
                "function": "minecraft:copy_state",
                "block": "hbm:" + name,
                "properties": ["variant"],
            }]
        write_json(DATA / "hbm" / "loot_tables" / "blocks" / (name + ".json"), payload)

    for name in ("icf", "icf_controller", "struct_icf_core", "icf_component", "icf_laser_component"):
        simple(name, name in ("icf_component", "icf_laser_component"))


def tags() -> None:
    values = ["hbm:icf", "hbm:icf_part", "hbm:icf_controller", "hbm:struct_icf_core",
              "hbm:icf_component", "hbm:icf_laser_component", "hbm:icf_block"]
    write_json(DATA / "hbm" / "tags" / "blocks" / "icfsystem_mineable.json",
               {"replace": False, "values": values})
    pickaxe = DATA / "minecraft" / "tags" / "blocks" / "mineable" / "pickaxe.json"
    payload = json.loads(pickaxe.read_text(encoding="utf-8"))
    entries = payload.setdefault("values", [])
    if "#hbm:icfsystem_mineable" not in entries:
        entries.append("#hbm:icfsystem_mineable")
        write_json(pickaxe, payload)
        print("appended #hbm:icfsystem_mineable to mineable/pickaxe")


def main() -> None:
    copy_textures()
    models()
    loot()
    tags()


if __name__ == "__main__":
    main()
