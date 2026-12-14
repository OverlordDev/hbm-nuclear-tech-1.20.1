import io
import json
import os

root = os.path.dirname(os.path.abspath(__file__))
original = os.path.join(os.path.dirname(root), 'src', 'main', 'resources', 'assets', 'hbm', 'lang')
out_dir = os.path.join(os.path.dirname(root), 'merge', 'annihilator')

locales = {
    'de_de': 'de_DE', 'en_us': 'en_US', 'fr_fr': 'fr_FR', 'it_it': 'it_IT', 'ja_jp': 'ja_JP',
    'pl_pl': 'pl_PL', 'pt_br': 'pt_BR', 'ru_ru': 'ru_RU', 'uk_ua': 'uk_UA', 'zh_cn': 'zh_CN',
}

keys = [
    ('block.hbm.machine_annihilator', 'tile.machine_annihilator.name'),
    ('container.hbm.annihilator', 'container.annihilator'),
    ('block.hbm.machine_forcefield', 'tile.machine_forcefield.name'),
    ('container.hbm.forceField', 'container.forceField'),
]

def read_lang(path):
    values = {}
    if not os.path.exists(path):
        return values
    with io.open(path, encoding='utf-8') as handle:
        for line in handle:
            line = line.rstrip('\r\n')
            if not line or line.startswith('#') or '=' not in line:
                continue
            key, value = line.split('=', 1)
            values[key] = value
    return values

os.makedirs(out_dir, exist_ok=True)
english = read_lang(os.path.join(original, 'en_US.lang'))
report = []

for code, original_code in locales.items():
    source = read_lang(os.path.join(original, original_code + '.lang'))
    result = {}
    missing = []
    for new_key, old_key in keys:
        if old_key in source and source[old_key] != '':
            result[new_key] = source[old_key]
        else:
            result[new_key] = english[old_key]
            missing.append('%s (%s)' % (new_key, old_key))
    path = os.path.join(out_dir, 'lang_' + code + '.json')
    with io.open(path, 'w', encoding='utf-8', newline='\n') as handle:
        json.dump(result, handle, ensure_ascii=False, indent=2)
        handle.write('\n')
    if missing:
        report.append('%s: en_US fallback for %s' % (code, ', '.join(missing)))

with io.open(os.path.join(out_dir, 'lang_fallback_report.txt'), 'w', encoding='utf-8', newline='\n') as handle:
    handle.write('Annihilator / force field lang fragments\n')
    handle.write('Source: 1.7.10 assets/hbm/lang/*.lang, keys tile.machine_annihilator.name,\n')
    handle.write('container.annihilator, tile.machine_forcefield.name, container.forceField.\n\n')
    if report:
        handle.write('\n'.join(report) + '\n')
    else:
        handle.write('No fallbacks needed.\n')

print('\n'.join(report) if report else 'no fallbacks')
