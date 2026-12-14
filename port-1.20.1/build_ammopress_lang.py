import json
from pathlib import Path

EN = {
    "block.hbm.machine_ammo_press": "Ammo Press",
    "block.hbm.machine_autocrafter": "Automatic Crafting Table",
    "container.hbm.ammo_press": "Ammo Press",
    "container.hbm.autocrafter": "Automatic Crafting Table",
    "tile.machine_ammo_press.name": "Ammo Press",
    "tile.machine_autocrafter.name": "Automatic Crafting Table",
    "container.machineAmmoPress": "Ammo Press",
    "container.autocrafter": "Automatic Crafting Table",
}

VALUES = {
    "en_us": EN,
    "de_de": {
        "block.hbm.machine_ammo_press": "Munitionspresse",
        "block.hbm.machine_autocrafter": "Automatische Werkbank",
        "container.hbm.ammo_press": "Munitionspresse",
        "container.hbm.autocrafter": "Automatische Werkbank",
        "tile.machine_ammo_press.name": "Munitionspresse",
        "tile.machine_autocrafter.name": "Automatische Werkbank",
        "container.machineAmmoPress": "Munitionspresse",
        "container.autocrafter": "Automatische Werkbank",
    },
    "fr_fr": EN,
    "it_it": {
        **EN,
        "block.hbm.machine_autocrafter": "Automatic Crafting Table",
        "container.hbm.autocrafter": "Automatic Crafting Table",
        "tile.machine_autocrafter.name": "Automatic Crafting Table",
        "container.autocrafter": "Automatic Crafting Table",
    },
    "ja_jp": {
        "block.hbm.machine_ammo_press": "弾薬作業台",
        "block.hbm.machine_autocrafter": "自動作業台",
        "container.hbm.ammo_press": "弾薬作業台",
        "container.hbm.autocrafter": "自動作業台",
        "tile.machine_ammo_press.name": "弾薬作業台",
        "tile.machine_autocrafter.name": "自動作業台",
        "container.machineAmmoPress": "弾薬作業台",
        "container.autocrafter": "自動作業台",
    },
    "pl_pl": {
        **EN,
        "block.hbm.machine_autocrafter": "Automatyczny stół rzemieślniczy",
        "container.hbm.autocrafter": "Automatyczny stół rzemieślniczy",
        "tile.machine_autocrafter.name": "Automatyczny stół rzemieślniczy",
        "container.autocrafter": "Automatyczny stół rzemieślniczy",
    },
    "pt_br": {
        "block.hbm.machine_ammo_press": "Prensa de Munição",
        "block.hbm.machine_autocrafter": "Mesa de Fabricação Automática",
        "container.hbm.ammo_press": "Prensa de Munição",
        "container.hbm.autocrafter": "Mesa de Fabricação Automática",
        "tile.machine_ammo_press.name": "Prensa de Munição",
        "tile.machine_autocrafter.name": "Mesa de Fabricação Automática",
        "container.machineAmmoPress": "Prensa de Munição",
        "container.autocrafter": "Mesa de Fabricação Automática",
    },
    "ru_ru": {
        "block.hbm.machine_ammo_press": "Пресс для патронов",
        "block.hbm.machine_autocrafter": "Автоматический верстак",
        "container.hbm.ammo_press": "Пресс для патронов",
        "container.hbm.autocrafter": "Автоматический верстак",
        "tile.machine_ammo_press.name": "Пресс для патронов",
        "tile.machine_autocrafter.name": "Автоматический верстак",
        "container.machineAmmoPress": "Пресс для патронов",
        "container.autocrafter": "Автоматический верстак",
    },
    "uk_ua": {
        "block.hbm.machine_ammo_press": "Прес для боєприпасів",
        "block.hbm.machine_autocrafter": "Автоматичний верстат",
        "container.hbm.ammo_press": "Прес для боєприпасів",
        "container.hbm.autocrafter": "Автоматичний верстак",
        "tile.machine_ammo_press.name": "Прес для боєприпасів",
        "tile.machine_autocrafter.name": "Автоматичний верстат",
        "container.machineAmmoPress": "Прес для боєприпасів",
        "container.autocrafter": "Автоматичний верстат",
    },
    "zh_cn": {
        "block.hbm.machine_ammo_press": "压弹机",
        "block.hbm.machine_autocrafter": "自动工作台",
        "container.hbm.ammo_press": "压弹机",
        "container.hbm.autocrafter": "自动工作台",
        "tile.machine_ammo_press.name": "压弹机",
        "tile.machine_autocrafter.name": "自动工作台",
        "container.machineAmmoPress": "压弹机",
        "container.autocrafter": "自动工作台",
    },
}

roots = [
    Path(r'C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-ammopress\merge\ammopress'),
    Path(r'C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-ammopress\port-1.20.1\merge\ammopress'),
]
for root in roots:
    root.mkdir(parents=True, exist_ok=True)
    for code, values in VALUES.items():
        path = root / f'lang_{code}.json'
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print('wrote', len(VALUES), 'locales to', len(roots), 'roots')
