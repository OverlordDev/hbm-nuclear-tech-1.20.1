# Food / consumable pass

## Scope and source

This slice ports the plain edible items from 1.7.10 `com.hbm.items.ModItems`,
`com.hbm.items.food.*` and `ItemConserve.EnumFoodType` into package
`com.hbm.port.item.food`. Every added item is a plain `Item` with `FoodProperties`
(except the four stews, which use vanilla `BowlFoodItem` to keep the original bowl
return). No custom item classes, blocks, machines, fluids, tools or armour were added.

* Added items: **49** (25 non-canned + 24 canned variants).
* Creative tab: `CreativeModeTabs.FOOD_AND_DRINKS` (the original consumable tab).
* Recipes: none. Every item is creative-only. The original recipes use HBM-only
  ingredients (`SA326`, `PU239`, `nuclear_waste`, fluid tanks, ...) that are outside
  this slice, so no recipe was invented or partially rewritten.
* The registry id is the original unlocalised name, except `cheese_quesadilla`
  (original name/key `cheese_quesadilla`, texture `quesadilla`). Each canned enum
  constant became its own registry id `canned_<enum>`, matching its original
  `item.canned_<enum>.name` key and `canned_<enum>.png` texture.

`HbmPort.java` is not edited. `FoodRegistration` self-registers from
`FMLConstructModEvent` (mod bus) and also exposes `register(IEventBus)`; the guard
makes a later constructor call from the merge step a no-op.

## Added ids

| Registry id | Original en_US name | Texture | Hunger | Saturation modifier | Stack | Original effects |
|---|---|---:|---:|---:|---:|---|
| `ingot_smore` | S'more Ingot | `ingot_smore` | 10 | 20 | 64 | - |
| `lemon` | "Lemon" | `lemon` | 3 | 0.5 | 64 | - |
| `definitelyfood` | MRE | `definitelyfood` | 3 | 0.5 | 64 | - |
| `med_ipecac` | Ipecac Syrup | `med_ipecac_new` | 0 | 0 | 64 | hunger 50t amp49 |
| `med_ptsd` | PTSD Medication | `med_ptsd_new` | 0 | 0 | 64 | hunger 50t amp49 |
| `loops` | Lööps | `loops` | 4 | 0.25 | 64 | - |
| `loop_stew` | IT Breakfast | `loop_stew` | 10 | 0.5 | 1 | regeneration 400t amp1, damage_resistance 1200t amp2, movement_speed 1200t amp1, damage_boost 400t amp2 |
| `spongebob_macaroni` | Spongebob Macaroni | `spongebob_macaroni` | 5 | 1 | 64 | - |
| `bio_wafer` | Algae Wafer | `bio_wafer` | 4 | 2 | 64 | - |
| `fooditem` | food item | `fooditem` | 2 | 5 | 64 | - |
| `twinkie` | Twinkie | `twinkie` | 3 | 0.25 | 64 | - |
| `static_sandwich` | Sandwich Garnished with TV Static | `static_sandwich` | 6 | 1 | 64 | - |
| `pudding` | Pudding | `pudding` | 6 | 1 | 64 | - |
| `nugget` | Chicken Nugget | `nugget` | 200 | 1 | 64 | - |
| `cheese` | Cheese | `cheese` | 5 | 0.75 | 64 | - |
| `cheese_quesadilla` | Cheese Quesadilla | `quesadilla` | 8 | 1 | 64 | - |
| `glyphid_meat` | Glyphid Meat | `glyphid_meat` | 3 | 0.5 | 64 | - |
| `glyphid_meat_grilled` | Grilled Glyphid Meat | `glyphid_meat_grilled` | 8 | 0.75 | 64 | damage_boost 180t amp1 |
| `cotton_candy` | Radioactive Cotton Candy | `cotton_candy` | 5 | 0.6 | 64 | poison 300t amp0, wither 100t amp0, weakness 500t amp2, movement_speed 500t amp2, damage_resistance 600t amp4 |
| `glowing_stew` | Glowing Mushroom Stew | `glowing_stew` | 6 | 0.6 | 1 | - |
| `balefire_scrambled` | Scrambled Balefire Egg | `balefire_scrambled` | 6 | 0.6 | 1 | - |
| `balefire_and_ham` | Ham and Balefire Eggs | `balefire_and_ham` | 6 | 0.6 | 1 | - |
| `apple_euphemium` | Euphemium Apple | `apple_euphemium` | 20 | 100 | 1 | damage_resistance 2147483647t amp120, fire_resistance 2147483647t amp0, saturation 2147483647t amp120 |
| `schnitzel_vegan` | Vegan Schnitzel | `schnitzel_vegan` | 0 | 0.6 | 64 | blindness 200t amp0, confusion 600t amp0, hunger 3600t amp4, wither 60t amp0 |
| `mucho_mango` | AriZona Mucho Mango | `mucho_mango` | 10 | 0.6 | 64 | movement_speed 200t amp0 |
| `canned_beef` | Canned Beef | `canned_beef` | 8 | 0.75 | 64 | - |
| `canned_tuna` | Canned Tuna | `canned_tuna` | 4 | 0.75 | 64 | - |
| `canned_mystery` | Canned Mystery Meat | `canned_mystery` | 6 | 0.5 | 64 | - |
| `canned_pashtet` | Паштет | `canned_pashtet` | 4 | 0.5 | 64 | - |
| `canned_cheese` | Canned Melted Cheese | `canned_cheese` | 3 | 1 | 64 | - |
| `canned_slime` | Condensed Horse Slime | `canned_slime` | 15 | 5 | 64 | - |
| `canned_milk` | Canned Evaporated Milk | `canned_milk` | 5 | 0.25 | 64 | - |
| `canned_ass` | Canned Ass | `canned_ass` | 6 | 0.75 | 64 | - |
| `canned_pizza` | Canned Pepperoni Pizza | `canned_pizza` | 8 | 75 | 64 | - |
| `canned_tube` | Astronaut Food Tube | `canned_tube` | 2 | 0.25 | 64 | - |
| `canned_tomato` | Canned Tomato Soup | `canned_tomato` | 4 | 0.5 | 64 | - |
| `canned_asbestos` | Canned Asbestos | `canned_asbestos` | 7 | 1 | 64 | - |
| `canned_hotdogs` | Canned Hotdogs | `canned_hotdogs` | 5 | 0.75 | 64 | - |
| `canned_leftovers` | Leftover Conserve | `canned_leftovers` | 1 | 0.1 | 64 | - |
| `canned_yogurt` | Canned Yogurt | `canned_yogurt` | 3 | 0.5 | 64 | - |
| `canned_stew` | Canned "Mushroom Stew" | `canned_stew` | 5 | 0.5 | 64 | - |
| `canned_chinese` | Canned Chinese Food | `canned_chinese` | 6 | 0.1 | 64 | - |
| `canned_oil` | Canned Engine Oil | `canned_oil` | 3 | 1 | 64 | - |
| `canned_spam` | Canned Spam | `canned_spam` | 8 | 1 | 64 | - |
| `canned_fried` | Canned Fried Chicken | `canned_fried` | 10 | 0.75 | 64 | - |
| `canned_napalm` | Canned Napalm | `canned_napalm` | 6 | 1 | 64 | - |
| `canned_diesel` | Canned Diesel | `canned_diesel` | 6 | 1 | 64 | - |
| `canned_kerosene` | Canned Kerosene | `canned_kerosene` | 6 | 1 | 64 | - |
| `canned_bark` | Canned Pine Bark Jerky | `canned_bark` | 2 | 1 | 64 | - |

`Saturation modifier` is the original second `ItemFood` constructor argument, not
the final saturation points. 1.20.1 uses the same formula as 1.7.10
(`nutrition * modifier * 2`, capped at the food level), so the values are directly
comparable. `canned_pizza` keeps the original enum literal `075F`, which Java reads
as `75.0F`; this is intentional and exact, not `0.75F`.

## Effects

| Item | Effects (duration ticks / 0-based amplifier) |
|---|---|
| `med_ipecac`, `med_ptsd` | Hunger 50 / 49 |
| `loop_stew` | Regeneration 400 / 1, Resistance 1200 / 2, Speed 1200 / 1, Strength 400 / 2 |
| `glyphid_meat_grilled` | Strength 180 / 1 (100 % chance) |
| `cotton_candy` | Poison 300 / 0, Wither 100 / 0, Weakness 500 / 2, Speed 500 / 2, Resistance 600 / 4 |
| `apple_euphemium` | Resistance 2147483647 / 120, Fire Resistance 2147483647 / 0, Saturation 2147483647 / 120 |
| `schnitzel_vegan` | Blindness 200 / 0, Nausea 600 / 0, Hunger 3600 / 4, Wither 60 / 0 |
| `mucho_mango` | Speed 200 / 0 |

All effect chances are 1.0, matching the original unconditional `addPotionEffect`
calls (and `ItemFood.setPotionEffect(..., 1F)` for grilled glyphid meat).

`med_ipecac` and `med_ptsd` are **not** always edible. `ItemLemon`'s constructor
compares `this` with `ModItems.med_ipecac` / `ModItems.med_ptsd` before those static
fields are assigned, so the original `setAlwaysEdible()` never ran. The port keeps
that actual behaviour.

## Skipped original items

| Original id/class | Reason |
|---|---|
| `bomb_waffle` (`ItemWaffle`) | Calls `ExplosionNukeSmall.explode(..., PARAMS_MEDIUM)` on eat. |
| `pancake` (`ItemPancake`) | Recharges battery armour, requires FSB/BJ helmet, sends chat message. |
| `apple_schrabidium` (`ItemAppleSchrabidium`) | Three metadata tiers with different effects and rarities; needs metadata/subtype items. |
| `apple_lead` (`ItemAppleSchrabidium`) | Three metadata tiers; uses unavailable `HbmPotion.lead` and a 500-damage tier. |
| `tem_flakes` (`ItemTemFlakes`) | Three metadata tiers and a custom `heal(2F)` on eat. |
| `crayon` (`ItemCrayon`) | 16 metadata colours and a two-pass `crayon_overlay` texture; no simple single-texture item. |
| `med_schizophrenia` (`ItemLemon`) | 0 hunger, 0 saturation, empty `onFoodEaten`; effectively inedible filler. |
| `marshmallow` (`ItemMarshmallow`) | Not an `ItemFood`; metadata only selects stick/roasted icons. |
| `peas` (`ItemPeas`) | Not an `ItemFood`; right-click despawns nearby `EntityQuackos`. |
| `powder_cement`, `ingot_semtex`, `ingot_c4` (`ItemLemon`) | Edible only as a joke; parts-tab cement/explosives, not consumables. |
| `canned_bhole` | Spawns an `EntityVortex` black hole. |
| `canned_recursion` | 90 % chance to duplicate itself into the inventory. |
| `canned_fist` | Deals 2 magic damage to the eater. |
| all other `canned_*` | Added as plain food, but the original `can_key` container return is omitted (no can-key item in this slice). |
| `canteen_vodka` (`ItemCanteen`) | Damage-based cooldown, potion sickness and custom drink use. |
| `bdcl` (`ItemBDCL`) | Multi-stage drink sound/use sequence, no nutrition. |
| `flask_infusion` (`ItemFlask`) | Modifies the player shield property; no hunger/saturation. |
| `can_smart` ... `can_mug`, `bottle_nuka` ... `bottle2_fritz`, `chocolate_milk`, `coffee`, `coffee_radium` (`ItemEnergy`) | No hunger/saturation; custom cap/container/opener, radiation contamination, FakePlayer explosion or potion sickness. |
| `chocolate` (`ItemPill`) | Digamma/overdose logic, no hunger. |
| `radx`, `pill_iodine` | Already ported by `MedicalRegistration`; duplicating the ids would conflict. |
| `pill_red`, `pill_herbal`, `xanax`, `siox`, `fmn`, `five_htp`, `plan_c` | Medication slice / digamma / radiation effects outside the food pass. |

No included item had a radiation/consumption hazard in the original. The skipped
Nuka-Cola family is where those hazards live; the port has a radiation API but the
custom container/opener behaviour does not fit the simple-item rule for this pass.

## Deviations

1. Tooltips, lore lines, rarity and `hasEffect` glint are not ported. The items are
   plain `Item`s with only `FoodProperties`; names live in the lang fragments.
2. `apple_euphemium` was hidden from the original creative tab (`setCreativeTab(null)`);
   it is placed in the FOOD tab so it is reachable.
3. `ingot_smore` and `bio_wafer` were in the original parts tab; they are placed in
   the FOOD tab because they are edible.
4. `med_ipecac` / `med_ptsd` keep the exact Hunger 50/49 effect but omit the original
   vomit particle packet and `hbm:entity.vomit` sound.
5. `schnitzel_vegan` keeps all four potion effects but omits the original
   `setFire(100)` and `motionY = 2` custom motion.
6. `mucho_mango` keeps hunger 10 / modifier 0.6 and Speed 200/0, but uses the normal
   32-tick eat action instead of the original 200-tick drink action.
7. Canned items do not return `can_key`; the four stews do return a vanilla bowl via
   `BowlFoodItem`, matching `ItemSoup` / the `loop_stew` override.
8. No recipes were added (creative-only).

## Lang fragments

`merge/food/lang_<code>.json` contains all 49 keys for the 10 locales. Values are the
original localized values where the key exists; otherwise the en_US value is used.
`fr_FR` is missing most food names in the original and therefore falls back to en_US
for 41 keys. `it_IT` and `pl_PL` are missing `item.canned_slime.name` and fall back
for that one key. `de_DE`, `ja_JP`, `pt_BR`, `ru_RU`, `uk_UA` and `zh_CN` provide all
49 values. `en_US` provides all 49 values.

## Verification

Command, run from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `817 GAME TESTS COMPLETE` / `All 817 required tests passed :)` /
`BUILD SUCCESSFUL`. The 817 tests are the 812 pre-existing tests plus the five
`FoodGameTests` methods:

| Test | Coverage |
|---|---|
| `itemsUseOriginalTextureAndStackSize` | All 49 ids registered, description keys, stack sizes, model `layer0`, PNG signature. |
| `nutritionAndSaturationTableMatchesOriginal` | Independent 49-row nutrition/modifier/stack table; always-edible flags. |
| `effectsMatchOriginalDurationsAndAmplifiers` | Eight effect-bearing items, effect object/duration/amplifier/chance. |
| `eatingConsumesOneAndAppliesEffects` | Cotton candy consumed 2 -> 1, hunger 10 -> 15 and five effects; euphemium apple at full hunger; ipecac Hunger 50/49. |
| `countTableAndSkippedItems` | 49 total, 24 canned, 4 bowls, 5 stack-one, 3 always-edible, 8 with effects; skipped ids stay absent. |

## Files

* `port-1.20.1/src/main/java/com/hbm/port/item/food/FoodRegistration.java`
* `port-1.20.1/src/main/java/com/hbm/port/item/food/FoodGameTests.java`
* `port-1.20.1/src/main/resources/assets/hbm/models/item/<id>.json` (49)
* `port-1.20.1/src/main/resources/assets/hbm/textures/item/<texture>.png` (49)
* `merge/food/lang_<code>.json` (10)
* `merge/food/food_items.json` (audit table)
* `merge/food/TEST_OUTPUT.txt`
