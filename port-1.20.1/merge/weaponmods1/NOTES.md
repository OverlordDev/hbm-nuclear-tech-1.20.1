# Weaponmods1 - Sedna weapon modification system and all 65 `weapon_mod_*` items

Worktree `wt-weaponmods1`, base commit `0e2b1dc3d`, project `port-1.20.1` (Forge 1.20.1).
Originals read first: `items/weapon/sedna/mods/*` (all 28 classes + `XWeaponModManager`),
`items/weapon/sedna/{GunConfig,Receiver,ItemGunBaseNT}.java`, `items/ModItems.java` (the four
metadata parents at lines 1413-1416 / 5728-5731), `items/weapon/sedna/factory/GunFactory.java`
(the `EnumModTest/Generic/Special/Caliber` enums), `blocks/machine/BlockWeaponTable.java`,
`inventory/container/ContainerWeaponTable.java`, `inventory/gui/GUIWeaponTable.java`,
`crafting/WeaponRecipes.java` (SEDNA Mods section, lines 121-165), `inventory/recipes/PedestalRecipes.java`,
`itempool/ItemPoolsRedRoom.java`, and the ten original `assets/hbm/lang/*.lang` files.
Audit context: `merge/audit_gaps2/REPORT.md` row 11 and `merge/weapons1/NOTES.md`.
**`HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals and unrelated tests were not edited.**

## Merge steps

1. Copy the new package `src/main/java/com/hbm/port/weapon/mods/` (41 files, see below) and the
   eight modified framework files listed under "Framework wiring".
2. `WeaponModRegistration` exposes guarded `register(IEventBus)` and its own
   `@Mod.EventBusSubscriber(modid="hbm", bus=MOD)` `onConstruct(FMLConstructModEvent)` listener,
   so it self-registers in this worktree with no `HbmPort.java` edit. Merge call (idempotent
   thanks to the guard): `WeaponModRegistration.register(modBus)`.
3. Merge the ten language fragments `merge/weaponmods1/lang_<code>.json` (65 new keys each:
   `item.hbm.weapon_mod_...`) into `src/main/resources/assets/hbm/lang/<code>.json`.
   Existing locale JSONs were not edited by this slice. Values come from the original
   `assets/hbm/lang/<CODE>.lang` files (original `en_US` fallback where a locale lacks the key:
   fr/it/pl have no `weapon_mod_*` entries in 1.7.10, so their fragments carry the English text).
4. Copy the 65 item models (`models/item/weapon_mod_*.json`, `item/generated`, one layer with the
   dotted original texture), the 65 byte-identical item textures (`textures/item/weapon_mod_*.*.png`,
   the previously present `weapon_mod_special.doubloons.png` is unchanged), the 38 crafting recipe
   JSONs (`data/hbm/recipes/weapon_mod_*.json`) and the three new Forge tags
   (`plates/cast_resistantalloy`, `plates/cast_bismoidbronze`, `ingots/resistantalloy`).
   No existing asset/recipe/tag file was overwritten.

## Items (65 registered, flattened ids)

Original `ModItems` held four metadata items (`ItemEnumMulti`, stack 1, subtypes = the enum
ordinals in `GunFactory`). The port keeps the existing one-item-per-variant convention:
`weapon_mod_{test,generic,special,caliber}_<lowercase enum name>`, plain `Item` stack 1, keeping the
original per-variant sprite (`weapon_mod_<family>.<suffix>.png`), lang name and ordinal data
(`EnumMod*.meta()`). Creative tab: the original `weapon_mod_test` had **no** tab; generic, special
and caliber were in the original weapon tab, mapped here to `CreativeModeTabs.COMBAT` (55 items).

| Family | Count | Ids | Stack | Creative |
|---|---:|---|---|---|
| test | 10 | `weapon_mod_test_firerate/damage/multi/override_2_5/5/7_5/10/12_5/15/20` | 1 | none (original) |
| generic | 18 | `weapon_mod_generic_{iron,steel,dura,desh,wsteel,ferro,tcalloy,bigmt,bronze}_{damage,dura}` | 1 | combat |
| special | 29 | `weapon_mod_special_{silencer,scope,saw,greasegun,slowdown,speedup,choke,speedloader,furniture_green,furniture_black,bayonet,stack_mag,skin_saturnite,las_shotgun,las_capacitor,las_auto,nickel,doubloons,drill_hss,drill_weaponsteel,drill_tcalloy,drill_saturnite,engine_diesel,engine_aviation,engine_electric,engine_turbo,magnet,sifter,canisters}` | 1 | combat |
| caliber | 8 | `weapon_mod_caliber_{p9,p45,p22,m357,m44,r556,r762,bmg50}` | 1 | combat |

The four parent ids (`weapon_mod_test` etc.) stay unregistered, and the lang-only display
variants (`gun_am180_silenced`, `gun_g3_a3`, `gun_g3_infiltrator`, `gun_greasegun_m3`,
`gun_heavy_revolver_scoped`, `gun_maresleg_short`, `gun_star_f_silenced`, `gun_uzi_richter`,
`weapon_mod_test_caliber` texture) were never items and were not invented.

## System wiring (framework)

- `GunConfig` / `Receiver`: every getter now passes through `WeaponModManager.eval` with the
  original key strings (`F_DURABILITY`, `I_DRAWDURATION`, `F_BASEDAMAGE`, `O_MAGAZINE`,
  `S_FIRESOUND`, `CON_ONFIRE`, `CON_ONRECOIL`, ...), exactly like the 1.7.10 DNA getters.
  Unmodded stacks (no `KEY_MOD_LIST_<cfg>` int array) return the base value unchanged, with no
  manager initialisation, so all pre-existing gun-config tests keep their exact numbers.
  `Receiver.getRecoil*` now reads the modded `WeaponModManager.Recoil` record (the port's
  reduction of the original recoil lambda to gaussian parameters).
- `ItemGunBase.appendHoverText` lists installed upgrades in yellow after the condition line,
  like the original tooltip (`ItemGunBaseNT.addInformation`).
- `MagazineStandard` / `MagazineBelt` / `MagazineLiquidEngine`: `index`/`capacity`/
  `acceptedBullets`/`acceptedTypes` are mutable/public like the originals, so the caliber,
  stack-mag, capacitor and canister dummies can copy state exactly as the originals do.
- `ItemGunDrill`: implements `IBatteryItem` (electric-engine charge, 50,000 HE/t charge rate,
  0 discharge) and reads the modded reach/DT/piercing/AoE/harvest values through the original
  `XFactoryDrill` accessor keys; the electric engine consumes 1000 HE per use; block drops use
  the drill stack so Magnet/Sifter fortune applies. `tryFill` keeps the original semantics
  (fills any liquid engine by 50 mB regardless of the passed fluid, returns 0 with no liquid
  engine) - `acceptsFluid` is the gate, as in the original callers.
- New `MagazineElectricEngine` (`sedna2`): 1,000,000 HE, amount under `magcount<index>`, null type.
- Weapon table (`block/machines4/TableMenu`, weapon half only): placing a gun loads its
  `KEY_MOD_LIST_0` upgrades into the 7 mod slots; mod slots accept only applicable, slot-free
  mods and preview-install live (`refreshWeaponMods`); the config button commits the current
  config, consumes its mods and loads the next; taking the gun out installs and consumes the
  applicable mods into the gun NBT; closing strips the **current** config's mods and drops gun
  and remaining mods - the current-config-only strip is the original `onContainerClosed` quirk.
- Effects that are purely client 3D/animation/audio/renderer in the original (bus animations,
  orchestra casing/stab sounds, scope overlay drawing, attachment meshes, display-name mutators,
  recoil camera kicks) have no hook in the port gun framework. The items, ids, slots,
  applicability and every representable stat are exact; the unrepresentable parts are listed
  under "Reductions" below and are **not** fabricated.

## Mod / effect table (82 manager instances, original ids preserved)

Priorities: SET = 1,000,000, MULTIPLICATIVE = 1,000, ADDITIVE = 500, MULT_FINAL = -1, else 0.
Install order is priority-descending; eval follows the stored order.

| Item id (family) | Mod id(s) | Slots | Priority | Applicable guns | Effect (exact original values) |
|---|---|---|---|---|---|
| test_firerate | 0 | FIRERATE | MULT_FINAL | any (addDefault) | fire delay = max(delay/2, 1) |
| test_damage | 1 | DAMAGE | MULT_FINAL | any | base damage x1.5 |
| test_multi | 2 | MULTI | MULT_FINAL | any | rounds/cycle x3 |
| test_override_* | 3-9 | OVERRIDE | SET | any | base damage set to 2.5/5/7.5/10/12.5/15/20 |
| generic_*_damage | 100-116 odd | GENERIC_DAMAGE | MULTIPLICATIVE | material lists (iron: pepperbox only; steel/dura/desh/wsteel/ferro/tcalloy/bigmt/bronze per `XWeaponModManager.init`) | base damage x1.15 |
| generic_*_dura | 101-117 even | GENERIC_DURABILITY | MULTIPLICATIVE | same lists | durability x2 |
| special_speedloader | 200 | SPEEDLOADER | 0 | gun_liberator | magazine becomes shared full-reload 4-round MAG, accepted shells copied |
| special_silencer | 201 | SILENCER | 0 | am180, uzi, uzi_akimbo, star_f, star_f_akimbo, g3, amat | fire sound `hbm:weapon.fire.silenced` (amat: `hbm:weapon.silencerShoot`) |
| special_scope | 202 | SCOPE | 0 | heavy_revolver, carbine, g3, mas36, charge_thrower | scope texture scope_44 (heavy revolver) / scope_tool (utility) / scope_bolt, hides crosshair |
| special_saw | 203/204/205 | BARREL/SHIELD/SHIELD | 0 | maresleg+double_barrel / panzerschreck / g3+g3_zebra | 203: innate spread floor 0.025, ammo spread x1.5, damage x1.35 (+draw 5 on maresleg); 204: draw 5 + backblast fire hook; 205: draw 5 |
| special_greasegun | 206 | FURNITURE | ADDITIVE | gun_greasegun | durability x3, damage +2, delay /2, innate spread 0 |
| special_slowdown | 207 | SPEED | 0 | minigun, minigun_dual | delay x2, innate spread 0 |
| special_speedup | 208/209 | SPEED | 0 | minigun family (208) / autoshotgun, autoshotgun_shredder, mk108 (209) | 208: rounds x3, innate spread x1.5; 209: delay and dry delay /2 |
| special_choke | 210 | BARREL | 0 | pepperbox, maresleg, double_barrel, liberator, spas12, autoshotgun_sexy/heretic | ammo spread x0.5 |
| special_furniture_* | 211/212 | FURNITURE | 0 | gun_g3 | recoil gaussian deviations 0.125/0.125 |
| special_bayonet | 213/219 | BAYONET | 0 | mas36 (213) / carbine (219) | inspect duration 30, inspect-cancel off, secondary press = smack inspect state |
| special_stack_mag | 214 | MAG | 0 | greasegun, uzi, uzi_akimbo, aberrator, aberrator_eott | magazine capacity x3/2 (shared dummy magazines) |
| special_skin_saturnite | 215 | FURNITURE | ADDITIVE | uzi, uzi_akimbo | durability x5, damage +3 |
| special_las_shotgun | 216 | BARREL | MULTIPLICATIVE | gun_lasrifle | damage x0.35, split x3, innate spread +3, hipfire spread 0, crosshair L_CIRCLE |
| special_las_capacitor | 217 | UNDERBARREL | MULTIPLICATIVE | gun_lasrifle | damage x1.05, capacity x3/2 |
| special_las_auto | 218 | RECEIVER | SET | gun_lasrifle | damage x0.66, delay 5, refire-on-hold, scope texture null |
| special_nickel / doubloons | 220/221 | COIN1/COIN2 | SET | gun_n_i_4_n_i | eval no-op (original); coin-cap/throw logic reduced, see below |
| special_drill_* | 222-225 | DRILL | SET | gun_drill | bits: damage x1.25/1.5/2/3, DT -,/3/5/7.5/10 set, pierce -/0.15/0.2/0.25 set, reach x1/-/2/2, AoE -/-/2/3, harvest 3/3/4/5 |
| special_engine_* | 226-229 | ENGINE | SET | gun_drill | engines: diesel (DIESEL/DIESEL_CRACK/LIGHTOIL, delay 15), aviation (KEROSENE/LPG, 10), electric (1,000,000 HE, 15), turbo (KEROSENE_REFORM/REFORMATE, 5) |
| special_magnet / sifter | 230/231 | MAGNET/SIFTER | ADDITIVE | gun_drill | +2/+1 Fortune on the gun stack (install/uninstall hooks) |
| special_canisters | 232 | CANISTERS | MULT_FINAL | gun_drill | liquid/electric engine capacity x3 |
| caliber_* | 300-371 sparse | CALIBER | SET | per-kit gun lists in `XWeaponModManager` | magazine replaced by dummy (new accepted configs + count), base damage set; loaded rounds annihilated |

Caliber kits (count, set damage): P9 henry 28/10, star_f 12/15, star_f_akimbo 12/15;
P45 henry 28/10, greasegun 24/3, uzi 24/3, uzi_akimbo 24/3, lag 15/25;
P22 henry 28/10, uzi 40/3, uzi_akimbo 40/3; M357 henry 20/10, lag 15/25; M44 lag 13/25;
R556 henry 10/10, carbine 20/15, minigun family belt/6; R762 henry 8/10, g3 24/5;
BMG50 henry 5/10, minigun family belt/6. Accepted configs are the port's canonical
`BulletConfig` instances (P9/P45/P22/M357/M44/R556/R762/BMG50 families).

Manager behaviour mirrors the original method for method: `KEY_MOD_LIST_<cfg>` int-array NBT,
install sorts by priority, uninstall-first inside install (no double fortune), slot mutex in
`isApplicable(..., true)`, magazine save/restore on receiver 0 (same type keeps the clamped
count, different type clears), `changedMagState` callbacks on caliber/stack-mag/canister/engine
install and uninstall, `getUpgradeItems` returning null slots for unknown ids.

## Recipes (38 restored, 27 deliberately absent)

Restored from `WeaponRecipes` SEDNA Mods (shapes exact; ore-dict frames mapped to the port's
existing items/Forge tags):

- All 18 generic shapeless recipes (ingot/mechanism + 3x cast plate + ducttape for damage,
  plate + cast plate + ducttape for durability). TCALLOY rows use the new
  `forge:plates/cast_resistantalloy` tag (TC alloy + CD alloy cast plates, the original
  `ANY_RESISTANTALLOY.plateCast()`); BRONZE rows use `forge:plates/cast_bismoidbronze`
  (bismuth + arsenic bronze cast plates).
- 20 special shaped recipes: scope, saw, speedloader, slowdown, speedup, stack_mag, bayonet,
  las_shotgun, las_capacitor, drill_hss, drill_weaponsteel, drill_tcalloy, drill_saturnite,
  engine_diesel, engine_aviation, engine_electric, engine_turbo, magnet, sifter, canisters.
  Frames: ANY_PLASTIC ingot = `forge:ingots/plastic` (polymer+bakelite), ANY_HARDPLASTIC =
  `forge:ingots/hardplastic` (PC+PVC), KEY_ANYPANE = `forge:glass_panes`, KEY_STICK =
  `minecraft:stick`, STEEL.pipe()/RUBBER.pipe() = `pipes_steel`/`pipes_rubber` items,
  NB.block() = `block_niobium`, `steel_grate` block item.

Deliberately absent (documented, never invented):

- 9 special: silencer (`STEEL.lightBarrel()`), choke (`DURA.lightBarrel()`) need the unported
  `part_barrel_light/heavy` autogen chain; furniture_green/black (stock/grip), greasegun and
  skin_saturnite (barrel/receiver/grip), las_auto (bismoid-bronze heavy receiver) likewise need
  `part_barrel_*`/`part_receiver_*`/`part_stock`/`part_grip` items, which the port has never
  registered; nickel and doubloons have no crafting recipe in the original at all (RED-room /
  keyhole loot and the collectible plushie only). Las_auto's absence also matches the port's
  existing blocked-gun-recipe notes.
- All 8 caliber kits and all 10 test upgrades have no recipe in `WeaponRecipes` (loot/debug only).

## Count updates

This slice changes no machine recipe tables. Verified in the isolated worktree (base `0e2b1dc3d`):

| Table | Base (this worktree) | Combined main (with fxentities1) | Slice effect |
|---|---|---|---|
| Assembly `all` / plate-pool `available` / plate_copper index | 559 / 556 / 478 | **561 / 558 / 480** | none (fxentities1 adds ass_stealthmissile + ass_shuttlemissile after this base) |
| Anvil construction / smithing | 161 / 22 | 161 / 22 | none |
| Press (FLAT 11 / PLATE 13 / WIRE 11 / CIRCUIT 1 / C9 2 / C50 2) | 40 | 40 | none |
| Crystallizer | 329 | 329 | none |
| Shredder | 165 | 165 | none |
| Arc welder | 30 | **32** | none (accepts both in tests, documented) |
| Crafting JSONs | - | - | **+38** new `weapon_mod_*` recipes (no existing test asserts a total crafting count) |

`WeaponMods1GameTests.recipesIngredientsAndCounts` keys the assembly expectation on the presence
of the two fxentities1 recipes (561/558/480 when merged, 559/556/478 on this base) and accepts
arc-welder 30 or 32, so the same test passes before and after that merge.

## Tests (`@GameTest(batch = "weaponmods1")`, 12 tests)

`WeaponMods1GameTests` (912 lines): registration/ids/enum data/creative (65 ids, 55 creative,
82 manager instances); byte-identical textures vs the originals + models + 10 lang fragments
(65 keys each); test/generic mods (apply/remove, priority order override->test-damage, mutex);
special sound/scope/stat mods; lasrifle/minigun/bayonet (incl. smack press state); sawed-off
family + panzerschreck backblast (100 fire ticks + damage); stack-mag/speedloader magazine
state; caliber conversions + mag annihilation (incl. belt); drill bits/engines/fortune
(incl. electric 1000 HE/use and IBatteryItem round-trips); weapon-table menu flow (preview
install, mutex, take-out consumption, per-config switching, close-strip quirk); recipes +
counts; persistence (NBT save/load, copy), tooltip upgrade lines and boundary/absent ids.

Final verification (after deleting `run\world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Full output: `merge/weaponmods1/TEST_OUTPUT.txt`. Result in this worktree: **all 12
weaponmods1 tests pass**; the run reports **4 required tests failed**, all pre-existing at base
`0e2b1dc3d` in files this slice does not touch (verified against the base sources):

- `texturespinnedtooriginalbytes` - the pinned SHA-256 for `gui_assembly_machine.png` in
  `ClientGui3GameTests` differs from the base file by one hex digit
  (expected `...29556dad...`, actual `...29555dad...`); the PNG is unchanged by this slice.
- `clientrenderersandsoundpins` - `Mob2GameTests` expects `FMLConstructModEvent`
  self-registration in `Mob2Registration`, which the merged base class does not contain.
- `assemblyturretrecipesandnewcounts` - `Turrets2GameTests` asserts plate-pool available
  `== 555` (message says 556) while the base tree loads 556.
- `cookingrecipescratelootandassembly` - `KitsGameTests` asserts assembly `558/555` while the
  base tree loads `559/556` (with fxentities1 merged these become 561/558 on main).

These stale assertions are exactly the post-base count changes noted in the task brief
(combined main: Assembly 561/558/copper 480, arc welder 32); fixing them belongs to the merge,
not to this slice, and no test was weakened here. No other test failed, and no recipe-load
errors were logged for the 38 new JSONs.

## Reductions / honest gaps

- Animation buses (`FUN_ANIMNATIONS`), orchestra (`CON_ORCHESTRA`: casing eject, bayonet stab
  damage at inspect timer 15, minigun spin sounds), smoke handlers, HUD components: not present
  in the port gun framework. Bayonet inspect duration/cancel and the smack inspect state are
  wired; the stab hit itself is not.
- Scope/crosshair **data** is exact (textures, hide-crosshair, L_CIRCLE), but the client scope
  overlay rendering and the 3D attachment meshes (silencer/scope/bayonet/stock visibility in
  `ItemRender*`) are not ported; guns render with their existing static specs.
- Display-name mutators (`_m3`, `_richter`, `_scoped`, `_short`, `_silenced`, `_infiltrator`,
  `_a3`) have no hook in the port `ItemGunBase`; installed mods still show in the tooltip.
- Panzerschreck backblast: 100 vanilla fire ticks + 4 fire damage through
  `DamageResistanceHandler.attackFromNT` approximates the original `HbmLivingProps.fire += 100`
  plus fire-class attack (that living property is not ported as a synced property).
- N-I-4-N-I coins: the port gun is the generic `ItemGunStandard` (no `coincount` tick, no
  secondary coin throw, no `EntityCoin`), so Two Nickels / Two Gold Doubloons are registered
  with exact ids/slots/applicability and a no-op eval, matching the original eval; the
  +2 coin cap and coin rendering are not fabricated.
- Drill harvest level is exposed as `ItemGunDrill.getHarvestLevel(stack)` (modded) but the port
  gun is not a harvest tool item; block breaking keeps the previous port rule (everything except
  air/unbreakable) and drops go through `Block.getDrops` with the drill stack (fortune applies).
- `ItemGunStandard.spawnProjectile` reads receiver offsets through an empty stack (pre-existing
  port behaviour); no original mod modifies offsets, so this changes nothing observable.
- Recipes needing the autogen gun-part chain (`part_barrel_*`, `part_receiver_*`, `part_stock`,
  `part_grip`) stay absent with the reasons above; the parts themselves are a separate missing
  family, not invented here.

## Files

New (`com.hbm.port.weapon.mods`, 2594 lines total incl. tests): `EnumModTest` 22,
`EnumModGeneric` 26, `EnumModSpecial` 26, `EnumModCaliber` 18, `IWeaponMod` 16,
`WeaponModBase` 28, `WeaponModManager` 538, `WeaponModManagerFortune` 44,
`WeaponModRegistration` 97, `WeaponModCaliber` 55, `WeaponModCanisters` 39,
`WeaponModCarbineBayonet` 41, `WeaponModChoke` 18, `WeaponModDrill` 47,
`WeaponModDrillFortune` 37, `WeaponModEngine` 45, `WeaponModGenericDamage` 21,
`WeaponModGenericDurability` 21, `WeaponModGreasegun` 27, `WeaponModLasAuto` 23,
`WeaponModLasCapacitor` 27, `WeaponModLasShotgun` 25, `WeaponModLiberatorSpeedloader` 29,
`WeaponModMASBayonet` 24, `WeaponModMinigunSpeedup` 19, `WeaponModNickel` 23,
`WeaponModOverride` 22, `WeaponModPanzerschreckSawedOff` 36, `WeaponModPolymerFurniture` 25,
`WeaponModSawedOff` 28, `WeaponModScope` 34, `WeaponModShredderSpeedup` 19,
`WeaponModSilencer` 21, `WeaponModSlowdown` 19, `WeaponModStackMag` 37,
`WeaponModTestDamage` 21, `WeaponModTestFirerate` 21, `WeaponModTestMulti` 21,
`WeaponModUziSaturnite` 17, `WeapnModG3SawedOff` 21, `WeaponMods1GameTests` 912.
New elsewhere: `weapon/sedna2/MagazineElectricEngine.java` 54.
Modified (framework wiring, net +334/-105 across 8 files): `weapon/GunConfig.java` (eval getters +
key constants), `weapon/Receiver.java` (eval getters + Recoil record reads),
`weapon/ItemGunBase.java` (+6 tooltip upgrade lines), `weapon/MagazineStandard.java` /
`MagazineBelt.java` / `sedna2/MagazineLiquidEngine.java` (mutable dummy fields),
`weapon/sedna2/ItemGunDrill.java` (IBatteryItem, modded accessors, electric consumption,
fortune-aware drops), `block/machines4/TableMenu.java` (weapon-table mod flow).
Assets: 65 models, 65 textures (byte-identical), 38 recipes, 3 tags, 10 lang fragments.
No commits were made.
