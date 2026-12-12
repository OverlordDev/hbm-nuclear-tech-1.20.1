import io, json, os

base = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-silex\merge\silex"
raw = json.load(io.open(os.path.join(base, "raw_lang.json"), encoding="utf-8"))
en = raw["en_US"]

locales = ["en_us", "de_de", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]
origin = {"en_us": "en_US", "de_de": "de_DE", "fr_fr": "fr_FR", "it_it": "it_IT", "ja_jp": "ja_JP",
          "pl_pl": "pl_PL", "pt_br": "pt_BR", "ru_ru": "ru_RU", "uk_ua": "uk_UA", "zh_cn": "zh_CN"}

crystals = ["co2", "bismuth", "cmb", "dnt", "digamma"]


def pick(source, key, fallback=True):
    if key in source and source[key]:
        return source[key]
    if fallback and key in en:
        return en[key]
    return None


for locale in locales:
    source = raw.get(origin[locale], {})
    out = {}
    out["block.hbm.machine_fel"] = pick(source, "tile.machine_fel.name")
    out["block.hbm.machine_silex"] = pick(source, "tile.machine_silex.name")
    out["container.hbm.machineFEL"] = pick(source, "container.machineFEL")
    out["container.hbm.machineSILEX"] = pick(source, "container.machineSILEX")
    for crystal in crystals:
        out["item.hbm.laser_crystal_%s" % crystal] = pick(source, "item.laser_crystal_%s.name" % crystal)
        desc = pick(source, "item.laser_crystal_%s.desc" % crystal)
        if desc is not None:
            out["item.hbm.laser_crystal_%s.desc" % crystal] = desc
    for wave in ["ir", "visible", "uv", "gamma", "drx"]:
        out["wavelengths.name.%s" % wave] = pick(source, "wavelengths.name.%s" % wave)
        out["wavelengths.waveRange.%s" % wave] = pick(source, "wavelengths.waveRange.%s" % wave)
    out = {k: v for k, v in out.items() if v is not None}
    path = os.path.join(base, "lang_%s.json" % locale)
    with io.open(path, "w", encoding="utf-8") as handle:
        json.dump(out, handle, ensure_ascii=False, indent=2, sort_keys=True)
        handle.write("\n")
    print(locale, len(out), "keys")
