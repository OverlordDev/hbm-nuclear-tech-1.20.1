import io
import json
import os
import shutil

root = os.path.dirname(os.path.abspath(__file__))
assets = os.path.join(root, 'src', 'main', 'resources', 'assets', 'hbm')
data = os.path.join(root, 'src', 'main', 'resources', 'data')
original = os.path.join(os.path.dirname(root), 'src', 'main', 'resources', 'assets', 'hbm')

os.makedirs(os.path.join(assets, 'textures', 'block'), exist_ok=True)
os.makedirs(os.path.join(assets, 'textures', 'gui', 'processing'), exist_ok=True)
os.makedirs(os.path.join(assets, 'blockstates'), exist_ok=True)
os.makedirs(os.path.join(assets, 'models', 'block'), exist_ok=True)
os.makedirs(os.path.join(assets, 'models', 'item'), exist_ok=True)
os.makedirs(os.path.join(data, 'hbm', 'loot_tables', 'blocks'), exist_ok=True)
os.makedirs(os.path.join(data, 'hbm', 'tags', 'blocks'), exist_ok=True)

shutil.copyfile(os.path.join(original, 'textures', 'blocks', 'machine_forcefield.png'),
                os.path.join(assets, 'textures', 'block', 'machine_forcefield.png'))
shutil.copyfile(os.path.join(original, 'textures', 'gui', 'gui_field.png'),
                os.path.join(assets, 'textures', 'gui', 'gui_field.png'))
shutil.copyfile(os.path.join(original, 'textures', 'gui', 'processing', 'gui_annihilator.png'),
                os.path.join(assets, 'textures', 'gui', 'processing', 'gui_annihilator.png'))

def write_json(path, obj):
    with io.open(path, 'w', encoding='utf-8', newline='\n') as handle:
        json.dump(obj, handle, ensure_ascii=False, indent=2)
        handle.write('\n')

write_json(os.path.join(assets, 'blockstates', 'machine_annihilator.json'), {
    'variants': {
        'facing=north': {'model': 'hbm:block/machine_annihilator'},
        'facing=east': {'model': 'hbm:block/machine_annihilator'},
        'facing=south': {'model': 'hbm:block/machine_annihilator'},
        'facing=west': {'model': 'hbm:block/machine_annihilator'},
    }
})
write_json(os.path.join(assets, 'blockstates', 'machine_annihilator_part.json'), {
    'variants': {'': {'model': 'minecraft:block/air'}}
})
write_json(os.path.join(assets, 'blockstates', 'machine_forcefield.json'), {
    'variants': {'': {'model': 'hbm:block/machine_forcefield'}}
})
write_json(os.path.join(assets, 'models', 'block', 'machine_annihilator.json'), {
    'parent': 'minecraft:block/cube_all',
    'textures': {'all': 'hbm:block/block_steel'}
})
write_json(os.path.join(assets, 'models', 'block', 'machine_forcefield.json'), {
    'parent': 'minecraft:block/cube_all',
    'textures': {'all': 'hbm:block/machine_forcefield'}
})
write_json(os.path.join(assets, 'models', 'item', 'machine_annihilator.json'), {
    'parent': 'hbm:block/machine_annihilator'
})
write_json(os.path.join(assets, 'models', 'item', 'machine_forcefield.json'), {
    'parent': 'hbm:block/machine_forcefield'
})

def self_drop(name):
    return {
        'type': 'minecraft:block',
        'pools': [{
            'rolls': 1,
            'entries': [{'type': 'minecraft:item', 'name': 'hbm:' + name}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}],
        }],
    }

write_json(os.path.join(data, 'hbm', 'loot_tables', 'blocks', 'machine_annihilator.json'),
           self_drop('machine_annihilator'))
write_json(os.path.join(data, 'hbm', 'loot_tables', 'blocks', 'machine_forcefield.json'),
           self_drop('machine_forcefield'))
write_json(os.path.join(data, 'hbm', 'tags', 'blocks', 'annihilator_mineable.json'), {
    'replace': False,
    'values': ['hbm:machine_annihilator', 'hbm:machine_annihilator_part', 'hbm:machine_forcefield'],
})
print('assets written')
