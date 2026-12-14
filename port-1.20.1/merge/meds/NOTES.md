# Medicine items slice (1.7.10 -> 1.20.1)

Package: `com.hbm.port.item.med`. Entry point: `MedRegistration.register(IEventBus)`;
`HbmPort.java` is not edited -- the slice self-registers from `FMLConstructModEvent` through
`@Mod.EventBusSubscriber` and the `registered` guard makes the later merge call harmless.

Original sources: `com.hbm.items.food.ItemPill` (pills), `com.hbm.items.special.ItemSyringe`
(metal syringes, med bag, taint syringe), `com.hbm.items.special.ItemSimpleConsumable`
(antidote/poison/awesome syringes, the four IV bags), `com.hbm.items.food.ItemLemon`
(ipecac/PTSD, already ported by the food slice), `com.hbm.potion.HbmPotion` (estradiol, taint,
potionsickness), `ModItems` stacks/rarities, `com.hbm.util.EnchantmentUtil` (XP math).

## Files

New Java (`src/main/java/com/hbm/port/item/med/`):

- `MedRegistration.java` -- 15 items, 3 effects, creative tab (`FOOD_AND_DRINKS`, like the
  medical slice), container lookup/give helpers, `item(path)` accessor.
- `PillHerbalItem.java` / `PillRedItem.java` -- extend the medical slice's `PillItem`
  (10-tick use, shrink on finish).
- `MedBagItem.java` -- instant full heal + cleanse.
- `MetalSyringeItem.java` -- the four metal syringes (parameterised heal/effects/tooltip),
  self-use and `hurtEnemy`, hand-return of `syringe_metal_empty` when the stack runs out.
- `SimpleSyringeItem.java` -- antidote / poison / awesome (`Kind` enum), returns `syringe_empty`.
- `TaintSyringeItem.java` -- self/hit taint + nausea, returns `syringe_metal_empty` and
  `bottle2_empty`.
- `IvItem.java` -- the four IV bags (`Kind` enum) with the original EnchantmentUtil XP table.
- `TaintMobEffect.java` -- taint tick damage (1/40 chance, even durations).
- `MedDamage.java` -- `hbm:euthanized` and `hbm:taint` damage-type keys.
- `MedGameTests.java` -- 11 game tests.

New resources:

- 15 item models (`models/item/<id>.json`, `item/generated`) and 15 original textures
  (`textures/item/<id>.png` copied byte-for-byte from the 1.7.10 assets).
- `data/hbm/damage_type/euthanized.json` and `taint.json` (`scaling: never`, message ids from
  the original damage sources). Two values appended to the shared
  `data/minecraft/tags/damage_type/bypasses_armor.json` -- the only shared-file edit besides
  the test fix below.
- Language fragments `merge/meds/lang_<code>.json` (script `merge/meds/build_lang.py`):
  23 keys each for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn`,
  values from the original `.lang` files with en_US fallback per missing key, `$` breaks in
  the herbal desc converted to `\n`. **Integrator: merge these into the main lang JSONs.**

## Item / effect table (original values, all stack 64 unless noted)

Items use the original consumable tab in 1.7.10; the port puts them in `FOOD_AND_DRINKS`.

| Id | Original class / use | Effect on use (server) | Container return |
|---|---|---|---|
| `pill_herbal` | `ItemPill(0)`, 10-tick use | -100 RAD (`EntityRadiation`); nausea 200/0, weakness 12000/2, mining fatigue 12000/2, poison 100/2, potionsickness 12000/0 | consumed |
| `pill_red` | `ItemPill(0)`, 10-tick use | estradiol 72000/0, ambient | consumed |
| `med_bag` | `ItemSyringe`, instant | heal to full; remove blindness, nausea, mining fatigue, hunger, slowness, poison, weakness, wither, radiation | consumed |
| `syringe_metal_stimpak` | `ItemSyringe`, instant + hit | heal 5 | `syringe_metal_empty` (hand if stack empties, else inventory) |
| `syringe_metal_medx` | same | resistance 4800/2 | same |
| `syringe_metal_psycho` | same | resistance 2400/0, strength 2400/0 | same |
| `syringe_metal_super` | same | heal 25, slowness 200/0 | same |
| `syringe_antidote` | `ItemSimpleConsumable`, instant + hit | remove all effects | `syringe_empty` to inventory |
| `syringe_poison` | same | 30 damage, `hbm:euthanized`, bypasses armor | `syringe_empty` |
| `syringe_awesome` | same, rarity uncommon | regeneration 1000/9, resistance 1000/9, fire resistance 1000/0, strength 1000/24, haste 1000/9, speed 1000/6, jump boost 1000/9, health boost 1000/9, absorption 1000/4, radx 1000/9, nausea 100/4 | `syringe_empty` |
| `syringe_taint` | `ItemSyringe`, instant + hit | taint 1200/0, nausea 100/0 | `syringe_metal_empty` + `bottle2_empty` |
| `iv_empty` | `ItemSimpleConsumable`, instant, real players only | -5 health (lethal at <=5 via magic death) | `iv_blood` |
| `iv_blood` | same | heal 5 | `iv_empty` |
| `iv_xp_empty` | same, needs >=100 XP total | -100 XP (original cap table) | `iv_xp` |
| `iv_xp` | same | +100 XP | `iv_xp_empty` |

New effects (ids `hbm:estradiol`, `hbm:taint`, `hbm:potionsickness`):

- estradiol: beneficial, `0xEB2C2C`, marker only (original readers are the unported
  reinforced-chestplate bonus and sword ability).
- taint: harmful, `0x800080`, ticks on even remaining durations, 1/40 chance of
  `amplifier + 1` taint damage per tick.
- potionsickness: beneficial, `0xFF8080`, marker only.

## Reused instead of duplicated (already ported by earlier slices)

- `med_ipecac`, `med_ptsd`: registered by the food slice (`FoodRegistration`) as 0-nutrition
  foods applying hunger 50/49 -- the whole expressible `ItemLemon` effect (vomit particle and
  sound already documented as skipped there). Not re-registered; `MedGameTests` asserts the
  food behaviour through this slice instead. (The original `ItemLemon` constructor's
  always-edible check compares against the not-yet-assigned static fields, so in practice the
  items were never always-edible; the food slice's `false` matches.)
- `syringe_empty`, `syringe_metal_empty`: plain items from `MissingItems2Registration`;
  containers are looked up from the registry at use time.
- `bottle2_empty`: same, from `MissingItems2Registration`.

## Skipped / deviations

- **`syringe_mkunicorn` is not registered.** Its only branch (hit use) sets the MKU contagion
  property and logs; the contagion/disease system is not ported and the original is not in any
  creative tab. A test asserts it stays absent.
- **Potion sickness gating/cooldowns are skipped** for pills and syringes, following the
  medical slice precedent: the system is not ported and its config defaults to OFF
  (`PotionConfig.potionSickness == 0`), so in the original defaults it never blocked use.
  The explicit potionsickness *effect* from the herbal paste is still applied as a marker.
- **Herbal paste lung effects skipped**: asbestos reset and black-lung cap need the unported
  `HbmLivingProps` lung properties (the port pollution slice tracks world pollution, not
  per-player lung disease). The -100 RAD and all five potion effects are kept.
- **Empty curative list** on the herbal potionsickness effect has no 1.20.1 equivalent; milk
  clears the marker here (originally it could not).
- **Sounds skipped** (`hbm:item.syringe` / `hbm:item.radaway`): the port has no such sound
  events; `iv_xp` also uses the silent XP add for both bags, skipping the original's
  level-up sound on restore.
- **Poison damage sources merged**: `euthanizedSelf`, `euthanizedSelf2` and
  `euthanized(source)` all deal the same bypass-armor 30 damage in the original; the port uses
  one `hbm:euthanized` type with the source entity attached. Death messages for all three
  original ids are in the lang fragments.
- **Taint ground trails skipped** (default-off config in the original; needs the unported
  taint block). The taint-creeper/crab species exemptions likewise have no ported targets.
- **Taint syringe empties are server-only**: the original added them outside its server check
  on self-use; the port returns them only on the server, like `ItemSimpleConsumable`.

## Existing-file edits (integrator: keep both)

1. `MedicalGameTests.java`: removed `pill_red` and `pill_herbal` from the
   `skippedMedicalItemsAndRecipesStayAbsent` list (they are registered now; `xanax` and `siox`
   remain skipped). This was unavoidable: the old assertion directly contradicts this slice,
   and the task's "all existing tests pass" requirement wins over "do not edit tests". The
   integrator may fold this into the merge commit.
2. `data/minecraft/tags/damage_type/bypasses_armor.json`: appended `hbm:euthanized` and
   `hbm:taint` (the `radiation` slice used the same pattern).

Not edited: `HbmPort.java`, any main lang JSON, any original source under `src/main/java/com/hbm`.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`:
**1471 game tests passed** (1460 pre-existing + 11 new), `BUILD SUCCESSFUL`.
See `TEST_OUTPUT.txt`. Note: one pre-existing explosives test
(`fusevaluesandtriggersmatchoriginal`) flaked in an earlier run of this session and passed in
the final run; it is unrelated to this slice (no explosives code changed).
