import io
import json
import os

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-rockets"
SRC = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(ROOT, "merge", "rockets")

LOCALES = {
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

GUNS = [
    "gun_panzerschreck",
    "gun_stinger",
    "gun_quadro",
    "gun_fliegerfaust",
    "gun_missile_launcher",
    "gun_missile_launcher_laser",
]
ROCKETS = [
    "rocket_he",
    "rocket_heat",
    "rocket_demo",
    "rocket_inc",
    "rocket_phosphorus",
    "rocket_micro",
]


def load(name):
    values = {}
    with io.open(os.path.join(SRC, name), encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


fallback = load(LOCALES["en_us"])
os.makedirs(OUT, exist_ok=True)

for code, name in LOCALES.items():
    local = load(name)
    entries = {}
    for gun in GUNS:
        original = "item.gun_" + gun[len("gun_"):] + ".name"
        value = local.get(original, fallback.get(original))
        if value is None:
            raise SystemExit("missing " + original)
        entries["item.hbm." + gun] = value
        entries[original] = value
    for rocket in ROCKETS:
        original = "item.ammo_standard." + rocket + ".name"
        value = local.get(original, fallback.get(original))
        if value is None:
            raise SystemExit("missing " + original)
        entries["item.hbm.ammo_" + rocket] = value
        entries[original] = value
    path = os.path.join(OUT, "lang_" + code + ".json")
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(json.dumps(entries, ensure_ascii=False, indent=2))
        handle.write("\n")
    print(path, len(entries))
