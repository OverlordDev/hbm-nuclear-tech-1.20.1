"""Builds merge/explosives/lang_<code>.json for the ten locales from the original 1.7.10 .lang
files. Values are the original translations; a missing key falls back to en_US only."""
import json
import os

PORT = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.dirname(PORT)
ORIGINAL = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm", "lang")
OUT_PORT = os.path.join(PORT, "merge", "explosives")
OUT_WORKTREE = os.path.join(WORKTREE, "merge", "explosives")

LOCALES = [("de_de", "de_DE"), ("en_us", "en_US"), ("fr_fr", "fr_FR"), ("it_it", "it_IT"),
           ("ja_jp", "ja_JP"), ("pl_pl", "pl_PL"), ("pt_br", "pt_BR"), ("ru_ru", "ru_RU"),
           ("uk_ua", "uk_UA"), ("zh_cn", "zh_CN")]

BLOCKS = ["tnt_ntm", "dynamite", "c4", "semtex", "block_c4", "block_semtex",
          "charge_dynamite", "charge_miner", "charge_c4", "charge_semtex",
          "mine_ap", "mine_he", "mine_shrap", "mine_fat", "mine_naval"]
ITEMS = ["detonator", "detonator_multi"]
BOMBS = ["bomb.detonated", "bomb.triggered", "bomb.launched", "bomb.missingComponent",
         "bomb.incompatible", "bomb.nobomb"]
ENTITY = ("entity.hbm.entity_ntm_tnt_primed", "Primed Explosive")


def read_lang(code):
    values = {}
    path = os.path.join(ORIGINAL, code + ".lang")
    with open(path, "r", encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def build(code, fallback):
    lang = read_lang(code)
    out = {}
    for name in BLOCKS:
        key = "tile.%s.name" % name
        value = lang.get(key) or fallback.get(key)
        if value:
            out["block.hbm." + name] = value
    for name in ITEMS:
        key = "item.%s.name" % name
        value = lang.get(key) or fallback.get(key)
        if value:
            out["item.hbm." + name] = value
    for key in BOMBS:
        value = lang.get(key) or fallback.get(key)
        if value:
            out[key] = value
    out[ENTITY[0]] = fallback.get(ENTITY[0], ENTITY[1])
    return out


fallback = read_lang("en_US")
os.makedirs(OUT_PORT, exist_ok=True)
os.makedirs(OUT_WORKTREE, exist_ok=True)
for code, original_code in LOCALES:
    lang = build(original_code, fallback)
    for directory in (OUT_PORT, OUT_WORKTREE):
        path = os.path.join(directory, "lang_%s.json" % code)
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            json.dump(lang, handle, indent=2, ensure_ascii=False)
            handle.write("\n")
    missing = [key for key in list(lang) if not lang[key]]
    print(code, len(lang), "keys", "missing:", missing)
