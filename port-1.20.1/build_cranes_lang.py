"""Builds merge/cranes/lang_<code>.json for all ten locales from the original 1.7.10 .lang files.

Run from port-1.20.1:  python build_cranes_lang.py
"""

import io
import json
import os

ROOT = os.path.dirname(os.path.abspath(__file__))
SOURCE = os.path.join(os.path.dirname(ROOT), "src", "main", "resources", "assets", "hbm", "lang")
TARGETS = [os.path.join(os.path.dirname(ROOT), "merge", "cranes"), os.path.join(ROOT, "merge", "cranes")]

LOCALES = {
    "de_de": "de_DE.lang", "en_us": "en_US.lang", "fr_fr": "fr_FR.lang", "it_it": "it_IT.lang",
    "ja_jp": "ja_JP.lang", "pl_pl": "pl_PL.lang", "pt_br": "pt_BR.lang", "ru_ru": "ru_RU.lang",
    "uk_ua": "uk_UA.lang", "zh_cn": "zh_CN.lang",
}

BLOCKS = ["crane_extractor", "crane_inserter", "crane_grabber", "crane_router",
          "crane_boxer", "crane_unboxer", "crane_splitter", "crane_partitioner"]
CONTAINERS = {
    "craneExtractor": "craneExtractor", "craneInserter": "craneInserter", "craneGrabber": "craneGrabber",
    "craneRouter": "craneRouter", "craneBoxer": "craneBoxer", "craneUnboxer": "craneUnboxer",
}
UPGRADES = ["upgrade_stack_1", "upgrade_stack_2", "upgrade_stack_3",
            "upgrade_ejector_1", "upgrade_ejector_2", "upgrade_ejector_3"]


def read_lang(path):
    values = {}
    with io.open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def clean(text):
    return text.replace("$", "\n").replace("%%", "%")


def main():
    for target in TARGETS:
        os.makedirs(target, exist_ok=True)

    english = read_lang(os.path.join(SOURCE, "en_US.lang"))
    report = []
    for code, filename in LOCALES.items():
        values = read_lang(os.path.join(SOURCE, filename))
        output = {}
        missing = []

        def put(key, lang_key, transform=False):
            value = values.get(lang_key)
            if value is None:
                value = english.get(lang_key)
                missing.append(lang_key)
            if value is None:
                raise SystemExit("no value for " + lang_key)
            output[key] = clean(value) if transform else value

        for block in BLOCKS:
            put("block.hbm." + block, "tile." + block + ".name")
            put("block.hbm." + block + ".desc", "tile." + block + ".desc", transform=True)
        for container in CONTAINERS:
            put("container.hbm." + container, "container." + container)
        for upgrade in UPGRADES:
            put("item.hbm." + upgrade, "item." + upgrade + ".name")

        for target in TARGETS:
            with io.open(os.path.join(target, "lang_" + code + ".json"), "w", encoding="utf-8") as handle:
                json.dump(output, handle, indent=2, ensure_ascii=False)
                handle.write("\n")
        report.append("%s: %d keys, %d en_US fallbacks%s" % (
            code, len(output), len(missing), (" (" + ", ".join(missing) + ")") if missing else ""))

    for target in TARGETS:
        with io.open(os.path.join(target, "lang_fallback_report.txt"), "w", encoding="utf-8") as handle:
            handle.write("\n".join(report) + "\n")
    print("\n".join(report))


if __name__ == "__main__":
    main()
