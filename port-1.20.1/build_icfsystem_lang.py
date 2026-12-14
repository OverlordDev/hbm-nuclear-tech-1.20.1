#!/usr/bin/env python3
"""Builds the ten ICF lang fragments from the original 1.7.10 .lang files.

For every locale the original value is used when the key exists; otherwise the en_US value is the
fallback, exactly as the merge contract asks. UTF-8 in, UTF-8 out.
"""
import json
import pathlib

HERE = pathlib.Path(__file__).resolve().parent
ORIGINAL = HERE.parent / "src" / "main" / "resources" / "assets" / "hbm" / "lang"
ROOT_MERGE = HERE.parent / "merge" / "icfsystem"
PORT_MERGE = HERE / "merge" / "icfsystem"

LOCALES = ["de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"]

# port key -> original 1.7.10 key
KEYS = [
    ("block.hbm.icf", "tile.icf.name"),
    ("block.hbm.icf_block", "tile.icf_block.name"),
    ("block.hbm.icf_component", "tile.icf_component.name"),
    ("block.hbm.icf_component.vessel", "tile.icf_component.vessel.name"),
    ("block.hbm.icf_component.vessel_welded", "tile.icf_component.vessel_welded.name"),
    ("block.hbm.icf_component.structure", "tile.icf_component.structure.name"),
    ("block.hbm.icf_component.structure_bolted", "tile.icf_component.structure_bolted.name"),
    ("block.hbm.icf_controller", "tile.icf_controller.name"),
    ("block.hbm.icf_laser_component", "tile.icf_laser_component.casing.name"),
    ("block.hbm.icf_laser_component.casing", "tile.icf_laser_component.casing.name"),
    ("block.hbm.icf_laser_component.port", "tile.icf_laser_component.port.name"),
    ("block.hbm.icf_laser_component.cell", "tile.icf_laser_component.cell.name"),
    ("block.hbm.icf_laser_component.emitter", "tile.icf_laser_component.emitter.name"),
    ("block.hbm.icf_laser_component.capacitor", "tile.icf_laser_component.capacitor.name"),
    ("block.hbm.icf_laser_component.turbo", "tile.icf_laser_component.turbo.name"),
    ("block.hbm.struct_icf_core", "tile.struct_icf_core.name"),
    ("container.hbm.machineICF", "container.machineICF"),
    ("hbmfluid.trait.coolantICF", "hbmfluid.trait.coolantICF"),
]


def read_lang(path: pathlib.Path) -> dict[str, str]:
    values: dict[str, str] = {}
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value
    return values


def main() -> None:
    originals = {code: read_lang(ORIGINAL / (code.upper() + ".lang")) for code in LOCALES}
    fallback = originals["en_us"]

    for code in LOCALES:
        values = {}
        missing = []
        for port_key, original_key in KEYS:
            if original_key in originals[code]:
                values[port_key] = originals[code][original_key]
            elif original_key in fallback:
                values[port_key] = fallback[original_key]
                missing.append(original_key)
            else:
                raise SystemExit(f"en_US has no {original_key}")
        payload = json.dumps(values, indent=2, ensure_ascii=False) + "\n"
        for target in (ROOT_MERGE, PORT_MERGE):
            target.mkdir(parents=True, exist_ok=True)
            (target / f"lang_{code}.json").write_text(payload, encoding="utf-8")
        print(code, "keys", len(values), "fallback", len(missing), ",".join(missing))


if __name__ == "__main__":
    main()
