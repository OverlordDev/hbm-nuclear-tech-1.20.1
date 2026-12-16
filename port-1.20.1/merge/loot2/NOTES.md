# Loot2 — pile loot, crates and Bobmazon item unblocking (`loot2`) — 1.7.10 -> 1.20.1 / Forge 47.4.29

New package `com.hbm.port.item.loot2`. Originals: `com.hbm.items.ModItems` /
`ModItemsArmor`, `items.food.{ItemEnergy,ItemConserve,ItemCanteen}`, `items.med.ItemPill`,
`items.machine.ItemStamp`, `items.tool.{ItemWrench,ItemAmmoContainer,ItemRepairKit,ItemMatch,
ItemMS}`, `items.weapon.WeaponSpecial`, `items.armor.{ArmorTaurun,ArmorFSB}`,
`items.special.{ItemHot,ItemLootCrate}`, `GunFactory.EnumAmmo{Standard,Secret}`,
`itempool.{ItemPool,ItemPoolsPile}`, `util.LootGenerator`, `handler.BobmazonOfferFactory`,
`blocks.generic.BlockCrate` loot pools and `inventory.recipes.PressRecipes`.

This slice registers the 41 items that blocked the pile pools/Bobmazon/crate pools, plus the 8
`ItemStamp` ammo stamps needed to make the restored C9/C50 casing press recipes reachable
(49 item ids total). `HbmPort.java` is untouched.

## Merge steps

- Call `Loot2Registration.register(modBus)` from the mod constructor. The guarded
  `@Mod.EventBusSubscriber` `FMLConstructModEvent` handler already self-registers the slice in
  this worktree; the `registered` guard makes the merge call a harmless no-op second call.
  No other registration hook is required. `ArmorTaurun`'s DR set (`taurun`) was already in
  `DamageResistanceHandler` and now resolves against the registered pieces.
- Merge the ten `merge/loot2/lang_<code>.json` fragments into
  `assets/hbm/lang/<code>.json`. Each has the same 56 keys: the 49 `item.hbm.<id>` keys, six
  desc keys (`siox`, `ammo_container`, `ammo_container_alt`, `canned_bhole`, `canned_fist`,
  `canned_recursion`) and `item.ammo_standard.g40_he.name`. Values come from the original locale
  with the en_US value as fallback where the locale lacks a translation. Existing lang JSONs
  were not edited.
- No shared tag edits. No assembly/anvil/ammo-press recipe counts changed. Press recipe total
  changes 21 -> 25 (four C9/C50 casing rows).
- New recipe JSONs (19) live under `data/hbm/recipes/`; the new item models are under
  `assets/hbm/models/item/`, textures under `assets/hbm/textures/item/`.

## Files

New (15 Java files, 2,385 lines):

| File | Lines | Role |
|---|---:|---|
| `item/loot2/Loot2Registration.java` | 229 | 49 item registrations, Taurun material/abilities, guarded `register(IEventBus)` + `FMLConstructModEvent`, creative-tab lists |
| `item/loot2/DrinkItem.java` | 194 | `ItemEnergy` port: 4 bottles + 8 cans, specs, opener gate, containers/caps, effects/heal/radiation |
| `item/loot2/HotItem.java` | 61 | `ItemHot` port: per-stack `heat` tag, cooling tick, `heatUp`/`getHeat`/`getMaxHeat` |
| `item/loot2/BottleOpenerItem.java` | 51 | `WeaponSpecial(OPENER)` port: material 250 uses, 1-in-7 on-hit rolls |
| `item/loot2/WrenchItem.java` | 60 | `ItemWrench(tMatSteel)` port: steel sword stats, knockback on hit, pipe tooltip |
| `item/loot2/CanteenItem.java` | 77 | `ItemCanteen(180)` port: cooldown durability, drink gate, nausea/strength |
| `item/loot2/TaurunArmorItem.java` | 27 | `ArmorTaurun` port: undamageable `ArmorFSB` piece with starmetal layers |
| `item/loot2/AmmoContainerItem.java` | 94 | `ItemAmmoContainer` port: normal/makeshift flattened variants |
| `item/loot2/RepairKitItem.java` | 58 | `ItemRepairKit` port: hotbar gun repair, sound, wear |
| `item/loot2/MatchstickItem.java` | 44 | `ItemMatch` port: fire placement, survival consumption |
| `item/loot2/MysteryShovelItem.java` | 63 | `ItemMS` port: guarded `ntm_dirt` branch, tooltip |
| `item/loot2/CannedItem.java` | 87 | special `ItemConserve` types: can_key, FIST damage, RECURSION duplication |
| `item/loot2/LootCrateItem.java` | 109 | `ItemLootCrate` port: three missile-part lists derived from `MissileParts`, rarity loop |
| `item/loot2/SioxItem.java` | 35 | `ItemPill(0)` siox port: always-edible 10-tick consume, desc tooltip |
| `item/loot2/Loot2GameTests.java` | 1196 | 12 GameTests, batch `loot2` |

Modified source files (line counts after edit):

| File | Lines | Change |
|---|---:|---|
| `item/bobmazon/BobmazonOffers.java` | 219 | new standard/special/skipped tables (33/1 and 34/21) sorted by source index; updated reasons/comments |
| `item/bobmazon/BobmazonGameTests.java` | 504 | tables, counts, caps, page clamps, purchase index 22 -> 28 |
| `block/crate/CrateLoot.java` | 184 | public enum/accessors for tests, `machine_reactor_breeding` -> `machine_reactor`, docs |
| `world/loot/LootPoolsPile.java` | 170 | `powder_ash` meta 0 -> `ash_wood`; docs now say all entries resolve |
| `world/loot/LootGenerator.java` | 315 | javadoc only (flare-gun no-op reason now names the unported 40mm/G26 family) |
| `world/loot/World1GameTests.java` | 688 | all-resolve check, exact weighted picks for restored entries, ash mapping |
| `machine/press/PressRecipes.java` | 121 | four C9/C50 casing recipes + javadoc |
| `machine/press/PressStampGameTests.java` | 265 | total 25, C9 = 2, C50 = 2 |
| `weapon/EnumAmmo.java` | 153 | appended `G40_HE("g40_he")` (72 -> 73 constants) |
| `weapon/Guns{2..8}GameTests.java`, `RocketsGameTests.java` | 2-4 each | `EnumAmmo.values().length` 72 -> 73 |
| `item/recipes2/Recipes2bGameTests.java` | 656 | Bobmazon counts/pages/caps/skips updated |
| `item/exp/ExpGameTests.java` | 493 | folder offer indices 3/4 -> 6/7 |
| `item/food/FoodGameTests.java` | 318 | removed 5 now-ported ids from the absent list |
| `material/medical/MedicalGameTests.java` | 346 | removed `siox` from the absent list |
| `item/HbmStamps.java` | 88 | javadoc: C357/C44/C9/C50 stamps now registered by loot2; printing stamps stay unported |

## Registered items and flattening

| Id | Original | Values / behaviour |
|---|---|---|
| `bottle_nuka` | `ItemEnergy` bottle | stack 64, 32-tick drink, needs `bottle_opener`; heal 4, rad +5, Speed II + Haste II 30 s; returns `bottle_empty` + `cap_nuka` |
| `bottle_quantum` | `ItemEnergy` bottle | needs opener; heal 10, rad +15, Speed II + Resistance III + Strength II 30 s; `cap_quantum` |
| `bottle_sparkle` | `ItemEnergy` bottle | needs opener; heal 10, rad +5, Speed II + Resistance III + Strength III + Haste II 120 s; `cap_sparkle` |
| `bottle_rad` | `ItemEnergy` bottle | needs opener; heal 10, rad +15, Speed II + Resistance III + Fire Resistance I + Strength V + Haste II 120 s; `cap_rad` |
| `can_smart` | `ItemEnergy` can | Speed II + Resistance III + Strength I 30 s; returns `can_empty` + `ring_pull` |
| `can_creature` | `ItemEnergy` can | Speed I + Resistance III + Regeneration II 30 s |
| `can_redbomb` | `ItemEnergy` can | Speed I + Absorption III + Jump Boost II 30 s |
| `can_mrsugar` | `ItemEnergy` can | Speed I + Haste II + Jump Boost III 30 s |
| `can_overcharge` | `ItemEnergy` can | Speed II + Resistance III + Strength I 30 s |
| `can_luna` | `ItemEnergy` can | Speed II + Resistance III + Strength II + Regeneration III 30 s |
| `can_bepis` | `ItemEnergy` can | Speed IV + Resistance IV 30 s |
| `can_breen` | `ItemEnergy` can | Nausea I 30 s |
| `bottle_opener` | `WeaponSpecial(OPENER)` | stack 1, 250 uses, OPENER material (1.5 speed, 200 ench), attack modifier 3.5 (total 4.5); 1-in-7 on-hit blindness / slowness II / mining fatigue II / nausea, anvil sound, no wear |
| `canteen_vodka` | `ItemCanteen(3*60)` | stack 1, max damage 180, drinkable only at 0 damage (10 ticks), sets damage 180, Nausea 10 s + Strength III 30 s; cools 1 point per 20 entity ticks |
| `siox` | `ItemPill(0)` | stack 64, always edible, 10-tick use, consumes one; desc tooltip |
| `canned_bhole` | `ItemConserve` BHOLE | food 10 / 1.0, stack 64, gives `can_key`; vortex omitted (see Deviations) |
| `canned_fist` | `ItemConserve` FIST | food 6 / 0.75, gives `can_key`, 2 magic damage to eater |
| `canned_recursion` | `ItemConserve` RECURSION | food 1 / 1.0, gives `can_key`, 9-in-10 chance to add a fresh `canned_recursion` |
| `wrench` | `ItemWrench(tMatSteel)` | stack 1, steel sword tier (750 uses), attack modifier 5.0 (total 6.0); on-hit knockback along look vector + anvil sound, no wear; tooltip |
| `matchstick` | `ItemMatch` | stack 64; uses one match to light the faced air block unless creative |
| `gun_kit_1` | `ItemRepairKit(10)` | stack 1, max damage 9 (`dura - 1`), sound `item.spray`; hotbar repair 25% max durability per gun config |
| `gun_kit_2` | `ItemRepairKit(100)` | stack 1, max damage 99, sound `item.repair`; same repair logic |
| `ingot_chainsteel` | `ItemHot(100)` | stack 64, heat tag max 100, cools 1 per inventory tick, clears tag at 0 |
| `mysteryshovel` | `ItemMS` | stack 1, texture `cursed_shovel`, tooltip "Lost but not forgotten"; use-on guarded on missing `ntm_dirt` |
| `ammo_container` | `ItemAmmoContainer` meta 0 | stack 1, normal: up to 3 held `ItemGunStandard` defaults, full count, `item.unpack`, consumes itself |
| `ammo_container_alt` | `ItemAmmoContainer` meta 1 | stack 1, makeshift: ceil(count / 2), skips `gun_fatman`, leaves container intact when no eligible gun |
| `casing_small` | `ModItems.casing` meta small gunmetal | stack 64, item |
| `casing_large` | `ModItems.casing` meta large gunmetal | stack 64, item |
| `casing_small_steel` | `ModItems.casing` meta small weapon steel | stack 64, item |
| `casing_large_steel` | `ModItems.casing` meta large weapon steel | stack 64, item |
| `casing_shotshell` | `ModItems.casing` meta black powder shotshell | stack 64, item |
| `casing_buckshot` | `ModItems.casing` meta plastic shotshell | stack 64, item |
| `casing_buckshot_advanced` | `ModItems.casing` meta advanced shotshell | stack 64, item |
| `ammo_g40_he` | `ammo_standard` meta G40_HE | `EnumAmmo.G40_HE` appended (73 total), stack 64, texture `ammo_g40_he` copied from `ammo_standard.g40_he.png` |
| `loot_10` | `ItemLootCrate` meta 10 | stack 1, gives one size-10 fuselage part (33 parts in table order) |
| `loot_15` | `ItemLootCrate` meta 15 | stack 1, gives one size-15 fuselage part (26 parts) |
| `loot_misc` | `ItemLootCrate` misc | stack 1, gives one non-fuselage part with rarity (12 parts) |
| `taurun_helmet` / `taurun_plate` / `taurun_legs` / `taurun_boots` | `ArmorTaurun` (`ArmorFSB`, `aMatTaurun`/HBM_TRENCH) | undamageable, stack 1, defense 3/8/6/3, durability factor 150, enchant 10, iron plate repair, layers `starmetal_1` (helmet/plate/boots) and `starmetal_2` (legs); shared abilities: Strength 20/0, step 1, rad resist 0.125, 8 hazard classes; DR set `taurun`: physical 2/15%, fire 0/25%, explosion 0/25%, fall 4/50%, other 2/10% |
| `stamp_357` / `stamp_44` / `stamp_9` / `stamp_50` | `ItemStamp(1000, C357/C44/C9/C50)` | stack 1, max damage 1000; C9/C50 enable the four casing recipes |
| `stamp_desh_357` / `stamp_desh_44` / `stamp_desh_9` / `stamp_desh_50` | `ItemStamp(0, ...)` | stack 1, max damage 0 (unbreakable), same stamp types |

Flattening conventions follow the existing port:

- `ModItems.casing` metadata -> seven `casing_*` items in `EnumCasingType` order; textures copied from
  `casing.<type>.png` to `casing_<type>.png`; models point at the flattened names.
- `ammo_container` metas 0/1 -> `ammo_container` / `ammo_container_alt`, sharing one class and
  separate desc keys.
- `ammo_standard` `G40_HE` -> `EnumAmmo.G40_HE("g40_he")`, appended at the enum end so existing
  ordinals do not move; `ammo_g40_he` is registered in `Loot2Registration` and referenced from
  `EnumAmmo.itemId()`/`item()` like every other round.
- `powder_ash` meta 0 (WOOD) is not re-registered: the port already has all six flattened ash
  variants (`ash_wood`, `ash_coal`, `ash_misc`, `ash_fly`, `ash_soot`, `ash_fullerene`);
  `LootPoolsPile` maps the garbage entry to `ash_wood`.
- `machine_reactor_breeding` (crate METAL) maps to the port's existing `machine_reactor` block.
- Item models: 41 generated item models plus the 8 stamp models; `mysteryshovel` uses
  `hbm:item/cursed_shovel`; `ammo_g40_he` uses `hbm:item/ammo_g40_he`; casing models use
  `hbm:item/casing_*`; desh stamp models use `hbm:item/stamp_<n>_desh`.
- Textures: all 49 item textures plus `ingot_chainsteel_hot.png` and the two armor layers
  (`starmetal_1.png`, `starmetal_2.png`) are byte-identical to the originals (asserted in
  `Loot2GameTests.assetsModelsAndLangFragments`).
- 19 new crafting recipe JSONs:
  `wrench`, `canteen_vodka`, `siox` (x8), `ammo_container_alt`, `bottle_nuka`, `bottle_quantum`,
  `bottle_sparkle`, `bottle_rad`, `bottle_opener`, `matchstick` (x16),
  `matchstick_from_red_phosphorus` (x24), `casing_shotshell` (x2), `casing_buckshot` (x2),
  `casing_buckshot_advanced` (x2), `can_smart`, `can_redbomb`, `can_mrsugar`, `can_overcharge`,
  `can_luna`. Tags resolve to existing port items (`forge:dusts/coal` -> `powder_coal`,
  `forge:dusts/asbestos` -> `powder_asbestos`, `forge:dusts/saltpeter` -> `niter`,
  `forge:dusts/fluorite` -> `fluorite`, `forge:dusts/sulfur` -> `sulfur`,
  `forge:ingots/plastic` -> `ingot_polymer`/`ingot_bakelite`, `forge:plates/steel` ->
  `plate_steel`, `forge:ingots/steel` -> `ingot_steel`). `bottle_sparkle`/`bottle_rad` use
  `minecraft:gold_nugget` as the port's flattened gold nugget convention.

## Loot wiring

### Pile pools (`LootPoolsPile` / `LootGenerator`)

Every one of the 14 pile pools now resolves every entry at roll time. Definitions keep the
original entries, ranges and weights:

| Pool | Entries | Total weight | Loot2 effect |
|---|---:|---:|---|
| `POOL_PILE_HIVE` | 23 | 197 | `ammo_g40_he` (w2, 104-105), `bottle_nuka` (w20, 106-125), `bottle_quantum` (w1, 126) now pick |
| `POOL_PILE_BONES` | 3 | 17 | unchanged |
| `POOL_PILE_CAPS` | 3 | 24 | unchanged |
| `POOL_PILE_MED_SYRINGE` | 3 | 20 | unchanged |
| `POOL_PILE_MED_PILLS` | 4 | 40 | `siox` (roll 35-39) now picks |
| `POOL_PILE_MAKESHIFT_GUN` | 1 | 10 | unchanged |
| `POOL_PILE_MAKESHIFT_WRENCH` | 1 | 10 | `wrench` now picks |
| `POOL_PILE_MAKESHIFT_PLATES` | 1 | 10 | unchanged |
| `POOL_PILE_MAKESHIFT_WIRE` | 1 | 10 | unchanged |
| `POOL_PILE_NUKE_STORAGE` | 3 | 70 | unchanged |
| `POOL_PILE_OF_GARBAGE` | 23 | 410 | `powder_ash` meta 0 -> `ash_wood` (roll 200-214, 0-1 count) now picks |
| `POOL_PILE_MECHANICAL` | 7 | 340 | `defuser` already resolved to the deton slice item |
| `POOL_PILE_GEAR` | 11 | 340 | `canteen_vodka` (70), `casing_small_steel` (110), `casing_small` (140), `casing_buckshot` (180), taurun helmet/plate/legs/boots (260/280/300/320) now pick |
| `POOL_PILE_SUPPLIES` | 7 | 160 | `ammo_container` (roll 120-159, 2-3 count) now picks |

`LootGenerator`'s 14 named layouts keep the original RNG order, offsets and 0.02 gaussian
deviation. `LOOT_FLAREGUN` remains a documented no-op (unported `gun_flaregun` and
`EnumAmmoSecret` G26 rounds, rolls still consumed) and `LOOT_METEOR` stays a no-op (unported
MKU handler). `Loot2GameTests` fills medicine, makeshift gun, shit, mechanical, gear, supplies
and hive layouts and checks every pile entry is a resolved non-empty stack; `World1GameTests`
keeps its 14-name and layout checks plus the new resolution/pick assertions.

### Bobmazon (`BobmazonOffers`)

Both retained lists are now in ascending original `sourceIndex` order (this also fixes the
pre-existing standard order where `geiger_counter` source 4 came after folders source 6/7).
Standard: 33 retained + 1 skipped = 34 original; special: 34 retained + 21 skipped = 55 original.

| Metric | Before loot2 | After loot2 |
|---|---:|---:|
| Standard retained / skipped | 31 / 3 | 33 / 1 (`vending_machine:1` source 9 still skipped) |
| Special retained / skipped | 26 / 29 | 34 / 21 |
| Standard page count | 10 | 10 |
| Special page count | 8 | 11 |
| Standard cap total | 1414 | 1432 |
| Special cap total | 165 | 212 |
| Standard STEEL requirements | 5 | 6 |
| Special STEEL requirements | 22 | 28 |
| Special HIDDEN requirements | 4 | 6 |
| Special single-stack offers | 7 | 14 |

Restored standard offers: `gun_kit_1` (source 3, ASSEMBLY, 16 caps), `matchstick` (source 5,
STEEL, 16 x, 2 caps). Restored special offers: `ammo_container` (17, 16 x, 5 caps),
`gun_kit_1` (26, 1, 1 cap), `gun_kit_2` (27, 1, 3 caps), `loot_10`/`loot_15`/`loot_misc`
(32-34, 1 each, 2 caps), `ingot_chainsteel` (44, 1, 16 caps, HIDDEN), `mysteryshovel` (48, 1,
16 caps, HIDDEN). `BobmazonMenu.purchase` indices shift accordingly: the Orbital Death Ray
(`sat_laser`) offer is now special index 28 (was 22) and the special page clamp is 11 (was 8).
`ExpGameTests` folder indices move from 3/4 to 6/7. `Recipes2bGameTests` records the new
33/34 counts, 10/11 pages, 1432/212 caps and 1/21 skip sizes.

### Crate loot (`CrateLoot`)

| Pool | Change |
|---|---|
| `SUPPLY` | `ammo_container` (weight 2) restored; total weighted pool 33 -> 35 |
| `METAL` | `machine_reactor_breeding` -> `machine_reactor` (weight 6 restored) |
| `RED` | resolved pool 6 -> 9: added `mysteryshovel`, `bottle_sparkle`, `bottle_rad`; still unresolved: `gun_autoshotgun_sexy`, `ammo_m44_equestrian`, `ammo_g12_equestrian`, `ammo_bmg50_equestrian`, `ntm_dirt` (size 9 is within the test's 4..14 red-collection range) |
| `CAN` | fully resolved 25 -> 36 entries: restored `canned_bhole`, `canned_fist`, `canned_recursion` and all 8 energy-drink cans |
| `AMMO` | `ammo_g40_he` now resolves in `AMMUNITION` (2-4 rounds per roll, index 12) |
| `WEAPON` | unchanged resolved weight 30 (10+7+5+5+1+2) because `gun_liberator`/`gun_flaregun` stay unported |
| `LEAD` | unchanged (23 unique entries) |

`CrateLoot` and its `pool()`/`contents()` were widened to public so the contract test can assert
pool composition directly; existing `CrateGameTests`/`Crate2GameTests` assertions remain true.

### Press recipes and stamps (`PressRecipes`)

Four C9/C50 casing recipes added in original table order between PLATE and WIRE:
`plate_gunmetal + C9 -> 4 casing_small`, `plate_gunmetal + C50 -> 2 casing_large`,
`plate_weaponsteel + C9 -> 4 casing_small_steel`, `plate_weaponsteel + C50 -> 2 casing_large_steel`.
All eight stamp items (C357/C44/C9/C50 + desh variants) are registered, so the recipes are
reachable in-game and both regular and desh C9/C50 stamps resolve them. Counts: total 21 -> 25,
FLAT 4, PLATE 5, WIRE 11, CIRCUIT 1, C9 0 -> 2, C50 0 -> 2, PRINTING 0.

## Tests

- New `Loot2GameTests` (batch `loot2`, 12 tests):
  `itemsRegisteredWithOriginalIdsAndStats` (ids, stack sizes, materials, stamp types,
  weapon attack values, cooldowns, tooltips, HotItem tick/tag clearing),
  `assetsModelsAndLangFragments` (byte-identical textures/models/armor layers, 10 lang fragments
  and exact key set/description strings), `drinksConsumablesAndCanteenBehave` (opener gate,
  containers/caps, effects, radiation, heals, siox, canteen cooldown, canned specials and
  recursion outcomes), `taurunArmorValuesAbilitiesAndResistance` (material, pieces, full-set
  abilities, DR physical/fire/fall, tooltip lines), `craftingRecipesMatchOriginal` (all 19
  recipe grids/results, press casing recipes and blocked-recipe absence),
  `lootPoolDefinitionsStillMatchAndResolveAll` (all 14 definitions/weights, every entry
  resolves, exact picks incl. ash_wood, named layout fills), `bobmazonRestoredOffersAndCounts`
  (exact tables, pages, caps, steel/hidden/one-stack counts, ordering),
  `crateLootPoolsResolveRestoredItems` (pool composition, roll ranges, ammo_g40_he),
  `lootCratesContainMissileParts` (derived lists 33/26/12, choose, crate consumption),
  `ammoContainerAndRepairKitBehave` (normal/makeshift containers, fatman skip, sounds, kit wear,
  out-of-hotbar gun), `stillBlockedItemsAndReasonsStayDocumented` (unported ids, skip reasons,
  weapon weight, absent recipes), `hotItemMatchstickAndMysteryShovelBehave` (matchstick
  survival/creative fire, mystery shovel inert).
- Updated existing tests: `World1GameTests` (all pile entries resolve, exact weighted picks for
  restored items, ash_wood mapping), `BobmazonGameTests`, `Recipes2bGameTests`, `ExpGameTests`,
  `FoodGameTests`, `MedicalGameTests`, `PressStampGameTests`, `Guns{2..8}GameTests` and
  `RocketsGameTests` (EnumAmmo 72 -> 73).
- No existing test assertions were weakened; the only removals are the five now-ported food ids
  and `siox` from absence lists and the skipped-offer entries that are now retained.

Final verification run output is recorded in `merge/loot2/TEST_OUTPUT.txt`.

## Still blocked / deviations

- **Still unported (named in skipped offers / crate pools / layouts):**
  `gun_liberator`, `gun_flaregun`, `gun_autoshotgun_sexy` (gun implementations/factory not
  ported); secret equestrian rounds `ammo_m44_equestrian`, `ammo_g12_equestrian`,
  `ammo_bmg50_equestrian` (`EnumAmmoSecret` not ported); `ntm_dirt` block (mysteryshovel use-on
  is therefore inert, guarded by registry lookup); `book_of_` (ItemBook GUI not ported);
  `mese_pickaxe` (Mese material/rock-breaker/tool ability absent); kit items (`nuke_starter_kit`,
  `nuke_advanced_kit`, `nuke_commercially_kit`, `boy_kit`, `prototype_kit`, `missile_kit`,
  `euphemium_kit`, custom NBT kits `Fusion Man kit`, `Maid's Cleaning Utensils kit`,
  `The Nut Bucket kit`, `Frenchie's Reward kit`), `jetpack_vector`, `jetpack_tank`
  (jetpack items/flight/refuel dependency), `spawn_chopper`, `spawn_ufo` (EntityHunterChopper /
  EntityUFO absent), `struct_launcher_core`, `struct_launcher_core_large` (blocks absent),
  `crucible:3` (damaged crucible sword absent), `loot_20`, `casing_bag`, `stamp_book`
  (printing-stamp GUI), `ingot_steel_dusted`, `g26_flare*` enum ids. Bobmazon's
  `vending_machine:1` variant remains unflattened; `LOOT_FLAREGUN`/`LOOT_METEOR` stay no-ops.
- **`canned_bhole`:** `EntityVortex` (0.5, shrink 0.01, noBreak) is not ported; food, `can_key`
  and desc line are active (same documented omission as singularities in the exp slice).
- **`siox`:** consumes one item and keeps its tooltip; the unported asbestos/black-lung reset
  and default-off potion sickness are not applied (matches the med slice's herbal-paste
  omission).
- **`DrinkItem`/`CanteenItem`:** potion-sickness config gate is absent (default off);
  `FakePlayer` branch uses a vanilla TNT-interaction explosion at radius 5; radiation uses
  `EntityRadiation.incrementRadiation` (the port's direct equivalent of
  `contaminate(..., RAD_BYPASS, n)`); canteen's polaroid-11 tooltip branch has no port
  equivalent so the default lines are kept.
- **`HotItem`:** original stored heat in one static int shared by all instances; port stores it
  per stack tag so multiple stacks stay independent. `ingot_chainsteel` has no smelting/anvil
  recipe: the chainsteel anvil recipe needs unported `ingot_steel_dusted` and the heat smelt is
  not representable in the current anvil serializer.
- **`WrenchItem`:** original right-click linked `TileEntityPipelineBase` anchors (1.7.10-only
  block entity); the port has no equivalent, so right-click passes and the pipe-start tooltip is
  read-only if `x`/`y`/`z` tags are present. On-hit knockback and anvil sound are implemented;
  no wear like the original.
- **`ArmorTaurun`:** worn OBJ model textures have no port renderer, so pieces keep the original
  `starmetal_1`/`starmetal_2` armor layers; the original HAT hide flag has no port field;
  `setMaxDamage(0)` equivalent is `isDamageable` overridden false. DR pattern `taurun` already
  existed in `DamageResistanceHandler` and now resolves.
- **`AmmoContainerItem`:** port scans the main inventory for `ItemGunStandard` (the 1.20.1 class
  carrying `defaultAmmo`), shuffles via `Collections.shuffle`, gives up to 3 stacks, halving with
  ceil for makeshift and skipping `gun_fatman`; no-gun use does not consume the container.
- **`RepairKitItem`:** scans hotbar slots 0..8, repairs 25% of `maxDurability` per config when
  wear > 0, plays `item.spray`/`item.repair` and spends one durability (1.20.1
  `hurtAndBreak`); max damage uses `dura - 1` exactly (9/99).
- **Recipes not invented:** no crafting recipes for `gun_kit_1`, `gun_kit_2`, `can_creature`,
  the three special conserves, taurun pieces, loot crates, `mysteryshovel` or `ingot_chainsteel`;
  the existing `AmmoPressRecipes` stay at 13 recipes (the 74 casing rows belong to the out-of-scope
  ammo press list) and assembly/anvil counts are unchanged.
- **Lang fragments:** per the slice rules existing `assets/hbm/lang/*.json` files were not
  edited, so the six desc keys and the 49 item names are supplied through the merge fragments
  only; the item classes read the same keys with a missing-key guard (like prior slices), and
  the literal original tooltips are active immediately.
