#!/usr/bin/env python3
"""Copies the 1.7.10 item/tile ".desc" tooltip lines into the port language files.

Usage: python add_desc_keys.py <orig assets dir> <port assets dir>

ItemCustomLore (and many blocks) read "<unlocalized name>.desc" and split it on '$' into tooltip lines.
For every original key item.X.desc / tile.X.desc whose item exists in the port as item.hbm.X /
block.hbm.X, the same text is added under the port key item.hbm.X.desc / block.hbm.X.desc in every
locale (falling back to English). Keys that are already present are left alone.
"""
import json
import re
import sys

LOCALES = ["de_DE", "en_US", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]


def read_lang(path):
    d = {}
    for line in open(path, encoding="utf-8", errors="replace"):
        line = line.rstrip("\r\n")
        if "=" in line and not line.startswith("#"):
            k, v = line.split("=", 1)
            d[k] = v
    return d


def main():
    orig, port = sys.argv[1], sys.argv[2]
    langs = {loc: read_lang("%s/lang/%s.lang" % (orig, loc)) for loc in LOCALES}
    en = langs["en_US"]
    port_en = json.load(open("%s/lang/en_us.json" % port, encoding="utf-8"))
    additions = {}
    for key in en:
        m = re.fullmatch(r"(item|tile)\.([A-Za-z0-9_]+)\.desc", key)
        if not m:
            continue
        kind, name = m.groups()
        pk = ("item.hbm." if kind == "item" else "block.hbm.") + name
        if pk not in port_en:
            # a tile may also exist only as an item, and vice versa
            alt = ("block.hbm." if kind == "item" else "item.hbm.") + name
            if alt not in port_en:
                continue
            pk = alt
        new = pk + ".desc"
        if new in port_en:
            continue
        additions[new] = key
    for loc in LOCALES:
        p = "%s/lang/%s.json" % (port, loc.lower())
        s = open(p, encoding="utf-8", newline="").read()
        have = json.loads(s)
        nl = "\r\n" if "\r\n" in s else "\n"
        body = s.rstrip()
        assert body.endswith("}")
        body = body[:-1].rstrip()
        lines = []
        for new, key in sorted(additions.items()):
            if new in have:
                continue
            val = langs[loc].get(key) or en[key]
            lines.append("  %s: %s" % (json.dumps(new), json.dumps(val, ensure_ascii=False)))
        if lines:
            s = body + "," + nl + ("," + nl).join(lines) + nl + "}" + nl
            open(p, "w", encoding="utf-8", newline="").write(s)
    print("added %d keys per locale" % len(additions))
    for n in sorted(additions)[:10]:
        print(" ", n)


if __name__ == "__main__":
    main()
