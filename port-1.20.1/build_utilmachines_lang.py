"""Builds the language fragments of the utility-machine slice from the original .lang files."""
import io
import json
import os

WT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-utilmachines"
ORIGINAL = os.path.join(WT, "src", "main", "resources", "assets", "hbm", "lang")
OUT_ROOT = os.path.join(WT, "merge", "utilmachines")
OUT_PORT = os.path.join(WT, "port-1.20.1", "merge", "utilmachines")

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

# keys of the original file used as the source of each port key
MAPPING = {
    "block.hbm.furnace_combination": ("tile.furnace_combination.name", False),
    "block.hbm.furnace_combination.desc": ("tile.furnace_combination.desc", True),
    "block.hbm.machine_fracking_tower": ("tile.machine_fracking_tower.name", False),
    "block.hbm.chimney_brick": ("tile.chimney_brick.name", False),
    "block.hbm.chimney_brick.desc": ("tile.chimney_brick.desc", True),
    "block.hbm.chimney_industrial": ("tile.chimney_industrial.name", False),
    "block.hbm.chimney_industrial.desc": ("tile.chimney_industrial.desc", True),
    "container.hbm.furnaceCombination": ("container.furnaceCombination", False),
    "container.hbm.frackingTower": ("container.frackingTower", False),
    "hbmfluid.coalcreosote": ("hbmfluid.coalcreosote", False),
    "hbmfluid.woodoil": ("hbmfluid.woodoil", False),
    "hbmfluid.mercury": ("hbmfluid.mercury", False),
    "hbmfluid.lye": ("hbmfluid.lye", False),
    "hbmfluid.sodium": ("hbmfluid.sodium", False),
    "hbmfluid.ethanol": ("hbmfluid.ethanol", False),
}


def read_lang(path):
    with io.open(path, "r", encoding="utf-8") as handle:
        result = {}
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            result[key.strip()] = value
        return result


def main():
    tables = {locale: read_lang(os.path.join(ORIGINAL, locale.split("_")[0] + "_" + locale.split("_")[1].upper() + ".lang"))
              for locale in LOCALES}
    fallback = tables["en_us"]
    os.makedirs(OUT_ROOT, exist_ok=True)
    os.makedirs(OUT_PORT, exist_ok=True)

    for locale in LOCALES:
        table = tables[locale]
        fragment = {}
        for port_key, (original_key, multiline) in MAPPING.items():
            value = table.get(original_key)
            if value is None:
                value = fallback[original_key]
            if multiline:
                value = value.replace("$", "\n")
            value = value.replace("%%", "%")
            fragment[port_key] = value
        payload = json.dumps(fragment, indent=2, ensure_ascii=False) + "\n"
        for out in (OUT_ROOT, OUT_PORT):
            with io.open(os.path.join(out, "lang_" + locale + ".json"), "w", encoding="utf-8", newline="\n") as handle:
                handle.write(payload)
        print(locale, len(fragment), "keys")


main()
