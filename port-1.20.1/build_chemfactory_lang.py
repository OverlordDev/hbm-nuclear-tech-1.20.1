#!/usr/bin/env python3
"""Builds the chemical factory lang fragments for the merge step.

Reads the original 1.7.10 ``.lang`` files and writes one UTF-8 JSON fragment per locale under
``merge/chemfactory``. Only the chemical factory keys are taken, the original ``$`` line breaks are
stored as newlines, and a key that the original locale does not define falls back to en_US, exactly
as the requirement asks. The port's own lang files are not touched.
"""
import io
import json
import os

CODES = ["en_us", "de_de", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]
KEYS = [
    ("block.hbm.machine_chemical_factory", "tile.machine_chemical_factory.name"),
    ("tile.machine_chemical_factory.name", "tile.machine_chemical_factory.name"),
    ("block.hbm.machine_chemical_factory.desc", "tile.machine_chemical_factory.desc"),
    ("tile.machine_chemical_factory.desc", "tile.machine_chemical_factory.desc"),
    ("container.machineChemicalFactory", "container.machineChemicalFactory"),
    ("container.hbm.machineChemicalFactory", "container.machineChemicalFactory"),
]

HERE = os.path.dirname(os.path.abspath(__file__))
ORIGINAL = os.path.join(HERE, "..", "src", "main", "resources", "assets", "hbm", "lang")
OUTPUT = os.path.join(HERE, "merge", "chemfactory")


def read_locale(name):
    values = {}
    path = os.path.join(ORIGINAL, name + ".lang")
    with io.open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if "=" not in line or line.startswith("#"):
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip().replace("$", "\n")
    return values


def main():
    os.makedirs(OUTPUT, exist_ok=True)
    original = {locale: read_locale(locale) for locale in LOCALES}
    fallback = original["en_US"]
    for code, locale in zip(CODES, LOCALES):
        values = original[locale]
        fragment = {}
        for out_key, source_key in KEYS:
            value = values.get(source_key)
            if value is None or not value.strip():
                value = fallback[source_key]
            fragment[out_key] = value.strip()
        path = os.path.join(OUTPUT, "lang_" + code + ".json")
        with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
        print(path)


if __name__ == "__main__":
    main()
