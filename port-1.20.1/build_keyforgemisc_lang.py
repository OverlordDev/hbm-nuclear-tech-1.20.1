"""Build the keyforge/microwave/RTG language fragments from the 1.7.10 lang files.

Every value is the original one for the locale. The 1.7.10 section-sign colour bytes (0x01 + code)
become the 1.20.1 section sign and the original '$' line breaks become '\\n'. A key that the locale
does not define falls back to the en_US value, and the fallback is reported on stdout.
"""
import json
import os
import re

ROOT = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(ROOT, "..", "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(ROOT, "merge", "keyforgemisc")
LOCALES = ["en_us", "de_de", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
ORIGINAL_NAMES = {"en_us": "en_US", "de_de": "de_DE", "fr_fr": "fr_FR", "it_it": "it_IT",
                  "ja_jp": "ja_JP", "pl_pl": "pl_PL", "pt_br": "pt_BR", "ru_ru": "ru_RU",
                  "uk_ua": "uk_UA", "zh_cn": "zh_CN"}

# (1.7.10 key, 1.20.1 key)
KEYS = [
    ("tile.machine_keyforge.name", "tile.machine_keyforge.name"),
    ("tile.machine_microwave.name", "tile.machine_microwave.name"),
    ("tile.machine_rtg_grey.name", "tile.machine_rtg_grey.name"),
    ("container.keyForge", "container.keyForge"),
    ("container.microwave", "container.microwave"),
    ("container.rtg", "container.rtg"),
    ("desc.gui.keyforge.key", "desc.gui.keyforge.key"),
    ("desc.gui.keyforge.random", "desc.gui.keyforge.random"),
    ("desc.gui.rtg.heat", "desc.gui.rtg.heat"),
    ("desc.gui.rtg.pellets", "desc.gui.rtg.pellets"),
    ("desc.gui.rtg.pelletPower", "desc.gui.rtg.pelletPower"),
    ("item.key.name", "item.hbm.key"),
    ("item.key_fake.name", "item.hbm.key_fake"),
]


def read_lang(path):
    values = {}
    with open(path, "r", encoding="utf-8-sig") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.lstrip().startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def normalize(value):
    value = re.sub("\u0001([0-9a-fk-or])", lambda match: "\u00a7" + match.group(1), value)
    return value.replace("$", "\n")


def main():
    os.makedirs(OUT, exist_ok=True)
    tables = {code: read_lang(os.path.join(SRC, ORIGINAL_NAMES[code] + ".lang")) for code in LOCALES}
    fallbacks = {code: [] for code in LOCALES}

    for code in LOCALES:
        fragment = {}
        for source_key, target_key in KEYS:
            value = tables[code].get(source_key)
            if value is None:
                value = tables["en_us"].get(source_key)
                fallbacks[code].append(target_key)
            if value is None:
                raise SystemExit("en_US is missing " + source_key)
            fragment[target_key] = normalize(value)
        path = os.path.join(OUT, "lang_" + code + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
        print(code + ": " + str(len(fragment)) + " keys, " + str(len(fallbacks[code])) + " en_US fallbacks")
        for key in fallbacks[code]:
            print("    fallback " + key)


if __name__ == "__main__":
    main()
