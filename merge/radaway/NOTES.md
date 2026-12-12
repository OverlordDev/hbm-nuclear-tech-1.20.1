# Radiation medical consumables — radaway, radx, pill_iodine

Port of `ItemSimpleConsumable.init()` radaway/radaway_strong/radaway_flush, the `ItemPill`
radx/pill_* group and their `CraftingManager`/`ConsumableRecipes` entries. Sources read:
`items/special/ItemSimpleConsumable.java`, `items/food/ItemPill.java`, `potion/HbmPotion.java`,
`items/ModItems.java`, `handler/HazmatRegistry.java`, `crafting/ConsumableRecipes.java`,
`inventory/OreDictManager.java`, `extprop/HbmLivingProps.java` and the ten `lang/*.lang` files.

## Ported items

| Original | Port id | Source values |
|---|---|---|
| `radaway` | `hbm:radaway` | `doRadaway(stack, user, 140)`, stack 64 |
| `radaway_strong` | `hbm:radaway_strong` | `doRadaway(stack, user, 350)`, stack 64 |
| `radaway_flush` | `hbm:radaway_flush` | `doRadaway(stack, user, 500)`, stack 64 |
| `radx` | `hbm:radx` | `ItemPill(0)`, `HbmPotion.radx` 3600 ticks amp 0, stack 64 |
| `pill_iodine` | `hbm:pill_iodine` | `ItemPill(0)`, removes 8 debuffs + radiation effect, stack 64 |

`ItemSimpleConsumable`/`ItemPill` never override the item stack size, so all five keep the
1.7.10 `Item` default of 64. Textures are the original `assets/hbm/textures/items/*.png` copied
to `assets/hbm/textures/item/` with generated item models.

## Effects (exact original values)

| Ported effect | Value | Original code |
|---|---|---|
| `hbm:radaway` | removes `amplifier + 1` RAD every tick, `isDurationEffectTick` always true, colour `0xBB4B00`, beneficial | `HbmPotion.performEffect` → `HbmLivingProps.incrementRadiation(entity, -(level + 1))`, `HbmPotion.isReady` |
| radaway item | 140 ticks amp 0 → 140 RAD total | `doRadaway(..., 140)` |
| radaway_strong | 350 ticks amp 0 → 350 RAD total | `doRadaway(..., 350)` |
| radaway_flush | 500 ticks amp 0 → 500 RAD total | `doRadaway(..., 500)` |
| `hbm:radx` | marker effect, no per-tick action, colour `0xBB4B00`, beneficial | `HbmPotion.radx` has no `performEffect` branch; only `HazmatRegistry.getResistance` reads it |
| radx resistance | `+0.2` while active | `HazmatRegistry.getResistance`: `if(player.isPotionActive(HbmPotion.radx)) res += 0.2F` |
| radx item | 3600 ticks (`3 * 60 * 20`) amp 0 | `ItemPill.onFoodEaten` |
| pill_iodine | removes blindness, nausea, mining fatigue, hunger, slowness, poison, weakness, wither and `hbm:radiation` | `ItemPill.onFoodEaten` |

The `HbmPotion.radaway` removal is gradual, exactly like the original: one point per tick for
the duration. A second radaway while the effect is active **adds** its duration
(`ItemSimpleConsumable.addPotionEffect`), which is implemented in `RadAwayItem.addOrExtend` and
covered by a test. `EntityRadiation.incrementRadiation` keeps the original zero floor.

## Recipes

| Result | Original | Status |
|---|---|---|
| `radx` ×1 | shapeless: coal dust, coal dust, fluorite dust (`COAL.dust(), COAL.dust(), F.dust()`) | **ported** as `data/hbm/recipes/radx.json`: `forge:dusts/coal` ×2 + `forge:dusts/fluorite` ×1 → `hbm:radx` ×1 |
| `radaway` ×1 | shapeless: `iv_blood`, coal dust, pumpkin seeds | skipped — `iv_blood` is not in the port |
| `radaway_strong` ×1 | shapeless: `radaway`, `ModBlocks.mush` | skipped — `mush` block is not in the port |
| `radaway_flush` ×1 | shapeless: `radaway_strong`, `I.dust()` | skipped — iodine dust (`powder_iodine`) is not in the port |
| `pill_iodine` ×8 | shaped `"IF"`: iodine dust, fluorite dust | skipped — iodine dust is not in the port |
| `pill_herbal` | shapeless: coal dust, poisonous potato, nether wart, foxglove block | skipped — item skipped, foxglove not in the port |
| `siox` ×8 | shapeless: coal dust, asbestos dust, bismuth nugget | skipped — item skipped |
| `xanax` ×1 | shapeless: coal dust, saltpeter dust, bromine dust | skipped — item skipped |
| `pill_red` | none in `CraftingManager` (crystallizer: paraffin tar + 250 mB estradiol) | skipped — item skipped |

The `forge:dusts/coal` tag already maps to `hbm:powder_coal` and `forge:dusts/fluorite` to
`hbm:fluorite`, matching the original `OreDictManager`, where `F.dust(fluorite)` registers the
fluorite gem as the "fluorite dust" entry. No new ingredient items were invented.

## Skipped items

| Item | Reason |
|---|---|
| `pill_red` | Only applies `HbmPotion.estradiol`, which in the original has no standalone effect: it feeds reinforced-chestplate damage resistance (`DamageResistanceHandler`) and a sword keybind (`HbmKeybindsServer`); neither system is ported. Recipe is crystallizer-only. |
| `pill_herbal` | Resets asbestos/black-lung (`HbmLivingProps`) and applies a 10 minute potion-sickness effect; both systems are absent. The −100 RAD and four vanilla effects are expressible, but the item as a whole is not. |
| `xanax` | Reduces digamma (`HbmLivingProps.getDigamma`), which is not ported. |
| `siox` | Clears asbestos/black-lung (`HbmLivingProps`), which is not ported. |

## Deviations

1. **No empty IV container.** `ItemSimpleConsumable.giveSoundAndDecrement` returned
   `ModItems.iv_empty`; the IV bags are not part of this port, so radaway only consumes its own
   stack. The stack is still decremented on the server.
2. **No `hbm:item.radaway` sound.** The original sound event is not among the ported sounds;
   using the item is silent in the port. (Recorded, not substituted.)
3. **Potion sickness is not ported.** `ItemPill.onFoodEaten` called
   `VersatileConfig.applyPotionSickness(player, 5)` for every pill; the port has no potion
   sickness, so radx/pill_iodine have no medication cooldown. Radaway never applied sickness in
   the original.
4. **radx resistance is applied in `HazmatProtection.getRadiationResistance`.** 1.20.1 has no
   numeric potion ids and no radiation-resistance attribute, so `hbm:radx` stays a marker effect
   (like the original, which had no per-tick action) and the resistance sum adds the original
   `+0.2` while the effect is active. This also makes the geiger readout show the bonus, as the
   original `HazmatRegistry.getResistance` did.
5. **Creative tab.** The original `MainRegistry.consumableTab` does not exist in 1.20.1; the five
   items are added to `CreativeModeTabs.FOOD_AND_DRINKS`.
6. **Tooltips.** `ItemCustomLore`/`ItemPill.addInformation` `.desc` support is not ported, so
   `item.radx.desc` is not shown. The lang fragments contain the original names only, as
   requested.
7. **Lang fragments are separate.** `merge/radaway/lang_<code>.json` holds `item.hbm.*` names for
   all ten locales; the existing `assets/hbm/lang/*.json` files were not edited. Only `fr_FR`
   lacks radaway/strong/flush/radx values and uses the en_US fallback (see `gen_lang.py`).
8. **`radaway_flush` tooltip discrepancy.** The dead `ItemSyringe` lore line says "Removes 1000
   RAD", but the live `ItemSimpleConsumable` code uses duration 500 with 1 RAD/tick. The port
   keeps the code value 500, as required ("transfer values exactly").
9. **Registration chain.** `HbmPort` must not be edited, so
   `RadiationRegistration.register(IEventBus)` calls `MedicalRegistration.register(IEventBus)`
   (guarded against double registration), the same pattern the radiation slice itself uses.
10. **Effect ticks in tests.** The radaway effect performs one removal per tick and its
    `isDurationEffectTick` is unconditionally true, so the tests drive
    `RadAwayMobEffect.applyEffectTick` the same number of times as the duration, after using the
    item through `Item.use`.

## Files

Added:

- `port-1.20.1/src/main/java/com/hbm/port/material/medical/MedicalRegistration.java`
- `port-1.20.1/src/main/java/com/hbm/port/material/medical/RadAwayItem.java`
- `port-1.20.1/src/main/java/com/hbm/port/material/medical/RadAwayMobEffect.java`
- `port-1.20.1/src/main/java/com/hbm/port/material/medical/RadxItem.java`
- `port-1.20.1/src/main/java/com/hbm/port/material/medical/RadxMobEffect.java`
- `port-1.20.1/src/main/java/com/hbm/port/material/medical/PillItem.java`
- `port-1.20.1/src/main/java/com/hbm/port/material/medical/PillIodineItem.java`
- `port-1.20.1/src/main/java/com/hbm/port/material/medical/MedicalGameTests.java`
- `port-1.20.1/src/main/resources/data/hbm/recipes/radx.json`
- `port-1.20.1/src/main/resources/assets/hbm/models/item/{radaway,radaway_strong,radaway_flush,radx,pill_iodine}.json`
- `port-1.20.1/src/main/resources/assets/hbm/textures/item/{radaway,radaway_strong,radaway_flush,radx,pill_iodine}.png`
- `merge/radaway/lang_{en_us,de_de,fr_fr,it_it,ja_jp,pl_pl,pt_br,ru_ru,uk_ua,zh_cn}.json`
- `merge/radaway/gen_lang.py`
- `merge/radaway/TEST_OUTPUT.txt`
- `merge/radaway/NOTES.md`

Modified:

- `port-1.20.1/src/main/java/com/hbm/port/radiation/RadiationRegistration.java` — chains
  `MedicalRegistration.register(modBus)`.
- `port-1.20.1/src/main/java/com/hbm/port/material/hazmat/HazmatProtection.java` — adds the
  original radx `+0.2` resistance.

## Tests

Eight new game tests in `MedicalGameTests`:

1. `itemsAndEffectsRegistered` — ids, `item.hbm.*` keys, stack 64, `hbm:radaway`/`hbm:radx`
   registered, beneficial, colour `0xBB4B00`, radaway ticks every tick.
2. `radawayRemoves140AndFloorsAtZero` — 1000 → 860 after 140 effect ticks; 100 → 0.
3. `radawayStrongAndFlushRemoveExactAmounts` — 1000 → 650 (350 ticks) and 1000 → 500 (500 ticks).
4. `repeatedRadawayUseExtendsTheEffectDuration` — second use gives 280 ticks and removes 280.
5. `radxAppliesOriginalEffectAndResistance` — 10 tick use, 3600 ticks amp 0, consumed, resistance
   0.2, `10^-0.2` contamination modifier.
6. `pillIodineRemovesTheOriginalNegativeEffects` — all eight debuffs and `hbm:radiation` gone,
   regeneration kept, consumed.
7. `radxRecipeKeepsOriginalIngredientsAndCount` — recipe present, 2 coal dust + 1 fluorite dust →
   1 radx, wrong grid rejected.
8. `skippedMedicalItemsAndRecipesStayAbsent` — `pill_red`/`pill_herbal`/`xanax`/`siox` absent and
   no crafting recipe for radaway/strong/flush/pill_iodine.

Command (from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `535 tests are now running!`, `All 535 required tests passed :)`,
`BUILD SUCCESSFUL in 1m 25s` (527 existing + 8 new). Tail in `TEST_OUTPUT.txt`.
