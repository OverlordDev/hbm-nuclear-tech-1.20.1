import json
import os
import shutil

SRC = '../src/main/resources/assets/hbm/textures/items'
DST = 'src/main/resources/assets/hbm/textures/item'
MODELS = 'src/main/resources/assets/hbm/models/item'
RECIPES = 'src/main/resources/data/hbm/recipes'

items = ['screwdriver', 'screwdriver_desh', 'hand_drill', 'hand_drill_desh', 'blowtorch',
         'acetylene_torch', 'chainsaw']

for name in items:
    src = os.path.join(SRC, name + '.png')
    dst = os.path.join(DST, name + '.png')
    shutil.copyfile(src, dst)
    with open(os.path.join(MODELS, name + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump({
            'parent': 'minecraft:item/generated',
            'textures': {'layer0': 'hbm:item/' + name}
        }, f, indent=2)
        f.write('\n')

recipes = {
    # ToolRecipes: "  I", " I ", "S  " with iron ingots and a steel ingot.
    'screwdriver': {
        'pattern': ['  I', ' I ', 'S  '],
        'key': {'I': {'item': 'minecraft:iron_ingot'}, 'S': {'item': 'hbm:ingot_steel'}},
        'result': 'screwdriver'
    },
    # ToolRecipes: ... with desh ingots and ANY_PLASTIC (port: polymer ingot).
    'screwdriver_desh': {
        'pattern': ['  I', ' I ', 'S  '],
        'key': {'I': {'item': 'hbm:ingot_desh'}, 'S': {'item': 'hbm:ingot_polymer'}},
        'result': 'screwdriver_desh'
    },
    # ToolRecipes: " D", "S ", " S" with a dura steel ingot and sticks.
    'hand_drill': {
        'pattern': [' D', 'S ', ' S'],
        'key': {'D': {'item': 'hbm:ingot_dura_steel'}, 'S': {'item': 'minecraft:stick'}},
        'result': 'hand_drill'
    },
    # ToolRecipes: ... with a desh ingot and ANY_PLASTIC (port: polymer ingot).
    'hand_drill_desh': {
        'pattern': [' D', 'S ', ' S'],
        'key': {'D': {'item': 'hbm:ingot_desh'}, 'S': {'item': 'hbm:ingot_polymer'}},
        'result': 'hand_drill_desh'
    }
}

for rid, data in recipes.items():
    recipe = {
        'type': 'minecraft:crafting_shaped',
        'pattern': data['pattern'],
        'key': data['key'],
        'result': {'item': 'hbm:' + data['result'], 'count': 1}
    }
    with open(os.path.join(RECIPES, rid + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(recipe, f, indent=2)
        f.write('\n')

print('copied textures:', len(items))
print('models:', len(items))
print('recipes:', len(recipes))
