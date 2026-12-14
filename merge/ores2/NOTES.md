# Ore pass 2 – schrabidium, australium, lithium, depth, basalt, meteor

Slice: `com.hbm.port.material.ore` (worktree `wt-ores2`, project `port-1.20.1`).
Target: Minecraft 1.20.1 / Forge 47.4.29. Original: HBM 1.7.10 sources in
`wt-ores2/src/main/java/com/hbm`.

This pass extends the first ore pass (`merge/ores/NOTES.md`) with the ore blocks that were still
missing and whose drop item exists in the port. It does not touch any ore the first pass added and
does not duplicate an existing id.

## What was added

19 blocks, 19 block items, 19 loot tables, 19 blockstates and models, 18 furnace recipes
(9 smelting + 9 blasting) and 18 textures copied byte for byte from
`src/main/resources/assets/hbm/textures/blocks`.

| block | 1.7.10 block class | drop (normal) | fortune | hardness / resistance | smelting → XP |
|---|---|---|---|---|---|
| `ore_schrabidium` | `BlockOre(Material.rock, 0.1F, 0.5F)` | itself | no (self drop) | 15.0 / 600.0 | `hbm:ingot_schrabidium` ×1 → 128.0 |
| `ore_nether_schrabidium` | `BlockGeneric` | itself | no (self drop) | 15.0 / 600.0 | `hbm:ingot_schrabidium` ×1 → 256.0 |
| `ore_gneiss_schrabidium` | `BlockOre` | itself | no (self drop) | 1.5 / 10.0 | `hbm:ingot_schrabidium` ×1 → 256.0 |
| `ore_australium` | `BlockGeneric` + `ItemOreBlock` | itself | no (self drop) | 5.0 / 10.0 | `hbm:nugget_australium` ×1 → 2.5 |
| `ore_gneiss_lithium` | `BlockOre` | itself | no (self drop) | 1.5 / 10.0 | `hbm:lithium` ×1 → 10.0 |
| `ore_gneiss_gas` | `BlockOre` | itself | no (self drop) | 1.5 / 10.0 | none in 1.7.10 |
| `ore_depth_cinnebar` | `BlockDepthOre` (`BlockDepth`) | `hbm:cinnebar` ×2–4 | yes | -1.0 / 10.0 | none |
| `ore_depth_borax` | `BlockDepthOre` (`BlockDepth`) | `hbm:powder_borax` ×1 | yes | -1.0 / 10.0 | none |
| `ore_depth_nether_neodymium` | `BlockDepthOre` (`BlockDepth`) | `hbm:fragment_neodymium` ×2–3 | yes | -1.0 / 10.0 | none |
| `ore_basalt_sulfur` | `BlockOreBasalt` meta 0 | `hbm:sulfur` ×1 | no (see below) | 5.0 / 10.0 | none |
| `ore_basalt_fluorite` | `BlockOreBasalt` meta 1 | `hbm:fluorite` ×1 | no | 5.0 / 10.0 | none |
| `ore_basalt_asbestos` | `BlockOreBasalt` meta 2 | `hbm:ingot_asbestos` ×1 | no | 5.0 / 10.0 | none |
| `ore_basalt_gem` | `BlockOreBasalt` meta 3 | `hbm:gem_volcanic` ×1 | no | 5.0 / 10.0 | none |
| `ore_basalt_molysite` | `BlockOreBasalt` meta 4 | `hbm:powder_molysite` ×1 | no | 5.0 / 10.0 | none |
| `ore_meteor_iron` | `BlockMeteorOre` meta 0 | itself | no (self drop) | 5.0 / 10.0 | `minecraft:iron_ingot` ×16 → 10.0 |
| `ore_meteor_copper` | `BlockMeteorOre` meta 1 | itself | no (self drop) | 5.0 / 10.0 | `hbm:ingot_copper` ×16 → 10.0 |
| `ore_meteor_aluminium` | `BlockMeteorOre` meta 2 | itself | no (self drop) | 5.0 / 10.0 | `hbm:chunk_cryolite` ×16 → 10.0 |
| `ore_meteor_rareearth` | `BlockMeteorOre` meta 3 | itself | no (self drop) | 5.0 / 10.0 | none (see deviations) |
| `ore_meteor_cobalt` | `BlockMeteorOre` meta 4 | itself | no (self drop) | 5.0 / 10.0 | `hbm:ingot_cobalt` ×4 → 10.0 |

Every breakable ore keeps `Material.rock` → stone sound, light 0, the original harvest level 0 (no
`setHarvestLevel` in 1.7.10, so any pickaxe works; the port uses `requiresCorrectToolForDrops()`
plus the pickaxe tag) and silk touch returning the ore block. The three depth ores keep
`BlockDepth.setBlockUnbreakable()` (`destroyTime = -1`, resistance 10), so they are deliberately not
in any pickaxe tag: in 1.7.10 only an `IDepthRockTool` could break them and that tool is not part
of this pass.

The basalt ores do **not** use the fortune formula even though they drop an item:
`BlockOreBasalt.getDrops` calls `ModBlocks.getDropsWithoutDamage`, which only reads
`quantityDropped(meta, fortune, rand)`; `BlockOreBasalt` does not override it, so the count is
always 1 and fortune has no effect. The loot tables have no `apply_bonus` function for them.

## Flattened metadata blocks

1.20 has no item/block metadata, so the three original multi blocks are flattened to one id per
variant. The ids use the names the original lang files already carried for the subtypes, so no new
name is invented:

| original 1.7.10 id | meta | port id | original texture |
|---|---|---|---|
| `ore_basalt` | 0 `SULFUR` | `ore_basalt_sulfur` | `ore_basalt_sulfur` + `_top` |
| `ore_basalt` | 1 `FLUORITE` | `ore_basalt_fluorite` | `ore_basalt_fluorite` + `_top` |
| `ore_basalt` | 2 `ASBESTOS` | `ore_basalt_asbestos` | `ore_basalt_asbestos` + `_top` |
| `ore_basalt` | 3 `GEM` | `ore_basalt_gem` | `ore_basalt_gem` + `_top` |
| `ore_basalt` | 4 `MOLYSITE` | `ore_basalt_molysite` | `ore_basalt_molysite` + `_top` |
| `ore_meteor` | 0 `IRON` | `ore_meteor_iron` | `ore_meteor.iron` |
| `ore_meteor` | 1 `COPPER` | `ore_meteor_copper` | `ore_meteor.copper` |
| `ore_meteor` | 2 `ALUMINIUM` | `ore_meteor_aluminium` | `ore_meteor.aluminium` |
| `ore_meteor` | 3 `RAREEARTH` | `ore_meteor_rareearth` | `ore_meteor.rareearth` |
| `ore_meteor` | 4 `COBALT` | `ore_meteor_cobalt` | `ore_meteor.cobalt` |

The parent ids `ore_basalt` and `ore_meteor` are therefore not registered; `Ores2GameTests` pins
that and checks the variant list instead. The basalt models are `cube_bottom_top` with the original
top texture on both the top and bottom face, exactly like `BlockOreBasalt.getIcon` (`side <= 1`).

## World generation

Only three of the 19 ores had a `HbmWorldGen` vein in 1.7.10. The values below are the original
`WorldConfig` defaults (the same convention as the first ore pass).

| placed feature | host rock | dimension | count per chunk | vein size | height (inclusive) | biome modifier |
|---|---|---|---|---|---|---|
| `hbm:ore_gneiss_lithium` | `hbm:stone_gneiss` | overworld | 6 (`lithiumSpawn`) | 6 | 30 – 39 | `data/hbm/forge/biome_modifier/ores2_gneiss.json` |
| `hbm:ore_gneiss_gas` | `hbm:stone_gneiss` | overworld | 15 (`gassshaleSpawn 5 × 3`) | 10 | 30 – 39 | same |
| `hbm:ore_australium` | `minecraft:stone` | overworld | uniform 0 – 3 (`rand.nextInt(4)`) | 50 | 15 – 29 | `data/hbm/forge/biome_modifier/ores2_australium.json` |

`HbmWorldGen` placed the australium vein only when the random position was inside
`-450 <= x <= -350 && -450 <= z <= -350` (the `X:-400; Z:-400` deposit). Vanilla placement
modifiers cannot express a coordinate box, so the placed feature ends with the new
`hbm:within_square` placement modifier (`WithinSquarePlacement`, codec fields `min_x`, `max_x`,
`min_z`, `max_z`). The type is registered on `RegisterEvent` for
`Registries.PLACEMENT_MODIFIER_TYPE`; the four bounds are the four original comparisons, and the
game test checks the codec, the inclusive bounds and the loaded placed feature.

The three gneiss/lithium/gas features share the first pass's known limitation: `stone_gneiss` has
no natural stratum yet (`SchistStratum` is not ported), so they only place on a hand-built schist
layer. `ore_australium` targets normal stone and does place in a fresh world, but only inside the
documented 100×100 square.

### Depth deposits (documented skip, per the task)

`DepthDeposit.generateConditionOverworld/Nether` created spheres, not veins. The host strata
`hbm:stone_depth` / `hbm:stone_depth_nether` are not ported, so no feature is shipped for any depth
ore. The original parameters are kept in `Ores2Registration.DEPTH_DEPOSITS` and asserted by the
game test:

| ore | dimension | missing host | chance | radius | fill | y centre |
|---|---|---|---|---|---|---|
| `ore_depth_cinnebar` | overworld | `hbm:stone_depth` | 1/16 per chunk | 5 | 0.8 | 0 – 2 |
| `ore_depth_borax` | overworld | `hbm:stone_depth` | 1/16 per chunk | 5 | 0.8 | 0 – 2 |
| `ore_depth_nether_neodymium` | nether | `hbm:stone_depth_nether` | 1/16 per chunk | 7 | 0.6 | 0 – 2 |
| `ore_depth_nether_neodymium` | nether | `hbm:stone_depth_nether` | 1/16 per chunk | 7 | 0.6 | 125 – 127 (the generator skips y > 126) |

The depth ore blocks themselves are registered with the original drops, because their items exist;
only the deposit placement waits for the depth band.

### Ores with no vein in the original

No feature is invented for these:

* `ore_schrabidium`, `ore_nether_schrabidium`, `ore_gneiss_schrabidium` – the original creates
  them with the nuclear explosion conversion (`ExplosionNukeGeneric`, `NukeEnvironmentalEffect`),
  never with `HbmWorldGen`. `ore_nether_schrabidium` is not in `generateNether` either.
* `ore_basalt_*` – created by `VolcanicBlock.onSolidify` from volcanic lava, not by `HbmWorldGen`.
* `ore_meteor_*` – created by the `Meteorite` feature, which is not ported.

## Radiation

* The ore dictionary hazard of the schrabidium ores is `HazardRegistry.sa326 × HazardRegistry.ore`
  = 15.0, like every `DictFrame.ore(...)` entry. `HazardRegistry.getMaterialRadiation` gained the
  missing `case "schrabidium" -> SA326;`; without it the new ores (and the already ported
  `ingot_schrabidium`, `powder_schrabidium`, `nugget_schrabidium`) would read 0.
* `ore_schrabidium` is also the only ore built with the deprecated
  `BlockOre(Material.rock, 0.1F, 0.5F)` constructor. `RadioactiveOreBlock` ports that behaviour
  literally: on placement it schedules a 20-tick update and every tick increments the chunk
  radiation by 0.1. The 0.1 is the constructor argument, not the item hazard (deriving it from
  `HazardRegistry` would give 1.5 and would be wrong).
* All other added ores read 0, matching the original `OreDictManager` entries (asbestos' 1.0
  asbestos hazard is a non-radiation hazard and is not part of the port's radiation API).

## Tags

Only tags that already exist are extended. The 1.7.10 `OreDictManager` ore entries map to:

* `forge:ores/asbestos` + `ore_basalt_asbestos`
* `forge:ores/sulfur` + `ore_basalt_sulfur` (item and block tag)
* `forge:ores/fluorite` + `ore_basalt_fluorite` (item and block tag)
* `forge:ores/cinnebar` + `ore_depth_cinnebar`

No tag is invented: `ore_schrabidium`, `ore_australium`, `ore_gneiss_lithium`,
`ore_depth_borax`, `ore_depth_nether_neodymium`, `ore_basalt_gem`, `ore_basalt_molysite` and the
meteor ores had ore dictionary names whose Forge tag does not exist in the port, so they stay
untagged.

Pickaxe entries live in the slice-local `data/hbm/tags/blocks/ore2_pickaxe.json` (16 breakable
ores; the depth ores are intentionally absent) and one line in
`data/minecraft/tags/blocks/mineable/pickaxe.json`:

```json
    "#hbm:ore2_pickaxe"
```

## Registration

`HbmPort` was **not** edited. `OreRegistration.register(IEventBus)` now chains
`Ores2Registration.register(modBus)` right after its own `DeferredRegister` registration; both
classes keep an idempotence guard, so a later explicit `Ores2Registration.register(modBus)` in
`HbmPort` would be a no-op. `Ores2Registration` owns the block/item deferred registers, the
creative-tab listener (`NATURAL_BLOCKS`) and the placement-modifier type registration.

## Audit of the remaining original ore blocks

Status `existing` = already registered before this pass (not touched). `added` = this pass.
`skipped` = no registration, reason given.

| original block | status | reason |
|---|---|---|
| `ore_uranium`, `ore_thorium`, `ore_titanium`, `ore_sulfur`, `ore_niter`, `ore_copper`, `ore_tungsten`, `ore_aluminium`, `ore_fluorite`, `ore_lead`, `ore_beryllium`, `ore_lignite`, `ore_asbestos`, `ore_cinnebar`, `ore_cobalt`, `ore_coltan`, `ore_oil`, `ore_oil_empty`, `ore_oil_sand`, `ore_tektite_osmiridium`, `ore_nether_uranium`, `ore_nether_plutonium`, `ore_nether_tungsten`, `ore_nether_sulfur`, `ore_nether_cobalt` | existing | already registered before this pass (unchanged) |
| `ore_uranium_scorched`, `ore_nether_uranium_scorched`, `ore_gneiss_uranium_scorched`, `ore_gneiss_iron`, `ore_gneiss_gold`, `ore_gneiss_uranium`, `ore_gneiss_copper`, `ore_gneiss_asbestos` | existing | first ore pass (unchanged) |
| `ore_schrabidium`, `ore_nether_schrabidium`, `ore_gneiss_schrabidium`, `ore_australium`, `ore_gneiss_lithium`, `ore_gneiss_gas`, `ore_depth_cinnebar`, `ore_depth_borax`, `ore_depth_nether_neodymium`, `ore_basalt` (5 variants), `ore_meteor` (5 variants) | added | this pass |
| `ore_rare`, `ore_gneiss_rare` | skipped | drop is `chunk_ore` with `EnumChunkType.RARE`; the port split that item into `chunk_cryolite` only, there is no rare-earth chunk |
| `ore_alexandrite` | skipped | drop is `gem_alexandrite`, which does not exist in the port |
| `ore_depth_zirconium` | skipped | `ZirconiumGameTests.zirconiumHasNoOreOrPlate` pins it absent; the task scopes this pass to cinnebar/borax/neodymium |
| `ore_tikite` | skipped | unchanged: adding it activates the dormant SILEX `ore_tikite` recipe and changes the pinned SILEX recipe count |
| `ore_nether_coal` | skipped | unchanged: drops `coal_infernal`, which does not exist |
| `ore_nether_smoldering` | skipped | unchanged: drops `powder_fire`, which does not exist |
| `ore_nether_fire` | skipped | unchanged: 90 % `powder_fire` (absent) / 10 % `ingot_phosphorus` |
| `ore_sellafield_*` | skipped | unchanged: overlay renderer and fallout conversion not ported |
| `ore_bedrock`, `ore_bedrock_oil` | skipped | unchanged: bedrock ore tile entity/drill not ported |
| `ore_volcano` | skipped | unchanged: `BlockFissure`, not an ore |

## Language

`merge/ores2/lang_<code>.json` contains the 19 `block.hbm.<id>` names for all ten locales, produced
by `merge/ores2/build_ores2_assets.py` (Python 3, UTF-8). The values are the original
`tile.ore_*.name` entries; the meteor variants use the dotted original key
(`tile.ore_meteor.iron.name`) and the basalt variants the underscore key
(`tile.ore_basalt_sulfur.name`). A locale that does not carry a key falls back to en_US
(`fr_FR` and `pl_PL` have no basalt or meteor entries), exactly like the first ore pass.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`, after deleting
`run/world`:

```
========= 1448 GAME TESTS COMPLETE ======================
All 1448 required tests passed :)
BUILD SUCCESSFUL in 9m 47s
```

1448 = the 1439 tests that were already green plus the nine tests of `Ores2GameTests`
(registration/assets, drops and fortune, pickaxe tags, schrabidium radiation, worldgen + documented
depth skip, smelting/blasting, ore tags, count table, documented skips). The console tail is in
`TEST_OUTPUT.txt`. The test printed:

```
second ore count table: schrabidium=3 australium=1 lithium=1 gas=1 depth=3 basalt=5 meteor=5 total=19 generated=3
```

`OreGameTests.documentedSkipsStayAbsent` had its `ABSENT` array trimmed by the ids this pass adds;
no assertion was weakened and no other first-pass file was touched.

## Deviations from a literal copy

1. **Metadata flattening** of `ore_basalt` and `ore_meteor` into ten variant ids (table above).
   1.20 has no metadata and one block id cannot carry five different drop tables and five
   different smelting results.
2. **`ore_meteor_rareearth` has no furnace recipe**: the original output is
   `chunk_ore` RARE ×16, and that item does not exist in the port. The block, drop and texture are
   complete; the recipe waits for the rare-earth chunk.
3. **`hbm:within_square` placement modifier** is new code, not a JSON-only port: the australium
   deposit's coordinate gate cannot be expressed with vanilla placement modifiers. The modifier
   carries only the four original bounds; count, size and height are the original values.
4. **Depth deposits are not generated** because `stone_depth`/`stone_depth_nether` are missing.
   This is the task's "skip missing host strata and document" rule; the original deposit
   parameters are kept as data and asserted, so the feature can be added later without an audit.
5. **No worldgen for schrabidium/basalt/meteor ores**: the original never generated them as veins
   (explosion/volcanic/meteorite paths), and those creation systems are outside this pass.
6. **`HazardRegistry` gained `case "schrabidium" -> SA326`** so the ore dictionary hazard of the
   three schrabidium ores is the original 15.0. This also fixes the already ported schrabidium
   items, which previously read 0.
7. **`RadioactiveOreBlock`** ports the deprecated `BlockOre(mat, rad, max)` chunk-radiation tick for
   `ore_schrabidium` (0.1 per 20 ticks). It is a separate class instead of `HazardBlock` because
   `HazardBlock` derives the increment from the item hazard (15.0 × 0.1 = 1.5), which would not be
   the literal 0.1 of the constructor.
8. **Basalt outgassing is not ported**: `BlockOreBasalt` placed `gas_asbestos` above its asbestos
   variant and on break; the port has no gas system. The block, drop and textures are complete.
   `ItemOreBlock`/`ItemBlockLore` rarity and tooltips (including the australium deposit hint) are
   not ported either; the port has no block-item tooltip hook in this slice.
9. **Blasting recipes** are added next to smelting (same result, count, experience; 100 ticks), the
   same 1.20 counterpart convention as the first ore pass.
10. **Loot tables** follow the port convention: self drops use `survives_explosion`; item drops use
    `explosion_decay`; fortune uses `minecraft:ore_drops` only where the original multiplied the
    drop. No XP function is added on mining (`BlockOre` had no `getExpDrop`); furnace XP is kept.
11. **No new material tags**; only the four existing Forge ore tags are extended (see Tags).
12. **`ore2_pickaxe` is slice-local** and needs its one line in
    `data/minecraft/tags/blocks/mineable/pickaxe.json` to survive the merge.

## Merge checklist

* Keep `"#hbm:ore2_pickaxe"` in `data/minecraft/tags/blocks/mineable/pickaxe.json`.
* Merge `merge/ores2/lang_<code>.json` into `assets/hbm/lang/<code>.json` (ten files).
* Keep the `HazardRegistry` `schrabidium` case.
* No `HbmPort` line is needed: `OreRegistration.register` chains `Ores2Registration.register`.
* No `MaterialGameTests`, existing lang JSON or original source was modified.
