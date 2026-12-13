import json
import re
import os

missing = json.load(open(r'merge\fluids\diff.json', encoding='utf-8'))['missing']
names = [e['name'] for e in missing]
lang_dir = r'src\main\resources\assets\hbm\lang'
locales = ['en_US', 'de_DE', 'fr_FR', 'it_IT', 'ja_JP', 'pl_PL', 'pt_BR', 'ru_RU', 'uk_UA', 'zh_CN']

def read_lang(code):
    path = os.path.join(lang_dir, code + '.lang')
    data = {}
    with open(path, encoding='utf-8') as f:
        for line in f:
            line = line.rstrip('\n')
            if not line or line.startswith('#') or '=' not in line:
                continue
            k, v = line.split('=', 1)
            data[k.strip()] = v
    return data

langs = {code: read_lang(code) for code in locales}
en = langs['en_US']
print('locales:', {c: len(d) for c, d in langs.items()})
for name in names:
    key = 'hbmfluid.' + name.lower()
    row = [key, en.get(key)]
    missing_locales = [c for c in locales if key not in langs[c]]
    print(name, '|', en.get(key), '| missing in', missing_locales)
