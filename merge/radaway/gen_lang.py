"""Generate the radaway lang fragments from the 1.7.10 lang files.

Run from anywhere: python merge/radaway/gen_lang.py
Reads src/main/resources/assets/hbm/lang/<Locale>.lang (UTF-8) and writes
merge/radaway/lang_<code>.json for the ten port locales. Missing locale values
fall back to en_US, matching the task rule. Python 3, UTF-8.
"""
import json
import os
import sys

BASE = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC_LANG = os.path.join(BASE, "src", "main", "resources", "assets", "hbm", "lang")
OUT_LANG = os.path.join(BASE, "merge", "radaway")

LOCALES = [
    ("en_us", "en_US"),
    ("de_de", "de_DE"),
    ("fr_fr", "fr_FR"),
    ("it_it", "it_IT"),
    ("ja_jp", "ja_JP"),
    ("pl_pl", "pl_PL"),
    ("pt_br", "pt_BR"),
    ("ru_ru", "ru_RU"),
    ("uk_ua", "uk_UA"),
    ("zh_cn", "zh_CN"),
]

# Registry names of every ported item. The lang key is item.hbm.<name>.
ITEMS = ["radaway", "radaway_strong", "radaway_flush", "radx", "pill_iodine"]


def read_lang(path):
    values = {}
    with open(path, "r", encoding="utf-8-sig") as handle:
        for raw in handle:
            line = raw.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def main():
    english = read_lang(os.path.join(SRC_LANG, "en_US.lang"))
    os.makedirs(OUT_LANG, exist_ok=True)
    for code, legacy in LOCALES:
        values = read_lang(os.path.join(SRC_LANG, legacy + ".lang"))
        fragment = {}
        for item in ITEMS:
            key = "item." + item + ".name"
            # Original 1.7.10 lang key; fall back to en_US only when the locale has no value.
            fragment["item.hbm." + item] = values.get(key, english[key])
        out = os.path.join(OUT_LANG, "lang_" + code + ".json")
        with open(out, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
        print(out)


if __name__ == "__main__":
    sys.exit(main())
