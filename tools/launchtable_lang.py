import json
import os

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-launchtable"
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(ROOT, "merge", "launchtable")
LOCALES = ["en_us", "de_de", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
# (original key, port key)
KEYS = [
    ("tile.launch_table.name", "block.hbm.launch_table"),
    ("container.launchTable", "container.launchTable"),
]


def read_lang(code):
    path = os.path.join(LANG, code.upper() + ".lang")
    if not os.path.isfile(path):
        path = os.path.join(LANG, code + ".lang")
    values = {}
    if not os.path.isfile(path):
        return values
    with open(path, "r", encoding="utf-8", errors="strict") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.lstrip().startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


en = read_lang("en_us")
os.makedirs(OUT, exist_ok=True)
for code in LOCALES:
    values = read_lang(code)
    fragment = {}
    fallback = 0
    for original, key in KEYS:
        value = values.get(original, "")
        if not value:
            value = en.get(original, "")
            fallback += 1
        fragment[key] = value
    path = os.path.join(OUT, "lang_" + code + ".json")
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(fragment, handle, indent=2, ensure_ascii=False)
        handle.write("\n")
    print(code, "fallback", fallback, json.dumps(fragment, ensure_ascii=False))
