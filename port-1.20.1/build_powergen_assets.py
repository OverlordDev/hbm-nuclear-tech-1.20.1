"""Assets and language fragments for the powergen slice (combustion engine + turbofan).

Run from the port project root:  python build_powergen_assets.py
"""

import gzip
import io
import json
import os
import shutil
import struct

root = os.getcwd()
assets = os.path.join(root, 'src/main/resources/assets/hbm')
data = os.path.join(root, 'src/main/resources/data/hbm')
orig_assets = os.path.join(root, '..', 'src/main/resources/assets/hbm')
orig_lang = os.path.join(orig_assets, 'lang')
out_merge = os.path.join(root, '..', 'merge', 'powergen')

locales = {
    'de_de': 'de_DE.lang', 'en_us': 'en_US.lang', 'fr_fr': 'fr_FR.lang',
    'it_it': 'it_IT.lang', 'ja_jp': 'ja_JP.lang', 'pl_pl': 'pl_PL.lang',
    'pt_br': 'pt_BR.lang', 'ru_ru': 'ru_RU.lang', 'uk_ua': 'uk_UA.lang',
    'zh_cn': 'zh_CN.lang',
}


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def read_json(path):
    with io.open(path, encoding='utf-8') as f:
        return json.load(f)


# ---------------------------------------------------------------- blockstates
machine_states = {}
for name in ('machine_combustion_engine', 'machine_turbofan'):
    w(os.path.join(assets, 'blockstates', name + '.json'),
      {"variants": {"facing=" + facing: {"model": "hbm:block/" + name}
                    for facing in ('north', 'east', 'south', 'west')}})
for name in ('machine_combustion_engine_part', 'machine_turbofan_part'):
    w(os.path.join(assets, 'blockstates', name + '.json'),
      {"variants": {"": {"model": "minecraft:block/air"}}})

# --------------------------------------------------------------------- models
for name in ('machine_combustion_engine', 'machine_turbofan'):
    w(os.path.join(assets, 'models/block', name + '.json'),
      {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/block_steel"}})
    w(os.path.join(assets, 'models/item', name + '.json'), {"parent": "hbm:block/" + name})

item_textures = ['piston_set_steel', 'piston_set_dura', 'piston_set_desh', 'piston_set_starmetal',
                 'upgrade_afterburn_1', 'upgrade_afterburn_2', 'upgrade_afterburn_3']
for name in item_textures:
    w(os.path.join(assets, 'models/item', name + '.json'),
      {"parent": "minecraft:item/generated", "textures": {"layer0": "hbm:item/" + name}})
    source = os.path.join(orig_assets, 'textures', 'items', name + '.png')
    target = os.path.join(assets, 'textures', 'item', name + '.png')
    os.makedirs(os.path.dirname(target), exist_ok=True)
    shutil.copyfile(source, target)

# --------------------------------------------------------------- textures/gui
gui_files = [('textures/gui/generators/gui_combustion.png', 'textures/gui/generators/gui_combustion.png'),
             ('textures/gui/generators/gui_turbofan.png', 'textures/gui/generators/gui_turbofan.png'),
             ('textures/gui/gauges/small_round.png', 'textures/gui/gauges/small_round.png')]
for source_rel, target_rel in gui_files:
    target = os.path.join(assets, target_rel)
    os.makedirs(os.path.dirname(target), exist_ok=True)
    shutil.copyfile(os.path.join(orig_assets, source_rel), target)

# ---------------------------------------------------------------- loot tables
for name in ('machine_combustion_engine', 'machine_turbofan'):
    w(os.path.join(data, 'loot_tables/blocks', name + '.json'),
      {"type": "minecraft:block", "pools": [{"rolls": 1,
        "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# ------------------------------------------------------------------ block tags
mineable = ['machine_combustion_engine', 'machine_combustion_engine_part',
            'machine_turbofan', 'machine_turbofan_part']
w(os.path.join(data, 'tags/blocks/powergen_mineable.json'),
  {"replace": False, "values": ['hbm:' + name for name in mineable]})

pickaxe_path = os.path.join(root, 'src/main/resources/data/minecraft/tags/blocks/mineable/pickaxe.json')
pickaxe = read_json(pickaxe_path)
values = pickaxe.setdefault('values', [])
if '#hbm:powergen_mineable' not in values:
    values.append('#hbm:powergen_mineable')
with io.open(pickaxe_path, 'w', encoding='utf-8', newline='\n') as f:
    json.dump(pickaxe, f, indent=2)
    f.write('\n')

# ------------------------------------------------------------------- template
# 17 x 10 x 17 all-air structure; the core sits at relative (8, 2, 8), which leaves room for the
# 7 x 3 x 3 turbofan and the 6 x 2 x 2 combustion engine in every facing.
def be(name, tag_id, payload):
    name_b = name.encode('utf-8')
    return bytes([tag_id]) + struct.pack('>H', len(name_b)) + name_b + payload


def t_int(name, value):
    return be(name, 3, struct.pack('>i', value))


def t_string(name, value):
    b = value.encode('utf-8')
    return be(name, 8, struct.pack('>H', len(b)) + b)


def t_list_int(name, values):
    inner = b''.join(struct.pack('>i', v) for v in values)
    return be(name, 9, bytes([3]) + struct.pack('>i', len(values)) + inner)


def t_list_compound(name, payloads):
    return be(name, 9, bytes([10]) + struct.pack('>i', len(payloads)) + b''.join(payloads))


def t_list_empty(name):
    return be(name, 9, bytes([0]) + struct.pack('>i', 0))


def t_compound(name, payload):
    return be(name, 10, payload + b'\x00')


palette = t_string('Name', 'minecraft:air') + b'\x00'
payload = t_int('DataVersion', 3465)
payload += t_list_int('size', [17, 10, 17])
payload += t_list_compound('palette', [palette])
payload += t_list_empty('blocks')
payload += t_list_empty('entities')
root_tag = t_compound('', payload)
out = os.path.join(data, 'structures/powergen_layout.nbt')
os.makedirs(os.path.dirname(out), exist_ok=True)
with gzip.open(out, 'wb') as f:
    f.write(root_tag)
print('template bytes', len(root_tag), '->', out)

# ----------------------------------------------------------------------- lang
def parse_lang(path):
    values = {}
    with io.open(path, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#') or '=' not in line:
                continue
            key, value = line.split('=', 1)
            values[key.strip()] = value.strip()
    return values


def fragment(values, en):
    out = {}

    def put(target, key):
        value = values.get(key, en.get(key))
        if value is not None:
            out[target] = value.replace('%%', '%')

    put('block.hbm.machine_combustion_engine', 'tile.machine_combustion_engine.name')
    put('block.hbm.machine_turbofan', 'tile.machine_turbofan.name')
    # The original combustion engine GUI draws no title and has no container lang key; the port
    # uses the block name so the menu list is readable.
    out['container.hbm.combustionEngine'] = values.get('tile.machine_combustion_engine.name',
                                                       en.get('tile.machine_combustion_engine.name'))
    put('container.hbm.machineTurbofan', 'container.machineTurbofan')
    for piston in ('steel', 'dura', 'desh', 'starmetal'):
        put('item.hbm.piston_set_' + piston, 'item.piston_set_' + piston + '.name')
    for tier in (1, 2, 3):
        put('item.hbm.upgrade_afterburn_' + str(tier), 'item.upgrade_afterburn_' + str(tier) + '.name')
    return {k: v for k, v in out.items() if v is not None}


en = parse_lang(os.path.join(orig_lang, locales['en_us']))
os.makedirs(out_merge, exist_ok=True)
for code, name in locales.items():
    values = parse_lang(os.path.join(orig_lang, name))
    out = fragment(values, en)
    path = os.path.join(out_merge, 'lang_' + code + '.json')
    with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(code, len(out), 'keys')

print('powergen assets written')
