# Battery-pack family (`batt1`) — 1.7.10 `ItemBatteryPack` -> 1.20.1 port

Sources: audit `merge/audit_gaps/REPORT.md` §B row 3 / §E item 2, `merge/chemplant3/NOTES.md`
(5 skipped battery chem recipes), `merge/batteries/NOTES.md` (battery slice deferred `battery_pack`).
Original: `src/main/java/com/hbm/items/machine/ItemBatteryPack.java` (`ModItems.battery_pack`,
metadata 0..11), `ChemicalPlantRecipes` battery block, `AssemblyMachineRecipes` capacitor block,
`CraftingManager` lines 261-262.

Package: `com.hbm.port.item.battpack`. `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`,
originals and unrelated tests were not edited.

## Variant table (exact original values)

Enum constructors in the original compute capacity/charge from the discharge rate:
batteries `capacity = discharge * 20 * 60 * 15`, `charge = discharge * 10`; capacitors
`capacity = discharge * 20 * 30`, `charge = discharge`; quantum `capacity = discharge * 20 * 60 * 60`,
`charge = discharge * 10`. The port enum keeps those constructors, so all values below come out of them.

| meta | enum | port item id | texture (original basename) | capacity HE | charge HE/t | discharge HE/t |
|---:|---|---|---|---:|---:|---:|
| 0 | `BATTERY_REDSTONE` | `battery_pack` | `battery_redstone` | 1,800,000 | 1,000 | 100 |
| 1 | `BATTERY_LEAD` | `battery_pack_battery_lead` | `battery_lead` | 18,000,000 | 10,000 | 1,000 |
| 2 | `BATTERY_LITHIUM` | `battery_pack_battery_lithium` | `battery_lithium` | 180,000,000 | 100,000 | 10,000 |
| 3 | `BATTERY_SODIUM` | `battery_pack_battery_sodium` | `battery_sodium` | 900,000,000 | 500,000 | 50,000 |
| 4 | `BATTERY_SCHRABIDIUM` | `battery_pack_battery_schrabidium` | `battery_schrabidium` | 4,500,000,000 | 2,500,000 | 250,000 |
| 5 | `BATTERY_QUANTUM` | `battery_pack_battery_quantum` | `battery_quantum` | 72,000,000,000 | 10,000,000 | 1,000,000 |
| 6 | `CAPACITOR_COPPER` | `battery_pack_capacitor_copper` | `capacitor_copper` | 600,000 | 1,000 | 1,000 |
| 7 | `CAPACITOR_GOLD` | `battery_pack_capacitor_gold` | `capacitor_gold` | 6,000,000 | 10,000 | 10,000 |
| 8 | `CAPACITOR_NIOBIUM` | `battery_pack_capacitor_niobium` | `capacitor_niobium` | 60,000,000 | 100,000 | 100,000 |
| 9 | `CAPACITOR_TANTALUM` | `battery_pack_capacitor_tantalum` | `capacitor_tantalum` | 300,000,000 | 500,000 | 500,000 |
| 10 | `CAPACITOR_BISMUTH` | `battery_pack_capacitor_bismuth` | `capacitor_bismuth` | 1,500,000,000 | 2,500,000 | 2,500,000 |
| 11 | `CAPACITOR_SPARK` | `battery_pack_capacitor_spark` | `capacitor_spark` | 6,000,000,000 | 10,000,000 | 10,000,000 |

Flattening follows the slice brief and the `battery_sc` precedent: meta 0 unsuffixed
`battery_pack`, all others `battery_pack_<enum name lower case>`. No id existed in the port before
this slice, so nothing is reused; in particular `battery_pack_capacitor_copper` is a different item
from the `capacitor_copper` block item (power3 `MachineCapacitor` block). Lang keys are
`item.hbm.<port id>`, values from the original `item.battery_pack.<enum lower>.name`.

## Files

New Java (`src/main/java/com/hbm/port/item/battpack/`):

- `ItemBatteryPack.java` (171 lines) — `IBatteryItem` item, one instance per variant, `charge` NBT
  long, `Variant` enum with the original constructors, original 5-line tooltip (green stored line
  with percent, yellow rates, gold charge/last times), durability bar shown unless full,
  `makeEmptyBattery` / `makeFullBattery`. Getters derive the variant from the stack's item, like the
  original derived it from stack damage.
- `BattPackRegistration.java` (113 lines) — `register(IEventBus)` with a `registered` guard plus
  `@Mod.EventBusSubscriber` `FMLConstructModEvent` self-registration (no `HbmPort` edit). Items stack
  to 1. Creative tab (`TOOLS_AND_UTILITIES`) mirrors the original `getSubItems`: empty then full
  stack per variant, in enum order.
- `BattPackGameTests.java` (500 lines) — 10 tests, batch `batt1` (below).

Assets (generator `merge/batt1/build_batt1_assets.py`, 187 lines, rerunnable):

- 12 textures copied **byte-identically** from `textures/models/machines/<name>.png` (1.7.10) to
  `assets/hbm/textures/item/<name>.png`; the test pins each SHA-256.
- 12 item models `assets/hbm/models/item/<port id>.json` (`minecraft:item/generated`, layer0 = the
  copied texture).
- Lang fragments `merge/batt1/lang_<code>.json` for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br,
  ru_ru, uk_ua, zh_cn` (12 keys each). `fr_fr`/`it_it`/`pl_pl` have no original
  `item.battery_pack.*` lines, so they fall back to the en_US values, as in the batteries slice.
  Existing `assets/hbm/lang/*.json` files were not edited; the merge step folds the fragments in.

Recipes (9 new JSONs):

| file | recipe | values |
|---|---|---|
| `data/hbm/recipes/battery_pack.json` | crafting redstone pack, `"IRI"/"PRP"/"IRI"` | iron plate tag / redstone block / polymer plate -> 1 `battery_pack` |
| `data/hbm/recipes/battery_pack_capacitor_copper.json` | crafting copper capacitor, same pattern | steel plate tag / `hbm:block_copper` (`CU.block()`) / polymer plate -> 1 copper capacitor |
| `data/hbm/recipes/chemical_plant/chem_batterylead.json` | `chem.batterylead` | 100 t, 100 HE/t; 4 steel plates (`forge:plates/steel`) + 4 lead ingots, 8000 mB `SULFURIC_ACID` -> 1 lead pack |
| `data/hbm/recipes/chemical_plant/chem_batterylithium.json` | `chem.batterylithium` | 100 t, 1,000 HE/t; 12 `powder_lithium` + 8 cobalt dust + 4 `hbm:any_plastic_ingot`, 2000 mB `OXYGEN` -> 1 lithium pack |
| `data/hbm/recipes/chemical_plant/chem_batterysodium.json` | `chem.batterysodium` | 100 t, 10,000 HE/t; 24 `powder_sodium` + 24 `powder_iron` + 12 `hbm:any_hardplastic_ingot`, no fluids -> 1 sodium pack |
| `data/hbm/recipes/assembly/battery_pack_capacitor_gold.json` | `ass.capacitorgold` | 100 t, 100 HE/t; 8 steel plates + 16 dense gold wire -> 1 gold capacitor |
| `data/hbm/recipes/assembly/battery_pack_capacitor_tantalum.json` | `ass.capacitortantalum` | 100 t, 10,000 HE/t; 16 hard-plastic ingots (`ingot_pc`/`ingot_pvc`) + 24 tantalum ingots -> 1 tantalum capacitor |
| `data/hbm/recipes/assembly/battery_pack_capacitor_bismuth.json` | `ass.capacitorbismuth` | 100 t, 25,000 HE/t; 24 hard-plastic + 24 bismuth ingots + 1 `circuit_chip_quantum` -> 1 bismuth capacitor |
| `data/hbm/recipes/assembly/machine_teleporter.json` | `ass.teleporter` | 100 t, 100 HE/t; 12 titanium plates + 12 `plate_dura_steel` + 32 fine gold wire + 1 entanglement kit + 1 lithium pack -> 1 `machine_teleporter` |

`ass.teleporter` is a consuming recipe, included because every other ingredient was already ported
and the lithium pack was its only missing piece (audit §E item 2 expects teleporter JSONs).
Ore-dictionary mapping notes: lithium/sodium powders have no `forge:dusts/*` tag in the port, so
they use the concrete items (chemplant3 precedent); cobalt dust uses `forge:dusts/cobalt`.
`ANY_PLASTIC`/`ANY_HARDPLASTIC` use the existing `hbm:any_plastic_ingot` /
`hbm:any_hardplastic_ingot` tags in chem recipes and the `[ingot_pc, ingot_pvc]` array in assembly
recipes (assembly precedent).

## Recipes deliberately not ported

- `chem.batteryschrabidium` — still needs `ANY_BISMOIDBRONZE.plateCast()` x8; the port has only the
  eight basic cast plates, no bismoid-bronze cast plate. Stays in `SKIPPED_NAMES`.
- `chem.batteryquantum` — still needs `BSCCO.wireDense()` x24; no exotic dense wire in the port.
  Stays in `SKIPPED_NAMES`. (Its other inputs exist: `pellet_charged`, `ingot_cft`, both
  perfluoromethyl fluids.)
- `ass.capacitorniobium` — needs `NB.wireDense()` x24; no `wire_dense_niobium`.
- `ass.capacitorspark` — needs `CMB.plateCast()` (no CMB cast plate) and `PERFLUOROMETHYL_COLD`
  input / `PERFLUOROMETHYL` output fluids; the port `hbm:assembly` serializer has no fluid fields.
- Other consuming assembly recipes (`ass.fel`, `ass.cyclotron`, `ass.exposurechamber`, turrets,
  `ass.orbitallaser`, `ass.deathray`) each still need a part_generic / exotic dense wire /
  mechanism / shell / glass_quartz piece, so they stay skipped with those slices.
- Crafting consumers `struct_launcher_core(_large)`, `armor_battery(_mk2/_mk3)` and the electric
  weapon-mod recipe: their outputs / flats (`armor_battery`, `weapon_mod_special`) are not
  registered under a verified port id, so they are not wired here.
- Anvil: no original anvil recipe mentions `battery_pack` (checked `AnvilRecipes`), so no anvil
  count changes.

## Exact-count test updates

- `ChemicalPlantRecipes.SKIPPED_NAMES`: `chem.batterylead`, `chem.batterylithium`,
  `chem.batterysodium` removed (23 -> 20 entries; loaded recipes 59 -> 62).
- `ChemicalPlantGameTests`: 59 -> 62 loaded, 23 -> 20 skip list, `available(null)` 59 -> 62,
  javadoc counts and the skipped-recipe comment updated.
- `Uf6GameTests`: 59 -> 62 loaded, 23 -> 20 skip list (its c4/polarized/concrete skip probes are
  unchanged and still hold).
- `ChemFactoryGameTests`: shared chemical-plant count 59 -> 62.
- `AssemblyDataGameTests`: all-assembly count 185 -> 189, plate-pool available 182 -> 186.
- `AssemblyGameTests`: count 185 -> 189; menu `recipeIndex` 125 -> 129 and `availableCount`
  182 -> 186 (the four new non-pooled recipes sort before `plate_copper`; the first cycled recipe
  `ammo_himars_single` and the backwards-cycle neighbour `plate_combine_steel` are unaffected).
- `CrateLoot` (crate2): lookup string `battery_pack_lead` -> `battery_pack_battery_lead`, the id
  the flattening actually registers (crates1 notes asked for this reconciliation; the METAL crate
  now rolls the lead pack at its original weight 10).
- No anvil test counts changed (none are affected).

## Behaviour notes / deviations

- Fresh-stack charge: the original pack (unlike `ItemBattery`) initialises an untagged stack to
  **0**, not full — kept exactly, including the two quirks that follow from the original code:
  untagged `dischargeBattery` writes 0, and the tooltip displays full capacity for an untagged
  stack. Crafted packs therefore start empty and must be charged in a battery block/socket slot.
- Integration: packs implement the port `api.energy.IBatteryItem`, so all existing battery slots
  work unchanged — `BatteryEntity` charge/discharge slots (`chargeTEFromItems` /
  `chargeItemsFromTE`), `BatterySocketEntity` (capacity and both rates from the inserted pack,
  `canPlaceItem` accepts only `IBatteryItem`), and hydrotreater-style `chargeFromBattery` slots.
  Tested directly against the battery block entity and the socket entity.
- Renderer: the original `ItemRenderBatteryPack` drew the `battery.obj` OBJ (`Battery` /
  `Capacitor` groups) with the per-variant atlas texture. The port item model is the flat
  `item/generated` sprite using that same byte-identical texture, like the other battery items;
  an OBJ item renderer is not ported and the client look is unverified (dedicated-server tests).
- The original creative tab (`controlTab`) has no 1.20.1 equivalent here; packs go to
  `TOOLS_AND_UTILITIES`, the same tab the batteries slice uses for its battery items.

## Tests (10, batch `batt1`, template `empty`)

1. `registrationsMatchOriginalMetaOrder` — 12 ids in meta order, variant/texture/max-stack-1,
   description ids, registry presence, no collision with the `capacitor_copper` block item.
2. `capacitiesAndRatesMatchOriginal` — the full capacity/charge/discharge table via `IBatteryItem`.
3. `freshPackIsEmptyUntilCharged` — fresh = 0 with tag initialised to 0, charge/discharge/setCharge,
   untagged-charge and untagged-discharge quirks.
4. `emptyAndFullHelpersAndTooltip` — `makeEmptyBattery`/`makeFullBattery`, `IBatteryItem.emptyBattery`,
   24 creative stacks (empty/full pairs), original 5-line tooltip, bar hidden when full.
5. `batteryMachineDischargesAndChargesPack` — real `machine_battery` block entity: lithium pack
   discharges 10,000 HE/t into the buffer and charges back from it; empty pack contributes nothing.
6. `batterySocketUsesPackCapacityAndRates` — socket max/power and receiver/provider speeds from a
   lithium pack in input/output modes, `setPower` writes the pack, spark capacitor buffer mode.
7. `craftingRecipesMatchOriginalPatterns` — both shaped recipes match/inspect a real 3x3 grid
   (plates, block column, polymer sides) and reject a swapped centre/corner.
8. `chemPlantBatteryRecipesKeepOriginalValues` — lead/lithium/sodium inputs, fluids, duration,
   power, outputs; schrabidium/quantum still skipped and absent.
9. `assemblyCapacitorAndTeleporterRecipesKeepOriginalValues` — gold/tantalum/bismuth capacitors and
   the teleporter with exact counts/values; niobium/spark assembly recipes absent.
10. `assetsExistAndTexturesMatchOriginal` — item models reference the right texture, and each
    texture's SHA-256 equals the 1.7.10 original's.

## Verification

Command (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 2134 required tests passed :)` and `BUILD SUCCESSFUL in 7m 25s` — the 2124
pre-existing tests (with the count updates above) plus these 10. No known-flake test failed, so
no re-run was needed. Tail saved in `TEST_OUTPUT.txt`. No commit was created.
