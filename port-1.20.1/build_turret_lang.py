# -*- coding: utf-8 -*-
"""Builds the turret lang fragments from the original 1.7.10 .lang files (UTF-8)."""
import io, json, os

SRC = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turrets\src\main\resources\assets\hbm\lang"
OUT_A = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turrets\port-1.20.1\merge\turrets"
OUT_B = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turrets\merge\turrets"

LOCALES = [("de_DE", "de_de"), ("en_US", "en_us"), ("fr_FR", "fr_fr"), ("it_IT", "it_it"),
           ("ja_JP", "ja_jp"), ("pl_PL", "pl_pl"), ("pt_BR", "pt_br"), ("ru_RU", "ru_ru"),
           ("uk_UA", "uk_ua"), ("zh_CN", "zh_cn")]

# (source key, port key)
KEYS = [
    ("tile.turret_chekhov.name", "block.hbm.turret_chekhov"),
    ("tile.turret_friendly.name", "block.hbm.turret_friendly"),
    ("tile.turret_jeremy.name", "block.hbm.turret_jeremy"),
    ("tile.turret_richard.name", "block.hbm.turret_richard"),
    ("tile.turret_howard.name", "block.hbm.turret_howard"),
    ("tile.turret_howard_damaged.name", "block.hbm.turret_howard_damaged"),
    ("tile.turret_maxwell.name", "block.hbm.turret_maxwell"),
    ("container.turretChekhov", "container.hbm.turret_chekhov"),
    ("container.turretFriendly", "container.hbm.turret_friendly"),
    ("container.turretJeremy", "container.hbm.turret_jeremy"),
    ("container.turretRichard", "container.hbm.turret_richard"),
    ("container.turretHoward", "container.hbm.turret_howard"),
    ("container.turretMaxwell", "container.hbm.turret_maxwell"),
    ("turret.on", "gui.hbm.turret.on"),
    ("turret.off", "gui.hbm.turret.off"),
    ("turret.players", "gui.hbm.turret.players"),
    ("turret.animals", "gui.hbm.turret.animals"),
    ("turret.mobs", "gui.hbm.turret.mobs"),
    ("turret.machines", "gui.hbm.turret.machines"),
    ("turret.none", "gui.hbm.turret.none"),
    ("item.ammo_standard.bmg50_sp.name", "item.hbm.ammo_bmg50_sp"),
    ("item.ammo_standard.bmg50_fmj.name", "item.hbm.ammo_bmg50_fmj"),
    ("item.ammo_standard.bmg50_jhp.name", "item.hbm.ammo_bmg50_jhp"),
    ("item.ammo_standard.bmg50_ap.name", "item.hbm.ammo_bmg50_ap"),
    ("item.ammo_standard.bmg50_du.name", "item.hbm.ammo_bmg50_du"),
]


def load(path):
    values = {}
    with io.open(path, encoding="utf-8-sig") as handle:
        for line in handle:
            line = line.rstrip("\r\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values.setdefault(key.strip(), value.strip())
    return values


en = load(os.path.join(SRC, "en_US.lang"))

for source_code, port_code in LOCALES:
    path = os.path.join(SRC, source_code + ".lang")
    values = load(path) if os.path.exists(path) else {}
    fragment = {}
    missing = []
    for source_key, port_key in KEYS:
        value = values.get(source_key)
        if not value:
            value = en.get(source_key)
            missing.append(source_key)
        if value:
            fragment[port_key] = value
    os.makedirs(OUT_A, exist_ok=True)
    os.makedirs(OUT_B, exist_ok=True)
    for out in (OUT_A, OUT_B):
        with io.open(os.path.join(out, "lang_" + port_code + ".json"), "w",
                     encoding="utf-8", newline="\n") as handle:
            json.dump(fragment, handle, indent=2, ensure_ascii=False, sort_keys=True)
            handle.write("\n")
    print(port_code, len(fragment), "keys", ("fallback: " + ",".join(missing)) if missing else "")
