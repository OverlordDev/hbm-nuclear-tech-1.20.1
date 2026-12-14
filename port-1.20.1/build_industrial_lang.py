import io, json, os

SRC = r'..\src\main\resources\assets\hbm\lang'
OUT = 'merge/industrial'
LOCALES = ['en_us', 'de_de', 'fr_fr', 'it_it', 'ja_jp', 'pl_pl', 'pt_br', 'ru_ru', 'uk_ua', 'zh_cn']
ORIG = {'en_us': 'en_US', 'de_de': 'de_DE', 'fr_fr': 'fr_FR', 'it_it': 'it_IT', 'ja_jp': 'ja_JP',
        'pl_pl': 'pl_PL', 'pt_br': 'pt_BR', 'ru_ru': 'ru_RU', 'uk_ua': 'uk_UA', 'zh_cn': 'zh_CN'}
SOURCE_KEYS = [
    ('block.hbm.machine_industrial_boiler', 'tile.machine_industrial_boiler.name'),
    ('block.hbm.machine_industrial_boiler.desc', 'tile.machine_industrial_boiler.desc'),
    ('block.hbm.machine_industrial_generator', 'tile.machine_industrial_generator.name'),
    ('block.hbm.machine_hydrotreater', 'tile.machine_hydrotreater.name'),
    ('container.hbm.hydrotreater', 'container.hydrotreater'),
    ('container.hbm.iGenerator', 'container.iGenerator'),
    ('item.hbm.catalytic_converter', 'item.catalytic_converter.name'),
]

def read(lang):
    path = os.path.join(SRC, lang + '.lang')
    table = {}
    if os.path.exists(path):
        with io.open(path, encoding='utf-8') as f:
            for line in f:
                if '=' in line:
                    key, value = line.rstrip('\n').split('=', 1)
                    table[key] = value
    return table

tables = {code: read(ORIG[code]) for code in LOCALES}
fallback = tables['en_us']

os.makedirs(OUT, exist_ok=True)
for code in LOCALES:
    table = tables[code]
    out = {}
    for target, source in SOURCE_KEYS:
        value = table.get(source)
        if value is None:
            value = fallback[source]
        out[target] = value.replace('$', '\n')
    with io.open(os.path.join(OUT, 'lang_' + code + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(code, 'ok')
