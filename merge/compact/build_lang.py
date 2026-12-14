"""Writes merge/compact/lang_<code>.json from the original 1.7.10 lang files (UTF-8)."""
import io
import json
import os

root = r"C:/Users/negrozoido/AppData/Local/Temp/opencode/wt-compact"
lang_dir = os.path.join(root, "src", "main", "resources", "assets", "hbm", "lang")
out_dir = os.path.join(root, "merge", "compact")
locales = ["de_DE", "en_US", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]

keys = {"tile.compact_launcher.name": "block.hbm.compact_launcher",
        "container.compactLauncher": "container.compactLauncher"}


def read_lang(locale):
    values = {}
    with io.open(os.path.join(lang_dir, locale + ".lang"), encoding="utf-8") as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


english = read_lang("en_US")
for locale in locales:
    values = read_lang(locale)
    payload = {}
    for original_key, port_key in keys.items():
        # en_US fallback only when the locale has no value of its own.
        payload[port_key] = values.get(original_key, english[original_key])
    text = json.dumps(payload, indent=2, ensure_ascii=False) + "\n"
    with io.open(os.path.join(out_dir, "lang_%s.json" % locale.lower()), "w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)
    print(locale, payload)
