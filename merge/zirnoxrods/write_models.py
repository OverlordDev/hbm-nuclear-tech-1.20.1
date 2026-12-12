# -*- coding: utf-8 -*-
"""Writes the 22 ZIRNOX rod item models, using the original texture names."""
import json
import os

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-zirnoxrods\port-1.20.1\src\main\resources\assets\hbm\models\item"

TEXTURES = {
    "rod_zirnox_empty": "rod_zirnox_empty",
    "rod_zirnox_tritium": "rod_zirnox_tritium",
    "rod_zirnox_natural_uranium_fuel": "rod_zirnox_natural_uranium_fuel",
    "rod_zirnox_uranium_fuel": "rod_zirnox_uranium_fuel",
    "rod_zirnox_th232": "rod_zirnox_th232",
    "rod_zirnox_thorium_fuel": "rod_zirnox_thorium_fuel",
    "rod_zirnox_mox_fuel": "rod_zirnox_mox_fuel",
    "rod_zirnox_plutonium_fuel": "rod_zirnox_plutonium_fuel",
    "rod_zirnox_u233_fuel": "rod_zirnox_u233_fuel",
    "rod_zirnox_u235_fuel": "rod_zirnox_u235_fuel",
    "rod_zirnox_les_fuel": "rod_zirnox_les_fuel",
    "rod_zirnox_lithium": "rod_zirnox_lithium",
    "rod_zirnox_zfb_mox": "rod_zirnox_zfb_mox",
    "rod_zirnox_natural_uranium_fuel_depleted": "rod_zirnox_uranium_fuel_depleted",
    "rod_zirnox_uranium_fuel_depleted": "rod_zirnox_uranium_fuel_depleted",
    "rod_zirnox_thorium_fuel_depleted": "rod_zirnox_thorium_fuel_depleted",
    "rod_zirnox_mox_fuel_depleted": "rod_zirnox_mox_fuel_depleted",
    "rod_zirnox_plutonium_fuel_depleted": "rod_zirnox_plutonium_fuel_depleted",
    "rod_zirnox_u233_fuel_depleted": "rod_zirnox_u233_fuel_depleted",
    "rod_zirnox_u235_fuel_depleted": "rod_zirnox_u235_fuel_depleted",
    "rod_zirnox_les_fuel_depleted": "rod_zirnox_les_fuel_depleted",
    "rod_zirnox_zfb_mox_depleted": "rod_zirnox_zfb_mox_depleted",
}

for item, texture in TEXTURES.items():
    model = {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "hbm:item/" + texture},
    }
    path = os.path.join(ROOT, item + ".json")
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(model, handle, indent=2)
        handle.write("\n")
print("wrote", len(TEXTURES), "models")
