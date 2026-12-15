# Combat1 — ExplosionVNT + armor/damage-resistance core

Port of the 1.7.10 explosion and armor core to 1.20.1 / Forge 47.4.29, wired into the port's
existing glyphid, microwave, satellite, signals, mask/gas, bomb-multi, Tesla and digamma code.
Every formula below is copied from `com.hbm.explosion.vanillant.*` (ExplosionVNT, allocators,
processors), `com.hbm.util.DamageResistanceHandler`, `com.hbm.util.ArmorUtil` and
`com.hbm.handler.ArmorModHandler` in the original tree.

## Files

New package `com.hbm.port.explosion` (ExplosionVNT and helpers):

| File | Lines | Role |
|---|---|---|
| `ExplosionVNT.java` | 120 | Composable explosion; `explode()` runs allocate → entities → blocks → players → SFX in the original order; `makeStandard()` / `makeAmat()` wiring verbatim. |
| `IBlockAllocator`, `IBlockProcessor`, `IEntityProcessor`, `IPlayerProcessor`, `IExplosionSFX`, `IBlockMutator`, `IDropChanceMutator`, `IFortuneMutator`, `IEntityRangeMutator`, `ICustomDamageHandler` | 6–11 each | The original vanillant interfaces (`ChunkPosition` → `BlockPos`, `World` → `Level`, player knockback map kept). |
| `BlockAllocatorStandard.java` | 65 | Shell rays, step 0.3, ray power `size * (0.7 + rand * 0.6)`, solid cost `(resistance + 0.3) * 0.3`, air cost `0.3 * 0.75`. |
| `BlockAllocatorWater.java` | 57 | Same, but liquids neither eat power nor are allocated. |
| `BlockAllocatorBulkie.java` | 69 | Range `size`, ray stops when `resistance > maximum`. |
| `BlockAllocatorGlyphidDig.java` | 77 | Bulkie plus the original hard stop at a glyphid spawner (all three port spawner ids). |
| `BlockProcessorStandard.java` | 94 | Drops at `1 / size` (or mutators), explosive blocks detonate via `ExplosiveBlock.onBlownUp`, mutator pre/post; `setNoDrop`/`setAllDrop`/`setFortune`. |
| `BlockProcessorNoDamage.java` | 37 | Mutators only, no drops/removal. |
| `BlockMutatorFire/Debris/Bulkie/Balefire.java` | 21–34 | Fire post (1-in-3 over solid), debris post (solid neighbour), bulkie pre (≥ `size - 0.5`), balefire post (1-in-3). |
| `DropChanceMutatorStandard.java` | 18 | Fixed drop chance. |
| `EntityProcessorStandard.java` | 80 | Deprecated-in-original processor: point distance, inline damage. |
| `EntityProcessorCross.java` | 162 | BBox distance, seven cross nodes (centre + 6 × `nodeDist`), max-damage map. |
| `EntityProcessorCrossSmooth.java` | 87 | `fixedDamage * (1 - distanceScaled)`, `density < 0.125` cut-off, half damage to the exploder, piercing via `DamageResistanceHandler.attackFromNT`, damage-class source mapping. |
| `PlayerProcessorStandard.java` | 18 | No-op (processors push players server-side; see deviations). |
| `ExplosionEffectStandard/Amat/Weapon/Tiny.java` | 24–32 | Original sounds/pitches (standard 4.0 vol, `(1 ± rand diff * 0.2) * 0.7` pitch; amat <15 same at 0.7, else muke 15/1.0; tiny 15/1.0; weapon params kept, particle only). |
| `CustomDamageHandlerAmat.java` | 23 | Radiation `50 * (1 - distanceScaled) * size`, CREATIVE contamination. |

New package `com.hbm.port.armor` (resistance/armor core):

| File | Lines | Role |
|---|---|---|
| `DamageResistanceHandler.java` | 538 | DT/DR registry (item/set/entity stats), `typeToCategory`, `calculateDamage`, `getDTDR` (provider, held protective item, worn set, per-piece incl. the estradiol bonus, innate class), `LivingHurtEvent` handler, `attackFromNT`, tooltip `addInfo`, all original default sets resolved by registry id. |
| `ArmorUtil.java` | 244 | Set checks (hazmat/haz2/asbestos/digamma/digamma2/faraday), `damageSuit`, faraday metals + `hfr_cladding`, crab table, filter recursion, toxin protection helper. |
| `ArmorModHandler.java` | 106 | Mod storage in `ntm_armor_mods` / `mod_slot_<n>`, slot indices, both UUID arrays, applicable/apply/remove/clear/pry. |
| `ArmorModItem.java` | 24 | `ItemArmorMod` base (slot type + the four armor-type flags, stack 1). |
| `AttachmentMaskItem.java` | 72 | `ItemModGasmask`: helmet-only gas-mask mod; mono blacklist (lung/blistering/bacteria) vs full (blistering), base hazards SAND for the full mask only. |
| `IronCladdingItem.java` | 20 | `ItemModIron`: cladding slot, all pieces, +0.5 knockback resistance as data. |
| `IResistanceProvider.java` / `IProtectiveItem.java` | 9 / 11 | The original provider interfaces. |
| `CombatRegistration.java` | 109 | The six new items + `hbm:stability` effect; guarded `register(IEventBus)` + `FMLConstructModEvent` self-registration. Merge call: `CombatRegistration.register(modBus)`. |
| `CombatGameTests.java` | 610 | 13 tests, batch `combat1`. |

Modified existing files (wiring only): `EntityGlyphid` (dig + provider), `EntityGlyphidNuclear`
(death blast), `MicrowaveEntity`, `SatellitePrecisionLaser`, `RadioEntity` (signals),
`RbmkTerminalEntity`, `MaskProtection` (mod recursion), `GasProtection` (filter damage recursion),
`ChlorineMistEntity` (toxin protection), `Tesla` + `MobZap` (faraday/crab via ArmorUtil),
`Digamma` (digamma checks via ArmorUtil), `LegacyThermoExplosion` (asbestos via ArmorUtil), and
`BobmazonGameTests` (one stale expectation, see Test updates). `HbmPort.java`, existing lang JSONs,
`MaterialGameTests.java`, originals and all other tests are untouched.

## VNT algorithm (exact original formulas)

* **Block allocation** (`BlockAllocatorStandard`, resolution 16 default): only shell rays of the
  `resolution³` cube; direction normalized; per-ray `power = size * (0.7 + rand * 0.6)`; step 0.3;
  each step `power -= 0.3 * 0.75`, and a non-air block first pays `(explosionResistance + 0.3) * 0.3`;
  the block is allocated while power remains. `BlockAllocatorGlyphidDig`/`Bulkie` instead walk to
  `dist <= size` and stop the ray at the first block over the resistance maximum (dig also stops
  at spawner blocks).
* **Block processing**: drop chance starts at `1 / size`, mutators may override (amat/glyphid use
  0); a destroyed block drops with that chance (fortune mutator default 0); then the mutator pre
  runs, then the block is removed (unless the mutator replaced it), then mutator post runs on the
  resulting air.
* **Entity damage**: search box `±(size * 2 + 1)` after the range mutator; `distanceScaled` is
  bbox-distance / doubled size for Cross and point-distance / doubled size for Standard;
  `knockback = (1 - distanceScaled) * density`; standard/cross damage
  `(int)((knockback² + knockback) / 2 * 8 * doubledSize + 1)`; cross-smooth damage
  `fixedDamage * (1 - distanceScaled)` with 0 cut-off below density 0.125 and ×0.5 for the
  exploder. Knockback velocity is `direction * knockback * knockbackMult`.
* **makeAmat**: allocator resolution `size < 15 ? 16 : 32`, no drops, entity range ×2, radiation
  handler 50.

## Call sites swapped to the ported VNT

| Site | Original wiring now run |
|---|---|
| `EntityGlyphid.digExplosion` | `ExplosionVNT(task, blastSize, this)` + `BlockAllocatorGlyphidDig(blastResToDig)` + `BlockProcessorStandard.setNoDrop()`, entity/player processors null, no SFX. |
| `EntityGlyphidNuclear.explodeNuclear` | Size 25, `BlockAllocatorStandard(24)`, processor no-drop with `BlockMutatorDebris(volcanic_lava_block)`, `EntityProcessorStandard` + `PlayerProcessorStandard`. Infected subtype: block processors stay null (maggots still unported, as before). |
| `MicrowaveEntity.tick` (speed ≥ 5) | Block removed first, then `ExplosionVNT(5)` with `EntityProcessorCrossSmooth(1, 50)`, player processor, `ExplosionEffectWeapon(10, 2.5, 1)`; no block allocator. |
| `SatellitePrecisionLaser.deathBlast` (EntityOrbitalLaser) | Size 5, standard allocator/processor, `EntityProcessorCrossSmooth(1, 1000).setupPiercing(50, 0.5).setDamageClass(LASER)`, player processor, `ExplosionEffectWeapon(15, 3.5, 1.25)`. |
| `RadioEntity.destruct` (receiver + controller) and `RbmkTerminalEntity.eval("selfdestruct")` | Block removed first, then `ExplosionVNT(5)` with `EntityProcessorCrossSmooth(1, 50).setupPiercing(5, 0.5)`, player processor, `ExplosionEffectWeapon(10, 2.5, 1)`; no block allocator. |

## Armor core wiring

* `DamageResistanceHandler` is subscribed on the Forge bus: `LivingHurtEvent` applies
  `calculateDamage` with the piercing statics, cancels (amount 0) when `dt - pierceDT >= amount`
  (dt > 0) or `dr - pierceDR >= 1`, and applies the powered-chest electric ×5 before the calc.
  `attackFromNT` (used by the cross-smooth processor) sets/resets the statics and clears the
  i-frame window on a refused hit, like `EntityDamageUtil.attackEntityFromNT`.
* `getDTDR` sums, in original order: `IResistanceProvider`, held `IProtectiveItem`, the worn set,
  per-piece item stats (with the estradiol rule: reinforced chest + estradiol effect + PHYSICAL
  category → DT +5 / DR +0.05), then the innate entity-class stats (vanilla creeper EXPL 2/0.25;
  the nuclear creeper is not ported). `calculateDamage`: absolute → unchanged; `dt = max(0, dt -
  pierceDT)`; `dt >= amount` → 0; `dr *= clamp(1 - pierce, 0, 2)`; result `(amount - dt) * (1 - dr)`.
* Category mapping: explosion/fire/projectile tags first, then laser/plasma/microwave/subatomic/
  electric/electricity → ENERGY, cactus/spikes/projectile-attacker → PHYSICAL, else the message id.
  Absolute = `bypasses_invulnerabilities` tag or an original absolute HBM type id; unblockable
  (suppresses "other") = `bypasses_armor`; exact `onFire` matches 1.20.1 `inFire`.
* Glyphids implement `IResistanceProvider` (their existing `getCurrentDTDR`/`onDamageDealt`); the
  event handler skips provider entities because `hurtSuperclass` already applies that contribution
  once — the acid route therefore resolves to the provider defaults (grunt: DT 1 / DR 0.1), which
  the tests pin through `calculateDamage`.
* `MaskProtection` now recurses over every fitted mod (original `ArmorRegistry` recursion), and
  `GasProtection.damageGasMaskFilter` delegates to `ArmorUtil`, so helmet attachments
  (`attachment_mask{,_mono}`) protect and wear their own filters through gases1 paths.
* `ChlorineMistEntity` toxin branch uses `ArmorUtil.isProtectedFromToxin(living, GAS_LUNG)`
  (original `FT_Toxin.ToxinEntry.isProtected` with `fullBody=false`): protected wearers take no
  toxin damage and spend one filter point, attachment recursion included. Corrosion is unchanged.
* Tesla (`Tesla`, `MobZap`) faraday checks and crab healing (taint +15 at +1.25, tesla +10 at +1,
  cyber targeted only) run through `ArmorUtil`; `Digamma.checkForDigamma{,2}` delegate to
  `ArmorUtil` (including the iron-cladding-only mod rule); `LegacyThermoExplosion` asbestos check
  delegates to `ArmorUtil.checkForAsbestos`; the diesel reinforced-chest flag from `armorability`
  is consumed by the estradiol rule.

## Items, effect, assets added

* Items (COMBAT tab, stack 1): `asbestos_plate` (320 durability, def 4), `asbestos_legs` (300, 3),
  `asbestos_boots` (260, 1) on the existing `HBM_ASBESTOS` material (20, {1,4,3,1}, 5, repair
  `asbestos_cloth`, layers `asbestos_1` / legs `asbestos_2`); `attachment_mask`,
  `attachment_mask_mono`, `cladding_iron` armor mods. Original shaped recipes for the three
  asbestos pieces (cloth patterns from `ArmorRecipes`), generated item models, and byte-identical
  textures (6 item sprites + `asbestos_2` armor layer, asserted by the tests).
* Effect `hbm:stability` (beneficial, 0xD0D0D0): the original `HbmPotion.stability`, which the
  meds slice had not registered; `ArmorUtil`'s digamma checks look it up by id.
* Damage type `hbm:laser` (`data/hbm/damage_type/laser.json`, never-scaling hurt) for the
  cross-smooth LASER class and the fau exact entry.
* Lang fragments `merge/combat1/lang_<code>.json` (10 locales, 20 keys: 6 items, `effect.hbm.stability`,
  `death.attack.laser{,.item}`, 11 `damage.*` keys), values from the original `.lang` files with
  English fallback where missing (fr_fr 16, it_it 11, pl_pl 11, uk_ua 2, others 0). Merge by
  appending each fragment into `assets/hbm/lang/<code>.json`.

Merge call: add `CombatRegistration.register(modBus)` in `HbmPort` (the class also self-registers
from `FMLConstructModEvent` in this isolated worktree; the guard makes a second call a no-op).

## Test updates (with reasons)

* `BobmazonGameTests.countTableMatchesThePortedCatalog`: `specialSteel` 15 → 16. Pre-existing
  stale expectation, not caused by this slice: the HEAD merge retained the `spawn_worm` STEEL
  offer (original `BobmazonOfferFactory` line 99, STEEL cost 10), which the 124-cap total already
  includes; the static SPECIAL list has 16 STEEL offers. Verified against the original source;
  no assertion weakened (caps, counts, hidden and single-stack checks unchanged).
* No other existing test was edited. In particular the glyphid, satellitefx, keyforgemisc,
  signals1, masks, gases1, bombmulti, power3, armorability and powered-armor suites pass
  unmodified against the VNT/DR wiring; their recorded values already matched the originals.

## Tests (13 new, batch `combat1`)

`vntDamageCurvesMatchOriginal` (standard 81/31/1, smooth 750, 0.125 cut-off),
`vntBlockDamageResistanceAndDrops` (center destroyed + cobble drop under setAllDrop, obsidian
intact), `glyphidDigAllocatorStopsAtSpawnerAndToughBlocks` (dirt gone, spawner/obsidian kept, no
drops), `microwaveExplosionCallSite` (real speed-5 tick: block gone, cow hurt, floor intact),
`precisionLaserCallSite` (real deathBlast: shot recorded, cow killed by 1000-damage blast),
`signalsSelfDestructCallSite` (real terminal eval: block gone, cow hurt, floor intact),
`damageResistanceEstradiolAndAsbestos` (14.25 with estradiol, 17.55 pierced, asbestos fire 1.0,
partial-set fall-closed), `glyphidAcidModifierUsesProviderDTDR` (8.1 from DT 1 / DR 0.1),
`armorUtilCrabFaradayAndBombmultiToxin` (crab 15/10/0 + offsets, faraday + cladding tag, chlorine
protection spends exactly 1 filter point, mist scan box), `armorModHandlerAttachmentRecursion`
(applicability, pry with filter intact, mono blacklist, cladding slot, last-mod removal),
`asbestosItemsStatsAssetsAndDigammaCladding` (durability/defense/material, byte-identical
textures, digamma2 mod rule), `damageResistanceDefaultsAndTooltip` (laser type resolves, FIRE
tooltip line, category mapping), `stillBlockedPiecesStayAbsent` (jackt absent; volcanic lava and
balefire blocks present and used).

## Deviations / not ported

* No vanilla compat `Explosion` object: the Forge detonate event, the compressed affected-block
  particle packet (`ExplosionEffectStandard.performClient`) and the player knockback packet are
  not reproduced; players are pushed server-side like every other entity, and the SFX effects send
  the vanilla emitter particle instead of the client clouds (`ExplosionEffectWeapon` parameters
  are kept verbatim). The Forge can-affect-block hook is skipped.
* Block density: 1.20.1 has no `World.getBlockDensity`; density is the fraction of the seven
  cross nodes with line of sight to the entity center (1 in open air, 0 fully walled), one node
  for the standard processor. The blast-protection knockback factor and the bullet/grenade
  knockback exemption are skipped.
* Block resistance is queried with a null `Explosion` (the 1.20.1 signature), losing the exploder
  context the original passed to `getExplosionResistance`.
* Cross-smooth damage classes without a ported type (PLASMA, MICROWAVE, SUBATOMIC, OTHER) fall
  back to the explosion source; LASER uses `hbm:laser`, ELECTRIC `hbm:electricity`, FIRE
  `minecraft:in_fire`, PHYSICAL a mob-attack source. Their DR category therefore follows the
  fallback source, not ENERGY, for the unported classes.
* `DamageResistanceHandler`'s JSON config layer (`hbmArmor.json`) and its tooltip event hook are
  not wired: defaults always apply, the original default sets whose pieces the port lacks are
  skipped by registry-id lookup (starmetal, cmb, schrabidium, euphemium, dnt, taurun,
  trenchmaster armor, jackt/jackt2 items, nuclear creeper), and `addInfo` is implemented/tested
  but not hooked into armor tooltips. `damageArmorNT` was empty in the original, so there is
  nothing to port for armor wear on cancelled hits.
* `ArmorUtil` leftovers: `resetFlightTime` (reflection into the 1.7.10 net handler),
  `checkForFiend{,2}` (jackt/shimmer items absent), the GT6 compat hazard registrations, and the
  `FULL_*` hazard arrays (already carried by the powered-armor slice) are not reproduced.
  `ItemArmorMod` tooltip/render/tick hooks are not ported, and iron cladding's +0.5 knockback
  modifier is exposed as data because the port has no armor-mod attribute tick.
* Still absent, documented in the tests: `jackt`/`jackt2` items (their item stats cannot
  register), the infected glyphid's parasite maggots and the muke/balefire particle packets.

## Verification

`.\gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1` after deleting
`run/world`: **2245 GAME TESTS COMPLETE — All 2245 required tests passed**, BUILD SUCCESSFUL in
8m 25s. The 2232 pre-existing tests (at this worktree's HEAD) plus the 13 `combat1` tests. Full
output in `merge/combat1/TEST_OUTPUT.txt`. No machine recipe counts changed (Assembly, chemplant,
anvil, plasma-forge, soldering, press, coils, CM, arc-welder and Bobmazon caps are untouched;
the only numeric test change is the Bobmazon steel expectation above). No commit made.
