# kits1 slice notes

Worktree slice: `port-1.20.1` (do not commit). Adds the remaining HBM 1.7.10 starter-kit / jetpack /
launcher-structure / `ntm_dirt` / `book_of_` / `mese_pickaxe` / `survey_scanner` / `inf_water` /
`watch` / `weapon_pipe_lead` / `crucible` / euphemium armor items and blocks, restores their recipes
and Bobmazon offers, and adds the `kits1` GameTest batch (11 tests, 2590 total tests in the run).

## Merge instructions

- `KitRegistration` self-registers through `@Mod.EventBusSubscriber` + `FMLConstructModEvent` (so
  `HbmPort.java` was not edited). It also exposes an idempotent guarded
  `KitRegistration.register(IEventBus modBus)`; merge call:
  `KitRegistration.register(modBus);` (if adding that call to `HbmPort`, the self-registration guard
  keeps it safe, or remove the `@Mod.EventBusSubscriber`/`onConstruct` hook as in earlier slices).
- `KitsClient` self-registers on the client mod bus (`MenuScreens` + `kit_custom` item tint).
- Append all 61 keys from each `merge/kits1/lang_<code>.json` to
  `port-1.20.1/src/main/resources/assets/hbm/lang/<code>.json` for the ten locales
  (`de_de en_us fr_fr it_it ja_jp pl_pl pt_br ru_ru uk_ua zh_cn`). The fragments contain new keys
  only (zero overlap with the existing files at this revision).
- No `HbmPort.java`, existing lang JSON, original `src/` file, or `MaterialGameTests.java` was edited.

## Registration surface (`com.hbm.port.item.kits.KitRegistration`)

- 57 item ids in `KitRegistration.ITEM_MAP` (`ids()`): the 20 starter/stealth kits, `kit_custom`,
  `book_of_`, jetpack items + 9 flattened parts, wings, tools/misc items, euphemium armor, 5 inert
  micro missiles, and inert `spawn_chopper`/`spawn_ufo`.
- 4 blocks (`struct_launcher_core`, `struct_launcher_core_large`, `ntm_dirt`, `statue_elb_f`) with
  their 4 `BlockItem`s, 1 block entity type (`statue_elb_f`), 1 menu type (`book_of_`).
- Creative tabs: tools/misc items -> Tools & Utilities; jetpacks/parts/wings/missiles/`crucible` ->
  Combat; the two launcher cores -> Functional Blocks; `ntm_dirt`, `statue_elb_f` hidden from tabs
  (original `ntm_dirt` creative tab null, statue hidden/NEI-hidden).

## Item / kit table

Textures are byte-identical copies of the named original under
`src/main/resources/assets/hbm/textures/items/` (or `blocks/`/`armor/`/`gui/`); every new id has an
item model (`assets/hbm/models/item/<id>.json`). "Recipe" lists restored recipe JSONs; a dash means
no recipe was invented because the original recipe is absent or blocked by a missing dependency.

### Starter kits (all `StarterKitItem`, stack 1, consumed with `item.unpack`)

| id | contents / behaviour | recipe | texture |
|---|---|---|---|
| `nuke_starter_kit` | exact starter list: uranium 32, yellowcake 32, 7 machines (press, blast furnace, gascent, assembly machine, chemical plant, industrial turbine x2), radaway 8, radx 2, stamp_titanium_flat x3, steel/lead/copper 64 each, gas_mask_m65, geiger_counter; equips red hazmat (displaces old armor at eye height) | - | `nuke_starter_kit.png` |
| `nuke_advanced_kit` | exact advanced list (yellowcake/plutonium 64, steel/copper/tungsten/lead/polymer 64, machines x3/x3/x2/x2/x2/x4/radgen/rtg/x3/plant x2/fluidtank, pile_brick 64+61, rtg pellets 3+3, empty cells/rods 32, coolant barrel x4, radaway_strong x4, radx x4, iodine, geiger, survey_scanner, mask); equips grey hazmat | - | `nuke_advanced_kit.png` |
| `nuke_commercially_kit` | exact commercial list (pile_brick 64+61, fluidtank x8, pu238be 40, u233 40, uranium_fuel 32, plutonium_fuel 16, mox_fuel 8, inf_water_mk2 x3, empty rods/barrels/tanks, steel barrel 16, iron plate 64, ink sac 64, radaway_flush 8, blood 8, iodine 8, filter combo x3); equips grey hazmat | - | `nuke_commercially_kit.png` |
| `nuke_electric_kit` | exact electric list (coils, motor 4, vacuum/capacitor/basic circuits 16, red copper wiring, magnetron 5, selenium piston x3, diesel/biofuel canisters 16 each, potato battery, screwdriver, excavator, diesel x2, red cable 64, coated wire 16, red pylon 8, battery sockets 4, lead battery packs 4, HE<->RF converters); no hazmat | - | `nuke_electric_kit.png` |
| `gadget_kit` | `nuke_gadget`, early explosive lenses x4, wireing, core; equips standard hazmat | - | `gadget_kit.png` |
| `boy_kit` | `nuke_boy`, shielding, target, bullet, propellant, igniter; equips standard hazmat | - | `boy_kit.png` |
| `man_kit` | `nuke_man`, early lenses x4, man igniter/core; equips standard hazmat | - | `man_kit.png` |
| `mike_kit` | `nuke_mike`, explosive lenses x4, man_core, mike_core, mike_deut, mike_cooling_unit; equips standard hazmat | - | `mike_kit.png` |
| `tsar_kit` | `nuke_tsar`, explosive lenses x4, man_core, tsar_core; equips standard hazmat | - | `tsar_kit.png` |
| `multi_kit` | `bomb_multi` x6, TNT 26, gunpowder 2, cluster/fire/poison pellets x2, gas pellet x2 | - | `multi_kit.png` |
| `custom_kit` | `nuke_custom`, custom_tnt x6, custom_nuke x4, custom_hydro x2, custom_amat x2, custom_dirty x3, custom_schrab, custom_fall | - | `custom_kit.png` |
| `fleija_kit` | `nuke_fleija`, fleija_igniter x2, fleija_propellant x3, fleija_core x6; equips grey hazmat | - | `fleija_kit.png` |
| `prototype_kit` | `nuke_prototype`, igniter, cell_sas3 x4, rod_quad uranium/lead x4 each, rod_quad np237 x2; equips grey hazmat | - | `prototype_kit.png` |
| `missile_kit` | `launch_pad`, 3 designators, and the 21 original `missile_*` stacks (generic through doomsday plus taint/micro/bhole/schrabidium/emp) | - | `missile_kit.png` |
| `euphemium_kit` | euphemium helmet/plate/legs/boots + `statue_elb_f` | - | `euphemium_kit.png` (copied from original `code.png`) |
| `solinium_kit` | `nuke_solinium`, solinium_igniter x4, solinium_propellant x4, solinium_core; equips red hazmat | - | `solinium_kit.png` |
| `hazmat_kit` | equips standard hazmat set only | - | `hazmat_kit.png` |
| `hazmat_red_kit` | equips red hazmat set only | - | `hazmat_red_kit.png` |
| `hazmat_grey_kit` | equips grey hazmat set only | - | `hazmat_grey_kit.png` |
| `stealth_boy` | applies invisibility 600 ticks amplifier 1, plays `item.unpack`, stack 1, consumed (original `ItemStarterKit` branch) | - | `stealth_boy.png` |

### `kit_custom` and custom NBT kits

| id | contents / behaviour | recipe | texture |
|---|---|---|---|
| `kit_custom` | single item implementing `ItemKitCustom` + `ItemKitNBT`: original `items` list (`slot` entries), `color1`/`color2` ints, `display.Name`/`display.Lore` JSON components with original `§r`/`§r§7` prefixes, multi-layer tint, `Contains:` tooltip, right-click gives contents and consumes; no recipe | see Bobmazon variants | `kit.png` + `kit_1.png` + `kit_2.png` (layered model) |

### Jetpacks, parts and wings

| id | contents / behaviour | recipe | texture |
|---|---|---|---|
| `jetpack_tank` | stack 16 reserve tank; fills a worn jetpack with up to 1000 mB kerosene, plays `item.jetpackTank`, consumed only when fuel fits; no recipe | - | `jetpack_tank.png` |
| `jetpack_fly` | kerosene 12,000 micro-buckets; +0.1 y thrust to 0.4, rate-5 fuel use, `weapon.flamethrowerShoot` | `jetpack_fly.json` | `jetpack_fly.png` |
| `jetpack_break` | kerosene 12,000; automatic hover when enabled/not sneaking, sneaking hover boost, rate 10/5, same thrust cap | `jetpack_break.json` | `jetpack_break.png` |
| `jetpack_vector` | kerosene 16,000; vector look thrust (0.1), cap 0.4, rate 3 | `jetpack_vector.json` | `jetpack_vector.png` |
| `jetpack_boost` | balefire 32,000; look thrust 0.25, speed cap 5, y cap 0.6, rate 1 | `jetpack_boost.json` | `jetpack_boost.png` |
| `jetpack_modular` | part booleans `p0..p8`, `fuel` micro-buckets, `mode`, `cooldown`; tank/ext/thruster/wings swaps, fuel reset on tank swap, fuel-use 1,000/5,000 for thrusters/large, mode gating, tooltip | `jetpack_modular.json` | `jetpack_modular.png` (copied from original `jetpack_winged.png`) |
| `jetpack_part_tank_coalgas` | `EnumJetpackPart.TANK_COALGAS` tank 2,000,000, coalgas, velocity .75 | `jetpack_part_tank_coalgas.json` | `jetpack_part_tank_coalgas.png` |
| `jetpack_part_tank_kerosene` | kerosene tank 4,000,000, velocity 1.0 | `jetpack_part_tank_kerosene.json` | `jetpack_part_tank_kerosene.png` |
| `jetpack_part_tank_jetfuel` | jetfuel tank 8,000,000, velocity 1.25 | `jetpack_part_tank_jetfuel.json` | `jetpack_part_tank_jetfuel.png` |
| `jetpack_part_extension_tanks` | +12,000,000 tank capacity; requires a tank installed; pass if none | `jetpack_part_extension_tanks.json` | `jetpack_part_extension_tanks.png` |
| `jetpack_part_thrusters` | velocity .1, fuel usage mult 1.0 | `jetpack_part_thrusters.json` | `jetpack_part_thrusters.png` |
| `jetpack_part_thruster_large` | velocity .3, fuel usage mult 5.0; recipe blocked by missing `plate_rubber` | - | `jetpack_part_thruster_large.png` |
| `jetpack_part_stabilizer` | stabilizer flight model (STABILIZER/STABILIZER_HOVER modes) | `jetpack_part_stabilizer.json` | `jetpack_part_stabilizer.png` |
| `jetpack_part_wings` | wing flight model (GLIDE/POWERED_GLIDER modes) | `jetpack_part_wings.json` | `jetpack_part_wings.png` |
| `jetpack_part_wings_lmg` | second wing flight model, no recipe (original had no recipe) | - | `jetpack_part_wings_lmg.png` (copied from original wings texture) |
| `wings_limp` | glider fall clamp -0.4, sneak boost, `onArmorTick`/mod update | anvil construction `16 bone + 4 leather + 24 feather`, tier 2 | `wings_limp.png` |
| `wings_murk` | murky hover/glide movement with active/held input and damping | anvil smithing `wings_limp + particle_tachyon`, tier 1916169 | `wings_murk.png` |

### Tools, books, launcher blocks, dirt and statue

| id | contents / behaviour | recipe | texture |
|---|---|---|---|
| `mese_pickaxe` | `MesePickaxeItem`: MESE level 4, 0 uses (unbreakable), speed 100, enchant 200, repair `plate_paa`, attack modifier 34 (total 35); abilities HAMMER 2, HAMMER_FLAT 2, RECURSION 2, SILK 0, LUCK 5, EXPLOSION 3, STUN 3, BEHEADER 0; stack 1 | - (original needs `blades_desh` + `chlorophyte_pickaxe`) | `mese_pickaxe.png` |
| `crucible` | `CrucibleSwordItem`: max damage 3, active damage 0..3; active attributes attack modifier 4999 (total 5000), attack speed -2.4, movement +1; depleted empty attributes; active hit plays zombie wood break + strong attack, red dust burst on kill, advances damage; depleted hit says "Not enough energy."; red `Charge [||||||...]` tooltip | - | `crucible.png` |
| `book_of_` | `BookItem` stack 1, right-click opens `BookMenu`/`BookScreen` using original book GUI texture; tooltip "Edition 4, gold lined pages" | - | `book_of_.png`, GUI `gui_book.png` |
| `survey_scanner` | scans 11x11 column grid from y+15 by 2 for ported oil/coltan/depth/schist/australium blocks and reports original colored chat lines; beryllium + entanglement kit -> Nether teleport; `useOn` guarded | `survey_scanner.json` | `survey_scanner.png` |
| `inf_water` | `InfiniteFluidItem(WATER, 50, 1)`, only pressure 0 | - | `inf_water.png` |
| `inf_water_mk2` | `InfiniteFluidItem(WATER, 500, 1)`, stack 1 | `inf_water_mk2.json` | `inf_water_mk2.png` |
| `watch` | stack 1, EPIC rarity, no behaviour (original `ItemCustomLore`) | `watch.json` | `watch.png` |
| `weapon_pipe_lead` | `PipeLeadItem` (original unlocalized id `weapon_pipe_lead`): PIPE_LEAD uses 250, efficiency 1.5, enchant 25, level 1, attack modifier 6 (total 7), original manual-override tooltip | `weapon_pipe_lead.json` | `weapon_pipe_lead.png` (copied from original `pipe_lead.png`) |
| `euphemium_helmet/plate/legs/boots` | `EuphemiumArmorItem`: EUPHEMIUM material defense 3/8/6/3, toughness 15,000,000, enchant 100, iron equip sound, unbreakable (`canBeDepleted=false`), EPIC, layers `euphemium_1/2.png`; full set gives Regen/Resistance/Fire Resistance/Saturation amplifier 127 duration 5 and clamps fall speed `motionY >= -0.25` | `euphemium_helmet.json`, `euphemium_plate.json`, `euphemium_legs.json`, `euphemium_boots.json` | `euphemium_*.png`, armor `euphemium_1.png`/`euphemium_2.png` |
| `missile_taint/micro/bhole/schrabidium/emp` | inert `MissileItem(MissileTier.TIER0)` placeholders so the exact `missile_kit` list and recipes resolve | `missile_micro/bhole/emp.json`; taint and schrabidium blocked | original `missile_*.png` |
| `spawn_chopper`, `spawn_ufo` | inert stack-1 items (original entities unported) | - | `spawn_chopper.png` (original `chopper.png`), `spawn_ufo.png` |
| `struct_launcher_core` | block, hardness 5, resistance 10, metal sound, requires correct tool; no block entity/multiblock logic; block item + loot table | `struct_launcher_core.json` | block `struct_launcher_core.png` |
| `struct_launcher_core_large` | same plain block properties for large core; block item + loot table | `struct_launcher_core_large.json` | block `struct_launcher_core_large.png` |
| `ntm_dirt` | block hardness .5, gravel step sound, no creative tab; drops `minecraft:dirt`; no-op vanilla dirt model/texture; `MysteryShovelItem` interaction restored to drop 3 `ingot_u238m2` stacks | - | vanilla dirt via block model |
| `statue_elb_f` | `StatueBlock`: hardness/resistance infinite, light 1, metal sound, half-block shape, rotation property; red key removes and cracked key is consumed; `StatueEntity` heals/feeds players within 4 blocks each server tick with amplifier 99 duration 5; hidden, loot table; renders `code` texture cube (no original statue TESR model) | - | block `code.png` (copied original `blocks/code.png`) |

### New item tags

- `data/hbm/tags/items/any_rubber_ingot.json`: `ingot_rubber`, `ingot_biorubber` (restores jetpack recipes).
- `data/hbm/tags/items/any_resistant_alloy_ingot.json`: `ingot_tcalloy`, `ingot_cdalloy` (restores extension tanks recipe).

### Anvil / assembly additions

- `AnvilRecipes` construction 158 -> 159: appended `wings_limp` (16 `minecraft:bone`, 4 `minecraft:leather`, 24 `minecraft:feather`, tier 2).
- `AnvilRecipes` smithing 18 -> 19: appended `wings_murk` (`wings_limp` + `particle_tachyon`, tier 1916169; LBSM unlock still lowers tier to 1 when enabled as in the original class).
- `data/hbm/recipes/assembly/ass_chopper.json`: 24 `plate_cast_combine_steel`, 32 `plate_steel`, 48 `wire_fine_magnetized_tungsten`, 5 `motor_desh`, 1 `circuit_controller_advanced` -> `spawn_chopper`, 1200 ticks, 100 power. Assembly counts 547/544/477 -> 548/545/478 (`all`/plate-pool available/copper index).
- Press recipe count unchanged at 36; new recipe JSON count 30 crafting + 1 assembly.

### Bobmazon (`BobmazonOffers`)

- `Offer` record keeps the 6-argument constructor and adds `@Nullable String variant`; `stack()` materializes the original metadata/NBT payloads: `vending_snacks` (`BlockStateTag {snacks:"true"}`), `crucible_damaged` (damage 3), `fusion_man` (20-stack custom kit, colors FF00FF/800080, "§rFusion Man", lore "For the nuclear physicist on the go"), `nut_bucket` (4 NBT stacks "Cock Joke", "Class A Horse Semen", "Get Nutted, Dumbass", `gem_alexandrite`; name "The Nut Bucket").
- STANDARD: 34 retained, 0 skipped, pageCount 11, cap total 1496, steel 6, single 22; restored source 9 `vending_machine:1` variant.
- SPECIAL: 53 retained, 2 skipped (source 52 Maid's Cleaning Utensils kit: missing `gun_m2`/`gun_autoshotgun`; source 54 Frenchie's Reward kit: missing `gun_minigun_lacunae`; RPA armor is present and no longer cited), pageCount 17, cap total 527, steel 41, hidden 12, single 33; sources 51/53 map to retained indices 51/52 (`kit_custom` variants).
- `originalCount` still returns 34 standard / 55 special. `SPECIAL_SKIPPED` reasons corrected to cite only actually missing guns.

## Numeric assertions / test updates (honest counts)

Updated existing tests (all numeric changes documented):

- `BobmazonGameTests`: table adds offers source 9, 18-25, 28-29, 37-38, 40, 46-47, 49-53; pages 10/11 -> 11/17; rating bar check index 9 -> 10 (source 9 vanilla index 9 is rating 0 -> bar -1, source 10 rating 9 -> 35); clamp 10/11 -> 11/17; hidden purchase index 28 -> 41; count table 33/34/1/21 -> 34/53/0/2; caps 1432/212 -> 1496/527, steel 28 -> 41, hidden 6 -> 12; special single 14 -> 33.
- `Loot2GameTests`: Bobmazon counts 33/34 -> 34/53, pages 10/11 -> 11/17, skipped 1/21 -> 0/2, special table offset rows, stats 1432/212/6/28/6/14 -> 1496/527/6/41/12/33; Fusion Man stack count 21 -> **20** (original list has 20 stacks; 21 was a test/notes miscount); crate RED pool 9 -> 10 and RED roll range 9..9 -> 10..10 (the RED pool returns all entries, original behavior); `PressRecipes.recipeCount()` 25 -> **36** (pre-existing stale assertion; actual PressRecipes has 36 = 7 FLAT + 13 PLATE + 4 C9/C50 + 11 WIRE + 1 CIRCUIT, as `RecipeUnblock1GameTests`/`PressStampGameTests` already assert); lang fragment test now verifies each fragment equals the merged locale file (the loot2 fragments were merged into `assets/hbm/lang` before this slice, so the old "not already present" check failed); removed `rpa_*` from the still-blocked list because RPA armor is registered by the powered-armor slice; skipped-offer assertion now expects the two gun-blocked kits.
- `RecipeUnblock1GameTests`: construction 158 -> 159; `anvilStillBlockedRowsStayAbsent` removes `wings_limp` (restored) and the four loot2 ammo stamps (`stamp_9`, `stamp_50`, `stamp_desh_9`, `stamp_desh_50`) from the absent list and asserts those stamps are present (stale absent list from before loot2); still-blocked items remain absent.
- Assembly counts 547/544/477 -> 548/545/478 and copper index 477 -> 478: `ClientGui2GameTests`, `DetonGameTests`, `ExpGameTests`, `PartsAutoGameTests`, `PipesGameTests`, `Recipes2bGameTests`, `AssemblyDataGameTests`, `AssemblyFluidGameTests`, `AssemblyGameTests`, `ExpGameTests` (also `Recipes2bGameTests` anvil 158 -> 159); `AssemblyGameTests` stale failure message 538 -> 548; `OreProc2GameTests` anvil 158 -> 159 (message updated).
- Anvil counts 158 -> 159 construction: `PartsAutoGameTests`, `PipesGameTests`, `Recipes2bGameTests`, `AnvilRecipePortGameTests` `TOTAL_CONSTRUCTION` 158 -> 159, `RecipeUnblock1GameTests`; smithing 18 -> 19 in `AnvilGameTests` (message updated).
- `ExpGameTests`: restored `dns_helmet/plate/legs/boots` and `missile_bhole/micro/emp` are now expected present rather than absent (original assertion inverted because items now exist).
- `MobGameTests`: `spawn_chopper` now expected present (plus `spawn_ufo`), hunter chopper entity still absent.
- `BreedRodGameTests`: `book_of_` now expected present and its `rod_of_discord` magic recipe expected; Bobmazon source 53 no longer skipped and `weapon_pipe_lead` present; `canned_conserve`/`pipe_lead` remain absent.
- `Recipes2bGameTests`: Bobmazon counts/pages/caps/skips updated (1496/527, 34/53, 11/17, skipped 0/2 with the two precise gun reasons).
- `OreProc2GameTests`: anvil count 158 -> 159.

New `KitsGameTests` batch (`@GameTest(batch = "kits1")`, 11 tests, template `empty`):
1. `registrationAssetsAndCreativeTabs`: 57 item ids, block registrations/models/blockstates/loot tables, hardness/light/shape, creative tabs.
2. `starterKitsSpawnExactContents`: exact contents, consumptions, sounds, tooltip warnings, all hazmat armor tiers + displacement/eye-height drops, fluid barrel NBT, stealth_boy.
3. `kitCustomNbtColorsAndBobmazonPayloads`: custom NBT name/lore/items/colors/tint, `kit_custom` layered model, Bobmazon snacks/crucible/Fusion Man (20)/Nut Bucket payloads.
4. `jetpackFuelFlightRefuelAndParts`: jetpack fuel/fill, tank tooltip/refuel/wrong-fuel rejection, modular part install/swap/extension gating/modes/fuel consumption (1000/5000), reserve tank.
5. `wingsAndOtherMiscBehaviours`: wings, mese material/abilities, crucible attributes/tooltip/hits, pipe/watch, euphemium full-set effects/slow-fall, scanner/infinite water items.
6. `launcherSpawnNtmDirtAndStatueBehaviours`: inert spawn items, ntm dirt block/sound, statue heal/feed + cracked-key removal.
7. `bookGuiAndMagicRecipes`: book tooltip, 3 magic recipes, BookMenu slots/stillValid/result/take, GUI PNG.
8. `bobmazonCatalogRestoredOffersAndPurchases`: catalog counts/pages/caps/stats, vending snacks purchase/crate, hidden Fusion/Nut offers purchase/payloads.
9. `cookingRecipesCrateLootAndAssembly`: 30 restored recipes load, 11 blocked recipes absent, JSON shapes/keys/counts, `ass_chopper` values, assembly 548/545/478, anvil 159/19 + wings recipes, RED crate 10 entries/roll, `ntm_dirt` entry.
10. `languageFragmentsAndByteIdenticalAssets`: 61 keys x 10 locales new/nonempty, original PNG byte-identity for copied item/block/armor/GUI assets, key en_us strings.
11. `stillBlockedItemsAndPreciseReasons`: still-missing items absent, Bobmazon skip reasons precise, omitted MagicRecipes absent, chopper/UFO entity absent, inert spawn items present.

Final verification: `.\gradlew.bat build runGameTestServer --console=plain` after deleting `run/world`; key output copied to `merge/kits1/TEST_OUTPUT.txt` (2590 tests, all 2590 passed, BUILD SUCCESSFUL).

## Deviations / omitted original behavior (documented)

- `spawn_chopper` / `spawn_ufo` are inert stack-1 items; `EntityHunterChopper` and `EntityUFO` are not ported. The `ass_chopper` assembly recipe is restored so Bobmazon/assembly data matches; no entity spawn is performed.
- Five missing micro missiles (`missile_taint`, `missile_micro`, `missile_bhole`, `missile_schrabidium`, `missile_emp`) are inert `MissileTier.TIER0` placeholders to make the exact `missile_kit` list resolve. Their original entity/projectile behavior is not added; `missile_taint` and `missile_schrabidium` recipes stay blocked (`cell_anti_schrabidium` and fluid-dict blockers). `missile_emp_strong`, `missile_anti_ballistic`, `missile_stealth`, `missile_shuttle` remain absent.
- `statue_elb_f`: 1.7.10's unlocalized id `#undef` is not a legal 1.20.1 resource location, so the original Java field name is used. The original `ModelStatue` TESR is not ported; the block renders a `code`-textured cube with the original half-block shape/light 1/hardness/resistance. `StatueEntity` uses a simpler 4-block spherical check (original combined 4-block distance and 8-block eye-height box); heal/saturation (5 ticks, amplifier 99) are preserved.
- Jetpacks: regular/fly/break/vector/boost formulas, fuel capacities, sound/pitch/fuel rates, armor-mod slot rules and tank refueling are ported. The modular jetpack keeps exact part flags (`p0..p8`), fuel capacity/consumption, tank/extension/thruster/wings swaps, mode gating, cooldown and tooltips, but the per-mode fine-grained flight models are unified to one thrust/lift/glide model; the original `HbmPlayerProps` wing-extension/first-person-animation/gun-primary presentation fields and part renderers are omitted. `jetpack_part_thruster_large` recipe stays blocked by missing `plate_rubber`; `jetpack_part_wings_lmg` has no original recipe.
- `MesePickaxeItem`: original abilities present in the port (HAMMER 2, HAMMER_FLAT 2, RECURSION 2, SILK 0, LUCK 5, EXPLOSION 3, STUN 3, BEHEADER 0); CRYSTALLIZER harvest ability, PHOSPHORUS weapon ability and depth-rock breaker modifier are not available in the port's ability framework. Its recipe stays blocked by missing `blades_desh` and `chlorophyte_pickaxe`.
- `CrucibleSwordItem`: attributes, charge damage progression, sounds/dust, depleted message and tooltip are ported; the 1.7.10 `IAnimatedItem`/`IEquipReceiver` first-person deploy/swing animations and the swing damage-reset special case for the Tankish names are omitted (the original hit immunity/no damage advance for those names is kept); no recipe (original recipe needs `ingot_meteorite_forged`, `demon_core_closed`, etc.).
- `book_of_`: `MagicBookRecipes` ports only the 3 recipes expressible with ported items (`rod_of_discord`, `mysteryshovel`, `ingot_electronium`). The original 3-metadata `ingot_u238m2` recipe (`hbm:ingot_u238m2` meta 1/2/3 cannot be represented), `balefire_and_steel`, `diamond_gavel` and `mese_gavel` recipes are omitted because of missing metadata/output items. Book GUI title/labels are ported with original texture; the original book page/bale fire content is not added. No crafting-table recipe.
- `watch`: plain EPIC stack-1 item (original `ItemCustomLore`, no behavior). `survey_scanner`: ported scan uses the block registry names present in the port; bedrock-oil/bedrock-ore marker packets are omitted because those blocks/particles are not ported. `inf_water`/`inf_water_mk2` are data/behavior-market items as in original `ItemInfiniteFluid` (no tick behavior).
- `euphemium_helmet/plate/legs/boots`: unbreakability expressed via `canBeDepleted=false` (original no-op `setDamage`); effects/slow-fall exact. `euphemium_kit` texture is copied from original `code.png` as in 1.7.10.
- `struct_launcher_core` and `_large`: original `BlockStruct`/`TileEntityMultiblock` logic is simplified to plain opaque blocks with original hard/strength, sound, models, loot and recipes (no multiblock construction entity).
- `ntm_dirt`: original `BlockDirt`/`BlockNTMDirt` drop/Dirt name is represented with vanilla dirt block model/texture and loot table to `minecraft:dirt`; `MysteryShovelItem` interaction restored (three `ingot_u238m2` stacks with original spread/motion).
- `weapon_pipe_lead`: original texture `pipe_lead.png` copied to new id `weapon_pipe_lead.png`; original unlocalized id was already `weapon_pipe_lead` (Java field `pipe_lead`), so no item id conflict.
- `any_rubber_ingot`/`any_resistant_alloy_ingot` tags were added because the port has no ore-dictionary equivalents; recipes that use them are direct shapped recipes matching original ingredient counts.
- `BobmazonOffers`: 2 gun-dependent hidden kits stay skipped (source 52/54) rather than dropped silently; reasons are explicit. `Offer.ratingBar()` still returns `rating * 4 - 1` (vanilla default rating 0 -> -1). `SPECIAL` retained index differs from source index after 52/54, as documented in `sourceIndex`.
- Pre-existing stale tests outside the kits slice (loot2 press count, loot2 language merge check, recipeunblock1 loot2 stamp absences) were corrected rather than weakening assertions, because the full `runGameTestServer` executes every batch; all changes are listed above.

## File inventory

- New Java (24 files, 3,607 lines): `com/hbm/port/item/kits/` (22 files: registration, 20-kit item, custom kit, jetpack types/items/parts/modular/tank, wings, mese, pipe, crucible, euphemium armor, infinite fluid, scanner, book/menu/screen/magic recipes, client hooks, tests) and `com/hbm/port/block/kits/` (`StatueBlock`, `StatueEntity`).
- Modified implementation (3 files): `BobmazonOffers.java` (277 lines), `AnvilRecipes.java` (1004), `CrateLoot.java` (186, doc-only).
- Modified tests (17 files): `BobmazonGameTests`, `Loot2GameTests`, `Recipes2bGameTests`, `ExpGameTests`, `BreedRodGameTests`, `MobGameTests`, `ClientGui2GameTests`, `DetonGameTests`, `OreProc2GameTests`, `PartsAutoGameTests`, `PipesGameTests`, `AnvilGameTests`, `AnvilRecipePortGameTests`, `AssemblyDataGameTests`, `AssemblyFluidGameTests`, `AssemblyGameTests`, `RecipeUnblock1GameTests`.
- New resources: 61 item models, 4 block models, 4 blockstates, 3 loot tables, 30 crafting recipes, 1 assembly recipe, 2 item tags, 58 item textures, 3 block textures, 2 armor textures, 1 GUI texture, 10 lang fragments, `NOTES.md`, `TEST_OUTPUT.txt`.
