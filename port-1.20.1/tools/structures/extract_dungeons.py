#!/usr/bin/env python3
"""Turns the 1.7.10 "schematic to java" dungeon classes into vanilla 1.20.1 templates.

Usage: python extract_dungeons.py <repo root> <block_states.tsv> [name ...]

The classes (Antenna, DesertAtom001-003, LibraryDungeon, Spaceship/Spaceship2, Barrel) are almost
entirely literal world.setBlock(x + a, y + b, z + c, block, meta, flags) statements. Those are read
straight from the source in order, so a later statement overwrites an earlier one exactly like in the
game. Every statement shape the script does not understand is printed and fails the run.

Randomised blocks become marker blocks that NtmVariants replaces at placement time:
  minecraft:barrier -> Library.getRandomConcrete()
  minecraft:light   -> a random stone brick variant (LibraryDungeon.getBrick)
  minecraft:bedrock -> planks or bookshelf (LibraryDungeon.getShelf)
Chests become wand_loot block entities that roll the original item pool when the structure is placed.
"""
import os
import re
import sys

import convert_structures as cs

MARK_CONCRETE = ("minecraft:barrier", {})
MARK_BRICK = ("minecraft:light", {})
MARK_SHELF = ("minecraft:bedrock", {})

# ModBlocks field -> registered block name where they differ
FIELD_RENAMES = {"reeds": "plant_reeds", "crashed_balefire": "crashed_bomb", "tnt": "tnt_ntm",
                 "machine_reactor_breeding": "machine_reactor", "machine_rtg": "machine_rtg_grey",
                 "chain": "dungeon_chain", "cm_anchor": "custom_machine_anchor",
                 "reactor_research": "machine_reactor_small"}

# the dungeon classes in the order their generate_* chain runs, merged into one template per dungeon
DUNGEONS = {
    "antenna": ["Antenna"],
    "desert_atom": ["DesertAtom001", "DesertAtom002", "DesertAtom003"],
    "library": ["LibraryDungeon"],
    "spaceship": ["Spaceship", "Spaceship2"],
    "barrel": ["Barrel"],
}

NUM = r"(?:\s*[+-]\s*-?\d+)?"
POS = r"x(%s)\s*,\s*y(%s)\s*,\s*z(%s)" % (NUM, NUM, NUM)


def off(text):
    return int(text.replace(" ", "").replace("+-", "-").replace("--", "")) if text and text.strip() else 0


def strip_comments(src):
    src = re.sub(r"/\*.*?\*/", "", src, flags=re.S)
    return re.sub(r"//[^\n]*", "", src)


def parse(path):
    src = strip_comments(open(path, encoding="utf-8", errors="replace").read())
    fields = dict(re.findall(r"Block\s+(\w+)\s*=\s*(?:ModBlocks|Blocks)\.(\w+)\s*;", src))
    kinds = dict((n, ("ModBlocks" if "ModBlocks." in m else "Blocks")) for n, m in
                 re.findall(r"Block\s+(\w+)\s*=\s*((?:ModBlocks|Blocks)\.\w+)\s*;", src))
    ops = []
    unknown = []

    def block_expr(expr):
        expr = expr.strip()
        if expr in fields:
            return (kinds[expr], fields[expr])
        m = re.fullmatch(r"(ModBlocks|Blocks)\.(\w+)", expr)
        if m:
            return (m.group(1), m.group(2))
        if expr == "Library.getRandomConcrete()": return ("marker", "concrete")
        if expr == "getShelf(rand)": return ("marker", "shelf")
        raise ValueError(expr)

    def meta_expr(expr):
        expr = expr.strip()
        if expr == "getBrick(rand)": return "brick"
        return int(expr)

    body = src
    pos = 0
    stmt_re = re.compile(r"(world\.(?:setBlock|setBlockMetadataWithNotify|setBlockToAir)\([^;]*\);|ItemDoor\.placeDoorBlock\([^;]*\);|WeightedRandomChestContent\.generateChestContents\([^;]*\);)", re.S)
    for m in stmt_re.finditer(body):
        s = " ".join(m.group(1).split())
        mm = re.fullmatch(r"world\.setBlock\(%s\s*,\s*([^,]+?)\s*,\s*([^,]+?)\s*,\s*\d+\s*\);" % POS, s)
        if mm:
            ops.append(("set", off(mm[1]), off(mm[2]), off(mm[3]), block_expr(mm[4]), meta_expr(mm[5])))
            continue
        mm = re.fullmatch(r"world\.setBlock\(%s\s*,\s*([^,]+?)\s*\);" % POS, s)
        if mm:
            ops.append(("set", off(mm[1]), off(mm[2]), off(mm[3]), block_expr(mm[4]), 0))
            continue
        mm = re.fullmatch(r"world\.setBlockMetadataWithNotify\(%s\s*,\s*(\d+)\s*,\s*\d+\s*\);" % POS, s)
        if mm:
            ops.append(("meta", off(mm[1]), off(mm[2]), off(mm[3]), int(mm[4])))
            continue
        mm = re.fullmatch(r"ItemDoor\.placeDoorBlock\(world\s*,\s*x(%s)\s*,\s*y(%s)\s*,\s*z(%s)\s*,\s*(\d+)\s*,\s*Blocks\.(\w+)\s*\);" % (NUM, NUM, NUM), s)
        if mm:
            ops.append(("door", off(mm[1]), off(mm[2]), off(mm[3]), int(mm[4]), mm[5]))
            continue
        mm = re.fullmatch(r"WeightedRandomChestContent\.generateChestContents\(rand\s*,\s*ItemPool\.getPool\(ItemPoolsLegacy\.(\w+)\)\s*,\s*\(TileEntity\w+\)\s*world\.getTileEntity\(%s\)\s*,\s*(\d+)\s*\);" % POS, s)
        if mm:
            ops.append(("loot", off(mm[2]), off(mm[3]), off(mm[4]), mm[1], int(mm[5])))
            continue
        if re.fullmatch(r"WeightedRandomChestContent\.generateChestContents\(rand, ChestGenHooks\.getItems\(DUNGEON_CHEST, rand\), \w+, ChestGenHooks\.getCount\(DUNGEON_CHEST, rand\)\);", s):
            continue
        if s.startswith("world.getBlock(") or s.startswith("world.getTileEntity("):
            continue
        unknown.append(s[:160])
    # the DUNGEON_CHEST fills in LibraryDungeon go through a chest variable
    for mm in re.finditer(r"TileEntityChest\s+(\w+)\s*=\s*\(TileEntityChest\)\s*world\.getTileEntity\(%s\)" % POS, src):
        pass
    return ops, unknown, src


def to_state(kind, name, meta, schema):
    if kind == "marker":
        return {"concrete": MARK_CONCRETE, "shelf": MARK_SHELF}[name]
    if kind == "ModBlocks":
        return cs.hbm("hbm:tile." + FIELD_RENAMES.get(name, name), meta, schema)
    return cs.vanilla("minecraft:" + name, meta)


def build(name, classes, schema, base):
    cells = {}
    chests = {}
    spawners = []
    problems = []
    for cls in classes:
        ops, unknown, src = parse(os.path.join(base, cls + ".java"))
        for u in unknown:
            problems.append("%s: unhandled statement %s" % (cls, u))
        # library chests and spawners use local variables
        for mm in re.finditer(r"TileEntityChest\s+(\w+)\s*=\s*\(TileEntityChest\)\s*world\.getTileEntity\(%s\)" % POS, src):
            chests[(off(mm[2]), off(mm[3]), off(mm[4]))] = ("DUNGEON_CHEST", 0)
        for mm in re.finditer(r"TileEntityMobSpawner\s+(\w+)\s*=\s*\(TileEntityMobSpawner\)\s*world\.getTileEntity\(%s\)" % POS, src):
            spawners.append((off(mm[2]), off(mm[3]), off(mm[4])))
        for op in ops:
            pos = (op[1], op[2], op[3])
            if op[0] == "set":
                _, dx, dy, dz, (kind, bname), meta = op
                if meta == "brick":
                    cells[pos] = ("minecraft:light", {})
                    continue
                try:
                    st = to_state(kind, bname, meta, schema)
                except cs.Unmapped as e:
                    problems.append("%s: %s" % (cls, e))
                    continue
                if st is None:
                    cells[pos] = ("minecraft:air", {})
                    problems.append("dropped %s" % bname)
                else:
                    cells[pos] = st
                    if kind != "marker" and st[0] != "minecraft:air":
                        pass
                chests.pop(pos, None) if bname != "chest" else None
            elif op[0] == "meta":
                _, dx, dy, dz, meta = op
                st = cells.get(pos)
                if st and st[0] == "minecraft:chest":
                    facing = cs.FACE_2345[meta]
                    cells[pos] = (st[0], dict(st[1], facing=facing))
                else:
                    problems.append("%s: setBlockMetadata on %s at %s" % (cls, st, pos))
            elif op[0] == "door":
                _, dx, dy, dz, meta, dname = op
                face = cs.DOOR_FACE[meta & 3]
                for half, dyy in (("lower", 0), ("upper", 1)):
                    cells[(dx, dy + dyy, dz)] = ("minecraft:iron_door",
                                                 {"facing": face, "half": half, "hinge": "left", "open": "false", "powered": "false"})
            elif op[0] == "loot":
                _, dx, dy, dz, pool, count = op
                chests[pos] = (pool, count)
    for pos, (nm, pr) in list(cells.items()):
        if nm == "minecraft:iron_door" and pr.get("half") == "upper":
            low = cells.get((pos[0], pos[1] - 1, pos[2]))
            if low and low[0] == "minecraft:iron_door":
                cells[pos] = (nm, dict(pr, facing=low[1]["facing"], open=low[1]["open"]))
    return cells, chests, spawners, problems


def write_template(out_path, cells, chests, spawners, schema):
    xs = [p[0] for p in cells]; ys = [p[1] for p in cells]; zs = [p[2] for p in cells]
    mn = (min(xs), min(ys), min(zs)); mx = (max(xs), max(ys), max(zs))
    size = [mx[i] - mn[i] + 1 for i in range(3)]
    palette, index, blocks = [], {}, []

    def sid(name, props):
        key = (name, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            e = {"Name": name}
            if props: e["Properties"] = dict(props)
            palette.append(e)
        return index[key]

    for pos, (name, props) in sorted(cells.items()):
        cs.validate(name, props, schema)
        entry = {"pos": cs.lst(3, [cs.int_(pos[i] - mn[i]) for i in range(3)])}
        if pos in chests and name in ("minecraft:chest", "hbm:crate_steel"):
            pool, count = chests[pos]
            facing = props.get("facing", "north")
            yaw = {"north": 0.0, "south": 180.0, "west": 270.0, "east": 90.0}[facing]
            if name == "hbm:crate_steel": yaw = 0.0
            if pool == "DUNGEON_CHEST":
                entry["nbt"] = {"id": "minecraft:chest", "LootTable": "minecraft:chests/simple_dungeon"}
                entry["state"] = cs.int_(sid(name, props))
            else:
                entry["state"] = cs.int_(sid("hbm:wand_loot", {"rotation": "0"}))
                entry["nbt"] = {"block": name, "meta": cs.int_(0), "min": cs.int_(count),
                                "max": cs.int_(count), "pool": pool, "rot": cs.float_(yaw), "lockCode": cs.int_(0),
                                "lockMod": cs.float_(0.0), "cheesable": cs.byte(1), "trigger": cs.byte(1)}
        elif name == "minecraft:spawner" or name == "minecraft:mob_spawner":
            entry["state"] = cs.int_(sid("minecraft:spawner", {}))
            entry["nbt"] = {"id": "minecraft:mob_spawner"}
        else:
            entry["state"] = cs.int_(sid(name, props))
        blocks.append(entry)
    root = {
        "size": cs.lst(3, [cs.int_(v) for v in size]),
        "entities": cs.lst(10, []),
        "blocks": cs.lst(10, blocks),
        "palette": cs.lst(10, [dict(p) for p in palette]),
        "DataVersion": cs.int_(3465),
    }
    cs.write_nbt(out_path, root)
    return size, len(blocks), mn


MARK_VAULT_BRICK = ("minecraft:reinforced_deepslate", {})   # stone bricks or cracked stone bricks
MARK_WEB = ("minecraft:budding_amethyst", {})               # air, air or cobweb
MARK_CRATE = ("minecraft:command_block", {"facing": "north", "conditional": "false"})


def arctic_vault():
    """ArcticVault.build: an 11x7x11 stone brick vault. Origin (0, 0, 0) is the vault centre on the floor."""
    import random
    cells = {}

    def box(x, y, z, sx, sy, sz, state):
        for i in range(x, x + sx):
            for j in range(y, y + sy):
                for k in range(z, z + sz):
                    cells[(i, j, k)] = state

    air = ("minecraft:air", {})
    snow = ("minecraft:snow", {"layers": "1"})
    box(-5, 0, -5, 11, 1, 11, MARK_VAULT_BRICK)
    box(-5, 6, -5, 11, 1, 11, MARK_VAULT_BRICK)
    box(-5, 1, -5, 11, 5, 1, MARK_VAULT_BRICK)
    box(-5, 1, 5, 11, 5, 1, MARK_VAULT_BRICK)
    box(-5, 1, -5, 1, 5, 11, MARK_VAULT_BRICK)
    box(5, 1, -5, 1, 5, 11, MARK_VAULT_BRICK)
    box(-4, 1, -4, 9, 3, 9, air)
    box(-4, 1, -4, 9, 1, 9, snow)
    box(-2, 1, -2, 5, 2, 1, ("hbm:tape_recorder", {"facing": "south"}))
    box(-2, 3, -2, 5, 1, 1, snow)
    box(-2, 1, 2, 5, 2, 1, ("hbm:tape_recorder", {"facing": "north"}))
    box(-2, 3, 2, 5, 1, 1, snow)
    box(-4, 4, -4, 9, 2, 9, MARK_WEB)
    rnd = random.Random(1)
    for i in range(15):
        ix = -4 + rnd.randrange(10)
        iz = -4 + rnd.randrange(10)
        if cells.get((ix, 1, iz)) == snow and i != 0:  # i == 0 is the bobblehead, which is not ported
            cells[(ix, 1, iz)] = MARK_CRATE
            cells[(ix, 2, iz)] = snow
    return cells


def main():
    repo, schema_path = sys.argv[1], sys.argv[2]
    only = set(sys.argv[3:])
    schema = cs.load_schema(schema_path)
    base = os.path.join(repo, "src/main/java/com/hbm/world/dungeon")
    out_dir = os.path.join(os.environ.get("OUT_ROOT", repo), "port-1.20.1/src/main/resources/data/hbm/structures/ntm")
    failed = False
    for name, classes in DUNGEONS.items():
        if only and name not in only: continue
        cells, chests, spawners, problems = build(name, classes, schema, base)
        for s in spawners:
            if s in cells: cells[s] = ("minecraft:spawner", {})
        size, n, mn = write_template(os.path.join(out_dir, name + ".nbt"), cells, chests, spawners, schema)
        print("%-12s size=%s blocks=%d chests=%d spawners=%d origin=%s" % (name, size, n, len(chests), len(spawners), mn))
        seen = set()
        for p in problems:
            if p not in seen:
                seen.add(p); print("   !", p); failed = True
    if not only or "arctic_vault" in only:
        cells = arctic_vault()
        size, n, mn = write_template(os.path.join(out_dir, "arctic_vault.nbt"), cells, {}, [], schema)
        print("%-12s size=%s blocks=%d origin=%s" % ("arctic_vault", size, n, mn))
    if failed:
        sys.exit(1)


if __name__ == "__main__":
    main()
