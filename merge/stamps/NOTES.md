# Press stamp family and burner press recipes

Worktree: `C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-stamps\port-1.20.1`
Original source of values: `src/main/java/com/hbm/items/machine/ItemStamp.java`,
`src/main/java/com/hbm/items/ModItems.java`, `src/main/java/com/hbm/inventory/recipes/PressRecipes.java`.

## Result

- `.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`, after deleting `run/world`.
- `All 831 required tests passed :)`
- `BUILD SUCCESSFUL in 1m 50s`
- Baseline before this slice: `All 825 required tests passed :)`. The 6 new game tests live in
  `com.hbm.port.machine.press.PressStampGameTests`.
- Full log: `merge/stamps/TEST_OUTPUT.txt`.

## Added stamps (14)

Every value is copied from the original `new ItemStamp(dura, type)` registrations. All are separate
registry ids (no metadata), stack to 1, and use the original texture file copied verbatim from
`src/main/resources/assets/hbm/textures/items/<id>.png`.

| id | durability | type |
| --- | ---: | --- |
| `stamp_stone_wire` | 32 | WIRE |
| `stamp_stone_circuit` | 32 | CIRCUIT |
| `stamp_iron_wire` | 64 | WIRE |
| `stamp_iron_circuit` | 64 | CIRCUIT |
| `stamp_steel_wire` | 192 | WIRE |
| `stamp_steel_circuit` | 192 | CIRCUIT |
| `stamp_titanium_wire` | 256 | WIRE |
| `stamp_titanium_circuit` | 256 | CIRCUIT |
| `stamp_obsidian_wire` | 512 | WIRE |
| `stamp_obsidian_circuit` | 512 | CIRCUIT |
| `stamp_desh_flat` | 0 (unbreakable) | FLAT |
| `stamp_desh_plate` | 0 (unbreakable) | PLATE |
| `stamp_desh_wire` | 0 (unbreakable) | WIRE |
| `stamp_desh_circuit` | 0 (unbreakable) | CIRCUIT |

The 10 existing FLAT/PLATE stamps are unchanged. `HbmStamps` now keeps the registration table as
`StampSpec(id, durability, type)` so the game test pins all 24 entries; registration is still through
`HbmStamps.register(IEventBus)`, called by `HbmPort`. The desh stamps are creative-only: the original
desh flat stamp recipe needs a desh ingot and a ferro ingot, neither of which is in the port, and the
original has no crafting recipe at all for the desh wire/circuit stamps.

## Press recipes

The press table is Java-registered (`PressRecipes`), not JSON, so the existing table was extended.
All 17 recipes now in the table (12 added, 5 existing PLATE recipes unchanged):

| # | Stamp | Input | Output | Count |
| ---: | --- | --- | --- | ---: |
| 1 | FLAT | `hbm:powder_quartz` | `minecraft:quartz` | 1 |
| 2 | FLAT | `hbm:powder_lapis` | `minecraft:lapis_lazuli` | 1 |
| 3 | FLAT | `hbm:powder_diamond` | `minecraft:diamond` | 1 |
| 4 | FLAT | `hbm:powder_emerald` | `minecraft:emerald` | 1 |
| 5 | PLATE | `#forge:ingots/copper` | `hbm:plate_copper` | 1 |
| 6 | PLATE | `#forge:ingots/steel` | `hbm:plate_steel` | 1 |
| 7 | PLATE | `#forge:ingots/lead` | `hbm:plate_lead` | 1 |
| 8 | PLATE | `#forge:ingots/aluminum` | `hbm:plate_aluminium` | 1 |
| 9 | PLATE | `#forge:ingots/titanium` | `hbm:plate_titanium` | 1 |
| 10 | WIRE | `#forge:ingots/copper` | `hbm:wire_fine_copper` | 8 |
| 11 | WIRE | `#forge:ingots/mingrade` | `hbm:wire_fine_red_copper` | 8 |
| 12 | WIRE | `#forge:ingots/steel` | `hbm:wire_fine_steel` | 8 |
| 13 | WIRE | `#forge:ingots/lead` | `hbm:wire_fine_lead` | 8 |
| 14 | WIRE | `#forge:ingots/aluminum` | `hbm:wire_fine_aluminium` | 8 |
| 15 | WIRE | `#forge:ingots/tungsten` | `hbm:wire_fine_tungsten` | 8 |
| 16 | WIRE | `#forge:ingots/gold` | `hbm:wire_fine_gold` | 8 |
| 17 | CIRCUIT | `hbm:billet_silicon` | `hbm:circuit_silicon` | 1 |

Count table: FLAT 4, PLATE 5, WIRE 7, CIRCUIT 1, total 17. The original recipes have no byproducts;
stamp wear stays the single point per successful operation already implemented by
`PressEntity.completeOperation` (`getMaxDamage() != 0`, break at max damage), so WIRE and CIRCUIT
stamps behave exactly like the existing FLAT/PLATE stamps.

## Skipped original recipes and stamps

| Original entry | Why it is skipped |
| --- | --- |
| FLAT `biomass` -> `biomass_compressed` | both items are absent from the port |
| FLAT `ANY_COKE.gem()` -> `ingot_graphite` | no coke gem item (the graphite ingot itself exists) |
| FLAT `meteorite_sword_reforged` -> `meteorite_sword_hardened` | both swords are absent |
| FLAT log meta 3 -> `ball_resin` | `ball_resin` is absent |
| FLAT coal dust -> coal briquette | `powder_coal` exists, briquette item does not |
| FLAT lignite dust -> lignite briquette | `powder_lignite` exists, briquette item does not |
| FLAT sawdust -> wood briquette | `powder_sawdust` exists, briquette item does not |
| C9 gunmetal plate -> small casing x4 | `ModItems.casing` is absent (no metadata casing item in the port) |
| C50 gunmetal plate -> large casing x2 | same missing casing output |
| C9 weaponsteel plate -> small steel casing x4 | missing casing output and missing weaponsteel plate |
| C50 weaponsteel plate -> large steel casing x2 | same |
| WIRE zirconium ingot -> fine zirconium wire x8 | ingot exists, fine zirconium wire item does not |
| WIRE magnetized tungsten ingot -> fine wire x8 | ingot exists, fine magnetized tungsten wire item does not |
| WIRE schrabidium | no ingot and no fine wire in the port |
| PRINTING1..8 paper -> page 1..8 | `page_of_` and the printing stamps are absent |
| C9/C50 stamps themselves | skipped together with their only recipes (casing outputs absent) |
| C357/C44 stamps | used by the ammo press, not the burner press; no ammo press in the port |
| `stamp_book` and printing stamps | page item and printing behaviour are absent |

## Deviation notes

- FLAT dust and CIRCUIT billet inputs use direct item ids instead of ore-dictionary names because the
  port has no `forge:dusts/...` tags for these powders and no `forge:billets/silicon` tag. Each mapped
  id is the only ported item for that original ore-dictionary entry, so matching behaviour is
  identical.
- `Items.dye` with meta 4 from 1.7.10 maps to the flattened `minecraft:lapis_lazuli` in 1.20.1.
- Item models were added for all 24 stamp items. The 10 existing FLAT/PLATE stamps already had
  textures but no model JSON, so they rendered as missing models; the new test checks
  `hbm:item/<id>` for every stamp. This is additive and does not change ids, names or behaviour.
- Lang fragments are written only to `merge/stamps/lang_<code>.json` (10 locales, original values,
  UTF-8). The port's `assets/hbm/lang/*.json` files were not edited, per instruction.
- No crafting recipes were added for the new stamps: 1.7.10 only has crafting recipes for the five
  flat stamps (which the port already has), and the desh flat recipe needs missing ingots. The new
  stamps are creative-tab only, as in the original.
- `HbmPort.java`, `MaterialGameTests.java`, existing lang JSONs and the original 1.7.10 sources were
  not modified.

## Files

- `port-1.20.1/src/main/java/com/hbm/port/item/HbmStamps.java` (14 new stamps, spec table).
- `port-1.20.1/src/main/java/com/hbm/port/machine/press/PressRecipes.java` (17-recipe table).
- `port-1.20.1/src/main/java/com/hbm/port/machine/press/PressStampGameTests.java` (6 game tests).
- `port-1.20.1/src/main/resources/assets/hbm/textures/item/stamp_{stone,iron,steel,titanium,obsidian}_{wire,circuit}.png`
  and `stamp_desh_{flat,plate,wire,circuit}.png`.
- `port-1.20.1/src/main/resources/assets/hbm/models/item/stamp_*.json` (all 24 stamps).
- `merge/stamps/lang_{en_us,de_de,fr_fr,it_it,ja_jp,pl_pl,pt_br,ru_ru,uk_ua,zh_cn}.json`.
- `merge/stamps/TEST_OUTPUT.txt`, `merge/stamps/NOTES.md`.
- `merge/stamps/generate_stamps_assets.py` regenerates textures, models and lang fragments from the
  original sources.
