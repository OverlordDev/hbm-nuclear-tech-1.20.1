# Armor full-set ability slice — `ArmorFSB` / `ArmorFSBFueled`

Port of the 1.7.10 full-set ability system to Minecraft 1.20.1 / Forge 47.4.29, applied to the
eight armor sets that already exist in the port, plus the steel/titanium/cobalt sets, which the
original configured with no abilities at all.

Nothing is invented: every number below is copied from `ModItemsArmor`/`ModItems` and the
`ArmorFSB`/`ArmorFSBFueled`/`ArmorDiesel` classes of the original tree.

## Files

New (all in `com.hbm.port.material.armor`):

| File | Lines | Role |
|---|---|---|
| `ArmorAbilities.java` | 240 | Immutable per-set descriptor (effects, rad resist, no-helmet, hard landing, reinforced chest, dash, step size, step/jump/fall ids, hazard classes) and the generic `wornSet(Player)` / `hasFullSet(Player)` checker. |
| `ArmorAbilityHandler.java` | 130 | Forge-bus half: `PlayerTickEvent` (effects, step height, fuel drain) and `LivingFallEvent` (hard landing). |
| `FueledArmorItem.java` | 109 | `ArmorFSBFueled` core: `fuel` NBT tag, max/fill rate/consumption/drain, `tryFill`, drain step, `isArmorEnabled`, fuel bar. |
| `ArmorAbilityGameTests.java` | 389 | 8 game tests. |

Modified:

| File | Change |
|---|---|
| `HbmArmorItem.java` | Holds the set's `ArmorAbilities`, exposes `getAbilities()`/`isArmorEnabled()`, implements `HazmatProtection` as `radResist * slot share`. |
| `ArmorSetRegistration.java` | Per-set ability configuration, diesel pieces as `FueledArmorItem`, `abilities(String)` lookup. |
| `ArmorRegistration.java` | Javadoc only: steel/titanium/cobalt carry `ArmorAbilities.NONE`. |

`HbmPort.java`, the lang JSONs, `MaterialGameTests.java`, the recipes and the original sources are
untouched. No new lang keys, no new assets, no new items. `ArmorAbilityHandler` is a
`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Bus.FORGE)` class, so no `register(IEventBus)`
call had to be added anywhere; the mod-bus side is still `ArmorSetRegistration.register(IEventBus)`
as before.

## Set / ability table (exact original values)

| Set | Effects (effect, duration, amplifier) | noHelmet | radResist | hardLanding | stepSize | dashCount | reinforced chest | step/jump/fall | Fuel tank |
|---|---|---|---|---|---|---|---|---|---|
| PaA (`paa_plate/legs/boots`) | Haste 20 / 0 | **true** | 0 | false | 0 | 0 | false | – | – |
| Security | – | false | 0 | false | 0 | 0 | false | – | – |
| Bismuth | Jump Boost 20 / 6, Speed 20 / 6, Regeneration 20 / 1, Night Vision 300 / 0 | false | 0 | false | 0 | **3** | false | – | – |
| Liquidator | – | false | 0 | false | 0 | 0 | false | `hbm:step.metal` / `hbm:step.iron_jump` / `hbm:step.iron_land` | – |
| Diesel suit | Speed 20 / 2, Jump Boost 20 / 2 | false | 0 | false | 0 | 0 | **true** | – | **64 000 / 500 / 50 / 1** |
| Advanced alloy | – | false | 0 | false | 0 | 0 | false | – | – |
| Robes | – | false | 0 | false | 0 | 0 | false | – | – |
| Zirconium (`zirconium_legs`) | – | false | 0 | false | 0 | 0 | false | – | – |
| Steel / Titanium / Cobalt | – | false | 0 | false | 0 | 0 | false | – | – |

Frame data from the original calls:

* PaA: `.setNoHelmet(true).addEffect(digSpeed, 20, 0)`.
* Bismuth: `.addEffect(jump, 20, 6).addEffect(moveSpeed, 20, 6).addEffect(regeneration, 20, 1).addEffect(nightVision, 15*20, 0).setDashCount(3)`.
* Liquidator: `.setStep("hbm:step.metal").setJump("hbm:step.iron_jump").setFall("hbm:step.iron_land")` (no effects, no rad resist).
* Diesel: `.addEffect(moveSpeed, 20, 2).addEffect(jump, 20, 2).setReinforcedChest()` + `ArmorDiesel(..., Fluids.DIESEL, 64_000, 500, 50, 1)`.
* Security, advanced alloy, robes, zirconium, steel, titanium, cobalt: no `ArmorFSB` extra at all.
* None of these eight sets called `setRadResist`, `setHasHardLanding`, `setStepSize` or `setHazardClass`, so those fields are `0 / false / 0 / empty` here as well.

## Behaviour mapping

| 1.7.10 | Port |
|---|---|
| `ArmorFSB.hasFSBArmor` — chest is an `ArmorFSB`, every required piece is the same `ArmorMaterial` and `isArmorEnabled` | `ArmorAbilities.wornSet(Player)`, same rules; `noHelmet` sets check chest/legs/boots only |
| `ArmorFSB.handleTick` — effects re-applied every tick with their 20 (300) tick duration, ambient flag on | `ArmorAbilityHandler.applyAbilities` on `TickEvent.PlayerTickEvent` END, `MobEffectInstance(effect, duration, amplifier, true, true, true)` |
| `ModEventHandlerClient` step-height block — `stepHeight = stepSize + 0.003`, restore when removed | `Player#setMaxUpStep`, same `+0.003` discriminator, restores the 1.20.1 default 0.6 |
| `ArmorFSB.handleFall` — fall > 10 blocks: shove and hurt everything within 3 blocks for `(3 - distance) * 10`, items skipped | `ArmorAbilityHandler.applyHardLanding` on `LivingFallEvent`, same box, same `push`/`hurt` maths |
| `ArmorFSBFueled.getFill` — tag `fuel`, fresh stack is full | `FueledArmorItem.getFuel`; 1.20.1 damageable stacks always carry `{Damage:0}`, so "fresh" is the missing `fuel` key |
| `ArmorFSBFueled.onArmorTick` — `drain` per worn piece every 10 ticks, skipped in creative | `ArmorAbilityHandler.tickFuel` → `drainWornFuel` |
| `ArmorFSBFueled.tryFill` — `min(amount, fillRate, max - fill)` | `FueledArmorItem.tryFill`, same arithmetic |
| `showDurabilityBar` / `getDurabilityForDisplay` | `isBarVisible` / `getBarWidth` (13-pixel bar follows the tank) |
| `setRadResist` — `fullSet * slot share` per piece in `HazmatRegistry` | `HbmArmorItem.getRadiationResistance()` = `radResist * HazmatProtection.share(type)`, so `HazmatProtection.getRadiationResistance(player)` sees it |

## Carried as data only, and why

1. **`dashCount`** (bismuth 3) — the original dash lived in `HbmPlayerProps` stamina plus the
   `EnumKeybind.DASH` input and `EntityEffectHandler`. The port has no player props, so there is
   nothing to feed; the value is kept on the descriptor for that future slice.
2. **`step`/`jump`/`fall` ids** (liquidator) — the port has no `hbm:step.*` `SoundEvent`s, no
   `sounds.json` entries and no `footsteps/*.ogg` assets, and `ArmorFSB.steppy` needed reflection
   into `Entity.nextStepDistance`. Ids are stored verbatim; playback is skipped.
3. **Hazard classes** — `setHazardClass` fed `ArmorRegistry`/`ArmorUtil`, which the port does not
   have; no set in this slice calls it anyway. The enum and `setHazardClass(...)` exist on the
   builder and every set's set is empty.
4. **`reinforcedChest`** (diesel) — the only consumer in the original was
   `DamageResistanceHandler`'s `estradiol` bonus, which is not ported. The flag is recorded.
5. **Client presentation** — VATS, thermal sight, geiger sound and HUD, the helmet overlay, the
   part-hiding set, the `ArmorFSB` tooltip lines and the custom renderers stay out. No new lang
   keys were needed.
6. **Powered armor** — `ArmorFSBPowered` is out of scope: no set in this slice is powered.
7. **Fueled extras** — `acceptsFluid`/`providesFluid`/`tryEmpty`/`getFirstFluidType` and the fluid
   identity of diesel (`Fluids.DIESEL`/`DIESEL_CRACK`) have no counterpart: only `hbm:airblast`
   and `hbm:flue` exist as fluid types. `tryFill` therefore takes a plain amount.
8. **`setDamage` → fuel conversion** — 1.20.1 routes item damage through `ItemStack`, and this
   slice must not change durability, so the diesel suit keeps its 1650/2400/2250/1950 durability
   and the tank drains only on the ten-tick clock.
9. **Liquidator attributes** — the original `ArmorLiquidator` also carried `knockbackResistance
   100` and `movementSpeed -0.1` per piece. Those are per-item attribute modifiers, not
   `ArmorFSB` abilities, and they were already absent before this slice; they remain absent.

## Deviations that follow from the port's own structures

* **Hard landing damage type.** `setDamageBypassesArmor()` became
  `player.damageSources().indirectMagic(player, player)`: `minecraft:indirect_magic` is in the
  vanilla `bypasses_armor` tag and still credits the player, so armour is skipped like the
  original. Protection enchantments are not in `bypasses_enchantments`, so they reduce it where
  1.7.10 did not. No ported set has `hardLanding`, so this path is only reachable by a future set.
* **Hazmat PaA material identity.** In 1.7.10 `hazmat_paa_*` and `paa_*` shared
  `MainRegistry.aMatPaa`, so a mixed set completed `hasFSBArmor`. The port registers the hazmat
  PaA suit with its own `HbmArmorMaterial`, so mixing the two no longer completes a set. This
  predates the slice and is not changed here.
* **Effect/fuel ticking sides.** Effects are applied on both sides like the original common
  `PlayerTickEvent` handler; the fuel drain only runs server-side so the client copy cannot
  diverge from the synced stack.
* **`wornSet` requires an `HbmArmorItem`.** Every ported set uses it (hazmat included), matching
  `instanceof ArmorFSB` in the original.

## Game tests

`ArmorAbilityGameTests` (8 tests, `@GameTestHolder(HbmPort.MOD_ID)`,
`@PrefixGameTestTemplate(false)`, template `empty`):

1. `abilityValuesMatchOriginal` — every field of all eight sets, plus the empty configurations of
   alloy/robes/zirconium and of steel/titanium/cobalt.
2. `fullSetDetectionNeedsEveryPiece` — 4-piece security detected, minus helmet not, mixed steel
   boots not, 3-piece PaA detected, foreign helmet ignored by PaA, minus boots not.
3. `bismuthEffectsApplied` — jump 6/20, speed 6/20, regeneration 1/20, night vision 0/300, exactly
   four effects; a partial set applies none.
4. `paaHasteWithoutHelmet` — haste 0/20 as the only effect, still applied with a foreign helmet.
5. `dieselFuelTankAndGating` — 64 000 starting fuel, 500/50/1 speeds, one-rate `tryFill`, bar width,
   one unit of drain per worn piece, empty chest breaks the set and its effects.
6. `radiationResistanceMatchesOriginal` — all 28 ported pieces contribute 0, a worn bismuth set
   totals 0, and a `radResist = 2` descriptor still yields the 0.2/0.4/0.3/0.1 shares.
7. `hardLandingAndStepSize` — step 1 → `maxUpStep 1.003`, restore to 0.6; a 12-block fall hurts a
   zombie 2 blocks away for 10 and shoves it, ignores a zombie at 5 blocks and an item entity, and
   a 10-block fall does nothing.
8. `emptySetStillDetectedWithoutBonus` — a steel full set is detected and applies no effect.

Generic ability mechanics are driven through the explicit-descriptor overloads
(`applyAbilities(Player, ArmorAbilities)`, `applyHardLanding(Player, ArmorAbilities)`) because
1.20.1 freezes the item registry before tests run, so no test-only items can be constructed.

## Verification

From `port-1.20.1`, after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (tail in `merge/armorability/TEST_OUTPUT.txt`):

```
[02:11:08] [Server thread/INFO] [minecraft/GameTestServer]: ========= 1177 GAME TESTS COMPLETE ======================
[02:11:08] [Server thread/INFO] [minecraft/GameTestServer]: All 1177 required tests passed :)
[02:11:08] [Server thread/INFO] [minecraft/GameTestServer]: ====================================================
...
BUILD SUCCESSFUL in 6m 20s
```

1177 = the 1169 tests that were already green plus the 8 added here.
