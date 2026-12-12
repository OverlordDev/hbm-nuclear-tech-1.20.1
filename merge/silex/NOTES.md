# SILEX / FEL port — notes, values and deviations

Slice packages: `com.hbm.port.machine.fel`, `com.hbm.port.machine.silex`.
Worktree: `port-1.20.1` (Minecraft 1.20.1 / Forge 47.4.29, Java 17).

## Files

| file | content |
| --- | --- |
| `fel/FelWavelength.java` | `EnumWavelengths` port: order, names, ranges, colours, `3^ordinal` power table |
| `fel/ItemFelCrystal.java` | `ItemFELCrystal` port (five crystals, stack size 1, original tooltip) |
| `fel/FelLayout.java` | dimensions `{2,0,4,2,1,1}`, offset 2, 63 cells, one back port, beam cells |
| `fel/FelBlock.java` / `FelPartBlock.java` / `FelPartEntity.java` | multiblock block, 62 invisible dummies, one `TileEntityProxyEnergy` dummy |
| `fel/FelEntity.java` | `TileEntityFEL` port: power, mode, beam, effects, fire, SILEX re-lasing, NBT |
| `fel/FelMenu.java` / `FelScreen.java` | `ContainerFEL` / `GUIFEL` (203 x 169, `gui_fel.png`) |
| `silex/SilexLayout.java` | dimensions `{2,0,1,1,1,1}`, offset 1, 27 cells, two lateral ports |
| `silex/SilexBlock.java` / `SilexPartBlock.java` / `SilexPartEntity.java` | multiblock block, 26 fluid-proxy dummies, beam destruction |
| `silex/SilexEntity.java` | `TileEntitySILEX` port: tank, buffer, load, process, queue, NBT |
| `silex/SilexKey.java` | item-or-fluid buffer key replacing `ComparableStack` + `fluid_icon` |
| `silex/SilexRecipes.java` | `SILEXRecipes` port: 40 enumerated entries, 255 documented RBMK entries, lookups |
| `silex/SilexMenu.java` / `SilexScreen.java` | `ContainerSILEX` / `GUISILEX` (176 x 222, `gui_silex.png`) |
| `silex/SilexRegistration.java` | blocks, items, block entities, menus, creative tabs |
| `silex/SilexModEvents.java` | self-registration while `HbmPort` is merge-owned |
| `silex/SilexClientEvents.java` | client screen registration |
| `fel/FelGameTests.java`, `silex/SilexGameTests.java` | 20 game tests (`template = "empty"`) |

Assets added: `textures/gui/machine/gui_fel.png`, `textures/gui/processing/gui_silex.png`,
`textures/item/laser_crystal_{co2,bismuth,cmb,dnt,digamma}.png` (+ the digamma `.mcmeta`),
blockstates/models for `machine_fel` and `machine_silex`, an air model for both `_part` blocks,
loot tables for both machine cores.

## FEL values (original)

* Buffer: `maxPower = 20,000,000` HE (`FelEntity.MAX_POWER`).
* Draw: `powerReq = 1,250` HE, scaled by `3^ordinal` while a non-NULL mode runs:
  NULL 0, IR 3,750, VISIBLE 11,250, UV 33,750, GAMMA 101,250, DRX 303,750.
  The draw is subtracted once per tick; if `isOn` and the buffer cannot pay, the buffer is voided
  (`power = 0`), exactly like the original.
* Mode: crystal in slot 1 while `isOn`, otherwise NULL. Non-crystal items give NULL.
* Beam: 24 blocks (`range = 24`), scan `i = 3..23` at `y + 1` along the facing. Non-occluding
  blocks and TNT handling, obstacle stop at the first occluding block, `distance = 24` when the
  ray stays clear, `distance = i` at an obstacle. `worldObj.rand.nextInt(5) == 0` together with
  `explosionResistance < 75` sets fire (never for DRX).
* SILEX interaction: at `i >= 5`, rotation equal or opposite, one SILEX per spacing; a mode
  difference re-lases the SILEX and clears `missingValidSilex`; a geometry/distance failure
  destroys the SILEX and drops one `machine_silex`.
* Entity effects: VISIBLE -> blindness `60*60*65536` and (fallthrough) fire 10 s; IR/UV -> fire
  10 s; GAMMA -> `Contaminate(CREATIVE, 25)`; DRX -> digamma (not ported, see below).
* Multiblock: 7 x 3 x 3, core on the bottom layer, 4 behind and 2 in front, 63 cells; one energy
  port at the back middle cell (`canConnect` only on that face).

## SILEX values (original)

* `PEROXIDE` tank: 16,000 mB (`maxFill = 16000`), identical tank capacity for the internal buffer.
* Slots: 0 input, 1 fluid identifier, 2/3 container in/out, 4 output, 5..10 queue (11 slots).
  No battery slot: the original tile implements only `IFluidStandardReceiverMK2`.
* `processTime = 100`; `progressSpeed = (int) 2^(mode - recipeStrength + 1) / 2`, i.e. 1 at the
  recipe's wavelength, 2/4/8 for stronger modes, 0 below it (and the gate blocks those).
* Tank -> buffer: 50 mB/tick for fluids that have a recipe (`UF6`, `PUF6`; DEATH is unported).
  The original has no fluid output: the machine only consumes PEROXIDE and produces items, so no
  sending tank exists (the tile is a plain `IFluidStandardReceiverMK2`).
* Item -> buffer: every 21st tick (`loadDelay` 0..20), `PEROXIDE` tank only, `recipe.fluidProduced`
  mB loaded per item and the same amount drained from the peroxide tank.
* One craft consumes `fluidConsumed` from the buffer; output picked by cumulative weight using
  `recipeIndex`, then `recipeIndex += 137` (`PRIME`). The output slot blocks new crafts.
* `dequeue()` moves the output into the first matching non-full queue slot, else the first empty
  one, exactly like the original.
* Mode is cleared at the end of every server tick; the FEL sets it again whenever it re-lases.

## Recipe table

Original entries: **295** = 13 base + 255 RBMK (51 x 5 damage states) + 24 waste + 3 extra.
Ported and active: **9** enumerated entries (plus 4 generated tiny-waste variants).

| # | input | produced / consumed | laser | outputs (weight) |
| --- | --- | --- | --- | --- |
| 1 | `ingot_uranium`, `powder_uranium` (forge:dusts/uranium), `UF6` | 900 / 100 | VISIBLE | `nugget_u235` (1), `nugget_u238` (11) |
| 2 | `ingot_pu_mix` | 900 / 100 | VISIBLE | `nugget_pu239` (6), `nugget_pu240` (3) |
| 3 | `ingot_am_mix` | 900 / 100 | VISIBLE | `nugget_am241` (3), `nugget_am242` (6) |
| 4 | `ingot_plutonium`, `powder_plutonium` (forge:dusts/plutonium), `PUF6` | 900 / 100 | VISIBLE | `nugget_pu238` (3), `nugget_pu239` (4), `nugget_pu240` (2) |
| 5 | `minecraft:lapis_lazuli` | 100 / 100 | IR | `sulfur` (4), `powder_aluminium` (3), `powder_cobalt` (3) |
| 6 | `nuclear_waste_long_uranium235` (+ `_tiny`, 100 / 100) | 900 / 100 | IR | `nugget_neptunium` (20), `nugget_pu239` (45), `nugget_pu240` (20), `nugget_technetium` (15) |
| 7 | `nuclear_waste_long_uranium233` (+ `_tiny`) | 900 / 100 | IR | `nugget_u235` (15), `nugget_neptunium` (25), `nugget_pu239` (45), `nugget_technetium` (15) |
| 8 | `nuclear_waste_long_thorium` (+ `_tiny`) | 900 / 100 | IR | `nugget_u233` (40), `nugget_u235` (35), `nuclear_waste_tiny` (25) |
| 9 | `nuclear_waste_long_neptunium` (+ `_tiny`) | 900 / 100 | IR | `nugget_u238` (15), `nugget_pu239` (40), `nugget_pu240` (15), `nugget_technetium` (15), `nuclear_waste_tiny` (15) |

Skipped: **286** (295 - 9), by original reason:

| count | reason |
| --- | --- |
| 255 | no `rbmk_pellet_*` items (the whole RBMK loop) |
| 12 | long/short depleted waste needs `dust_tiny` |
| 7 | short-lived waste needs `powder_sr90_tiny`/`i131`/`cs137` |
| 5 | schraranium/australium/tikite/trixite items (ingot, ingot, crystal, ore, crystal) |
| 4 | fluids DEATH, VITRIOL, REDMUD, FULLERENE |
| 1 | long schrabidium waste needs solinium/euphemium/gh336/tiny dusts |
| 1 | gravel needs `powder_boron` and `powder_lithium` |
| 1 | `fallout` item absent |

Translations: `forge:dusts/uranium -> forge:ingots/uranium`,
`forge:dusts/plutonium -> forge:ingots/plutonium` (the original `U.dust -> U.ingot` and
`PU.dust -> PU.ingot`), `UF6 -> ingot_uranium`, `PUF6 -> ingot_plutonium` (original
`itemTranslation`) and all 26 tiny-waste -> waste mappings of the four families (original had the
same four families). The original `powder_lapis -> dye/lapis` translation is skipped because
`powder_lapis` does not exist.

## Deviations (documented on purpose)

1. Battery slot is inert: `IBatteryItem` is not ported, like every other ported machine. The slot
   still exists at the original GUI position and accepts items manually (plain `Slot`).
2. DRX entity effect `ContaminationUtil.applyDigammaData` and the digamma fire blocks
   (`fire_digamma`, `digamma_matter`, `ash_digamma`) are not ported. DRX therefore applies no
   entity effect and leaves struck obstacles untouched; it still stops the beam and sets `distance`.
3. The liquid branch of the beam (`block.getMaterial().isLiquid()`) is unreachable in the original
   (liquids are not opaque) and is omitted.
4. The looped FEL sound (`hbm:block.fel`) and the audio fade are not ported; the GUI button keeps
   its click sound.
5. The visible beam is a server-side red dust particle line (`ParticleTypes`-based) every fourth
   tick instead of the original TESR; the FEL GUI draws a coloured line in the wavelength colour.
   Like every other ported multiblock, the invisible dummies (and the core) use `noOcclusion` so
   the core cube is not face-culled; world blocks still block the beam, and a SILEX is recognised
   by its block/part id before the opacity test, exactly like the original `b == machine_silex`
   branch that also bypassed the opaque check.
6. SILEX input buffer is modelled as `SilexKey` (item or fluid) instead of the `fluid_icon`
   pseudo-item. NBT keeps the original `item`/`meta` keys, with `item` holding the registry name
   and an extra `fluid` key for fluid inputs.
7. SILEX `hasLaser` is omitted: the original field is never read or written.
8. The SILEX GUI's animated sine wave is not drawn; the wavelength name and its colour are.
9. `ItemFluidIdentifier` (port) replaces the original multi-fluid identifier; its primary fluid is
   used, and `FluidContainerRegistry`/`FluidContainerSlots` replace the 1.7.10 container handlers.
10. EnergyControl info and the 1.7.10 item-inventory hazards are out of scope.
11. Machines and crystals are creative-only: the original assembly recipes need
    `battery_pack`, `glass_quartz`, Desh, rubber, polarized glass, dense gold wire and
    `part_generic`/`item_expensive`, and the crystal workbench recipes need `glass_quartz`, Desh,
    `crystal_rare`, CMB, SBD, `cell_anti_schrabidium`, `egg_balefire`, `powder_spark_mix` or
    `ingot_electronium`; none of those exist in the port. No recipe was invented.
12. The original blocks never called `setHarvestLevel`, so they never required a pickaxe to drop;
    the port keeps that (`requiresCorrectToolForDrops` is not set) and still lists the pickaxe tag
    entries for the merged data pack in `merge/silex/pickaxe_entries.json`.

## Merge steps

1. `HbmPort` constructor: `com.hbm.port.machine.silex.SilexRegistration.register(modBus);`
   (`SilexModEvents` self-registers today and becomes a no-op after the explicit call; it can be
   deleted during the merge together with its `@Mod.EventBusSubscriber` annotation).
2. Lang: append the keys of `merge/silex/lang_<code>.json` into
   `src/main/resources/assets/hbm/lang/<code>.json` (same 10 locales). Values are the original
   `*.lang` entries; `fr_FR` had none of these keys, so its file uses the en_US values.
3. Pickaxe tag: add the two entries of `merge/silex/pickaxe_entries.json` to
   `data/minecraft/tags/blocks/mineable/pickaxe.json` (the shared file is not edited by this slice).
4. Textures and blockstates are already in place; no generated data.

## Tests

`.\gradlew.bat build runGameTestServer --console=plain` (with `run/world` deleted):

```
685 GAME TESTS COMPLETE
All 685 required tests passed :)
BUILD SUCCESSFUL
```

665 pre-existing tests plus 20 new ones: registration, multiblock volumes and ports, the FEL power
table, crystal mode, buffer voiding, beam distance/obstacle/transparent/rotation/destruction rules,
menu slots and on/off button, NBT; the complete recipe accounting (9 active / 286 skipped / 295
original), exact uranium/plutonium/mix/lapis/waste/tiny recipes, fluid and dust translations, the
900 mB peroxide load on the 21st tick, the 100-tick VISIBLE craft and weighted/PRIME picks, the
laser gate and 1/2/4/8 progress speeds, the UF6 buffer, the output/queue blocking, the void button
and the NBT round-trip (item and fluid keys).
