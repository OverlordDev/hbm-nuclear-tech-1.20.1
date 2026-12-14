import json, os, shutil

res = 'src/main/resources'
assets = os.path.join(res, 'assets/hbm')
data = os.path.join(res, 'data')

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')

def blockstate_facing(name):
    return {"variants": {d: {"model": "hbm:block/" + name} for d in ("north", "east", "south", "west")}}

def blockstate_plain(name):
    return {"variants": {"": {"model": "hbm:block/" + name}}}

def cube_all(name, texture):
    return {"parent": "minecraft:block/cube_all", "textures": {"all": texture}}

def item_model(name):
    return {"parent": "hbm:block/" + name}

def loot(name):
    return {"type": "minecraft:block", "pools": [{
        "rolls": 1,
        "entries": [{"type": "minecraft:item", "name": "hbm:" + name}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]
    }]}

write_json(assets + '/blockstates/machine_industrial_boiler.json', blockstate_facing('machine_industrial_boiler'))
write_json(assets + '/blockstates/machine_industrial_boiler_part.json', {"variants": {"": {"model": "minecraft:block/air"}}})
write_json(assets + '/blockstates/machine_industrial_generator.json', blockstate_plain('machine_industrial_generator'))
write_json(assets + '/blockstates/machine_hydrotreater.json', blockstate_facing('machine_hydrotreater'))
write_json(assets + '/blockstates/machine_hydrotreater_part.json', {"variants": {"": {"model": "minecraft:block/air"}}})

write_json(assets + '/models/block/machine_industrial_boiler.json', cube_all('machine_industrial_boiler', 'hbm:block/block_steel'))
write_json(assets + '/models/block/machine_industrial_generator.json', cube_all('machine_industrial_generator', 'minecraft:block/gold_block'))
write_json(assets + '/models/block/machine_hydrotreater.json', cube_all('machine_hydrotreater', 'hbm:block/block_steel'))

write_json(assets + '/models/item/machine_industrial_boiler.json', item_model('machine_industrial_boiler'))
write_json(assets + '/models/item/machine_industrial_generator.json', item_model('machine_industrial_generator'))
write_json(assets + '/models/item/machine_hydrotreater.json', item_model('machine_hydrotreater'))

for name in ('machine_industrial_boiler', 'machine_industrial_generator', 'machine_hydrotreater'):
    write_json(data + '/hbm/loot_tables/blocks/' + name + '.json', loot(name))

write_json(data + '/hbm/tags/blocks/industrial_mineable.json', {"replace": False, "values": [
    "hbm:machine_industrial_boiler",
    "hbm:machine_industrial_boiler_part",
    "hbm:machine_industrial_generator",
    "hbm:machine_hydrotreater",
    "hbm:machine_hydrotreater_part",
]})

os.makedirs(assets + '/textures/gui/processing', exist_ok=True)
src = r'..\src\main\resources\assets\hbm\textures\gui\processing\gui_hydrotreater.png'
dst = assets + '/textures/gui/processing/gui_hydrotreater.png'
shutil.copyfile(src, dst)
print('ok', os.path.getsize(dst))
