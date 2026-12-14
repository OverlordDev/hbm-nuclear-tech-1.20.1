import json
import os

root = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-glyphid2"
orig = os.path.join(root, "src", "main", "resources", "assets", "hbm", "lang")
out = os.path.join(root, "merge", "glyphid2")
os.makedirs(out, exist_ok=True)

locales = {
    "en_us": "en_US",
    "de_de": "de_DE",
    "fr_fr": "fr_FR",
    "it_it": "it_IT",
    "ja_jp": "ja_JP",
    "pl_pl": "pl_PL",
    "pt_br": "pt_BR",
    "ru_ru": "ru_RU",
    "uk_ua": "uk_UA",
    "zh_cn": "zh_CN",
}

entity_ids = ["entity_glyphid_nuclear", "entity_glyphid_blaster", "entity_glyphid_brenda"]
base_ids = ["glyphid_base", "glyphid_base_infested", "glyphid_base_rad"]
spawner_ids = ["glyphid_spawner", "glyphid_spawner_infested", "glyphid_spawner_rad"]


def read_lang(path):
    values = {}
    with open(path, "r", encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n").rstrip("\r")
            if not line or line.lstrip().startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


source = {code: read_lang(os.path.join(orig, name + ".lang")) for code, name in locales.items()}
english = source["en_us"]

spawn_egg_names = {
    "glyphid_nuclear_spawn_egg": english["entity.hbm.entity_glyphid_nuclear.name"] + " Spawn Egg",
    "glyphid_blaster_spawn_egg": english["entity.hbm.entity_glyphid_blaster.name"] + " Spawn Egg",
    "glyphid_brenda_spawn_egg": english["entity.hbm.entity_glyphid_brenda.name"] + " Spawn Egg",
}

fallbacks = []
for code in locales:
    values = source[code]
    fragment = {}

    for entity in entity_ids:
        key = "entity.hbm." + entity
        original = "entity.hbm." + entity + ".name"
        if original in values:
            fragment[key] = values[original]
        else:
            fragment[key] = english[original]
            fallbacks.append(code + " " + key)

    for block in base_ids + spawner_ids:
        key = "block.hbm." + block
        original = ("tile.glyphid_base.name" if block in base_ids else "tile.glyphid_spawner.name")
        if original in values:
            fragment[key] = values[original]
        else:
            fragment[key] = english[original]
            fallbacks.append(code + " " + key)

    for item, name in spawn_egg_names.items():
        fragment["item.hbm." + item] = name

    with open(os.path.join(out, "lang_" + code + ".json"), "w", encoding="utf-8", newline="\n") as handle:
        json.dump(dict(sorted(fragment.items())), handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    keys_per_locale = len(fragment)

report = os.path.join(out, "lang_fallback_report.txt")
with open(report, "w", encoding="utf-8", newline="\n") as handle:
    handle.write("Keys: %d per locale; fallbacks: %d\n" % (keys_per_locale, len(fallbacks)))
    for line in fallbacks:
        handle.write(line + "\n")

print("locales:", len(locales), "keys per locale:", keys_per_locale, "fallbacks:", len(fallbacks))
print("\n".join(fallbacks))
