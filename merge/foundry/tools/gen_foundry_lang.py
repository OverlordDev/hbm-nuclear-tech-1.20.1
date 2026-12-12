import json
import os

ORIGINAL_LANG = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-foundry\src\main\resources\assets\hbm\lang"
OUTPUT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-foundry\merge\foundry"

LOCALES = [
    ("de_DE", "de_de"), ("en_US", "en_us"), ("fr_FR", "fr_fr"), ("it_IT", "it_it"),
    ("ja_JP", "ja_jp"), ("pl_PL", "pl_pl"), ("pt_BR", "pt_br"), ("ru_RU", "ru_ru"),
    ("uk_UA", "uk_ua"), ("zh_CN", "zh_cn"),
]

BLOCK_KEYS = {
    "block.hbm.machine_crucible": "tile.machine_crucible.name",
    "block.hbm.foundry_mold": "tile.foundry_mold.name",
    "block.hbm.foundry_basin": "tile.foundry_basin.name",
    "block.hbm.foundry_channel": "tile.foundry_channel.name",
    "block.hbm.foundry_tank": "tile.foundry_tank.name",
    "block.hbm.foundry_outlet": "tile.foundry_outlet.name",
    "block.hbm.foundry_slagtap": "tile.foundry_slagtap.name",
    "block.hbm.slag": "tile.slag.name",
}

DIRECT_KEYS = {
    "container.hbm.machine_crucible": "container.machineCrucible",
    "item.hbm.mold": "item.mold.name",
    "item.hbm.scraps": "item.scraps.name",
    "item.hbm.ingot_dura_steel": "item.ingot_dura_steel.name",
    "item.hbm.ingot_ferrouranium": "item.ingot_ferrouranium.name",
    "item.hbm.ingot_tcalloy": "item.ingot_tcalloy.name",
    "item.hbm.ingot_bismuth_bronze": "item.ingot_bismuth_bronze.name",
    "foundry.filter": "foundry.filter",
    "foundry.inverted": "foundry.inverted",
    "foundry.invertFilter": "foundry.invertFilter",
    "foundry.noCast": "foundry.noCast",
    "gui.recipe.setRecipe": "gui.recipe.setRecipe",
    "gui.recipe.input": "gui.recipe.input",
    "gui.recipe.output": "gui.recipe.output",
}

SHAPES = ["nugget", "billet", "ingot", "plate", "wireFine", "plateTriple", "wireDense", "shell", "ntmpipe", "block"]

MATERIALS = [
    "stone", "redstone", "obsidian", "carbon", "coal", "iron", "hematite", "malachite", "copper",
    "tungsten", "cobalt", "bismuth", "arsenic", "cadmium", "technetium99", "uranium238", "steel",
    "mingrade", "durasteel", "ferrouranium", "tcalloy", "cdalloy", "bismuthbronze", "arsenicbronze",
    "bscco", "magnetizedtungsten", "cmbsteel", "flux", "slag", "watzmud", "schrabidium",
    "strontium", "calcium",
]

# Values that have no 1.7.10 source key (technical or newly split keys).
EXTRA_EN = {
    "block.hbm.machine_crucible_part": "Crucible Part",
    "foundry.additive": "Additive, not castable!",
}
EXTRA_KEYS = ["block.hbm.machine_crucible_part", "foundry.additive"]


def read_lang(path):
    values = {}
    with open(path, "r", encoding="utf-8-sig") as handle:
        for raw in handle:
            line = raw.rstrip("\r\n")
            if not line or line.lstrip().startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            key = key.strip()
            value = value.strip()
            if key and key not in values:
                values[key] = value
    return values


langs = {}
for original, code in LOCALES:
    langs[original] = read_lang(os.path.join(ORIGINAL_LANG, original + ".lang"))

en = langs["en_US"]
os.makedirs(OUTPUT, exist_ok=True)

for original, code in LOCALES:
    values = langs[original]
    fragment = {}

    for port_key, source_key in BLOCK_KEYS.items():
        value = values.get(source_key) or en.get(source_key)
        if value:
            fragment[port_key] = value

    for port_key, source_key in DIRECT_KEYS.items():
        value = values.get(source_key) or en.get(source_key)
        if value:
            fragment[port_key] = value

    for shape in SHAPES:
        source_key = "shape." + shape
        value = values.get(source_key) or en.get(source_key)
        if value:
            fragment[source_key] = value

    for material in MATERIALS:
        source_key = "hbmmat." + material
        value = values.get(source_key) or en.get(source_key)
        if value:
            fragment[source_key] = value

    for key in EXTRA_KEYS:
        value = values.get("foundry.additive" if key == "foundry.additive" else key)
        if value:
            fragment[key] = value
        else:
            fragment[key] = EXTRA_EN[key]

    path = os.path.join(OUTPUT, "lang_" + code + ".json")
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(fragment, handle, indent=2, ensure_ascii=False)
        handle.write("\n")

print("lang fragments:", ", ".join(code for _, code in LOCALES))
