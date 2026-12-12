import os, json, io, gzip, struct

root = os.getcwd()
assets = os.path.join(root, 'src/main/resources/assets/hbm')
data = os.path.join(root, 'src/main/resources/data/hbm')


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


plain = ['pwr_casing', 'pwr_fuel', 'pwr_control', 'pwr_channel', 'pwr_heatex',
         'pwr_heatsink', 'pwr_neutron_source', 'pwr_reflector', 'pwr_port']
for name in plain:
    w(os.path.join(assets, 'blockstates', name + '.json'),
      {"variants": {"": {"model": "hbm:block/" + name}}})
w(os.path.join(assets, 'blockstates', 'pwr_block.json'),
  {"variants": {"port=false": {"model": "hbm:block/pwr_block"},
                "port=true": {"model": "hbm:block/pwr_block_port"}}})
w(os.path.join(assets, 'blockstates', 'pwr_controller.json'),
  {"variants": {
      "facing=north": {"model": "hbm:block/pwr_controller"},
      "facing=east": {"model": "hbm:block/pwr_controller", "y": 90},
      "facing=south": {"model": "hbm:block/pwr_controller", "y": 180},
      "facing=west": {"model": "hbm:block/pwr_controller", "y": 270}}})

for name, tex in [('pwr_casing', 'pwr_casing'), ('pwr_heatex', 'pwr_heatex'),
                  ('pwr_heatsink', 'pwr_heatsink'), ('pwr_neutron_source', 'pwr_neutron_source'),
                  ('pwr_reflector', 'pwr_reflector'), ('pwr_port', 'pwr_port'),
                  ('pwr_block', 'pwr_block'), ('pwr_block_port', 'pwr_casing_port')]:
    w(os.path.join(assets, 'models/block', name + '.json'),
      {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/" + tex}})
for name, side, end in [('pwr_fuel', 'pwr_fuel_side', 'pwr_fuel_top'),
                        ('pwr_control', 'pwr_control_side', 'pwr_control_top'),
                        ('pwr_channel', 'pwr_channel_side', 'pwr_channel_top')]:
    w(os.path.join(assets, 'models/block', name + '.json'),
      {"parent": "minecraft:block/cube_column",
       "textures": {"end": "hbm:block/" + end, "side": "hbm:block/" + side}})
blank = "hbm:block/pwr_casing_blank"
w(os.path.join(assets, 'models/block', 'pwr_controller.json'),
  {"parent": "minecraft:block/cube",
   "textures": {"particle": blank, "down": blank, "up": blank,
                "north": "hbm:block/pwr_controller", "south": blank,
                "west": blank, "east": blank}})

for name in plain + ['pwr_controller']:
    w(os.path.join(assets, 'models/item', name + '.json'),
      {"parent": "hbm:block/" + name})

for name in plain + ['pwr_controller']:
    w(os.path.join(data, 'loot_tables/blocks', name + '.json'),
      {"type": "minecraft:block", "pools": [{"rolls": 1,
        "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

tag_path = os.path.join(root, 'src/main/resources/data/minecraft/tags/blocks/mineable/pickaxe.json')
with io.open(tag_path, encoding='utf-8') as f:
    tag = json.load(f)
values = tag.setdefault('values', [])
for name in plain + ['pwr_controller', 'pwr_block']:
    key = 'hbm:' + name
    if key not in values:
        values.append(key)
with io.open(tag_path, 'w', encoding='utf-8', newline='\n') as f:
    json.dump(tag, f, indent=2)
    f.write('\n')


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
payload += t_list_int('size', [9, 7, 9])
payload += t_list_compound('palette', [palette])
payload += t_list_empty('blocks')
payload += t_list_empty('entities')
root_tag = t_compound('', payload)

out = os.path.join(data, 'structures/pwr_layout.nbt')
os.makedirs(os.path.dirname(out), exist_ok=True)
with gzip.open(out, 'wb') as f:
    f.write(root_tag)
print('template bytes', len(root_tag), '->', out)
print('assets written')
