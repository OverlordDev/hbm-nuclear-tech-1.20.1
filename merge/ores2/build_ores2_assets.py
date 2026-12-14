"""Builds the ore round 2 assets, loot tables, recipes and lang fragments.

The ore values below are the 1.7.10 values: ``ModBlocks`` for hardness/resistance/texture,
``BlockOre``/``BlockOreBasalt``/``BlockDepthOre``/``BlockMeteorOre`` for the drops and
``SmeltingRecipes`` for the furnace recipes. Textures are copied byte for byte from
``src/main/resources/assets/hbm/textures/blocks``; nothing is redrawn.

Run from the worktree root:
    python merge/ores2/build_ores2_assets.py
"""

import io
import json
import os
import shutil

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
PORT = os.path.join(ROOT, 'port-1.20.1', 'src', 'main', 'resources')
SRC_TEXTURES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'hbm', 'textures', 'blocks')
SRC_LANG = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'hbm', 'lang')

LOCALES = ['en_us', 'de_de', 'fr_fr', 'it_it', 'ja_jp', 'pl_pl', 'pt_br', 'ru_ru', 'uk_ua', 'zh_cn']
SOURCE = {'en_us': 'en_US', 'de_de': 'de_DE', 'fr_fr': 'fr_FR', 'it_it': 'it_IT', 'ja_jp': 'ja_JP',
          'pl_pl': 'pl_PL', 'pt_br': 'pt_BR', 'ru_ru': 'ru_RU', 'uk_ua': 'uk_UA', 'zh_cn': 'zh_CN'}

# id, texture source, texture copy name, top texture (basalt only), loot kind, drop, min, max, smelt, count, xp
ORES = [
    ('ore_schrabidium', 'ore_schrabidium.png', None, None, 'self', None, 1, 1, 'hbm:ingot_schrabidium', 1, 128.0),
    ('ore_nether_schrabidium', 'ore_nether_schrabidium.png', None, None, 'self', None, 1, 1, 'hbm:ingot_schrabidium', 1, 256.0),
    ('ore_gneiss_schrabidium', 'ore_gneiss_schrabidium.png', None, None, 'self', None, 1, 1, 'hbm:ingot_schrabidium', 1, 256.0),
    ('ore_australium', 'ore_australium.png', None, None, 'self', None, 1, 1, 'hbm:nugget_australium', 1, 2.5),
    ('ore_gneiss_lithium', 'ore_gneiss_lithium.png', None, None, 'self', None, 1, 1, 'hbm:lithium', 1, 10.0),
    ('ore_gneiss_gas', 'ore_gneiss_gas.png', None, None, 'self', None, 1, 1, None, 0, 0.0),
    ('ore_depth_cinnebar', 'ore_depth_cinnebar.png', None, None, 'fortune', 'hbm:cinnebar', 2, 4, None, 0, 0.0),
    ('ore_depth_borax', 'ore_depth_borax.png', None, None, 'fortune', 'hbm:powder_borax', 1, 1, None, 0, 0.0),
    ('ore_depth_nether_neodymium', 'ore_depth_nether_neodymium.png', None, None, 'fortune', 'hbm:fragment_neodymium', 2, 3, None, 0, 0.0),
    ('ore_basalt_sulfur', 'ore_basalt_sulfur.png', None, 'ore_basalt_sulfur_top.png', 'plain', 'hbm:sulfur', 1, 1, None, 0, 0.0),
    ('ore_basalt_fluorite', 'ore_basalt_fluorite.png', None, 'ore_basalt_fluorite_top.png', 'plain', 'hbm:fluorite', 1, 1, None, 0, 0.0),
    ('ore_basalt_asbestos', 'ore_basalt_asbestos.png', None, 'ore_basalt_asbestos_top.png', 'plain', 'hbm:ingot_asbestos', 1, 1, None, 0, 0.0),
    ('ore_basalt_gem', 'ore_basalt_gem.png', None, 'ore_basalt_gem_top.png', 'plain', 'hbm:gem_volcanic', 1, 1, None, 0, 0.0),
    ('ore_basalt_molysite', 'ore_basalt_molysite.png', None, 'ore_basalt_molysite_top.png', 'plain', 'hbm:powder_molysite', 1, 1, None, 0, 0.0),
    ('ore_meteor_iron', 'ore_meteor.iron.png', None, None, 'self', None, 1, 1, 'minecraft:iron_ingot', 16, 10.0),
    ('ore_meteor_copper', 'ore_meteor.copper.png', None, None, 'self', None, 1, 1, 'hbm:ingot_copper', 16, 10.0),
    ('ore_meteor_aluminium', 'ore_meteor.aluminium.png', None, None, 'self', None, 1, 1, 'hbm:chunk_cryolite', 16, 10.0),
    ('ore_meteor_rareearth', 'ore_meteor.rareearth.png', None, None, 'self', None, 1, 1, None, 0, 0.0),
    ('ore_meteor_cobalt', 'ore_meteor.cobalt.png', None, None, 'self', None, 1, 1, 'hbm:ingot_cobalt', 4, 10.0),
]

# Original lang key candidates per block id. The multi blocks used the dotted key for the meteor
# variants and the underscore key for the basalt variants; en_US carries both forms for some.
LANG_KEYS = {
    'ore_schrabidium': ['tile.ore_schrabidium.name'],
    'ore_nether_schrabidium': ['tile.ore_nether_schrabidium.name'],
    'ore_gneiss_schrabidium': ['tile.ore_gneiss_schrabidium.name'],
    'ore_australium': ['tile.ore_australium.name'],
    'ore_gneiss_lithium': ['tile.ore_gneiss_lithium.name'],
    'ore_gneiss_gas': ['tile.ore_gneiss_gas.name'],
    'ore_depth_cinnebar': ['tile.ore_depth_cinnebar.name'],
    'ore_depth_borax': ['tile.ore_depth_borax.name'],
    'ore_depth_nether_neodymium': ['tile.ore_depth_nether_neodymium.name'],
    'ore_basalt_sulfur': ['tile.ore_basalt_sulfur.name'],
    'ore_basalt_fluorite': ['tile.ore_basalt_fluorite.name'],
    'ore_basalt_asbestos': ['tile.ore_basalt_asbestos.name'],
    'ore_basalt_gem': ['tile.ore_basalt_gem.name'],
    'ore_basalt_molysite': ['tile.ore_basalt_molysite.name'],
    'ore_meteor_iron': ['tile.ore_meteor_iron.name', 'tile.ore_meteor.iron.name'],
    'ore_meteor_copper': ['tile.ore_meteor_copper.name', 'tile.ore_meteor.copper.name'],
    'ore_meteor_aluminium': ['tile.ore_meteor_aluminium.name', 'tile.ore_meteor.aluminium.name'],
    'ore_meteor_rareearth': ['tile.ore_meteor_rareearth.name', 'tile.ore_meteor.rareearth.name'],
    'ore_meteor_cobalt': ['tile.ore_meteor_cobalt.name', 'tile.ore_meteor.cobalt.name'],
}


def write_json(path, payload):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, 'w', encoding='utf-8', newline='\n') as handle:
        handle.write(json.dumps(payload, ensure_ascii=False, indent=2) + '\n')


def copy_textures():
    for ore, source, _, top, *_ in ORES:
        target = os.path.join(PORT, 'assets', 'hbm', 'textures', 'block', ore + '.png')
        os.makedirs(os.path.dirname(target), exist_ok=True)
        shutil.copyfile(os.path.join(SRC_TEXTURES, source), target)
        if top:
            shutil.copyfile(os.path.join(SRC_TEXTURES, top),
                            os.path.join(PORT, 'assets', 'hbm', 'textures', 'block', ore + '_top.png'))


def block_models():
    for ore, _, _, top, *_ in ORES:
        write_json(os.path.join(PORT, 'assets', 'hbm', 'blockstates', ore + '.json'),
                   {'variants': {'': {'model': 'hbm:block/' + ore}}})
        if top:
            model = {
                'parent': 'minecraft:block/cube_bottom_top',
                'textures': {'top': 'hbm:block/' + ore + '_top', 'bottom': 'hbm:block/' + ore + '_top',
                             'side': 'hbm:block/' + ore, 'particle': 'hbm:block/' + ore},
            }
        else:
            model = {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'hbm:block/' + ore}}
        write_json(os.path.join(PORT, 'assets', 'hbm', 'models', 'block', ore + '.json'), model)
        write_json(os.path.join(PORT, 'assets', 'hbm', 'models', 'item', ore + '.json'),
                   {'parent': 'hbm:block/' + ore})


def loot_tables():
    for ore, _, _, _, kind, drop, low, high, *_ in ORES:
        entry = {'type': 'minecraft:item', 'name': 'hbm:' + ore}
        silk = {
            'type': 'minecraft:item',
            'name': 'hbm:' + ore,
            'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [
                {'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}],
        }
        if kind == 'self':
            table = {'type': 'minecraft:block', 'pools': [{
                'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'hbm:' + ore}],
                'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}
        else:
            entry['name'] = drop
            functions = []
            if low != high:
                functions.append({'function': 'minecraft:set_count',
                                  'count': {'type': 'minecraft:uniform', 'min': float(low), 'max': float(high)}})
            if kind == 'fortune':
                functions.append({'function': 'minecraft:apply_bonus',
                                  'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'})
            functions.append({'function': 'minecraft:explosion_decay'})
            entry['functions'] = functions
            table = {'type': 'minecraft:block', 'pools': [{
                'rolls': 1,
                'entries': [{'type': 'minecraft:alternatives', 'children': [silk, entry]}]}]}
        write_json(os.path.join(PORT, 'data', 'hbm', 'loot_tables', 'blocks', ore + '.json'), table)


def recipes():
    for ore, _, _, _, _, _, _, _, smelt, count, xp in ORES:
        if not smelt:
            continue
        result = smelt
        ingredient = {'item': 'hbm:' + ore}
        smelt_result = result if count == 1 else {'item': result, 'count': count}
        name = result.split(':')[1] + '_from_' + ore
        write_json(os.path.join(PORT, 'data', 'hbm', 'recipes', name + '.json'),
                   {'type': 'minecraft:smelting', 'ingredient': ingredient, 'result': smelt_result,
                    'experience': xp, 'cookingtime': 200})
        write_json(os.path.join(PORT, 'data', 'hbm', 'recipes', name + '_from_blasting.json'),
                   {'type': 'minecraft:blasting', 'ingredient': ingredient, 'result': smelt_result,
                    'experience': xp, 'cookingtime': 100})


def read_lang(path):
    values = {}
    with io.open(path, encoding='utf-8') as handle:
        for line in handle:
            line = line.rstrip('\r\n')
            if not line or line.lstrip().startswith('#') or '=' not in line:
                continue
            key, _, value = line.partition('=')
            values[key.strip()] = value
    return values


def lang_fragments():
    fallback = read_lang(os.path.join(SRC_LANG, 'en_US.lang'))
    for locale in LOCALES:
        source = read_lang(os.path.join(SRC_LANG, SOURCE[locale] + '.lang'))
        fragment = {}
        for ore, *_ in ORES:
            value = None
            for key in LANG_KEYS[ore]:
                value = source.get(key) or fallback.get(key)
                if value:
                    break
            fragment['block.hbm.' + ore] = value
        path = os.path.join(HERE, 'lang_' + locale + '.json')
        with io.open(path, 'w', encoding='utf-8', newline='\n') as handle:
            handle.write(json.dumps(fragment, ensure_ascii=False, indent=2) + '\n')
        print(locale, len(fragment), 'keys ->', path)


def main():
    copy_textures()
    block_models()
    loot_tables()
    recipes()
    lang_fragments()
    print('ores:', len(ORES))


if __name__ == '__main__':
    main()
