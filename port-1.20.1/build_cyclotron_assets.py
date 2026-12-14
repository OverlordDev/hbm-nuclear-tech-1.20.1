"""Builds the cyclotron/PUREX slice assets: blockstates, models, copied textures and sound.

The recipe JSON files are written separately by build_cyclotron_recipes.py; the language fragments
by build_cyclotron_lang.py. Run from port-1.20.1:

    python build_cyclotron_assets.py
"""
import json
import os
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, ".."))
SOURCE_ASSETS = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm")
ASSETS = os.path.join(HERE, "src", "main", "resources", "assets", "hbm")

BLOCKSTATES = {
    "machine_cyclotron": {
        "variants": {
            "facing=north": {"model": "hbm:block/machine_cyclotron"},
            "facing=east": {"model": "hbm:block/machine_cyclotron", "y": 90},
            "facing=south": {"model": "hbm:block/machine_cyclotron", "y": 180},
            "facing=west": {"model": "hbm:block/machine_cyclotron", "y": 270},
        }
    },
    "machine_purex": {
        "variants": {
            "facing=north": {"model": "hbm:block/machine_purex"},
            "facing=east": {"model": "hbm:block/machine_purex", "y": 90},
            "facing=south": {"model": "hbm:block/machine_purex", "y": 180},
            "facing=west": {"model": "hbm:block/machine_purex", "y": 270},
        }
    },
    "machine_cyclotron_part": {"variants": {"": {"model": "minecraft:block/air"}}},
    "machine_purex_part": {"variants": {"": {"model": "minecraft:block/air"}}},
}

BLOCK_MODELS = {
    "machine_cyclotron": {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/cyclotron"}},
    "machine_purex": {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/block_steel"}},
}

ITEM_MODELS = {
    "machine_cyclotron": "hbm:block/machine_cyclotron",
    "machine_purex": "hbm:block/machine_purex",
}

COPIES = [
    ("textures/blocks/cyclotron.png", "textures/block/cyclotron.png"),
    ("textures/gui/machine/gui_cyclotron.png", "textures/gui/machine/gui_cyclotron.png"),
    ("textures/gui/processing/gui_purex.png", "textures/gui/processing/gui_purex.png"),
    ("sounds/tool/upgradePlug.ogg", "sounds/tool/upgradePlug.ogg"),
]


def write_json(path, value):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(value, handle, indent=2)
        handle.write("\n")


def main():
    for name, value in BLOCKSTATES.items():
        write_json(os.path.join(ASSETS, "blockstates", name + ".json"), value)
    for name, value in BLOCK_MODELS.items():
        write_json(os.path.join(ASSETS, "models", "block", name + ".json"), value)
    for name, parent in ITEM_MODELS.items():
        write_json(os.path.join(ASSETS, "models", "item", name + ".json"), {
            "parent": parent,
            "display": {
                "gui": {"rotation": [30, 45, 0], "translation": [0, -3, 0], "scale": [0.625, 0.625, 0.625]},
                "ground": {"scale": [0.25, 0.25, 0.25]},
                "fixed": {"scale": [0.5, 0.5, 0.5]},
            },
        })
    for source, target in COPIES:
        source_path = os.path.join(SOURCE_ASSETS, source.replace("/", os.sep))
        target_path = os.path.join(ASSETS, target.replace("/", os.sep))
        os.makedirs(os.path.dirname(target_path), exist_ok=True)
        shutil.copyfile(source_path, target_path)
        print("copied", target)


if __name__ == "__main__":
    main()
