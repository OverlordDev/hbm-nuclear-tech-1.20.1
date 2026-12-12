# Hazmat slice (hazmat, red, grey, PaA)

Package: `com.hbm.port.material.hazmat` in `port-1.20.1`.

## Files

Java:

- `HazmatRegistration.java` - items, materials, creative tabs, radiation API.
- `HazmatArmorItem.java` - armour piece carrying the original radiation coefficient.
- `HazmatGasMaskItem.java` - iron helmet gas mask carrying `0.07` resistance.
- `HazmatProtection.java` - radiation API plus the original `HazmatRegistry` slot shares.
- `HazmatGameTests.java` - seven game tests (items/stats, repair, radiation, armour recipes,
  cloth/mask/assembly recipes, skipped recipes, creative entries).

Resources:

- `assets/hbm/textures/item/` - 22 original item textures copied from
  `src/main/resources/assets/hbm/textures/items/`.
- `assets/hbm/textures/armor/` - 8 original armour layers (`hazmat_1/2`, `_red`, `_grey`,
  `hazmat_paa_1/2`).
- `assets/hbm/models/item/` - 22 generated item models (`minecraft:item/generated`).
- `data/hbm/recipes/` - 18 shaped recipes (16 armour, red cloth, gas mask).
- `data/hbm/recipes/assembly/hazcloth.json` - `ass.hazcloth`.
- `merge/hazmat/lang_<code>.json` - 10 locale fragments, 22 keys each.
- `merge/hazmat/TEST_OUTPUT.txt` - tail of the final `build runGameTestServer` log.

Only `ArmorRegistration.java` was touched outside the new package: its `register` method now
chains `HazmatRegistration.register(modBus)` (the same pattern as `WelderRegistration` chaining
`WeldedPlateRegistration`). `HbmPort.java` was not edited, as required.

## Items (22)

Cloths and plate are plain `Item`s; all stack to 64. Armour pieces stack to 1.

| item | original tab | port tab | notes |
|---|---|---|---|
| `hazmat_cloth` | parts | ingredients | |
| `hazmat_cloth_red` | parts | ingredients | |
| `hazmat_cloth_grey` | parts | ingredients | |
| `plate_paa` | parts | ingredients | original `ItemCustomLore` rarity `uncommon` kept |
| `gas_mask` | combat (ItemArmor default) | combat | iron helmet, 165 durability |
| `gas_mask_filter` | consumable | combat | 20,000 durability, stack 1 |
| 16 suit pieces | combat | combat | |

`game_mask`/`gas_mask_filter` behaviour: the helmet slot and the filter's 20,000 durability are
ported; the filter installation, hazard-class blacklist and goggle overlay were part of
`ArmorUtil`/`ArmorRegistry`/`IGasMask`, which do not exist in this port. The mask is therefore a
plain iron helmet and the filter is an inert durable item.

## Armour materials

Port uses `HbmArmorMaterial` (same per-type durability factors as 1.7.10: helmet 11, chest 16,
legs 15, boots 13). Values are from `MainRegistry` lines 133-140 and 295-301.

| set | material name | durability factor | defense (H/C/L/B) | enchant | repair |
|---|---|---|---|---|---|
| hazmat | `hbm_hazmat` | 60 | 2/5/4/1 | 5 | `hazmat_cloth` |
| red | `hbm_hazmat_red` | 60 | 2/5/4/1 | 5 | `hazmat_cloth_red` |
| grey | `hbm_hazmat_grey` | 60 | 2/5/4/1 | 5 | `hazmat_cloth_grey` |
| PaA | `hbm_paa` | 75 | 3/8/6/3 | 25 | `plate_paa` |

Resulting max damage:

- hazmat/red/grey: 660 / 960 / 900 / 780.
- PaA: 825 / 1200 / 1125 / 975.

Toughness and knockback resistance are 0; equip sound is `ARMOR_EQUIP_IRON`, the convention of
the existing `HbmArmorMaterial` port (1.7.10 had no equip sound field).

## Radiation resistance

`ArmorFSB.setRadResist` was not used by these items. 1.7.10 registered them in `HazmatRegistry`
with a full-set coefficient times `HazmatRegistry` slot shares (helmet 0.2, chest 0.4, legs 0.3,
boots 0.1). `HazmatProtection` carries exactly that:

| set | full set | helmet | chest | legs | boots |
|---|---|---|---|---|---|
| hazmat | 0.6 | 0.12 | 0.24 | 0.18 | 0.06 |
| red | 1.0 | 0.20 | 0.40 | 0.30 | 0.10 |
| grey | 2.0 | 0.40 | 0.80 | 0.60 | 0.20 |
| PaA | 1.7 | 0.34 | 0.68 | 0.51 | 0.17 |
| gas mask | - | 0.07 | - | - | - |

`HazmatProtection#getRadiationResistance()` and
`HazmatRegistration.getRadiationResistance(ItemStack)` expose them for the future radiation
system. There is no radiation damage system in this port, so nothing applies them yet.

## Recipes ported (19)

Shaped (`data/hbm/recipes/`), original patterns from `ArmorRecipes` 136-155 and 168:

- `hazmat_helmet`: `EEE / EIE / " P "`, E `hazmat_cloth`, I `forge:glass_panes`,
  P `forge:plates/iron`.
- `hazmat_plate`: `"E E" / EEE / EEE`.
- `hazmat_legs`: `EEE / "E E" / "E E"`.
- `hazmat_boots`: `"E E" / "E E"`.
- red and grey: same piece patterns with their cloth; helmet is `EEE / IEI / EFE`
  (two glass panes, F iron plate), exactly the original `ArmorRecipes` lines 140-147.
- PaA: same as hazmat with `plate_paa`; helmet uses glass pane and iron plate.
- `hazmat_cloth_red`: `C / R / C`, `hazmat_cloth` + `forge:dusts/redstone` (original
  `REDSTONE.dust()`), 1 output.
- `gas_mask`: `PPP / GPG / " F "`, P `forge:plates/steel`, G `forge:glass_panes`,
  F `forge:plates/iron` (original `ArmorRecipes` line 168).

Assembly (`data/hbm/recipes/assembly/hazcloth.json`), original `ass.hazcloth`:

- id `hbm:assembly/hazcloth`, duration 50, power 100, no pool/group.
- inputs: `forge:dusts/lead` x4, `minecraft:string` x8; output `hazmat_cloth` x4.

The original `KEY_ANYPANE` (ore dictionary `paneGlass`) maps to the port's existing
`forge:glass_panes` tag; the original `REDSTONE.dust()` maps to `forge:dusts/redstone`.

## Recipes deliberately skipped

- `hazmat_cloth_grey` (`CraftingManager` line 102): needs `ANY_RUBBER.ingot()`; no rubber item
  or tag exists in the port. Skipped rather than substituted.
- `gas_mask_filter` (`ConsumableRecipes` line 217): needs `filter_coal`, which is not ported;
  the related `ass.filtercoal` assembly recipe is also absent. Skipped.

Tests assert the absence of `hbm:hazmat_cloth_grey`, `hbm:gas_mask_filter` and
`hbm:assembly/filtercoal`.

## Textures and names

All item textures and all eight armour layers are byte-for-byte copies of the originals. The red
and grey helmets in 1.7.10 used custom 32x32 model textures (`ModelHazRed.png`,
`ModelHazGrey.png`) plus `ArmorHazmat` blur overlays and custom M65 models. Those models/renderers
are not ported; every helmet uses the set's normal 64x32 armour layer (`hazmat_1.png`,
`hazmat_1_red.png`, `hazmat_1_grey.png`, `hazmat_paa_1.png`). The PaA helmet already used
`hazmat_paa_1.png` in the original, so only its blur overlay is missing. This is a rendering-only
deviation.

Lang fragments contain `item.hbm.<name>` for all 22 items. Values come from the matching original
`assets/hbm/lang/<code>.lang`; French is missing 11 of the 22 keys and falls back to en_US
(11 fallbacks). No existing lang JSON was edited.

## Existing test changes

Adding `ass.hazcloth` changes the assembly recipe list, so the assertions that hard-coded the old
content were updated (eight sites in six pre-existing test methods):

- `AssemblyDataGameTests`: total assembly count 10 -> 11; `available(alt.plates)` 10 -> 11
  (unpooled recipes are visible in every blueprint pool, as in the original
  `GUIScreenRecipeSelector` logic).
- `AssemblyGameTests`: menu recipe index 4 -> 5 and available count 10 -> 11 for copper; first
  selected/cycled recipe is now `assembly/hazcloth`, second is `machine_assembly_machine`.

No production logic was changed to accommodate these; only the expected content counts/order.

## Verification

Final command from `port-1.20.1` after deleting `run/world`:

`.\\gradlew.bat build runGameTestServer --console=plain`

Tail:

- `All 431 required tests passed :)`
- `BUILD SUCCESSFUL in 59s`

431 = 424 pre-existing + 7 new hazmat tests.
