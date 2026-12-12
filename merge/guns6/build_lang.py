import io
import json
import os

BASE = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
ORIGINAL_LANG = os.path.join(BASE, 'src', 'main', 'resources', 'assets', 'hbm', 'lang')
OUT = os.path.dirname(__file__)

LOCALES = ['de_de', 'en_us', 'fr_fr', 'it_it', 'ja_jp', 'pl_pl', 'pt_br', 'ru_ru', 'uk_ua', 'zh_cn']
GUNS = ['gun_tesla_cannon', 'gun_laser_pistol', 'gun_laser_pistol_pew_pew',
        'gun_laser_pistol_morning_glory', 'gun_lasrifle']
AMMO = ['capacitor', 'capacitor_overcharge', 'capacitor_ir']


def read_lang(code):
    values = {}
    path = os.path.join(ORIGINAL_LANG, code + '.lang')
    with io.open(path, encoding='utf-8') as f:
        for line in f:
            if '=' in line:
                key, value = line.rstrip('\n').split('=', 1)
                values[key] = value
    return values


def fallback(values, key, english):
    return values.get(key) if key in values else english[key]


english = read_lang('en_us')

for code in LOCALES:
    values = read_lang(code)
    fragment = {}
    for gun in GUNS:
        name = fallback(values, 'item.' + gun + '.name', english)
        fragment['item.hbm.' + gun] = name
        fragment['item.' + gun + '.name'] = name
    for ammo in AMMO:
        name = fallback(values, 'item.ammo_standard.' + ammo + '.name', english)
        fragment['item.hbm.ammo_' + ammo] = name
        fragment['item.ammo_standard.' + ammo + '.name'] = name
    with io.open(os.path.join(OUT, 'lang_' + code + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(fragment, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(code, len(fragment))
