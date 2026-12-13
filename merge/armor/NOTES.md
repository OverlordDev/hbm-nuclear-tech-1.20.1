# Armor content slice — plain 1.7.10 armor sets

## Result

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`
(`run/world` deleted first):

```
========= 839 GAME TESTS COMPLETE ======================
All 839 required tests passed :)
BUILD SUCCESSFUL in 1m 25s
```

Baseline before this slice was 831 tests; the new `ArmorSetGameTests` adds 8.

## Wiring

`HbmPort.java` was not edited. The existing `ArmorRegistration.register(IEventBus)` now
calls `ArmorSetRegistration.register(IEventBus)` after its own `ITEMS.register(modBus)`;
`ArmorSetRegistration` is the registration class for every item in this slice. Its
`register` method is guarded, and it owns its own `DeferredRegister<Item>`, creative-tab
listener and `ITEM_MAP`, so the existing 12 steel/titanium/cobalt entries and their
`ArmorGameTests` are untouched.

## Added sets

All values are the original 1.7.10 `ArmorMaterial` values. Per-type durability is the
original factor times the vanilla 1.7.10 `maxDamageArray` {helmet 11, chestplate 16,
leggings 15, boots 13}. Toughness and knockback resistance are 0 for every set, because
1.7.10 armor had neither. Enchantability is the original enum value. The equip sound is
`ARMOR_EQUIP_IRON` for every material (1.7.10 had no equip sound; this follows the
steel/titanium/cobalt slice).

Order in each "max damage" and "armor points" column: helmet / chestplate / leggings / boots.

| Set | 1.7.10 material | Durability factor | Max damage H/C/L/B | Armor points H/C/L/B | Enchant | Repair item | Armor layers H/C/L/B | Recipes |
|---|---|---|---|---|---|---|---|---|
| PaA (`paa_plate`, `paa_legs`, `paa_boots`) | `MainRegistry.aMatPaa` | 75 | — / 1200 / 1125 / 975 | — / 8 / 6 / 3 | 25 | `plate_paa` | `paa_1`, `paa_1`, `paa_2`, `paa_1` | exact, 3 shaped recipes |
| Security (`security_helmet`, `_plate`, `_legs`, `_boots`) | `MainRegistry.aMatSecurity` | 100 | 1100 / 1600 / 1500 / 1300 | 3 / 8 / 6 / 3 | 15 | `plate_kevlar` | `security_1`, `_1`, `_2`, `_1` | creative-only |
| Bismuth (`bismuth_helmet`, `_plate`, `_legs`, `_boots`) | `MainRegistry.aMatBismuth` | 100 | 1100 / 1600 / 1500 / 1300 | 3 / 8 / 6 / 3 | 100 | `plate_bismuth` | `starmetal_1`, `starmetal_2`, `starmetal_1`, `starmetal_1` | exact boots; other three creative-only |
| Liquidator (`liquidator_helmet`, `_plate`, `_legs`, `_boots`) | `ModItemsArmor.aMatLiquidator` | 750 | 8250 / 12000 / 11250 / 9750 | 3 / 8 / 6 / 3 | 10 | `plate_lead` | `liquidator_helmet`, `liquidator_1`, `liquidator_2`, `liquidator_1` | creative-only |
| Diesel suit (`dieselsuit_helmet`, `_plate`, `_legs`, `_boots`) | `ModItemsArmor.aMatDiesel` | 150 | 1650 / 2400 / 2250 / 1950 | 3 / 8 / 6 / 3 | 0 | `plate_copper` | `starmetal_1`, `_1`, `_2`, `_1` | exact, 4 shaped recipes |
| Advanced Alloy (`alloy_helmet`, `_plate`, `_legs`, `_boots`) | `MainRegistry.aMatAlloy` | 40 | 440 / 640 / 600 / 520 | 3 / 8 / 6 / 3 | 12 | none (original) | `alloy_1`, `_1`, `_2`, `_1` | no original recipe |
| Robes (`robes_helmet`, `_plate`, `_legs`, `_boots`) | vanilla `ArmorMaterial.CHAIN` | 15 | 165 / 240 / 225 / 195 | 2 / 5 / 4 / 1 | 12 | none (original) | `robes_1`, `_1`, `_2`, `_1` | creative-only |
| Zirconium (`zirconium_legs`) | `ModItemsArmor.aMatZirconium` | 1000 | — / — / 15000 / — | — / — / 3 / — | 1000 | `ingot_zirconium` | `zirconium_2` | exact, 1 shaped recipe |

Item count table:

| Set | Items |
|---|---:|
| PaA | 3 |
| Security | 4 |
| Bismuth | 4 |
| Liquidator | 4 |
| Diesel suit | 4 |
| Advanced Alloy | 4 |
| Robes | 4 |
| Zirconium | 1 |
| **Total** | **28** |

Every item is registered in the `COMBAT` creative tab, keeps `stacksTo(1)`, and uses the
original item texture id (`hbm:item/<id>`) and the original armor layer path
(`hbm:textures/armor/<file>.png`). Fifteen original armor layers were copied:
`paa_1/2`, `security_1/2`, `starmetal_1/2`, `liquidator_helmet/1/2`, `alloy_1/2`,
`robes_1/2`, `zirconium_1/2`.

## Omitted abilities (stats unchanged)

- PaA: the original `digSpeed` effect and `setNoHelmet(true)`; there is deliberately no
  PaA helmet item because the original set has none. The three item stats are exact.
- Security: no `ArmorFSB` extra was configured in the original; the port is a plain
  `ArmorItem` and therefore already complete.
- Bismuth: the original full-set `jump`/`moveSpeed`/`regeneration`/`nightVision` effects and
  `setDashCount(3)`; the custom `ModelArmorBismuth` is not ported. The original layer
  oddities are kept exactly: chestplate uses `starmetal_2` and leggings use `starmetal_1`.
- Liquidator: the `+100` knockback-resistance and `-10%` movement-speed attribute
  modifiers, the `ArmorLiquidatorMask` gas-mask/filter interface, the hazmat blur overlay and
  the M65 helmet model. Defense, durability, enchantability and repair are exact.
- Diesel suit: the diesel fuel tank/fill/drain loop, the potion effects
  (`moveSpeed`, `jump`), `setReinforcedChest()`, thermal sight, VATS and the bnuuy particle.
- Alloy / Robes: no `ArmorFSB` extras were configured; the port is plain armor, including
  the original absence of a repair item.

## Recipes

Only `paa_*`, `dieselsuit_*`, `zirconium_legs` and `bismuth_boots` were added. Every key
resolves to an item that already exists in the port:

- PaA: `plate_paa` + `neutron_reflector`;
- Diesel suit: red wool + `forge:ingots/steel` + `circuit_analog` + `motor` +
  `machine_diesel`;
- Zirconium: `forge:ingots/zirconium`;
- Bismuth boots: `wire_fine_gold` + `plate_bismuth`.

The shapes and ingredient counts are the original `ArmorRecipes` entries, including
`paa_plate` `E E / NEN / ENE` (5 PaA plate, 3 neutron reflectors), `paa_legs`
`EEE / N N / E E` (5 / 2), `paa_boots` `E E / N N` (2 / 2), the four diesel patterns
(4/2/1, 3/2/1/2, 2/2/2, 2/2), `zirconium_legs` `EEE / E E / E E` (7) and
`bismuth_boots` `W W / P P` (2 gold fine wire, 2 bismuth plate).

Creative-only sets and their missing original ingredients:

- Security: `ANY_RUBBER.ingot()` and `ANY_PLASTIC.ingot()` have no port equivalent
  (`plate_kevlar`, steel plate, glass pane and wool do exist).
- Bismuth: the helmet needs `rag`, the chestplate needs `rag` + `ring_starmetal` and the
  leggings need `rag` + `ring_starmetal`; the boots recipe is complete and was added.
- Liquidator: `ANY_RUBBER.ingot()` and `cladding_lead` are missing.
- Alloy: the original has no crafting recipe at all (legacy/deprecated set).
- Robes: `rag` and `ANY_RUBBER.ingot()` are missing.

## Skipped sets and why

| Skipped set | Reason |
|---|---|
| Euphemium | `plate_euphemium`/`ingot_euphemium` are missing; `ArmorEuphemium` also overrides `setDamage` to do nothing (unbreakable) and carries full-set regeneration/resistance/fire-resistance/saturation plus a fall-speed clamp, so it is not a plain material-stats set. |
| T-51b | Repair item `plate_armor_titanium` is missing. `ArmorT51` is also `ArmorFSBPowered` (energy, VATS, geiger, hard landing, effects). |
| Steam suit | Repair item `ingot_desh` is missing (`plate_desh` exists, but the original repair is the ingot). `ArmorDesh` is steam-fueled. |
| Schrabidium | `ingot_schrabidium` is missing; `ArmorFSB` effects. |
| CMB | `ingot_combine_steel` is missing (`plate_combine_steel` exists); `ArmorFSB` effects. |
| Asbestos | `asbestos_cloth` is missing (only ore/block/ingot asbestos exist); helmet overlay. |
| Starmetal | `ingot_starmetal` is missing; otherwise a plain `ArmorFSB` set. |
| DNT | `ingot_dineutronium` is missing (`plate_dineutronium` exists); otherwise a plain `ArmorFSB` set. |
| Taurun | `plate_iron` exists, but `ArmorTaurun` calls `setMaxDamage(0)` (unbreakable), uses a custom model and adds haste/radiation/hazard behaviour. It is not standard armor; porting only the material stats would silently change durability. |
| Trenchmaster | `plate_iron` exists, but `ArmorTrenchmaster` calls `setMaxDamage(0)` (unbreakable) and its identity is the 1/3 hit cancel, explosion immunity, ammo bonus and custom model. Not standard armor. |
| AJR, AJRO, RPA, NCRPA, Blackjack, Blackjack jetpack, Envsuit, HEV, FAU, DNS | Their `plate_armor_*` repair items (`ajr`, `lunar`, `hev`, `fau`, `dnt`) are missing; all are powered/fueled with many extra abilities. |
| `jackt`, `jackt2` | Single chestplates using the steel material, not 4-piece sets; no recipe exists for them. |
| `goggles`, `ashglasses`, `gas_mask_m65`, `gas_mask_mono`, `gas_mask_olde`, `mask_rag`, `mask_piss`, `hat`, `no9` | Single head items with custom models/interfaces, not helmet/chest/legs/boots sets. The rag repair item for the two rag masks is also missing. The ordinary `gas_mask` is already in the hazmat slice. |

## Deviations / notes

1. **Registration wiring.** `HbmPort` is forbidden in this slice, so the existing
   `ArmorRegistration.register` chains the new `ArmorSetRegistration.register`; this is the
   only edit to an existing Java registration class.
2. **Equip sound.** 1.7.10 had no armor equip sound. The port uses the same
   `SoundEvents.ARMOR_EQUIP_IRON` as the existing steel/titanium/cobalt materials for every
   new set.
3. **Damage test.** `GameTestHelper.makeMockPlayer()` is not ticked, so the vanilla armor
   attribute is not recomputed after `setItemSlot`. The test therefore sums the equipped
   `ArmorItem#getDefense()` values (exactly what `LivingEntity.handleEquipmentChanges` would
   put into the attribute) and feeds them to the vanilla `CombatRules` absorption formula:
   20 armor turns 10 damage into 4, 12 armor into 7.2, and no armor leaves 10. It also
   equips and unequips the set through `setItemSlot` for every piece.
4. **Lang.** Per the task, the ten fragments are only in `merge/armor/lang_<code>.json`;
   the existing `assets/hbm/lang/*.json` files were not edited. The keys use the port's
   1.20.1 form `item.hbm.<id>` (the existing lang JSONs' form); the values were read from the
   original `item.<id>.name` entries in `src/main/resources/assets/hbm/lang/*.lang`.
   Values are the original locale values, with en_US used only for keys that locale does not
   define (de: bismuth; fr: security, bismuth, liquidator, diesel, robes, zirconium; ru: alloy).
5. **Assets.** The 28 item textures and 15 armor layers are exact copies of the originals;
   the 28 item models are the standard `minecraft:item/generated` / `hbm:item/<id>` pair
   used by the existing armor slice.
