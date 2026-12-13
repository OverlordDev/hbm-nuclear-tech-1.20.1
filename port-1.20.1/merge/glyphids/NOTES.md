# Glyphid stage 1 — base, scout, brawler, bombardier, digger, behemoth

Slice root: `com.hbm.port.entity.glyphid` (port project `port-1.20.1`).
Original source of truth: `com.hbm.entity.mob.glyphid.EntityGlyphid`, `EntityGlyphidScout`,
`EntityGlyphidBrawler`, `EntityGlyphidBombardier`, `EntityGlyphidDigger`,
`EntityGlyphidBehemoth`, `GlyphidStats`, `com.hbm.entity.logic.EntityWaypoint`,
`com.hbm.entity.projectile.EntityAcidBomb` / `EntityChemical`, `com.hbm.entity.effect.EntityMist`,
`com.hbm.entity.EntityMappings` (ids, tracking ranges, spawn egg colours) and the `en_US.lang`
entity/item/death keys.

## Mobs (verified by `attributesMatchTheOriginalStatTable`, `hitboxesScalesAndDigValuesMatch`)

| variant | registry id | hitbox w x h | scale | HP | speed | attack | armour break roll | meat drop | dig reach / resistance |
|---|---|---|---|---|---|---|---|---|---|
| grunt | `hbm:entity_glyphid` | 1.75 x 1.0 | 1.0 | 20 | 1.0 | 2 | `(a * 0.6)^2` | 2 | 1 / 100 |
| scout | `hbm:entity_glyphid_scout` | 1.25 x 0.75 | 0.75 | 20 | 1.5 | 5 | `a^2` | 0 | 1 / 75 |
| brawler | `hbm:entity_glyphid_brawler` | 2.0 x 1.125 | 1.25 | 35 | 1.0 | 10 | `(a * 0.25)^2` | 2 | 1 / 125 |
| bombardier | `hbm:entity_glyphid_bombardier` | 1.75 x 1.0 | 1.0 | 15 | 1.0 | 2 | `(a * 0.6)^2` | 2 | 1 / 100 |
| digger | `hbm:entity_glyphid_digger` | 1.75 x 1.0 | 1.3 | 50 | 1.0 | 10 | `(a * 0.25)^2` | 2 | 1 / 130 |
| behemoth | `hbm:entity_glyphid_behemoth` | 2.5 x 1.5 | 1.5 | 125 | 0.8 | 25 | `(a * 0.15)^2` | 2 | 2 / 150 |

Damage threshold and resistance (`GlyphidStatsNT`, threshold = multiplier x plates / 5):
grunt 1 / 0.1, bombardier 1 / 0.1, brawler 2 / 0.15, digger 3 / 0.20, behemoth 5 / 0.35,
scout 0.5 / 0.5. All mobs spawn with five armour plates (`0b11111`), `xpReward = 5`
(`EntityMob.experienceValue`) and `MobType.ARTHROPOD`.

Auxiliary entities: `hbm:entity_waypoint` (0.6 x 1.8, tracking 250), `hbm:entity_acid_bomb`
(0.25, tracking 1000), `hbm:entity_chemthrower_splash` (0.25, tracking 1000), `hbm:entity_mist`
(10 x 4, tracking 250). Mobs use the original 80 block tracking range and update interval 3;
1.20.1 counts chunks, so the values are `80 / 16 = 5`, `1000 / 16 = 62`, `250 / 16 = 15`.

## Behaviour ported

* **Base**: task state machine (`TASK_IDLE` .. `TASK_DIG`) with home/task/waypoint coordinates,
  `setCurrentTask`/`carryOutTask`/`communicate`/`expandHive`/`isAtDestination`, the waypoint
  entity, retreat and follow hand-out, digging (obstruction ray, dig waypoint, shell explosion
  without drops), wall climbing (`DW_WALL`), armour plate bits (`DW_ARMOR`), subtype
  (`DW_SUBTYPE`), `getCurrentDTDR`, `onDamageDealt`/`breakOffArmor`, 16 block targeting (128 with
  extended targeting), the every-100-tick `(id + ticks) % 100` re-target with the `id % 3` rule,
  blindness clearing, despawn rule (`no target && idle && ticks > 100`), spawn rule (not peaceful,
  no collision, no liquid), no cobweb slowdown, the 15 tick swing and the woodbreak armour sound.
* **Scout**: poison III for 200 ticks on every hit, 10 block target search, no extended targeting,
  light level <= 7 without the vanilla random roll, build-hive task bookkeeping,
  `canBuildHiveHere()` scanning for `hbm:glyphid_base`, retreat task (speed IV 20 s, speed
  slowdown removal, home waypoint), terraform ranges (60 / 20), `playerBaseDirFinder`.
* **Brawler**: the body leap every `80 + rand(30)` ticks with the original `v0 = 1.5`,
  `g = 0.01`, 60 tick prediction, `len < 3` guard and `-pitch / 3.5` muzzle adjustment; fall
  damage of 10 or less is ignored.
* **Bombardier**: five acid bombs per salvo, `v0 = 1`, gravity 0.04, high arc beyond 20 blocks,
  prediction 60/20, spread `i * 1.0`, 5 damage per bomb.
* **Digger**: ground slam every 120 ticks over the original six block corridor plus eight lower
  passes, destroying blocks below the `concrete` resistance with no block entity.
* **Behemoth**: 120 tick breath / 120 tick pause cycle, `moveSlowdown` 6 for 2 s per attack tick,
  acid spray from the eyes at speed 1.5, 100 tick swing, 10 x 4 / 120 tick acid mist on death.

## Deviations and unported dependencies (all deliberate)

1. **Hive construction** needs `GlyphidHive.generateSmall`, `glyphid_base` and
   `glyphid_spawner`, which belong to the hive stage. `expandHive()` therefore returns `false`
   and no scout starts the five-step build sequence; `canBuildHiveHere()` is ported so that stage
   only has to fill in the structure. `hasNuclearGlyphidNearby()` returns false (Big Man Johnson
   is not part of this stage).
2. **Infected death maggots** (`EntityParasiteMaggot`) and the giblet particle packet are not
   ported, so `onDeath` is not overridden. The infected subtype still applies poison II and
   nausea on hit.
3. **Blindness lantern breaking** is dropped (no lantern block in the port); the rest of
   `onBlinded` (clear target, stop navigation) is ported. `fleeingTick` has no 1.20.1 equivalent.
4. **Dig explosion**: `ExplosionVNT` is not ported, so `digExplosion` runs the same 16 x 16 x 16
   shell raycast with the 0.3 block step, the same resistance cap, no drops and no entity or
   player damage.
5. **Digger rubble**: `EntityRubble` is not ported; the ground slam removes the blocks directly
   instead of throwing debris projectiles.
6. **Partial paths**: `PathFinderUtils` has no 1.20.1 equivalent; `PathNavigation.moveTo` is used
   without the original `maxDist` clamp.
7. **High priority waypoints** set the original `entityToAttack = waypoint`, which 1.20.1 cannot
   represent (`setTarget` takes a `LivingEntity`); the port clears the target and navigation.
8. **Damage resistance**: the global `DamageResistanceHandler` is not ported. Its glyphid
   contribution (threshold/resistance from `getCurrentDTDR`, the "threshold cancels the hit"
   rule, `onDamageDealt`) is applied inside `hurtSuperclass`; armour piercing from items does not
   exist yet. `isDamageAbsolute`/`isUnblockable` map to `BYPASSES_ARMOR` /
   `BYPASSES_INVULNERABILITY`. Note that 1.20.1 tags `minecraft:generic` as armour-bypassing
   while 1.7.10's generic source was not.
9. **Acid damage**: `ModDamageSource.acid` and `s_acid = "acidPlayer"` become the data-driven
   damage types `hbm:acid` and `hbm:acid_player` (`data/hbm/damage_type/*.json`, messages
   `death.attack.acid` / `death.attack.acid_player`). `EntityChemical` and `EntityMist` are
   reduced to sulphuric-acid specialists (`entity_chemthrower_splash`, `entity_mist`): the
   corrosive rating 50 gives `50/50 = 1` splash damage and `50/60 = 0.8333` cloud damage per tick
   through the i-frame bypass, and the cloud extinguishes. Armour suit damage, fluid particles and
   the generic fluid/trait handling are not ported.
10. **Behemoth gland**: `ModItems.glyphid_gland` belongs to the disperser weapon stage, so the
    item is looked up at runtime; until that stage exists only the base meat drop happens. The
    1.7.10 damage-value subtype (sulphuric acid id) has no 1.20.1 item equivalent.
11. **`getScale()` is `getGlyphidScale()`** because `LivingEntity.getScale()` in 1.20.1 means
    rendering/hitbox scaling.
12. **Shuffle**: `Collections.shuffle` on the global RNG becomes a Fisher-Yates shuffle on the
    entity RNG (same distribution).
13. **Sounds**: the original overrides no ambient/hurt/death sound, so the 1.7.10 defaults
    (`game.neutral.hurt` / `game.neutral.die`) map to the 1.20.1 living-entity defaults; only the
    `mob.zombie.woodbreak` armour sound is ported (`ZOMBIE_BREAK_WOODEN_DOOR`).
14. **Client**: no renderers, models or entity textures are added, so the mobs are invisible until
    a client stage ships them; all server-side behaviour is complete.
15. **70K table**: `GlyphidStats.Table70K` keeps the original data, but `getStats()` always returns
    the NT table (the original selector does the same), so its handler is not reproduced.
16. **Spawn eggs**: 1.20.1 has one item per entity, so the six eggs are `glyphid_spawn_egg`,
    `glyphid_scout_spawn_egg`, ... with the original `EntityMappings.addMob` colours. They go to
    the spawn-eggs creative tab; `egg_glyphid` stays the original plain item in the food tab.
17. **Spawning**: the original adds no biome spawn entries. `SpawnPlacements` is registered as
    `ON_GROUND` with the original predicates, and `PollutionHandler.rampantScoutPopulator` is
    ported as `GlyphidSpawns` behind `GlyphidConfig.RAMPANT_NATURAL_SCOUT_SPAWN` (default false,
    so it does nothing until the port gains configuration). The handler filters on the monster
    category because the 1.20.1 event carries one.
18. **Subtype attribute multipliers**: 1.7.10 applied speed x2 / damage x5 when the subtype was
    `TYPE_RADIOACTIVE` at attribute-construction time, which was always normal in practice; the
    port keeps the subtype data and does not re-apply those multipliers at runtime.
19. **Waypoint debug particles** (`MobConfig.waypointDebug`, `AuxParticlePacketNT`) are not ported.

## Tests

`GlyphidGameTests` (17 tests, all green in the recorded run): registration ids, spawn egg mapping
and a functional spawn-egg placement, the full attribute table, hitboxes/scales/dig values, melee
damage per variant plus the swing gate, scout/infected on-hit effects, bombardier salvo values
and the original acid projectile physics, behemoth breath and death mist, acid damage types and
i-frame bypass, meat drop counts and the actual item drop, armour threshold and plate break-off,
NBT task and armour persistence, waypoint task hand-out, spawn/despawn rules, the scout light
rule and the brawler leap / digger ground slam.

The pre-existing `fusevaluesandtriggersmatchoriginal` and `landminetableanddamagematchoriginal`
tests (explosives stage) were observed to fail intermittently in runs of the enlarged suite and
passed in the recorded runs. They touch no glyphid code: their entities are spawned at fixed
`far()` coordinates from a `getChunk`-loaded chunk, which is sensitive to chunk ticket state and
to server stalls during the remote chunk generation.

## Build / test command

```
cd port-1.20.1
Remove-Item -Recurse -Force run
.\gradlew.bat build runGameTestServer --console=plain
```

Recorded run: `1108 GAME TESTS COMPLETE`, `All 1108 required tests passed :)`,
`BUILD SUCCESSFUL in 5m 40s` (1091 pre-existing tests + 17 glyphid tests). After the acid
projectile physics values were moved into named constants, the same suite was run again and
reported `All 1108 required tests passed :)` with `BUILD SUCCESSFUL in 4m 53s`; the tail recorded
in `TEST_OUTPUT.txt` is the earlier run. Progress bars longer than 120 characters are elided
there.
