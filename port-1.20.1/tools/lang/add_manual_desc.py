#!/usr/bin/env python3
"""Adds the 1.7.10 tooltips that the original wrote in Java for a fixed set of items.

Usage: python add_manual_desc.py <repo root> <port assets dir>

Each entry maps a registry name (or "class:<OriginalClass>", meaning every ModItems/ModBlocks entry built
from that class) to its tooltip lines. A "<<some.key>>" placeholder is replaced by that key's text from the
original language file of each locale, so the line follows the language like I18nUtil.resolveKey did.
The lines end up under "<item|block>.hbm.<name>.desc" and are shown by DescTooltips.
"""
import json
import os
import re
import sys

LOCALES = ["de_DE", "en_US", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]
R, Y, B, G, GOLD, DP, GR = "\u00a7c", "\u00a7e", "\u00a79", "\u00a7a", "\u00a76", "\u00a7d", "\u00a78"

BASE_CHARGE = [Y + "Right-click to change timer.", Y + "Sneak-click to arm.",
               R + "Can only be disarmed and removed with defuser."]

TABLE = {
    # ItemAmmoArty
    "ammo_arty": [Y + "Strength: 10", Y + "Damage modifier: 3x", B + "Does not destroy blocks"],
    "ammo_arty_classic": [Y + "Strength: 15", Y + "Damage modifier: 5x", B + "Does not destroy blocks"],
    "ammo_arty_he": [Y + "Strength: 15", Y + "Damage modifier: 3x", R + "Destroys blocks"],
    "ammo_arty_phosphorus": [Y + "Strength: 10", Y + "Damage modifier: 3x", R + "Phosphorus splash", B + "Does not destroy blocks"],
    "ammo_arty_phosphorus_multi": [R + "Splits x10"],
    "ammo_arty_mini_nuke": [Y + "Strength: 20", R + "Deals nuclear damage", R + "Destroys blocks"],
    "ammo_arty_mini_nuke_multi": [R + "Splits x5"],
    "ammo_arty_nuke": [R + "\u2620", R + "(that is the best skull and crossbones", R + "minecraft's unicode has to offer)"],
    # ItemAmmoHIMARS
    "ammo_himars_standard": [Y + "Strength: 20", Y + "Damage modifier: 3x", B + "Does not destroy blocks"],
    "ammo_himars_standard_he": [Y + "Strength: 20", Y + "Damage modifier: 3x", R + "Destroys blocks"],
    "ammo_himars_standard_wp": [Y + "Strength: 20", Y + "Damage modifier: 3x", R + "Phosphorus splash", B + "Does not destroy blocks"],
    "ammo_himars_standard_tb": [Y + "Strength: 20", Y + "Damage modifier: 10x", R + "Destroys blocks"],
    "ammo_himars_standard_mini_nuke": [Y + "Strength: 20", R + "Deals nuclear damage", R + "Destroys blocks"],
    "ammo_himars_standard_lava": [Y + "Strength: 20", R + "Creates volcanic lava", R + "Destroys blocks"],
    "ammo_himars_single": [Y + "Strength: 50", Y + "Damage modifier: 5x", R + "Destroys blocks"],
    "ammo_himars_single_tb": [Y + "Strength: 50", Y + "Damage modifier: 12x", R + "Destroys blocks"],
    # ItemChopper
    "spawn_worm": ["Without a player in survival mode", "to target, he struggles around a lot.", "",
                   "He's doing his best so please show him", "some consideration."],
    # ItemDrop
    "detonator_de": ["Explodes when dropped!", R + "[<<trait.drop>>]"],
    "crystal_xen": [R + "[<<trait.drop>>]"],
    # blocks with one fixed line
    "class:BlockNoSpawn": [R + "<<tile.nospawn>>"],
    "class:BlockDepth": [Y + "<<trait.tile.depth>>"],
    "asphalt": [B + "Increases speed by 50%"],
    "asphalt_light": [B + "Increases speed by 50%"],
    # charges
    "charge_dynamite": BASE_CHARGE,
    "charge_miner": BASE_CHARGE + [B + "Will drop all blocks.", B + "Does not do damage."],
    "charge_semtex": BASE_CHARGE + [B + "Will drop all blocks.", B + "Does not do damage.", B, DP + "Fortune III"],
    "charge_c4": BASE_CHARGE + [B + "Does not drop blocks."],
    # AMS core, the non-polaroid branch of ItemAMSCore
    "ams_core_thingy": ["...", "...", "...am I even holding this right?", "It's a small metal thing. I dunno where it's from",
                        "or what it does, maybe they found it on a", "junkyard and sold it as some kind of antique",
                        "artifact. If it weren't for the fact that I can", "actually stuff this into some great big laser",
                        "reactor thing, I'd probably bring it back to where", "it belongs. In the trash."],
    # ItemModRevive
    "scrumpy": [GOLD + "But how did you survive?", R + "I was drunk."],
    # fuel burners
    "machine_diesel": [Y + "Fuel efficiency:", Y + "-<<hbmfluid.trait.fuel.medium>>: " + R + "50%",
                       Y + "-<<hbmfluid.trait.fuel.high>>: " + R + "75%", Y + "-<<hbmfluid.trait.fuel.aviation>>: " + R + "10%"],
    "machine_turbofan": [Y + "Fuel efficiency:", Y + "-<<hbmfluid.trait.fuel.aviation>>: " + R + "100%"],
}


def subclasses(java, root):
    """root plus every original class that extends it, directly or not."""
    parents = {}
    for base, _, files in os.walk(java):
        for f in files:
            if f.endswith(".java"):
                text = open(os.path.join(base, f), encoding="utf-8", errors="replace").read()
                for m in re.finditer(r"class\s+(\w+)(?:<[^>{]*>)?\s+extends\s+(\w+)", text):
                    parents.setdefault(m.group(1), m.group(2))
    found = {root}
    changed = True
    while changed:
        changed = False
        for cls, parent in parents.items():
            if parent in found and cls not in found:
                found.add(cls)
                changed = True
    return found


def read_lang(path):
    d = {}
    for line in open(path, encoding="utf-8", errors="replace"):
        line = line.rstrip("\r\n")
        if "=" in line and not line.startswith("#"):
            k, v = line.split("=", 1)
            d[k] = v
    return d


def main():
    repo, assets = sys.argv[1], sys.argv[2]
    orig = os.path.join(repo, "src/main/resources/assets/hbm")
    langs = {loc: read_lang("%s/lang/%s.lang" % (orig, loc)) for loc in LOCALES}
    port_en = json.load(open("%s/lang/en_us.json" % assets, encoding="utf-8"))
    java = os.path.join(repo, "src/main/java/com/hbm")
    by_class = {}
    for fn, setter in (("items/ModItems.java", "setUnlocalizedName"), ("blocks/ModBlocks.java", "setBlockName")):
        src = open(os.path.join(java, fn), encoding="utf-8", errors="replace").read()
        for m in re.finditer(r"(\w+)\s*=\s*new\s+(\w+)\s*\([^;]*?\)\s*\.%s\(\"(\w+)\"\)" % setter, src):
            by_class.setdefault(m.group(2), []).append(m.group(3))
    entries = {}
    for target, lines in TABLE.items():
        names = []
        if target.startswith("class:"):
            for cls in subclasses(java, target[6:]):
                names += by_class.get(cls, [])
        else:
            names = [target]
        for name in names:
            entries[name] = lines
    additions = {}
    for name, lines in entries.items():
        for prefix in ("item.hbm.", "block.hbm."):
            if prefix + name in port_en:
                key = prefix + name + ".desc"
                if key not in port_en:
                    additions[key] = lines
                break
    for loc in LOCALES:
        p = "%s/lang/%s.json" % (assets, loc.lower())
        s = open(p, encoding="utf-8", newline="").read()
        have = json.loads(s)
        nl = "\r\n" if "\r\n" in s else "\n"
        body = s.rstrip()[:-1].rstrip()
        add = []
        for key, lines in sorted(additions.items()):
            if key in have:
                continue
            def sub(m):
                return langs[loc].get(m.group(1)) or langs["en_US"][m.group(1)]
            text = "$".join(re.sub(r"<<([^>]+)>>", sub, ln) for ln in lines)
            add.append("  %s: %s" % (json.dumps(key), json.dumps(text, ensure_ascii=False)))
        if add:
            open(p, "w", encoding="utf-8", newline="").write(body + "," + nl + ("," + nl).join(add) + nl + "}" + nl)
    print("added %d keys per locale (%d table entries, %d absent from the port or already keyed)" % (len(additions), len(entries), len(entries) - len(additions)))


if __name__ == "__main__":
    main()
