import io, json, os

ROOT = os.path.dirname(os.path.abspath(__file__))
ORIGINAL = os.path.join(ROOT, "..", "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(ROOT, "merge", "nukebombs")

LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]


def read_lang(path):
    values = {}
    with io.open(path, encoding="utf-8") as fh:
        for line in fh:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


# original key -> ported 1.20.1 key, in report order
KEYS = []
for bomb in ("gadget", "boy", "man", "mike"):
    KEYS.append(("tile.nuke_%s.name" % bomb, "block.hbm.nuke_%s" % bomb))
for bomb in ("Gadget", "Boy", "Man", "Mike"):
    KEYS.append(("container.nuke%s" % bomb, "container.hbm.nuke_%s" % bomb.lower()))
for bomb in ("Gadget", "Boy", "Man", "Mike"):
    KEYS.append(("desc.gui.nuke%s.desc" % bomb, "gui.hbm.nuke_%s.desc" % bomb.lower()))
ITEMS = ["early_explosive_lenses", "explosive_lenses", "gadget_wireing", "gadget_core",
         "boy_shielding", "boy_target", "boy_bullet", "boy_propellant", "boy_igniter",
         "man_igniter", "man_core", "mike_core", "mike_deut", "mike_cooling_unit"]
for item in ITEMS:
    KEYS.append(("item.%s.name" % item, "item.hbm.%s" % item))
for item in ("early_explosive_lenses", "explosive_lenses"):
    KEYS.append(("item.%s.desc" % item, "item.hbm.%s.desc" % item))

english = read_lang(os.path.join(ORIGINAL, "en_US.lang"))
os.makedirs(OUT, exist_ok=True)

for locale in LOCALES:
    source = read_lang(os.path.join(ORIGINAL, locale + ".lang"))
    fragment = {}
    fallbacks = []
    for original_key, ported_key in KEYS:
        if original_key in source:
            fragment[ported_key] = source[original_key]
        else:
            fragment[ported_key] = english[original_key]
            fallbacks.append(ported_key)
    path = os.path.join(OUT, "lang_%s.json" % locale.lower())
    with io.open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(fragment, fh, indent=2, ensure_ascii=False)
        fh.write("\n")
    print(locale, "keys", len(fragment), "en_US fallbacks", len(fallbacks))
