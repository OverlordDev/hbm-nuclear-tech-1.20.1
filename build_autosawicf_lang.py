#!/usr/bin/env python3
"""Builds merge/autosawicf/lang_<code>.json from the original 1.7.10 lang files.

Every value is the original one from `assets/hbm/lang/<locale>.lang`; the en_US value is only used
when a locale does not carry the key. The `$` line separators of the original descriptions become
newlines and `%%` becomes `%`, exactly like the earlier slices.
"""
import json
import pathlib

HERE = pathlib.Path(__file__).resolve().parent
ORIGINAL = HERE / "src" / "main" / "resources" / "assets" / "hbm" / "lang"
OUT = HERE / "merge" / "autosawicf"
LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

# port key -> original key
KEYS = [
    ("block.hbm.machine_autosaw", "tile.machine_autosaw.name"),
    ("block.hbm.machine_autosaw.desc", "tile.machine_autosaw.desc"),
    ("block.hbm.machine_autosaw.suspended", "tile.machine_autosaw.suspended"),
    ("block.hbm.machine_icf_press", "tile.machine_icf_press.name"),
    ("block.hbm.machine_icf_press.desc", "tile.machine_icf_press.desc"),
    ("item.hbm.icf_pellet", "item.icf_pellet.name"),
    ("container.hbm.machineICFPress", "container.machineICFPress"),
    ("death.attack.blender", "death.attack.blender"),
]
FUELS = ["hydrogen", "deuterium", "tritium", "helium3", "helium4", "lithium", "beryllium",
         "boron", "carbon", "oxygen", "sodium", "chlorine", "calcium"]


def load(locale):
    values = {}
    name = {"de_de": "de_DE", "en_us": "en_US", "fr_fr": "fr_FR", "it_it": "it_IT", "ja_jp": "ja_JP",
            "pl_pl": "pl_PL", "pt_br": "pt_BR", "ru_ru": "ru_RU", "uk_ua": "uk_UA", "zh_cn": "zh_CN"}[locale]
    path = ORIGINAL / f"{name}.lang"
    with path.open(encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n")
            if not line or line.lstrip().startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


def convert(key, value):
    value = value.replace("%%", "%")
    # The original uses `$` as a line break inside the .desc tooltip lines only.
    if key.endswith(".desc") or "desc" in key:
        value = value.replace("$", "\n")
    return value


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    originals = {locale: load(locale) for locale in LOCALES}
    english = originals["en_us"]
    fallbacks = {}
    for locale in LOCALES:
        payload = {}
        missing = []
        for port_key, original_key in KEYS + [(f"icffuel.{fuel}", f"icffuel.{fuel}") for fuel in FUELS]:
            raw = originals[locale].get(original_key)
            if raw is None:
                raw = english.get(original_key)
                if raw is None:
                    raise SystemExit(f"{original_key} missing from en_US")
                missing.append(original_key)
            payload[port_key] = convert(original_key, raw)
        fallbacks[locale] = missing
        path = OUT / f"lang_{locale}.json"
        path.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(locale, len(payload), "keys", ("fallback: " + ", ".join(missing)) if missing else "")
    # Keep a copy next to the build, like the earlier slices.
    copy = HERE / "port-1.20.1" / "merge" / "autosawicf"
    copy.mkdir(parents=True, exist_ok=True)
    for locale in LOCALES:
        source = OUT / f"lang_{locale}.json"
        (copy / source.name).write_text(source.read_text(encoding="utf-8"), encoding="utf-8")


if __name__ == "__main__":
    main()
