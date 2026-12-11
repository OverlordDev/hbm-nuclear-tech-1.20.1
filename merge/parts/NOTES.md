# Parts chain port (fine/dense wires, coils, ring coil, motor)

Slice: 1.7.10 `com.hbm.items.ModItems` wire/coil/motor items plus their `CraftingManager` recipes.
Target: Forge 47.4.29 / MC 1.20.1, package `com.hbm.port.material.parts`. No blocks, machines, fluids or TESRs
were added.

## Files

Java (new package `port-1.20.1/src/main/java/com/hbm/port/material/parts/`):

- `WireMaterial.java` – the ported subset of the 1.7.10 `Mats` materials that had `MaterialShapes.WIRE` /
  `DENSEWIRE` autogen, with the original `solidColorLight` / `solidColorDark` / `moltenColor` values and the
  sprite/tint decision per shape.
- `PartsRegistration.java` – 14 item registrations, Forge tags-backed lookups, `tint(ItemStack, int)`,
  creative entries and `register(IEventBus)`.
- `PartsClient.java` – client-only `RegisterColorHandlersEvent.Item` hook using `PartsRegistration::tint`.
- `PartsGameTests.java` – 5 game tests.

Resources (all new files):

- `assets/hbm/models/item/wire_{fine,dense}_<material>.json`, `coil_*.json`, `motor.json`.
- `assets/hbm/textures/item/` – 4 shipped 1.7.10 wire overrides copied verbatim
  (`wire_copper`, `wire_red_copper`, `wire_aluminium`, `wire_tungsten`), 6 baked sprites
  (`wire_fine_steel`, `wire_fine_lead`, `wire_dense_copper`, `wire_dense_red_copper`,
  `wire_dense_tungsten`, `wire_dense_titanium`) and the four component textures
  (`coil_copper`, `coil_copper_torus`, `coil_tungsten`, `motor`).
- `data/forge/tags/items/wires/fine.json`, `wires/dense.json` and per-material tags
  `wires/{fine,dense}/<suffix>.json`.
- `data/hbm/recipes/`: `coil_copper_from_{iron,steel}_ingot`, `coil_tungsten_from_{iron,steel}_ingot`,
  `coil_copper_torus_from_steel_plate`, `motor_from_steel_plate`,
  `ingot_{copper,red_copper,aluminium,tungsten}_from_wire_fine`.
- `merge/parts/lang_<code>.json` for all 10 locales (14 keys each).
- `merge/parts/TEST_OUTPUT.txt`, this file, and `merge/parts/generate_parts_assets.py` (the generator used for
  textures/models/tags/recipes/lang; rerun from the worktree root).

## Materials and item naming

1.7.10 used one metadata item per shape (`wire_fine`, `wire_dense`) and one plain item for each component.
The port follows the existing `<shape>_<material>` convention and registers one item per material/shape:

| material   | original name / tag suffix | fine wire            | dense wire            |
|------------|----------------------------|----------------------|-----------------------|
| copper     | Copper / `copper`          | `wire_fine_copper`   | `wire_dense_copper`   |
| red copper | Mingrade / `mingrade`      | `wire_fine_red_copper` | `wire_dense_red_copper` |
| steel      | Steel / `steel`            | `wire_fine_steel`    | –                     |
| lead       | Lead / `lead`              | `wire_fine_lead`     | –                     |
| aluminium  | Aluminum / `aluminum`      | `wire_fine_aluminium`| –                     |
| tungsten   | Tungsten / `tungsten`      | `wire_fine_tungsten` | `wire_dense_tungsten` |
| titanium   | Titanium / `titanium`      | –                    | `wire_dense_titanium` |

This is exactly the intersection of the ported materials with the original `autogen` set. Beryllium, cobalt,
uranium/thorium/plutonium etc. had no wire autogen in `Mats`, so no wire item exists for them. Gold, carbon,
schrabidium and magnetized tungsten had wire autogen but are not ported yet. The suffix follows the port's
existing material naming (`red_copper` item, `mingrade` tag; `aluminium` item, `aluminum` tag).

Components: `coil_copper`, `coil_copper_torus`, `coil_tungsten`, `motor`. All 14 items use the default stack
size of 64, like the 1.7.10 `new Item()` instances. Creative entries go to the ingredients tab because the
port has no parts tab yet.

## Wires: textures and tint (closest-to-original approach)

In 1.7.10 `ItemAutogen` did two things for a wire:

1. if a material had a shipped override (`aot(...)`), it used that full-colour sprite and returned white from
   `getColorFromItemStack` (no tint);
2. otherwise it generated a sprite with
   `RGBMutatorInterpolatedComponentRemap(0xFFFFFF, 0x505050, solidColorLight, solidColorDark)` and multiplied
   the layer by `moltenColor` in `getColorFromItemStack`.

A 1.20.1 `ItemColor` is a single multiplier per layer and cannot reproduce the two-tone remap (the dark end is
a chosen colour, not a darkening of the light one). The port therefore bakes the same remap once into the six
affected sprites (`generate_parts_assets.py`, Java-compatible per-channel interpolation and `& 0xFF`
truncation) and applies `moltenColor` at runtime through `PartsRegistration.tint`. That is the original two-stage
pipeline, only with the first stage moved from texture-load time to build time. The four shipped overrides are
copied unchanged and, as in `ItemAutogen`, return `0xFFFFFF` (untinted).

Consequence for tests/API: `WireMaterial` exposes `solidColorLight()`, `solidColorDark()` and `moltenColor()`,
and `PartsRegistration.tint(stack, layer)` returns the value `ItemAutogen` would have returned: `moltenColor`
for the baked/grey sprites and white for the overrides. `PartsGameTests.wireColours` pins all three colours per
material; `wireItemsAndTags` pins the resulting tint.

## Tags

Original ore dictionary names were `wireFine<Material>` / `wireDense<Material>` (plus the generic
`wireFine` / `wireDense` used by molds). Since 1.20.1 tags are lower-case and slash-separated, the port uses:

- `forge:wires/fine` – all 6 fine wires, `forge:wires/dense` – all 4 dense wires (shape tags);
- `forge:wires/fine/<suffix>` and `forge:wires/dense/<suffix>` – the per-material equivalent
  (`copper`, `mingrade`, `steel`, `lead`, `aluminum`, `tungsten`, `titanium`).

Recipes reference the per-material tags so other mods can substitute wires.

## Recipes (all from `main/CraftingManager.java`)

| port recipe id | original | pattern | result |
|---|---|---|---|
| `coil_copper_from_iron_ingot` | line 163 loop, `ingotIron` | `WWW/WIW/WWW`, W = red copper fine wire, I = iron ingot | 1 copper coil |
| `coil_copper_from_steel_ingot` | line 163 loop, `ingotSteel` | same with steel ingot | 1 copper coil |
| `coil_tungsten_from_iron_ingot` | line 166 loop, `ingotIron` | `WWW/WIW/WWW`, W = tungsten fine wire | 1 tungsten coil |
| `coil_tungsten_from_steel_ingot` | line 166 loop, `ingotSteel` | same with steel ingot | 1 tungsten coil |
| `coil_copper_torus_from_steel_plate` | line 169 loop (`STEEL.plate()`) | ` C /CPC/ C `, C = copper coil, P = steel plate | 2 ring coils |
| `motor_from_steel_plate` | line 174 | ` R /ICI/ T `, R = red copper wire, I = steel plate, C = copper coil, T = ring coil | 2 motors |
| `ingot_<metal>_from_wire_fine` | lines 139-142 | `###/###/###` of the matching fine wire | 1 ingot |

Omitted deliberately, because the ingredient does not exist in the port:

- the iron-plate variants of `coil_copper_torus` (line 169 loop over `IRON.plate()`) and of `motor` (line 173,
  pattern `ICI/ITI`): there is no iron plate item or `forge:plates/iron` value in the port (`plate_steel` is
  the only ported plate used here);
- `coil_gold`, `coil_gold_torus`, `coil_magnetized_tungsten`, `motor_desh`, `motor_bismuth` and the wire→ingot
  recipes for gold/schrabidium/magnetized tungsten/carbon: those materials are not ported;
- machine recipes that merely consume coils/motors (electric furnace, wood burner, pylons, ...) belong to the
  machine slices, not to the parts chain.

**Wire production is not ported.** In the original the press WIRE stamp makes 8 fine wires from one ingot
(`inventory/recipes/PressRecipes.java:91-92`) and the anvil tier-4 construction recipe does the same
(`inventory/recipes/anvil/AnvilRecipes.java:153-154`). The press exists in the port, but only FLAT and PLATE
stamps were ported (`HbmStamps`); `ItemStamp.StampType.WIRE` is present but no `stamp_*_wire` item exists, so
the recipe would be unreachable. The anvil also exists, but the original wire construction recipe requires tier
4 (nuclear anvil); only iron/lead (tier 1) and steel (tier 2) anvils are ported, so that recipe is equally
unreachable. Per the slice rules the wires are creative-only for production and no dead machine recipe was
added. The 3x3 compression recipes above were ported because they are ordinary crafting-table recipes whose
ingredients all exist.

## Lang

`merge/parts/lang_<code>.json` contains the 14 item keys for `de_de, en_us, fr_fr, it_it, ja_jp, pl_pl, pt_br,
ru_ru, uk_ua, zh_cn`. Values are the original `item.wire_fine.name` / `item.wire_dense.name` formats applied to
the original `hbmmat.*` material names (e.g. en_US `Copper Wire`, `Dense Minecraft Grade Copper Wire`), and the
original coil/motor names. Per key, a locale that has no original entry falls back to the en_US value: for
example fr_FR/ja_JP/pl_PL have no wire format strings, so those three use the en_US composed names rather than
mixing an English format with a translated material name. Missing material names fall back to the en_US
material name (fr_FR has no `hbmmat.*` entries). Italian keeps `Rame Wire` because the 1.7.10 it_IT file itself
has the English `%s Wire` format with the Italian material name.

Deviation from the task text: it listed `item.coil_tungsten.name=Tungsten Coil`, but the original `en_US.lang`
(and every other locale) says `Heating Coil` / `Heizspirale` / `Нагревательный элемент`. As instructed, the
original values were used.

## Registration

`PartsRegistration.register(IEventBus)` is the requested entry point and is idempotent. Because `HbmPort.java`
must not be edited, the class is also a `@Mod.EventBusSubscriber(bus = MOD)` and registers itself from
`FMLConstructModEvent`, which Forge dispatches inside the mod's construction transition with the mod bus bound
(`ModContainer.buildTransitionHandler`). If `PartsRegistration.register(modBus)` is added to `HbmPort` later, the
guard makes the second call a no-op. No other file outside the feature was touched.

## Tests

5 new game tests (231 existing + 5 = 236):

- `wireItemsAndTags` – every fine/dense item is registered under `hbm:<shape>_<material>`, has stack size 64,
  is in the generic shape tag and its per-material tag, and returns the expected tint; component items exist
  with stack size 64 (6 fine, 4 dense as in the original autogen).
- `wireColours` – the original light/dark/molten colour triplet for all 7 materials.
- `coilAndMotorRecipes` – the six coil/ring-coil/motor recipes produce the original counts (1/1/1/1/2/2),
  accept the expected wires/ingots/plates, and use each ingredient the original number of times (8 wires + 1
  ingot, 4 coils + 1 plate, 1 wire + 2 plates + 1 coil + 1 ring coil); the four 3x3 compression recipes give
  1 ingot from 9 wires.
- `recipeIngredientsResolve` – every non-empty ingredient of every new recipe resolves to at least one real
  item stack (drives the recipe manager and tag manager directly).
- `creativeEntries` – `PartsRegistration.creativeItems()` has exactly the 14 items and includes every wire and
  component (the same list the creative listener feeds to the ingredients tab).

Verification command (from `port-1.20.1`, after deleting `run/world`):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result tail in `TEST_OUTPUT.txt`: `All 236 required tests passed :)` and `BUILD SUCCESSFUL`.
