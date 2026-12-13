#!/usr/bin/env python3
"""Build the turret stage 2 language fragments from the original 1.7.10 .lang files.

The original used flat ``key=value`` files; the port uses 1.20.1 JSON. Every fragment is written
with UTF-8 (no BOM). A key that the original locale does not define falls back to the en_US value,
which is the only fallback used here - no value is invented.

Outputs: ``merge/turret2/lang_<code>.json`` inside the port project and the same files in the
worktree root ``merge/turret2`` (the path the task pins).
"""
import io
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.dirname(HERE)
ORIGINAL = os.path.join(WORKTREE, "src", "main", "resources", "assets", "hbm", "lang")

LOCALES = [
    ("en_US", "en_us"), ("de_DE", "de_de"), ("fr_FR", "fr_fr"), ("it_IT", "it_it"),
    ("ja_JP", "ja_jp"), ("pl_PL", "pl_pl"), ("pt_BR", "pt_br"), ("ru_RU", "ru_ru"),
    ("uk_UA", "uk_ua"), ("zh_CN", "zh_cn"),
]

# original key -> port key
BLOCKS = [
    ("tile.turret_arty.name", "block.hbm.turret_arty"),
    ("tile.turret_himars.name", "block.hbm.turret_himars"),
    ("tile.turret_tauon.name", "block.hbm.turret_tauon"),
    ("tile.turret_fritz.name", "block.hbm.turret_fritz"),
    ("tile.turret_sentry.name", "block.hbm.turret_sentry"),
    ("tile.turret_sentry_damaged.name", "block.hbm.turret_sentry_damaged"),
]
CONTAINERS = [
    ("container.turretArty", "container.hbm.turret_arty"),
    ("container.turretHIMARS", "container.hbm.turret_himars"),
    ("container.turretTauon", "container.hbm.turret_tauon"),
    ("container.turretFritz", "container.hbm.turret_fritz"),
    ("container.turretSentry", "container.hbm.turret_sentry"),
]
SHELLS = [
    "ammo_arty", "ammo_arty_classic", "ammo_arty_he", "ammo_arty_mini_nuke", "ammo_arty_nuke",
    "ammo_arty_phosphorus", "ammo_arty_mini_nuke_multi", "ammo_arty_phosphorus_multi",
    "ammo_arty_cargo", "ammo_arty_chlorine", "ammo_arty_phosgene", "ammo_arty_mustard_gas",
]
PODS = [
    "ammo_himars_standard", "ammo_himars_single", "ammo_himars_standard_he",
    "ammo_himars_standard_wp", "ammo_himars_standard_tb", "ammo_himars_single_tb",
    "ammo_himars_standard_mini_nuke", "ammo_himars_standard_lava",
]
ITEMS = [("item.%s.name" % name, "item.hbm.%s" % name) for name in SHELLS + PODS]
MODES = [
    ("turret.arty.artillery", "gui.hbm.turret.mode.artillery"),
    ("turret.arty.artillery_rocket", "gui.hbm.turret.mode.artillery_rocket"),
    ("turret.arty.cannon", "gui.hbm.turret.mode.cannon"),
    ("turret.arty.manual", "gui.hbm.turret.mode.manual"),
    ("turret.arty.manual_rocket", "gui.hbm.turret.mode.manual_rocket"),
]
KEYS = BLOCKS + CONTAINERS + ITEMS + MODES


def read_lang(path):
    values = {}
    if not os.path.exists(path):
        return values
    with io.open(path, encoding="utf-8") as handle:
        for line in handle:
            line = line.rstrip("\n").rstrip("\r")
            if not line or line.startswith("#"):
                continue
            if "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value
    return values


def main():
    original = {code: read_lang(os.path.join(ORIGINAL, code + ".lang")) for code, _ in LOCALES}
    fallback = original["en_US"]
    for code, tag in LOCALES:
        source = original[code]
        fragment = {}
        for original_key, port_key in KEYS:
            if original_key in source:
                fragment[port_key] = source[original_key]
            elif original_key in fallback:
                fragment[port_key] = fallback[original_key]
            else:
                raise SystemExit("missing original key %s in en_US" % original_key)
        for base in (os.path.join(HERE, "merge", "turret2"),
                     os.path.join(WORKTREE, "merge", "turret2")):
            os.makedirs(base, exist_ok=True)
            with io.open(os.path.join(base, "lang_%s.json" % tag), "w",
                         encoding="utf-8", newline="\n") as handle:
                json.dump(fragment, handle, ensure_ascii=False, indent=2)
                handle.write("\n")
        print("%s: %d keys" % (tag, len(fragment)))


if __name__ == "__main__":
    main()
