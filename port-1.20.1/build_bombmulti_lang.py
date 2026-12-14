import io
import json
import os

# Original 1.7.10 language sources (worktree root src/), read as UTF-8.
root = os.path.dirname(os.path.abspath(__file__))
worktree = os.path.dirname(root)
src = os.path.join(worktree, 'src', 'main', 'resources', 'assets', 'hbm', 'lang')
out_primary = os.path.join(root, 'merge', 'bombmulti')
out_root = os.path.join(worktree, 'merge', 'bombmulti')
os.makedirs(out_primary, exist_ok=True)
os.makedirs(out_root, exist_ok=True)

locales = {
    'de_de': 'de_DE.lang', 'en_us': 'en_US.lang', 'fr_fr': 'fr_FR.lang',
    'it_it': 'it_IT.lang', 'ja_jp': 'ja_JP.lang', 'pl_pl': 'pl_PL.lang',
    'pt_br': 'pt_BR.lang', 'ru_ru': 'ru_RU.lang', 'uk_ua': 'uk_UA.lang',
    'zh_cn': 'zh_CN.lang',
}

# (port key, original key)
KEYS = [
    ('block.hbm.bomb_multi', 'tile.bomb_multi.name'),
    ('container.hbm.bomb_multi', 'container.bombMulti'),
]


def parse(path):
    values = {}
    with io.open(path, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#') or '=' not in line:
                continue
            key, value = line.split('=', 1)
            values[key.strip()] = value.rstrip('\r\n')
    return values


en = parse(os.path.join(src, locales['en_us']))
for code, name in locales.items():
    values = parse(os.path.join(src, name))
    out = {}
    fallback = []
    for port_key, original_key in KEYS:
        value = values.get(original_key)
        if value is None:
            fallback.append(original_key)
            value = en.get(original_key)
        out[port_key] = value
    text = json.dumps(out, indent=2, ensure_ascii=False) + '\n'
    for out_dir in (out_primary, out_root):
        with io.open(os.path.join(out_dir, 'lang_' + code + '.json'), 'w', encoding='utf-8', newline='\n') as f:
            f.write(text)
    print(code, len(out), 'keys, fallbacks:', fallback)
