import io
import json
import os

root = "wt-welder" if os.path.isdir("wt-welder") else "."
original_lang = os.path.join(root, "src", "main", "resources", "assets", "hbm", "lang")
out_dir = os.path.join(root, "merge", "welder")
os.makedirs(out_dir, exist_ok=True)

locales = {
    "de_de": "de_DE.lang",
    "en_us": "en_US.lang",
    "fr_fr": "fr_FR.lang",
    "it_it": "it_IT.lang",
    "ja_jp": "ja_JP.lang",
    "pl_pl": "pl_PL.lang",
    "pt_br": "pt_BR.lang",
    "ru_ru": "ru_RU.lang",
    "uk_ua": "uk_UA.lang",
    "zh_cn": "zh_CN.lang",
}

materials = [
    ("iron", "hbmmat.iron", "Iron"),
    ("steel", "hbmmat.steel", "Steel"),
    ("copper", "hbmmat.copper", "Copper"),
    ("titanium", "hbmmat.titanium", "Titanium"),
    ("aluminium", "hbmmat.aluminum", "Aluminium"),
    ("tungsten", "hbmmat.tungsten", "Tungsten"),
]


def read_lang(path):
    values = {}
    with io.open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


def english_values():
    values = read_lang(os.path.join(original_lang, "en_US.lang"))
    block = values.get("tile.machine_arc_welder.name", "Arc Welder")
    items = {}
    for item_id, material_key, english_material in materials:
        template = values.get("item.plate_welded.name", "Welded %s Plate")
        items[item_id] = template % values.get(material_key, english_material)
    return block, values.get("container.machineArcWelder", "Arc Welder"), items


fallback_block, fallback_container, fallback_items = english_values()

for code, filename in locales.items():
    values = read_lang(os.path.join(original_lang, filename))
    block = values.get("tile.machine_arc_welder.name", fallback_block)
    container = values.get("container.machineArcWelder", fallback_container)
    fragment = {
        "block.hbm.machine_arc_welder": block,
        "tile.machine_arc_welder.name": block,
        "container.machineArcWelder": container,
        "container.hbm.machineArcWelder": container,
    }
    template = values.get("item.plate_welded.name")
    for item_id, material_key, _english_material in materials:
        if template is None or material_key not in values:
            fragment[f"item.hbm.plate_welded_{item_id}"] = fallback_items[item_id]
        else:
            fragment[f"item.hbm.plate_welded_{item_id}"] = template % values[material_key]
    with io.open(os.path.join(out_dir, f"lang_{code}.json"), "w", encoding="utf-8", newline="\n") as handle:
        json.dump(fragment, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    print(code, fragment["block.hbm.machine_arc_welder"], fragment["item.hbm.plate_welded_iron"])
