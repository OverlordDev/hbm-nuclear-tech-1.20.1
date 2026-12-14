"""Builds the ten Orbus/PrecAss lang fragments from the original 1.7.10 lang files.

Values are the original entries; a locale that has no entry for a key falls back to en_US.
"""

import io
import json
import os

ORIGINAL = os.path.join('..', 'src', 'main', 'resources', 'assets', 'hbm', 'lang')
OUT_DIRS = [os.path.join('merge', 'orbusprecass'),
            os.path.join('..', 'merge', 'orbusprecass')]
LOCALES = {
    'en_us': 'en_US.lang',
    'de_de': 'de_DE.lang',
    'fr_fr': 'fr_FR.lang',
    'it_it': 'it_IT.lang',
    'ja_jp': 'ja_JP.lang',
    'pl_pl': 'pl_PL.lang',
    'pt_br': 'pt_BR.lang',
    'ru_ru': 'ru_RU.lang',
    'uk_ua': 'uk_UA.lang',
    'zh_cn': 'zh_CN.lang',
}
# port key -> original key
KEYS = [
    ('block.hbm.machine_orbus', 'tile.machine_orbus.name'),
    ('block.hbm.machine_precass', 'tile.machine_precass.name'),
    ('container.hbm.orbus', 'container.orbus'),
    ('container.hbm.machine_precass', 'container.machinePrecAss'),
    ('item.hbm.broken_item', 'item.broken_item.name'),
    ('item.hbm.broken_item.prefix', 'item.broken_item.prefix'),
    ('precass.recycle', 'precass.recycle'),
    ('tile.machine_orbus.name', 'tile.machine_orbus.name'),
    ('tile.machine_precass.name', 'tile.machine_precass.name'),
]


def read_lang(file_name):
    values = {}
    path = os.path.join(ORIGINAL, file_name)
    if not os.path.isfile(path):
        return values
    with io.open(path, encoding='utf-8') as handle:
        for line in handle:
            line = line.rstrip('\n').rstrip('\r')
            if not line or line.startswith('#') or '=' not in line:
                continue
            key, value = line.split('=', 1)
            values[key.strip()] = value
    return values


def main():
    english = read_lang(LOCALES['en_us'])
    for out_dir in OUT_DIRS:
        os.makedirs(out_dir, exist_ok=True)
    for code, file_name in LOCALES.items():
        original = read_lang(file_name)
        fragment = {}
        for port_key, original_key in KEYS:
            value = original.get(original_key)
            if value is None:
                value = english.get(original_key)
            if value is not None:
                fragment[port_key] = value
        text = json.dumps(fragment, ensure_ascii=False, indent=2) + '\n'
        for out_dir in OUT_DIRS:
            path = os.path.join(out_dir, 'lang_%s.json' % code)
            with io.open(path, 'w', encoding='utf-8', newline='\n') as handle:
                handle.write(text)
        print(code, len(fragment), fragment.get('block.hbm.machine_orbus'))


if __name__ == '__main__':
    main()
