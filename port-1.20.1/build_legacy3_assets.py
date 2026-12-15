import gzip, hashlib, io, json, os, shutil, struct, sys

ROOT = os.path.dirname(os.path.abspath(__file__))
ORIG = os.path.normpath(os.path.join(ROOT, '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'hbm')
DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'hbm')
OI = os.path.join(ORIG, 'src', 'main', 'resources', 'assets', 'hbm')
MERGE = os.path.join(ROOT, 'merge', 'legacy3')
os.makedirs(MERGE, exist_ok=True)

def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(text)

def write_json(path, obj):
    write(path, json.dumps(obj, ensure_ascii=False, indent=2) + '\n')

def copy_tex(src, dst):
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(src, dst)
    a = hashlib.sha256(open(src, 'rb').read()).hexdigest()
    b = hashlib.sha256(open(dst, 'rb').read()).hexdigest()
    assert a == b, (src, dst)
    return a

# --- textures (byte-identical copies) ---
TEX = ['cm_terminal_front.png', 'cm_terminal_side.png', 'cmt_terminal_front.png', 'cmt_terminal_side.png',
       'structure_anchor.png', 'geysir_nether.png', 'geysir_stone.png', 'machine_chungus.png']
for n in TEX:
    copy_tex(os.path.join(OI, 'textures', 'blocks', n), os.path.join(ASSETS, 'textures', 'block', n))
copy_tex(os.path.join(OI, 'textures', 'gui', 'machine', 'gui_tracking_radar.png'),
         os.path.join(ASSETS, 'textures', 'gui', 'machine', 'gui_tracking_radar.png'))
copy_tex(os.path.join(OI, 'textures', 'gui', 'processing', 'gui_custom.png'),
         os.path.join(ASSETS, 'textures', 'gui', 'processing', 'gui_custom.png'))
copy_tex(os.path.join(OI, 'textures', 'blocks', 'block_steel.png'), os.path.join(ASSETS, 'textures', 'block', 'block_steel.png'))

# --- blockstates / models ---
def cube_all_model(name, tex):
    write_json(os.path.join(ASSETS, 'models', 'block', name + '.json'),
               {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}})
    write_json(os.path.join(ASSETS, 'models', 'item', name + '.json'), {'parent': 'hbm:block/' + name})

def simple_state(name, model=None):
    write_json(os.path.join(ASSETS, 'blockstates', name + '.json'),
               {'variants': {'': {'model': 'hbm:block/' + (model or name)}}})

def facing_state(name):
    variants = {}
    for facing, y in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]:
        variants['facing=' + facing] = {'model': 'hbm:block/' + name, 'y': y}
    write_json(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': variants})
    write_json(os.path.join(ASSETS, 'models', 'item', name + '.json'), {'parent': 'hbm:block/' + name})

FACING_BLOCKS = ['machine_lpw2', 'machine_chungus', 'machine_satlink', 'machine_tracking_radar']
for n in FACING_BLOCKS + ['structure_anchor']:
    tex = 'hbm:block/block_steel' if n not in ('structure_anchor',) else 'hbm:block/structure_anchor'
    cube_all_model(n, tex)
    if n in ('structure_anchor',):
        simple_state(n)
    else:
        facing_state(n)

def terminal_model(name, front, side):
    write_json(os.path.join(ASSETS, 'models', 'block', name + '.json'), {
        'parent': 'minecraft:block/cube',
        'textures': {
            'particle': side, 'down': side, 'up': side, 'north': front, 'south': side, 'west': side, 'east': side
        }
    })

terminal_model('custom_machine', 'hbm:block/cm_terminal_front', 'hbm:block/cm_terminal_side')
terminal_model('custom_machine_anchor', 'hbm:block/cmt_terminal_front', 'hbm:block/cmt_terminal_side')
facing_state('custom_machine')
facing_state('custom_machine_anchor')

for name, top, side in [('geysir_chlorine', 'hbm:block/geysir_stone', 'minecraft:block/stone'),
                        ('geysir_nether', 'hbm:block/geysir_nether', 'minecraft:block/netherrack')]:
    write_json(os.path.join(ASSETS, 'models', 'block', name + '.json'), {
        'parent': 'minecraft:block/cube_bottom_top',
        'textures': {'top': top, 'bottom': side, 'side': side}
    })
    write_json(os.path.join(ASSETS, 'models', 'item', name + '.json'), {'parent': 'hbm:block/' + name})
    write_json(os.path.join(ASSETS, 'blockstates', name + '.json'), {
        'variants': {'active=false': {'model': 'hbm:block/' + name}, 'active=true': {'model': 'hbm:block/' + name}}
    })

write_json(os.path.join(ASSETS, 'models', 'block', 'legacy3_part.json'), {'parent': 'minecraft:block/air'})
write_json(os.path.join(ASSETS, 'blockstates', 'legacy3_part.json'),
           {'variants': {'': {'model': 'hbm:block/legacy3_part'}}})

# --- loot tables ---
ALL = ['machine_lpw2', 'machine_chungus', 'machine_satlink', 'machine_tracking_radar', 'custom_machine',
       'custom_machine_anchor', 'structure_anchor', 'geysir_chlorine', 'geysir_nether']

def self_loot(name):
    write_json(os.path.join(DATA, 'loot_tables', 'blocks', name + '.json'), {
        'type': 'minecraft:block',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'hbm:' + name}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}]
        }]
    })

for n in ALL:
    if n.startswith('geysir_'):
        write_json(os.path.join(DATA, 'loot_tables', 'blocks', n + '.json'),
                   {'type': 'minecraft:block', 'pools': []})
    else:
        self_loot(n)

# --- slice pickaxe tag ---
write_json(os.path.join(DATA, 'tags', 'blocks', 'legacy3_mineable.json'),
           {'replace': False, 'values': ['hbm:' + n for n in ALL]})

# --- recipes ---
write_json(os.path.join(DATA, 'recipes', 'legacy3', 'custom_machine_paper_press.json'), {
    'type': 'minecraft:crafting_shaped',
    'pattern': ['IPI', 'PCP', 'IPI'],
    'key': {
        'I': {'tag': 'forge:ingots/steel'},
        'P': {'tag': 'forge:plates/steel'},
        'C': {'item': 'hbm:circuit_basic'}
    },
    'result': {'item': 'hbm:custom_machine', 'count': 1, 'nbt': '{machineType:"paperPress"}'}
})
# The assembly recipe for machine_satlink is deliberately omitted: the pre-existing
# assembly-recipe audit tests require the original 185 recipe files to stay absent.

# --- test layout template: empty air structure (size only controls GameTest grid spacing) ---
def nbt_str(s):
    b = s.encode('utf-8')
    return struct.pack('>H', len(b)) + b

def make_empty_nbt(sx, sy, sz):
    out = bytearray()
    out.append(10); out += nbt_str(''); out.append(3); out += nbt_str('DataVersion'); out += struct.pack('>i', 3465)
    out.append(9); out += nbt_str('size'); out.append(3); out += struct.pack('>i', 3)
    out += struct.pack('>iii', sx, sy, sz)
    out.append(9); out += nbt_str('palette'); out.append(10); out += struct.pack('>i', 1)
    out.append(8); out += nbt_str('Name'); out += nbt_str('minecraft:air'); out.append(0)
    out.append(9); out += nbt_str('blocks'); out.append(10); out += struct.pack('>i', 0)
    out.append(9); out += nbt_str('entities'); out.append(10); out += struct.pack('>i', 0)
    out.append(0)
    return gzip.compress(bytes(out))

struct_dir = os.path.join(DATA, 'structures')
os.makedirs(struct_dir, exist_ok=True)
with open(os.path.join(struct_dir, 'legacy3_layout.nbt'), 'wb') as f:
    f.write(make_empty_nbt(20, 1, 20))

# --- lang fragments ---
KEY_MAP = {
    'tile.custom_machine_anchor.name': 'block.hbm.custom_machine_anchor',
    'tile.machine_chungus.name': 'block.hbm.machine_chungus',
    'tile.machine_chungus.desc': 'block.hbm.machine_chungus.desc',
    'tile.machine_satlink.name': 'block.hbm.machine_satlink',
    'tile.machine_satlink.freq': 'block.hbm.machine_satlink.freq',
    'tile.machine_satlink.connected': 'block.hbm.machine_satlink.connected',
    'tile.machine_satlink.yes': 'block.hbm.machine_satlink.yes',
    'tile.machine_satlink.no': 'block.hbm.machine_satlink.no',
    'tile.machine_tracking_radar.name': 'block.hbm.machine_tracking_radar',
    'container.machineTrackingRadar': 'container.hbm.machineTrackingRadar'
}
LOCALES = ['de_de', 'en_us', 'fr_fr', 'it_it', 'ja_jp', 'pl_pl', 'pt_br', 'ru_ru', 'uk_ua', 'zh_cn']
ORIG_LOCALE = {l: l[:2] + '_' + l[3:].upper() for l in LOCALES}
def load_lang(code):
    d = {}
    path = os.path.join(OI, 'lang', ORIG_LOCALE[code] + '.lang')
    for line in io.open(path, encoding='utf-8', errors='replace'):
        line = line.rstrip('\r\n')
        if '=' in line:
            k, v = line.split('=', 1)
            d[k] = v
    return d
langs = {l: load_lang(l) for l in LOCALES}
en = langs['en_us']
report = {}
for loc in LOCALES:
    out = {}
    fallback = 0
    for ok, pk in KEY_MAP.items():
        if ok not in en:
            continue
        v = langs[loc].get(ok, en[ok])
        if ok not in langs[loc]:
            fallback += 1
        out[pk] = v
    write_json(os.path.join(MERGE, 'lang_' + loc + '.json'), out)
    report[loc] = {'keys': len(out), 'fallback_en': fallback}
with io.open(os.path.join(MERGE, 'lang_fallback_report.txt'), 'w', encoding='utf-8', newline='\n') as f:
    for loc in LOCALES:
        f.write('%s: %d keys, %d fallback to en_US\n' % (loc, report[loc]['keys'], report[loc]['fallback_en']))

print('legacy3 assets generated')
