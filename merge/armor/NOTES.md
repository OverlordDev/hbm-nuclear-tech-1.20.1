# Steel / Titanium / Cobalt armor port

Source: `src/main/java/com/hbm` (1.7.10) -> `port-1.20.1` (Forge 47.4.29, MC 1.20.1, Java 17).
All values below are copied from the original; nothing was invented.

## Materials (`HbmArmorMaterial`)

1.7.10 `ItemArmor.ArmorMaterial` stores defense as `{helmet, chestplate, leggings, boots}` and
durability as `maxDamageFactor * {11, 16, 15, 13}`. 1.20.1 keys defense by `ArmorItem.Type`
(helmet, chestplate, leggings, boots) and has the same durability factors, so the mapping is
one-to-one.

| material | 1.7.10 factor | defense (H/C/L/B) | durability (H/C/L/B) | enchant | repair |
|---|---|---|---|---|---|
| steel (`aMatSteel`, MainRegistry:136) | 30 | 3 / 8 / 6 / 3 | 330 / 480 / 450 / 390 | 5 | `hbm:ingot_steel` |
| titanium (`aMatTitan`, MainRegistry:139) | 25 | 3 / 8 / 6 / 3 | 275 / 400 / 375 / 325 | 9 | `hbm:ingot_titanium` |
| cobalt (`aMatCobalt`, MainRegistry:144) | 70 | 3 / 8 / 6 / 3 | 770 / 1120 / 1050 / 910 | 60 | `hbm:ingot_cobalt` |

Toughness 0 and knockback resistance 0, exactly as the 1.7.10 materials (those fields did not
exist there and `ArmorFSB` set no extra stats).

Equip sound: 1.7.10 `ItemArmor` had no equip sound field and `ModItemsArmor` did not override
one. The port uses the vanilla `SoundEvents.ARMOR_EQUIP_IRON`, the closest 1.20.1 vanilla
equivalent (all 1.20.1 metal armor uses it).

## Items (`ArmorRegistration`, `HbmArmorItem`)

12 `ArmorItem`s, max stack 1, creative tab `COMBAT`, plain vanilla behavior:

- `steel_helmet`, `steel_plate`, `steel_legs`, `steel_boots`
- `titanium_helmet`, `titanium_plate`, `titanium_legs`, `titanium_boots`
- `cobalt_helmet`, `cobalt_plate`, `cobalt_legs`, `cobalt_boots`

Item textures copied from `src/main/resources/assets/hbm/textures/items/<name>.png` to
`assets/hbm/textures/item/<name>.png`; item models are `item/generated` with
`hbm:item/<name>`.

Armor layers keep the 1.7.10 paths: helmet/chestplate/boots use
`hbm:textures/armor/<material>_1.png`, leggings use `<material>_2.png`, served by the Forge
`IForgeItem#getArmorTexture` hook. Files copied to `assets/hbm/textures/armor/`.

Registration: the task forbids editing `HbmPort.java`, so `ArmorRegistration` is a
`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = MOD)` that calls its idempotent
`register(IEventBus)` from `FMLConstructModEvent`. If the central class later calls
`ArmorRegistration.register(modBus)` the guard prevents double registration.

## Recipes

Files `data/hbm/recipes/<item>.json`, result count 1.

Steel and titanium use the original `addHelmet`/`addChest`/`addLegs`/`addBoots` patterns
(`ArmorRecipes:199-219`) with `forge:ingots/<material>` tags:

| piece | pattern | ingot count |
|---|---|---|
| helmet | `III` / `I I` | 5 |
| plate | `I I` / `III` / `III` | 8 |
| legs | `III` / `I I` / `I I` | 7 |
| boots | `I I` / `I I` | 4 |

Cobalt is different in the original (`ArmorRecipes:49-52`): it is **not** the standard ingot
recipe. Each piece is a cobalt billet frame around the matching steel piece:

| piece | pattern | `billet_cobalt` | steel piece |
|---|---|---|---|
| cobalt_helmet | `ECE` | 2 | `steel_helmet` |
| cobalt_plate | ` E ` / `ECE` / ` E ` | 4 | `steel_plate` |
| cobalt_legs | `ECE` / `E E` | 4 | `steel_legs` |
| cobalt_boots | `ECE` | 2 | `steel_boots` |

`E = hbm:billet_cobalt`, `C = hbm:steel_<piece>`. The port has no `forge:billets/cobalt`
tag, so the billet is referenced by item id; the steel pieces are item ids as in the original.

Deviation from the task shorthand: the brief mentioned `CO.ingot()` through the add* helpers,
but the actual 1.7.10 `ArmorRecipes` never calls those helpers for cobalt. Porting "those exact
recipes" therefore means the billet + steel-piece recipes above.

## Lang

`merge/armor/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br, ru_ru,
uk_ua, zh_cn`, keys `item.hbm.<name>`, values copied from the matching 1.7.10 `.lang` file.
`fr_FR` has no cobalt entries in the original, so those four values fall back to `en_US`.
Generated with Python, UTF-8, no BOM.

## Omitted `ArmorFSB` surface

Steel, titanium and cobalt were plain `ArmorFSB` instances. Every optional feature was left at
its default: no potion effects, no helmet overlay, no custom step/jump/fall sounds, no geiger
sound or HUD, no VATS/thermal, no dash, no hard landing, no radiation or hazard class, no
reinforced chest, no hidden body parts, no `noHelmet`. The port therefore uses plain
`HbmArmorItem`; the omission is documented in `HbmArmorItem` and `ArmorGameTests`, and only the
plain-vanilla surface (toughness 0, knockback 0, no custom equip sound) is asserted.

## Tests

`ArmorGameTests` (5 tests, template `empty`):

1. `armorItemsAndSlots` - 12 registered `ArmorItem`s, correct `ArmorItem.Type`/`EquipmentSlot`, stack size 1.
2. `armorStatsMatchOriginal` - `getMaxDamage` / `getDefense` per piece, factor, enchantment, toughness, knockback, equip sound.
3. `armorRepairIngredients` - repair ingredient accepts the original ingot, rejects another, `isValidRepairItem` agrees.
4. `armorRecipes` - all 12 shaped recipes: exact width/height, exact per-cell ingredients, exact counts, assembled result, and rejection of a wrong item.
5. `armorCreativeAndLayers` - 12 creative entries and the original `_1`/`_2` layer paths.

Command (from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `269 GAME TESTS COMPLETE` (264 pre-existing + 5 new), `All 269 required tests passed :)`,
`BUILD SUCCESSFUL in 42s`. Full log: `merge/armor/TEST_OUTPUT.txt`.

Nothing was committed.
