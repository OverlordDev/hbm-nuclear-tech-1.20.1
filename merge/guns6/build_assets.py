import io
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', 'port-1.20.1'))
ITEM_MODELS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'hbm', 'models', 'item')

AMMO = ['ammo_capacitor', 'ammo_capacitor_overcharge', 'ammo_capacitor_ir']
GUNS = ['gun_tesla_cannon', 'gun_laser_pistol', 'gun_laser_pistol_pew_pew',
        'gun_laser_pistol_morning_glory', 'gun_lasrifle']

for name in AMMO:
    data = {"parent": "minecraft:item/generated",
            "textures": {"layer0": "hbm:item/" + name}}
    with io.open(os.path.join(ITEM_MODELS, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')

for name in GUNS:
    data = {"parent": "minecraft:item/generated",
            "textures": {"layer0": "hbm:item/gun_darter"}}
    with io.open(os.path.join(ITEM_MODELS, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')

print('wrote', len(AMMO) + len(GUNS), 'item models')
