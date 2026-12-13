# Bobmazon catalog / delivery crate port — 1.20.1

Slice package: `com.hbm.port.item.bobmazon` in `port-1.20.1`.
Original sources: `com.hbm.items.tool.ItemCatalog`, `com.hbm.handler.BobmazonOfferFactory`,
`com.hbm.inventory.gui.GUIScreenBobmazon`, `com.hbm.packet.toserver.ItemBobmazonPacket`,
`com.hbm.entity.missile.EntityBobmazon`.

## Files

| Path | Contents |
| --- | --- |
| `item/bobmazon/BobmazonRegistration.java` | items `bobmazon`, `bobmazon_hidden`, entity type `entity_bobmazon_delivery`, menu type `bobmazon`, creative tab entry, `register(IEventBus)` |
| `item/bobmazon/CatalogItem.java` | original stack size 1, right-click menu, hidden-catalog tooltip, `page` NBT |
| `item/bobmazon/BobmazonOffers.java` | retained offer table, skipped-offer table, page helpers |
| `item/bobmazon/BobmazonMenu.java` | no-slot menu, purchase handler, cap counting/payment, page buttons |
| `item/bobmazon/BobmazonScreen.java` | 217 x 229 GUI, three offer buttons per page, rating bar, price, requirement icon |
| `item/bobmazon/BobmazonCrateEntity.java` | 1 x 3 crate, fixed -0.5 x 4 per tick fall, impact drop |
| `item/bobmazon/BobmazonCrateRenderer.java` | crate renderer (item billboard; see deviations) |
| `item/bobmazon/BobmazonClientSetup.java` | menu screen and entity renderer binding |
| `item/bobmazon/BobmazonGameTests.java` | 8 game tests |
| `assets/hbm/models/item/bobmazon.json`, `bobmazon_special.json` | item models |
| `assets/hbm/textures/item/bobmazon.png`, `bobmazon_special.png` | original 16 x 16 textures |
| `assets/hbm/textures/gui/gui_bobmazon.png` | original 256 x 256 GUI sheet |
| `data/hbm/recipes/bobmazon.json` | original shapeless recipe |
| `merge/bobmazon/lang_*.json` | lang fragments for all 10 locales |
| `merge/bobmazon/TEST_OUTPUT.txt` | tail of the final build/test run |

`com.hbm.port.material.tool.ToolRegistration.register` now chains
`BobmazonRegistration.register(modBus)`. The original `ItemCatalog` was in
`com.hbm.items.tool`, so this is the existing merge point for the slice. `HbmPort.java`,
`MaterialGameTests.java`, the original sources and the existing lang JSONs are untouched.

## Catalog items

| id | original | stack | texture | name key |
| --- | --- | --- | --- | --- |
| `hbm:bobmazon` | `ModItems.bobmazon` | 1 | `hbm:item/bobmazon` | `item.hbm.bobmazon` |
| `hbm:bobmazon_hidden` | `ModItems.bobmazon_hidden` | 1 | `hbm:item/bobmazon_special` | `item.hbm.bobmazon_hidden` |

The hidden catalog keeps the original two hard-coded tooltip lines. Only the normal catalog is in
the creative screen (the original hidden catalog had `setCreativeTab(null)`), under
`TOOLS_AND_UTILITIES`; the original used the consumables tab.

## Offer table

Page size is the original 3; page indices are `(size - 1) / 3` in integer arithmetic, exactly like
`GUIScreenBobmazon.getPageCount()`. `sourceIndex` is the original statement index in
`BobmazonOfferFactory`. Removing offers closes the gaps, so page numbers after a removed offer
shift left; the relative order is unchanged.

### Standard catalog (5 kept of 34)

| source | item | count | requirement | caps | rating | original page | new index/page |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 0 | `minecraft:torch` | 64 | NONE | 2 | 0 | 0 | 0 / 0 |
| 1 | `hbm:definitelyfood` | 16 | NONE | 4 | 0 | 0 | 1 / 0 |
| 2 | `hbm:nitra` | 4 | CHEMICS | 16 | 0 | 0 | 2 / 0 |
| 4 | `hbm:geiger_counter` | 1 | NONE | 16 | 0 | 1 | 3 / 1 |
| 10 | `minecraft:jungle_sapling` | 1 | STEEL | 12 | 9 (bar 35) | 3 | 4 / 1 |

Omitted standard offers (29 source entries):

| source | item | count | reason |
| --- | --- | --- | --- |
| 3 | `gun_kit_1` | 1 | item not ported |
| 5 | `matchstick` | 1 | item not ported |
| 6, 7 | `blueprint_folder` subtypes 0, 1 | 1 each | item not ported (the port has `blueprints`, not the folder) |
| 8, 9 | `vending_machine` subtypes 0, 1 | 1 each | block not ported |
| 11-15 | `plant_flower` foxglove/tobacco/nightshade/weed/CD0 | 5 | block not ported |
| 16 | `concrete_colored_ext` (8 `EnumConcreteType` values) | 16 each | block not ported (only the 16 plain concrete colors exist) |
| 17 | `snowglobe` (6 `SnowglobeType` values) | 1 each | block not ported |
| 18 | `plushie` (4 values, index 1..4) | 1 each | block not ported |

### Special (hidden) catalog (18 kept of 55)

| source | item | count | requirement | caps | original page | new index/page |
| --- | --- | --- | --- | --- | --- | --- |
| 0 | `minecraft:iron_ingot` | 64 | STEEL | 1 | 0 | 0 / 0 |
| 1 | `hbm:ingot_steel` | 64 | STEEL | 1 | 0 | 1 / 0 |
| 2 | `hbm:ingot_copper` | 64 | STEEL | 1 | 0 | 2 / 0 |
| 3 | `hbm:ingot_red_copper` | 64 | STEEL | 1 | 1 | 3 / 1 |
| 4 | `hbm:ingot_titanium` | 64 | STEEL | 1 | 1 | 4 / 1 |
| 5 | `hbm:ingot_tungsten` | 64 | STEEL | 1 | 1 | 5 / 1 |
| 6 | `hbm:ingot_cobalt` | 64 | STEEL | 1 | 2 | 6 / 2 |
| 7 | `hbm:ingot_desh` | 64 | STEEL | 1 | 2 | 7 / 2 |
| 8 | `hbm:ingot_tantalium` | 64 | STEEL | 5 | 2 | 8 / 2 |
| 9 | `hbm:ingot_bismuth` | 16 | STEEL | 5 | 3 | 9 / 3 |
| 10 | `hbm:ingot_schrabidium` | 16 | STEEL | 5 | 3 | 10 / 3 |
| 12 | `hbm:ingot_dineutronium` | 1 | STEEL | 16 | 4 | 11 / 3 |
| 15 | `hbm:ingot_u235` | 16 | STEEL | 1 | 5 | 12 / 4 |
| 16 | `hbm:ingot_pu239` | 16 | STEEL | 1 | 5 | 13 / 4 |
| 41 | `hbm:sat_laser` | 1 | HIDDEN | 8 | 13 | 14 / 4 |
| 42 | `hbm:sat_gerald` | 1 | HIDDEN | 32 | 14 | 15 / 5 |
| 43 | `hbm:billet_yharonite` | 4 | HIDDEN | 16 | 14 | 16 / 5 |
| 45 | `hbm:ingot_electronium` | 1 | HIDDEN | 16 | 15 | 17 / 5 |

Omitted special offers (37 source entries):

| source | item | reason |
| --- | --- | --- |
| 11 | `ingot_euphemium` | ingot not ported (only nugget, plate and powder exist) |
| 13, 14 | `ingot_starmetal`, `ingot_semtex` | items not ported |
| 17 | `ammo_container` | item not ported |
| 18-23 | `nuke_starter_kit`, `nuke_advanced_kit`, `nuke_commercially_kit`, `boy_kit`, `prototype_kit`, `missile_kit` | kit items not ported |
| 24, 25 | `jetpack_vector`, `jetpack_tank` | items not ported |
| 26, 27 | `gun_kit_1`, `gun_kit_2` | items not ported |
| 28-31 | `struct_launcher_core`, `struct_launcher_core_large`, `struct_launcher`, `struct_scaffold` | blocks not ported |
| 32-34 | `loot_10`, `loot_15`, `loot_misc` | items not ported |
| 35, 36 | `crate_can`, `crate_ammo` | blocks not ported |
| 37 | `crucible:3` | damaged crucible sword not ported (the foundry crucible is a different block) |
| 38-40 | `spawn_chopper`, `spawn_worm`, `spawn_ufo` | items not ported |
| 44 | `ingot_chainsteel` | item not ported |
| 46-50 | `book_of_`, `mese_pickaxe`, `mysteryshovel`, `ntm_dirt`, `euphemium_kit` | items/blocks not ported |
| 51 | `Fusion Man` `ItemKitCustom` | needs unported fusion, battery and red-power items |
| 52 | `Maid's Cleaning Utensils` `ItemKitCustom` | needs unported `gun_m2` and `ammo_standard` |
| 53 | `The Nut Bucket` `ItemKitNBT` | needs unported `rod_of_discord`, `canned_conserve`, `pipe_lead` |
| 54 | `Frenchie's Reward` `ItemKitNBT` | needs unported RPA armour and `gun_minigun_lacunae` |

## Purchase / delivery

`BobmazonMenu` reproduces `ItemBobmazonPacket.Handler`:

* The held stack must be the catalog that opened the menu (standard vs hidden).
* Creative players bypass payment; otherwise the six original caps
  (`cap_fritz`, `cap_korl`, `cap_nuka`, `cap_quantum`, `cap_rad`, `cap_sparkle`) are counted across
  the inventory and removed one point at a time in slot order.
* A crate is spawned at `y = 300`, `x/z = player + nextGaussian() * 10`, with
  `offer.stack().copy()`. The stock stack is the original price/stack table above.
* `BobmazonCrateEntity` sets `(0, -0.5, 0)` motion and applies it four times per tick (2 blocks per
  tick), checks `BlockPos.containing(x - 0.5, y + 1, z - 0.5)` for a non-air block, and on impact
  spawns an `ItemEntity` two blocks above that point with the payload, zeroes its x/z motion, emits
  50 smoke particles, plays the explosion sound at volume 10 and pitch `0.5 + rand * 0.1`, and
  discards itself. This is the original behavior.

The menu uses vanilla menu-button ids instead of a custom packet: 0..99 are offer indices,
`PAGE_BUTTON_BASE (64) + page` are page requests. Offer counts (5/18) are far below the 0..255
button byte.

## NBT

The 1.7.10 catalog had no item NBT. The port stores the last page in the stack's `page` int tag so
the menu reopens on that page; values are clamped to `0..pageCount`. This is a port extension and is
covered by the NBT round-trip test. The crate payload uses the original `payload` compound key.

## Recipe

`data/hbm/recipes/bobmazon.json` is the original shapeless recipe:
`Items.book` + `Items.gold_nugget` + `Items.string` + `KEY_BLUE` (`dyeBlue` = lapis lazuli),
one `hbm:bobmazon`. All four ingredients exist in 1.20.1, so no fallback was needed.

## Lang fragments

`merge/bobmazon/lang_<code>.json` contains the two new keys in port form:
`item.hbm.bobmazon`, `item.hbm.bobmazon_hidden`.

* `en_US`: Bobmazon / Hidden Catalog
* `de_DE`: Bobmazon / Versteckter Katalog
* `fr_FR`: en_US fallback (the original `fr_FR.lang` has no Bobmazon entries)
* `it_IT`: Bobmazon from en_US (missing), Hidden Catalog from en_US (missing)
* `ja_JP`: Bobmazon / 隠されしカタログ
* `pl_PL`: Bobmazon from en_US (missing), Hidden Catalog from en_US (missing)
* `pt_BR`: Bobcado Livre / Catálogo Oculto
* `ru_RU`: Бобмазон / Скрытый каталог
* `uk_UA`: Бобмазон / Прихований каталог
* `zh_CN`: 鲍马逊 / 隐藏目录

This 1.7.10 revision has no page names: the GUI only shows a numeric `current/total` indicator, and
each offer label is the item's own localized name from the existing item lang entries. No additional
offer-name keys exist to transfer. The fragments are generated by `merge/bobmazon/build_lang.py`
using Python UTF-8 from the original `src/main/resources/assets/hbm/lang/*.lang` files.

## Deviations

1. **Achievement gates are not enforced.** The port has no achievement system. Every offer keeps its
   original `Requirement` value, and the GUI draws a representative requirement icon
   (`Items.BOOK`, blast furnace, assembly machine, chemical plant, desh ingot, TcAlloy ingot, hidden
   catalog), but a purchase only requires caps (or creative mode). The original chat message
   `[BOBMAZON] Achievement requirement not met!` is therefore not reachable.
2. **Malformed-offer fail-safe is reduced.** The original printed a mismatch message, dealt 1000
   nuclear-blast damage and launched the player upward. The port prints the first mismatch line and
   refuses the purchase without the damage/launch.
3. **Crate renderer.** The original used `RenderMinerRocket` with the Techne model
   `textures/models/bobmazon.png`. The port has no Techne loader, so `BobmazonCrateRenderer` renders
   the catalog item icon scaled to the 1 x 3 entity. Entity behavior is unchanged.
4. **Particles/sound.** The original `exhaust`/`meteor` NTM particle, `ExplosionLarge` smoke and
   `hbm:entity.oldExplosion` sound are not ported. The port uses campfire smoke for the trail,
   vanilla `LARGE_SMOKE` x50 for the impact and `GENERIC_EXPLODE` at the original volume/pitch.
5. **Page NBT.** See above; the original had no page state.
6. **Offhand.** A catalog in either hand can be used and authorizes the menu; 1.7.10 used
   `getHeldItem()` (main hand).
7. **Creative tab.** `TOOLS_AND_UTILITIES` is the closest port tab to the original consumables tab.
   The hidden catalog remains out of the creative screen as in the original.
8. **Entity tracking range.** 64 chunks (1024 blocks) instead of the original 1000-block
   `EntityRegistry` range, because 1.20.1 counts chunks.
9. **Requirement icons.** The original question-mark achievement item is not ported, so `HIDDEN`
   uses the hidden catalog icon. `NONE` uses the vanilla book (the original Taking Inventory icon).
10. **Disabled page buttons.** As in `GUIScreenBobmazon.updateButtons`, the previous/next button is
    only drawn when that page exists.
11. **Name-based auto-close easter egg not ported.** The original closed the hidden catalog screen
    when the player name was `SolsticeUnlimitd`. That player-name check is omitted.

## Tests

`BobmazonGameTests` adds 8 tests:

1. `catalogAndCrateAreRegistered` — item ids/keys/stack size, entity/menu registration, 1 x 3
   dimensions, models, PNGs, GUI texture, hidden tooltip.
2. `offerTableMatchesTheOriginalValues` — full 5/18 table, source indices, 34/55 original totals,
   page formula, rating bar.
3. `purchaseSpawnsTheCrateAndConsumesCaps` — 20 caps -> MRE for 4 caps, one crate at y=300 with the
   exact 16 x MRE payload, one tick -> y=298 with -0.5 motion, page button writes NBT and clamps.
4. `paymentAndCatalogKindAreEnforced` — no caps -> refusal, creative -> crate, hidden sat_laser for
   exactly 8 caps, standard menu + hidden catalog -> refusal.
5. `crateImpactDropsTheExactPayload` — platform impact, exactly one 7 x nitra item two blocks above
   the impact point.
6. `pageNbtRoundTripsAndClamps` — page tag save/load and 0..last clamping for both catalogs.
7. `countTableMatchesThePortedCatalog` — 5+29 = 34, 18+37 = 55, 50/113 caps, 1/14 STEEL, 4 HIDDEN,
   4 single-item special offers.
8. `recipeUsesTheOriginalIngredients` — `hbm:bobmazon` shapeless, one result, book + gold nugget +
   string + lapis.

Final command from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: **945** game tests = 937 pre-existing + 8 new, all passed; `BUILD SUCCESSFUL`.
The tail is saved in `merge/bobmazon/TEST_OUTPUT.txt`.
