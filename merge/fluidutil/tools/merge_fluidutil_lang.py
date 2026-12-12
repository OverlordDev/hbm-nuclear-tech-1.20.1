import json
import os

src_dir = 'src/main/resources/assets/hbm/lang'
out_dir = 'merge/fluidutil'
os.makedirs(out_dir, exist_ok=True)

key_map = {
    'tile.pump_electric.name': 'block.hbm.pump_electric',
    'tile.pump_steam.name': 'block.hbm.pump_steam',
    'tile.machine_compressor.name': 'block.hbm.machine_compressor',
    'tile.machine_compressor_compact.name': 'block.hbm.machine_compressor_compact',
    'container.machineCompressor': 'container.hbm.machineCompressor',
}

locales = ['en_us', 'de_de', 'fr_fr', 'it_it', 'ja_jp', 'pl_pl', 'pt_br', 'ru_ru', 'uk_ua', 'zh_cn']
orig_files = {
    'en_us': 'en_US.lang', 'de_de': 'de_DE.lang', 'fr_fr': 'fr_FR.lang', 'it_it': 'it_IT.lang',
    'ja_jp': 'ja_JP.lang', 'pl_pl': 'pl_PL.lang', 'pt_br': 'pt_BR.lang', 'ru_ru': 'ru_RU.lang',
    'uk_ua': 'uk_UA.lang', 'zh_cn': 'zh_CN.lang',
}


def read_lang(path):
    with open(path, encoding='utf-8') as f:
        values = {}
        for line in f:
            line = line.strip()
            if not line or line.startswith('#') or '=' not in line:
                continue
            key, value = line.split('=', 1)
            values[key] = value
        return values


en = read_lang(os.path.join(src_dir, orig_files['en_us']))
for code in locales:
    values = read_lang(os.path.join(src_dir, orig_files[code]))
    fragment = {}
    for orig_key, port_key in key_map.items():
        value = values.get(orig_key, en[orig_key])
        fragment[orig_key] = value
        fragment[port_key] = value
    with open(os.path.join(out_dir, 'lang_' + code + '.json'), 'w', encoding='utf-8', newline='\n') as f:
        json.dump(fragment, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(code, fragment)
