"""Builds the ten language fragments of the ore slopper + radiolysis slice.

Values are copied verbatim from the original 1.7.10 `assets/hbm/lang/<locale>.lang` files; a key
missing in a locale falls back to the en_US value. Output goes to `merge/slopperradiolysis/`.
"""
import json
import os

ROOT = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(ROOT, "..", "src", "main", "resources", "assets", "hbm", "lang")
OUT = os.path.join(ROOT, "merge", "slopperradiolysis")

LOCALES = [
    ("de_de", "de_DE.lang"),
    ("en_us", "en_US.lang"),
    ("fr_fr", "fr_FR.lang"),
    ("it_it", "it_IT.lang"),
    ("ja_jp", "ja_JP.lang"),
    ("pl_pl", "pl_PL.lang"),
    ("pt_br", "pt_BR.lang"),
    ("ru_ru", "ru_RU.lang"),
    ("uk_ua", "uk_UA.lang"),
    ("zh_cn", "zh_CN.lang"),
]

# original key -> key used by the port
KEYS = [
    ("tile.machine_ore_slopper.name", "block.hbm.machine_ore_slopper"),
    ("tile.machine_radiolysis.name", "block.hbm.machine_radiolysis"),
    ("container.machineOreSlopper", "container.machineOreSlopper"),
    ("container.radiolysis", "container.radiolysis"),
    ("item.bedrock_ore_base.name", "item.bedrock_ore_base.name"),
    ("item.bedrock_ore.grade.base.name", "item.bedrock_ore.grade.base.name"),
    ("item.bedrock_ore.type.light.name", "item.bedrock_ore.type.light.name"),
    ("item.bedrock_ore.type.heavy.name", "item.bedrock_ore.type.heavy.name"),
    ("item.bedrock_ore.type.rare.name", "item.bedrock_ore.type.rare.name"),
    ("item.bedrock_ore.type.actinide.name", "item.bedrock_ore.type.actinide.name"),
    ("item.bedrock_ore.type.nonmetal.name", "item.bedrock_ore.type.nonmetal.name"),
    ("item.bedrock_ore.type.crystal.name", "item.bedrock_ore.type.crystal.name"),
    ("desc.gui.radiolysis.desc", "desc.gui.radiolysis.desc"),
    ("desc.gui.rtg.heat", "desc.gui.rtg.heat"),
    ("desc.gui.rtg.pellets", "desc.gui.rtg.pellets"),
    ("desc.gui.rtg.pelletPower", "desc.gui.rtg.pelletPower"),
    ("desc.item.rtgHeat", "desc.item.rtgHeat"),
    ("desc.item.rtgDecay", "desc.item.rtgDecay"),
]

PELLETS = [
    "pellet_rtg_radium",
    "pellet_rtg_weak",
    "pellet_rtg",
    "pellet_rtg_strontium",
    "pellet_rtg_cobalt",
    "pellet_rtg_actinium",
    "pellet_rtg_americium",
    "pellet_rtg_polonium",
    "pellet_rtg_gold",
    "pellet_rtg_lead",
]
for pellet in PELLETS:
    KEYS.append(("item." + pellet + ".name", "item." + pellet + ".name"))
    KEYS.append(("item." + pellet + ".desc", "item." + pellet + ".desc"))

for material in ("bismuth", "mercury", "neptunium", "lead", "zirconium", "nickel"):
    key = "item.pellet_rtg_depleted." + material + ".name"
    KEYS.append((key, key))


def read_lang(path):
    values = {}
    with open(path, encoding="utf-8-sig") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.lstrip().startswith("#"):
                continue
            if "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def main():
    os.makedirs(OUT, exist_ok=True)
    english = read_lang(os.path.join(SRC, "en_US.lang"))
    for code, filename in LOCALES:
        values = read_lang(os.path.join(SRC, filename))
        fragment = {}
        for original, ported in KEYS:
            if original in values:
                fragment[ported] = values[original]
            elif original in english:
                fragment[ported] = english[original]
        path = os.path.join(OUT, "lang_" + code + ".json")
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
        print(code, len(fragment))


if __name__ == "__main__":
    main()
