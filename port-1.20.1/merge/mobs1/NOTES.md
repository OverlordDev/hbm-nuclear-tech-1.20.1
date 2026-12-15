# mobs1 — reserved mobs, BOT Prime, rubble, glyphid renderers

Scope: the remaining original mobs of audit §E item 15 — the 3 crabs, the 5 creeper variants,
`EntityParasiteMaggot`, `EntityRubble`, BOT Prime head/body with `spawn_worm`, and the missing
glyphid stage 1+2 client renderers/models. New package `com.hbm.port.entity.mob` (+ `botprime`
and `client` subpackages mirroring the original layout). `MobRegistration.register(IEventBus)` is
guarded and self-registers from `FMLConstructModEvent`; `HbmPort.java` is untouched, so the merge
step only has to know the guard makes a direct `MobRegistration.register(modBus)` call a no-op.
No existing lang JSON, `MaterialGameTests`, originals, or unrelated tests were edited. The two
consented edits outside the new package are the Bobmazon `spawn_worm` offer (below) and the
assembly-count assertions its recipe legitimately changes.

## Mob / entity table (exact original ids, sizes, tracking, attributes)

Tracking: `addMob` = 80 blocks / interval 3 (here 5 chunks); `addEntity` rubble/BOT = 1000 / 1
(here 62 chunks); phosgene mist mirrors `entity_mist` 250 / 3 (15 chunks). Movement-speed and
health attributes are the original `SharedMonsterAttributes` values verbatim.

| id | class | size | HP | speed | damage / behaviour | drops |
|---|---|---|---|---|---|---|
| `entity_cyber_crab` | `EntityCyberCrab` | .75×.35 | 4 | .75 | panic .75, wander .5, ranged {0.5, 60t, 15} dmg-3 bullet; targets player + living excl crabs/creepers; tau-immune; 10 dmg/tick in water/wet/fire; death explosion 0.1 | none |
| `entity_tesla_crab` | `EntityTeslaCrab` | .75×1.25 | 10 | .5 | zap r3 every tick (heals taint +15 / tesla +10, powers creepers, electricity otherwise) | rare (1/200) `coil_copper` |
| `entity_taint_crab` | `EntityTaintCrab` | 1.25×1.25 | 25 | .5 | zap r10 + radiation (10t, amp 15) to non-crabs in ±5 box; ranged {0.5, 5t, 5–50} flame 7.62; death explosion 3.0 | `coil_copper` always, rare `coil_magnetized_tungsten` |
| `entity_mob_nuclear_creeper` | `EntityCreeperNuclear` | .6×1.7 | 50 | .3 | fuse 75; rad/mud damage heals; contaminates ±5 at .25/tick; regen 1/10t; powered = MK5 `statFac(50)`, unpowered = `ExplosionNukeSmall` MEDIUM/SAFE | gunpowder 1–3, 1/3 `coin_creeper`, skeleton/ownerless-arrow kill → NUKE_STANDARD ammo |
| `entity_mob_tainted_creeper` | `EntityCreeperTainted` | .6×1.7 | 15 | .35 | rad-immune; regen 1/10t; explosion 5.0 + taint conversion (255 tries/15³ powered, 85/7³ otherwise, griefing only) | gunpowder 1–3 |
| `entity_mob_phosgene_creeper` | `EntityCreeperPhosgene` | .6×1.7 | 20 | .25 | fuse 20; flat −4 damage (non-absolute); explosion 2.0 + phosgene mist (10×5, 150t) | vanilla gunpowder |
| `entity_mob_volatile_creeper` | `EntityCreeperVolatile` | .6×1.7 | 20 | .25 | VNT 7 (14 powered) bulkie→slag, entity range mod .5; spawns ≤Y40 overworld | `sulfur` 2–4, `stick_tnt` 1–2 |
| `entity_mob_gold_creeper` | `EntityCreeperGold` | .6×1.7 | 20 | .25 | VNT 7 (14 powered) bulkie→gold ore, range mod .5; spawns ≤Y40 overworld | `crystal_gold` ×3 (5+rand(6+2·loot) if player-killed) |
| `entity_parasite_maggot` | `EntityParasiteMaggot` | .3×.7 | 8 | 1.0 | dmg 2, follow 16, arthropod, any-light spawns, player hunt | none |
| `entity_rubble` | `EntityRubble` | .25×.25 | — | — | throwable gravity .03; stored block id+meta (synced + NBT); 15 `hbm:rubble` damage on hit; discard on impact after 2 ticks, `block.debris` 1.5/1.0 | — |
| `entity_balls_o_tron` | `botprime/EntityBOTPrimeHead` | 3×3 | 15000 | .15 | kb-res 1, fire-immune, no-physics burrowing; 74 segments on spawn; regen 1/6t targeted, 4/6t unhit; 30t laser volley (5×35–60); contact 1000; 150 range, 128 player scan | `coin_worm` to players within 200 on death; 1000 XP |
| `entity_balls_o_tron_seg` | `botprime/EntityBOTPrimeBody` | 2×2 | 15000 | .7* | follow range 70, segment dist 3.5, max speed 1.4; contact 75% victim HP; potion-immune; orphan −1999 HP + 1/60 explosion 2.0; body bolt 15–25 every 10 attack ticks (−20 reset) | — (damage redirects down the segment chain to the head) |
| `entity_phosgene_mist` (new id) | `EntityPhosgeneMist` | 10×5 dyn | — | — | phosgene `EntityMist` branch: cloud damage 4·intensity every 20t in the original quadrant box | — |

\* Body speed is the Monster supplier default (0.7): the original `EntityBOTPrimeBase` sets only
health/knockback resistance, and segment motion is driven by `maxBodySpeed`, not the attribute.

Creepers share `MobCreeperBase`: 1.20.1 `explodeCreeper()` is private and `maxSwell` has no
setter, so the fuse is written through the `Fuse` NBT round-trip the ported tesla coil uses for
`powered` (plus `ExplosionRadius` 0 as a fizzle safety net) and the swell is intercepted one tick
before `maxSwell` via `getSwelling(0) >= 1.0` with the direction flag up. Drops for nuclear/tainted
follow the original effective path (creeper gunpowder super-drop; their TNT `getDropItem` overrides
are shadowed by the overridden `dropFewItems` in 1.7.10). Achievements (`bossCreeper`, `bossWorm`)
have no ported advancements and are dropped.

## Items, spawn eggs, recipes, natural spawns

- Spawn eggs (Forge, `addMob` colours, glyphid precedent ids): `cyber_crab_spawn_egg`,
  `tesla_crab_spawn_egg`, `taint_crab_spawn_egg`, `nuclear_creeper_spawn_egg`,
  `tainted_creeper_spawn_egg`, `phosgene_creeper_spawn_egg`, `volatile_creeper_spawn_egg`,
  `gold_creeper_spawn_egg`, `parasite_maggot_spawn_egg`. Rubble/BOT had no eggs in the original.
- `spawn_worm` item: port of the worm branch of `ItemChopper` (block use + liquid right-click,
  custom-name carry-over, survival consume, verbatim tooltip lines; chopper/UFO/duck branches
  remain unported with their entities). Model `models/item/spawn_worm.json` + copied texture.
  Creative tab: spawn eggs tab (original consumable tab has no port equivalent).
- Assembly recipe `ass.ballsotron` (`data/hbm/recipes/assembly/ass_ballsotron.json`, duration
  1200, power 100): welded titanium plate ×32, rubber ingot ×64, motor ×64, dense gold wire ×64,
  uranium block ×10, mech key ×1 → `spawn_worm` ×1 — the exact original `AssemblyMachineRecipes`
  row. This changes the assembly counts asserted in five existing test classes: **523 → 524**
  recipes, **520 → 521** plate-pool available, and the copper-menu sorted index **453 → 454**
  (`AssemblyDataGameTests`, `AssemblyFluidGameTests`, `AssemblyGameTests`,
  `PartsAutoGameTests`, `PipesGameTests`). Chemplant (81/1) and anvil (112) counts are untouched.
- Natural spawns: the three original `addSpawn` lists as `forge:add_spawns` biome modifiers
  (`spawn_phosgene_creeper.json` weight 5, `spawn_volatile_creeper.json` 10,
  `spawn_gold_creeper.json` 1; 1–1, `#minecraft:is_overworld` — the original mushroom-island
  exclusion is not expressible in the tag). Placement predicates enforce the original rules
  (phosgene overworld-only; volatile/gold overworld ≤ Y40).
- No crab-meat/shell or other new drop items exist in the originals; crab drops are the coils
  above, all already registered by earlier slices (`coil_copper`, `coil_magnetized_tungsten`,
  `coin_creeper`, `coin_worm`, `crystal_gold`, `stick_tnt`, `sulfur`).

## Renderers and assets

Client registration in `client/MobClient` (`Dist.CLIENT` mod-bus subscriber, drone pattern):
all 13 new types plus glyphid stages 1+2 (present in the port since `glyphids`/`glyphid2` but
invisible until now). GL pose math (glyphid arms/jaws/legs, crab OBJ flips/swings, worm
yaw/pitch) is reproduced transform-for-transform through `PoseStack`; crabs' zap beams
(`BeamPronter`) are not drawn (no ported beam renderer, and the target list was never synced in
the original either). Cyber crab uses a generated-from-original box `LayerDefinition`
(`CrabModel`, leg-swing animation included, `mirror` dropped); rubble uses `RubbleModel` with the
stone fallback texture (the original block-icon lookup by id/meta has no 1.20.1 equivalent; the
stored block/meta stay synced). Creeper variants use `MobCreeperRenderer` (vanilla swell/powered
flash; the original swell multiplier 5 on nuclear and the animated powered overlay pass — whose
phosgene/volatile/gold overlay path does not even exist in the original assets — are not
reproduced). BOT laser/bolt are hitscan electricity rolls (35–60 ×5 head, 15–25 body, from
`GunNPCFactory`; the MK3 bullet type and `s_laser` damage type are unported) behind the original
30/10-tick counters; the boss bar is not ported. Glyphid rendering was **not visually verified**
in a running client (dedicated-server suite only), like every other port slice.

Byte-identical copies from the originals (SHA-256 verified by the asset GameTest): 23 entity
textures (`Crab.png`, both crab skins, 7 creeper skins, parasite maggot, both mark-zero skins,
10 glyphid skins), `mini_nuke.png`, `spawn_worm.png`, mob OBJs (`glyphid`, `teslacrab`,
`taintcrab`, `bot_prime_head`, `bot_prime_body`) and `projectiles.obj` (MiniNuke group).

## Loot / Bobmazon

`LootPoolsPile`/`LootGenerator` contain no crab/creeper/worm entries in the originals, so no loot
changes were needed. `BobmazonOffers` SPECIAL skipped entry 39 (`spawn_worm`, "item not ported")
is now the retained offer `hbm:spawn_worm` ×1, STEEL, 10 caps, source index 39 (original
`BobmazonOfferFactory` line 99), inserted between Pu-239 (16) and sat_laser (41). Consequential
expectation updates in `BobmazonGameTests`: SPECIAL 18 → 19 offers, skipped 37 → 36, caps
113 → 123, STEEL offers 14 → 15, single-item offers 4 → 5, page count 5 → 6 (page clamp 99 → 6),
electronium index 17 → 18, hidden-catalog purchase index 14 → 15. Original totals (34 standard /
55 special) are preserved.

## Tests

`MobGameTests` (`@GameTest(batch = "mobs1")`, 15 tests): registration/ids/sizes/attributes +
egg colours; cyber targeting + bullet damage; tesla zap heal/damage (direct zap call);
taint radiation effect/amplifier; water death; creeper explosions (gold ore + slag conversion,
phosgene mist spawn, taint conversion, nuclear cow kill); creeper drops (gunpowder, coin loop,
3× crystal, sulfur/stick ranges); maggot arthropod + hunt movement; rubble block/meta carry +
impact; `spawn_worm` item use (consume, 74 segments, head id chain); BOT head volley + body bolt
(direct `laserAttack` calls — the 30-tick hunt loop cannot be tick-exercised because the head
flies through the 5-high test structure); `ass.ballsotron` recipe; byte-identical assets
(size + SHA-256 prefix); client registration class presence from compiled bytes (client classes
cannot load on the dedicated server); hunter-chopper still-absent scope guard.
Behaviour tests tick entities synchronously instead of idle-waiting: parallel `mobs1` structures
sit within the nuclear test's 55-block damage radius, so idle windows were raided by the
neighbouring explosion (diagnosed via `explosion.player` last-damage-source).

Final verification: `.\gradlew.bat build runGameTestServer` after deleting `run/world` —
**BUILD SUCCESSFUL, 2214 tests complete, 0 failures** (see `TEST_OUTPUT.txt`). The known flakes
(incl. `nukeentitiesbecomevisibleafterthechunkticks`) passed this run without weakening.

## Deviations / not ported

- Crab ranged fire uses ported `BulletMK4Entity` (cyber: G12 config, damage 3, inaccuracy 2;
  taint: R762_FMJ, damage 10 aimed by rotation) instead of legacy `EntityBullet`/Sedna MK4
  originals; tau immunities check the `tau` message id (no ported tau damage type).
- `EntityParasiteMaggot` step-silence and the glyphid infected-death maggot spawn (owned by the
  glyphid slice) are not wired; rubble spawn call sites (jungle traps, digger slam) belong to
  those slices. Rubble air drag is vanilla throwable drag, not the original no-drag.
- BOT Prime: no boss bar/achievements; `getEyeHeight` is final in 1.20.1 so the half-height eye
  is dropped; segment flight uses `travel` drag after vanilla travel (original `moveFlying`
  input was ~zero for the worm); `laserAttack` was widened to public for the direct-call test.
- Phosgene mist registers as `hbm:entity_phosgene_mist` (chlorine-mist precedent; `entity_mist`
  is the glyphid acid cloud in the port). Gas-mask GAS_LUNG protection is unported everywhere.
- Volatile/gold sphere conversion approximates `ExplosionVNT`+`BlockMutatorBulkie` (resistance
  ≤ 60 → target block, proportional entity damage); taint conversion loses the 1.7.10 metadata
  ranges (single `hbm:taint` state); nuclear SAFE branch (non-griefing) deals entity damage only.
- Portal/dimension spawn rules beyond the placement predicates (mushroom-island exclusion) are
  noted above; `getMaxSafePointTries` has no 1.20.1 hook (kept as a value method on the crab).
