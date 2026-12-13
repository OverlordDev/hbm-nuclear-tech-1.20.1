# Builds merge/fusion/lang_<code>.json for the ten original locales.
# Original values are read from the 1.7.10 en_US/de_DE/... files; en_US is the fallback for a
# missing key. Run from the worktree root: python merge/fusion/tools/gen_fusion_lang.py
import io
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
LANG = os.path.join(WORKTREE, 'src', 'main', 'resources', 'assets', 'hbm', 'lang')
OUT = os.path.join(WORKTREE, 'merge', 'fusion')

LOCALES = [
    ('en_us', 'en_US'), ('de_de', 'de_DE'), ('fr_fr', 'fr_FR'), ('it_it', 'it_IT'),
    ('ja_jp', 'ja_JP'), ('pl_pl', 'pl_PL'), ('pt_br', 'pt_BR'), ('ru_ru', 'ru_RU'),
    ('uk_ua', 'uk_UA'), ('zh_cn', 'zh_CN'),
]

# port key -> original key
KEYS = [
    ('block.hbm.fusion_component', 'tile.fusion_component.name'),
    ('block.hbm.fusion_component.bscco_welded', 'tile.fusion_component.bscco_welded.name'),
    ('block.hbm.fusion_component.blanket', 'tile.fusion_component.blanket.name'),
    ('block.hbm.fusion_component.motor', 'tile.fusion_component.motor.name'),
    ('block.hbm.fusion_torus', 'tile.fusion_torus.name'),
    ('block.hbm.fusion_klystron', 'tile.fusion_klystron.name'),
    ('block.hbm.fusion_klystron_creative', 'tile.fusion_klystron_creative.name'),
    ('block.hbm.fusion_hatch', 'tile.fusion_hatch.name'),
    ('block.hbm.struct_torus_core', 'tile.struct_torus_core.name'),
    ('container.hbm.fusion_torus', 'container.fusionTorus'),
    ('container.hbm.fusion_klystron', 'container.fusionKlystron'),
    ('item.hbm.pellet_charged', 'item.pellet_charged.name'),
    ('hbmfluid.air', 'hbmfluid.air'),
    ('hbmfluid.deuterium', 'hbmfluid.deuterium'),
    ('hbmfluid.helium3', 'hbmfluid.helium3'),
    ('hbmfluid.helium4', 'hbmfluid.helium4'),
    ('hbmfluid.chlorine', 'hbmfluid.chlorine'),
    ('hbmfluid.dhc', 'hbmfluid.dhc'),
    ('hbmfluid.balefire', 'hbmfluid.balefire'),
    ('hbmfluid.amat', 'hbmfluid.amat'),
    ('hbmfluid.stellar_flux', 'hbmfluid.stellar_flux'),
]


def read_lang(path):
    values = {}
    if not os.path.exists(path):
        return values
    for raw in io.open(path, encoding='utf-8'):
        line = raw.strip()
        if not line or line.startswith('#') or '=' not in line:
            continue
        key, value = line.split('=', 1)
        values[key.strip()] = value.strip()
    return values


def main():
    fallback = read_lang(os.path.join(LANG, 'en_US.lang'))
    missing = []
    for port_suffix, original_suffix in LOCALES:
        source = read_lang(os.path.join(LANG, original_suffix + '.lang'))
        out = {}
        for port_key, original_key in KEYS:
            value = source.get(original_key)
            if value is None:
                value = fallback.get(original_key)
                missing.append('%s:%s' % (port_suffix, original_key))
            if value is not None:
                out[port_key] = value
        path = os.path.join(OUT, 'lang_%s.json' % port_suffix)
        with io.open(path, 'w', encoding='utf-8', newline='\n') as handle:
            handle.write('{\n')
            entries = list(out.items())
            for index, (key, value) in enumerate(entries):
                comma = ',' if index < len(entries) - 1 else ''
                handle.write('  %s: %s%s\n' % (json.dumps(key, ensure_ascii=False),
                                               json.dumps(value, ensure_ascii=False), comma))
            handle.write('}\n')
        print(port_suffix, len(out), 'keys', ('fallbacks: ' + ','.join(m.split(':', 1)[1] for m in missing if m.startswith(port_suffix))) if any(m.startswith(port_suffix) for m in missing) else '')


main()
