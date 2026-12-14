"""Builds the converter lang fragments from the original 1.7.10 lang files (UTF-8, no BOM)."""
import io
import json
import os

WT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-converters"
PORT = os.path.join(WT, "port-1.20.1")
SRC_LANG = os.path.join(WT, "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(PORT, "merge", "converters")

LOCALES = {
    "de_DE": "de_de",
    "en_US": "en_us",
    "fr_FR": "fr_fr",
    "it_IT": "it_it",
    "ja_JP": "ja_jp",
    "pl_PL": "pl_pl",
    "pt_BR": "pt_br",
    "ru_RU": "ru_ru",
    "uk_UA": "uk_ua",
    "zh_CN": "zh_cn",
}

# original key -> 1.20.1 key
KEYS = [
    ("tile.machine_converter_he_rf.name", "block.hbm.machine_converter_he_rf"),
    ("tile.machine_converter_rf_he.name", "block.hbm.machine_converter_rf_he"),
    ("tile.machine_drain.name", "block.hbm.machine_drain"),
    ("tile.machine_funnel.name", "block.hbm.machine_funnel"),
    ("tile.machine_funnel.desc", "block.hbm.machine_funnel.desc"),
    ("container.machineFunnel", "container.hbm.machineFunnel"),
]


def read_lang(code):
    values = {}
    path = os.path.join(SRC_LANG, code + ".lang")
    with io.open(path, "r", encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.lstrip().startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def main():
    english = read_lang("en_US")
    os.makedirs(OUT, exist_ok=True)
    for source, target in LOCALES.items():
        values = read_lang(source)
        fragment = {}
        fallbacks = []
        for original, ported in KEYS:
            value = values.get(original)
            if value is None:
                value = english[original]
                fallbacks.append(original)
            fragment[ported] = value.replace("$", "\n")
        path = os.path.join(OUT, "lang_" + target + ".json")
        with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, indent=2, ensure_ascii=False)
            handle.write("\n")
        print(target, "fallbacks:", ",".join(fallbacks) if fallbacks else "-")


if __name__ == "__main__":
    main()
