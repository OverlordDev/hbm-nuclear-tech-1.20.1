# armorfood1 slice — remaining armor sets, armor mods, consumables/meds/food, crayons, pages, RTTY handhelds

Worktree `wt-armorfood1`, project `port-1.20.1` (Forge 1.20.1), base `e0b9685a5`.
Originals: `src/main/java/com/hbm` (`ModItems`, `ModItemsArmor`, `ArmorRecipes`,
`ConsumableRecipes`, item classes), assets `src/main/resources/assets/hbm`.
Audit context: `merge/audit_gaps2/REPORT.md` rows 14, 18, 19, 31, 35, 36.

## Merge instructions

- New package `com.hbm.port.item.armorfood`. `ArmorFoodRegistration` self-registers through
  `@Mod.EventBusSubscriber` + `FMLConstructModEvent`; it also exposes a guarded
  `register(IEventBus)` — merge call: `ArmorFoodRegistration.register(modBus);` (harmless under
  the guard, or drop the subscriber hook). `HbmPort.java` was **not** edited.
- Append all 98 keys from each `merge/armorfood1/lang_<code>.json` to
  `src/main/resources/assets/hbm/lang/<code>.json` for the ten locales
  (`de_de en_us fr_fr it_it ja_jp pl_pl pt_br ru_ru uk_ua zh_cn`). Fragments contain new keys
  only (verified zero overlap with the main lang files at this revision).
- Two in-place edits to existing files are part of the slice (keep both):
  1. `material/armor/powered/PoweredArmorItem.java` — `getMaxCharge` now multiplies by the
     battery-slot armor mod (`ArmorBatteryItem` 1.25/1.5/2.0), exactly as
     `ArmorFSBPowered.getMaxCharge` did.
  2. `machine/anvil/AnvilRecipes.java` — one appended smithing row (see counts below).
- Test edits forced by registration (all documented under "Existing tests updated"):
  `FoodGameTests`, `MedicalGameTests`, `Turrets2GameTests`, `KitsGameTests`,
  `Loot2GameTests`, `AnvilGameTests`.
- No existing lang JSON, `MaterialGameTests.java`, original source, or `HbmPort.java` edited.

## Registration surface

88 item ids in `ArmorFoodRegistration.ITEM_MAP` (`ids()`), flat creative placement by tab:
COMBAT 33 (4 armor sets = 16 pieces, goggles, ashglasses, mask_of_infamy, nossy_hat, no9,
11 armor mods), FOOD_AND_DRINKS 28 (drinks, pills, apples/tem flakes tiers, marshmallows,
peas, pancake, bdcl, flask, chocolate_milk, bomb_waffle, med_schizophrenia), TOOLS_AND_UTILITIES
3 (battery_potatos, rtty_designator, rtty_pager), INGREDIENTS 16 (crayon_*). The 8 `page_of_*`
items are intentionally in no creative tab (original `setCreativeTab(null)`).

Already ported and **not** re-registered (verified in code/lang/models before adding):
euphemium armor (kits1), taurun/trenchmaster (loot2/jungle2), t51/ajr/ajro/rpa/ncrpa/bj/
envsuit/hev/fau/dns/steamsuit/dieselsuit (poweredarmor), steel/titanium/cobalt (armor),
paa/security/bismuth/liquidator/alloy/robes/zirconium/asbestos (armorability, masks, combat),
can_smart/creature/redbomb/mrsugar/overcharge/luna/bepis/breen + bottle_nuka/quantum/
sparkle/rad + bottle_opener/canteen_vodka (loot2), can_empty/can_key/bottle_empty/
bottle2_empty/caps/ring_pull (missing2), canister_empty/full (fluid containers),
canister_napalm (missing2), canned_* (food/loot2), pill_herbal/pill_red/pill_iodine/siox/med_bag/
syringes/IV bags (meds/medical/loot2), med_ipecac/med_ptsd (food), battery_potato (batteries),
stealth_boy (kits1), rtty_card (rtty1), defuser (deton1).

## Armor table (exact original values)

Durability = original factor × vanilla 1.7.10 per-type factors (11/16/15/13). 1.7.10 armor has
no toughness/knockback, so both stay 0; equip sound `ARMOR_EQUIP_IRON` everywhere.

| Set / piece | Material (factor, defense H/C/L/B, enchant, repair) | Durability H/C/L/B | Full-set bonus (chest copy) | Extra |
|---|---|---|---|---|
| schrabidium_* (4) | 100, 3/8/6/3, 50, `ingot_schrabidium` | 1100/1600/1500/1300 | Haste 20/2, Strength 20/2, Jump 20/1, Speed 20/2 | `HazmatRegistry` coef 3.0 (shares .2/.4/.3/.1); helmet hazard class = FULL_PACKAGE (8) |
| starmetal_* (4) | 150, 3/8/6/3, 100, `ingot_starmetal` | 1650/2400/2250/1950 | none | `HazmatRegistry` coef 1.0 |
| cmb_* (4) | 60, 3/8/6/3, 50, `ingot_combine_steel` | 660/960/900/780 | Speed 20/2, Haste 20/2, Strength 20/4 | `HazmatRegistry` coef 1.3 |
| dnt_* (4) | 3, 1/1/1/1, 0, `ingot_dineutronium` | 33/48/45/39 | none | no hazmat coef |
| goggles | IRON stats (15, 2/6/5/2, 9, iron ingot) | 165 | — | hazards LIGHT+SAND; layer `textures/models/Goggles.png` |
| ashglasses | IRON stats | 165 | — | hazards LIGHT+SAND; layer `textures/models/Goggles.png` (see deviations) |
| mask_of_infamy | IRON stats | 165 | — | layer `textures/armor/MaskOfInfamy.png` |
| nossy_hat | alloy (40, 3/8/6/3, 12, none) | 440 | — | `+2 DT` tooltip; −2 damage; hits ≤2 cancelled (`random.break` vol 5); dropped items discard |
| no9 | steel (30, 3/8/6/3, 5, ingot_steel) | undamageable | — | `+0.5 DT`; hits ≤0.5 cancelled; black-lung cap 90% + drain above 25% |

Armor layer textures copied byte-identical: `cmb_1/2`, `dnt_1/2`, `schrabidium_1/2` (new),
`starmetal_1/2`, `hat`, `no9`, `MaskOfInfamy`, `goggles` (already present ones verified identical).

## Armor-mod table (all via the ported `ArmorModHandler`/`ArmorModEvents`)

| Id | Slot / types | Behaviour (original) |
|---|---|---|
| armor_polish | extra, all | tooltip `5% chance to nullify damage`; `modDamage` zeroes amount on `nextInt(20)==0` |
| bandaid | extra, all | `3% chance for full heal`; `nextInt(100)<3` zeroes + heals to full |
| wd40 | extra, all | 4-in-5 chance repairs 1 armor damage; +4 max health (`UUIDs[type]`); alternating blue/yellow tooltip by millis formula |
| back_tesla | plate_only, chest | every tick zap (r 5, y+1.25) when full powered suit worn; 1-in-5 chance spends 1 charge |
| ballistic_gauntlet | servos, chest | bare-handed punch consumes 1× 12ga shell in `XFactory12ga` order (G12_BP … G12_ANTHRAX), fires `projectilesMin..Max` MK4 bullets (damage 15, offsets −0.1875/−0.0625/0.5), shotgun sound |
| shackles | extra, legs | `LivingDeathEvent` HIGHEST: if radiation <1000, cancel death, heal full, +`damage²` RAD, shackle damage +1 (∞ revives) |
| night_vision | helmet_only, helmet | powered full suit: Night Vision 300/0, armor NBT `ITEM_MOD_NV_ACTIVE`, 1-in-200 wear |
| armor_battery / mk2 / mk3 | battery, all | multipliers 1.25 / 1.5 / 2.0 on `PoweredArmorItem.getMaxCharge` |
| bottled_cloud | plate_only, chest | +0.125 multiply-total speed (UUID `1d11e63e-…`), "CLOUD SPEED"; dash count 3 kept as data |
| defuser_gold | extra, all | every 20 ticks castrate creepers in 5-expanded box (swell goal removed, `safety_fuse` drop, 1 damage, weakness 0/200, `hfr_defused`) |

## Consumable / food / med table

| Id | Original class / use | Values |
|---|---|---|
| coffee | ItemEnergy drink, 32 ticks | heal 10, Speed 1200/2; no container |
| coffee_radium | ItemEnergy drink, 32 ticks | heal 10, Speed 1200/2, +500 RAD |
| bottle_cherry | ItemEnergy bottle (bottle_empty + cap_nuka, opener) | heal 6, Speed 600/0, Jump 600/2, +5 RAD |
| bottle2_korl | ItemEnergy bottle (bottle2_empty + cap_korl, opener) | heal 6, Speed/Haste/Strength 600/1,600/2,600/2 |
| bottle2_fritz | ItemEnergy bottle (bottle2_empty + cap_fritz, opener) | heal 6, Speed/Resistance/Jump 600/1,600/2,600/2 |
| can_mug | ItemEnergy can (can_empty + ring_pull) | Resistance 3600/2, Regeneration 1200/2; fluid-container registry entry `MUG 100` noted, not wired (no MUG fluid in port) |
| chocolate_milk | ItemEnergy drink, 32 ticks | no nutrition; FakePlayer → vanilla 5-block explosion; real player → `ExplosionVNT(50)` 32-res allocator, no-drop, `EntityProcessorCross(5)`, standard player processor |
| med_schizophrenia | ItemLemon(0,0,false) food | nutrition 0, saturation 0, stack 64, not always edible, no effect; name key keeps original typo `med_schiziphrenia` |
| xanax | ItemPill(0), 10 ticks | digamma dose −0.5 (floor 0) via `hfr_digamma` + persistent health modifier |
| fmn | ItemPill(0), 10 ticks | digamma dose capped at 2.0, Blindness 60/0 |
| five_htp | ItemPill(0), 10 ticks | digamma dose → 0, Stability 12000/0 |
| plan_c | ItemPill(0), 10 ticks | ten × 1000 `hbm:euthanized` self hits |
| battery_potatos | ItemPotatos(500000,0,100) | IBatteryItem; held tick plays `potatos.random` (pitch charge/max·0.5+0.5), timer tag 200+rand100 |
| bomb_waffle | ItemWaffle(20,false) food | 20 / 0.6; on eat `ExplosionNukeSmall` PARAMS_MEDIUM via ported `Turret2Impacts.miniNuke` |
| pancake | ItemPancake(20,20,false) food | 20 / 20 always-edible; refused (yellow chat) unless full BJ suit with bj_helmet; recharges worn IBatteryItem pieces to full |
| peas | ItemPeas | consumes 1, despawns `entity_quackos` in 50-box if that entity exists (it does not yet) |
| apple_lead / _1 / _2 | ItemAppleSchrabidium(5,0) | always edible; lead effect 300/2, 1200/4, or 500 lead damage (tier 2); rarity uncommon/rare/epic |
| apple_schrabidium / _1 / _2 | ItemAppleSchrabidium(20,100) | always edible; tier effect lists copied exactly (tier 2 durations `Integer.MAX_VALUE`); tier-2 glint (`hasFoil`) |
| tem_flakes / _1 / _2 | ItemTemFlakes(0,0) | always edible, heal 2, tier tooltips |
| bdcl | ItemBDCL | 40-tick drink; `player.gulp` every 5 ticks ≥10 remaining, `player.groan` on finish; consumes 1 |
| flask_infusion_shield | ItemFlask SHIELD (flattened from `flask_infusion` meta) | 32-tick drink, consumes 1; shield grant is a documented no-op (no shield system in port) |
| marshmallow / marshmallow_roasted | ItemMarshmallow metas 0/1 | plain stack-1 items, no food props (original has none) |
| crayon_<16> | ItemCrayon(3,false) metas | food 3 / 0.6 always-edible, stack 64; two-layer model (crayon + overlay), layer-1 tint = original `EnumChemDye` colour per colour name |
| page_of_1..8 | ItemEnumMulti(EnumPages) | plain stack-1 items, no creative tab; press PRINTING rows stay unported (see skipped) |
| rtty_designator | ItemRTTYDesignator | stack 1; sneak (client) opens 184×42 channel screen; server use casts 300-block ray, broadcasts `x:y:z` (adjacent block) on `chan` NBT via ported `RTTYSystem` |
| rtty_pager | ItemRTTYPager | stack 1; client opens screen; server tick `RTTYSystem.listen`, fresh channel → inform message `[ chan (ticks%1000) ] signal` slot `1000+slot` 5000 ms, or `selfdestruct` → `ExplosionVNT(5)` `EntityProcessorCrossSmooth(1,50)` pierced 5/0.5 + consume |

Drinks reuse the loot2 `DrinkItem` port (container/cap returns, opener gate, 32-tick drink,
radiation via `EntityRadiation`). Pills reuse the medical `PillItem` base (10-tick use).

## Recipes added (44 crafting JSONs + 1 anvil smithing row)

`cmb_*` ×4, `dnt_*` ×4 (plain ingot patterns), `starmetal_*` ×4 onto cobalt pieces,
`schrabidium_*` ×4 onto starmetal pieces + `pellet_charged` (the original non-LBSM branch;
LBSM simple-armor variants are config-gated in the original and not ported as JSON),
`goggles`, `mask_of_infamy`, `ashglasses` (glass_ash block item), `armor_battery` ×3
(steel plate / plastic ingot / gold plate + flattened capacitor packs + red-copper dense wire),
`back_tesla`, `shackles` (chainsteel ingot + dungeon_chain block), `ballistic_gauntlet`
(copper fine wire + ring_starmetal + steel plate), `night_vision`, `defuser_gold`
(gunpowder + gold plate + `minecraft:music_discs` for the original `"record"` ore-dict key),
`coffee`, `coffee_radium`, `bottle_cherry`, `bottle2_korl`, `bottle2_fritz`, `xanax`
(non-LBSM branch: coal dust + saltpeter + bromine powder), `fmn` (coal + polonium + strontium
dusts), `five_htp`, `plan_c` (poison powder + fluorite item for `F.dust()`),
`battery_potatos` (full potato battery + turret_chip + redstone; output is full-charge by
default on a fresh stack), `bomb_waffle`, `marshmallow`, `ingot_smore` (wheat + roasted
marshmallow + cocoa beans for the meta-3 dye), `peas`, `pancake_diamond`, `pancake_emerald`,
`apple_lead` ×3, `apple_schrabidium` ×3, `tem_flakes_0/1/2`, `rtty_pager` ×1.
Anvil smithing: `gem_alexandrite + bottle_nuka -> flask_infusion_shield` tier 4
(original `AnvilRecipes:96`).

Deliberately **not** added: crayon recipes (`chemical_dye_*` items belong to the parallel
miscitems1 slice and are absent on this base — registering recipes against them here would
not load), `rtty_designator` recipe (needs the unported `rangefinder`), `can_mug`/`bdcl`/
`flask_infusion`/`med_schizophrenia`/`armor_polish`/`bandaid`/`wd40`/`nossy_hat`/`no9`/
`bottled_cloud` recipes (no original crafting recipe exists for these), PRINTING press rows
(needs `stamp_book_printing1..8` items, owned by another slice).

## Recipe / count updates (exact, this base e0b9685a5)

| Table | Before (base assert) | After this slice | Combined-with-main expectation* |
|---|---|---|---|
| Anvil construction | 159 | **159** (unchanged) | 161 |
| Anvil smithing | 19 | **20** (+flask_infusion) | 22 |
| Assembly all / plate-available / copper-index | 558 / 555 / 478 | **558 / 555 / 478** (unchanged; asserted in tests) | 561 / 558 / 480 |
| Press total (FLAT/PLATE/WIRE/CIRCUIT/C9/C50/PRINTING1) | 36 (7/13/11/1/2/2/0) | **36** (unchanged) | 40 (11/13/11/1/2/2) |
| Crafting JSONs in `data/hbm/recipes/*.json` | 1514 | **1558** (+44) | — |
| Bobmazon standard / special | (unchanged code) | unchanged | 34/0, 55/0 (main) |

*Combined values are the integrator's main-branch counts given in the task brief; this slice
changes none of Assembly/Press/Bobmazon/Crystallizer/Shredder/Combination/ArcWelder tables.
No `ExpGameTests` precass rows become reachable from this slice (no precass table entry was added).

## Existing tests updated (forced by registration, not weakened)

- `FoodGameTests.countTableAndSkippedItems`: removed `apple_lead`, `apple_schrabidium`,
  `tem_flakes`, `marshmallow`, `peas`, `pancake`, `bomb_waffle`, `med_schizophrenia` from the
  absent list (all registered here); plain `crayon` parent stays absent.
- `MedicalGameTests.skippedMedicalItemsAndRecipesStayAbsent`: removed the `xanax` absence
  assertion (registered here); radaway/pill_iodine recipe-absence logic unchanged.
- `Turrets2GameTests.skippedAbsencesRemainAbsent`: `battery_potatos` recipe now expected present.
- `KitsGameTests`: anvil smithing assert 19 → 20; removed `page_of_1` from still-blocked ids.
- `Loot2GameTests`: removed `page_of_1` from still-blocked ids.
- `AnvilGameTests.anvilSmithingMatchesAndConsumes`: expected smithing size 19 → 20.

## New tests (`ArmorFoodGameTests`, batch `armorfood1`, 14 tests, template `empty`)

1. `registrationAssetsTabsAndLangFragments` — 88 ids, models/textures, creative-tab sizes
   (33/28/3/16), page items in no tab, 98 keys × 10 lang fragments, en strings.
2. `armorSetStatsHazardsAndFullSet` — material factors/defense/durability/enchant/repair,
   hazmat shares (3.0/1.0/1.3/0), schrabidium helmet hazards, full-set effect lists incl.
   partial-set negatives.
3. `helmetExtrasGogglesAshHatNo9Mask` — iron stats + LIGHT/SAND, MaskOfInfamy layer, hat
   tooltip + drop-discard, no9 undamageable + black-lung 90% cap/drain.
4. `hatDamageHooks` — nossy −2 / cancel ≤2, no9 −0.5 / cancel ≤0.5 (mob-attack source).
5. `polishBandaidWd40Mods` — polish 1/20 zeroing, bandaid 3% full heal, wd40 repair hook +
   +4 HP modifier UUID/amount.
6. `batteryCloudDefuserNightVisionTeslaMods` — battery multipliers 1.25/1.5/2.0 on AJR,
   cloud modifier/dashes, defuser castration (fuse drop + `hfr_defused`), night-vision
   grant + NBT flag, back-tesla zap damage.
7. `shacklesReviveAndBallisticGauntlet` — shackle revives (+1/+4 RAD, cap at 1000 RAD),
   gauntlet consumes 1× G12_BP and spawns 8 MK4 bullets.
8. `drinksCoffeeBottlesCans` — cherry/korl/fritz/coffee/radium/mug heals, effects, radiation,
   container+cap returns.
9. `digammaPillsAndSchizophrenia` — xanax −0.5, fmn cap 2.0 + blindness, five_htp reset +
   stability, plan_c lethal, med_schizophrenia food values + desc fragment.
10. `foodsApplesTemPancakeChocolateFlaskBdclPeas` — apple tier 2 lead death + schrabidium
   MAX effects + glint, tem heal, pancake refuse/recharge, peas consume, bdcl/flask durations.
11. `crayonsAndPages` — 16 dye colours in order, food 3/always-edible/stack 64, overlay model,
    page stacks, unflattened parents absent.
12. `potatosBatteryAndRtty` — PotatOS 500000/0/100 + discharge + held-timer arming, channel
    apply via network body, pager normal-signal survival + selfdestruct consumption.
13. `recipesCountsAndLegacyCanisters` — 49 recipe ids load with results, starmetal pattern
    spot-check, press 36 / anvil 159/20 on this base, flask anvil row, legacy ids absent.
14. `chocolateMilkAndFlaskConsumption` — 32-tick drink values/tooltip, consumption of both.

## Skipped / external / deviations (precise reasons)

- **`canister_NITAN` and the 16 legacy `canister_*` fluid items are not registered**: they were
  never registered items in the original — `MainRegistry` lists every one in `ignoreMappings`
  (legacy pre-0.9 ids replaced by the single `canister_full` + fluid-damage subtype, which the
  port already has with 1,000 mB capacity, `canister_empty` counterpart and `canister_napalm`).
  Fabricating 17 ids would corrupt save migration instead of matching the original. Asserted absent.
- **`t45_*` armor and `t45_kit`**: only in `MainRegistry.ignoreMappings` (never registered in
  the original `ModItemsArmor`); absent, asserted.
- **`battery_steam` / `battery_steam_large`**: likewise only `ignoreMappings` entries, no
  original registration; absent, asserted.
- **`syringe_mkunicorn`**: registered in the original but its only branch drives the unported
  MKU contagion system; stays absent (meds slice precedent). **`cbt_device`**: drives the
  unported `bang` effect tick (1000-damage laser bang); that effect needs the unported
  HbmPotion tick system — stays absent (documented, asserted in the legacy list test).
- **`crayon` / `page_of_` parents**: flattened to `crayon_<color>` / `page_of_<1..8>` per port
  precedent; parent ids absent.
- **Crayon crafting recipes** need `chemical_dye_*` (parallel miscitems1 slice, absent here)
  and **PRINTING press rows** need `stamp_book_printing1..8` (another slice); both deferred
  with items registered so the integrator can wire them without item work.
- **ashglasses/goggles worn appearance**: original custom OBJ head models and the goggles blur
  overlay entry (`clientitems1` skipped it) are not ported; pieces wear the original
  `textures/models/Goggles.png` layer (64×32) through `PlainMaskItem`. The `ashglasses` gas
  cloud particle path (fxentities1 territory) is not wired here.
- **nossy_hat/no9 worn appearance**: original OBJ models (`ModelHat`/`ModelNo9` + insignia)
  not ported; pieces wear the original `CapeUnknown` layer exactly as `ArmorModel.getArmorTexture`
  returned for non-goggles pieces. no9's client light-up recursion and HUD `isOn` sync need the
  unported player-props HUD keybind — server black-lung behaviour is ported.
- **back_tesla renderer** (`ModelBackTesla`, beam drawing): client-only, omitted; zap logic,
  sound and charge spend are ported.
- **night_vision HUD gate**: `enableHUD` defaults on and has no port keybind, so the mod is
  always active on a powered full set (original default behaviour).
- **flask_infusion shield grant**: `HbmPlayerProps.shield` system unported; drink consumes.
- **chocolate_milk client explosion cloud** (`ExplosionCreator`): server VNT explosion ported,
  client burst omitted (same deviation as the loot2 drink slice).
- **med_schizophrenia name**: lang key keeps the original typo (`med_schiziphrenia.name` →
  `item.hbm.med_schizophrenia`); desc lines come from `item.med_schizophrenia.desc`.
- **`can_mug` fluid-container entry** (`FluidContainerRegistry` MUG 100) not wired: the port
  has no `MUG` fluid type; the drink behaviour is fully ported.
- Item construction in tests must use registered instances (post-freeze `new Item` throws);
  tests therefore resolve mods through the registry.

## Files

New Java (39 files, `com.hbm.port.item.armorfood`, line counts in the final report):
`ArmorFoodRegistration`, `ArmorFoodGameTests`, `HazmatArmorItem`, `NossyHatItem`,
`No9ArmorItem`, `DigammaSupport`, `ArmorPolishItem`, `BandaidItem`, `Wd40Item`,
`ArmorBatteryItem`, `ShacklesItem`, `BallisticGauntletItem`, `BackTeslaItem`,
`NightVisionItem`, `BottledCloudItem`, `DefuserGoldItem`, `ArmorFoodEvents`,
`ArmorFoodNetwork`, `MedSchizophreniaItem`, `XanaxItem`, `FmnItem`, `FiveHtpItem`,
`PlanCItem`, `BatteryPotatosItem`, `ChocolateMilkItem`, `BombWaffleItem`, `PeasItem`,
`PancakeItem`, `BdclItem`, `FlaskItem`, `AppleItem`, `TemFlakesItem`, `ArmorFoodTooltips`,
`RttyDesignatorItem`, `RttyPagerItem`, `RttyClientHooks`, `RttyChannelScreen`,
`ArmorFoodClient`.

Modified: `PoweredArmorItem.java` (battery multiplier), `AnvilRecipes.java` (+1 smithing row),
plus the six test files listed above.

New resources: 88 item models, ~85 item textures, 8 armor-layer textures + `MaskOfInfamy`/
`goggles`/`Goggles`/`CapeUnknown`, 2 GUI textures, 44 crafting recipes, 10 lang fragments.
All textures byte-identical copies of the originals (copied by script with hash comparison;
`starmetal_1/2`, `hat`, `no9` were already present and verified identical).

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`.
See `TEST_OUTPUT.txt` (2663 tests on this base; armorfood1 batch 14/14).
Unrelated flakes seen across runs and re-run: `toolsyncandlbsmanvilfollowconfig`,
`landminetriggersonlywhenprimed`, `enable528gatesprecassandpile`,
`pollutionconfigtogglesgatetheeffects`, pile/528 timing cluster — none touch this slice
(no production code in those paths changed between passing and failing runs).
