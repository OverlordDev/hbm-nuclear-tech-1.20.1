#!/usr/bin/env python3
"""Converts the 1.7.10 NTM structure files (assets/hbm/structures/*.nbt) to vanilla 1.20.1
structure templates (data/hbm/structures/ntm/*.nbt).

Usage: python convert_structures.py <repo root> <block_states.tsv> [name ...]

The original format stores a palette of {Name: "hbm:tile.<block>" | "minecraft:<legacy name>",
Properties: {meta: n}} plus blocks {pos, state, nbt}. Every (name, meta) pair is mapped to a
1.20.1 block state. block_states.tsv is a dump of every hbm block's property schema (written by a
GameTest) so a mapping that names a missing block or an invalid property value fails loudly.
"""
import collections
import gzip
import os
import struct
import sys

# ---------------------------------------------------------------- NBT reader / writer


def read_nbt(path):
    raw = open(path, "rb").read()
    try:
        raw = gzip.decompress(raw)
    except OSError:
        pass
    pos = [0]

    def rd(fmt):
        n = struct.calcsize(">" + fmt)
        v = struct.unpack_from(">" + fmt, raw, pos[0])
        pos[0] += n
        return v[0]

    def string():
        n = rd("H")
        s = raw[pos[0]:pos[0] + n].decode("utf8", "replace")
        pos[0] += n
        return s

    def payload(t):
        if t == 1: return rd("b")
        if t == 2: return rd("h")
        if t == 3: return rd("i")
        if t == 4: return rd("q")
        if t == 5: return rd("f")
        if t == 6: return rd("d")
        if t == 7:
            n = rd("i"); v = raw[pos[0]:pos[0] + n]; pos[0] += n; return v
        if t == 8: return string()
        if t == 9:
            it = rd("b"); n = rd("i"); return [payload(it) for _ in range(n)]
        if t == 10:
            d = {}
            while True:
                tt = rd("b")
                if tt == 0: break
                key = string()
                d[key] = payload(tt)
            return d
        if t == 11:
            n = rd("i"); v = list(struct.unpack_from(">%di" % n, raw, pos[0])); pos[0] += 4 * n; return v
        if t == 12:
            n = rd("i"); v = list(struct.unpack_from(">%dq" % n, raw, pos[0])); pos[0] += 8 * n; return v
        raise ValueError("tag %d" % t)

    t = rd("b")
    string()
    return payload(t)


class T:
    """Typed value wrappers for the writer."""
    def __init__(self, tag, value):
        self.tag, self.value = tag, value


def byte(v): return T(1, v)
def short(v): return T(2, v)
def int_(v): return T(3, v)
def float_(v): return T(5, v)
def lst(item_tag, items): return T(9, (item_tag, items))


def write_nbt(path, root):
    out = bytearray()

    def w(fmt, v): out.extend(struct.pack(">" + fmt, v))

    def wstr(s):
        b = s.encode("utf8"); w("H", len(b)); out.extend(b)

    def tag_of(v):
        if isinstance(v, T): return v.tag
        if isinstance(v, bool): return 1
        if isinstance(v, int): return 3
        if isinstance(v, float): return 5
        if isinstance(v, str): return 8
        if isinstance(v, dict): return 10
        raise ValueError(type(v))

    def payload(v):
        t = tag_of(v)
        raw = v.value if isinstance(v, T) else v
        if t == 1: w("b", int(raw))
        elif t == 2: w("h", raw)
        elif t == 3: w("i", raw)
        elif t == 5: w("f", raw)
        elif t == 8: wstr(raw)
        elif t == 9:
            it, items = raw
            w("b", it); w("i", len(items))
            for i in items: payload(i)
        elif t == 10:
            for k, val in raw.items():
                w("b", tag_of(val)); wstr(k); payload(val)
            w("b", 0)
        else: raise ValueError(t)

    w("b", 10); wstr(""); payload(root)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.GzipFile(path, "wb", mtime=0) as f:
        f.write(bytes(out))


# ---------------------------------------------------------------- mapping tables

COLORS = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
          "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]
FACE_2345 = {2: "north", 3: "south", 4: "west", 5: "east"}
STAIR_FACE = {0: "east", 1: "west", 2: "south", 3: "north"}
WOODS = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak"]
DOOR_FACE = ["east", "south", "west", "north"]
# 1.7 wall attachments: 1 east, 2 west, 3 south, 4 north (the block faces away from the wall)
WALL_ATTACH = {1: "east", 2: "west", 3: "south", 4: "north"}


class Unmapped(Exception):
    pass


def S(name, **props):
    return (name, {k: str(v).lower() if isinstance(v, bool) else str(v) for k, v in props.items()})


def vanilla(name, meta):
    n = name.replace("minecraft:", "")
    simple = {
        "stone": "stone", "dirt": "dirt", "cobblestone": "cobblestone", "gravel": "gravel",
        "brick_block": "bricks", "sandstone": "sandstone", "clay": "clay", "sponge": "sponge",
        "coal_block": "coal_block", "bookshelf": "bookshelf", "crafting_table": "crafting_table",
        "redstone_lamp": "redstone_lamp", "iron_bars": "iron_bars", "glass_pane": "glass_pane",
        "fence": "oak_fence", "cobblestone_wall": "cobblestone_wall", "web": "cobweb",
        "grass": "grass_block", "flower_pot": "flower_pot", "waterlily": "lily_pad",
        "wooden_pressure_plate": "oak_pressure_plate", "air": "air",
    }
    if n in simple:
        return S("minecraft:" + simple[n])
    if n == "sand": return S("minecraft:red_sand" if meta == 1 else "minecraft:sand")
    if n == "snow_layer": return S("minecraft:snow", layers=(meta & 7) + 1)
    if n in ("stained_hardened_clay",): return S("minecraft:%s_terracotta" % COLORS[meta])
    if n == "stained_glass": return S("minecraft:%s_stained_glass" % COLORS[meta])
    if n == "stained_glass_pane": return S("minecraft:%s_stained_glass_pane" % COLORS[meta])
    if n == "wool": return S("minecraft:%s_wool" % COLORS[meta])
    if n == "carpet": return S("minecraft:%s_carpet" % COLORS[meta])
    if n == "planks": return S("minecraft:%s_planks" % WOODS[meta])
    if n == "stonebrick":
        return S("minecraft:" + ["stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "chiseled_stone_bricks"][meta])
    stairs = {"oak_stairs": "oak_stairs", "spruce_stairs": "spruce_stairs", "birch_stairs": "birch_stairs",
              "dark_oak_stairs": "dark_oak_stairs", "brick_stairs": "brick_stairs",
              "sandstone_stairs": "sandstone_stairs", "stone_stairs": "cobblestone_stairs",
              "stone_brick_stairs": "stone_brick_stairs"}
    if n in stairs:
        return S("minecraft:" + stairs[n], facing=STAIR_FACE[meta & 3], half="top" if meta & 4 else "bottom")
    slabs = ["smooth_stone_slab", "sandstone_slab", "oak_slab", "cobblestone_slab", "brick_slab",
             "stone_brick_slab", "nether_brick_slab", "quartz_slab"]
    if n == "stone_slab":
        return S("minecraft:" + slabs[meta & 7], type="top" if meta & 8 else "bottom")
    if n == "double_stone_slab":
        return S("minecraft:" + slabs[meta & 7], type="double")
    if n == "wooden_slab":
        return S("minecraft:%s_slab" % WOODS[meta & 7], type="top" if meta & 8 else "bottom")
    if n == "double_wooden_slab":
        return S("minecraft:%s_slab" % WOODS[meta & 7], type="double")
    if n == "log":
        wood = WOODS[meta & 3]
        o = meta & 12
        if o == 12: return S("minecraft:%s_wood" % wood, axis="y")
        return S("minecraft:%s_log" % wood, axis={0: "y", 4: "x", 8: "z"}[o])
    if n == "leaves":
        return S("minecraft:%s_leaves" % WOODS[meta & 3], persistent="true", distance=7 if False else 1)
    if n == "tallgrass": return S("minecraft:" + {0: "dead_bush", 1: "grass", 2: "fern"}[meta])
    if n == "double_plant":
        return S("minecraft:tall_grass", half="upper" if meta & 8 else "lower")
    if n == "vine":
        return S("minecraft:vine", up=meta == 0, south=bool(meta & 1), west=bool(meta & 2),
                 north=bool(meta & 4), east=bool(meta & 8))
    if n in ("water", "flowing_water"): return S("minecraft:water", level=meta & 15)
    if n == "lava": return S("minecraft:lava", level=meta & 15)
    if n == "skull": return S("minecraft:skeleton_skull", rotation=0)
    if n == "wall_sign": return S("minecraft:oak_wall_sign", facing=FACE_2345[meta & 7])
    if n == "ladder": return S("minecraft:ladder", facing=FACE_2345[meta & 7])
    if n == "stone_button":
        m = meta & 7
        if m in WALL_ATTACH: return S("minecraft:stone_button", face="wall", facing=WALL_ATTACH[m])
        return S("minecraft:stone_button", face="floor" if m == 5 else "ceiling", facing="north")
    if n == "lever":
        m = meta & 7
        if m in WALL_ATTACH: return S("minecraft:lever", face="wall", facing=WALL_ATTACH[m])
        return S("minecraft:lever", face="floor" if m in (5, 6) else "ceiling", facing="north" if m in (5, 7) else "east")
    if n == "torch":
        return S("minecraft:wall_torch", facing=WALL_ATTACH[meta]) if meta in WALL_ATTACH else S("minecraft:torch")
    if n == "redstone_torch":
        return S("minecraft:redstone_wall_torch", facing=WALL_ATTACH[meta]) if meta in WALL_ATTACH else S("minecraft:redstone_torch")
    if n == "trapdoor":
        return S("minecraft:oak_trapdoor", facing=["south", "north", "east", "west"][meta & 3],
                 half="top" if meta & 8 else "bottom", open=bool(meta & 4))
    if n == "bed":
        return S("minecraft:red_bed", facing=["south", "west", "north", "east"][meta & 3],
                 part="head" if meta & 8 else "foot")
    if n == "chest": return S("minecraft:chest", facing=FACE_2345.get(meta, "north"))
    if n == "mob_spawner": return S("minecraft:spawner")
    if n == "bedrock": return S("minecraft:bedrock")
    if n == "redstone_wire": return S("minecraft:redstone_wire")
    if n == "iron_door":
        if meta & 8:
            return S("minecraft:iron_door", half="upper", facing="east", hinge="right" if meta & 1 else "left", open="false", powered="false")
        return S("minecraft:iron_door", half="lower", facing=DOOR_FACE[meta & 3], hinge="left", open=bool(meta & 4), powered="false")
    if n == "wooden_door":
        return S("minecraft:oak_door", half="upper" if meta & 8 else "lower")  # facing patched per position
    if n in ("unpowered_repeater", "unpowered_comparator"):
        return S("minecraft:repeater" if "repeater" in n else "minecraft:comparator",
                 facing=["north", "east", "south", "west"][meta & 3])
    raise Unmapped("vanilla %s:%d" % (n, meta))


def load_schema(path):
    schema = {}
    for line in open(path, encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        props = {}
        if len(p) > 3 and p[3]:
            for item in p[3].split(";"):
                k, v = item.split("=")
                props[k] = v.split(",")
        schema[p[0]] = {"class": p[1], "be": p[2] == "BE", "props": props}
    return schema


AXIS = {0: "y", 4: "x", 8: "z"}
# hbm blocks the port builds from several block entries (dummy parts) that are not placed yet
DROP = {"red_connector", "hev_battery"}
# Multiblock machines: the template keeps the dummyable core (metadata 12..15 = facing north/south/west/east); every
# other cell becomes structure_void. NtmMultiblocks builds the parts after the template is placed, like setPlacedBy.
CORE_FACING = {12: "north", 13: "south", 14: "west", 15: "east"}
MULTIBLOCKS = {
    "silo_hatch": lambda f: {"door_facing": f, "open": "false", "part": "0"},
    "cargo_door": lambda f: {"door_facing": f, "open": "false", "part": "0"},
    "machine_fluidtank": lambda f: {"facing": f},
    "launch_pad_rusted": lambda f: {"facing": f},
    "vending_machine": lambda f: {"facing": f, "part": "false", "snacks": "true"},
    "turret_howard_damaged": lambda f: {"facing": f},
}
# BlockBobble.BobbleType in ordinal order: the tile entity's "type" byte picks which port block stands there
BOBBLES = ["bobblehead", "bobblehead_strength", "bobblehead_perception", "bobblehead_endurance", "bobblehead_charisma",
           "bobblehead_intelligence", "bobblehead_agility", "bobblehead_luck", "bobblehead_bob", "bobblehead_frizzle",
           "bobblehead_pu238", "bobblehead_vt", "bobblehead_doc", "bobblehead_bluehat", "bobblehead_pheo",
           "bobblehead_adam29", "bobblehead_uffr", "bobblehead_vaer", "bobblehead_nos", "bobblehead_drillgon",
           "bobblehead_cirno", "bobblehead_microwave", "bobblehead_peep", "bobblehead_mellow", "bobblehead_abel",
           "bobblehead_wolf"]
RENAME = {"barrel_iron": "barrel_steel", "ore_coal_oil": None, "machine_electric_furnace_off": "machine_electric_furnace"}
FACING_BLOCKS_IGNORE_META = {"spotlight_incandescent", "spotlight_incandescent_off", "spotlight_halogen", "floodlight"}

FALLBACK_USED = collections.Counter()


def facing_for(meta, values):
    if "north" in values and meta in FACE_2345 and FACE_2345[meta] in values:
        return FACE_2345[meta]
    if meta in (0, 1, 2, 3, 4, 5) and "up" in values:
        return {0: "down", 1: "up", 2: "north", 3: "south", 4: "west", 5: "east"}[meta]
    horizontal = ["north", "east", "south", "west"]
    return horizontal[meta & 3]


def hbm(name, meta, schema):
    n = name.replace("hbm:tile.", "")
    if n in DROP:
        return None
    if n in MULTIBLOCKS:
        if meta not in CORE_FACING:
            return S("minecraft:structure_void")
        return base_state(n, MULTIBLOCKS[n](CORE_FACING[meta]))
    if n in RENAME:
        if RENAME[n] is None:
            return S("minecraft:coal_ore")
        extra = {"lit": "false"} if n == "machine_electric_furnace_off" else {}
        base = RENAME[n]
        sch = schema[base]["props"]
        props = {}
        if "facing" in sch:
            props["facing"] = facing_for(meta, sch["facing"])
        props.update(extra)
        return base_state(base, props)
    if n == "concrete_colored":
        color = COLORS[meta]
        return S("hbm:concrete_colored_" + ("silver" if color == "light_gray" else color))
    if n == "concrete_colored_ext":
        ids = ["concrete_colored_ext", "concrete_colored_ext_machine_stripe", "concrete_colored_ext_indigo",
               "concrete_colored_ext_purple", "concrete_colored_ext_pink", "concrete_colored_ext_hazard",
               "concrete_colored_ext_sand", "concrete_colored_ext_bronze"]
        return S("hbm:" + ids[meta])
    if n == "platemetal":
        ids = ["platemetal", "platemetal_black", "platemetal_white", "platemetal_red", "platemetal_green",
               "platemetal_light_gray", "platemetal_blue", "platemetal_purple", "platemetal_cyan",
               "platemetal_pink", "platemetal_lime", "platemetal_yellow", "platemetal_light_blue",
               "platemetal_magenta", "platemetal_orange"]
        return S("hbm:" + ids[meta])
    if n == "lightstone":
        return S("hbm:" + ["lightstone", "lightstone_tile", "lightstone_bricks", "lightstone_bricks_chiseled",
                           "lightstone_chiseled"][meta])
    if n == "dungeon_chain":
        # BlockChain: meta 0 hangs straight down, 2..5 cling to a wall on the +z, -z, +x, -x side. The port names the
        # direction the chain faces, away from its wall.
        return base_state(n, {"facing": {0: "down", 2: "north", 3: "south", 4: "west", 5: "east"}.get(meta, "down")})
    if n == "fence_metal":
        return S("hbm:fence_metal_post" if meta == 1 else "hbm:fence_metal")
    if n not in schema:
        raise Unmapped("hbm:%s:%d (no such block)" % (n, meta))
    return base_state(n, auto_props(n, meta, schema[n]))


def base_state(n, props):
    return ("hbm:" + n, {k: str(v) for k, v in props.items()})


def auto_props(n, meta, info):
    props = info["props"]
    cls = info["class"]
    out = {}
    if not props:
        return out
    if "type" in props and "variant" in props:  # MultiSlab
        out["type"] = "top" if meta & 8 else "bottom"
        v = meta & 7
        out["variant"] = str(v if str(v) in props["variant"] else 0)
        return out
    if set(props) == {"variant"} or cls == "MultiDoubleSlab":
        v = meta & 7
        out["variant"] = str(v if str(v) in props["variant"] else 0)
        return out
    if "shape" in props and "half" in props and "facing" in props:  # stairs
        out["facing"] = STAIR_FACE[meta & 3]
        out["half"] = "top" if meta & 4 else "bottom"
        return out
    if set(props) == {"axis"} or ("axis" in props and len(props) == 1):
        if cls == "BarbedWire":
            out["axis"] = "x" if meta in (4, 5) else "z"
        else:
            out["axis"] = AXIS.get(meta & 12, "y") if "y" in props["axis"] else ("x" if meta & 12 == 4 else "z")
        return out
    if n in FACING_BLOCKS_IGNORE_META:
        return out
    if "facing" in props:
        out["facing"] = facing_for(meta, props["facing"])
        FALLBACK_USED[n] += 1
        return out
    if "rotation" in props:
        out["rotation"] = str(meta & 3) if str(meta & 3) in props["rotation"] else props["rotation"][0]
        return out
    # connection-style properties (panes, walls) and everything else keep their defaults
    FALLBACK_USED[n] += 1
    return out


def validate(name, props, schema):
    if not name.startswith("hbm:"):
        return
    info = schema.get(name[4:])
    if info is None:
        raise Unmapped("unknown block " + name)
    for k, v in props.items():
        if k not in info["props"] or v not in info["props"][k]:
            raise Unmapped("%s: bad property %s=%s (has %s)" % (name, k, v, info["props"]))


# ---------------------------------------------------------------- structure conversion

STRUCTURES = {  # file -> id of the data file
    "vertibird": "vertibird", "crashed-vertibird": "crashed_vertibird", "aircraft_carrier": "aircraft_carrier",
    "oil_rig": "oil_rig", "beached_patrol": "beached_patrol", "lighthouse": "lighthouse", "dish": "dish",
    "water_pump": "water_pump", "dead_dish_small": "dead_dish_small", "desert_shack_1": "desert_shack_1",
    "desert_shack_2": "desert_shack_2", "desert_shack_3": "desert_shack_3", "laboratory": "laboratory",
    "radio_house": "radio_house", "ntmruinsA": "ruins_a", "ntmruinsB": "ruins_b", "ntmruinsC": "ruins_c",
    "ntmruinsD": "ruins_d", "ntmruinsE": "ruins_e", "ntmruinsF": "ruins_f", "ntmruinsG": "ruins_g",
    "ntmruinsH": "ruins_h", "ntmruinsI": "ruins_i", "ntmruinsJ": "ruins_j", "forest_post": "forest_post",
    "forest_chem": "forest_chem", "crashed_plane_1": "crashed_plane_1", "crashed_plane_2": "crashed_plane_2",
    "tower_base": "tower_base", "factory": "factory", "crane_mod": "crane", "broadcasting_tower": "broadcasting_tower",
    "spire": "spire", "altar": "altar", "falloutshelter_house": "falloutshelter_house",
    "abandoned_arcticstation": "abandoned_arcticstation", "military_base": "military_base", "submarine": "submarine",
}


def block_id(old):
    return old.replace("hbm:tile.", "hbm:")


def convert_be(name, nbt, schema):
    """Keeps only the block entity data the port can read: the loot and logic wands."""
    n = name.replace("hbm:tile.", "")
    if n == "wand_loot":
        tag = {
            "block": block_id(nbt.get("block", "hbm:tile.deco_loot")),
            "meta": int_(int(nbt.get("meta", 0))),
            "min": int_(int(nbt.get("min", 0))),
            "max": int_(int(nbt.get("max", 1))),
            "pool": nbt.get("pool", "LOOT_BOOKLET"),
            "rot": float_(float(nbt.get("rot", 0.0))),
            "lockCode": int_(int(nbt.get("lockCode", 0))),
            "lockMod": float_(float(nbt.get("lockMod", 0.0))),
            "cheesable": byte(int(nbt.get("cheesable", 1))),
            "trigger": byte(1),
        }
        tag["block"] = {"hbm:machine_rtg_grey": "hbm:machine_rtg"}.get(tag["block"], tag["block"])
        if tag["block"].startswith("hbm:") and tag["block"][4:] not in schema:
            print("  note: wand_loot target %s is not ported, using deco_loot" % tag["block"])
            tag["block"] = "hbm:deco_loot"
        return tag
    if n == "wand_logic":
        tag = {
            "actionID": nbt.get("actionID", ""),
            "conditionID": nbt.get("conditionID", ""),
            "rotation": int_(int(nbt.get("rotation", 0))),
            "triggerReplace": byte(1),
        }
        if "interactionID" in nbt: tag["interactionID"] = nbt["interactionID"]
        if "disguise" in nbt:
            tag["disguise"] = block_id(nbt["disguise"])
            tag["disguiseMeta"] = int_(int(nbt.get("disguiseMeta", 0)))
        return tag
    return None


def convert(path, out_path, schema, stats):
    src = read_nbt(path)
    palette_in = src["palette"]
    mapped = []
    for p in palette_in:
        name, meta = p["Name"], int(p["Properties"]["meta"])
        if name.startswith("hbm:"):
            r = hbm(name, meta, schema)
        else:
            r = vanilla(name, meta)
        if r is not None:
            validate(r[0], r[1], schema)
        mapped.append(r)
    # doors: the upper half takes facing/open of the lower half below
    positions = {tuple(b["pos"]): b for b in src["blocks"]}
    door_extra = {}
    for b in src["blocks"]:
        name, meta = palette_in[b["state"]]["Name"], int(palette_in[b["state"]]["Properties"]["meta"])
        base = name.replace("hbm:tile.", "")
        if base in ("door_metal", "door_bunker", "door_office") or name == "minecraft:wooden_door":
            x, y, z = b["pos"]
            if meta & 8:
                lower = positions.get((x, y - 1, z))
                lm = int(palette_in[lower["state"]]["Properties"]["meta"]) if lower else 0
                door_extra[(x, y, z)] = (DOOR_FACE[lm & 3], bool(lm & 4), "right" if meta & 1 else "left", True)
            else:
                door_extra[(x, y, z)] = (DOOR_FACE[meta & 3], bool(meta & 4), None, False)
    palette = []
    index = {}

    def state_index(name, props):
        key = (name, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            entry = {"Name": name}
            if props:
                entry["Properties"] = dict(props)
            palette.append(entry)
        return index[key]

    blocks = []
    dropped = collections.Counter()
    for b in src["blocks"]:
        old = palette_in[b["state"]]
        r = mapped[b["state"]]
        if r is None:
            dropped[old["Name"]] += 1
            r = ("minecraft:air", {})
        name, props = r
        pos = tuple(b["pos"])
        if pos in door_extra:
            face, opened, hinge, upper = door_extra[pos]
            props = dict(props, facing=face, open=str(opened).lower())
            if "hinge" in (schema.get(name[4:], {"props": {}})["props"] if name.startswith("hbm:") else {"hinge": 1}):
                props["hinge"] = hinge or "left"
            if name.startswith("hbm:"):
                props.setdefault("powered", "false")
                props["half"] = "upper" if upper else "lower"
            else:
                props.update(hinge=hinge or "left", powered="false", half="upper" if upper else "lower")
            validate(name, props, schema)
        if old["Name"] == "hbm:tile.bobblehead":
            # The original keeps the rotation in the metadata and the figure in the tile entity.
            kind = int(b.get("nbt", {}).get("type", 0)) % len(BOBBLES)
            name, props = "hbm:" + BOBBLES[kind], {"rotation": str(int(old["Properties"]["meta"]) & 15)}
            if name[4:] in schema: validate(name, props, schema)
            entry = {"pos": lst(3, [int_(v) for v in b["pos"]]), "state": int_(state_index(name, props))}
            blocks.append(entry)
            stats[name] += 1
            continue
        if name == "hbm:dungeon_chain":
            # The end cap shows when nothing continues the chain below: another chain of the same kind, or a block.
            x, y, z = b["pos"]
            below = positions.get((x, y - 1, z))
            continues = False
            if below is not None:
                bn, bm = palette_in[below["state"]]["Name"], int(palette_in[below["state"]]["Properties"]["meta"])
                continues = bn == "hbm:tile.dungeon_chain" and bm == int(palette_in[b["state"]]["Properties"]["meta"]) \
                    or (bn not in ("minecraft:air", "hbm:tile.dungeon_chain"))
            props = dict(props, end=str(not continues).lower())
        entry = {"pos": lst(3, [int_(v) for v in b["pos"]]), "state": int_(state_index(name, props))}
        if "nbt" in b and name.startswith("hbm:"):
            be = convert_be(old["Name"], b["nbt"], schema)
            if be is not None:
                entry["nbt"] = be
        blocks.append(entry)
        stats[name] += 1
    for k, v in dropped.items():
        stats["DROPPED " + k] += v
    root = {
        "size": lst(3, [int_(v) for v in src["size"]]),
        "entities": lst(10, []),
        "blocks": lst(10, blocks),
        "palette": lst(10, [{"Name": e["Name"], **({"Properties": e["Properties"]} if "Properties" in e else {})}
                            for e in palette]),
        "DataVersion": int_(3465),
    }
    write_nbt(out_path, root)
    return len(blocks)


def main():
    repo, schema_path = sys.argv[1], sys.argv[2]
    only = set(sys.argv[3:])
    schema = load_schema(schema_path)
    src_dir = os.path.join(repo, "src/main/resources/assets/hbm/structures")
    out_dir = os.path.join(os.environ.get("OUT_ROOT", repo), "port-1.20.1/src/main/resources/data/hbm/structures/ntm")
    total = collections.Counter()
    for stem, out_id in STRUCTURES.items():
        if only and out_id not in only:
            continue
        stats = collections.Counter()
        n = convert(os.path.join(src_dir, stem + ".nbt"), os.path.join(out_dir, out_id + ".nbt"), schema, stats)
        dropped = sum(v for k, v in stats.items() if k.startswith("DROPPED"))
        print("%-26s %6d blocks, %4d dropped" % (out_id, n, dropped))
        total.update(stats)
    print("--- dropped (not placed yet):")
    for k, v in sorted(total.items(), key=lambda kv: -kv[1]):
        if k.startswith("DROPPED"): print("  ", k, v)
    print("--- blocks using the generic facing fallback:", dict(FALLBACK_USED))


if __name__ == "__main__":
    main()
