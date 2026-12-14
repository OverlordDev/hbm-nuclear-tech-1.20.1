"""Builds the mining laser assets: textures, blockstates, models, loot table and pickaxe tag.

Run from port-1.20.1:  python build_mininglaser_assets.py
"""
import json
import shutil
from pathlib import Path

HERE = Path(__file__).resolve().parent
ORIGINAL = HERE.parent / "src" / "main" / "resources" / "assets" / "hbm"
ASSETS = HERE / "src" / "main" / "resources" / "assets" / "hbm"
DATA = HERE / "src" / "main" / "resources" / "data" / "hbm"


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    (ASSETS / "textures" / "block").mkdir(parents=True, exist_ok=True)
    (ASSETS / "textures" / "gui" / "machine").mkdir(parents=True, exist_ok=True)
    shutil.copyfile(ORIGINAL / "textures" / "blocks" / "machine_mining_laser.png",
                    ASSETS / "textures" / "block" / "machine_mining_laser.png")
    shutil.copyfile(ORIGINAL / "textures" / "gui" / "machine" / "gui_laser_miner.png",
                    ASSETS / "textures" / "gui" / "machine" / "gui_laser_miner.png")

    write_json(ASSETS / "blockstates" / "machine_mining_laser.json", {
        "variants": {"": {"model": "hbm:block/machine_mining_laser"}}
    })
    write_json(ASSETS / "blockstates" / "machine_mining_laser_part.json", {
        "variants": {"": {"model": "minecraft:block/air"}}
    })
    write_json(ASSETS / "models" / "block" / "machine_mining_laser.json", {
        "parent": "minecraft:block/cube_all",
        "textures": {"all": "hbm:block/machine_mining_laser"}
    })
    write_json(ASSETS / "models" / "item" / "machine_mining_laser.json", {
        "parent": "hbm:block/machine_mining_laser",
        "display": {
            "gui": {"rotation": [30, 45, 0], "translation": [0, -3, 0], "scale": [0.625, 0.625, 0.625]},
            "ground": {"scale": [0.25, 0.25, 0.25]},
            "fixed": {"scale": [0.5, 0.5, 0.5]}
        }
    })

    write_json(DATA / "loot_tables" / "blocks" / "machine_mining_laser.json", {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:machine_mining_laser"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]
        }]
    })

    write_json(DATA / "tags" / "blocks" / "mininglaser_mineable.json", {
        "replace": False,
        "values": ["hbm:machine_mining_laser", "hbm:machine_mining_laser_part"]
    })

    print("assets and tags written")


if __name__ == "__main__":
    main()
