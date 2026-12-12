# Item pass: missing material and component items

Audit of the 1.7.10 item registries against the 1.20.1 port, limited to plain material and
component items. The original sources were scanned entry by entry: every `setUnlocalizedName` in
`com/hbm/items/ModItems.java` (1,791 explicit ids), the `Mats`/`MaterialShapes` autogen tables, the
texture folder (`src/main/resources/assets/hbm/textures/items`, 2,560 PNGs) and the original
`en_US.lang`. A candidate had to satisfy all of these:

1. an explicit 1.7.10 registration with its own PNG whose name equals the registry id;
2. a `new Item()` initializer with no metadata, container, durability, fuel or right-click code;
3. an original English `item.<id>.name` entry;
4. no item, model or texture with that id in the port.

1,463 explicit ids have a texture, 1,147 of those are absent from the port, and 347 of the absent
ones are plain `Item`. The material/component families selected here contribute **161** items; the
other 186 plain items are out of scope (missiles, warheads, fluid containers, batteries, catalysts,
upgrades, syringes, pages, seeds and similar).

## Result

| Area | Result |
|---|---|
| Items added | **161** plain items, one `DeferredRegister` entry each |
| Textures | 161 original 1.7.10 PNGs copied to `assets/hbm/textures/item/<id>.png` |
| Models | 161 `item/generated` JSONs pointing at `hbm:item/<id>` |
| Lang | 10 fragment files in `merge/items/lang_<code>.json`, 161 keys each |
| Recipes | 6 `minecraft:smelting` dust-to-ingot recipes copied from `SmeltingRecipes` |
| Tags | none (see Deviations) |
| Game tests | 5 new tests; all 805 tests pass |
| Families | billets 18, blades 2, coils 1, crystals 26, dust 1, fragments 8, flywheels 1, ingots 22, molds 1, motors 2, neutron reflectors 1, nuggets 12, pipes 1, pistons 1, plates 8, powders 50, spheres 1, tanks 3, thermoelectric parts 1, turbine parts 1 |

## Registration for the merge

`MissingItemsRegistration` lives in `src/main/java/com/hbm/port/material/missing` and is
auto-wired through its nested `@Mod.EventBusSubscriber` (`FMLConstructModEvent`), so it already
registers when HbmPort does not call it. `HbmPort.java` was **not** edited. When the merge wants
the explicit call next to the other slices, add this line to the `HbmPort` constructor:

```java
MissingItemsRegistration.register(modBus);
```

with `import com.hbm.port.material.missing.MissingItemsRegistration;`. The `registered` guard makes
the call idempotent, so the automatic and explicit paths cannot double-register.

## Build and test

Command, run from `port-1.20.1` after deleting `run/world`:

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result (tail saved in `merge/items/TEST_OUTPUT.txt`):

```
[23:52:40] [Server thread/INFO] [minecraft/GameTestServer]: ========= 805 GAME TESTS COMPLETE ======================
[23:52:40] [Server thread/INFO] [minecraft/GameTestServer]: All 805 required tests passed :)
BUILD SUCCESSFUL in 1m 21s
```

## Full added-id table

All ids below are new registry entries in the `hbm` namespace; each uses its original texture and
its original English name. Stack size is 64 for every entry, as in the 1.7.10 registrations.

### Billets (18)

| registry id | original English name |
|---|---|
| `billet_actinium` | Actinium-227 Billet |
| `billet_americium_fuel` | Americium Fuel Billet |
| `billet_au198` | Gold-198 Billet |
| `billet_hes` | Highly Enriched Schrabidium Fuel Billet |
| `billet_les` | Low Enriched Schrabidium Fuel Billet |
| `billet_neptunium_fuel` | Neptunium Fuel Billet |
| `billet_pb209` | Lead-209 Billet |
| `billet_po210be` | Po210Be Billet |
| `billet_pu238be` | Pu238Be Billet |
| `billet_ra226be` | Ra226Be Billet |
| `billet_schrabidium_fuel` | Schrabidium Fuel Billet |
| `billet_silicon` | Silicon Wafer |
| `billet_solinium` | Solinium Billet |
| `billet_uzh` | Uranium Zirconium Hydride Billet |
| `billet_yharonite` | Yharonite Billet |
| `billet_zfb_am_mix` | Reactor Grade Americium ZFB Billet |
| `billet_zfb_bismuth` | Bismuth ZFB Billet |
| `billet_zfb_pu241` | Pu-241 ZFB Billet |

### Blades (2)

| registry id | original English name |
|---|---|
| `blade_titanium` | Titanium Blade |
| `blade_tungsten` | Tungsten Reinforced Blade |

### Coils (1)

| registry id | original English name |
|---|---|
| `coil_magnetized_tungsten` | 4000K High Temperature Super Conducting Coil |

### Crystals (26)

| registry id | original English name |
|---|---|
| `crystal_aluminium` | Aluminium Crystals |
| `crystal_beryllium` | Beryllium Crystals |
| `crystal_cinnebar` | Cinnabar Crystals |
| `crystal_coal` | Coal Crystals |
| `crystal_cobalt` | Cobalt Crystals |
| `crystal_copper` | Copper Crystals |
| `crystal_diamond` | Diamond Crystals |
| `crystal_fluorite` | Fluorite Crystals |
| `crystal_gold` | Gold Crystals |
| `crystal_iron` | Iron Crystals |
| `crystal_lapis` | Lapis Crystals |
| `crystal_lead` | Lead Crystals |
| `crystal_lithium` | Lithium Crystals |
| `crystal_niter` | Niter Crystals |
| `crystal_osmiridium` | Osmiridium Crystals |
| `crystal_phosphorus` | Phosphorus Crystals |
| `crystal_plutonium` | Plutonium Crystals |
| `crystal_rare` | Rare Earth Crystals |
| `crystal_redstone` | Redstone Crystals |
| `crystal_starmetal` | Starmetal Crystals |
| `crystal_sulfur` | Sulfur Crystals |
| `crystal_thorium` | Thorium Crystals |
| `crystal_titanium` | Titanium Crystals |
| `crystal_trixite` | Trixite Crystals |
| `crystal_tungsten` | Tungsten Crystals |
| `crystal_uranium` | Uranium Crystals |

### Dust (1)

| registry id | original English name |
|---|---|
| `dust_tiny` | Tiny Pile of Dust |

### Fragments (8)

| registry id | original English name |
|---|---|
| `fragment_actinium` | Actinium-227 Fragment |
| `fragment_boron` | Boron Fragment |
| `fragment_cerium` | Cerium Fragment |
| `fragment_cobalt` | Cobalt Fragment |
| `fragment_lanthanium` | Lanthanium Fragment |
| `fragment_meteorite` | Meteorite Fragment |
| `fragment_neodymium` | Neodymium Fragment |
| `fragment_niobium` | Niobium Fragment |

### Flywheels (1)

| registry id | original English name |
|---|---|
| `flywheel_beryllium` | Beryllium Flywheel |

### Ingots (22)

| registry id | original English name |
|---|---|
| `ingot_americium_fuel` | Ingot of Americium Fuel |
| `ingot_arsenic_bronze` | Arsenic Bronze Ingot |
| `ingot_au198` | Gold-198 Ingot |
| `ingot_boron` | Boron Ingot |
| `ingot_bscco` | BSCCO Ingot |
| `ingot_cadmium` | Cadmium Ingot |
| `ingot_calcium` | Calcium Ingot |
| `ingot_cdalloy` | Cadmium Steel Ingot |
| `ingot_cft` | Crystalline Fullerite |
| `ingot_graphite` | Graphite Ingot |
| `ingot_gunmetal` | Gunmetal Ingot |
| `ingot_hes` | Highly Enriched Schrabidium Fuel Ingot |
| `ingot_les` | Low Enriched Schrabidium Fuel Ingot |
| `ingot_magnetized_tungsten` | Magnetized Tungsten Ingot |
| `ingot_mud` | Solid Mud Brick |
| `ingot_neptunium_fuel` | Neptunium Fuel Ingot |
| `ingot_pb209` | Lead-209 Ingot |
| `ingot_phosphorus` | Bar of White Phosphorus |
| `ingot_schrabidium_fuel` | Ingot of Schrabidium Fuel |
| `ingot_silicon` | Silicon Boule |
| `ingot_solinium` | Solinium Ingot |
| `ingot_tungsten_carbide` | Tungsten Carbide Ingot |

### Molds (1)

| registry id | original English name |
|---|---|
| `mold_base` | Blank Foundry Mold |

### Motors (2)

| registry id | original English name |
|---|---|
| `motor_bismuth` | Bismuth Motor |
| `motor_desh` | Desh Motor |

### Neutron reflectors (1)

| registry id | original English name |
|---|---|
| `neutron_reflector` | Neutron Reflector |

### Nuggets (12)

| registry id | original English name |
|---|---|
| `nugget_actinium` | Actinium-227 Nugget |
| `nugget_americium_fuel` | Americium Fuel Nugget |
| `nugget_arsenic` | Arsenic Nugget |
| `nugget_au198` | Gold-198 Nugget |
| `nugget_hes` | Highly Enriched Schrabidium Fuel Nugget |
| `nugget_les` | Low Enriched Schrabidium Fuel Nugget |
| `nugget_mercury_tiny` | Tiny Drop of Mercury |
| `nugget_neptunium_fuel` | Neptunium Fuel Nugget |
| `nugget_pb209` | Lead-209 Nugget |
| `nugget_schrabidium_fuel` | Nugget of Schrabidium Fuel |
| `nugget_silicon` | Silicon Nugget |
| `nugget_solinium` | Solinium Nugget |

### Pipes (1)

| registry id | original English name |
|---|---|
| `pipes_steel` | Steel Pipes |

### Pistons (1)

| registry id | original English name |
|---|---|
| `piston_selenium` | Combustion Engine Piston |

### Plates (8)

| registry id | original English name |
|---|---|
| `plate_combine_steel` | CMB Steel Plate |
| `plate_dalekanium` | Angry Metal |
| `plate_desh` | Desh Compound Plate |
| `plate_dineutronium` | Dineutronium Compound Plate |
| `plate_dura_steel` | High-Speed Steel Plate |
| `plate_gunmetal` | Gunmetal Plate |
| `plate_kevlar` | Kevlar Sheet |
| `plate_mixed` | Mixed Plate |

### Powders (50)

| registry id | original English name |
|---|---|
| `powder_actinium_tiny` | Tiny Pile of Actinium Powder |
| `powder_at209` | Astatine-209 Powder |
| `powder_au198` | Gold-198 Powder |
| `powder_balefire` | Thermonuclear Ashes |
| `powder_borax` | Borax |
| `powder_boron_tiny` | Tiny Pile of Boron Powder |
| `powder_cadmium` | Cadmium Powder |
| `powder_calcium` | Calcium Powder |
| `powder_cerium_tiny` | Tiny Pile of Cerium Powder |
| `powder_chlorocalcite` | Chlorocalcite |
| `powder_chlorophyte` | Chlorophyte Powder |
| `powder_co60` | Cobalt-60 Powder |
| `powder_combine_steel` | CMB Steel Powder |
| `powder_cs137` | Caesium-137 Powder |
| `powder_cs137_tiny` | Tiny Pile of Caesium-137 Powder |
| `powder_desh` | Desh Powder |
| `powder_desh_mix` | Desh Blend |
| `powder_desh_ready` | DeshReady™ Blend |
| `powder_diamond` | Diamond Powder |
| `powder_emerald` | Emerald Powder |
| `powder_i131` | Iodine-131 Powder |
| `powder_i131_tiny` | Tiny Pile of Iodine-131 Powder |
| `powder_impure_osmiridium` | Impure Osmiridium Powder |
| `powder_iron` | Iron Powder |
| `powder_lanthanium_tiny` | Tiny Pile of Lanthanium Powder |
| `powder_lapis` | Lapis Lazuli Powder |
| `powder_limestone` | Limestone Powder |
| `powder_lithium` | Lithium Powder |
| `powder_lithium_tiny` | Tiny Pile of Lithium Powder |
| `powder_magic` | Pulverized Enchantment |
| `powder_magnetized_tungsten` | Magnetized Tungsten Powder |
| `powder_meteorite` | Meteorite Powder |
| `powder_meteorite_tiny` | Tiny Pile of Meteorite Powder |
| `powder_molysite` | Molysite |
| `powder_neodymium_tiny` | Tiny Pile of Neodymium Powder |
| `powder_niobium_tiny` | Tiny Pile of Niobium Powder |
| `powder_nitan_mix` | Nitanium Blend |
| `powder_paleogenite` | Paleogenite Powder |
| `powder_paleogenite_tiny` | Tiny Pile of Paleogenite Powder |
| `powder_quartz` | Quartz Powder |
| `powder_semtex_mix` | Semtex Blend |
| `powder_sodium` | Sodium |
| `powder_spark_mix` | Spark Blend |
| `powder_sr90` | Strontium-90 Powder |
| `powder_sr90_tiny` | Tiny Pile of Strontium-90 Powder |
| `powder_steel_tiny` | Tiny Pile of Steel Powder |
| `powder_tcalloy` | Technetium Steel Powder |
| `powder_tektite` | Tektite Powder |
| `powder_xe135` | Xenon-135 Powder |
| `powder_xe135_tiny` | Tiny Pile of Xenon-135 Powder |

### Spheres (1)

| registry id | original English name |
|---|---|
| `sphere_steel` | Steel Sphere |

### Tanks (3)

| registry id | original English name |
|---|---|
| `fuel_tank_small` | Small Fuel Tank |
| `fuel_tank_medium` | Medium Fuel Tank |
| `fuel_tank_large` | Large Fuel Tank |

### Thermoelectric parts (1)

| registry id | original English name |
|---|---|
| `thermo_element` | Thermoelectric Element |

### Turbine parts (1)

| registry id | original English name |
|---|---|
| `turbine_tungsten` | Reinforced Turbofan Blades |

## Smelting recipes

Original `SmeltingRecipes` has a dust-to-ingot furnace entry for each of these, and the source and
result both exist in the port after this pass:

| recipe id | input | output |
|---|---|---|
| `ingot_cadmium_from_powder_cadmium` | `powder_cadmium` | `ingot_cadmium` |
| `ingot_calcium_from_powder_calcium` | `powder_calcium` | `ingot_calcium` |
| `ingot_magnetized_tungsten_from_powder_magnetized_tungsten` | `powder_magnetized_tungsten` | `ingot_magnetized_tungsten` |
| `ingot_tcalloy_from_powder_tcalloy` | `powder_tcalloy` | `ingot_tcalloy` (already registered by the foundry slice) |
| `ingot_sr90_from_powder_sr90` | `powder_sr90` | `ingot_sr90` (already registered by NuclearMaterials) |
| `ingot_au198_from_powder_au198` | `powder_au198` | `ingot_au198` |

All six are `minecraft:smelting`, 200 ticks, experience 1.0, exactly like the original
`GameRegistry.addSmelting(powder, ingot, 1.0F)` calls and the existing port recipes. No blasting
recipes exist in the port, so none were invented. `powder_boron -> ingot_boron` was skipped: the
original `powder_boron` is not a plain `Item` and was not added.

## Language

`merge/items/lang_<code>.json` holds `item.hbm.<id>` for the ten port locales. Values are the
original `item.<id>.name` lines; `en_US` is used only where a locale has no line. Fallback counts:
en_US 0, de_DE 8, fr_FR 110, it_IT 6, ja_JP 0, pl_PL 14, pt_BR 0, ru_RU 0, uk_UA 0, zh_CN 0.

## Skipped entries and reasons

| Category | Count | Reason |
|---|---:|---|
| Explicit ids without an original texture | 328 | no PNG to copy, so no exact texture mapping |
| Explicit ids already present in the port | 316 | id, model or texture already registered |
| Non-plain `Item` subclasses | 800 | `ItemCustomLore`, `ItemEnumMulti`, `ItemStamp`, `ItemToolAbility`, `ItemGunBase`, `ItemArmor`, `ItemMachineUpgrade`, `ItemSyringe`, `ItemModBucket`, `ItemPill`, ... carry tooltips, metadata, durability, energy, containers or other behaviour |
| Plain items outside the requested families | 186 | missile fins/thrusters/warheads, fluid cells/cans/bottles, batteries, catalysts, RBMK pellets, seeds, scrap, debris, pages and similar |
| Armour plating components | 6 | `plate_armor_*` are tied to unported armour sets and the brief excludes armour |
| Autogen metadata shapes | - | 1.7.10 packed `plate_cast`, `shell`, `wire_fine`, `wire_dense`, `bolt`, `dust`, `tiny` and the block forms into metadata items; their per-material forms are already expanded by the earlier `PartsRegistration`, `Parts2Registration`, `NuclearMaterials` and `ExtraMaterialsRegistration` slices |
| Metals whose original id is `ItemCustomLore` | 12 | e.g. `ingot_arsenic`, `ingot_desh`, `ingot_combine_steel`, `ingot_euphemium`, `ingot_dineutronium`, `gem_*`: the material exists but the original class is not a plain `Item`, so they were left to a later behaviour pass |
| Tags | 0 added | no added material has an existing equivalent tag file under `data/forge/tags/items`; inventing `ingots/<new>`, `dusts/<new>` etc. is forbidden by the brief |
| Crafting conversions (ingot <-> nugget/billet) | 0 added | the brief limits recipes to the smelting/blasting rule above |

## Deviations and notes

* **Tags:** no new tag files and no values added to existing tags. The representative-tag test
  therefore checks the nearest existing family tag, `forge:nuggets/mercury` (already present and
  already served by the earlier `MiscMaterials` slice), and asserts that none of the new ids is
  pulled into it, documenting that this pass invents nothing.
* **Creative tab:** every item goes to `CreativeModeTabs.INGREDIENTS`, the port's closest
  equivalent of the original parts tab. Three originals sat in `MainRegistry.controlTab`
  (`mold_base`, `piston_selenium`, `thermo_element`); the port has no control tab, so they use the
  ingredients tab too.
* **`nugget_mercury_tiny`:** the original has both the autogen mercury nugget (`nugget_mercury`,
  already ported) and this legacy plain "Tiny Drop of Mercury"; both are exact items, so the tiny
  one is added without touching the existing tag.
* **One existing test updated:** registering the SILEX output powders, dust and nuggets makes more
  of the enumerated SILEX table resolve at runtime. `SilexGameTests.recipeTableAccountsForEveryOriginalEntry`
  hard-coded the old coverage (9 active / 286 skipped); it now asserts 28 active / 267 skipped and
  the entry list of 28, preserving the test's purpose. No other existing test was modified, and
  `MaterialGameTests.java`, `HbmPort.java`, the lang JSONs and the 1.7.10 sources are untouched.
* **Naming:** registry id == original `setTextureName` == PNG name for all 161 entries; no
  `_alt`-textured or remapped items were selected.
* The five new tests are `itemsUseOriginalTextureAndStackSize`, `creativeTabContainsEveryItem`,
  `representativeTagMembership`, `originalDustToIngotSmelting` and
  `familyCountTableMatchesOriginal`.

## Files

* `port-1.20.1/src/main/java/com/hbm/port/material/missing/MissingItemsRegistration.java`
* `port-1.20.1/src/main/java/com/hbm/port/material/missing/MissingItemsGameTests.java`
* `port-1.20.1/src/main/resources/assets/hbm/textures/item/<id>.png` (161)
* `port-1.20.1/src/main/resources/assets/hbm/models/item/<id>.json` (161)
* `port-1.20.1/src/main/resources/data/hbm/recipes/ingot_*_from_powder_*.json` (6)
* `merge/items/lang_<code>.json` (10)
* `merge/items/TEST_OUTPUT.txt`, `merge/items/NOTES.md`
* `port-1.20.1/src/main/java/com/hbm/port/machine/silex/SilexGameTests.java` (coverage count only)
