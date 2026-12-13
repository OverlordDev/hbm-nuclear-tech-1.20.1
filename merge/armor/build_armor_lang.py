import io, os, json

root = os.getcwd()
src = os.path.join(root, '..', 'src/main/resources/assets/hbm/lang')
out_dir = os.path.join(root, '..', 'merge', 'armor')
os.makedirs(out_dir, exist_ok=True)

locales = {
    'de_de': 'de_DE.lang', 'en_us': 'en_US.lang', 'fr_fr': 'fr_FR.lang',
    'it_it': 'it_IT.lang', 'ja_jp': 'ja_JP.lang', 'pl_pl': 'pl_PL.lang',
    'pt_br': 'pt_BR.lang', 'ru_ru': 'ru_RU.lang', 'uk_ua': 'uk_UA.lang',
    'zh_cn': 'zh_CN.lang',
}
ids = [
    'paa_plate', 'paa_legs', 'paa_boots',
    'security_helmet', 'security_plate', 'security_legs', 'security_boots',
    'bismuth_helmet', 'bismuth_plate', 'bismuth_legs', 'bismuth_boots',
    'liquidator_helmet', 'liquidator_plate', 'liquidator_legs', 'liquidator_boots',
    'dieselsuit_helmet', 'dieselsuit_plate', 'dieselsuit_legs', 'dieselsuit_boots',
    'alloy_helmet', 'alloy_plate', 'alloy_legs', 'alloy_boots',
    'robes_helmet', 'robes_plate', 'robes_legs', 'robes_boots',
    'zirconium_legs',
]


def parse(path):
    values = {}
    with io.open(path, encoding='utf-8-sig') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#') or '=' not in line:
                continue
            key, value = line.split('=', 1)
            values[key.strip()] = value
    return values


en = parse(os.path.join(src, locales['en_us']))
for name in ids:
    if 'item.' + name + '.name' not in en:
        raise SystemExit('missing en_US key for ' + name)

for code, filename in locales.items():
    values = parse(os.path.join(src, filename))
    out = {}
    missing = []
    for name in ids:
        key = 'item.' + name + '.name'
        value = values.get(key)
        if value is None:
            value = en[key]
            missing.append(name)
        out['item.hbm.' + name] = value
    path = os.path.join(out_dir, 'lang_' + code + '.json')
    with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(code, len(out), 'keys; fallback:', ','.join(missing) if missing else 'none')
