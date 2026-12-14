"""Build the satellite-effect language fragments (1.7.10 -> 1.20.1).

Reads the original en_US/de_DE/fr_FR/it_IT/ja_JP/pl_PL/pt_BR/ru_RU/uk_UA/zh_CN .lang files and
writes merge/satellitefx/lang_<code>.json with only the keys the ported satellite effects use.
A key that a locale does not define falls back to the original en_US value; the fallbacks are
listed in lang_fallback_report.txt. UTF-8 in, UTF-8 out (no BOM).
"""

import io
import json
import os

ROOT = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(ROOT, "..", "src", "main", "resources", "assets", "hbm", "lang")
OUT_DIRS = [os.path.join(ROOT, "..", "merge", "satellitefx"), os.path.join(ROOT, "merge", "satellitefx")]

LOCALES = {
    "en_US": "en_us",
    "de_DE": "de_de",
    "fr_FR": "fr_fr",
    "it_IT": "it_it",
    "ja_JP": "ja_jp",
    "pl_PL": "pl_pl",
    "pt_BR": "pt_br",
    "ru_RU": "ru_ru",
    "uk_UA": "uk_ua",
    "zh_CN": "zh_cn",
}

KEYS = [
    "satellite.assemblers",
    "satellite.cooldown",
    "satellite.data",
    "satellite.minerprogress",
    "satellite.missilesLoaded",
    "satellite.pending",
    "satellite.progress",
    "satellite.queue",
    "satellite.ready",
    "satellite.sensors",
    "satellite.spent",
]


def read_lang(path):
    values = {}
    with io.open(path, encoding="utf-8-sig") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


def main():
    english = read_lang(os.path.join(SRC, "en_US.lang"))
    report = []
    for source, code in LOCALES.items():
        values = read_lang(os.path.join(SRC, source + ".lang"))
        fragment = {}
        for key in KEYS:
            if key in values:
                fragment[key] = values[key]
            elif key in english:
                fragment[key] = english[key]
                report.append("%s: %s -> en_US" % (source, key))
            else:
                raise SystemExit("missing key %s in en_US" % key)
        for out_dir in OUT_DIRS:
            os.makedirs(out_dir, exist_ok=True)
            target = os.path.join(out_dir, "lang_%s.json" % code)
            with io.open(target, "w", encoding="utf-8", newline="\n") as handle:
                handle.write(json.dumps(fragment, ensure_ascii=False, indent=2))
                handle.write("\n")
        print("lang_%s.json: %d keys" % (code, len(fragment)))
    for out_dir in OUT_DIRS:
        with io.open(os.path.join(out_dir, "lang_fallback_report.txt"), "w",
                     encoding="utf-8", newline="\n") as handle:
            handle.write("\n".join(report) + ("\n" if report else ""))
    print("fallbacks: %d" % len(report))


if __name__ == "__main__":
    main()
