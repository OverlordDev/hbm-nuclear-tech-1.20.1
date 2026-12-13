import json
import os

base = r'C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-bobmazon\src\main\resources\assets\hbm\lang'
out = r'C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-bobmazon\merge\bobmazon'
os.makedirs(out, exist_ok=True)

locales = ['en_US', 'de_DE', 'fr_FR', 'it_IT', 'ja_JP', 'pl_PL', 'pt_BR', 'ru_RU', 'uk_UA', 'zh_CN']
legacy_keys = ['item.bobmazon.name', 'item.bobmazon_hidden.name']
port_keys = ['item.hbm.bobmazon', 'item.hbm.bobmazon_hidden']

values = {}
for locale in locales:
    path = os.path.join(base, locale + '.lang')
    entries = {}
    with open(path, encoding='utf-8-sig') as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith('#') or '=' not in line:
                continue
            key, value = line.split('=', 1)
            entries[key] = value
    values[locale] = {legacy: entries.get(legacy) for legacy in legacy_keys}

fallback = values['en_US']
for locale in locales:
    fragment = {}
    for legacy, port in zip(legacy_keys, port_keys):
        text = values[locale].get(legacy)
        fragment[port] = text if text is not None else fallback[legacy]
    path = os.path.join(out, 'lang_' + locale.lower() + '.json')
    with open(path, 'w', encoding='utf-8', newline='\n') as handle:
        json.dump(fragment, handle, ensure_ascii=False, indent=2)
        handle.write('\n')
    missing = [legacy for legacy in legacy_keys if values[locale].get(legacy) is None]
    print(locale, 'fallback=' + (','.join(missing) if missing else '-'), fragment)
