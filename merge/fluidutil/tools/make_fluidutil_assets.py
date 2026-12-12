import json
import os
import shutil

root = 'port-1.20.1/src/main/resources'
assets = root + '/assets/hbm'
data = root + '/data/hbm'


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


facing_variants = {
    "facing=north": {"model": None},
    "facing=east": {"model": None, "y": 90},
    "facing=south": {"model": None, "y": 180},
    "facing=west": {"model": None, "y": 270},
}

for name in ['pump_steam', 'pump_electric', 'machine_compressor', 'machine_compressor_compact']:
    variants = {k: dict(v) for k, v in facing_variants.items()}
    for v in variants.values():
        v['model'] = 'hbm:block/' + name
    write_json(assets + '/blockstates/' + name + '.json', {"variants": variants})

write_json(assets + '/blockstates/fluidutil_part.json',
           {"multipart": [{"apply": {"model": "hbm:block/fluidutil_part"}}]})

textures = {
    'pump_steam': 'block_copper',
    'pump_electric': 'block_steel',
    'machine_compressor': 'block_steel_machine',
    'machine_compressor_compact': 'block_steel_machine',
}
for name, tex in textures.items():
    write_json(assets + '/models/block/' + name + '.json',
               {"parent": "minecraft:block/cube_all", "textures": {"all": "hbm:block/" + tex}})
    write_json(assets + '/models/item/' + name + '.json', {"parent": "hbm:block/" + name})

write_json(assets + '/models/block/fluidutil_part.json', {"parent": "minecraft:block/air"})

for name in textures:
    write_json(data + '/loot_tables/blocks/' + name + '.json', {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1,
            "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]
        }]
    })

os.makedirs(assets + '/textures/gui/processing', exist_ok=True)
shutil.copyfile('src/main/resources/assets/hbm/textures/gui/processing/gui_compressor.png',
                assets + '/textures/gui/processing/gui_compressor.png')

# Slice-local pickaxe tag for the merge; the shared minecraft tag is intentionally not edited.
write_json(data + '/tags/blocks/fluidutil_pickaxe.json', {
    "replace": False,
    "values": ["hbm:pump_steam", "hbm:pump_electric", "hbm:machine_compressor", "hbm:machine_compressor_compact"]
})
print('resources written')
