# Remaining radiation and contamination blocks (rad2)

Package: `com.hbm.port.block.rad2`. Entry point: `Rad2Registration.register(IEventBus)`, guarded and self-registered from `FMLConstructModEvent` through `@Mod.EventBusSubscriber`; `HbmPort.java` is not edited. All six original `ModBlocks` entries used `setCreativeTab(null)`, so the six block items are registered but not added to any creative tab. The original `GeneralConfig.enableVirus` entry (`1.21_enableVirus`, default **false**) is exposed as `enableVirus` in the slice server config `hbm-rad2.toml`.

## Per-block values and mechanics

Original sources: `com.hbm.blocks.bomb.Balefire`, `CrystalPulsar`, `CrystalVirus`, `DigammaMatter`, `DigammaFlame`, `BlockTaint`; `com.hbm.blocks.ModBlocks`; `com.hbm.explosion.ExplosionChaos.hardenVirus`; `com.hbm.util.ContaminationUtil`; `com.hbm.extprop.HbmLivingProps`; `com.hbm.lib.ModDamageSource`. H/R are the declared hardness and resistance passed to the port properties; sound is the original default `soundTypeStone` (all six blocks use stone). Light is 0 unless noted.

| ID | 1.7.10 class | H/R | Light | Tick | Drops | Original mechanics in the port |
|---|---|---|---:|---|---|---|
| `balefire` | `Balefire` (extends `BlockFire`) | 0/0 | 15 | random + scheduled | none (empty table) | `age` 0..15. Server placement on a sturdy top face or next to a flammable block schedules `30 + rand(10)`; unsupported placement/neighbor update removes it. Each scheduled/random tick obeys `doFireTick`: unsupported fire removed, age < 15 reschedules, fires with neither support nor flammable neighbor are removed, age 15 never spreads/ages. `tryCatchFire` on the six neighbors uses chances 500 for X/Z and 300 for Y against Forge flammability; a catch places age + 1 and primes TNT. The 7x7x6 scan (x/z -3..3, y -1..4 excluding self) first lowers higher-age balefire to age + 1, then for air with flammable neighbors uses max fire-spread speed, `(chance + 40 + difficulty*7) / (age + 30)`, `fireLimit = 100 + (iy > y+1 ? (iy-(y+1))*100 : 0)`, and `rand(fireLimit) <= adjusted` to place age + 1. Contact calls `setSecondsOnFire(10)` and gives living entities radiation 100 ticks amplifier 9. Client brightness `1 - age/30` via `Rad2Client`; smoke/sound particles approximated from `BlockFire.randomDisplayTick`. |
| `crystal_pulsar` | `CrystalPulsar` | 15/infinity | 0 | none | self (1) | On server neighbor update runs `hardenVirus` with radius 10: xx/yy/zz each from -10 to 9 inclusive, `xx²+yy²+zz² < r²/2 = 50` (strict, asymmetric bounds kept), replacing `crystal_virus` with `crystal_hardened` (flag 3). The original client branch only ran when adjacent to a virus; the port is server-only. |
| `crystal_virus` | `CrystalVirus` | 15/infinity | 0 | random + scheduled | self (1) | `enableVirus` default false. When enabled, updateTick (port `randomTick` and `tick`) checks neighbors in +X,+Y,+Z,-X,-Y,-Z order and converts every neighbor that is not air, Dark Crystal, Hardened Dark Crystal or Pulsating Crystal to Dark Crystal, then converts self to Hardened Dark Crystal (all flag 3). Neighbor update converts self to Hardened Dark Crystal when all six neighbors are in the air/virus/hardened/pulsar set. |
| `digamma_matter` | `DigammaMatter` | -1/18000000 | 0 | scheduled | self (1) | `age` 0..15. `onPlace` schedules `10 + static rand(40)`. Tick removes self; age >= 7 stops; otherwise every neighbor at Manhattan distance 1 or 2 that is not already digamma matter becomes the same block at age + 1 (flag 3; each new block schedules its own tick through `onPlace`). No collision; selection shape re-randomized every query as `rand(9)/16` or `1 - rand(9)/16` for the six bounds in original argument order. |
| `fire_digamma` | `DigammaFlame` | 0/150 | 15 | none | none (empty table) | Must survive on a sturdy top face below; neighbor update removes it when support is gone. No collision/collidable, no drops, selection bounds full cube, replaceable. Living entity contact calls the digamma contamination with `0.05` per call (server). |
| `taint` | `BlockTaint` | 15/10 | 0 | random | none (empty table) | `age` 0..15, gray map color, pickaxe-correct-tool flag (original `Material.iron`), collision box 1 x 0.75 x 1, tooltip `DO NOT TOUCH, BREATHE OR STARE AT.`. Random tick with age < 15 visits all offsets in -3..3 cube with Manhattan <= 4; per offset rolls 25%; skips air and bedrock; target becomes taint at `age+1`, or `age+3` if none of the target's six neighbors is air; values > 15 skipped; existing taint with age >= target age skipped. Places with flag 3, then a second 25% roll over air/vanilla-fire/water/lava below spawns an `EntityFallingBlock` of the new taint state (source cleared one tick later via a scheduled block tick, emulating `EntityFallingBlock.fallTime == 1`). Entity contact multiplies motion X/Z by 0.6 and, for living entities, rolls 1/50 for the taint effect 300 ticks at amplifier `15 - age` with an empty curative list. |

### Digamma system (`Digamma.java`)

Original `ContaminationUtil.contaminate(entity, DIGAMMA, DIGAMMA, amount)` + `HbmLivingProps.get/set/incrementDigamma` + `ModDamageSource.digamma`:

- Dose key `hfr_digamma` (Forge per-entity persistent data), clamped 0..10 by `incrementDigamma`.
- `setDigamma` removes and re-applies persistent max-health modifier UUID `2a3d8aec-5ab9-4218-9b8b-ca812bdf378b`, name `digamma`, amount `pow(0.5, dose) - 1`, operation `MULTIPLY_TOTAL`; clamps current health to new max; at `dose >= 10` or max health <= 0 and alive: clears absorption, deals 500 digamma damage, and guarantees death (`setHealth(0); die(damage)` if the hurt call did not kill).
- Player checks in order: `checkForDigamma` (full `fau_*` or `dns_*` suit, or `hbm:stability` effect), `checkForDigamma2` (full `robes_*` suit + stability + max health < 3), creative mode, `tickCount < 200`. Non-player living entities are always affected.
- Damage type `data/hbm/damage_type/digamma.json` (`message_id: digamma`, `exhaustion: 0.0`, `scaling: never`, `effects: hurt`) with `bypasses_armor`, `bypasses_resistance`, `bypasses_enchantments` and `bypasses_invulnerability` tags mirroring `setDamageIsAbsolute().setDamageBypassesArmor().setDamageAllowedInCreativeMode()`.

### Drops, assets, language and craftability

- Loot tables: `balefire`, `fire_digamma`, `taint` are empty pools (original `quantityDropped` 0 / `getItemDropped` null); `crystal_pulsar`, `crystal_virus`, `digamma_matter` drop one self with `survives_explosion`.
- Blocks in `data/hbm/tags/blocks/rad2_mineable.json`: `crystal_pulsar`, `crystal_virus`, `taint`; referenced from `minecraft:mineable/pickaxe`. `balefire`, `fire_digamma` and `digamma_matter` are not pickaxe blocks.
- Blockstates: `age=0..15` variants for `balefire`, `digamma_matter`, `taint`; single variant for the other three. Models: `cube_all` for crystals/matter/taint; cutout cross for `fire_digamma` and a tinted cutout cross for `balefire` (`tintindex: 0` for the client brightness multiplier). Item models parent the block models.
- Textures copied byte-identically from `src/main/resources/assets/hbm/textures/blocks`: `balefire.png` + `balefire.png.mcmeta`, `fire_digamma.png` + `fire_digamma.png.mcmeta`, `crystal_pulsar.png`, `crystal_virus.png`, `digamma_matter.png`, `taint.png` (SHA-256 checked equal).
- Language fragments `merge/rad2/lang_<code>.json`: seven keys each (`block.hbm.*` for the six blocks and `death.attack.digamma`), values from the original `.lang` files with en_US fallback for missing entries. `en_US.lang` has no names for `balefire` and `digamma_matter` (both creative-tab-less debug blocks), so `en_us` uses the English fallback names `Balefire` and `Digamma Matter` (same convention as `merge/assets2`); `pt_br` uses its original `Balefire (DEBUG)` and `Materia Digamma (DEBUG)`. `fr_FR.lang` lacks `fire_digamma` and `death.attack.digamma`, falling back to the original en_US strings.
- Recipes: `CraftingManager` defines shaped recipes for `crystal_virus` (`particle_strange`, tungsten dust, `crystal_horn`) and `crystal_pulsar` x32 (`cell_uf6`, aluminium dust, `crystal_charred`). `particle_strange`, `cell_uf6`, `powder_tungsten` and `powder_aluminium` exist in the port, but `crystal_horn` and `crystal_charred` are absent, so both recipes are skipped. No recipes exist for the four other blocks.

## Deviations and skipped pieces

- `Balefire`: inherited 1.7.10 `BlockFire.onBlockAdded` overworld obsidian-frame portal-creation hook is omitted (the scripted fire is not a portal ignition source); `World.doesBlockHaveSolidTopSurface` is represented by `isFaceSturdy(UP)`; modern Forge `getFlammability`/`isFlammable`/`getFireSpreadSpeed` (vanilla fire odds tables) replace the 1.7.10 meta/block flammability methods; client visuals are approximated (tinted cross, smoke/sound) and not exercised by the dedicated test server.
- `DigammaFlame`/`Digamma`: original `HbmLivingProps` capability data is stored in Forge persistent data under the original `hfr_digamma` key; the unported `EntityDuck` zero-dose special case and `EntityEffectHandler` sweat particle are omitted; `fau`/`dns`/`robes` armor and `stability` are looked up by original registry id at call time (absent in this worktree, so those protections simply evaluate false); the `checkForDigamma2` armor-mod iron-cladding loop is skipped because the armor-mod handler is unported; `DigammaFlame` affects living entities on the server side.
- `DigammaMatter`: `Shapes.box` returns an empty shape in the rare case a random bound equals its opposite (both `rand(9)` rolls are 8, making a 0-thickness bound); the 1.7.10 zero-volume selection box has no direct VoxelShape equivalent. `onPlace` schedules on the server unconditionally like the original `onBlockAdded` hook.
- `CrystalVirus`: `isAir()` also matches modern cave/void air (the 1.7.10 check was exact `Blocks.air`); both `randomTick` and `tick` run the original `updateTick` body; neighbor hardening is server-only.
- `CrystalPulsar`: client-side neighbor hardening (only when adjacent to a virus in 1.7.10) is omitted; the authoritative server branch always runs.
- `BlockTaint`: tainted creeper and taint-crab conversion branches are skipped (those mobs are unported); modern falling blocks are used with `dropItem = true` and the source cleared by a one-tick scheduled tick to reproduce `EntityFallingBlock`'s first update; `canFallBelow` matches air, vanilla fire, water and lava; the existing `MedRegistration.TAINT_EFFECT` is reused and its config-gated ground trail remains outside this slice.
- No existing tests, `HbmPort.java`, originals or existing language JSONs were edited. Shared resource edits are the `#hbm:rad2_mineable` entry in `minecraft:mineable/pickaxe` and the `hbm:digamma` entry in `minecraft:damage_type/bypasses_armor` plus the three new damage-type tag files.

## Tests

`Rad2GameTests` (12 tests, template `rad2_test`, a 25x9x25 all-air test structure added at `data/hbm/structures/rad2_test.nbt`):

1. `registrationPropertiesAndShapes` - ids/block items, description ids, exact H/R/sound/light/random-tick/tool/map-color, collision and selection shapes, random digamma-matter shape.
2. `dropsAndPickaxeTag` - loot table ids, original drops, pickaxe tag membership.
3. `assetsAndLangFragments` - blockstate variant counts, block/item models, textures/metadata, rad2 tag, all ten lang fragments and original/fallback names.
4. `balefireSupportSchedulingAndExtinguish` - placement schedule, supported age 15, support removal via neighbor, unsupported placement and tick removal.
5. `balefireIgnitesFlammablesTntAndAir` - deterministic seed search for flammable ignition at age 1, TNT priming plus balefire at age 1, air spread encouraged by a bookshelf.
6. `balefireEntityEffect` - 200 fire ticks and radiation 100 ticks / amplifier 9.
7. `digammaFlameSupportAndDigammaDose` - support removal, 0.05 dose, exact health modifier, lethal 10 threshold/absorption clear, 200-tick player grace.
8. `crystalVirusSpreadsAndHardens` - config on/off spread in the original direction order with all exclusions (including an adjacent Pulsating Crystal left unchanged), self hardening, neighbor-change hardening/anchoring.
9. `crystalPulsarHardensVirusSphere` - inside `< 50`, exact boundary `= 50`, y offset, and outside loop range.
10. `digammaMatterExpandsAndExpires` - scheduled placement, age 0 spread to Manhattan 1/2 only, existing matter preserved, age 6 -> age 7 and vanish, age 7 vanish without spread.
11. `taintConvertsAndSpawnsFalling` - exposed +1 / enclosed +3 conversion, bedrock/air skip, age 15 no-op, falling entity state/centre/dropItem/one-tick scheduled source clear.
12. `taintContactTooltipAndSlowdown` - X/Z 0.6 motion scale, taint effect 300 ticks / amplifier `15 - age` / empty curative list, original tooltip.

## Files

| Path | Lines |
|---|---:|
| `src/main/java/com/hbm/port/block/rad2/Balefire.java` | 210 |
| `src/main/java/com/hbm/port/block/rad2/BlockTaint.java` | 118 |
| `src/main/java/com/hbm/port/block/rad2/CrystalPulsar.java` | 35 |
| `src/main/java/com/hbm/port/block/rad2/CrystalVirus.java` | 56 |
| `src/main/java/com/hbm/port/block/rad2/Digamma.java` | 132 |
| `src/main/java/com/hbm/port/block/rad2/DigammaFlame.java` | 41 |
| `src/main/java/com/hbm/port/block/rad2/DigammaMatter.java` | 64 |
| `src/main/java/com/hbm/port/block/rad2/Rad2Client.java` | 24 |
| `src/main/java/com/hbm/port/block/rad2/Rad2GameTests.java` | 668 |
| `src/main/java/com/hbm/port/block/rad2/Rad2Registration.java` | 85 |
| `src/main/resources/assets/hbm/blockstates/*.json` (6) | 177 |
| `src/main/resources/assets/hbm/models/block/*.json` (6) | 131 |
| `src/main/resources/assets/hbm/models/item/*.json` (6) | 18 |
| `src/main/resources/assets/hbm/textures/block/*` (8 files) | binary |
| `src/main/resources/data/hbm/loot_tables/blocks/*.json` (6) | 69 |
| `src/main/resources/data/hbm/damage_type/digamma.json` | 6 |
| `src/main/resources/data/hbm/tags/blocks/rad2_mineable.json` | 8 |
| `src/main/resources/data/hbm/structures/rad2_test.nbt` | binary |
| `src/main/resources/data/minecraft/tags/blocks/mineable/pickaxe.json` | edited (+1 line) |
| `src/main/resources/data/minecraft/tags/damage_type/bypasses_armor.json` | edited (+1 entry) |
| `src/main/resources/data/minecraft/tags/damage_type/bypasses_{resistance,enchantments,invulnerability}.json` (3) | 18 |
| `merge/rad2/lang_*.json` (10) | 90 |
| `merge/rad2/NOTES.md` | this file |
| `merge/rad2/TEST_OUTPUT.txt` | full verification log |

## Verification

After removing `run/world`, `.\gradlew.bat build runGameTestServer --console=plain` was run. The final clean run completed **1898 GAME TESTS**, all 1898 required tests passed and `BUILD SUCCESSFUL` (exit code 0). All 12 `Rad2GameTests` passed. An intermediate run passed every test except the known unrelated `landminetriggersonlywhenprimed` flake; the required single re-run completed cleanly. See `TEST_OUTPUT.txt` for the complete log.
