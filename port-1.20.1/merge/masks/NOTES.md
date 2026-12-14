# Masks slice — gas-mask variants, hazmat hoods, rag/piss + asbestos helmets, filters

Port of the 1.7.10 mask helmets that were missing or behaviorless in `port-1.20.1`, with the
original armor stats, `HazmatRegistry` radiation values, `ArmorRegistry`/`ArmorUtil` hazard
entries and the `hfrFilter` filter slot where expressible in 1.20.1. Nothing is invented: every
number below is copied from `ArmorGasMask`, `ArmorHazmatMask`, `ModItemsArmor`, `MainRegistry`,
`HazmatRegistry`, `ArmorUtil`/`ArmorRegistry` and `ItemFilter` of the original tree.

## Files

New, all in `com.hbm.port.material.armor.mask`:

| File | Lines | Role |
|---|---|---|
| `GasMask.java` | 22 | Port of `api.hbm.item.IGasMask`: base hazards, blacklist, filter get/install/damage, applicability. |
| `GasMaskFilters.java` | 102 | `ArmorUtil` filter slot: `hfrFilter` NBT install/get/remove/damage, sneak-use removal, filter + blacklist tooltip, `hazard.*` lang-key mapping. |
| `GasMaskArmorItem.java` | 84 | `ArmorGasMask` on vanilla iron: flat rad value, base hazards, blacklist, filter delegations, sneak removal. |
| `MaskFilterItem.java` | 40 | `ItemFilter`: 20000 durability, right-click installs into the worn mask and returns the old filter. |
| `PlainMaskItem.java` | 27 | Non-filterable mask helmet on `HbmArmorItem` with its own hazard set (rad 0). |
| `MaskProtection.java` | 39 | `ArmorRegistry.getProtectionFromItem` minus the `ArmorModHandler` recursion: base + filter − blacklist. |
| `MaskRegistration.java` | 134 | Deferred register for the 10 new items; `register(IEventBus)` with idempotent guard; COMBAT tab. |
| `MaskGameTests.java` | 334 | 6 game tests: registration/stats, rad+hazards, filter protection/blacklists, filter+NBT, filter use/recipes, creative entries. |

Modified (no lang JSON, no existing test, no original, no `HbmPort.java` touched):

| File | Lines now | Change |
|---|---|---|
| `material/armor/ArmorRegistration.java` | 115 | +2: chains `MaskRegistration.register(modBus)` (same pattern as `ArmorSetRegistration`/`PoweredArmorRegistration`). |
| `material/hazmat/HazmatGasMaskItem.java` | 18 | Was a plain helmet; now extends `GasMaskArmorItem` (iron stats unchanged, rad from constructor). `gas_mask` gains the filter slot. |
| `material/hazmat/HazmatArmorItem.java` | 98 | Implements `GasMask` for helmet pieces only (`ArmorHazmatMask`): empty blacklist, filter slot, sneak removal, filter tooltip. Plate/legs/boots unchanged. |
| `material/hazmat/HazmatRegistration.java` | 183 | `gas_mask_filter` supplier is now `MaskFilterItem` (same 20000 durability, hazards PC/PF/GAS_LUNG/GAS_BLISTERING/BACTERIA); per-set helmet hazard sets passed to `HazmatArmorItem`. |

Assets/recipes/lang:

- 10 item models (`models/item/<id>.json`, generated, `layer0: hbm:item/<id>`), 10 item textures
  and 3 armor-layer textures (`asbestos_1`, `rag_damp`, `rag_piss`) copied byte-for-byte from the
  original `textures/items`/`textures/armor`.
- 10 shaped recipes (original `ArmorRecipes`/`ConsumableRecipes` patterns): the 3 gas masks,
  `mask_rag`/`mask_piss`, `asbestos_helmet`, and the 4 new filters. The base `gas_mask_filter`
  recipe stays absent, exactly as the hazmat slice left it (its `skippedRecipesAreAbsent` test
  is unmodified and still green).
- `merge/masks/lang_<code>.json` ×10 (en_us, de_de, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
  uk_ua, zh_cn): the 10 `item.hbm.*` names plus the 13 `hazard.*` keys the tooltips read, all
  values taken from the original `.lang` files (fr_fr falls back to English where the original
  fr file has no entry, matching earlier merge slices). Existing lang JSONs untouched.

## Mask / stat table (exact original values)

| Item | Material (durability factor, defense H/C/L/B, enchant, repair) | Helmet durability | Defense | Rad resist | Base hazards | Blacklist |
|---|---|---|---|---|---|---|
| `gas_mask` (existing, upgraded) | IRON vanilla (15, 2/6/5/2, 9, iron ingot) | 165 | 2 | **0.07** | SAND, LIGHT | GAS_BLISTERING |
| `gas_mask_m65` | IRON vanilla | 165 | 2 | **0.095** | SAND | GAS_BLISTERING |
| `gas_mask_olde` | IRON vanilla | 165 | 2 | 0 | — | GAS_BLISTERING |
| `gas_mask_mono` | IRON vanilla | 165 | 2 | 0 | — | GAS_LUNG, GAS_BLISTERING, BACTERIA |
| `mask_rag` | HBM_RAGS (150, 1/1/1/1, 0, `rag` — see deviations) | 1650 | 1 | 0 | PARTICLE_COARSE | n/a (no filter) |
| `mask_piss` | HBM_RAGS (150, 1/1/1/1, 0, `rag`) | 1650 | 1 | 0 | PARTICLE_COARSE, GAS_LUNG | n/a |
| `asbestos_helmet` | HBM_ASBESTOS (20, 1/4/3/1, 5, `asbestos_cloth`) | 220 | 1 | 0 | SAND, LIGHT | n/a |
| `hazmat_helmet` (existing) | HAZMAT (60, 2/5/4/1, 5, hazmat cloth) | 660 | 2 | 0.12 (0.6×0.2) | SAND | — (full hood) |
| `hazmat_helmet_red` | HAZMAT_RED (60, …, 5) | 660 | 2 | 0.2 (1.0×0.2) | SAND | — |
| `hazmat_helmet_grey` | HAZMAT_GREY (60, …, 5) | 660 | 2 | 0.4 (2.0×0.2) | SAND | — |
| `hazmat_paa_helmet` | PAA (75, 3/8/6/3, 25, plate_paa) | 825 | 3 | 0.34 (1.7×0.2) | LIGHT, SAND | — |

Filters (`ItemFilter`, all stacks to 1, 20000 durability, creative COMBAT):

| Filter | Hazards (`ArmorUtil.register`) |
|---|---|
| `gas_mask_filter` (existing, upgraded) | PARTICLE_COARSE, PARTICLE_FINE, GAS_LUNG, GAS_BLISTERING, BACTERIA |
| `gas_mask_filter_mono` | PARTICLE_COARSE, GAS_MONOXIDE |
| `gas_mask_filter_combo` | PARTICLE_COARSE, PARTICLE_FINE, GAS_LUNG, GAS_BLISTERING, BACTERIA, GAS_MONOXIDE |
| `gas_mask_filter_rag` | PARTICLE_COARSE |
| `gas_mask_filter_piss` | PARTICLE_COARSE, GAS_LUNG |

Original sources: `ArmorGasMask()` = `super(ArmorMaterial.IRON, 0, 0)` for all four gas masks;
`HazmatRegistry` lines for `gas_mask` 0.07 / `gas_mask_m65` 0.095 (mono/olde have no entry, so
0); `ArmorUtil.register` hazard lines; `ArmorGasMask.getBlacklist` (mono special, others
blistering) and `ArmorHazmatMask.getBlacklist` (empty); `HBM_RAGS`/`HBM_ASBESTOS` definitions
and repair assignments in `ModItemsArmor`/`MainRegistry`.

## Filter behaviour mapping

| 1.7.10 | Port |
|---|---|
| `ArmorUtil.installGasMaskFilter/getGasMaskFilter/removeFilter` (`hfrFilter` compound holding the full filter stack) | `GasMaskFilters` with the same key and semantics (null-safe install, `null` when absent, over-damage removes) |
| `damageGasMaskFilter` | `GasMaskFilters.damage` (drops the filter past max damage instead of negative durability) |
| `ItemFilter.onItemRightClick` (install into worn helmet, swap back the old filter) | `MaskFilterItem.use` against `EquipmentSlot.HEAD` |
| `ArmorGasMask`/`ArmorHazmatMask.onItemRightClick` sneak removal (inventory, else drop) | `GasMaskFilters.tryRemoveOnUse` in `use()` of both helmet classes |
| `ArmorRegistry.getProtectionFromItem` | `MaskProtection.getProtection` (no mod recursion) |
| `ArmorUtil.addGasMaskTooltip` + blacklist lines | `GasMaskFilters.addTooltip` (same literal English strings; `hazard.*` keys via merge lang) |

## Skipped / deviations

- **No `hazmat_mask` and no `asbestos_mask` item id exists in the original.** `ArmorHazmatMask`
  is the class of `hazmat_helmet{,_red,_grey,_paa}` — already registered by the hazmat slice and
  upgraded here with the filter slot. `asbestos_helmet` is registered; the rest of the asbestos
  set (`asbestos_plate/legs/boots`) is not a mask and stays out of this slice.
- **Custom worn models and blur overlays skipped** (`ModelGasMask`, `ModelM65`, `overlay_gasmask_*`,
  `overlay_goggles_*`, `overlay_asbestos`, `overlay_hazmat`): no client model/overlay renderer in
  the port. Gas masks therefore wear the ordinary iron layer (same deviation the hazmat slice
  recorded for `gas_mask` and the red/grey hoods); `mask_rag`/`mask_piss`/`asbestos_helmet` keep
  their original 64×32 armor layers.
- **`ArmorModHandler` attachment recursion skipped** (`attachment_mask{,_mono}` are armor mods,
  not helmets; `getGasMaskFilterRecursively` and mod-mounted masks have no port equivalent).
- **`ItemRag` is not ported**, so HBM_RAGS has no repair item (original repair `rag`); documented
  in code and asserted in the tests. Asbestos repair (`asbestos_cloth`) resolves normally.
- **Fire behaviour of the asbestos set skipped**: it lives in `DamageResistanceHandler`
  (full-set FIRE category), which is not ported; the legacy `ArmorAsbestos` class (extinguish +
  fire immunity) is dead code in the original — nothing instantiates it, the worn helmet is a
  plain `ArmorFSB`.
- **Filter screw sound skipped**: `NTMSounds.FILTER_SCREW` has no ported sound event.
- **Non-helmet hazmat pieces** return empty hazard protection, matching the
  original where only the helmets implement `IGasMask`.
- The base `gas_mask_filter` crafting recipe remains absent (pre-existing hazmat-slice decision).
- Tooltips for the asbestos/rag masks: the original `ArmorFSB`/`ModArmor` hazard tooltip lines
  (`hazard.prot`/`hazard.noprot`) are not rendered by the port's armor classes in general; the
  mask hazards are exposed through `MaskProtection` instead. The `hazard.*` keys are in the merge
  lang files for the gas-mask blacklist tooltip.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` (run/world deleted first), output in
`TEST_OUTPUT.txt`: **1466 tests** (1460 existing + 6 new `MaskGameTests`), all required tests
passed, BUILD SUCCESSFUL. Run 1 failed only on a bug in this slice's own sneak-use test (held the
filter instead of the mask); run 2 passed all mask tests but flaked on the unrelated pre-existing
`placementfacingmatchestheoriginalmetadatatable` (passed in runs 1 and 3); run 3 (saved) is fully
green. No commit made.
