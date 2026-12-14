"""Builds the deuterium-slice language fragments from the 1.7.10 .lang files.

Values are copied verbatim from assets/hbm/lang/<locale>.lang. When a locale does not define a
key, the en_US value is used, exactly as specified. Run from port-1.20.1:

    python build_deuterium_lang.py
"""

from pathlib import Path
import json

ROOT = Path(__file__).resolve().parent
ORIGINAL = ROOT.parent / "src" / "main" / "resources" / "assets" / "hbm" / "lang"
OUT = ROOT / "merge" / "deuterium"
ROOT_OUT = ROOT.parent / "merge" / "deuterium"

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
ORIGINAL_FILES = {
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

# modern key -> original 1.7.10 key
KEYS = [
    ("block.hbm.machine_deuterium_extractor", "tile.machine_deuterium_extractor.name"),
    ("block.hbm.machine_deuterium_tower", "tile.machine_deuterium_tower.name"),
    ("block.hbm.machine_puf6_tank", "tile.machine_puf6_tank.name"),
    ("block.hbm.machine_bigasstank", "tile.machine_bigasstank.name"),
    ("container.hbm.bigass_tank", "container.bigAssTank"),
]


def read_lang(path):
    values = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


original = {code: read_lang(ORIGINAL / name) for code, name in ORIGINAL_FILES.items()}
english = original["en_us"]

fallbacks = []
for code in LOCALES:
    fragment = {}
    for modern, legacy in KEYS:
        if legacy in original[code]:
            fragment[modern] = original[code][legacy]
        else:
            fragment[modern] = english[legacy]
            if code != "en_us":
                fallbacks.append((code, legacy))
    for directory in (OUT, ROOT_OUT):
        directory.mkdir(parents=True, exist_ok=True)
        path = directory / f"lang_{code}.json"
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(fragment, f, indent=2, ensure_ascii=False)
            f.write("\n")

report = OUT / "lang_fallback_report.txt"
with open(report, "w", encoding="utf-8", newline="\n") as f:
    f.write("en_US fallbacks used because the locale does not define the original key:\n")
    for code, legacy in fallbacks:
        f.write(f"{code}: {legacy}\n")
print(f"wrote {len(LOCALES)} locale fragments, {len(fallbacks)} en_US fallbacks")
