import os, io, json

root = os.getcwd()
src = os.path.join(root, '..', 'src/main/resources/assets/hbm/lang')
out_dir = os.path.join(root, '..', 'merge', 'pwr')
os.makedirs(out_dir, exist_ok=True)

locales = {
    'de_de': 'de_DE.lang', 'en_us': 'en_US.lang', 'fr_fr': 'fr_FR.lang',
    'it_it': 'it_IT.lang', 'ja_jp': 'ja_JP.lang', 'pl_pl': 'pl_PL.lang',
    'pt_br': 'pt_BR.lang', 'ru_ru': 'ru_RU.lang', 'uk_ua': 'uk_UA.lang',
    'zh_cn': 'zh_CN.lang',
}
blocks = ['pwr_block', 'pwr_casing', 'pwr_fuel', 'pwr_control', 'pwr_channel',
          'pwr_heatex', 'pwr_heatsink', 'pwr_neutron_source', 'pwr_reflector',
          'pwr_port', 'pwr_controller']


def parse(path):
    values = {}
    with io.open(path, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#') or '=' not in line:
                continue
            key, value = line.split('=', 1)
            values[key.strip()] = value
    return values


en = parse(os.path.join(src, locales['en_us']))
all_values = {code: parse(os.path.join(src, name)) for code, name in locales.items()}

for code, values in all_values.items():
    out = {}
    container = values.get('tile.pwr_controller.name', en.get('tile.pwr_controller.name', 'PWR Controller'))
    out['container.hbm.pwr'] = container
    for block in blocks:
        name_key = 'tile.' + block + '.name'
        desc_key = 'tile.' + block + '.desc'
        name = values.get(name_key, en.get(name_key))
        if name is not None:
            out['block.hbm.' + block] = name
        desc = values.get(desc_key, en.get(desc_key))
        if desc is not None:
            out['block.hbm.' + block + '.desc'] = desc.replace('%%', '%')
    path = os.path.join(out_dir, 'lang_' + code + '.json')
    with io.open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(out, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(code, len(out), 'keys')
