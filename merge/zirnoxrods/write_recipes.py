# -*- coding: utf-8 -*-
"""Writes the eight ported ZIRNOX rod filling recipes."""
import json
import os

OUT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-zirnoxrods\port-1.20.1\src\main\resources\data\hbm\recipes"

CASES = [
    ("rod_zirnox_natural_uranium_fuel", "billet_uranium"),
    ("rod_zirnox_uranium_fuel", "billet_uranium_fuel"),
    ("rod_zirnox_th232", "billet_th232"),
    ("rod_zirnox_thorium_fuel", "billet_thorium_fuel"),
    ("rod_zirnox_mox_fuel", "billet_mox_fuel"),
    ("rod_zirnox_plutonium_fuel", "billet_plutonium_fuel"),
    ("rod_zirnox_u233_fuel", "billet_u233"),
    ("rod_zirnox_u235_fuel", "billet_u235"),
]

for rod, billet in CASES:
    recipe = {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [
            {"item": "hbm:rod_zirnox_empty"},
            {"item": "hbm:" + billet},
            {"item": "hbm:" + billet},
        ],
        "result": {"item": "hbm:" + rod},
    }
    path = os.path.join(OUT, rod + "_from_billets.json")
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(recipe, handle, indent=2)
        handle.write("\n")
    print(path)
