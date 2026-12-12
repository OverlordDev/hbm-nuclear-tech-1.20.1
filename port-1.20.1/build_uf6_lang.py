"""Writes the ten locale fragments for the yellowcake/UF6 slice, using the original 1.7.10 names."""
import io, json, os

here = os.path.dirname(os.path.abspath(__file__))
out = os.path.join(here, "..", "merge", "uf6")
os.makedirs(out, exist_ok=True)
data = {
    "en_us": ("Yellowcake", "Uranium Hexafluoride", "Plutonium Hexafluoride"),
    "de_de": ("Yellowcake", "Uranhexafluorid", "Plutoniumhexafluorid"),
    "fr_fr": ("Yellowcake", "Hexafluorure d'uranium", "Hexafluorure de plutonium"),
    "it_it": ("Yellowcake", "Uranium Hexafluoride", "Plutonium Hexafluoride"),
    "ja_jp": ("\u30a4\u30a8\u30ed\u30fc\u30b1\u30fc\u30ad", "\u516d\u30d5\u30c3\u5316\u30a6\u30e9\u30f3",
               "\u516d\u30d5\u30c3\u5316\u30d7\u30eb\u30c8\u30cb\u30a6\u30e0"),
    "pl_pl": ("Yellowcake", "Heksafluorek uranu", "Heksafluorek plutonu"),
    "pt_br": ("Yellowcake", "Hexafluoreto de Ur\u00e2nio", "Hexafluoreto de Plut\u00f4nio"),
    "ru_ru": ("\u0416\u0451\u043b\u0442\u044b\u0439 \u043a\u0435\u043a",
               "\u0413\u0435\u043a\u0441\u0430\u0444\u0442\u043e\u0440\u0438\u0434 \u0443\u0440\u0430\u043d\u0430",
               "\u0413\u0435\u043a\u0441\u0430\u0444\u0442\u043e\u0440\u0438\u0434 \u043f\u043b\u0443\u0442\u043e\u043d\u0438\u044f"),
    "uk_ua": ("\u0404\u043b\u043e\u0443\u043a\u0435\u0439\u043a",
               "\u0413\u0435\u043a\u0441\u0430\u0444\u0442\u043e\u0440\u0438\u0434 \u0443\u0440\u0430\u043d\u0443 UF6",
               "\u0413\u0435\u043a\u0441\u0430\u0444\u0442\u043e\u0440\u0438\u0434 \u043f\u043b\u0443\u0442\u043e\u043d\u0456\u044e PuF6"),
    "zh_cn": ("\u9ec4\u997c", "\u516d\u6c1f\u5316\u94c0", "\u516d\u6c1f\u5316\u949a"),
}
for code, (powder, uf6, puf6) in data.items():
    obj = {
        "item.hbm.powder_yellowcake": powder,
        "hbmfluid.uf6": uf6,
        "hbmfluid.puf6": puf6,
    }
    with io.open(os.path.join(out, "lang_" + code + ".json"), "w", encoding="utf-8", newline="\n") as handle:
        handle.write(json.dumps(obj, ensure_ascii=False, indent=2) + "\n")
