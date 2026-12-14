"""Builds the deuterium-slice assets from the original 1.7.10 tree.

Run from port-1.20.1:  python build_deuterium_assets.py
"""

from pathlib import Path
import json
import shutil

ROOT = Path(__file__).resolve().parent
ORIGINAL = ROOT.parent / "src" / "main" / "resources" / "assets" / "hbm"
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "hbm"
DATA = ROOT / "src" / "main" / "resources" / "data" / "hbm"


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def copy_texture(source, target):
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(ORIGINAL / source, target)


def copy_obj(source, target, mtl_name, offset):
    lines = []
    for line in (ORIGINAL / source).read_text(encoding="utf-8").splitlines():
        if offset and line.startswith("v "):
            parts = line.split()
            x, y, z = (float(v) for v in parts[1:4])
            rest = " ".join(parts[4:])
            line = f"v {x + 0.5:.6f} {y:.6f} {z + 0.5:.6f}" + (f" {rest}" if rest else "")
        lines.append(line)
    target.parent.mkdir(parents=True, exist_ok=True)
    header = [f"mtllib {mtl_name}.mtl", f"usemtl {mtl_name}"]
    target.write_text("\n".join(header + lines) + "\n", encoding="utf-8")


def write_mtl(path, material, texture_path):
    path.write_text(
        f"newmtl {material}\nKd 1.0 1.0 1.0\nmap_Kd {texture_path}\n",
        encoding="utf-8", newline="\n")


# Textures.
copy_texture("textures/blocks/deuterium_extractor_side.png", ASSETS / "textures/block/deuterium_extractor_side.png")
copy_texture("textures/blocks/deuterium_extractor_top_water.png", ASSETS / "textures/block/deuterium_extractor_top_water.png")
copy_texture("textures/blocks/machine_puf6_tank.png", ASSETS / "textures/block/machine_puf6_tank.png")
copy_texture("textures/models/machines/machine_deuterium_tower.png", ASSETS / "textures/models/machines/machine_deuterium_tower.png")
copy_texture("textures/models/machines/bigasstank.png", ASSETS / "textures/models/machines/bigasstank.png")
copy_texture("textures/models/PUF6Tank.png", ASSETS / "textures/models/PUF6Tank.png")

# OBJ models and their material libraries.
copy_obj("models/machines/machine_deuterium_tower.obj", ASSETS / "models/machines/machine_deuterium_tower.obj",
         "deuterium_tower", False)
write_mtl(ASSETS / "models/machines/deuterium_tower.mtl", "Material",
          "hbm:models/machines/machine_deuterium_tower")

copy_obj("models/machines/bigasstank.obj", ASSETS / "models/machines/bigasstank.obj", "bigasstank", True)
write_mtl(ASSETS / "models/machines/bigasstank.mtl", "bigasstank", "hbm:models/machines/bigasstank")

copy_obj("models/tank.obj", ASSETS / "models/PUF6Tank.obj", "puf6_tank", True)
write_mtl(ASSETS / "models/PUF6Tank.mtl", "puf6_tank", "hbm:models/PUF6Tank")

# Block states.
write_json(ASSETS / "blockstates/machine_deuterium_extractor.json",
           {"variants": {"": {"model": "hbm:block/machine_deuterium_extractor"}}})
write_json(ASSETS / "blockstates/machine_deuterium_tower.json", {"variants": {
    "facing=north": {"model": "hbm:block/machine_deuterium_tower", "y": 180},
    "facing=east": {"model": "hbm:block/machine_deuterium_tower", "y": 270},
    "facing=south": {"model": "hbm:block/machine_deuterium_tower", "y": 0},
    "facing=west": {"model": "hbm:block/machine_deuterium_tower", "y": 90},
}})
write_json(ASSETS / "blockstates/machine_deuterium_tower_part.json",
           {"variants": {"": {"model": "minecraft:block/air"}}})
write_json(ASSETS / "blockstates/machine_puf6_tank.json", {"variants": {
    "facing=north": {"model": "hbm:block/machine_puf6_tank", "y": 0},
    "facing=east": {"model": "hbm:block/machine_puf6_tank", "y": 270},
    "facing=south": {"model": "hbm:block/machine_puf6_tank", "y": 180},
    "facing=west": {"model": "hbm:block/machine_puf6_tank", "y": 90},
}})
write_json(ASSETS / "blockstates/machine_bigasstank.json", {"variants": {
    "facing=north": {"model": "hbm:block/machine_bigasstank", "y": 270},
    "facing=east": {"model": "hbm:block/machine_bigasstank", "y": 180},
    "facing=south": {"model": "hbm:block/machine_bigasstank", "y": 90},
    "facing=west": {"model": "hbm:block/machine_bigasstank", "y": 0},
}})
write_json(ASSETS / "blockstates/machine_bigasstank_part.json",
           {"variants": {"": {"model": "minecraft:block/air"}}})

# Block models.
write_json(ASSETS / "models/block/machine_deuterium_extractor.json", {
    "parent": "minecraft:block/cube_bottom_top",
    "textures": {
        "side": "hbm:block/deuterium_extractor_side",
        "top": "hbm:block/deuterium_extractor_top_water",
        "bottom": "hbm:block/deuterium_extractor_top_water"
    }
})
write_json(ASSETS / "models/block/machine_deuterium_tower.json", {
    "loader": "forge:obj",
    "model": "hbm:models/machines/machine_deuterium_tower.obj",
    "flip_v": True,
    "automatic_culling": False,
    "emissive_ambient": False,
    "textures": {"particle": "hbm:block/concrete"},
    "mtl_override": "hbm:models/machines/deuterium_tower.mtl"
})
write_json(ASSETS / "models/block/machine_puf6_tank.json", {
    "loader": "forge:obj",
    "model": "hbm:models/PUF6Tank.obj",
    "flip_v": True,
    "automatic_culling": False,
    "emissive_ambient": False,
    "textures": {"particle": "hbm:block/machine_puf6_tank"},
    "mtl_override": "hbm:models/PUF6Tank.mtl"
})
write_json(ASSETS / "models/block/machine_bigasstank.json", {
    "loader": "forge:obj",
    "model": "hbm:models/machines/bigasstank.obj",
    "flip_v": True,
    "automatic_culling": False,
    "emissive_ambient": False,
    "textures": {"particle": "hbm:block/block_steel"},
    "mtl_override": "hbm:models/machines/bigasstank.mtl"
})

# Item models.
def item_model(name, scale):
    return {
        "parent": f"hbm:block/{name}",
        "display": {
            "gui": {"rotation": [20, 45, 0], "translation": [0, -8, 0],
                    "scale": [scale, scale, scale]},
            "ground": {"scale": [scale, scale, scale]},
            "fixed": {"scale": [scale, scale, scale]}
        }
    }

write_json(ASSETS / "models/item/machine_deuterium_extractor.json",
           {"parent": "hbm:block/machine_deuterium_extractor"})
write_json(ASSETS / "models/item/machine_deuterium_tower.json",
           item_model("machine_deuterium_tower", 0.08))
write_json(ASSETS / "models/item/machine_puf6_tank.json",
           item_model("machine_puf6_tank", 0.3))
write_json(ASSETS / "models/item/machine_bigasstank.json",
           item_model("machine_bigasstank", 0.06))

# Loot tables: the three craftable/obtainable machines drop themselves; the PUF6 tank
# deliberately has no loot table because 1.7.10 MachinePuF6Tank#getItemDropped returns null.
def loot(name):
    write_json(DATA / f"loot_tables/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": f"hbm:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]
        }]
    })

for name in ("machine_deuterium_extractor", "machine_deuterium_tower", "machine_bigasstank"):
    loot(name)

# Slice-local pickaxe list.
write_json(DATA / "tags/blocks/deuterium_mineable.json", {
    "replace": False,
    "values": [
        "hbm:machine_deuterium_extractor",
        "hbm:machine_deuterium_tower",
        "hbm:machine_deuterium_tower_part",
        "hbm:machine_puf6_tank",
        "hbm:machine_bigasstank",
        "hbm:machine_bigasstank_part"
    ]
})

print("deuterium assets written")
