# parts2 — bolts, cast plates, shells, gold wires/coils and simple machine parts

Port slice for the second batch of 1.7.10 autogen parts. Everything lives in
`port-1.20.1/src/main/java/com/hbm/port/material/parts2` and the matching resources.
No original 1.7.10 source and no existing lang JSON was modified.

## Items (22)

Naming follows the existing parts chain `<shape>_<material>`: `bolt_steel`, `plate_cast_steel`,
`shell_steel`, `wire_fine_gold`. All items are plain `Item`s, stack size 64, ingredients creative tab
(the closest equivalent of the 1.7.10 parts tab).

| shape | items | original item |
|---|---|---|
| bolts | `bolt_tungsten`, `bolt_lead`, `bolt_steel` | `ModItems.bolt` (`ItemAutogen(BOLT).oun("boltntm")`) |
| cast plates | `plate_cast_iron`, `plate_cast_gold`, `plate_cast_titanium`, `plate_cast_copper`, `plate_cast_tungsten`, `plate_cast_aluminium`, `plate_cast_lead`, `plate_cast_steel` | `ModItems.plate_cast` (`ItemAutogen(CASTPLATE)`) |
| shells | `shell_titanium`, `shell_copper`, `shell_aluminium`, `shell_steel` | `ModItems.shell` (`ItemAutogen(SHELL).oun("shellntm")`) |
| gold wires | `wire_fine_gold`, `wire_dense_gold` | `ModItems.wire_fine` / `wire_dense`, MAT_GOLD |
| components | `coil_gold`, `coil_gold_torus`, `crt_display`, `centrifuge_element`, `turbine_titanium` | direct `ModItems` entries |

The item set is exactly the ported materials whose `NTMMaterial.autogen` contains the shape:

* `BOLT`: tungsten, lead, steel.
* `CASTPLATE`: iron, gold, titanium, copper, tungsten, aluminium, lead, steel.
* `SHELL`: titanium, copper, aluminium, steel (iron has no shell in 1.7.10 either).
* `WIRE`/`DENSEWIRE` for gold: both present.

The palette fields (`solidColorLight`, `solidColorDark`, `moltenColor`) are copied verbatim from
`Mats` and pinned by `Parts2GameTests.palettesAndTints`.

## Textures and tint

* Bolts use the shared `bolt.png`, cast plates the shared `plate_cast.png`, shells the shared
  `shell.png` — all copied from `assets/hbm/textures/items` in the original jar.
* `wire_fine_gold` uses the original `wire_gold.png` override texture and is untinted, exactly as
  `ItemAutogen` leaves override sprites white.
* `wire_dense_gold.png` is generated from the original `wire_dense.png` with the same
  `RGBMutatorInterpolatedComponentRemap(0xFFFFFF, 0x505050, 0xFFFF8B, 0xC26E00)` used by
  `ItemAutogen`, so it matches the other dense wire sprites; it is tinted with the gold
  `moltenColor` `0xE8D754`.
* `Parts2Client` registers one `ItemColor`; `Parts2Registration.tint` returns the material
  `moltenColor` for bolts, cast plates, shells and the dense gold wire, and white for the rest.
  This is the value `ItemAutogen.getColorFromItemStack` returned.
* `plate_cast_bismuth.png` is copied because the original `plate_cast` ships it, but no bismuth
  cast-plate item exists: `Mats.MAT_BISMUTH` has no `CASTPLATE` autogen entry, so the override is
  dead in 1.7.10 too.
* `shell_base.png` is unused by the original code; the shell item uses `shell.png`.

## Tags

* `forge:bolts` + `forge:bolts/{tungsten,lead,steel}`
* `forge:plates/cast` + `forge:plates/cast_{iron,gold,titanium,copper,tungsten,aluminum,lead,steel}`
* `forge:shells` + `forge:shells/{titanium,copper,aluminum,steel}` (the port mapping of the original
  `shell<Material>` ore dictionary entries; the brief did not specify a path, this is the consistent
  one)
* `forge:wires/fine/gold`, `forge:wires/dense/gold`, and the two general wire tags were extended.

Aluminium keeps the original `Aluminum` ore-dictionary spelling on tag paths, like every existing
port tag (`forge:ingots/aluminum`, `forge:plates/aluminum`), while the item id stays `_aluminium`.

## Recipes

Crafting recipes (all values from `CraftingManager` / `AssemblyMachineRecipes`):

| recipe | result | ingredients |
|---|---|---|
| `bolt_tungsten_from_ingots` | 16× `bolt_tungsten` | 2× `forge:ingots/tungsten` |
| `bolt_lead_from_ingots` | 16× `bolt_lead` | 2× `forge:ingots/lead` |
| `bolt_steel_from_ingots` | 16× `bolt_steel` | 2× `forge:ingots/steel` |
| `plate_cast_iron_from_steel_bolts` | 1× `plate_cast_iron` | 6× `forge:bolts/steel`, 3× `forge:plates/iron` |
| `coil_gold_from_iron_ingot` | 1× `coil_gold` | 8× `forge:wires/fine/gold`, 1× `forge:ingots/iron` |
| `coil_gold_from_steel_ingot` | 1× `coil_gold` | 8× `forge:wires/fine/gold`, 1× `forge:ingots/steel` |
| `coil_gold_torus_from_iron_plate` | 2× `coil_gold_torus` | 4× `coil_gold`, 1× `forge:plates/iron` |
| `coil_gold_torus_from_steel_plate` | 2× `coil_gold_torus` | 4× `coil_gold`, 1× `forge:plates/steel` |
| `gold_ingot_from_wire_fine` | 1× `minecraft:gold_ingot` | 9× `forge:wires/fine/gold` |
| `crt_display` | 4× `crt_display` | 1× `forge:dusts/aluminum`, 2× `forge:plates/steel`, 1× `forge:glass_panes`, 1× `circuit_vacuum_tube` |

Anvil production (machine already ported): 1 gold ingot → 8 `wire_fine_gold`, tier 4, registered in
`AnvilRecipes.registerMaterialConstruction`. This is the original `AnvilRecipes` wire loop for
MAT_GOLD; the shared `wire(...)` helper only resolves `parts` items, so the gold entry is added
explicitly.

### Production that stays absent, with the reason

* **Bolts via press**: 1.7.10 has no bolt stamp or bolt press recipe; bolts are the 2-ingot crafting
  recipe ported above.
* **Cast plates via foundry/anvil molds**: `ItemMold` shape 19 (`plate_cast`, CASTPLATE) and the anvil
  mold recipes are not ported; there is no other 1.7.10 producer. Only the iron cast plate has the
  original 3×3 crafting recipe.
* **Dense gold wire**: `ItemMold` shapes 20/21 (DENSEWIRE), the arc welder recipe (8 fine wires → 1
  dense wire) and the `hadron_coil_gold` recycling block are not ported; there is no other 1.7.10
  producer.
* **Shells**: only the foundry `shell` mold (shape 8) produced them; the foundry is not ported.
* **`centrifuge_element`**: assembly recipe needs 4 DURA plates; DURA is not ported. Creative-only.
* **`turbine_titanium`**: crafting recipe needs 8 `blade_titanium`; that item is not ported.
  Creative-only.
* **Bismuth / red copper / beryllium / cobalt cast plates, iron bolt, red-copper bolt, bismuth bolt,
  iron/lead shells**: no such autogen entries in 1.7.10, so the items and any recipe output stay
  absent. `Parts2GameTests.documentedAbsentContentStaysAbsent` enforces this.

## Registration

`Parts2Registration.register(IEventBus)` is idempotent and follows the other slices. Because the
slice must be testable without editing `HbmPort.java`, `Parts2Bootstrap` is an
`@Mod.EventBusSubscriber` whose static initializer calls `register(...)` while Forge injects the
automatic subscribers (before the registry events). If the integrator adds the normal
`Parts2Registration.register(modBus)` call to `HbmPort`, the guard turns it into a no-op. No
existing `HbmPort` line was touched.

## Lang

`merge/parts2/lang_<code>.json` contains 22 keys for each of the 10 port locales. Values are composed
from the original `.lang` files:

* bolts: `item.boltntm.name` + `hbmmat.<material>`
* cast plates: `item.plate_cast.name` + `hbmmat.<material>`
* shells: `item.shellntm.name` + `hbmmat.<material>`
* wires: `item.wire_fine.name` / `item.wire_dense.name` + `hbmmat.gold`
* components: the direct `item.<name>.name` value

A locale falls back to en_US only for a missing pattern or material name (fr_FR has no `hbmmat.*`
keys at all, so its composed bolt/plate/shell/wire names are English). Leading/trailing spaces of the
original direct values are trimmed (`item.crt_display.name` starts with a space in en_US). The JSON
files are UTF-8, 2-space indented, insertion ordered, like the existing port lang files.

## Tests

`Parts2GameTests` adds six game tests: `itemsAndTags`, `palettesAndTints`, `recipes`,
`anvilGoldWireRecipe`, `documentedAbsentContentStaysAbsent`, `creativeEntries`.

`AnvilRecipePortGameTests.TOTAL_CONSTRUCTION` was updated from 34 to 35 because the gold wire anvil
recipe is a new, original construction recipe; that existing count test would otherwise fail by
design.

Verification from `port-1.20.1` (run directory deleted first):

```
gradlew.bat build runGameTestServer --console=plain
324 GAME TESTS COMPLETE
All 324 required tests passed :)
BUILD SUCCESSFUL
```

The tail is in `TEST_OUTPUT.txt`.

## Deviations

1. Bolts, cast plates and shells use one shared grey sprite plus a runtime `moltenColor` tint instead
   of baking the original two-tone `RGBMutatorInterpolatedComponentRemap` into one sprite per
   material. The brief asked for the shared sprites tinted per material; the palette fields are
   still carried and tested, and the tint is the exact `ItemAutogen.getColorFromItemStack` value.
2. `plate_cast_bismuth` does not exist. The original ships the texture override but bismuth has no
   `CASTPLATE` autogen entry, so adding the item would invent content. The texture is copied and this
   is documented.
3. Shell forge tags (`forge:shells`, `forge:shells/<material>`) are a port invention: the brief only
   specified tag paths for bolts and cast plates, and the original used `shell<Material>` ore dict
   names. They follow the same scheme as the specified shapes.
4. `crt_display` drops the original leading space from its English name.
5. `AnvilRecipePortGameTests` (not `MaterialGameTests`) was adjusted for the new original anvil
   recipe, as described above.
