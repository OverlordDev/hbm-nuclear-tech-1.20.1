#!/usr/bin/env python3
"""Writes the worldgen data (structure, structure_set, biome tags) of the ported NTM structures.

Usage: python generate_data.py <output port root>   (the folder that holds src/main/resources)

The table mirrors NTMWorldGenerator / StructureConfig of the 1.7.10 mod: spawn weight, the
JigsawPiece height offset, the min/max height clamp and the biome condition.
"""
import json
import os
import sys

# id: (weight, y_offset, min_y, max_y, biome tag, exclude water, max_slope)
LAND = "hbm:ntm/land"
STRUCTURES = {
    "spire": (2, -1, -64, 320, LAND, True, 3),
    "altar": (4, -1, -64, 320, LAND, True, 3),
    "vertibird": (6, -3, -64, 320, "hbm:ntm/sandy", True, -1),
    "crashed_vertibird": (10, -10, -64, 320, "hbm:ntm/sandy", True, -1),
    "beached_patrol": (15, -5, 58, 67, "minecraft:is_beach", False, -1),
    "aircraft_carrier": (3, -6, -64, 42, "minecraft:is_ocean", False, -1),
    "oil_rig": (5, -20, 11, 12, "minecraft:is_ocean", False, -1),
    "lighthouse": (4, -40, 28, 29, "hbm:ntm/ocean_or_beach", False, -1),
    "dish": (20, -10, 53, 65, "forge:is_plains", False, -1),
    "water_pump": (15, -10, -64, 320, "hbm:ntm/plains_or_swamp", False, -1),
    "forest_chem": (30, -9, -64, 320, LAND, True, 8),
    "laboratory": (20, -10, 53, 65, "hbm:ntm/flat", True, 5),
    "forest_post": (30, -10, -64, 320, LAND, True, 8),
    "radio_house": (30, -6, -64, 320, "hbm:ntm/flat", True, 5),
    "factory": (40, -10, -64, 320, LAND, True, 5),
    "crane": (20, -13, -64, 320, LAND, True, 5),
    "broadcasting_tower": (25, -9, -64, 320, "hbm:ntm/flat", True, 5),
    "crashed_plane_1": (25, -5, -64, 320, LAND, True, 8),
    "crashed_plane_2": (25, -8, -64, 320, LAND, True, 8),
    "desert_shack_1": (18, -7, -64, 320, "hbm:ntm/sandy", True, -1),
    "desert_shack_2": (20, -7, -64, 320, "hbm:ntm/sandy", True, -1),
    "desert_shack_3": (22, -5, -64, 320, "hbm:ntm/sandy", True, -1),
    "dead_dish_small": (15, -5, -64, 320, "hbm:ntm/sandy", True, -1),
    "ruins_a": (10, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_b": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_c": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_d": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_e": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_f": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_g": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_h": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_i": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "ruins_j": (12, -1, -64, 320, "hbm:ntm/rainy", True, -1),
    "tower_base": (30, -6, -64, 320, "hbm:ntm/not_sandy", True, 8),
    "falloutshelter_house": (15, -8, -64, 320, "forge:is_plains", False, -1),
    "abandoned_arcticstation": (5, 0, -64, 320, "forge:is_snowy", False, -1),
    "military_base": (1, -5, -64, 320, "forge:is_snowy", False, -1),
    "submarine": (2, -10, -64, 320, "minecraft:is_deep_ocean", False, -1),
}

TAGS = {
    "land": ["#minecraft:is_overworld"],
    "water": ["#minecraft:is_ocean", "#minecraft:is_river"],
    "sandy": ["#forge:is_sandy"],
    "not_sandy": ["#minecraft:is_overworld"],
    "ocean_or_beach": ["#minecraft:is_ocean", "#minecraft:is_beach"],
    "plains_or_swamp": ["#forge:is_plains", "#forge:is_swamp"],
    "flat": ["#forge:is_plains", "#forge:is_sparse", "#minecraft:is_savanna"],
    "rainy": ["#forge:is_plains", "#minecraft:is_forest", "#minecraft:is_taiga", "#minecraft:is_jungle",
              "#forge:is_swamp", "#minecraft:is_hill", "#minecraft:is_mountain"],
}
SALT = 1349861234


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def main():
    root = os.path.join(sys.argv[1], "src/main/resources/data/hbm")
    entries = []
    for sid, (weight, y_off, min_y, max_y, biome, water, slope) in STRUCTURES.items():
        obj = {
            "type": "hbm:ntm_template",
            "biomes": "#" + biome,
            "step": "surface_structures",
            "spawn_overrides": {},
            "terrain_adaptation": "none",
            "template": "hbm:ntm/" + sid,
            "y_offset": y_off,
            "min_y": min_y,
            "max_y": max_y,
            "max_slope": slope,
        }
        if water:
            obj["exclude_biomes"] = "#hbm:ntm/water"
        write(os.path.join(root, "worldgen/structure", sid + ".json"), obj)
        entries.append({"structure": "hbm:" + sid, "weight": weight})
    write(os.path.join(root, "worldgen/structure_set/ntm.json"), {
        "structures": entries,
        "placement": {"type": "minecraft:random_spread", "spacing": 12, "separation": 4, "salt": SALT},
    })
    for name, values in TAGS.items():
        write(os.path.join(root, "tags/worldgen/biome/ntm", name + ".json"), {"replace": False, "values": values})


if __name__ == "__main__":
    main()
