"""Generate the PWR fuel item models, recipes and lang fragments.

Every table below is a direct copy of the 1.7.10 source:
  - ItemPWRFuel.EnumPWRFuel, the fifteen subtypes and their item order
  - RodRecipes lines 134-149, the fifteen PWR fuel recipes (twelve expressible)
  - ModItems.pwr_fuel / pwr_fuel_hot / pwr_fuel_depleted texture names
  - the legacy lang keys item.pwr_fuel[.hot|_depleted].<id>.name

Run from the repository root: python merge/pwrfuels/gen_pwr_assets.py
"""
import json
import os
import shutil

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
PORT = os.path.join(ROOT, "port-1.20.1")
ASSETS = os.path.join(PORT, "src", "main", "resources", "assets", "hbm")
MODELS = os.path.join(ASSETS, "models", "item")
TEXTURES = os.path.join(ASSETS, "textures", "item")
ORIGINAL_TEXTURES = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "textures", "items")
RECIPES = os.path.join(PORT, "src", "main", "resources", "data", "hbm", "recipes")
ORIGINAL_LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.dirname(os.path.abspath(__file__))

IDS = ["meu", "heu233", "heu235", "men", "hen237", "mox", "mep", "hep239", "hep241", "mea",
       "hea242", "hes326", "hes327", "bfb_am_mix", "bfb_pu241"]

# RodRecipes entries whose billets and plate_polymer exist in this port.
SIMPLE = {
    "meu": "billet_uranium_fuel",
    "heu233": "billet_u233",
    "heu235": "billet_u235",
    "hen237": "billet_neptunium",
    "mox": "billet_mox_fuel",
    "mep": "billet_pu_mix",
    "hep239": "billet_pu239",
    "hep241": "billet_pu241",
    "mea": "billet_am_mix",
    "hea242": "billet_am242",
}
BFB = {
    "bfb_am_mix": ("billet_am_mix", "nugget_plutonium_fuel"),
    "bfb_pu241": ("billet_pu241", "nugget_uranium_fuel"),
}
LOCALES = [("en_us", "en_US"), ("de_de", "de_DE"), ("fr_fr", "fr_FR"), ("it_it", "it_IT"),
           ("ja_jp", "ja_JP"), ("pl_pl", "pl_PL"), ("pt_br", "pt_BR"), ("ru_ru", "ru_RU"),
           ("uk_ua", "uk_UA"), ("zh_cn", "zh_CN")]


def write_json(path, value):
    with open(path, "w", encoding="utf-8") as file:
        json.dump(value, file, ensure_ascii=False, indent=2)
        file.write("\n")


def read_lang(path):
    with open(path, encoding="utf-8") as file:
        text = file.read()
    data = {}
    for line in text.splitlines():
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        data[key.strip()] = value
    return data


def main():
    os.makedirs(MODELS, exist_ok=True)
    os.makedirs(TEXTURES, exist_ok=True)
    os.makedirs(RECIPES, exist_ok=True)

    for fuel in IDS:
        shutil.copyfile(os.path.join(ORIGINAL_TEXTURES, f"pwr_fuel.{fuel}.png"),
                        os.path.join(TEXTURES, f"pwr_fuel.{fuel}.png"))
    for shared in ("pwr_fuel_hot", "pwr_fuel_depleted"):
        shutil.copyfile(os.path.join(ORIGINAL_TEXTURES, f"{shared}.png"),
                        os.path.join(TEXTURES, f"{shared}.png"))

    def model(name, texture):
        write_json(os.path.join(MODELS, f"{name}.json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"hbm:item/{texture}"}
        })

    for fuel in IDS:
        model(f"pwr_fuel_{fuel}", f"pwr_fuel.{fuel}")
        model(f"pwr_fuel_hot_{fuel}", "pwr_fuel_hot")
        model(f"pwr_fuel_depleted_{fuel}", "pwr_fuel_depleted")

    for fuel, billet in SIMPLE.items():
        write_json(os.path.join(RECIPES, f"pwr_fuel_{fuel}_from_billets.json"), {
            "type": "minecraft:crafting_shaped",
            "pattern": ["F", "I", "F"],
            "key": {
                "F": {"item": f"hbm:{billet}"},
                "I": {"item": "hbm:plate_polymer"}
            },
            "result": {"item": f"hbm:pwr_fuel_{fuel}", "count": 1}
        })
    for fuel, (billet, nugget) in BFB.items():
        write_json(os.path.join(RECIPES, f"pwr_fuel_{fuel}_from_billets.json"), {
            "type": "minecraft:crafting_shaped",
            "pattern": ["NFN", "NIN", "NBN"],
            "key": {
                "N": {"item": f"hbm:{nugget}"},
                "F": {"item": f"hbm:{billet}"},
                "I": {"item": "hbm:plate_polymer"},
                "B": {"item": "hbm:billet_bismuth"}
            },
            "result": {"item": f"hbm:pwr_fuel_{fuel}", "count": 1}
        })

    original = {code: read_lang(os.path.join(ORIGINAL_LANG, f"{legacy}.lang"))
                for code, legacy in LOCALES}
    en = original["en_us"]
    for code, legacy in LOCALES:
        fragment = {}
        for fuel in IDS:
            for prefix in ("pwr_fuel", "pwr_fuel_hot", "pwr_fuel_depleted"):
                legacy_key = f"item.{prefix}.{fuel}.name"
                fragment[f"item.hbm.{prefix}_{fuel}"] = original[code].get(legacy_key, en[legacy_key])
        write_json(os.path.join(OUT, f"lang_{code}.json"), fragment)

    print(f"wrote {len(IDS) * 3} models, {len(SIMPLE) + len(BFB)} recipes, "
          f"{len(LOCALES)} lang fragments")


if __name__ == "__main__":
    main()
