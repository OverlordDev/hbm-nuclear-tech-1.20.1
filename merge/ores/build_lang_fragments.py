"""Builds the ore lang fragments for the merge from the 1.7.10 lang files.

Reads ``tile.<ore>.name`` from every original ``<locale>.lang`` and writes
``merge/ores/lang_<locale>.json`` with the port's ``block.hbm.<ore>`` keys. A locale that does not
carry an entry falls back to the en_US value, which is the only fallback the port allows.

Run from ``wt-ores``:  python port-1.20.1/../../merge/ores/build_lang_fragments.py
"""

import io
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
SRC = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'hbm', 'lang')

LOCALES = ['en_us', 'de_de', 'fr_fr', 'it_it', 'ja_jp', 'pl_pl', 'pt_br', 'ru_ru', 'uk_ua', 'zh_cn']
SOURCE = {'en_us': 'en_US', 'de_de': 'de_DE', 'fr_fr': 'fr_FR', 'it_it': 'it_IT', 'ja_jp': 'ja_JP',
          'pl_pl': 'pl_PL', 'pt_br': 'pt_BR', 'ru_ru': 'ru_RU', 'uk_ua': 'uk_UA', 'zh_cn': 'zh_CN'}
ORES = ['ore_uranium_scorched', 'ore_nether_uranium_scorched', 'ore_gneiss_uranium_scorched',
        'ore_gneiss_iron', 'ore_gneiss_gold', 'ore_gneiss_uranium', 'ore_gneiss_copper',
        'ore_gneiss_asbestos']


def read_lang(path):
    values = {}
    with io.open(path, encoding='utf-8') as handle:
        for line in handle:
            line = line.rstrip('\r\n')
            if not line or line.lstrip().startswith('#') or '=' not in line:
                continue
            key, _, value = line.partition('=')
            values[key.strip()] = value
    return values


def main():
    fallback = read_lang(os.path.join(SRC, 'en_US.lang'))
    for locale in LOCALES:
        source = read_lang(os.path.join(SRC, SOURCE[locale] + '.lang'))
        fragment = {}
        for ore in ORES:
            key = 'tile.' + ore + '.name'
            fragment['block.hbm.' + ore] = source.get(key) or fallback[key]
        path = os.path.join(HERE, 'lang_' + locale + '.json')
        with io.open(path, 'w', encoding='utf-8', newline='\n') as handle:
            handle.write(json.dumps(fragment, ensure_ascii=False, indent=2) + '\n')
        print(locale, len(fragment), 'keys ->', path)


if __name__ == '__main__':
    main()
