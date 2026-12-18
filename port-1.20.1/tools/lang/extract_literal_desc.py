#!/usr/bin/env python3
"""Finds 1.7.10 tooltips that are plain unconditional list.add("literal") sequences and turns them into
port ".desc" keys, which DescTooltips shows.

Usage: python extract_literal_desc.py <repo root> <port assets dir> [--write]

Only classes whose addInformation has no control flow are converted, and only items/blocks that have
exactly one registered use of the class are keyed by registry name (a class used by many items would
need per-item text). Lines the port already prints anywhere (Java or lang) are skipped. Everything
else is reported so it can be ported by hand.
"""
import json
import os
import re
import sys

COLORS = {"BLACK": "0", "DARK_BLUE": "1", "DARK_GREEN": "2", "DARK_AQUA": "3", "DARK_RED": "4", "DARK_PURPLE": "5",
          "GOLD": "6", "GRAY": "7", "DARK_GRAY": "8", "BLUE": "9", "GREEN": "a", "AQUA": "b", "RED": "c",
          "LIGHT_PURPLE": "d", "YELLOW": "e", "WHITE": "f", "OBFUSCATED": "k", "BOLD": "l", "STRIKETHROUGH": "m",
          "UNDERLINE": "n", "ITALIC": "o", "RESET": "r"}
LOCALES = ["de_DE", "en_US", "fr_FR", "it_IT", "ja_JP", "pl_PL", "pt_BR", "ru_RU", "uk_UA", "zh_CN"]


def norm(t):
    return re.sub(r"\s+", " ", t)


def parse_line(expr):
    """list.add(<expr>) with only string literals and EnumChatFormatting parts; None if anything is dynamic."""
    parts = [p.strip() for p in re.split(r"\s\+\s", expr.strip())]
    out = ""
    for p in parts:
        m = re.fullmatch(r'"((?:[^"\\]|\\.)*)"', p)
        if m:
            out += m.group(1).replace('\\"', '"').replace("\\\\", "\\")
            continue
        m = re.fullmatch(r"(?:EnumChatFormatting|TextFormatting)\.(\w+)", p)
        if m and m.group(1) in COLORS:
            out += "\u00a7" + COLORS[m.group(1)]
            continue
        return None
    return out


def main():
    repo, assets = sys.argv[1], sys.argv[2]
    write = "--write" in sys.argv
    java = os.path.join(repo, "src/main/java/com/hbm")
    port_text = ""
    for root, _, fs in os.walk(os.path.join(repo, "port-1.20.1/src/main")):
        for f in fs:
            if f.endswith((".java", ".json")):
                port_text += open(os.path.join(root, f), encoding="utf-8", errors="replace").read()
    port_text = norm(port_text)
    port_en = json.load(open(os.path.join(assets, "lang/en_us.json"), encoding="utf-8"))

    # registry names per class
    uses = {}
    fields = {}
    for fn, setter in (("items/ModItems.java", "setUnlocalizedName"), ("blocks/ModBlocks.java", "setBlockName")):
        src = open(os.path.join(java, fn), encoding="utf-8", errors="replace").read()
        kind = "item" if "Items" in fn else "block"
        for m in re.finditer(r"(\w+)\s*=\s*new\s+(\w+)\s*\([^;]*?\)\s*\.%s\(\"(\w+)\"\)" % setter, src):
            uses.setdefault(m.group(2), []).append((kind, m.group(3)))
            fields[m.group(1)] = (kind, m.group(3))
    result, complex_, shared, absent = {}, [], [], []
    for root, _, fs in os.walk(java):
        for f in fs:
            if not f.endswith(".java"):
                continue
            cls = f[:-5]
            s = open(os.path.join(root, f), encoding="utf-8", errors="replace").read()
            m = None
            for cand in re.finditer(r"public void addInformation\(([^)]*)\)\s*\{", s):
                if "NBTTagCompound" not in cand.group(1):
                    m = cand
                    break
            if not m:
                continue
            i, depth = m.end(), 1
            while i < len(s) and depth:
                depth += (s[i] == "{") - (s[i] == "}")
                i += 1
            body = re.sub(r"//[^\n]*", "", s[m.end():i - 1])
            if not re.search(r"list\.add\(", body):
                continue
            blocks = {}
            rest = body
            pat = re.compile(r"(?:else\s+)?if\s*\(\s*this\s*==\s*Mod(?:Items|Blocks)\.(\w+)\s*\)\s*\{")
            while True:
                bm = pat.search(rest)
                if not bm:
                    break
                k, depth = bm.end(), 1
                while k < len(rest) and depth:
                    depth += (rest[k] == "{") - (rest[k] == "}")
                    k += 1
                blocks.setdefault(bm.group(1), []).append(rest[bm.end():k - 1])
                rest = rest[:bm.start()] + rest[k:]
            if re.search(r"\b(if|for|while|switch|try|else)\b|\?|NBT|Tag|I18n|%s|\bstack\b", rest.replace("super.addInformation", "")):
                complex_.append(cls)
                continue

            def lines_of(text):
                if re.search(r"\b(if|for|while|switch|try|else)\b|\?|NBT|Tag|I18n|%s|\bstack\b", text):
                    return None
                out = []
                for stmt in re.findall(r"list\.add\((.*?)\);", text, re.S):
                    t = parse_line(stmt)
                    if t is None:
                        return None
                    out.append(t)
                return out

            base = lines_of(rest)
            if base is None:
                complex_.append(cls)
                continue
            targets = []  # (kind, name, lines)
            if blocks:
                for field, texts in blocks.items():
                    if field not in fields:
                        continue
                    extra = []
                    for t in texts:
                        ls = lines_of(t)
                        if ls is None:
                            extra = None
                            break
                        extra += ls
                    if extra is None:
                        complex_.append(cls + "." + field)
                        continue
                    targets.append((fields[field][0], fields[field][1], base + extra))
            elif base:
                names = uses.get(cls, [])
                if not names:
                    absent.append((cls, 0))
                for kind, name in names:
                    targets.append((kind, name, base))
            for kind, name, lines in targets:
                if not lines:
                    continue
                key = ("item.hbm." if kind == "item" else "block.hbm.") + name
                alt = ("block.hbm." if kind == "item" else "item.hbm.") + name
                if key not in port_en:
                    key = alt
                    if key not in port_en:
                        continue
                if (key + ".desc") in port_en:
                    continue
                missing = [ln for ln in lines if norm(re.sub("\u00a7.", "", ln)) not in port_text]
                if missing:
                    result[key + ".desc"] = ("$".join(lines), cls)
    print("convertible:", len(result), " complex:", len(complex_), " shared class:", len(shared), " no registry use:", len(absent))
    for k, (v, cls) in sorted(result.items())[:12]:
        print(" ", k, "<-", cls, "|", v[:70])
    if write:
        for loc in LOCALES:
            p = os.path.join(assets, "lang/%s.json" % loc.lower())
            s = open(p, encoding="utf-8", newline="").read()
            have = json.loads(s)
            nl = "\r\n" if "\r\n" in s else "\n"
            body = s.rstrip()[:-1].rstrip()
            add = ["  %s: %s" % (json.dumps(k), json.dumps(v, ensure_ascii=False))
                   for k, (v, cls) in sorted(result.items()) if k not in have]
            if add:
                open(p, "w", encoding="utf-8", newline="").write(body + "," + nl + ("," + nl).join(add) + nl + "}" + nl)
    print("complex classes (need a manual port):", len(complex_))
    if "--list" in sys.argv:
        print(", ".join(sorted(complex_)))


if __name__ == "__main__":
    main()
