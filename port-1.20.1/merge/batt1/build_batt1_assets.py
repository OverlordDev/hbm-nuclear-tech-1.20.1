#!/usr/bin/env python3
"""Generate batt1 assets: copied textures, item models, lang fragments and recipes.

Run from anywhere: python port-1.20.1/merge/batt1/build_batt1_assets.py
Originals are read from <wt>/src/main/resources/assets/hbm (1.7.10 tree in this worktree).
"""
import json
import pathlib
import shutil

HERE = pathlib.Path(__file__).resolve().parent          # port-1.20.1/merge/batt1
PORT = HERE.parents[1]                                   # port-1.20.1
ROOT = PORT.parent                                       # wt-batt1
ORIG_ASSETS = ROOT / "src/main/resources/assets/hbm"
RES = PORT / "src/main/resources"

# (port item id, original enum lower name, original texture basename)
VARIANTS = [
    ("battery_pack", "battery_redstone", "battery_redstone"),
    ("battery_pack_battery_lead", "battery_lead", "battery_lead"),
    ("battery_pack_battery_lithium", "battery_lithium", "battery_lithium"),
    ("battery_pack_battery_sodium", "battery_sodium", "battery_sodium"),
    ("battery_pack_battery_schrabidium", "battery_schrabidium", "battery_schrabidium"),
    ("battery_pack_battery_quantum", "battery_quantum", "battery_quantum"),
    ("battery_pack_capacitor_copper", "capacitor_copper", "capacitor_copper"),
    ("battery_pack_capacitor_gold", "capacitor_gold", "capacitor_gold"),
    ("battery_pack_capacitor_niobium", "capacitor_niobium", "capacitor_niobium"),
    ("battery_pack_capacitor_tantalum", "capacitor_tantalum", "capacitor_tantalum"),
    ("battery_pack_capacitor_bismuth", "capacitor_bismuth", "capacitor_bismuth"),
    ("battery_pack_capacitor_spark", "capacitor_spark", "capacitor_spark"),
]
LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print("wrote", path.relative_to(PORT))


def copy_textures_and_models():
    for item_id, _enum, tex in VARIANTS:
        src = ORIG_ASSETS / f"textures/models/machines/{tex}.png"
        dst = RES / f"assets/hbm/textures/item/{tex}.png"
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(src, dst)  # byte-identical
        assert dst.read_bytes() == src.read_bytes(), tex
        dump(RES / f"assets/hbm/models/item/{item_id}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"hbm:item/{tex}"},
        })


def parse_lang(code):
    path = ORIG_ASSETS / f"lang/{code}.lang"
    out = {}
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if "=" in line and not line.startswith("#"):
            key, value = line.split("=", 1)
            out[key.strip()] = value.strip()
    return out


def lang_fragments():
    en = parse_lang("en_us")
    for code in LOCALES:
        src = parse_lang(code)
        frag = {}
        for item_id, enum_name, _tex in VARIANTS:
            orig_key = f"item.battery_pack.{enum_name}.name"
            value = src.get(orig_key) or en[orig_key]  # en_US fallback (fr_fr/it_it/pl_pl have none)
            frag[f"item.hbm.{item_id}"] = value
        dump(HERE / f"lang_{code}.json", frag)


def item_ing(item_id):
    return {"item": f"hbm:{item_id}"}


def tag_ing(tag):
    return {"tag": tag}


def recipes():
    r = RES / "data/hbm/recipes"
    # CraftingManager: redstone pack "IRI"/"PRP"/"IRI" (iron plate / redstone block / polymer plate)
    dump(r / "battery_pack.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": ["IRI", "PRP", "IRI"],
        "key": {
            "I": tag_ing("forge:plates/iron"),
            "R": {"item": "minecraft:redstone_block"},
            "P": item_ing("plate_polymer"),
        },
        "result": {"item": "hbm:battery_pack"},
    })
    # CraftingManager: copper capacitor, steel plate + copper block (CU.block()) + polymer plate
    dump(r / "battery_pack_capacitor_copper.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": ["IRI", "PRP", "IRI"],
        "key": {
            "I": tag_ing("forge:plates/steel"),
            "R": item_ing("block_copper"),
            "P": item_ing("plate_polymer"),
        },
        "result": {"item": "hbm:battery_pack_capacitor_copper"},
    })

    c = r / "chemical_plant"
    dump(c / "chem_batterylead.json", {
        "type": "hbm:chemical_plant", "name": "chem.batterylead", "duration": 100, "power": 100,
        "item_inputs": [
            {"ingredient": tag_ing("forge:plates/steel"), "count": 4},
            {"ingredient": tag_ing("forge:ingots/lead"), "count": 4},
        ],
        "fluid_inputs": [{"fluid": "SULFURIC_ACID", "amount": 8000}],
        "item_outputs": [{"item": "hbm:battery_pack_battery_lead", "count": 1}],
    })
    dump(c / "chem_batterylithium.json", {
        "type": "hbm:chemical_plant", "name": "chem.batterylithium", "duration": 100, "power": 1000,
        "item_inputs": [
            {"ingredient": item_ing("powder_lithium"), "count": 12},
            {"ingredient": tag_ing("forge:dusts/cobalt"), "count": 8},
            {"ingredient": tag_ing("hbm:any_plastic_ingot"), "count": 4},
        ],
        "fluid_inputs": [{"fluid": "OXYGEN", "amount": 2000}],
        "item_outputs": [{"item": "hbm:battery_pack_battery_lithium", "count": 1}],
    })
    dump(c / "chem_batterysodium.json", {
        "type": "hbm:chemical_plant", "name": "chem.batterysodium", "duration": 100, "power": 10000,
        "item_inputs": [
            {"ingredient": item_ing("powder_sodium"), "count": 24},
            {"ingredient": item_ing("powder_iron"), "count": 24},
            {"ingredient": tag_ing("hbm:any_hardplastic_ingot"), "count": 12},
        ],
        "item_outputs": [{"item": "hbm:battery_pack_battery_sodium", "count": 1}],
    })

    a = r / "assembly"
    hardplastic = [item_ing("ingot_pc"), item_ing("ingot_pvc")]
    dump(a / "battery_pack_capacitor_gold.json", {
        "type": "hbm:assembly",
        "inputs": [
            {"ingredient": tag_ing("forge:plates/steel"), "count": 8},
            {"ingredient": tag_ing("forge:wires/dense/gold"), "count": 16},
        ],
        "output": {"item": "hbm:battery_pack_capacitor_gold"},
        "duration": 100, "power": 100,
    })
    dump(a / "battery_pack_capacitor_tantalum.json", {
        "type": "hbm:assembly",
        "inputs": [
            {"ingredient": hardplastic, "count": 16},
            {"ingredient": tag_ing("forge:ingots/tantalum"), "count": 24},
        ],
        "output": {"item": "hbm:battery_pack_capacitor_tantalum"},
        "duration": 100, "power": 10000,
    })
    dump(a / "battery_pack_capacitor_bismuth.json", {
        "type": "hbm:assembly",
        "inputs": [
            {"ingredient": hardplastic, "count": 24},
            {"ingredient": tag_ing("forge:ingots/bismuth"), "count": 24},
            {"ingredient": item_ing("circuit_chip_quantum"), "count": 1},
        ],
        "output": {"item": "hbm:battery_pack_capacitor_bismuth"},
        "duration": 100, "power": 25000,
    })
    # ass.teleporter: unblocked solely by BATTERY_LITHIUM (all other ingredients already ported)
    dump(a / "machine_teleporter.json", {
        "type": "hbm:assembly",
        "inputs": [
            {"ingredient": tag_ing("forge:plates/titanium"), "count": 12},
            {"ingredient": item_ing("plate_dura_steel"), "count": 12},
            {"ingredient": tag_ing("forge:wires/fine/gold"), "count": 32},
            {"ingredient": item_ing("entanglement_kit"), "count": 1},
            {"ingredient": item_ing("battery_pack_battery_lithium"), "count": 1},
        ],
        "output": {"item": "hbm:machine_teleporter"},
        "duration": 100, "power": 100,
    })


if __name__ == "__main__":
    copy_textures_and_models()
    lang_fragments()
    recipes()
