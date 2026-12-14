"""Builds the language fragments of the electric press / exposure chamber slice.

Reads the original 1.7.10 .lang files and writes one fragment per locale into merge/epresschamber.
en_US is the fallback for keys a locale does not translate, exactly like the merge step wants it.
"""
import io
import json
import os

WT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-epresschamber"
ORIGINAL = os.path.join(WT, "src", "main", "resources", "assets", "hbm", "lang")
OUT_ROOT = os.path.join(WT, "merge", "epresschamber")
OUT_PORT = os.path.join(WT, "port-1.20.1", "merge", "epresschamber")

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

# port key -> original key
MAPPING = {
    "block.hbm.machine_epress": "tile.machine_epress.name",
    "block.hbm.machine_exposure_chamber": "tile.machine_exposure_chamber.name",
    "container.hbm.epress": "container.epress",
    "container.hbm.exposureChamber": "container.exposureChamber",
}


def read_lang(path):
    result = {}
    with io.open(path, "r", encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            result[key.strip()] = value
    return result


def main():
    os.makedirs(OUT_PORT, exist_ok=True)
    os.makedirs(OUT_ROOT, exist_ok=True)
    fallback = read_lang(os.path.join(ORIGINAL, "en_US.lang"))
    for locale in LOCALES:
        source = os.path.join(ORIGINAL, locale.upper() + ".lang")
        table = read_lang(source) if os.path.exists(source) else {}
        fragment = {}
        for port_key, original_key in MAPPING.items():
            value = table.get(original_key) or fallback.get(original_key) or port_key
            fragment[port_key] = value
        for root in (OUT_PORT, OUT_ROOT):
            target = os.path.join(root, "lang_" + locale + ".json")
            with io.open(target, "w", encoding="utf-8", newline="\n") as handle:
                json.dump(fragment, handle, ensure_ascii=False, indent=2, sort_keys=True)
                handle.write("\n")
        print(locale, fragment)


if __name__ == "__main__":
    main()
