"""Build merge/meds/lang_<code>.json fragments from the 1.7.10 .lang files.

Keys are the 15 newly registered medicine items, the pill_herbal description, the three new
effects (estradiol, taint, potionsickness) and the taint/euthanized death messages. Values come
from the original per-locale files with en_US fallback per missing key; the original "$" line
breaks in desc values become "\\n" like the other slices. The med_ipecac/med_ptsd and
syringe_empty/syringe_metal_empty names already live in the port lang files, so they are not
repeated here.
"""
import json
from pathlib import Path

PORT_DIR = Path(__file__).resolve().parents[2]
ORIG_LANG = PORT_DIR.parent / "src" / "main" / "resources" / "assets" / "hbm" / "lang"
OUT_DIR = Path(__file__).resolve().parent

LOCALES = {
    "de_de": "de_DE.lang", "en_us": "en_US.lang", "fr_fr": "fr_FR.lang", "it_it": "it_IT.lang",
    "ja_jp": "ja_JP.lang", "pl_pl": "pl_PL.lang", "pt_br": "pt_BR.lang", "ru_ru": "ru_RU.lang",
    "uk_ua": "uk_UA.lang", "zh_cn": "zh_CN.lang",
}

ITEMS = [
    "pill_herbal", "pill_red", "med_bag",
    "syringe_antidote", "syringe_poison", "syringe_awesome",
    "syringe_metal_stimpak", "syringe_metal_medx", "syringe_metal_psycho", "syringe_metal_super",
    "syringe_taint", "iv_empty", "iv_blood", "iv_xp_empty", "iv_xp",
]

# fragment key -> original key
KEYS = {}
for item in ITEMS:
    KEYS[f"item.hbm.{item}"] = f"item.{item}.name"
KEYS["item.hbm.pill_herbal.desc"] = "item.pill_herbal.desc"
KEYS["effect.hbm.estradiol"] = "potion.hbm_estradiol"
KEYS["effect.hbm.taint"] = "potion.hbm_taint"
KEYS["effect.hbm.potionsickness"] = "potion.hbm_potionsickness"
KEYS["death.attack.taint"] = "death.attack.taint"
KEYS["death.attack.euthanized"] = "death.attack.euthanized"
KEYS["death.attack.euthanizedSelf"] = "death.attack.euthanizedSelf"
KEYS["death.attack.euthanizedSelf2"] = "death.attack.euthanizedSelf2"


def read_lang(path):
    entries = {}
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        line = line.strip()
        if "=" in line and not line.startswith("#"):
            key, value = line.split("=", 1)
            entries[key.strip()] = value.strip()
    return entries


def main():
    english = read_lang(ORIG_LANG / LOCALES["en_us"])
    for code, filename in LOCALES.items():
        local = read_lang(ORIG_LANG / filename)
        fragment = {}
        for fragment_key, original_key in KEYS.items():
            value = local.get(original_key, english.get(original_key, ""))
            if fragment_key.endswith(".desc"):
                value = "\n".join(part.strip() for part in value.split("$"))
            fragment[fragment_key] = value
        out = OUT_DIR / f"lang_{code}.json"
        out.write_text(json.dumps(fragment, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        missing = [k for k, o in KEYS.items() if o not in local]
        print(code, len(fragment), "keys;", len(missing), "en fallback:", ", ".join(missing) or "none")


if __name__ == "__main__":
    main()
