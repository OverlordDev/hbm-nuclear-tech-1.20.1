# rbmkpellet1 — RBMK pellets and the 255 SILEX pellet recipes

Worktree `wt-rbmkpellet1`, base commit `a6ce26e1e`, project `port-1.20.1`.
Originals read completely: `items/machine/ItemRBMKPellet.java`, `items/special/ItemNuclearWaste.java`,
`items/ModItems.java` (declarations 1002-1033, constructions 2973-3004, 3022-3276, registrations
5339-5370), `items/machine/ItemRBMKRod.java`, `hazard/HazardRegistry.java` (constants 74-126,
`registerRBMKPellet` calls 397-428, helper 553-562), `hazard/modifier/HazardModifierRBMKRadiation.java`,
`inventory/recipes/SILEXRecipes.java` (loop lines 120-475, waste table 477-649, remaining 651-668,
lookups 680-770), `TileEntitySILEX.process`, `crafting/handlers/RBMKFuelCraftingHandler.java`,
`crafting/RodRecipes.java` (RBMK rod assembly), `handler/nei/RBMKRodDisassemblyHandler.java`, and all
ten original `assets/hbm/lang` `.lang` files. Context: `merge/audit_gaps2/REPORT.md` §B#1, §C SILEX,
§G#1, `merge/oreproc2/NOTES.md` §6, existing port `RbmkItems`/`RbmkFuelRodItem`/Silex code.

`HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals and unrelated tests were
not edited. No commit was made.

## 1. Items and variants (32 ids)

New package `com.hbm.port.item.rbmkpellet`:

- `RbmkPelletType.java` — the 32 enum rows in original `ModItems` declaration order with full name,
  xenon flag, base/depleted radiation and digamma.
- `RbmkPelletItem.java` — port of `ItemRBMKPellet`.
- `RbmkPelletRegistration.java` — guarded `register(IEventBus)` plus `@Mod.EventBusSubscriber`
  `FMLConstructModEvent` self-registration (`onConstruct`). **Merge call:**
  `RbmkPelletRegistration.register(modBus);` in `HbmPort` (guard makes it a no-op next to the
  subscriber). It registers the 32 items and the `rbmk_fuel_crafting` recipe serializer.
- `RbmkFuelCraftingRecipe.java` — port of `RBMKFuelCraftingHandler` (§2).
- `RbmkPelletGameTests.java` — the 9-test `rbmkpellet1` batch.

Representation: the original was one item per family with metadata 0..9 (10 states) or 0..4 for
the five `disableXenon()` families. 1.20.1 has no item metadata, so the stack stores the original
damage value in NBT tag `RbmkPelletDamage` plus a matching `CustomModelData` value for states != 0;
state 0 is an untagged stack. The 32 registry ids, `item.hbm.<id>` description keys, stack size 64,
COMMON rarity, no container/durability, full names and tooltips are the original ones. Creative:
the original `controlTab` maps to `INGREDIENTS` like the existing port RBMK fuel-rod items; the
tab receives the original `getSubItems` list (295 stacks: states 0..9 for 27 xenon families and
0..4 for the five disabled families, in declaration order).

| id | en_US lang name | `fullName` tooltip line | states | base / depleted rad | digamma | SILEX rows |
|---|---|---|---:|---|---:|---:|
| `rbmk_pellet_ueu` | NU Fuel Pellet | Unenriched Uranium | 10 | 0.175 / 150 | 0 | 10 |
| `rbmk_pellet_meu` | MEU Fuel Pellet | Medium Enriched Uranium-235 | 10 | 0.25 / 161.25 | 0 | 10 |
| `rbmk_pellet_heu233` | HEU-233 Fuel Pellet | Highly Enriched Uranium-233 | 10 | 2.5 / 232.5 | 0 | 10 |
| `rbmk_pellet_heu235` | HEU-235 Fuel Pellet | Highly Enriched Uranium-235 | 10 | 0.5 / 225 | 0 | 10 |
| `rbmk_pellet_uzh` | UZrH Fuel Pellet | Uranium Zirconium Hydride | 10 | 0.0625 / 150 | 0 | 10 |
| `rbmk_pellet_thmeu` | ThMEU Fuel Pellet | Thorium with MEU Driver Fuel | 10 | 0.875 / 131.25 | 0 | 10 |
| `rbmk_pellet_lep` | LEP Fuel Pellet | Low Enriched Plutonium-239 | 10 | 2.125 / 187.5 | 0 | 10 |
| `rbmk_pellet_mep` | MEP Fuel Pellet | Medium Enriched Plutonium-239 | 10 | 3.125 / 225 | 0 | 10 |
| `rbmk_pellet_hep239` | HEP-239 Fuel Pellet | Highly Enriched Plutonium-239 | 10 | 2.5 / 243.75 | 0 | 10 |
| `rbmk_pellet_hep241` | HEP-241 Fuel Pellet | Highly Enriched Plutonium-241 | 10 | 12.5 / 262.5 | 0 | 10 |
| `rbmk_pellet_lea` | LEA Fuel Pellet | Low Enriched Americium-242 | 10 | 2.375 / 195 | 0 | 0 |
| `rbmk_pellet_mea` | MEA Fuel Pellet | Medium Enriched Americium-242 | 10 | 4.5 / 228.75 | 0 | 0 |
| `rbmk_pellet_hea241` | HEA-241 Fuel Pellet | Highly Enriched Americium-241 | 10 | 4.25 / 251.25 | 0 | 0 |
| `rbmk_pellet_hea242` | HEA-242 Fuel Pellet | Highly Enriched Americium-242 | 10 | 4.75 / 255 | 0 | 0 |
| `rbmk_pellet_men` | MEN Fuel Pellet | Medium Enriched Neptunium-237 | 10 | 0.75 / 168.75 | 0 | 10 |
| `rbmk_pellet_hen` | HEN Fuel Pellet | Highly Enriched Neptunium-237 | 10 | 1.25 / 225 | 0 | 10 |
| `rbmk_pellet_mox` | MOX Fuel Pellet | Mixed MEU & LEP Oxide | 10 | 1.25 / 191.25 | 0 | 10 |
| `rbmk_pellet_les` | LES Fuel Pellet | Low Enriched Schrabidium-326 | 10 | 2.925 / 183.75 | 0 | 10 |
| `rbmk_pellet_mes` | MES Fuel Pellet | Medium Enriched Schrabidium-326 | 10 | 2.925 / 225 | 0 | 10 |
| `rbmk_pellet_hes` | HES Fuel Pellet | Highly Enriched Schrabidium-326 | 10 | 2.925 / 375 | 0 | 10 |
| `rbmk_pellet_leaus` | LEAus Fuel Pellet | Low Enriched Australium (Tasmanite) | 10 | 0 / 281.25 | 0 | 10 |
| `rbmk_pellet_heaus` | HEAus Fuel Pellet | Highly Enriched Australium (Ayerite) | 10 | 0 / 243.75 | 0 | 10 |
| `rbmk_pellet_po210be` | Po210Be Neutron Source Pellet | Polonium-210 & Beryllium Neutron Source | 5 | 112.5 / 11.25 | 0 | 5 |
| `rbmk_pellet_ra226be` | Ra226Be Neutron Source Pellet | Radium-226 & Beryllium Neutron Source | 5 | 11.25 / 4.5 | 0 | 5 |
| `rbmk_pellet_pu238be` | Pu238Be Neutron Source Pellet | Plutonium-238 & Beryllium Neutron Source | 10 | 15 / 22.5 | 0 | 10 |
| `rbmk_pellet_balefire_gold` | Flashgold Fuel Pellet | Antihydrogen in a Magnetized Gold-198 Lattice | 5 | 250 / 75000 | 0 | 5 |
| `rbmk_pellet_flashlead` | Flashlead Fuel Pellet | Antihydrogen confined by a Magnetized Gold-198 and Lead-209 Lattice | 5 | 6250 / 50 | 0 | 5 |
| `rbmk_pellet_balefire` | Balefire Fuel Pellet | Draconic Flames | 5 | 150000 / 15000000 | 0 | 5 |
| `rbmk_pellet_zfb_bismuth` | Bismuth ZFB Pellet | Zirconium Fast Breeder - LEU/HEP-241#Bi | 10 | 1.25 / 37.5 | 0 | 10 |
| `rbmk_pellet_zfb_pu241` | Pu-241 ZFB Pellet | Zirconium Fast Breeder - HEU-235/HEP-240#Pu-241 | 10 | 0.25 / 56.25 | 0 | 10 |
| `rbmk_pellet_zfb_am_mix` | Fuel Grade Americium ZFB Pellet | Zirconium Fast Breeder - HEP-241#MEA | 10 | 1.25 / 75 | 0 | 10 |
| `rbmk_pellet_drx` | §cDigamma Fuel Pellet§r | §kcan't you hear, can't you hear the thunder? | 10 | 150000 / 15000000 | 1/24 | 10 |

The five `disableXenon()` families are `po210be`, `ra226be`, `balefire_gold`, `flashlead`,
`balefire`. The four families with no original SILEX row are `lea`, `mea`, `hea241`, `hea242`.

### Tooltips and hazards

`appendHoverText` reproduces the original `addInformation` lines verbatim with legacy formatting:
italic `fullName`; `§8§oPellet for recycling`; then state label (`§6Brand New`, `§eBarely
Depleted`, `§aModerately Depleted`, `§2Highly Depleted`, `§8Fully Depleted`); and for states 5..9
`§5High Xenon Poison`. Static `rectify(meta) = abs(meta) % 10` and `hasXenon(meta) = rectify(meta)
>= 5` are kept.

Radiation is the original `HazardModifierRBMKRadiation` pellet branch. `HazardRegistry` gained the
original constants `UZH=0.125`, `AMF=4.75`, `SAF=5.85`, `BF=300000`, `AU198=500`, `PB209=10000`,
`XE135=1250`, `RADSOURCE_MULT=3`, `PO210BE/RA226BE/PU238BE` and its `getRadiation(ItemStack)`
dispatches to `RbmkPelletItem.radiation(stack)`:

- `level = base + (depleted - base) * ((state % 5) / 4F)`, where base/depleted are the exact
  `registerRBMKPellet` expressions (`material * billet`, `wst * billet * factor`, ...).
- state >= 5 (xenon states) adds `XE135 * NUGGET = 125`; the depletion interpolation uses
  `state % 5` exactly as the original (states i and i+5 have the same depletion, only xenon differs).
- The original `linear` flag is ignored in the pellet branch of the modifier; the interpolation is
  linear for every family.
- `digamma = 1/24` only for `rbmk_pellet_drx`; every pellet has blinding 0. The port still has no
  digamma consumer, so this is data only (`RbmkPelletType.digamma`, pinned by test), as are the
  already documented waste HOT hazards.
- No ore-dictionary entries existed for pellets in the original; no item tags were added.
- The original `ItemNuclearWaste` dropped-item replacement (`EntityItemWaste`, infinite lifespan)
  is not ported, following the port's existing waste-item precedent.

### Assets and lang fragments

- 38 textures copied byte-identically from original `assets/hbm/textures/items/` to port
  `assets/hbm/textures/item/`: 32 `rbmk_pellet_<suffix>.png` base textures plus
  `rbmk_pellet_overlay_e0..e4.png` and `rbmk_pellet_overlay_xenon.png`. SHA-256 hashes are pinned
  in `RbmkPelletGameTests`. Other unrelated textures in the original folder (`rbmk_pellet_grayscale`,
  `rbmk_pellet_zirconium*`) are not referenced by `ItemRBMKPellet` and were not copied.
- 295 generated state models `assets/hbm/models/item/rbmk_pellet_<suffix>[_<state>].json` (state 0
  uses the item id). State 0 is the item model; its `overrides` map `custom_model_data` 1..9 (or
  1..4) to the variant models. Every state model is `minecraft:item/generated` with `layer0` =
  base texture, `layer1` = overlay `e(state % 5)`, and `layer2` = xenon overlay for states 5..9.
- Language fragments `merge/rbmkpellet1/lang_<code>.json` for `de_de`, `en_us`, `fr_fr`, `it_it`,
  `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`: 32 keys each (`item.hbm.rbmk_pellet_*`
  only), values copied verbatim from the matching original `.lang` name, with `en_US` fallback for
  the original missing keys (`de_DE` lacks `flashlead`; `it_IT` and `pl_PL` lack `uzh`; `fr_FR` has
  none of the 32 keys). Existing port lang JSONs were not edited; merge step folds the fragments.

## 2. Crafting recipe — `RBMKFuelCraftingHandler`

The original pellet-producing crafting recipe is the special recycler in
`crafting/handlers/RBMKFuelCraftingHandler.java`; the port adds `RbmkFuelCraftingRecipe`
(`hbm:rbmk_fuel_crafting`, `data/hbm/recipes/rbmk_fuel_crafting.json`, type `hbm:rbmk_fuel_crafting`).
It is a shapeless special crafting recipe (no pattern, `isSpecial()` true, empty `getIngredients`,
`getResultItem` empty as the original `getRecipeOutput` null):

- `matches`: exactly one non-empty stack in the grid; it must be an RBMK fuel rod mapped to one of
  the 32 pellet families and have hull heat < 50 and core heat < 50. The 32 rod-to-pellet bindings
  are the original `ItemRBMKRod(pellet)` arguments; `rbmk_fuel_test` has no pellet and is unmapped.
- `assemble`: returns `ItemStack.EMPTY` when enrichment > 0.99 or the rod is hot; otherwise 8
  pellets of the mapped family with damage state
  `4 - clamp(ceil(enrichment * 5 - 1), 0, 4) + (poisonLevel >= 0.5 ? 5 : 0)`.
  This includes the original quirk that the `+5` poison flag is applied even for a five-state
  `disableXenon` pellet family.

No machine recipes were added (anvil/press/assembly counts unchanged). The original
`RodRecipes` RBMK rod assembly (empty rod + billets / drx) and NEI-only
`RBMKRodDisassemblyHandler` do not involve pellet items and remain outside this slice; the port
already had the RBMK rods/`rbmk_fuel_empty` items. Only one special crafting recipe file was added.

## 3. SILEX table — 295 original rows, 294 loaded, 1 skipped

`SilexRecipes` now iterates the original RBMK loop in its original table position (after the base
rows, before the waste table): 51 entries × 5 damage states = 255 entries. Constants:

- `ENUMERATED_RECIPES = 40` (13 base + 24 waste + 3 extra; unchanged)
- `RBMK_ENTRIES = 51`, `RBMK_DAMAGE_STATES = 5`, `RBMK_RECIPES = 255`
- `ORIGINAL_RECIPES = 295`
- `portedCount() = 294`, `examinedCount() = 295`, `skippedCount() = 1`
- `skippedReasons() = {"missing ore_tikite block": 1}`; the RBMK skip category and
  `SKIPPED_RBMK_RECIPES` mechanism were removed.

The only remaining skipped row is the original `ore_tikite` block input (`missing ore_tikite
block`, block still kept out by the ore slices). The four registered pellet families with no
original SILEX row (`lea`, `mea`, `hea241`, `hea242`) are not counted as skipped.

Pellet SILEX input keys are the canonical pellet stacks (`RbmkPelletItem.make(type, state)`);
`getOutput` normalizes any pellet stack's `RbmkPelletDamage` state, so both tagged state stacks and
untagged fresh stacks resolve. `SilexEntity` still processes the input unchanged (one input stack
consumed, weighted output selected by `recipeIndex`, `recipeIndex += 137`); SILEX did not mutate
pellet damage states in the original, so there is no damage-state transition in SILEX. To make the
state survive world reloads, `SilexKey.save/load` now writes/reads the stack tag under `stackTag`
(in addition to the original `item`/`meta` keys). Real `SilexEntity` load (original 600 mB PEROXIDE
cost for pellets, 100 mB per craft), IR/UV progress speeds, weighted picks and NBT round trip are
covered by tests.

Notation below: all ids are `hbm:<id>` except `gold_nugget` = `minecraft:gold_nugget`; every
output stack is count 1 and the number after `:` is its weight; `i = state % 5` (0..4); unqualified
weights are expressions in `i`. All 28 recipe families use produced/consumed = 600/100 except
`balefire` = 400/100. Laser: `IR`, `VISIBLE`, `UV`, `GAMMA` are the original int arguments 1, 2, 3,
4 mapped to the port `FelWavelength` enum (same original enum order). State `i` is the normal row;
state `i+5` is the xenon row (xenon families only).

| family | laser | normal state `i` outputs (id:weight) | xenon state `i+5` outputs |
|---|---|---|---|
| `ueu` | IR | nugget_uranium:86-11i, (i<2?nugget_pu239:nugget_pu_mix):10+3i, nuclear_waste_long_tiny_uranium235:2+3i, nuclear_waste_short_tiny_uranium235:2+5i | powder_xe135_tiny:1, nugget_uranium:86-11i, (i<2?nugget_pu239:nugget_pu_mix):10+3i, long_tiny_uranium235:2+3i, short_tiny_uranium235:1+5i |
| `meu` | IR | nugget_uranium_fuel:84-16i, (i<1?nugget_pu239:nugget_pu_mix):6+4i, long_tiny_uranium235:4+5i, short_tiny_uranium235:6+7i | powder_xe135_tiny:1, nugget_uranium_fuel:83-16i, (i<1?pu239:pu_mix):6+4i, long_tiny_uranium235:4+5i, short_tiny_uranium235:6+7i |
| `heu233` | IR | nugget_u233:90-20i, long_tiny_uranium233:4+8i, short_tiny_uranium233:6+12i | powder_xe135_tiny:1, nugget_u233:89-20i, long_tiny_uranium233:4+8i, short_tiny_uranium233:6+12i |
| `heu235` | IR | nugget_u235:90-20i, long_tiny_uranium235:4+8i, short_tiny_uranium235:6+12i | powder_xe135_tiny:1, nugget_u235:89-20i, long_tiny_uranium235:4+8i, short_tiny_uranium235:6+12i |
| `uzh` | IR | nugget_zirconium:75, nugget_uranium_fuel:20-4i, nugget_pu_mix:3+3i, long_tiny_uranium235:1+i, short_tiny_uranium235:1+i | powder_xe135_tiny:1, nugget_zirconium:75, nugget_uranium_fuel:19-4i, nugget_pu_mix:3+3i, long_tiny_uranium235:1+i, short_tiny_uranium235:1+i |
| `thmeu` | IR | nugget_thorium_fuel:84-20i, nugget_u233:6+4i, long_tiny_thorium:10+16i | powder_xe135_tiny:1, nugget_thorium_fuel:83-20i, nugget_u233:6+4i, long_tiny_thorium:10+16i |
| `lep` | IR | nugget_plutonium_fuel:84-14i, (i<1?nugget_pu239:nugget_pu_mix):6+2i, short_tiny_plutonium239:7+8i, short_tiny_plutonium240:3+4i | powder_xe135_tiny:1, nugget_plutonium_fuel:83-14i, (i<1?pu239:pu_mix):6+2i, short_tiny_plutonium239:7+8i, short_tiny_plutonium240:3+4i |
| `mep` | IR | nugget_pu_mix:85-20i, short_tiny_plutonium239:10+10i, short_tiny_plutonium240:5+5i | powder_xe135_tiny:1, nugget_pu_mix:84-20i, short_tiny_plutonium239:10+10i, short_tiny_plutonium240:5+5i |
| `hep239` | IR | nugget_pu239:85-20i, short_tiny_plutonium239:15+20i | powder_xe135_tiny:1, nugget_pu239:84-20i, short_tiny_plutonium239:15+20i |
| `hep241` | VISIBLE | nugget_pu241:85-20i, short_tiny_plutonium241:15+20i | powder_xe135_tiny:1, nugget_pu241:84-20i, short_tiny_plutonium241:15+20i |
| `men` | IR | nugget_neptunium_fuel:84-14i, (i<1?nugget_pu239:nugget_pu_mix):6+2i, long_tiny_neptunium:4+5i, short_tiny_neptunium:6+7i | powder_xe135_tiny:1, nugget_neptunium_fuel:83-14i, (i<1?pu239:pu_mix):6+2i, long_tiny_neptunium:4+5i, short_tiny_neptunium:6+7i |
| `hen` | IR | nugget_neptunium:90-20i, long_tiny_neptunium:4+8i, short_tiny_neptunium:6+12i | powder_xe135_tiny:1, nugget_neptunium:89-20i, long_tiny_neptunium:4+8i, short_tiny_neptunium:6+12i |
| `mox` | IR | nugget_mox_fuel:84-20i, nugget_pu_mix:6+4i, long_tiny_uranium235:2+3i, short_tiny_uranium235:3+5i, short_tiny_plutonium239:5+8i | powder_xe135_tiny:1, nugget_mox_fuel:83-20i, nugget_pu_mix:6+4i, long_tiny_uranium235:2+3i, short_tiny_uranium235:3+5i, short_tiny_plutonium239:5+8i |
| `leaus` | VISIBLE | nugget_australium_lesser:90-20i, nugget_lead:6+12i, nugget_pb209:4+8i | powder_xe135_tiny:1, nugget_australium_lesser:89-20i, nugget_lead:6+12i, nugget_pb209:4+8i |
| `heaus` | VISIBLE | nugget_australium_greater:90-20i, nugget_au198:5+10i, gold_nugget:3+6i, nugget_pb209:2+4i | powder_xe135_tiny:1, nugget_australium_greater:89-20i, nugget_au198:5+10i, gold_nugget:3+6i, nugget_pb209:2+4i |
| `les` | VISIBLE | nugget_les:90-20i, long_tiny_neptunium:2+3i, short_tiny_neptunium:2+5i, long_tiny_schrabidium:1+2i, short_tiny_schrabidium:1+2i, powder_coal_tiny:4+8i | identical to normal state (no xenon output, original TODO note) |
| `mes` | VISIBLE | nugget_schrabidium_fuel:90-20i, long_tiny_neptunium:1+3i, short_tiny_neptunium:2+4i, long_tiny_schrabidium:1+3i, short_tiny_schrabidium:2+4i, powder_coal_tiny:4+6i | identical to normal state (no xenon output) |
| `hes` | VISIBLE | nugget_hes:90-20i, long_tiny_neptunium:1+2i, short_tiny_neptunium:1+3i, long_tiny_schrabidium:2+5i, short_tiny_schrabidium:4+6i, powder_coal_tiny:2+4i | identical to normal state (no xenon output) |
| `balefire` | UV | powder_balefire:90-20i, nuclear_waste_tiny:10+20i (400 mB) | — (5-state family) |
| `balefire_gold` | VISIBLE | nugget_au198:90-20i, powder_balefire:10+20i | — (5-state family) |
| `flashlead` | VISIBLE | nugget_au198:44-10i, nugget_pb209:44-10i, nugget_bismuth:1+6i, nugget_mercury:1+6i, nugget_gh336:10+8i | — (5-state family) |
| `po210be` | IR | nugget_polonium:45-10i, nugget_beryllium:45-10i, nugget_lead:5+10i, powder_coal_tiny:5+10i | — (5-state family) |
| `pu238be` | IR | nugget_pu238:45-10i, nugget_beryllium:45-10i, nugget_lead:3+5i, nuclear_waste_tiny:2+5i, powder_coal_tiny:5+10i | powder_xe135_tiny:1, nugget_pu238:44-10i, nugget_beryllium:45-10i, nugget_lead:3+5i, nuclear_waste_tiny:2+5i, powder_coal_tiny:5+10i |
| `ra226be` | IR | nugget_ra226:45-10i, nugget_beryllium:45-10i, nugget_lead:3+5i, nugget_polonium:2+5i, powder_coal_tiny:5+10i | — (5-state family) |
| `drx` | GAMMA | undefined:1, undefined:1, undefined:1, undefined:1, undefined:1, undefined:1 | same six undefined:1 outputs |
| `zfb_bismuth` | VISIBLE | nugget_uranium:50-10i, nugget_pu241:50-10i, nugget_bismuth:50+20i, nugget_zirconium:150 | powder_xe135_tiny:3, nugget_uranium:50-10i, nugget_pu241:50-10i, nugget_bismuth:50+20i, nugget_zirconium:147 |
| `zfb_pu241` | VISIBLE | nugget_u235:50-10i, nugget_pu240:50-10i, nugget_pu241:50+20i, nugget_zirconium:150 | powder_xe135_tiny:3, nugget_u235:50-10i, nugget_pu240:50-10i, nugget_pu241:50+20i, nugget_zirconium:147 |
| `zfb_am_mix` | VISIBLE | nugget_pu241:100-20i, nugget_am_mix:50+20i, nugget_zirconium:150 | powder_xe135_tiny:3, nugget_pu241:100-20i, nugget_am_mix:50+20i, nugget_zirconium:147 |

`nuclear_waste_long_tiny_<class>` / `nuclear_waste_short_tiny_<class>` are the port's flattened
waste ids (e.g. `hbm:nuclear_waste_long_tiny_uranium235`), and `undefined` is the existing
`hbm:undefined` item. An independent parser check of the original loop versus the port table found
0 missing, 0 extra, 0 differing entries out of 255.

## 4. Test assertion updates

Existing tests changed (only the SILEX count test):

- `SilexGameTests.recipeTableAccountsForEveryOriginalEntry`: original counts updated from
  `portedCount()=39`, `examinedCount()=40`, `skippedCount()=256`,
  `reasons["no rbmk_pellet_* items (255 original RBMK recipes)"]=255`, `entries().size()=39` to
  `ORIGINAL_RECIPES=295`, `ENUMERATED_RECIPES=40`, `RBMK_RECIPES=255`, `RBMK_ENTRIES=51`,
  `RBMK_DAMAGE_STATES=5`, `portedCount()=294`, `examinedCount()=295`, `skippedCount()=1`,
  `reasons={"missing ore_tikite block":1}`, `entries().size()=294`; its history comment now
  describes the 294/295 coverage after this slice. No other existing test assertion changed.

New batch `rbmkpellet1` in `RbmkPelletGameTests` (9 tests; clock batch line `rbmkpellet1:1`):

1. `pelletRegistrationIdsVariantsStacksAndCreativeTabMatchOriginal` — 32 ids/order, description
   keys, 64-stack COMMON non-damageable item, 27×10 + 5×5 states/tags/CustomModelData, 295
   creative stacks/order.
2. `pelletTooltipsAndRadiationHazardsMatchOriginal` — exact 3/4-line tooltips for every family and
   state; base/depleted/digamma constants and exact 295 state radiations including xenon +125.
3. `pelletTexturesModelsAndLangFragmentsMatchOriginal` — all 38 texture SHA-256 hashes, all 295
   layered state models and overrides/layers, ten lang fragments 32 keys each with exact en_US
   names and missing-key fallbacks.
4. `rbmkFuelCraftingRecipeMatchesOriginal` — special recipe load, all 33 rod mappings (32 + test
   unmapped), 5 enrichment states, xenon boundary at poison 50/49.999, fresh >0.99 blocked, hot
   core/hull rejected, multi-stack/foreign/test-rod rejected, recipe-manager selection.
5. `silexTableAccountsForAll295RecipesWithOnlyOreTikiteSkipped` — constants, 294/295/1/255 counts,
   exact skip map, 255 unique pellet entry keys.
6. `pelletSilexRecipesMatchOriginalForEveryFamilyAndDamageState` — every family × state 0..9:
   exact produced/consumed/laser/output order/count/weights against an independent reference;
   no-recipe families return null for all states; fresh tagless resolution; DRX six undefined
   picks/GAMMA, balefire 400/UV, LES/MES/HES xenon identical.
7. `realSilexProcessesPortedPelletRecipes` — real `SilexEntity`: 21-tick load of 600 mB, 100 mB
   craft, IR 1/tick and NULL gate, UEU state 2 weighted pick nugget_uranium, HEU233 state 8
   powder_xe135_tiny, PO210BE state 4 (five-state family) nugget_polonium.
8. `silexPersistsPelletDamageStateAcrossNbtRoundTrip` — `stackTag` NBT written/read, detached
   entity load restores state 7/buffer/recipeIndex and resolves the xenon recipe; loading into a
   placed SILEX and ticking UV completes the 500 mB remaining craft with powder_xe135_tiny.
9. `skippedRemainderIsOnlyTheOreTikiteRow` — single skip reason, ore_tikite block/item really
   absent, four no-recipe pellet families have no SILEX entries for any state, and the 255-key
   pellet set contains the expected boundary keys.

Total GameTests: 2510 pre-existing + 9 new = 2519; all 2519 passed.

## 5. Verification and deviations

Verification: deleted `run/world` before runs, ran
`.\gradlew.bat build runGameTestServer --console=plain` in `wt-rbmkpellet1\port-1.20.1`.
Run history: run 1 failed one new test (`silexPersists...` expected 4 outputs for xenon UEU state
7); run 2 exposed the test asserting unsaved `progress`; run 3 attempted to tick a detached
`SilexEntity` (no level, so `tick` returned); run 4 all 9 new tests passed and only the known
unrelated flake `parasitemaggotisarthropodandhunts` failed; run 5 after rerun: **All 2519 required
tests passed**, `BUILD SUCCESSFUL in 14m 3s`. See `TEST_OUTPUT.txt`.

Deviations / notes:

- Metadata damage states become NBT `RbmkPelletDamage` + `CustomModelData` with per-state layered
  item models instead of 1.7.10 metadata/render-pass icons; the state values, textures and layer
  order are exact. Client rendering was not visually verified (dedicated-server GameTest only).
- `controlTab` maps to `INGREDIENTS` (matching existing port `RbmkItems` fuel rods); original
  `getSubItems` count/order is preserved.
- `EntityItemWaste` custom drop/lifespan on `ItemNuclearWaste` is not ported (existing port waste
  precedent).
- `SilexKey` NBT gained `stackTag` to persist arbitrary item NBT (needed for pellet state); the
  existing `item`/`meta`/`fluid` keys are untouched. SILEX progress was never persisted by the
  original/port and stays that way.
- `RBMKFuelCraftingRecipe.getResultItem` returns empty (original `getRecipeOutput` null); recipe
  manager selection still works because `isSpecial()` recipes are not recipe-book synced.
- The original `+5` poison metadata formula applies even to five-state `disableXenon` families;
  the port preserves that behaviour.
- Digamma 1/24 for `drx` is stored/tested data only; no digamma hazard consumer exists in the port
  yet. Blinding is 0 for all pellets in the original.
- `RBMKFuelCraftingHandler` (recipe for pellets) was ported; original `RBMKRodDisassemblyHandler`
  is NEI display only, and `RodRecipes` RBMK rod assembly does not reference pellets and remains
  outside this slice's scope.
- Existing lang JSONs untouched; new names live only in `merge/rbmkpellet1/lang_*.json`.
