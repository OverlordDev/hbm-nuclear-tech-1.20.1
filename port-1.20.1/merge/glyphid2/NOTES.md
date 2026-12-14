# Glyphid stage 2 — Big Man Johnson, Blaster, Brenda, hive blocks and hive expansion

Slice root: `com.hbm.port.entity.glyphid` (port project `port-1.20.1`).
Original source of truth: `com.hbm.entity.mob.glyphid.EntityGlyphidNuclear`,
`EntityGlyphidBlaster`, `EntityGlyphidBrenda`, `GlyphidStats`, `com.hbm.blocks.generic.
BlockGlyphid` / `BlockGlyphidSpawner`, `com.hbm.world.feature.GlyphidHive`,
`EntityGlyphidScout.expandHive` / `tick`, `MobConfig`, `EntityMappings` (ids and spawn egg
colours) and the original `en_US` / locale lang files.

## Entities (verified by `typesAndSpawnEggsAreRegistered`,
`attributesHitboxesAndDigValuesMatch`)

| variant | registry id | hitbox w x h | scale | HP | speed | attack | armour break | fire immune | dig reach / resistance | egg colours |
|---|---|---|---|---|---|---|---|---|---|---|
| Big Man Johnson | `hbm:entity_glyphid_nuclear` | 2.5 x 1.75 | 2.0 | 100 | 0.8 | 50 | `(a * 0.12)^2` | yes | 3 / 150 | `0x267F00 / 0xA0A0A0` |
| blaster | `hbm:entity_glyphid_blaster` | 2.0 x 1.125 | 1.25 | 35 | 1.0 | 10 | `(a * 0.25)^2` | no | 1 / 125 | `0xD83737 / 0xDBB79D` |
| Brenda | `hbm:entity_glyphid_brenda` | 2.5 x 1.75 | 2.0 | 250 | 1.2 | 50 | `(a * 0.12)^2` | yes | 3 / 150 | `0x4FC0C0 / 0xA0A0A0` |

All three use the NT stat bundles (`NT` threshold/DR = nuclear 10 / 0.5, blaster 2 / 0.15,
brenda 10 / 0.5), `xpReward = 5`, `MobType.ARTHROPOD` and the original 80 block tracking range /
update interval 3 (`80 / 16 = 5` chunks). Spawn eggs are `glyphid_nuclear_spawn_egg`,
`glyphid_blaster_spawn_egg`, `glyphid_brenda_spawn_egg`.

### Big Man Johnson behaviour

* Every 20 ticks: a reached `TASK_FOLLOW` becomes idle, build-hive without a target gets speed IV
  for 10 s, and `TASK_TERRAFORM` kills it immediately.
* Communication only reaches `EntityGlyphidScout` (`communicate` override).
* Death: the original `onDeathUpdate` becomes `tickDeath` (no vanilla 20 tick removal).
  `deathTicks` 90 applies health boost I (20 ticks) and fire resistance II (300 ticks) to **the
  nuclear itself once per nearby glyphid** — the original calls `addPotionEffect` on `this`, not
  the found bug; this is reproduced and tested. `deathTicks` 100 explodes with radius 25 and
  removes the entity; every 10 ticks the fstbmb ping plays.
* Explosion: `ExplosionVNT` -> `BlockAllocatorStandard(24)`, no block drops, entity + player
  damage, then the crater rim debris mutator. Values are exposed as `EXPLOSION_RADIUS = 25`,
  `ALLOCATOR_RESOLUTION = 24`, `FUSE_TICKS = 100`, `BUFF_TICK = 90`, `BUFF_RADIUS = 8`.
* `TYPE_INFECTED` keeps the entity/player damage but skips the block allocator (as in the
  original, which only sets the allocator in the normal branch).

### Blaster

Extends `EntityGlyphidBombardier`: ten acid bombs per salvo, 15 damage each, spread `i * 0.5`,
`v0 = 1.25`, the original high/low arc and prediction. The salvo body was extracted into
`fireSalvo(Entity)` (the tick still calls it at `tickCount % 60 == 1`), which lets the test fire it
deterministically.

### Brenda

On death: a 14 x 6, 80 tick pheromone mist (`hbm:entity_mist` with the pheromone flag) and twelve
plain `EntityGlyphid` grunts at her position, each moved by a gaussian offset. The gland drop is
the original 1-in-3 roll; the item is looked up at runtime like the behemoth drop. Pheromone buffs
for glyphids: speed II / haste II / strength II / resistance I / fire resistance I for 60 s and
regeneration I for 2 s, refreshed every tick.

## Hive blocks

| block id | original metadata | texture | hardness / resistance | loot |
|---|---|---|---|---|
| `hbm:glyphid_base` | 0 normal | `glyphid_base` | 0.5 / 0.0 | nothing |
| `hbm:glyphid_base_infested` | 1 infested | `glyphid_base_infested` | 0.5 / 0.0 | nothing |
| `hbm:glyphid_base_rad` | 2 radioactive | `glyphid_base_rad` | 0.5 / 0.0 | nothing |
| `hbm:glyphid_spawner` | 0 normal | `glyphid_eggs_alt` | 0.5 / 0.0 | 1–3 `egg_glyphid` + fortune |
| `hbm:glyphid_spawner_infested` | 1 infested | `glyphid_eggs_infested` | 0.5 / 0.0 | 1–3 `egg_glyphid` + fortune |
| `hbm:glyphid_spawner_rad` | 2 radioactive | `glyphid_eggs_rad` | 0.5 / 0.0 | 1–3 `egg_glyphid` + fortune |

`GlyphidSpawnerBlockEntity` is one block entity type shared by the three spawners; the subtype is
read from the block (`GlyphidSpawnerBlock.variant()`). It stores `initialSpawn` in NBT. The
spawner wave uses the original `MobConfig` **configuration defaults**:

| value | default | use |
|---|---|---|
| `swarmCooldown` | 2400 ticks | wave period |
| `spawnMax` | 50 | global loaded glyphid cap |
| `baseSwarmSize` | 5 | wave base |
| `swarmScalingMult` | 1.2 | soot scaling |
| `sootStep` | 50 | soot step |
| `scoutThreshold` | 1 | minimum soot for a scout |
| `scoutSwarmSpawnChance` | 3 | 1 in 4 roll (`nextInt(chance + 1) == 0`) |
| grunt / bombardier / brawler / digger / blaster / behemoth / brenda / johnson | `{50,-45,0}`, `{20,-15,1}`, `{10,30,1}`, `{-15,25,5}`, `{-5,40,5}`, `{-30,45,10}`, `{-50,60,20}`, `{-50,60,50}` | base, soot modifier, minimum soot |

Wave size `min(baseSwarmSize * max(swarmScalingMult * soot / sootStep, 1), 10)`, the
`size <= swarmAmount` loop and the 100 iteration cap are the original ones. Spawn positions are
seven vertical tries from `y - 2` to `y + 4`, with a gaussian `* 3` horizontal offset. An infested
spawner marks the whole wave infected; a radioactive spawner marks it radioactive and, as in the
original, ignores the “more than three glyphids nearby” guard.

## Hive generator and scout expansion

`GlyphidHive.generateSmall` carries the original 11 x 11 x 5 `schematicSmall` array (229 non-zero
cells, 21 base/spawner cells, 9 skull/loot cells), the `4 - j` layer order and the `-5 / -2`
offset. A scout now runs the full original sequence:

1. `expandHive`: 45 block search around the home position (60 in terraform), `minDistanceToHive`
   8 (20), heightmap surface, solid block below, not a hive block. Basalt switches the large hive
   (`useLargeHive`, high-priority waypoint) and halves `largeHiveChance`, applying speed IV for a
   minute. The nest waypoint has radius 5.
2. Every 10 ticks at the destination (`tickHiveBuild`, called from the original
   `tickCount % 10 == 0` guard): timer 1 creates the home retreat waypoint (1200 ticks, radius 6),
   applies slowness X for 40 s and hands the retreat task around; timer 5 runs the original power-5
   non-destructive explosion, generates the hive and removes the scout; the steps between hand out
   the follow task.
3. A Big Man Johnson within eight blocks switches the scout to the terraform task.

## Files

New Java:

* `port-1.20.1/src/main/java/com/hbm/port/entity/glyphid/EntityGlyphidNuclear.java`
* `.../EntityGlyphidBlaster.java`, `.../EntityGlyphidBrenda.java`
* `.../Glyphid2Registration.java`, `.../Glyphid2GameTests.java`
* `port-1.20.1/src/main/java/com/hbm/port/block/glyphid/GlyphidBaseBlock.java`
* `.../GlyphidSpawnerBlock.java`, `.../GlyphidSpawnerBlockEntity.java`, `.../GlyphidHive.java`

Modified Java (stage 1 framework, behaviour extended):

* `GlyphidRegistration` calls `Glyphid2Registration.register(modBus)` first.
* `GlyphidConfig` gains the spawner/wave constants from `MobConfig`.
* `EntityGlyphidScout` gets `expandHive`, `hasNuclearGlyphidNearby`, the build timer and the
  `tickHiveBuild` body.
* `GlyphidWaypoint` again exempts `EntityGlyphidNuclear`, as the original did.
* `GlyphidAcidMistEntity` gains the pheromone mode and NBT flag.
* `EntityGlyphidBombardier` extracts `fireSalvo`.

Resources: 6 blockstates, 6 block models, 6 item models, 6 block textures, the slice-local block
tag `data/hbm/tags/blocks/glyphid_hive.json`.

Lang: 12 keys for each of 10 locales in `lang_<code>.json` (entities 3, blocks 6, spawn eggs 3).
`fr_fr` falls back to `en_US` for the 9 entity/block keys because the original `fr_FR.lang` has no
glyphid entries at all; every other locale uses its original value. Spawn egg names are English in
all locales because 1.7.10 had no spawn egg items.

## Deviations (all deliberate)

1. **Metadata subtypes become block ids.** 1.20.1 has no block metadata, so the three glyphid
   base/spawner subtypes are six blocks (`glyphid_base`, `glyphid_base_infested`,
   `glyphid_base_rad`, `glyphid_spawner`, `glyphid_spawner_infested`, `glyphid_spawner_rad`), the
   same treatment `ColoredConcreteRegistration` uses. All three variants keep the original single
   display name.
2. **Per-position alternate textures are not selectable.** `BlockGlyphid` chose between
   `glyphid_base` / `glyphid_base_alt` (and the infested/rad pairs) from an `(x, y, z)` hash.
   1.20.1 blockstates cannot reproduce that, so each subtype uses the first texture; the `_alt`
   textures are not shipped. This is cosmetic only.
3. **Step sound.** `Material.coral` + `ModSoundTypes.flesh` (`hbm:block.flesh`) becomes
   `SoundType.WART_BLOCK`; the port has no `block.flesh` sound entry. Hardness 0.5 and blast
   resistance 0 are exact.
4. **No pickaxe entries.** The original blocks use `Material.coral` and `setHardness(0.5F)` with
   no harvest tool, so they remain hand-breakable and no `mineable/pickaxe` entry is added (that
   would make pickaxes faster). The six blocks are grouped in the slice-local tag
   `hbm:glyphid_hive`; no shared tag or shared lang file is edited.
5. **Loot.** 1.20.1 loot functions cannot express “1 + rand(3) + fortune” (they only offer random
   bonus formulas), so `GlyphidSpawnerBlock.getDrops` and `GlyphidBaseBlock.getDrops` compute the
   exact original results. No loot-table JSON is shipped for them.
6. **Spawner position check.** The original `getCanSpawnHere` is reproduced directly in
   `canSpawnHere` (difficulty, block collision, liquid). `Mob.checkSpawnRules` was observed to
   reject even an empty far-away column in the 1.20.1/Forge runtime, and the original spawner
   never used the spawn-placement hook. The original entity-collision component
   (`checkNoEntityCollision`) has no direct `noCollision` equivalent and is not reproduced;
   block collision and liquid match.
7. **Spawner counting.** `worldObj.loadedEntityList` becomes `ServerLevel.getAllEntities()` for the
   50 glyphid cap. The original clears `initialSpawn` before the scout roll, making that check
   always true; this is reproduced literally.
8. **Hive worldgen feature is not registered.** `HbmWorldGen`’s 1-in-`hiveSpawn` (256) overworld
   placement would be a placed feature + biome modifier. It is left out on purpose (the
   `deco_loot` block and `LootGenerator` are not ported, and a worldgen hive can spawn waves in
   unrelated game-test chunks); the generator itself is complete and is used by the scout build
   sequence. The blocks are kept.
9. **Hive loot positions.** `GlyphidHive` case 3 originally placed a skeleton skull, bone loot or a
   glyphid loot block. Without `deco_loot`/`LootGenerator`, the skull keeps its random rotation and
   the two loot cases become hive wall. The unused `loot` parameter is kept for signature fidelity;
   the original’s `z + k - 5` typo in the deco_loot branch is irrelevant without that block.
10. **Nuclear explosion internals.** `ExplosionVNT` is not ported; the same allocator (24
    resolution), radius 25, power step and resistance cost come from `BombExplosion.allocate`, and
    the entity damage uses the original vanilla formula (`(knockback² + knockback) / 2 * 8 * 50 +
    1`) with the port’s line-of-sight density approximation. `BlockMutatorDebris(volcanic_lava_
    block)` becomes `minecraft:magma_block` because the volcanic lava block is not ported. The
    muke particle packet, the balefire polaroid roll and the giblet packet are not ported; the two
    sounds use variable-range `hbm:weapon.mukeexplosion` / `hbm:weapon.fstbmb_ping` events.
11. **Infected nuclear maggots.** `EntityParasiteMaggot` is not ported, so the infected branch only
    keeps the entity damage; the block allocator is correctly skipped as in the original.
12. **Brenda.** The gland fluid subtype (`Fluids.PHEROMONE` as the 1.7.10 damage value) has no
    1.20.1 item equivalent; the gland is a plain stack, looked up at runtime so it appears when the
    disperser stage registers `hbm:glyphid_gland`. The `moveEntity` shove becomes
    `move(MoverType.SELF, ...)`. The mist reuses the stage 1 `hbm:entity_mist` with a pheromone
    boolean instead of a fluid id data watcher.
13. **Fire immunity** is a property of the 1.20.1 `EntityType` builder (`.fireImmune()`), not an
    entity field; it is set for nuclear and Brenda and verified by the test.
14. **Radioactive subtype** still does not re-apply the 1.7.10 speed x2 / damage x5 attribute
    multipliers, matching the stage 1 decision (they were applied at attribute-construction time
    and were effectively never active). The spawner does apply the original subtype to each wave.
15. **Recipes**: the original has no crafting recipes for the hive blocks or egg; everything is
    creative-only. The anvil egg-cracking recipe belongs to the anvil slice and is not touched.
16. **Client rendering**: no mob renderers/models are added, consistent with stage 1; block models
    and textures are complete.
17. **Tests use far coordinates** (200,000+) and force-load the 3 x 3 surrounding chunks, and the
    spawner wave test clears leftover loaded glyphids because the original 50 mob cap is global.
    The hive test expects the exact 229 non-zero schematic cells.

## Tests

`Glyphid2GameTests` (9 tests, all green in the recorded run):

1. `typesAndSpawnEggsAreRegistered` — three ids, monster category, spawn eggs map to the types.
2. `attributesHitboxesAndDigValuesMatch` — HP/speed/damage, xp, arthropod, fire immunity, hitbox,
   scale, five armour plates, stats bundle, dig values, Brenda's 50 melee damage.
3. `nuclearFuseAndDeathBuffMatch` — constants, no early removal, tick 90 self buff (health boost I
   1 s, fire resistance II 15 s), removal only at tick 100.
4. `nuclearExplosionCratersAndDamages` — radius-25 block removal, entity damage, out-of-range block
   untouched, infected branch leaves the crater intact.
5. `blasterFiresTheOriginalSalvo` — ten bombs, each 15 damage.
6. `brendaDeathLeavesPheromonesAndGrunts` — one 14 x 6 / 80 tick pheromone mist, twelve grunts,
   all six buffs with the original durations/amplifiers.
7. `hiveBlocksLootAndSpawnerWaveMatch` — six block ids, hardness/resistance, block items, exact
   base/spawner drops, the initial wave (>= 6), deterministic soot-0 swarm (only grunts, infected
   and radioactive subtype propagation), infested and radioactive spawner variants.
8. `hiveSchematicAndScoutExpansionMatch` — exact 229-block normal hive, infested hive uses only
   infested blocks + skulls, scout expansion, timer 1 slowness X 40 s, timer 5 hive + removal.
9. `hiveStateSurvivesNbt` — spawner `initialSpawn` and the pheromone mist type/area.

## Build / test

```
cd port-1.20.1
Remove-Item -Recurse -Force run
.\gradlew.bat build runGameTestServer --console=plain
```

Final run: `1137 GAME TESTS COMPLETE`, `All 1137 required tests passed :)`,
`BUILD SUCCESSFUL in 5m 58s` (1128 pre-existing + 9 glyphid stage 2 tests). The recorded tail is in
`TEST_OUTPUT.txt`; long progress bars are elided there. One earlier run was lost to the
pre-existing intermittent `landminetriggersonlywhenprimed`; the unchanged tree then passed. The
explosives notes already document that family of flaky tests.
