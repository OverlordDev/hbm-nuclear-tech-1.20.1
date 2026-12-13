import io
import json
import os

LOCALES = ['en_US', 'de_DE', 'fr_FR', 'it_IT', 'ja_JP', 'pl_PL', 'pt_BR', 'ru_RU', 'uk_UA', 'zh_CN']
OUT_CODES = {
    'en_US': 'en_us', 'de_DE': 'de_de', 'fr_FR': 'fr_fr', 'it_IT': 'it_it', 'ja_JP': 'ja_jp',
    'pl_PL': 'pl_pl', 'pt_BR': 'pt_br', 'ru_RU': 'ru_ru', 'uk_UA': 'uk_ua', 'zh_CN': 'zh_cn'
}
KEYS = [
    ('item.hbm.screwdriver', 'item.screwdriver.name'),
    ('item.hbm.screwdriver_desh', 'item.screwdriver_desh.name'),
    ('item.hbm.hand_drill', 'item.hand_drill.name'),
    ('item.hbm.hand_drill_desh', 'item.hand_drill_desh.name'),
    ('item.hbm.blowtorch', 'item.blowtorch.name'),
    ('item.hbm.acetylene_torch', 'item.acetylene_torch.name'),
    ('item.hbm.chainsaw', 'item.chainsaw.name'),
    ('weapon.ability.chainsaw', 'weapon.ability.chainsaw'),
    ('item.hbm.special_tool_test_drillable', 'tile.special_tool_test_drillable.name'),
]

base = '../src/main/resources/assets/hbm/lang'
out_dir = '../merge/tools'
os.makedirs(out_dir, exist_ok=True)

tables = {}
for code in LOCALES:
    table = {}
    path = os.path.join(base, code + '.lang')
    if os.path.exists(path):
        with io.open(path, encoding='utf-8') as f:
            for line in f:
                line = line.strip()
                if not line or line.startswith('#') or '=' not in line:
                    continue
                k, v = line.split('=', 1)
                table[k] = v
    tables[code] = table

fallbacks = {}
for code in LOCALES:
    out = {}
    missing = []
    for port_key, original_key in KEYS:
        value = tables[code].get(original_key)
        if value is None:
            value = tables['en_US'].get(original_key)
            if value is not None:
                missing.append(original_key)
        if value is not None:
            out[port_key] = value
    fallbacks[code] = missing
    with io.open(os.path.join(out_dir, 'lang_' + OUT_CODES[code] + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
        f.write('\n')

for code in LOCALES:
    print(code, 'entries', len(json.load(io.open(os.path.join(out_dir, 'lang_' + OUT_CODES[code] + '.json'), encoding='utf-8'))),
          'fallbacks', fallbacks[code])
