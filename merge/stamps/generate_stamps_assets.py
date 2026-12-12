"""Copy the original stamp sprites and write item models plus lang fragments.

Run from the worktree root: python -X utf8 merge/stamps/generate_stamps_assets.py
"""
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ORIGINAL_ASSETS = ROOT / "src/main/resources/assets/hbm"
PORT_ASSETS = ROOT / "port-1.20.1/src/main/resources/assets/hbm"
MERGE = ROOT / "merge/stamps"

MATERIALS = ["stone", "iron", "steel", "titanium", "obsidian", "desh"]
TYPES = ["flat", "plate", "wire", "circuit"]
STAMPS = [f"stamp_{material}_{stamp_type}" for material in MATERIALS for stamp_type in TYPES]

LOCALES = {
    "en_us": "en_US",
    "de_de": "de_DE",
    "fr_fr": "fr_FR",
    "it_it": "it_IT",
    "ja_jp": "ja_JP",
    "pl_pl": "pl_PL",
    "pt_br": "pt_BR",
    "ru_ru": "ru_RU",
    "uk_ua": "uk_UA",
    "zh_cn": "zh_CN",
}


def copy_textures() -> None:
    source = ORIGINAL_ASSETS / "textures/items"
    target = PORT_ASSETS / "textures/item"
    for name in STAMPS:
        shutil.copyfile(source / f"{name}.png", target / f"{name}.png")


def write_models() -> None:
    target = PORT_ASSETS / "models/item"
    for name in STAMPS:
        model = {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"hbm:item/{name}"},
        }
        (target / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")


def read_lang(path: Path) -> dict[str, str]:
    entries: dict[str, str] = {}
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        entries[key.strip()] = value.strip()
    return entries


def write_lang_fragments() -> None:
    added = [f"stamp_{material}_{stamp_type}" for material in MATERIALS[:5]
             for stamp_type in ("wire", "circuit")]
    added += [f"stamp_desh_{stamp_type}" for stamp_type in TYPES]
    english = read_lang(ORIGINAL_ASSETS / "lang/en_US.lang")
    for code, original in LOCALES.items():
        entries = read_lang(ORIGINAL_ASSETS / f"lang/{original}.lang")
        fragment = {}
        for name in added:
            key = f"item.{name}.name"
            fragment[f"item.hbm.{name}"] = entries.get(key) or english[key]
        (MERGE / f"lang_{code}.json").write_text(
            json.dumps(fragment, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    copy_textures()
    write_models()
    write_lang_fragments()
    print(f"copied {len(STAMPS)} textures, wrote {len(STAMPS)} models and {len(LOCALES)} lang fragments")
