"""Build the iron furnace lang fragments from the original 1.7.10 .lang files.

The original stores the description on one line with '$' as the line separator; the
1.20.1 json uses '\n'.  Missing translations fall back to English exactly like the port
does for the other machines (the original fr_FR.lang has no entry for this block at all,
ja_JP has no description, it_IT and pl_PL carry the English strings).
"""

import json
import os

WORKTREE = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-furnace"
LANG_SRC = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(WORKTREE, "merge", "iron_furnace")

LOCALES = {
    "de_de": "de_DE.lang",
    "en_us": "en_US.lang",
    "fr_fr": "fr_FR.lang",
    "it_it": "it_IT.lang",
    "ja_jp": "ja_JP.lang",
    "pl_pl": "pl_PL.lang",
    "pt_br": "pt_BR.lang",
    "ru_ru": "ru_RU.lang",
    "uk_ua": "uk_UA.lang",
    "zh_cn": "zh_CN.lang",
}


def read_lang(path):
    values = {}
    with open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def main():
    os.makedirs(OUT, exist_ok=True)
    english = read_lang(os.path.join(LANG_SRC, "en_US.lang"))
    name_en = english["tile.furnace_iron.name"]
    desc_en = english["tile.furnace_iron.desc"].replace("$", "\n")
    container_en = english["container.furnaceIron"]

    for code, filename in LOCALES.items():
        source = read_lang(os.path.join(LANG_SRC, filename))
        name = source.get("tile.furnace_iron.name", name_en)
        desc = source.get("tile.furnace_iron.desc", desc_en).replace("$", "\n")
        container = source.get("container.furnaceIron", container_en)
        data = {
            "tile.furnace_iron.name": name,
            "tile.furnace_iron.desc": desc,
            "container.furnaceIron": container,
            # 1.20.1 keys used by the ported block item and menu title.
            "block.hbm.furnace_iron": name,
            "container.hbm.furnace_iron": container,
        }
        path = os.path.join(OUT, "lang_%s.json" % code)
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(data, handle, indent=2, ensure_ascii=False)
            handle.write("\n")
        print(code, json.dumps(data, ensure_ascii=False))


if __name__ == "__main__":
    main()
