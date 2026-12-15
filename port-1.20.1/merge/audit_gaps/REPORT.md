# Audit gaps — consolidated backlog · 1.20.1 port

Scope: read-only scan of `port-1.20.1/merge/*/NOTES.md` (97 files, 12,781 lines; `audit_assets`, `audit_blocks`, `audit_gaps` excluded), final paragraph of `port-1.20.1/README.md`, and comparison with `src/main/java/com/hbm` (1.7.10). Citations below use the short form `<slice>/NOTES.md` = `port-1.20.1/merge/<slice>/NOTES.md`. No source was edited and no build was run for this audit.

README final sentences (`port-1.20.1/README.md`, line 2, tail): “Загрязнение от выбросов и некоторые виды топлива ещё не перенесены; модель и интерфейс требуют визуальной проверки в клиенте. Получение порошков и остальные механики ещё не перенесены; это не играбельный полный порт.” Gloss: emission-pollution and some fuels not yet ported; models/UI need visual check in client; powder obtaining and other mechanics not yet ported; not a playable complete port. Note: the pollution half has since been addressed by `pollution/NOTES.md`, so the README sentence now lags the slices — the client-check and “other mechanics” halves remain accurate per §D/§C.

Block-ID coverage is *not* re-audited here: `audit_blocks/REPORT.md` found 531 missing IDs at its snapshot, and the task premise is that later slices closed block registration. Many “block absent” lines in older slice notes (`assembly3`, `anvil2`) therefore describe the state at that slice, not HEAD. §B marks HEAD status separately (lang key in `assets/hbm/lang/en_us.json` and/or a `register("…")` in port Java) to avoid re-listing since-ported blocks as missing items.

## Summary counts by category

Keyword line-counts across the 97 notes (a line can hit several patterns; counts are mentions, not distinct defects):

| Category | Lines | Slices touched | How counted |
|---|---:|---:|---|
| “missing / does not exist / unavailable / absent” | 308 | 82 | regex over all NOTES |
| “not ported / unported / not implemented” | 172 | 51 | regex over all NOTES |
| “skip*” | 181 | 49 | regex over all NOTES |
| “omitted / absent / not present / not wired” | 206 | 77 | regex over all NOTES |
| “defer*” | 12 | 11 | regex over all NOTES |
| Client unverified (“not checked/exercised/verified”, “does not verify”…) | 40 explicit; 108 client/render/audio lines in the narrower extraction | 36 | §D |
| “simplified / approximated / tinted colour fill” | 23 | 19 | regex over all NOTES |
| Renderer “not ported / absent / simplified” | 57 | 42 | regex over all NOTES |
| Deviation/Skipped-style headings | 65 headings | ~62 slices | `^##.*(skip\|deviation\|missing\|not ported\|…)` |
| “creative-only” (no recipe) statements | 47 lines | — | `creative-only\|creative only` |

Quantified skipped-recipe tables (the largest single backlog sources):

| Source slice | Quantified gap stated in the note |
|---|---|
| `assembly3/NOTES.md` | **193 skipped** assembly recipes; 15 rows explicitly “fluid input/output not representable in `hbm:assembly` serializer” |
| `anvil2/NOTES.md` | **79 discrete + 84 loop-expansion** skipped anvil entries (incl. a 40-count fluid-duct loop and a 20-count siren-track loop) |
| `chemplant3/NOTES.md` | **23 remaining skipped** of 82 chem-plant recipes (59 loaded) |
| `chemfactory/NOTES.md` | original shared slice skipped **70** chem recipes; `ass.chemfac` itself not ported → block creative-only |
| `cyclotron/NOTES.md` | cyclotron **28/42** ported (13 `part_lithium` + 1 phosphorus row skipped); PUREX **30/52** (22 skipped: 4 pile, 2 euphemium, 12 watz-depleted, 3 vitrified, 1 schraranium…) |
| `pyrocoker/NOTES.md` | pyro oven **13/56** (43 skipped); coker **7/33** |
| `utilmachines/NOTES.md` | combination oven **16/53** entries |
| `soldermixer2/NOTES.md` | soldering 22/27 and mixer 45/50 at defaults; 5+5 skipped (+1 OC-conditional `rtty_card`) |
| `orbusprecass/NOTES.md` | 8 recipe groups stay unported (20 recipes) + expensive/528 variants dropped |
| `epresschamber/NOTES.md` | 2 of 4 exposure-chamber recipes dropped |
| `items3/NOTES.md` | of 520 plain `new Item()` IDs, 33 excluded (32 particle frames + `reacher`); 12 named items added by that slice |

Consolidated backlog size (deduplicated, this report): **§A** ~38 high-confidence unported entity classes in 6 groups (plus ~74 same-name-absent registry diffs needing a rename/generic-replacement check); **§B** 40 ranked missing-item families (of which the top 8 autogen families account for ~90 skipped recipe rows in `assembly3`+`anvil2` alone); **§C** 9 cross-cutting unported systems that recur in 3–13 slices each; **§D** 5 client categories covering ≥30 explicitly unverified slices.

## A. Unported original entities / vehicles / projectiles

Original registrations: 151 `addEntity`/`addMob` entries in `src/main/java/com/hbm/entity/EntityMappings.java`. Port check: 108 of those IDs are not found verbatim in port Java/lang; 74 of the 108 also have no same-named class anywhere in `port-1.20.1/src/main/java`, while 34 do have the class under a different/generic ID (e.g. missile tiers collapsed to `entity_missile`/`missile_custom`, bullets to `entity_bullet_mk4`/`entity_beam_mk4`). The table lists only high-confidence absences: classes explicitly called “not ported” in a slice note, or classes with no port-tree occurrence. “Why it matters” = what observed gameplay/recipe/logic breaks without it.

### Vehicles, drones, trains, carts

| Original class (id) | Referencing slice(s) | Why it matters |
|---|---|---|
| `EntityDeliveryDrone` (`entity_delivery_drone`), `EntityDroneBase` | `crate2/NOTES.md:17`, `drone1/NOTES.md:25-29` | Drone-crate item/fluid load/unload, flight, chunk loading never happen; crate stores link endpoint only |
| `EntityRequestDrone` (`entity_request_drone`) | `drone1/NOTES.md:25-29` | Requester-crate dispatch (check every 20 t, consume after route succeeds) absent; no auto logistics |
| `TrainCargoTram`, `TrainCargoTramTrailer`, `EntityRailCarBase/Cargo/Electric/Ridable` + `SeatDummyEntity`/`BoundingBoxDummyEntity` (`entity_ntm_cargo_tram*`, `entity_ntm_*_dummy`) | `rails1/NOTES.md:157` (“Train system not ported”) | Large/narrow rails are inert track blocks; no ridable/cargo train movement at all |
| `EntityMinecartCrate/Destroyer/Ore/Powder/Semtex/NTM/Test`, `EntityMinecartModBase` (`entity_ntm_cart_*`) | registry diff only (no slice note) | `boat`/`boxcar` deco blocks exist (`deco4`) but no minecart vehicles on them |
| `EntityBoatRubber` (`entity_rubber_boat`) | registry diff only | Rubber boat is a static deco block in the port, not a ridable entity |
| `EntityParachuteCrate` (`entity_parachute_crate`) | `crate2/NOTES.md` (supply-crate source “outside this slice”) | Supply-crate airdrop source missing; contents can only be test-placed |
| `EntityBomber`, `EntityC130` (`entity_bomber`, `entity_c130`) | registry diff only | Bombing-run aircraft logic for bomb blocks/satellites has no counterpart |
| `EntityHunterChopper` (`entity_mob_hunter_chopper`), `EntityUFO/UFOBase` (`entity_ntm_ufo`) | registry diff only (`UFO` mentioned 3 lines in notes) | Boss/aircraft mobs absent; `final1` spawner lookups for secret gifts fail closed |

### Projectiles, effects, logic entities

| Original class (id) | Referencing slice(s) | Why it matters |
|---|---|---|
| `EntityTom`, `EntityTomBlast`, `EntityCloudTom` (`entity_tom_the_moonstone`, `…_bust`, `entity_moonstone_blast`) | `satellitefx/NOTES.md:116` | Satellite “Horizons” fire consumes the shot with no effect; tom/moonstone bombs inert |
| `EntityRubble` (`entity_rubble`) | `glyphids/NOTES.md:71`, `bombmulti/NOTES.md:231`, `jungle1/NOTES.md` (trap variants 0/14) | Digger slam and jungle traps delete blocks directly instead of spawning rubble; trap 0 only clicks/resets |
| `EntityParasiteMaggot` (`entity_parasite_maggot`) | `glyphids/NOTES.md:56`, `glyphid2/NOTES.md:132` | Infected glyphid/Brenda death-maggot branch only spawns plain maggots |
| `EntityCog` (`entity_stray_cog`) | `powergen2/NOTES.md:36` | Stirling overspeed throws a plain `ItemEntity` gear; no cog entity motion/creative gear |
| `EntityMovingPackage` (`entity_c_package`), `EntityMovingConveyorObject` | `cranes/NOTES.md:212`, `conveyors/NOTES.md:185` | Package half of conveyor transport dropped; cranes insert directly, items cannot travel machine-to-machine as packages |
| `EntityMeteor`, `EntityBoxcar`, `EntityDuchessGambit`, `EntityBuilding`, `EntityTorpedo` | registry diff (class absent in port tree) | Dropship/boxcar/torpedo projectile visuals and impacts from `ClientProxy.registerEntityRenderer` have no entities |
| `EntityBlackHole`, `EntityVortex`, `EntityRagingVortex`, `EntityQuasar`, `EntitySpear` | registry diff only | Digamma/black-hole weapon effects (quasar/spear damage types exist as data) have no travelling entities |
| `EntityCloudFleija`, `EntityCloudFleijaRainbow`, `EntityCloudSolinium`, `EntityFalloutRain`, `EntityEMPBlast`, `EntityDeathBlast` | registry diff; `satellitefx` covers death-ray/ASAT visuals separately | Fleija/solinium cloud and fallout-rain effects absent as entities (nuke clouds are port-side) |
| `EntityChopperMine`, `EntityBombletZeta`, `EntitySawblade`, `EntityCoin`, `EntityBurningFOEQ` | registry diff only (`sat_foeq` satellite id exists port-side) | Chopper-mine/sawblade/coin projectiles and FOEQ burning entity unported |
| `EntityBullet` (`entity_bullet`, legacy), `EntityBulletBaseNT` (MK3), `EntityBulletBaseMK4CL` | registry diff; `dfc1/NOTES.md` (MK5 substituted for MK3) | Only MK4 bullet/beam exist port-side; MK3/MK4CL ballistics and `config.corrupted` callers (`jungle1`) missing |
| `EntityMissileAntiBallistic/Stealth/Micro/Taint/EMP/Schrabidium/BHole`, `EntityRocketSoyuz`, `EntityRocketLambda`, `EntitySoyuzCapsule` | registry diff; `assembly3` (`missile_stealth`, `missile_shuttle`, `missile_soyuz` items absent) | Specific missile/rocket/capsule classes collapsed or absent; soyuz/lambda flight is block+generic-missile only |
| `EntityNukeExplosionMK3` (`entity_nuke_mk3`) | `dfc1/NOTES.md`, `bombmulti/NOTES.md:211` | MK3 propagation/rainbow cloud replaced by MK5 `statFacNoRad`; MK3-only behaviours (suppression map) approximated |
| `EntityBalefire` (logic), `EntityExplosionChunkloading`, `EntityEMP` | registry diff | Balefire/EMP are blocks port-side; chunk-loading explosion helper and EMP logic entity unported |
| `EntityShrapnel` spawn path, `EntityMist`/`EntityFireLingering` (original classes) | `explosives/NOTES.md:148`, `bombmulti/NOTES.md:231`, `turret2/NOTES.md:144` | Entity types `entity_shrapnel`/`entity_mist` are registered port-side, but `spawnShrapnels`/45-pellet shrapnel shower and gas-shell mist calls are explicitly not wired |

### Mobs (non-glyphid)

| Original class (id) | Referencing slice(s) | Why it matters |
|---|---|---|
| `EntityCyberCrab`, `EntityTeslaCrab`, `EntityTaintCrab` (`entity_*_crab`) | `power3/NOTES.md:32`, `final1/NOTES.md:61`, `rad2/NOTES.md:36` | Tesla/coil healing-by-registry-lookup and taint conversion of mobs/blocks are inert; `ArmorUtil` name-match is the only path |
| `EntityCreeperNuclear/Tainted/Phosgene/Volatile/Gold` (`entity_mob_*_creeper`) | `rad2/NOTES.md` (tainted-creeper conversion skipped), registry diff | Five creeper variants absent; taint spread and phosgene/volatile explosions have no carriers |
| `EntityBOTPrimeHead/Body/Base`, `EntityWormBaseNT`, `EntityBurrowingNT` (`entity_balls_o_tron*`) | `jungle1/NOTES.md:23` (“port lacks BOT Prime”), `assembly3` (`spawn_worm` absent) | Mechanist’s-Circle key only cracks/consumes; no worm boss, no spawn egg |
| `EntityBlockSpider` (`entity_taintcrawler`), `EntityMass`, `EntityGhost` | registry diff only | Taint-crawler/mass/ghost mobs absent (spawn-egg/lookup IDs in `final1` fail closed) |
| `EntityMaskMan`, `EntityFBI`, `EntityFBIDrone` | registry diff; `slopperradiolysis/NOTES.md:161` (`markFBI` not ported), `masks` (`coin_maskman` plug exists) | MaskMan/FBI boss events and FBI-drone spawns missing; radiolysis boss-spawn hook dead |
| `EntityRADBeast`, `EntityDuck` (`entity_fucc_a_ducc`), `EntityQuackos`, `EntityPigeon`, `EntityPlasticBag`, `EntityDungeonSpider`-family | registry diff; `rad2/NOTES.md:36` (Duck zero-dose digamma case omitted) | Radiation-beast/duck/pigeon ambient mobs absent; digamma duck special-cases dead |
| `EntitySiegeCraft`, `EntitySiegeTunneler`, `SiegeTier` (`entity_ntm_siege_laser` class present port-side) | registry diff only | Siege craft/tunneler mobs absent; siege-laser damage class feeds unported armor DT/DR (`satellitefx`) |

Glyphids are the exception: all nine glyphid types are registered port-side (`glyphids`, `glyphid2`), but with **no mob renderers/models/textures** — “the mobs are invisible until …” (`glyphids/NOTES.md:56`), repeated in `glyphid2/NOTES.md:132`. That is a §D gap, not an entity-registration gap.

## B. Missing items blocking the most skipped recipes (top 40)

Method: counts are backtick/snake-id mentions in Deviations/Skipped sections, cross-checked against recipe-row counts in `assembly3` (193 rows) and `anvil2` (163 entries). “HEAD” = presence at audit time in `en_us.json` (`item.hbm.*`/`block.hbm.*`) or a port `register("…")`: **Absent** = neither; **Lang-only** = lang key but no register found (drop-form/lookup only); **Mention-only** = string appears in port Java only as a registry lookup. Families are ranked by combined mention + recipe-row impact; ties broken by slice spread.

| # | Missing family / item | Mentions (dev sections) | Example blocked recipes / slices | HEAD |
|---:|---|---:|---|---|
| 1 | Autogen pipe items `DURA.pipe()` (`dura_steel_pipe` etc.) + `forge:pipes/*` tags | 15 rows in `assembly3` alone | `ass.pistonsetdesh/star`, `ass.turbofan`, `ass.iturbine`, 10× `ass.mpt*` missile-parts; `watz1` pump, `powergen2` `ass.gasturbine` | Absent (only deprecated `pipes_steel`) |
| 2 | Autogen pipe items `CU.pipe()` (copper) | 6 rows in `assembly3` | `ass.chemplant(+Alt)`, `ass.pyrooven`, `ass.compactcompressor`, `ass.fusionbscco/pipes`; `anvil2` boiler/fusion-heater | Absent |
| 3 | `battery_pack` variants (12 meta: lead/lithium/sodium/schrabidium/quantum + capacitors) | 6 dev mentions, ~15 assembly rows | `chemplant3` 5 battery recipes; `ass.capacitor*` ×4, turret batteries, `ass.cyclotron`, teleporter (`machines4`) | Absent (mention-only) |
| 4 | `part_generic` variants (LDE, ALCLAD, GLASS_POLARIZED, PISTON_HYDRAULIC…) | ~20 assembly rows | `ass.*sat*` ×8 (LDE), `ass.alclad/titaniumconstruction`, `ass.epress/fel`; `chemplant3` lightconstruction/carboncarbon/polarized; `glass1` lens; `doors3` cargo elevator | Absent |
| 5 | Specialty cast plates `plateCast` (DURA/BIGMT/resistant/bismoid-bronze/ZR) | ~12 assembly rows | fusion collector/breeder/boiler/klystron/mhdt/plasmaforge; `ass.titaniumdrill`, `ass.boyigniter`; `cm1` 4 `cm_block` recipes (desh/tcalloy/cdalloy/zirconium) | Absent for specialty mats (8 basic `plate_cast_*` lang keys only) |
| 6 | Specialty welded plates `plateWelded` (resistant-alloy, ZR, tcalloy/cdalloy, osmiridium) | ~9 assembly rows | `ass.hpcondenser/bigasstank/orbus/pwrfuel/pwrneutronsource/fusion*`; `anvil2` bat9000; `dfc1` 5 PlasmaForge outputs (16× welded osmiridium each); `watz1` | Absent for tcalloy/cdalloy/osmiridium (6 basic `plate_welded_*` only) |
| 7 | Exotic dense wire `wire_dense_*` (BSCCO, SBD, ND, neodymium, magtung, schrabidium…) | coils1: 6 uncrafts skipped | `ass.chipQuantum/orbus/cyclotron/fusionbscco/klystron/coupler/detectorsat`; `hadron_coil_*` uncrafts (`coils1`) | Absent exotic (8 basic mats only) |
| 8 | Mechanism items (`GUNMETAL/WEAPONSTEEL/BIGMT.mechanism()`, saturnite) | 9 turret rows in `assembly3` | all `ass.turret*` + `ass.maxwell/arty/himars`; `orbusprecass` RPA set (also never registered in 1.7.10) | Absent |
| 9 | Shell items (`WEAPONSTEEL.shell()`, `BIGMT.shell()`, saturnite shell) | 5 assembly rows | `ass.orbitallaser/deathray/asat/asatmissile/rayscansat`; `anvil2` shell-loop remainder (2) | Absent specialty (4 basic `shell_*` lang keys only) |
| 10 | Exotic fine wire (`wire_fine_*`: magtung, SA326/schrabidium, carbon, zirconium, alloy…) | `anvil2` remainder: 5 counted | `ass.n2mine`, `ass.fleijaigniter`; lunar armor plate; `orbusprecass` atomic clock (`wire_fine_zirconium`) | Absent for exotic mats |
| 11 | `RUBBER.pipe()` / steel-pipe items + `forge:pipes/steel` population | `ass.purex` + `decopipes1` six-pipe recipe | PUREX machine, steam/electric pumps recipes; `STEEL.pipe()` currently mapped to deprecated `pipes_steel` which “was never registered as that ore dictionary” (`decopipes1`) | Absent (tag exists, item does not populate it) |
| 12 | `ingot_c4` / `ingot_semtex` (+ `stick_dynamite`) | `bombs2`, `assembly3` ×3, `chemplant3` | `ass.minenaval/explosivelenses2/himarssmallhe`; 12-charge recipes; `chem.c4`; explosives crafting (15 blocks) | Absent (c4/semtex lang=False; `stick_c4/semtex/tnt` plain items now lang-present via `items3`, recipes still unwired) |
| 13 | Detonation blocks/items `det_cord`, `det_charge` (and `det_miner` item form) | `assembly3` ×3, `explosives` “Not in this stage” | `ass.explosivelenses1`, `ass.mpw10taint/cloud`; nuclear charge (`bombs2`); Flame War | Absent (`det_nuke` block lang present; cord/charge items absent) |
| 14 | `powder_cement` | 4 mentions, 4 recipes | `chem.concrete/concreteasbestos/ducrete/liquidconk` (`chemplant3`) | Absent |
| 15 | `fuel_additive` variants (ANTIKNOCK, DEICER, meta-0 leaded) | `chemplant3` ×2, `soldermixer2` ×3 | `chem.tel`, `chem.deicer`; mixer PETROIL/GASOLINE/COALGAS_LEADED | Absent |
| 16 | `bacteria` (+ `chocolate`) | `chemplant3` ×5 (+1) | `chem.agar`, `chem.anthraxrecycling/growinertanthrax/growmutatedanthrax/mutateanthrax` (+ `chem.meth` needs chocolate) | Absent |
| 17 | Upgrade items `upgrade_fortune_1/2/3`, `upgrade_radius`, `upgrade_health` | `soldermixer2` 5 rows, `assembly3` forcefield | soldering fortune chain; `ass.forcefield`; mining-laser upgrades (`mininglaser` only registers a subset) | Absent |
| 18 | `pile_rod` missing variants (RA226BE, PO210BE, ZR, NU, THORIUM) | `assembly3` ×5, `anvil2` ×4, `cyclotron` PUREX ×4 | Chicago-Pile rods; PUREX pile recipes (13 recipes blocked by 5 items) | Absent variants (boron/lithium/plutonium/source/uranium/detector lang-present) |
| 19 | `ingot_euphemium` / `nugget_euphemium` | `epresschamber`, `cyclotron`, `materials1`, `assembly3` | chamber dark-particle recipe; PUREX `pwrhes326/327`; euphemium compression pair; `ass.ninadidnothingwrong`, `ass.soliniumcore` (EUPH nugget) | Absent (nugget/plate/powder forms exist) |
| 20 | `ingot_schraranium` | 4 mentions / 3 slices | chamber schraranium recipe (`epresschamber`); `purex.schraranium` (`cyclotron`) | Absent (only `crystal_schraranium`) |
| 21 | `item_expensive` variants + `enableExpensiveMode` config | `assembly3` ×3, `epresschamber` | `ass.exsteelplating/exheavyframe/exgold`; dineutronium chamber recipe (expensive branch, default false) | Absent (no config system, §C) |
| 22 | `chunk_ore` (RARE / ILMENITE meta) | `anvil2`, `chemplant3` | rare chunk-ore → fragments; `chem.ticl4` | Absent |
| 23 | Watz-depleted PUREX wiring (`watz_pellet_depleted_*` recipes, not items) | `cyclotron` 12 rows, `watz1` | 10 `purex.watz*` + 2 naquadria rows; all 12 spent-pellet PUREX recipes (`watz1`) | Items lang-present (24 variants); recipes still skipped |
| 24 | `part_lithium` cyclotron series wiring (item now exists) | `cyclotron` 13 rows | whole `part_lithium` particle series | Item lang-present (`items3`); 13 recipes still skipped |
| 25 | `conveyor_wand` | 2 slices | conveyor block drops (`conveyors`); conveyor-press recipe (`machines7`) | Absent |
| 26 | `defuser` tool item | `bombs2`, `explosives`, `pile1`, `wiring2`, `deco6` (hook-only) | DEFUSER actions on charges/pile detector/paintable cables/emitters all dead without the item | Absent (lang=False; hooks exist) |
| 27 | `flame_pony/conspiracy/politics/opinion` + `det_charge` (Flame War set) | `bombs2` (4 slices mention `flame_pony`) | Flame War bomb recipe; nuclear-charge recipe | Absent |
| 28 | Nuke-bomb components wiring (`sphere_steel`, `pedestal_steel`, `fins_*`, steel/AL shells, controller circuits) | `nukebombs` (4 recipes, costs listed) | gadget/little-boy/fat-man/ivy-mike assembly recipes; bombs creative-only | Lang-present components; recipes still “None” in that slice — verify JSONs before scheduling |
| 29 | `blueprint_folder` (+ discovery mode) | `machines7`, `orbusprecass`, `geology1` | 2 supercomputer drive outputs; `precass.blueprints/beigeprints` | Lang-only (drop form `blueprint_folder_discover`); full item/mode absent |
| 30 | `can_*` drinks (8) + `canned_bhole/fist/recursion` + `ammo_container`, `ammo_g40_he`, `ammo_*_equestrian`, `bottle_sparkle` | `crates1` dependency list | Worker/red crate weighted pools (rolls omit entries, weights renormalise) | Absent (only `can_empty/can_key` lang) |
| 31 | Guns `gun_liberator`, `gun_flaregun`, `gun_autoshotgun_sexy`, `mysteryshovel` | `crate2`, `crates1` | weapon-crate pool (6 of 8 guns; weights preserved relatively) | Absent |
| 32 | `spawn_chopper`, `spawn_worm` | `assembly3` ×2 | Hunter-Chopper and BOT-Prime spawn assembly recipes | Absent (boss entities also absent, §A) |
| 33 | `missile_stealth`, `missile_shuttle` items (+ `missile_soyuz` wiring) | `assembly3` ×3 | stealth/shuttle/soyuz assembly outputs | Absent items; generic missile types exist |
| 34 | `crystal_xen` | `assembly3` | `ass.xenrelay` (+ LDE part_generic) | Absent |
| 35 | `pa_coil_*` variants (gold/niobium/BSCCO/chlorophyte…) | `assembly3` ×4, `pa1` | particle-accelerator coil assembly recipes; coils “available from creative inventory” only (`pa1`) | Lang-present for some (`pa_coil_gold`); dense-wire recipes absent (row 7) |
| 36 | `demon_core_open`, `wings_limp`, `nuclear_waste_vitrified`, `yellow_barrel` (item form) | `anvil2` | open demon core; limp wings; yellow/vitrified barrel construction+recycling | Absent (closed demon core exists; `vitrified_barrel` block lang present) |
| 37 | Missing pyro/coker fluids (17 + SYNGAS/COALGAS/REFORMGAS/TiCl4) + `ItemBedrockOreNew` grades | `pyrocoker` 43 rows, `slopperradiolysis` | pyro oven 43/56 skipped (incl. 30 bedrock-roast rows: 6 types × 5 grades); coker GAS_COKER→REFORMGAS | Absent fluids/items (see §C fluids) |
| 38 | `rag`-family leftovers: `cigarette`, `scrap_plastic` (+ `briquette`, `padlock`/`key_kit`) | `collect1`, `legacy2`, `keyforgemisc` | Yomi/Number-Nine bobblehead recipes + shredder scrap; DiFurnace briquette fuel; keyforge recipe (padlock) | Absent (`rag` item lang-present now; cigarette/scrap/briquette/padlock absent) |
| 39 | Explosives crafting consumables: `stick_dynamite`, `safety_fuse` wiring, smokeless powder/he-ingot tags | `explosives` (15 blocks creative-only) | all conventional charge/mine crafting | Mixed: `safety_fuse`/`ducttape` lang-present; `stick_dynamite` absent |
| 40 | `sand_mix` missing subtypes (uranium/polonium/boron/lead/quartz) + `stone_resource` BAUXITE block | `glass1` 6 recipes, `soldermixer2` | ash/uranium/polonium/boron/lead glass smelts, quartz arc-furnace glass, polarized glass; BAUXITE_SOLUTION mixer fluid | Absent subtypes/block (fluid exists) |

Honourable mentions just outside the top 40: `siren_track` items (now lang-present, 20 variants — `anvil2` 20-count loop needs recipe re-check), `ammo_standard` BMG50_SM / `ammo_secret` BMG50_BLACK meta variants (`assembly3`), `ore_bedrock/ore_bedrock_oil/ore_volcano` block forms (lookup-only, §C world), `asbestos_*` armour pieces beyond the helmet (full-set checks fail closed, `legacy2`/`masks`), `drive_*` flight-data variants beyond empty/flash (`assembly3` lander/lambdarocket rows; several drive lang keys now present).

## C. Skipped mechanics / block behaviours, by subsystem (deduplicated)

Repeated cross-cutting systems first, then per-theme items. A bullet cites the slices that state it; identical replacements (e.g. “`TilePort` replaced by passive proxies”) are counted once here.

### Cross-cutting systems (highest leverage)

- **`TilePort` / `setupAllPorts` / `setupPowerPorts` layer not ported** — replaced by passive ring/shell proxies, `UniNodespace`, or plain typed receivers (`batteries`, `autosawicf`, `converters`, `cyclotron`, `industrial`, `orbusprecass`, `pyrocoker`, `slopperradiolysis`, `utilmachines`, `chemfactory`, `fluidvalves1`, `power3`, `deuterium`). Side-specific port conditions (FIFO order, per-cell slots) are approximated or lost.
- **Copy/config integration absent everywhere**: `IFluidCopiable` + fluid copier (7 slices: `cyclotron`, `deuterium`, `icfsystem`, `industrial`, `pyrocoker`, `slopperradiolysis`, `utilmachines`), `IConfigurableMachine` JSON (`converters`, `icfsystem`, `industrial` hydrotreating JSON, `machines5` config loader), crane `getSettings/pasteSettings` copy-tool (`cranes`), settings copier (`utility1`). Machines run on compiled-in original defaults.
- **`ILookOverlay` look-at HUD absent** (aimed tank/power/heat lines): `autosawicf`, `fluidvalves1`, `industrial`, `powergen`, `powergen2`, `deuterium`, `conveyors`/`cranes` face overlays, `drone1` walker overlays. `IAnalyzable` debug info likewise absent (`fluidvalves1`, `ducts1`).
- **`IBatteryItem` / `Library.chargeTEFromItems` absent** (8 slices): battery slots in ammo press/autocrafter, chemfactory, cyclotron, orbus, combustion engine/turbofan, pyro oven, fracking tower, turrets are inert (`ammopress`, `chemfactory`, `cyclotron`, `orbusprecass`, `powergen`, `pyrocoker`, `utilmachines`, `turrets`).
- **OpenComputers + Redstone-over-Radio not ported as systems**: OC callbacks/nodes dropped in `ducts1`, `fluidvalves1`, `radio1` (AUTOCAL/TELEX callbacks), `keyforgemisc`, `turrets/turret2`, `pneumatic1` exporter; RTTY bus exists only as the partial `RbmkRtty` (`radio1`, `signals1`, `legacy3` radar) — satellite relay has no destination (`satellitefx`), `rtty_card` unregistered (`soldermixer2`).
- **No config system**: `enable528`, expensive mode, `pollutionMult` (constant 1), `MobConfig.enableHives/hiveSpawn`, `GeneralConfig.enableMycelium`, RTG decay config, machine overrides — all read as original defaults or dropped (`assembly3`, `orbusprecass`, `pile1`, `epresschamber`, `hiveworld`, `pollution`, `plants2`, `keyforgemisc`, `powergen2`).
- **`ExplosionVNT` not ported**: glyphid dig explosion, microwave explosion, orbital-laser damage run vanilla/allocator substitutes (`glyphids`, `glyphid2`, `keyforgemisc`, `satellitefx`); VNT damage curves/special effects differ (`signals1` self-destruct, `satellitefx` precision laser).
- **Armor/damage-resistance core not ported**: `DamageResistanceHandler` (estradiol bonus, glyphid acid %, asbestos fire behaviour), `ArmorUtil` (crab healing, bomb-multi scan), `ArmorModHandler` helmet attachment/recursion (`armorability`, `glyphids`, `masks`, `gases1`, `bombmulti`, `power3`). Asbestos set has only the helmet, so full-set checks fail closed (`legacy2`, `masks`).
- **`IUpgradeInfoProvider`/`UpgradeManagerNT` replaced by direct tier sums** (`cyclotron`, `mininglaser`, `pyrocoker`, `slopperradiolysis`, `utilmachines`); **`IPersistentNBT`/`IPersistentInfoProvider` not ported** — breaking a machine does not carry tank/HE in the dropped item (`batteries`, `deuterium`, `fluidvalves1`, `industrial`, `orbusprecass`).
- **`networkPackNT` replaced by `ContainerData`/update tags** with known truncations (FEnSU syncs low 64 bits of `BigInteger`, `batteries`; chemfactory needs a 69-entry `ContainerData`, `chemfactory`).

### Reactors / machines

- Assembly serializer limits: no fluid fields (15 `assembly3` rows + `ass.package*/unpackage*` templates), expensive alternates `inputItemsEx` dropped (28 flagged recipes), 528 pools dropped, `setupNamed` flag absent (`assembly3`).
- Precision-assembler fluid recipes stay unported: PERFLUOROMETHYL / PERFLUOROMETHYL_COLD / HELIUM4 inputs (`orbusprecass` rows 3–6); orbital-assembly outputs need `singularity`, welded tcalloy/cdalloy, BSCCO dense wire.
- `custom_machine` core rules deferred: flux/heat receiver buffers “not invented”, config JSON/GUI only partially loaded (Paper Press only), no `ModulePatternMatcher` ore-dict recipes (`cm1`, `legacy3`).
- Multiblock/dummy simplifications: `BlockDummyable` footprints flattened to core+proxy cells, item access through core only, slice-local invisible shell blocks (`turrets`, `turret2`, `converters` drain, `cranes` splitter, `industrial`, `utilmachines` oven/fracking shells, `legacy3` dummy shell, `rails1` dummyable rules).
- Conveyor/crane transport has no network: no `IConveyorBelt`, `EntityMovingItem`, `EntityMovingPackage` (`conveyors`, `cranes` items 1–6); router/extractor/boxer endpoints insert into neighbours instead.
- Kinetic/creation machines lose their moving parts: autosaw blade item/wear, ICF assembly error markers + controller JSON, chemfactory global recipe selector packet, exposure-chamber `onScrew` un-multiblock, E-press reference-capsule/stored-particle rendering (`autosawicf`, `icfsystem`, `chemfactory`, `epresschamber`).
- Battery-machine behaviours: socket beam replaced by direct damage, BAT9000 antimatter `checkFluidInteraction` dropped, big-tank tilt/antimatter explosion dropped (`batteries`, `deuterium`).
- Pneumatic storage: live neighbour discovery replaces `UniNodespace` monitors/expiry (whole-request semantics changed); RoR exporter control absent (`pneumatic1`).

### Power

- `TilePort` power ports and `IEnergyReceiver`/`PowerNet` explicit updates replaced by `UniNodespace` discovery in the order of the port network tick (`power3`, `batteries`).
- HE→RF converters use Forge Energy; original CoFH RF API does not exist (`converters` item 1 — by necessity, not a silent drop).
- Charger/Tesla/capacitor craftability blocked by §B rows 3/5 (`power3` recipes present for tesla/charger; capacitor battery_pack recipes absent).
- Siren/tape-drive/computer packet radius (1,500 blocks original) not guaranteed — chunk-tracked updates instead (`machines7`).

### Fluids

- Missing fluid *types* (not just recipes): pyro list HEATINGOIL(_VACUUM), RECLAIMED, PETROIL, *_CRACK/*_REFORM family, SOURGAS, REFORMGAS, LPG, BIOFUEL, REFORMATE, XYLENE, SYNGAS, COALGAS, TITANIUM_TETRACHLORIDE (`pyrocoker`); fluid-dict items `Fluids.X.getDict(n)` have no equivalent (HIMARS-TB pods, `ass.mpw10taint` WATZ dict, `assembly3`).
- Tar family collapsed to crude `oil_tar`: `ANY_TAR.any()` four subtypes missing (`chemplant3` tarsand/tel).
- Barrel reactions: antimatter-barrel reaction code “not ported at all” (`orbusprecass:71` context); corroded/plastic barrel fluid-trait reactions are slice-local approximations (`tanks1`).
- Fluid duct/pump interaction: `NONE` connection disabled until configured, sneak-recursive identifier shortcut replaces Ctrl/Alt sampling, analyzer absent (`ducts1`, `fluidvalves1`); gauge readings via block-entity updates instead of 25-block tick packets (`ducts1`).

### Weapons

- Bombs/explosives/turrets/nukes are overwhelmingly **creative-only** (no recipes): `explosives` (15 blocks + both detonators), `bombmulti`, `nukebombs` (4 bombs), `turrets`/`turret2` (all assembly inputs missing), `bombs2` partial (8 recipes present, §B rows 12/13/27 blocked).
- Deferred bomb content (`nukebombs` “Not ported”): `nuke_custom/fleija/tsar/prototype/solinium/n2/balefire`, crashed-bomb block, starter kits, bomb renderers, nuke creative tab; component lore shipped in lang but not rendered.
- Turret systems missing: radar-designated targets (Howard), AI-chip/biometry whitelist, battery charging, OC/ROR hooks, casing ejects, artillery chunk loading, gas-shell mist calls, phosphorus lingering fire, cargo-shell stick/empty (`turrets`, `turret2`).
- Shrapnel/gas effects dropped: shrapnel-mine 45-pellet shower, `ExplosionLarge` particles/rubble, `EntityMist` quadrant behaviour kept only slice-locally (`explosives`, `bombmulti`, `turret2`).
- Disperser/glyphid-gland fluid subtype (1.7.10 damage value) has no 1.20.1 item equivalent; gland is a plain stack looked up at runtime (`glyphids`, `glyphid2` Brenda).
- Known failing tests cited across slices (verify before scheduling): `custommissilefliesanddetonateswiththewarhead` (`decopipes1`, `jungle1`, `ladders1`), `nukeentitiesbecomevisibleafterthechunkticks` unresolved since before `machines7` (`machines7` verification table).

### World

- Pollution incomplete at the edges: smoke tanks exposed but never consumed (no chimney consumer), lead-poisoning/hazmat/mob-spawn-buff/fog/refinery-on-fire omitted, detector shows one action-bar line instead of three overlay lines (`pollution` summary).
- Hive worldgen: feature not registered (1-in-256 roll absent), nest loot (`deco_loot`/`LootGenerator.lootBones`) not ported, config/map-feature/modded-dimension gates simplified (`glyphid2`, `hiveworld`).
- Jungle/red-room structures: spikes damage source generic, `config.corrupted` flag + red-keyhole generator missing (corruptedImpact callers dead), BOT-Prime circle inert, tablet/secret-booklet GUIs unimplemented, Trenchmaster loot falls back to NCRPA (`jungle1`, `stones1`).
- Ore/worldgen items: `ItemBedrockOreNew` grades (roasted/washed/primary/byproducts/crumbs) and `ItemBedrockOreBase.setOreAmount` Perlin world-gen not ported (`pyrocoker`, `slopperradiolysis`); `ore_bedrock*`/`ore_volcano` conversions lookup-only/inert (`bombs2`, `machines5`); porous-stone tag generation modernised (`stones1`).
- Radiation/gas edges: `ItemNuclearWaste` custom dropped-entity/unlimited-lifespan missing (`radiation1`); `ashglasses` gated cloud particles and gas HUD sync absent, TIC torch compat skipped, lung-disease stored in a new capability (meds’ herbal-paste lung effects and `syringe_mkunicorn` blocked) (`gases1`, `tanks1`, `meds`).
- Plants: worldgen/structure placement, Bobmazon offers, WIAJ canning scenes not ported (`plants2`); autosaw immature-willow `shouldIgnore` constant-false (`autosawicf`, `utilmachines`).
- Geysers: `EntityOrangeFX` custom particle entity not ported (`legacy3`).

### Deco / locks / misc machines

- Lock system absent as items: `ItemLock`, `TileEntityLockableBase`, `ItemKeyPin` placement, `key_kit`/padlocks, pin-picking, mufflers, strict-redstone/lock-install door modes (`wands1`, `keyforgemisc`, `doors2`, `doors3`, `deco2` filing cabinet, `crates1`) — lock *data* persists, nothing applies it.
- Pedestal default rings beyond Dani/broken-Maresleg lack dependencies (selenium-steel secrets, special mods, cinnabar, AMAT family, canned slime, secret ammo) (`deco2`).
- Connected textures: glass CT borders and polarized lodestar viewing effect absent; `cm_tank` uses cutout + `skipRendering` approximation (`glass1`, `cm1`).
- Floodlight/spotlight projected-light blocks were out of scope in `lighting1`; `wands1` later claims a complete `SpotlightBeamBlock` — beam parity between the two slices is unverified in notes and should be re-checked before scheduling beam work.

## D. Client-side / render / GUI / audio — explicitly unverified or simplified

37 slices state in so many words that client rendering/audio was not checked, not exercised, or cannot be verified by the dedicated-server GameTest suite (examples: `bombs2:3`, `collect1:62`, `crate2:57`, `deco6:30`, `drone1:29`, `ducts1:41`, `fluids3:42`, `gases1:150`, `ladders1:28`, `legacy2:105-116`, `machines5:33`, `pneumatic1:46`, `reactorleft1:37`, `sounds:26`, `soyuz1:34`, `stairs1:40`, `steel1:32`, `wiring2:38`). The categories below dedupe those statements; rendering *code* existing port-side does not contradict them — the claim in every case is “not visually verified in a running client”.

- **TESR/OBJ machine renderers replaced by static cubes/models** (16 “No TESR” section headings; 42 slices mention a missing renderer): `RenderAmmoPress` (`ammopress`), `RenderAutosaw` (`autosawicf`), `RenderChemicalFactory` + flywheel (`chemfactory`), cyclotron/PUREX TESR (`cyclotron`), deuterium tower/tanks (`deuterium`), `RenderEPress`/`RenderExposureChamber` (`epresschamber`), fluid-valve pumps/rotor/links (`fluidvalves1`), `RenderICF*` (`icfsystem`), boiler/hydrotreater (`industrial`), microwave/RTG (`keyforgemisc`), mining-laser beam spirals (`mininglaser`), `RenderOrbus`/prec-assembler ring (`orbusprecass`), combustion-engine/turbofan (`powergen`), pyro/coker towers (`pyrocoker`), slopper/radiol­ysis (`slopperradiolysis`), `RenderFurnaceCombination` etc. (`utilmachines`), `RenderLPW2/Chungus/SatLink/TrackingRadar` → `block_steel` cube (`legacy3`), battery socket/FEnSU/BAT9000 (`batteries`), drain/funnel pipe TESR (`converters`), crane face renderer (`cranes`), conveyor `RenderMovingItem` (`conveyors`), bomb/turret/nuke static models (`bombmulti`, `turrets`, `nukebombs`). Original tree has 607 files under `src/main/java/com/hbm/render` (239 in `render/tileentity` alone); only 34 original renderer class stems are even mentioned in port sources — most machine animation (rotors, pistons, beams, flywheels) is absent, replaced by Forge OBJ/static models where a slice added them.
- **No entity/mob renderers**: glyphids stage 1+2 (“invisible until” a renderer exists, `glyphids`, `glyphid2`), `RendererObjTester` dropship POD (`final1`), weapon `ItemRender*` family (26 files under original `render/item`, no port stems), mask worn models/blur overlays (`ModelGasMask`, `ModelM65`, `masks`).
- **GUI simplifications**: 1.7.10 fluid texture atlas replaced by tinted colour fills (`crate2` drone crate, `icfsystem`, `legacy3`, `orbusprecass`, `pyrocoker`, `chemfactory`); ghost items not drawn (`chemfactory`); tank graphics/startup digits simplified (`powergen2`); radiolysis info panels + `IInfoProviderEC` absent (`slopperradiolysis`); ICF controller has no GUI at all (`icfsystem`); satellite terminal GUI absent — no client packet for scanner/miner (`satellitefx`); wand structure/jigsaw/tandem editor screens skipped (`wands1`); tablet/secret-booklet GUIs (`stones1`); hover hints English literals (`signals1`, `pneumatic1`).
- **HUD/overlay absences**: `ILookOverlay` everywhere (§C), drone-linker held HUD + particle lines (`drone1`), gas-exposure HUD sync (`gases1`), pollution detector 3-line overlay → 1 action-bar line (`pollution`), proximity packets/look overlays (`signals1`).
- **Audio**: `sounds/NOTES.md` registers 355 events and 509 source references but states “Client playback was not auditioned”. Per-slice silent machines are listed in §C bullets; concretely unported loops/effects include `block.pressOperate` (press silent, `epresschamber`), PUREX loop (`cyclotron`), `block.pyroOperate` + vent hiss (`pyrocoker`), engine/turbofan loops + door animation (`powergen`), ammo/turret/centrifuge firing sounds (`turrets`, `turret2`, `ammopress`), syringe/radaway/filter-screw/screm sounds (`meds`, `masks`, `mininglaser`), boiler/hephaestus attenuation only (`machines5`), fluid-valve per-action pitch envelope (`ducts1`).
- **Particles**: `AuxParticlePacketNT` bursts (autosaw redstone burst, slopper giblets, glyphid waypoint debug, satellite “muke”), bomb-multi acid-mist/chlorine cloud invisibility and mushroom particle tower (`bombmulti`), `ashglasses` gas clouds (`gases1`, `tanks1`), tank crit-particle default sprite (`tanks1`).
- **Explicitly “not visually checked” single-slice statements** beyond the generic dedicated-server caveat: `anvils:27`, `legacy2:110` (DiFurnace extension OBJ renderer), `legacy2:116` (DiFurnace screens), `wiring2:38` (client rendering + HUD), `steel1:32`, `reactorleft1:37`, `signals1:30`, `rails1:193-198` (model transforms approximated, not visually tested), `machines7:28` (client rendering/playback not tested), `jungle1:38` (“The client was not launched”).

## E. Proposed next slices (value-ordered, small first)

1. **Autogen pipe items + tags** — Scope: register per-material pipe items (`*_pipe` for steel/copper/iron/aluminium/lead/dura/rubber) and populate `forge:pipes/*` tags. Originals: `Mats.*.pipe()` autogen cited in `assembly3/NOTES.md`, `decopipes1/NOTES.md`. Expected files: `port/.../item/` material registration + `data/forge/tags/items/pipes/*.json` + recipe JSONs for assembly/anvil rows. Dependencies: none; unblocks §B rows 1/2/11 (~25 recipes).
2. **Battery-pack family + `IBatteryItem`** — Scope: 12 `battery_pack_*` variants and the `Library.chargeTEFromItems` battery-slot API (slots stop being inert in 8 machines). Originals: `ItemBatteryPack`, `Library` (cited in `batteries/NOTES.md`, `ammopress/NOTES.md`). Expected: item registration (+item models/lang), `port/api` battery interface, teleporter/capacitor recipe JSONs. Dependencies: none; unblocks §B row 3.
3. **Parts families: `part_generic`, mechanism, shell** — Scope: register `part_generic_*` (LDE/ALCLAD/GLASS_POLARIZED/PISTON_HYDRAULIC…), `<mat>_mechanism`, specialty `<mat>_shell` items. Originals: `ModItems.part_generic` matrix, `Mats.*.mechanism()/shell()` (`assembly3`, `chemplant3`). Expected: parts registration slice + satellite/turret/chemplant recipe JSONs. Dependencies: #1/#2 for combined recipes; unblocks §B rows 4/8/9.
4. **Exotic wire + specialty plate autogen** — Scope: `wire_dense_*`/`wire_fine_*` for neodymium/magtung/schrabidium/BSCCO/SBD/carbon/zirconium/alloy, `plate_cast_*` and `plate_welded_*` for desh/tcalloy/cdalloy/zirconium/osmiridium/resistant alloys. Originals: `WireMaterial`, `WeldedPlateMaterial` (`coils1`, `cm1`, `dfc1`). Expected: extend existing wire/plate registration loops + coil/fusion/cm/dfc/watz recipe JSONs. Dependencies: none (materials exist); unblocks §B rows 5–7/10.
5. **Assembly/prec-assembler serializer fluids** — Scope: add fluid input/output (+ expensive-alternate) fields to `hbm:assembly` and the prec-assembler serializer, then port the 15 fluid rows and `ass.package*` templates. Originals: `AssemblyMachineRecipes` fluid rows, `PrecAssRecipes` (`assembly3:388`, `orbusprecass:136`). Expected: recipe-type/serializer code + JSONs. Dependencies: `HbmFluids` entries exist; independent of item slices.
6. **Chem-plant small blockers** — Scope: `powder_cement`, `fuel_additive` variants, `bacteria`, `chocolate`, `chunk_ore` (RARE/ILMENITE), four tar subtypes/tag for `oil_tar`. Originals: `ChemicalPlantRecipes` rows in `chemplant3/NOTES.md`. Expected: plain-item registration (pattern of `items3`) + tar tag + 23 chemplant JSONs. Dependencies: #3 for ALCLAD rows; unblocks §B rows 14–16/22 and most of chemplant3’s remainder.
7. **Detonation consumables + defuser** — Scope: `det_cord`, `det_charge`, `ingot_c4/semtex`, `stick_dynamite`, and the `defuser` tool wired to existing DEFUSER hooks. Originals: `BlockChargeBase`/`ExplosiveCharge`, `ItemDefuser` (`explosives`, `bombs2`). Expected: bomb/explosives registration additions + crafting/assembly JSONs, `ISpecialToolable` defuser tests. Dependencies: #2 for charge recipes using battery_pack; unblocks §B rows 12/13/26/27 (Flame War still needs flame_* items — include them here as plain items).
8. **Drone entities + dispatcher** — Scope: `EntityDeliveryDrone`/`EntityRequestDrone`/`EntityDroneBase` flight, chunk-loading, pickup/unload/return, requester dispatch timer. Originals: `entity/item/Entity*Drone.java` (`drone1`, `crate2`). Expected: `port/entity/drone/` + renderer + waypoint/dock wiring tests. Dependencies: `drone_linker` item exists port-side; unblocks drone-crate logistics end-to-end (item/fluid modes already stored).
9. **Copy-tool / fluid-copiable system** — Scope: shared `IFluidCopiable` + copy-tool item + settings paste for tanks/machines (fluidvalves first). Originals: `IFluidCopiable`, `ItemFluidIdentifier` usage (`fluidvalves1`, `ducts1`, `deuterium`). Expected: `port/api/fluid/trait/` addition + tool item + 3–4 machine integrations. Dependencies: none; removes the single most-repeated “not ported” line (7 slices).
10. **TilePort layer (port-side equivalent)** — Scope: typed port cells with per-face conditions/FIFO replacing passive proxies, starting with batteries + chemfactory/cyclotron. Originals: `TileEntityMachineBattery.setupPowerPorts`, `TilePortShapes` (`batteries`, `chemfactory`). Expected: `port/api/tile/` port registry + migration of 2–3 machines as proof. Dependencies: #9 optional; larger than #9, hence later despite wider reach.
11. **Look-overlay HUD system** — Scope: `ILookOverlay` crosshair lines (tank/power/heat) + gas-exposure HUD sync + drone-linker HUD. Originals: `ILookOverlay` implementors (`autosawicf`, `industrial`, `fluidvalves1`). Expected: `port/client/` overlay handler + per-machine `printHook` ports. Dependencies: client-only; also closes §D HUD category.
12. **Conveyor moving-item network** — Scope: `IConveyorBelt` + `EntityMovingItem` (+package items) so conveyors/cranes actually transport between machines. Originals: `entity/item/EntityMovingItem/Package`, `IConveyorBelt` (`conveyors`, `cranes`). Expected: `port/block/conveyor/` network code + renderer. Dependencies: none in code; behaviour change is wide, so gate behind GameTests first.
13. **Combat core: `ExplosionVNT` + damage-resistance handler** — Scope: VNT-style explosion damage/allocator and `DamageResistanceHandler`/`ArmorUtil`/`ArmorModHandler` equivalents. Originals: `ExplosionVNT`, `DamageResistanceHandler`, `ArmorModHandler` (`glyphids`, `armorability`, `masks`). Expected: `port/explosion/`, `port/radiation/` hooks + glyphid/turret/satellite call-site swaps. Dependencies: #8/#12 independent; moderate size, high correctness value.
14. **World completion: loot/locks/hive** — Scope: `deco_loot` + `LootGenerator`, `ItemLock`/`TileEntityLockableBase` + key/padlock items, hive worldgen feature registration. Originals: `LootGenerator`, `TileEntityLoot`, `ItemLock` (`hiveworld`, `wands1`, `keyforgemisc`). Expected: `port/worldgen/` feature + block/entity additions + structure-wand loot wiring. Dependencies: none; unblocks nest loot, wand_loot, door lock installation.
15. **Mob completion batch** — Scope: crabs (3), creeper variants (5), `EntityParasiteMaggot`, `EntityRubble`, BOT Prime head/body + `spawn_worm`, and glyphid/mob renderers+models. Originals: `entity/mob/*` (`power3`, `glyphids`, `jungle1`). Expected: `port/entity/mob/` registrations + client models (`GlyphidClient` pattern). Dependencies: #13 for rubble/damage paths; #14 for hive loot positions.
16. **Client verification + TESR/audio pass** — Scope: run `runClient`, fix model/GUI breakage, then port the highest-visibility TESRs (chemfactory flywheel, ammo press, cyclotron/PUREX, ICF, orbus ring, mining-laser beam) and machine audio loops; audition the 355 registered sounds. Originals: `render/tileentity/*` (239 files), `HbmSounds` (`sounds/NOTES.md`). Expected: `port/client/` BERs + sound-event wiring per machine. Dependencies: #11 for HUD; deliberately last because every slice above changes what is on screen.

Deliberately not in the first 16: the train system (`rails1` — large, self-contained, schedule after #12), the missing pyro fluid *types* + `ItemBedrockOreNew` (§B row 37 — one fluid-registration slice, valuable but narrower than autogen items), crate-pool consumables (`can_*`/`canned_*`/guns, §B rows 30/31 — plain-item slice that can be inserted anywhere), and OC/RTTY completion beyond the existing `RbmkRtty` bus (needs a mod-compat decision first).

## Method / limits of this audit

- “Mention counts” are mechanical (backtick/snake-id occurrences in gap sections + explicit recipe-row counts where a note tabulates them); they rank *attention in the notes*, which correlates with, but is not identical to, in-game impact. HEAD presence for §B was checked against `en_us.json` lang keys and `register("…")` strings in port Java only — dynamically generated IDs (material loops) can produce false “absent” results for individual variants, which is why families, not single variants, are ranked.
- Entity absence in §A mixes two evidence classes, labelled per row: explicit “not ported” statements in slice notes (strong) vs. class-name absence in the port tree (weaker — renamed/generic replacements exist for missiles and bullets). Re-check port entity-type registrations before scheduling any §A row marked “registry diff only”.
- Several notes contradict each other across time (`lighting1` beams out-of-scope vs. `wands1` complete beam block; `explosives` missing `stick_*` vs. `items3` registering them; `utilmachines` `plant_dead` absent vs. `plants2` porting it). Where a later slice contradicts an earlier one, this report notes the item as a *recipe/wiring* gap rather than a registration gap.
- No runtime verification was performed (per task constraints: no Gradle, no client launch). Every “unverified” claim in §D is the slice author’s own statement, cited to its note file.
