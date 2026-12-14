# Powered armor / jetpack slice (1.7.10 -> 1.20.1 / Forge 47.4.29)

Package: `com.hbm.port.material.armor.powered` (all new code is there; two small additions in
`com.hbm.port.material.armor`).

Original source classes: `items/armor/ArmorFSBPowered`, `ArmorBJ`, `ArmorBJJetpack`, `ArmorAJR`,
`ArmorAJRO`, `ArmorRPA`, `ArmorNCRPA`, `ArmorEnvsuit`, `ArmorHEV`, `ArmorDigamma`, `ArmorDNT`,
`ArmorT51`, `ArmorDesh`, `ArmorFSBFueled`, `items/tool/ItemFusionCore` (the `hev_battery`),
`ModItemsArmor`, `ModItems` registrations and `ArmorRecipes`.

## Files

New Java:

- `PoweredArmorSet.java` - immutable per-set record: the four `ArmorFSBPowered` energy fields,
  the `ArmorFSB` abilities, the subclass behaviour and the sprint speed.
- `PoweredArmorItem.java` - port of `ArmorFSBPowered`; `IBatteryItem` over NBT `charge`, full
  start, capped read, clamped discharge, charge as the durability bar, `"Charge: x / y"` tooltip,
  and `damageItem`/`setDamage` converting damage into `damage * consumption` HE.
- `DeshArmorItem.java` - `ArmorDesh`, a `FueledArmorItem` with the original `-0.025` movement
  speed modifier and the per-slot `ArmorModHandler.fixedUUIDs`.
- `HevBatteryItem.java` - `ItemFusionCore` as `hev_battery`: 150,000 HE per use, stack size 4,
  right-click with a full electric set charges every worn battery item to its cap.
- `PoweredArmorHandler.java` - Forge half: per-tick drain, BJ/DNT flight, set extras, DNT damage
  immunity, jetpack toggle state, login/clone/logout bookkeeping.
- `PoweredArmorNetwork.java` - three messages: held jump input, C toggle, and the server-to-client
  mirror of `enableBackpack`.
- `PoweredArmorClient.java` - client-only `RegisterKeyMappingsEvent` + client tick: jump key read
  locally, C toggle, local flight prediction and the same set extras.
- `PoweredArmorRegistration.java` - 46 items, materials, sets, creative tab, channel, chained from
  `ArmorRegistration.register(IEventBus)`.
- `PoweredArmorGameTests.java` - 12 game tests.

Modified (allowed chaining / generic support):

- `ArmorRegistration.java` - one line: `PoweredArmorRegistration.register(modBus);`.
- `FueledArmorItem.java` - an outer/inner texture constructor overload (legs use `starmetal_2`);
  the existing constructor delegates to it, no behaviour change.

New resources (script `port-1.20.1/build_powered_assets.py`):

- 39 original item textures from `assets/hbm/textures/items` (T51 shares the original
  `armor.png`; NCRPA reuses the original `rpa_*` icons), 16x16.
- 46 item model JSONs (`minecraft:item/generated`).
- Six shaped recipes: the four steam suit pieces and the two mirrored `ItemFusionCore` (`hev_battery`,
  four per craft) recipes, whose ingredients all exist.

New language fragments (script `port-1.20.1/build_powered_lang.py`): `merge/poweredarmor/lang_<code>.json`
for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru, uk_ua, zh_cn`, 48 keys each (46 item
names plus `hbm.key` and `hbm.key.toggleBack`), original values from `assets/hbm/lang/*.lang`, en_US
fallback only for keys a locale does not define (all 46 items in `fr_fr`; the T51/NCRPA items in
`it_it` and `pl_pl`). Existing lang JSONs are not edited.

Not edited: `HbmPort.java`, `MaterialGameTests.java`, any original source.

## Electric sets (values exactly from `ModItemsArmor`)

| set | ids | max HE | charge/t | consumption | drain/t per piece | behaviour |
|---|---|---|---|---|---|---|
| T-51b | `t51_*` | 1,000,000 | 10,000 | 1,000 | 5 | hard landing, damage boost 0 |
| Steel Ranger | `ajr_*` | 2,500,000 | 10,000 | 2,000 | 25 | hard landing, jump 0, damage 0 |
| AJR Power Armor | `ajro_*` | 2,500,000 | 10,000 | 2,000 | 25 | same as AJR |
| Remnants | `rpa_*` | 2,500,000 | 10,000 | 2,000 | 25 | damage boost 3 |
| NCR Ranger | `ncrpa_*` | 2,500,000 | 10,000 | 2,000 | 25 | damage 3, sprint +0.1, NV HUD |
| Lunar Cybernetic | `bj_*`, `bj_plate_jetpack` | 10,000,000 | 10,000 | 1,000 | 100 | ion jetpack + glider, speed/jump/saturation, radx |
| M1TTY Environment | `envsuit_*` | 100,000 | 1,000 | 250 | 0 | water breathing, NV, sprint +0.1 |
| HEV Mark IV | `hev_*` | 1,000,000 | 10,000 | 2,500 | 0 | speed/jump |
| Fau | `fau_*` | 10,000,000 | 10,000 | 2,500 | 0 | jump 1, hard landing |
| DNT Nano | `dns_*` | 1,000,000,000 | 1,000,000 | 100,000 | 115 | jetpack + glider, immunity, sprint +0.25, damage 9/dig 7/jump 2 |
| Steam suit (`ArmorDesh`) | `steamsuit_*` | 64,000 mB steam | 500 fill | 50 | 1 | steam-fueled, speed -0.025 |

Materials: durability factor 150, defense `{3, 8, 6, 3}`, toughness/knockback 0, enchantment 0
(environment suit 10), repair `plate_armor_titanium` / `plate_armor_ajr` / `plate_armor_lunar` /
`plate_armor_hev` / `plate_armor_fau` / `plate_armor_dnt` / `ingot_desh`, equip sound iron. All
armor layers are the original `starmetal_1` (outer) and `starmetal_2` (leggings).

## Flight and controls

Original 1.7.10 (`HbmPlayerProps`): `isJetpackActive() = enableBackpack && jump key held`;
`TOGGLE_JETPACK` is C. 1.20.1 sends neither the jump key nor a custom key state to the server, so
the port adds the smallest key layer that keeps those semantics:

- client reads `options.keyJump` every tick and sends a boolean when it changes (`JetpackInputMessage`);
- C is registered as `hbm.key.toggleBack` in the original `hbm.key` category and sends
  `JetpackToggleMessage`;
- the server stores `enableBackpack` (default true) in the player's persistent data and sends the
  state back (`JetpackStateMessage`); the client mirrors it for prediction;
- the server applies motion and drain. The client runs the same flight/extras locally for
  prediction, but its input is only a request: the server's `enableBackpack` and set charge decide
  whether thrust is applied.

Exact physics:

- `ArmorBJJetpack` (`bj_plate_jetpack` only): thrust `motionY < 0.4 -> +0.1`, `fallDistance = 0`;
  otherwise while sneaking and `motionY < -0.08`, `mo = motionY * -0.4`, add `mo` to `motionY`
  and `mo * look` to all three axes (the original glider).
- `ArmorDNT` (`dns_plate` only): thrust `motionY < 0.6 -> +0.2`, `fallDistance = 0`; otherwise
  when airborne, not sneaking and `enableBackpack`: reset fall distance, `<-1 -> +0.4`,
  `<-0.1 -> +0.2`, `<0 -> 0`, multiply X/Z by 1.05 and add `0.25 * look` in the facing direction
  when `moveForward != 0`; sneak in air subtracts 0.1.
- Every worn powered piece drains its own `drain` once per tick (the original `onArmorTick` ran
  per piece), in creative mode not at all. A piece at 0 charge is disabled, which breaks
  `hasFSBArmor` and therefore thrust/glide; this is the "flight stops at 0" rule.
- No `ArmorFSBPowered` subclass had a separate hover key or jump-height override in this code
  version; the DNT glider's zeroing of slow falls is the hover behaviour. Jump potion effects are
  part of the set abilities (`ArmorAbilities`).

## Damage protection

- Vanilla armor points for every piece at the original `{3, 8, 6, 3}`; durability is still the
  original material value, but durability damage is paid as `damage * consumption` HE.
- `ArmorDNT`: `LivingAttackEvent` cancels every source except `#is_explosion`; `LivingHurtEvent`
  multiplies explosion damage by 0.001 and zeroes the rest, exactly like `handleAttack` /
  `handleHurt`. The break sound is played server-side.
- `ArmorEnvsuit` water breathing/night vision and `ArmorNCRPA` night vision HUD run every tick /
  every 20 ticks as in the original.

## Recipes

The steam suit's four recipes and the `hev_battery`'s two mirrored recipes are ported:
`ingot_desh`, `plate_copper`, the four steel armor pieces, `gas_mask_filter`, `tank_steel`,
`wire_fine_gold`, `plate_polymer`, `powder_cobalt` and vanilla redstone all exist in this port.
Their json lives in `data/hbm/recipes/steamsuit_*.json` and `data/hbm/recipes/hev_battery*.json`;
the game tests check pattern, result, count and ingredient counts.

Every electric powered armor recipe stays creative-only because at least one original ingredient
is outside this port:

- T51, AJR: `gas_mask_m65` is not registered;
- AJRO: red/black keys are not registered;
- BJ, DNS: `starmetal_helmet/plate/legs/boots`, `block_starmetal` are not registered (DNS also
  needs `singularity`; only `ingot_chainsteel` exists);
- HEV, ENV: the 1.7.10 `ANY_PLASTIC.ingot()` ore entry has no tag in this port;
- FAU: `billet_polonium` and `ancient_scrap` are not registered;
- BJ jetpack: needs the BJ chest recipe plus `fluid_tank_full`/Xenon and `mp_thruster_10_xenon`.

## Tests

`PoweredArmorGameTests` (12, all `@GameTest(template = "empty")`):

1. 46 items registered with the right ids, slots, stack size and set binding.
2. exact capacity / charge rate / zero discharge rate / full start / bar.
3. NBT save-load round trip, cap, zero clamp, charge add, bar width.
4. `hev_battery`: 150,000 HE, stack 4, no consumption without a full set, charges all pieces,
   caps at max, and the two original four-battery recipes.
5. drain: 25 HE/piece/tick for AJR, linear to zero, creative does not drain.
6. BJ thrust 0.1 steps to 0.4, fall distance reset, plain BJ chest cannot fly.
7. BJ set drained to 0 no longer thrusts and no longer resets fall distance.
8. BJ glider `-0.4` boost plus look vector, ignores falls slower than `-0.08`.
9. DNT glider caps, forward boost, 0.2 jet, 0.6 cap, sneak descend 0.1.
10. DNT immunity only for DNT, explosions multiplied by 0.001, other sets unaffected.
11. every set's material, defense, durability, armor layer, repair item, rad resistance,
    hard landing and reinforced chest.
12. steam suit tank 64,000/500/50/1, `-0.025` speed modifier and the four recipes.

Verification: `.\gradlew.bat build runGameTestServer --console=plain` with `run/world` deleted.
Result: base suite 1216 tests + 12 new = **1228**, "All 1228 required tests passed", BUILD
SUCCESSFUL. Tail in `TEST_OUTPUT.txt`.

## Deviations / omissions

- The armor battery mod (`ItemModBattery`) does not exist in this port, so `getMaxCharge` is the
  plain `maxPower`; the original multiplied it by the installed battery mod.
- The custom HEV HUD (radiation bar, delta per second, summed suit charge, health/armor bar
  replacement) is client rendering and is not ported; the item charge bar and `"Charge: x / y"`
  tooltip are.
- The 1.7.10 flight sounds (`hbm:weapon.immolatorShoot`), the suit battery sound and the jetpack
  particle packets are presentation only and have no assets in this slice.
- `ArmorUtil.resetFlightTime` reset the 1.7.10 anti-fly `floatingTickCount`; 1.20.1 has no such
  counter.
- VATS, thermal sight, geiger HUD, helmet overlays, part hiding, `stepSize` and the step/jump/fall
  sounds remain data on `ArmorAbilities` (existing port policy) and are not acted on.
- `ArmorRPA` / `ArmorNCRPA` melee/ranged weapon components (`IPAWeaponsProvider`) are a weapon
  slice and are not ported.
- `ArmorBJ`'s lunar helmet quirk (when a worn BJ set loses charge, the helmet is unequipped and the
  player takes 1000 `ModDamageSource.lunar` damage) is not ported: the port has no lunar damage
  type. It has no effect on energy, flight or defense.
- The modular kerosene/balefire jetpacks (`JetpackRegular`, `JetpackBreak`, `JetpackBooster`,
  `JetpackVectorized`, `JetpackModular`, `JetpackPart`) are `ItemArmorMod`s with fluid tanks; the
  port has no `ArmorModHandler` or armor-mod item system, so they are outside this slice. The
  powered armor's own `ArmorBJJetpack` is fully ported.
- `ArmorDesh` has no jetpack in the original; it is the steam suit. Its steam identity is carried
  as data only, like the already-ported diesel suit (`FueledArmorItem` is fluid-agnostic).
