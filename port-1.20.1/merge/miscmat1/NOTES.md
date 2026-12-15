# Misc materials 1 (10 original blocks → 16 port blocks)

`com.hbm.port.block.miscmat.MiscMatRegistration.register(IEventBus)` is guarded and is also called from a guarded `FMLConstructModEvent` subscriber so the slice self-registers in this worktree without editing `HbmPort.java`. The merge can call `register(modBus)` directly; the guard makes the second call a no-op. Merge the ten `lang_*.json` fragments into the matching locales (`block.hbm.*` keys), the slice pickaxe tag `#hbm:miscmat1_mineable`, and the shared edits listed at the bottom.

## Per-block table

All values are the literal `ModBlocks` / class values from 1.7.10. Resistance 0 marks a block whose `ModBlocks` entry never called `setResistance` (the port convention used by deco/radiation1/stones1/materials1). All blocks emit light 0 except `block_meteor_molten` (11, from `setLightLevel(0.75F)`). "Pickaxe" means `requiresCorrectToolForDrops` + `#hbm:miscmat1_mineable` (no tier threshold, like the original level-0 `Material.iron`/`Material.rock` blocks); `block_scrap` has no tool requirement and is in `#minecraft:mineable/shovel`.

| Original ID | Original class | Port ID(s) | H / R | Sound | Mechanics and exact values |
|---|---|---|---|---:|---|
| `ancient_scrap` | `BlockOutgas(Material.iron, true, 1, true, true)` | `ancient_scrap` (AncientScrap) | 100 / 6000 | stone | Pickaxe. Stack hazard 150 RAD (existing HazardRegistry path entry). Random tick: one random of six neighbours, if air → `gas_radon_tomb`. Neighbour change: 1/3 chance, every air neighbour → `gas_radon_tomb`. Harvest (`spawnAfterBreak`): block position → gas. Any removal (`onRemove`): for the 125 offsets in ±2, if `0 < |x+y+z| < 5` and air → gas. `rate = 1` only fed legacy `tickRate`; nothing scheduled it. Loot: 1 self. |
| `block_electrical_scrap` | `BlockFalling(Material.iron)` | `block_electrical_scrap` (vanilla FallingBlock) | 2.5 / 5 | metal | Pickaxe. Normal falling-block delay; drops 1 self. Uses texture `electrical_scrap.png`. |
| `block_scrap` | `BlockFalling(Material.sand)` | `block_scrap` (vanilla FallingBlock) | 2.5 / 5 | gravel | Hand harvest, shovel effective. Normal falling delay. Fuel 400 ticks (`FuelHandler` `single * 2`, single = 200). Loot: 1 self. |
| `block_slag` | `BlockSlag` (`BlockBeaconable`, `Material.rock`), metadata 0 / 1 | `block_slag`, `block_slag_broken` | 2 / 0 | stone | Pickaxe, beacon base (both). Static; metadata 1 only selects texture `block_slag_broken.png` (original `BlockSlag.getIcon`); the volatile-creeper style `BlockMutatorBulkie(block_slag, 1)` producer is not in the port. Loot: 1 self each. 1:9 `ingot_slag` pair and centrifuge recipe kept; see Recipes. |
| `block_meteor_molten` | `BlockOre(Material.rock, true).noFortune()`, light 0.75 | `block_meteor_molten` (MoltenMeteor) | 15 / 360 | stone | Pickaxe, light 11. Random tick: → `block_meteor_cobble` (existing port block) and plays fizz (0.5 volume, pitch `2.6 + (rnd-rnd)*0.8`, `SoundEvents.FIRE_EXTINGUISH`). `stepOn` any entity: `setSecondsOnFire(5)`. Player destruction: `super.onDestroyedByPlayer`, then server sets lava. `getItemDropped` null → empty loot table (pools `[]`). |
| `block_cap` | `BlockCap(EnumCapBlock)` (`BlockEnumMulti`, `Material.iron`) | `block_cap`, `block_cap_quantum`, `block_cap_sparkle`, `block_cap_rad`, `block_cap_korl`, `block_cap_fritz` | 5 / 10 | stone | Pickaxe. 6 cube variants: side `block_cap_<color>`, top/bottom `block_cap_<color>_top`. Loot: Silk Touch → 1 self variant; otherwise 128 of the matching cap item (`cap_nuka`, `cap_quantum`, `cap_sparkle`, `cap_rad`, `cap_korl`, `cap_fritz`) with Fortune `minecraft:ore_drops` bonus (multiples of 128, ×1..×(fortune+1)). Assembly recipes skipped because their addition breaks the pre-existing pinned assembly counts; see Recipes. |
| `safe` | `BlockStorageCrate(Material.iron)`, metadata 2–5 facing (0 = front south) | `safe` (CrateRegistration safe subclass) | 7.5 / 10000 | metal | Pickaxe. 15-slot lockable container with the existing port crate framework (`CrateEntity`, `StorageCrateItem`, `CrateMenu`, `CrateScreen`): metal open/close sounds, comparator, lock pins/key check, spider flag, 6 kB NBT overflow ejection, preserved contents on harvest, spill on non-player removal. Faces: horizontal `facing`, default SOUTH; front texture `safe_front`, sides `safe_side`; GUI `gui_safe.png` 176×168 with 5×3 slots at x = 44 + 18·col, y = 18 + 18·row and player inventory at y = 86 / hotbar 144. Upgrade recipe kept with NBT conversion; see Recipes. |
| `lox_barrel` | `RedBarrel(Material.iron, false)` → `BlockDetonatable(mat, 0, 0, 100, true, false)` | `lox_barrel` (MiscBarrel LOX) | 0.5 / 2.5 | stone | Pickaxe. Collision & outline (2,0,2)–(14,16,14)/16, non-occluding. Lore line "Static fluid barrel". `FluidContainerRegistry`: full container 10,000 mB `OXYGEN`, empty `tank_steel`. Explosion destruction (`wasExploded`): spawns `PrimedBarrel` at block centre, fuse `nextInt(100)+50` (50–149), `detonateOnCollision = true`; never drops from explosion. Detonation: `newExplosion(x,y,z,1F,false,false)` → `ExplosionInteraction.NONE`; then `ExplosionThermo.freezer(floor x/y/z, 7)`: living entities (not Ocelot/Cat) within feet distance 14 and eye distance < 7 in the ±8 box get ice in the 3×3×3 box x-2..x, y..y+2, z-1..z+1 around their block position and Weakness 2400t amp 4, Slowness 1800t amp 2, Mining Fatigue 3600t amp 2. Loot: 1 self. |
| `taint_barrel` | `RedBarrel(Material.iron, false)` | `taint_barrel` (MiscBarrel TAINT) | 0.5 / 2.5 | stone | Same shape, lore, priming and 1F NONE explosion as `lox_barrel`. Then 100 attempts in the 9×9×9 cube around the block: roll 3×`nextInt(9)`; if target `isRedstoneConductor` and not air → `taint` with `age = nextInt(3)+4` (4–6), placed with `UPDATE_CLIENTS` (legacy flag 2). Loot: 1 self. |
| `vitrified_barrel` | `YellowBarrel(Material.iron)` → `BlockDetonatable(mat, 0, 0, 100, true, false)` | `vitrified_barrel` (MiscBarrel VITRIFIED) | 0.5 / 2.5 | stone | Same shape; no lore line. No primed entity on explosion (`YellowBarrel.onBlockDestroyedByExplosion` only calls super for `yellow_barrel`), never drops from explosion. On placement schedules a tick in 20 ticks; every scheduled tick adds 0.5 chunk radiation and reschedules in 20. Animate tick: one `townaura` particle → `ParticleTypes.MYCELIUM` at (x+r·0.5+0.25, y+1.1, z+r·0.5+0.25). Detonation: if `nextInt(3)==0` set (floor x, y, z) to `toxic_block` (ported `Fluids3` TOXIC hazard block) else `createExplosion(x,y,z,12F,true)` → `ExplosionInteraction.TNT`; then `ExplosionNukeGeneric.waste(floor xyz, 35)`; then 11×11×11 box, each air cell with 1/5 chance → `gas_radon_dense`; then +35 chunk radiation. Loot: 1 self. |

### Metadata mapping

Metadata 0 always keeps the unsuffixed ID; later variants append `_` and the lowercase name:

| Original | Metadata order → port IDs |
|---|---|
| `block_cap` (`BlockCap.EnumCapBlock`) | 0 `block_cap` (NUKA), 1 `block_cap_quantum`, 2 `block_cap_sparkle`, 3 `block_cap_rad`, 4 `block_cap_korl`, 5 `block_cap_fritz` |
| `block_slag` (icon metadata) | 0 `block_slag`, 1 `block_slag_broken` |

`block_slag_broken` has no separate original lang key, so its name is the localized `block_slag` name ("Block of Slag" in en_US). `block_cap` variant names use the original `tile.block_cap_<color>.name` entries mapped to the flattened IDs.

### Barrel explosion details (`BarrelEffects`)

* `waste(level, x, y, z, 35)` reproduces `ExplosionNukeGeneric.waste`: `r22 = r*r/2`; for each offset in `[-r, r)` with `x²+y²+z² < r22 + rand.nextInt(r22/5)` and a non-air block, `wasteDest` runs the original else-if order: wooden/iron doors → air (flag 2); grass block → `waste_earth`; mycelium → `waste_mycelium`; sand/red sand → 1/20 `waste_trinitite` / `waste_trinitite_red`; clay → terracotta; mossy cobblestone → coal ore; coal ore → `nextInt(10)`: 1–3 diamond ore, 9 emerald ore; logs → `waste_log`; huge mushroom → all-faces state `waste_log` else air; wood cube → `waste_planks`; `ore_uranium` → `nextInt(250)==1 ? ore_schrabidium : ore_uranium_scorched`; `ore_nether_uranium` → `ore_nether_schrabidium` / `ore_nether_uranium_scorched` (source block absent in port; branch unreachable); `ore_gneiss_uranium` → `ore_gneiss_schrabidium` / `ore_gneiss_uranium_scorched`.
* `PrimedBarrel` copies `EntityTNTPrimedBase`: default fuse 80, 0.98×0.98 hitbox, gravity 0.04, drag 0.98, ground friction 0.7 with −0.5 Y bounce, smoke particle each tick, detonation at `fuse-- <= 0` or (collision && `detonateOnCollision`). NBT: `Fuse` int and `Tile` block registry name (legacy numeric id replaced by name, same as the existing `PrimedExplosiveEntity`).
* Original `RedBarrel`/`YellowBarrel` had only render-distance tile entities (`TileEntityRedBarrel`, `TileEntityYellowBarrel`); their 256-block render distance is not applicable to a static Forge OBJ block model. `Townaura` is mapped to mycelium particles, the port's convention for that sprite.

## Recipes

Added (all inputs exist in the port):

| Port recipe ID | Original source | Content |
|---|---|---|
| `hbm:miscmat1/block_scrap_from_scrap` | `MineralRecipes` | 2×2 `hbm:scrap` → 1 `block_scrap` |
| `hbm:miscmat1/block_scrap_from_dust` | `MineralRecipes` | 3×3 `hbm:dust` → 1 `block_scrap` |
| `hbm:miscmat1/block_slag_from_ingot_slag` | `MineralRecipes` `add1To9Pair(block_slag, ingot_raw 9× MAT_SLAG.id)` | 3×3 `hbm:ingot_slag` → 1 `block_slag` |
| `hbm:miscmat1/ingot_slag_from_block_slag` | same pair | 1 `block_slag` → 9 `hbm:ingot_slag` (the port's `ingot_slag` is the MAT_SLAG variant of `ingot_raw`, same original `ingot_raw.png` texture tinted 0x554940) |
| `hbm:safe_upgrade` (`hbm:safe_upgrade` serializer, `SafeRecipe`) | `CraftingManager` `ContainerUpgradeCraftingHandler` | `LAL/ACA/LAL` with 4× `forge:plates/lead` (L), 4× `forge:plates/titanium` (A), 1× `crate_steel` (C) → `safe`; copies up to 15 slots, `spiders` flag and custom name from the steel crate item into the safe item's legacy `slot0..slot14` layout. |
| `hbm:centrifuge_block_slag` | `CentrifugeRecipes` | input `block_slag` → `minecraft:gravel` 1, `powder_fire` 1, `powder_calcium` 1, `dust` 1 |

Skipped and why:

* `AssemblyMachineRecipes` `ass.capnuka`, `ass.capquantum`, `ass.capsparkle`, `ass.caprad`, `ass.capfritz`, `ass.capkorl` (two inputs of 64 matching cap item → matching cap block, duration 10, power 100): all inputs and outputs now exist, but the six data-driven `hbm:assembly/*` recipes change the recipe count pinned by the pre-existing `AssemblyDataGameTests` (185 loaded / 182 blueprint-pool available) and `AssemblyGameTests` (menu index 125 of 182). Those unrelated tests must not be edited, so the recipe data files were left out for the merge to add together with those count updates. Before the count constraint they were supplied as `data/hbm/recipes/assembly/cap_*.json`.
* `ShredderRecipes` `block_slag → powder_cement ×4`: `powder_cement` is not registered.
* `AnvilRecipes` tier-3 construction and recycle recipes and `AssemblyMachineRecipes` `ass.vitrifiedbarrel` (400 t / 400 power, `tank_steel` + 2 lead plates + 10 waste): `nuclear_waste_vitrified` is not registered.
* `ArmorRecipes` FAU plate recipe using `ancient_scrap`: `fau_plate` is not registered.
* No original recipe exists for `ancient_scrap` other than that armor recipe, `block_electrical_scrap`, `block_meteor_molten`, `lox_barrel`, `taint_barrel` or `block_cap` other than assembly.

## Adaptations and deviations

* **ancient_scrap centre gas.** In 1.7.10 `dropBlockAsItemWithChance` placed gas at the block position and then `removedByPlayer`'s `setBlockToAir` immediately replaced it with air, leaving only the 5×5×5 halo. The port keeps the intended/observable `onBreak` gas at the centre via `spawnAfterBreak` (harvest only) in addition to the halo from `onRemove`. Harvest with the wrong tool still gives only the halo (as in 1.7.10, because `spawnAfterBreak`/`harvestBlock` does not run).
* **block_cap Silk Touch.** 1.7.10 dropped metadata 0 (`damageDropped` default) for every silk-touched cap block; with flattened IDs the port drops the matching variant item. Fortune/no-Fortune formula, count 128 and item mapping are exact.
* **block_cap 128 count.** The vanilla `set_count` loot function clamps to the 64 stack limit, so the cap loot tables use the slice's `hbm:cap_count` `LootItemFunction` (registered in `Registries.LOOT_FUNCTION_TYPE`). It sets `128 * (fortune > 0 ? max(0, nextInt(fortune + 2) - 1) + 1 : 1)` without clamping, exactly `BlockCap.quantityDropped` + `BlockOre.quantityDroppedWithBonus`; vanilla's loot stack splitter then emits 64-stacks (two for 128, up to eight for Fortune III ×4).
* **safe upgrade NBT.** The original copied the whole tag because steel crate and safe shared one slot layout. In this port `crate_steel` is the `utility` slice's 54-slot `UtilityEntity` (`BlockEntityTag.Items` / `Slot`) while `safe` uses the crate framework's `slot0..slotN` item keys; `SafeRecipe` converts slots 0–14 (and `spiders`) and preserves the hover name, adding a random `stacklock` when contents exist. Slots 15–53 are dropped, matching the 15-slot safe capacity. `safe` GUI title comes from the block name (`block.hbm.safe`, "Safe") through the crate framework rather than the original `container.safe` key; translations are identical except pl_PL (`tile.safe` = "Safe", `container.safe` = "Sejf") and fr_FR/it_IT which lack `container.safe` originally.
* **safe framework reuse.** Crate framework files were extended only where necessary (see shared edits); existing crate tests keep their layouts for sizes 27/36/104.
* **block_slag resistance.** Omitted `setResistance` maps to 0 per the port's established convention; `block_slag_broken` is a flattened metadata variant with its own BlockItem and self loot (original dropped metadata 0 via default `damageDropped`).
* **Barrels.** `RedBarrel`/`YellowBarrel` legacy tile entities were render-distance only; the static forge:obj block model reuses `tanks_barrel.obj` (the port's converted original `barrel.obj`) with the original per-barrel texture. `PrimedBarrel` has a no-op client renderer (legacy renderer drew the block plus fuse flash overlay). `ExplosionNukeGeneric.wasteDest`'s wood-material + opaque-cube check becomes `soundType == WOOD && isSolidRender`; 1.7.10 `EntityOcelot` exclusion covers both modern `Ocelot` and `Cat`; legacy "normal cube" check uses `isRedstoneConductor` (same substitution as the port's tanks/fluid slices); `wasteDest` conversion rolls share the supplied/level random source instead of a separate static `Random`.
* **Lore strings** ("Static fluid barrel" for lox/taint) are hardcoded English as in the original `ItemBlockLore`.
* **block_meteor_molten fizz** uses vanilla `SoundEvents.FIRE_EXTINGUISH` as the port's `random.fizz` equivalent (other port slices use the same substitution).

## Existing-file edits

| File | Edit |
|---|---|
| `port/block/crate/CrateMenu.java` | Layout branch for `size == 15`: 5 columns, x start 44, player inventory y 86 (from the earlier partial work, kept; safe layout). |
| `port/block/crate/CrateRegistration.java` | Added `safe(Properties)` (anonymous 15-slot `BlockStorageCrate` with default facing SOUTH), `storageItem(Block)`, and `MiscMatRegistration.SAFE` in the shared `storage_crate` block entity type. |
| `port/block/crate/CrateScreen.java` | Uses `textures/gui/storage/gui_safe.png` and 168 px height / label y 74 for `size == 15`. |
| `port/radiation/source/HazardRegistry.java` | `ancient_scrap` → 150F in `getBlockRadiation` (original `HazardSystem.register(ancient_scrap, RADIATION 150F)`). |
| `data/minecraft/tags/blocks/beacon_base_blocks.json` | Added `hbm:block_slag`, `hbm:block_slag_broken` (original `BlockSlag extends BlockBeaconable`). |
| `data/minecraft/tags/blocks/mineable/pickaxe.json` | Added `#hbm:miscmat1_mineable`. |
| `data/minecraft/tags/blocks/mineable/shovel.json` | Added `hbm:block_scrap`. |

No edits to `HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals or unrelated tests.

## Assets

* Textures: 24 PNGs total (23 newly copied + `block_slag.png` which already existed and was verified identical) plus `meteor_cobble_molten.png.mcmeta`, all SHA-256 verified against the originals. Includes 12 cap textures, 3 barrel textures, 2 safe block textures, `gui_safe.png`, scrap/ancient/electrical/slag/broken/molten textures.
* 16 blockstates, 16 block models, 16 item models, 16 loot tables; 6 recipe files (`miscmat1/` 4 shaped, `safe_upgrade.json`, `centrifuge_block_slag.json`); barrels use `forge:obj` with reused `tanks_barrel.obj`.
* 10 lang fragments (`merge/miscmat1/lang_<code>.json`, 16 keys each). French falls back to en_US for the 13 missing `tile.*` entries; `block_slag_broken` mirrors the resolved `block_slag` name in every locale.
* Slice tag `data/hbm/tags/blocks/miscmat1_mineable.json` (15 pickaxe blocks).

## Files and verification

Java line counts: `MiscMatRegistration.java` 144, `AncientScrap.java` 61, `MoltenMeteor.java` 46, `MiscBarrel.java` 107, `PrimedBarrel.java` 128, `BarrelEffects.java` 182, `SafeRecipe.java` 108, `CapCountFunction.java` 52, `MiscMatClient.java` 19, `MiscMatGameTests.java` 615. Fifteen `MiscMatGameTests` cover registration/tool tags/loot tables, exact strength/sound/light/shape/facing values, slag beacon variants, cap variants and Fortune/Silk drops, ancient_scrap outgas/halo/break gas and radiation, scrap falling, fuel and molten meteor behaviour, safe container packing/unpacking/comparator/assets, safe upgrade recipe with steel crate NBT conversion, scrap/safe/centrifuge recipe data, barrel lore/fluid container/priming/NBT/vitrified radiation, taint explosion, lox freezer and vitrified toxic/blast branches.

Verification: after deleting `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` completed **2036 GameTests, all 2036 passed** (`BUILD SUCCESSFUL in 6m 25s`), including all 15 tests in the dedicated `miscmat1:1` batch. `TEST_OUTPUT.txt` is the 182-line final log. Earlier iterations hit two unrelated timing flakes (`nukeEntitiesBecomeVisibleAfterTheChunkTicks`, also present in the `machines7`, `soyuz1` and `stones1` logs, and one `empDrainsStrictSphere` block-entity/chunk-tick miss); putting the slice tests in their own batch and re-running from a clean world passed everything. No test was weakened or edited outside this slice.
