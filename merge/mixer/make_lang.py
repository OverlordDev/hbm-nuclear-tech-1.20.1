import json
import os

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-mixer"
SRC = os.path.join(ROOT, "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(ROOT, "merge", "mixer")
os.makedirs(OUT, exist_ok=True)

LOCALES = ["en_US", "de_DE", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]
ORIGINAL_KEYS = ["tile.machine_mixer.name", "container.machineMixer", "hbmfluid.fracksol"]


def read_lang(code):
    values = {}
    path = os.path.join(SRC, code + ".lang")
    with open(path, "r", encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


en = read_lang("en_US")
for code in LOCALES:
    values = read_lang(code)
    lang = {}
    title = values.get("tile.machine_mixer.name", en["tile.machine_mixer.name"])
    container = values.get("container.machineMixer", en["container.machineMixer"])
    fluid = values.get("hbmfluid.fracksol", en["hbmfluid.fracksol"])
    lang["block.hbm.machine_mixer"] = title
    lang["tile.machine_mixer.name"] = title
    lang["container.machineMixer"] = container
    lang["container.hbm.machineMixer"] = container
    lang["hbmfluid.fracksol"] = fluid
    out_path = os.path.join(OUT, "lang_" + code.lower() + ".json")
    with open(out_path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(lang, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    print(code, json.dumps(lang, ensure_ascii=False))
