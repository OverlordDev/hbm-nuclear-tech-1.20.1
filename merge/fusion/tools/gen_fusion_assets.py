# Generates the fusion slice blockstates, models, item models, loot tables, block tag and textures.
# Run from the worktree root: python merge/fusion/tools/gen_fusion_assets.py
import io
import os
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
PORT = os.path.join(WORKTREE, 'port-1.20.1')
ASSETS = os.path.join(PORT, 'src', 'main', 'resources', 'assets', 'hbm')
DATA = os.path.join(PORT, 'src', 'main', 'resources', 'data', 'hbm')
ORIGINAL = os.path.join(WORKTREE, 'src', 'main', 'resources', 'assets', 'hbm', 'textures')


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, 'w', encoding='utf-8', newline='\n') as handle:
        handle.write(text)


def cube_all(model, texture):
    write(os.path.join(ASSETS, 'models', 'block', model + '.json'),
          '{\n  "parent": "minecraft:block/cube_all",\n  "textures": {\n    "all": "hbm:block/%s"\n  }\n}\n' % texture)


def blockstate(name, variants):
    write(os.path.join(ASSETS, 'blockstates', name + '.json'),
          '{\n  "variants": {\n' + ',\n'.join('    "%s": %s' % (key, value) for key, value in variants) + '\n  }\n}\n')


def item_model(name, parent, overrides=None):
    if overrides is None:
        write(os.path.join(ASSETS, 'models', 'item', name + '.json'),
              '{\n  "parent": "%s"\n}\n' % parent)
    else:
        write(os.path.join(ASSETS, 'models', 'item', name + '.json'),
              '{\n  "parent": "%s",\n  "overrides": [\n%s\n  ]\n}\n' % (parent, ',\n'.join('    ' + o for o in overrides)))


def loot(name):
    write(os.path.join(DATA, 'loot_tables', 'blocks', name + '.json'),
          '{\n  "type": "minecraft:block",\n  "pools": [\n    {\n      "rolls": 1,\n'
          '      "entries": [\n        {\n          "type": "minecraft:item",\n          "name": "hbm:%s"\n        }\n      ],\n'
          '      "conditions": [\n        {\n          "condition": "minecraft:survives_explosion"\n        }\n      ]\n    }\n  ]\n}\n' % name)


# --- block models -----------------------------------------------------------
cube_all('fusion_torus', 'block_steel')
cube_all('fusion_component', 'fusion_component')
cube_all('fusion_component_bscco_welded', 'fusion_component_bscco_welded')
cube_all('fusion_component_blanket', 'fusion_component_blanket')
cube_all('fusion_component_motor', 'fusion_component_motor')
cube_all('struct_torus_core', 'struct_torus_core')
cube_all('fusion_klystron', 'block_steel')
cube_all('fusion_klystron_creative', 'block_steel')

write(os.path.join(ASSETS, 'models', 'block', 'fusion_hatch.json'),
      '{\n  "parent": "minecraft:block/orientable_with_bottom",\n  "textures": {\n'
      '    "front": "hbm:block/fusion_hatch",\n    "side": "hbm:block/fusion_heater_side",\n'
      '    "top": "hbm:block/block_tungsten",\n    "bottom": "hbm:block/block_tungsten"\n  }\n}\n')

# --- blockstates ------------------------------------------------------------
blockstate('fusion_component', [
    ('variant=0', '{"model": "hbm:block/fusion_component"}'),
    ('variant=1', '{"model": "hbm:block/fusion_component_bscco_welded"}'),
    ('variant=2', '{"model": "hbm:block/fusion_component_blanket"}'),
    ('variant=3', '{"model": "hbm:block/fusion_component_motor"}'),
])
blockstate('fusion_torus', [('', '{"model": "hbm:block/fusion_torus"}')])
blockstate('fusion_torus_part', [
    ('variant=0', '{"model": "hbm:block/fusion_component_bscco_welded"}'),
    ('variant=1', '{"model": "hbm:block/fusion_component_blanket"}'),
    ('variant=2', '{"model": "hbm:block/fusion_component_motor"}'),
])
for name in ('fusion_klystron', 'fusion_klystron_creative'):
    blockstate(name, [
        ('facing=north', '{"model": "hbm:block/%s"}' % name),
        ('facing=east', '{"model": "hbm:block/%s", "y": 90}' % name),
        ('facing=south', '{"model": "hbm:block/%s", "y": 180}' % name),
        ('facing=west', '{"model": "hbm:block/%s", "y": 270}' % name),
    ])
blockstate('fusion_hatch', [
    ('facing=north', '{"model": "hbm:block/fusion_hatch"}'),
    ('facing=east', '{"model": "hbm:block/fusion_hatch", "y": 90}'),
    ('facing=south', '{"model": "hbm:block/fusion_hatch", "y": 180}'),
    ('facing=west', '{"model": "hbm:block/fusion_hatch", "y": 270}'),
])
blockstate('struct_torus_core', [('', '{"model": "hbm:block/struct_torus_core"}')])

# --- item models ------------------------------------------------------------
item_model('fusion_component', 'hbm:block/fusion_component', [
    '{"predicate": {"custom_model_data": 1}, "model": "hbm:item/fusion_component_bscco_welded"}',
    '{"predicate": {"custom_model_data": 2}, "model": "hbm:item/fusion_component_blanket"}',
    '{"predicate": {"custom_model_data": 3}, "model": "hbm:item/fusion_component_motor"}',
])
item_model('fusion_component_bscco_welded', 'hbm:block/fusion_component_bscco_welded')
item_model('fusion_component_blanket', 'hbm:block/fusion_component_blanket')
item_model('fusion_component_motor', 'hbm:block/fusion_component_motor')
for name in ('fusion_torus', 'fusion_klystron', 'fusion_klystron_creative', 'fusion_hatch', 'struct_torus_core'):
    item_model(name, 'hbm:block/' + name)
write(os.path.join(ASSETS, 'models', 'item', 'pellet_charged.json'),
      '{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "hbm:item/pellet_charged"\n  }\n}\n')

# --- loot tables ------------------------------------------------------------
for name in ('fusion_torus', 'fusion_klystron', 'fusion_klystron_creative', 'fusion_hatch', 'struct_torus_core'):
    loot(name)

# --- block tag --------------------------------------------------------------
write(os.path.join(DATA, 'tags', 'blocks', 'fusion_mineable.json'),
      '{\n  "replace": false,\n  "values": [\n'
      '    "hbm:fusion_component",\n    "hbm:fusion_torus",\n    "hbm:fusion_torus_part",\n'
      '    "hbm:fusion_klystron",\n    "hbm:fusion_klystron_creative",\n    "hbm:fusion_hatch",\n'
      '    "hbm:struct_torus_core"\n  ]\n}\n')

# --- textures ---------------------------------------------------------------
copies = {
    'blocks/fusion_component.png': 'block/fusion_component.png',
    'blocks/fusion_component.bscco_welded.png': 'block/fusion_component_bscco_welded.png',
    'blocks/fusion_component.blanket.png': 'block/fusion_component_blanket.png',
    'blocks/fusion_component.motor.png': 'block/fusion_component_motor.png',
    'blocks/fusion_hatch.png': 'block/fusion_hatch.png',
    'blocks/fusion_heater_side.png': 'block/fusion_heater_side.png',
    'blocks/struct_torus_core.png': 'block/struct_torus_core.png',
    'items/pellets_charged.png': 'item/pellet_charged.png',
    'gui/reactors/gui_fusion_torus.png': 'gui/reactors/gui_fusion_torus.png',
    'gui/reactors/gui_fusion_klystron.png': 'gui/reactors/gui_fusion_klystron.png',
}
for source, target in copies.items():
    src = os.path.join(ORIGINAL, source.replace('/', os.sep))
    dst = os.path.join(ASSETS, 'textures', target.replace('/', os.sep))
    if not os.path.exists(src):
        raise SystemExit('missing source texture ' + src)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(src, dst)

print('fusion assets written')
