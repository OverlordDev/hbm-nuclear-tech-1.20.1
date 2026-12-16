# miscitems1 — remaining crafting, recycling and consumable items

Worktree `wt-miscitems1`, base commit `7e4f0bd7d`, project `port-1.20.1`.
Originals read: `items/ModItems.java` (misc item block), `items/ModItemsArmor.java`,
`items/special/{ItemCigarette,ItemRag,ItemDemonCore,ItemDigamma,ItemSyringe,ItemDrop,ItemPlasticScrap}.java`,
`items/armor/{ItemModCladding,ItemModObsidian,ItemModInsert,ItemModSensor,WingsMurk,JetpackBase,ArmorAshGlasses,ItemArmorMod}.java`,
`items/tool/{ItemOilDetector,ItemSurveyScanner,ItemOreDensityScanner,ItemAnalysisTool,ItemPowerNetTool,ItemDigammaDiagnostic,ItemDetonator,ItemSwordMeteorite,ItemToolBox}.java`,
`items/machine/{ItemChemicalDye,ItemMachineUpgrade}.java`, `items/weapon/ItemGrenadeFishing.java`,
`blocks/bomb/BlockDummyable.java`, `blocks/IAnalyzable.java`, `inventory/recipes/{CrystallizerRecipes,ShredderRecipes,PressRecipes,CombinationRecipes,BreederRecipes,AssemblyMachineRecipes,BlastFurnaceRecipes,BlastFurnaceRecipesNT}.java`,
`inventory/recipes/anvil/AnvilRecipes.java`, `crafting/{SmeltingRecipes,ArmorRecipes,ConsumableRecipes,ToolRecipes,PowderRecipes,WeaponRecipes}.java`,
`main/CraftingManager.java`, `main/ModEventHandler.java`, `handler/HazardRegistry.java`,
`tileentity/machine/{TileEntityMachineAssemblyMachine,TileEntityMachineChemicalPlant,TileEntityReactorZirnox,TileEntityFusionBreeder,TileEntityTurretMaxwell}.java`,
`tileentity/machine/fusion`, `hazard/HazardRegistry.java`, `util/ContaminationUtil.java`,
and all ten original `assets/hbm/lang/*.lang` files.

**`HbmPort.java`, existing lang JSONs, `MaterialGameTests.java`, originals and unrelated tests were not edited / not committed.**
Registration is a new package `com.hbm.port.item.miscitems` with guarded `register(IEventBus)` and a working
`@Mod.EventBusSubscriber(modid=HbmPort.MOD_ID, bus=MOD)` `FMLConstructModEvent` self-registration.

## 1. Items (132 registered, flattened ids)

| Family | Count | Port ids | Stack / rarity | Creative tab (port) | Texture / model |
|---|---:|---|---|---|---|
| Briquettes | 4 | `briquette_coal`, `briquette_lignite`, `briquette_wood`, `briquette_peat` | 64 | ingredients | `briquette.{coal,lignite,wood,peat}.png`, generated; fuel 2000/1600/400/1200 |
| Plastic scrap | 24 | `scrap_plastic_<type>` for all `PlasticScrapType` values | 64 | none (original `setCreativeTab(null)`) | shared `scrap_plastic.png` |
| Circuit star pieces | 24 | `circuit_star_piece_<type>` | 64 | none | `circuit_star_piece.<type>.png` |
| Circuit star components | 4 | `circuit_star_component_{chipset,cpu,ram,card}` | 64 | none | `circuit_star_component.<type>.png` |
| Chemical dyes | 16 | `chemical_dye_<color>` | 64 | ingredients | two-layer model `chemical_dye.png` + tinted `chemical_dye_overlay.png`; 16 original colors |
| Meteorite hot items | 3 | `ingot_meteorite`, `ingot_meteorite_forged`, `blade_meteorite` | 64 | ingredients | `HotItem(200)` |
| Rag | 1 | `rag` | 64 | ingredients | `rag.png`; `RagItem` |
| Demon core open | 1 | `demon_core_open` | 64 | ingredients | `demon_core_open.png`; `DemonCoreItem` |
| Digamma particle | 1 | `particle_digamma` | 64 | ingredients | `particle_digamma.png`; container `particle_empty`; `DigammaParticleItem` |
| Crystals | 3 | `crystal_xen` (stack 1), `crystal_horn`, `crystal_charred` | 1 / 64 / 64 | ingredients | `CrystalXenItem`, `LoreItem` |
| MKU syringe | 1 | `syringe_mkunicorn` | 64 | none (original null) | `syringe_mkunicorn.png`; `MkunicornItem` |
| Gas sensor | 1 | `gas_tester` | 1 | combat | `gas_tester.png`; `SensorItem` (extra slot mod) |
| Cigarette | 1 | `cigarette` | 16 | food | `cigarette.png`; `CigaretteItem` |
| Cladding | 6 | `cladding_{paint,rubber,lead,desh,ghiorsium,obsidian}` | 1 | combat | cladding slot mods; rad 0.025/0.005/0.1/0.2/0.5; `RadCladdingItem`, `ObsidianCladdingItem` |
| Inserts | 11 | `insert_{kevlar,sapi,esapi,xsapi,steel,du,polonium,ghiorsium,era,yharonite,doxium}` | 1, durability 1500/1750/2000/2500/1000/1500/500/2000/25/9999/9999 | combat | kevlar slot mods; exact damage/projectile/explosion/speed values |
| Machine upgrades | 7 | `upgrade_{smelter,shredder,centrifuge,crystallizer,nullifier,screm,5g}` | 1 | ingredients | `MachineUpgradeItem(SPECIAL, 0)`; existing upgrade tooltip lines |
| Toolbox | 1 | `toolbox` | 1 | tools | `kit_toolbox.png` model; `ToolboxItem` + menu/screen/inventory |
| Dead man's detonator | 1 | `detonator_deadman` | 1 | tools | `detonator_deadman.png`; `DeadmanDetonatorItem` |
| Utility tools | 6 | `oil_detector`, `digamma_diagnostic`, `ore_density_scanner`, `survey_scanner`, `power_net_tool`, `analysis_tool` | 1 | tools | `OilDetectorItem`, `DigammaDiagnosticItem`, `OreDensityScannerItem`, `SurveyScannerItem`, `PowerNetToolItem`, `AnalysisToolItem` |
| Fishing dynamite | 1 | `stick_dynamite_fishing` | 16 | combat | `stick_dynamite_fishing.png`; `FishingDynamiteItem` + `FishingDynamite` |
| Limp wings | 1 | `wings_limp` | 1 | combat | `wings_limp.png`; `WingsLimpItem` chestplate-slot mod |
| Goggles | 2 | `goggles`, `ashglasses` | 1 | combat | `HbmArmorItem` iron helmet, hazard LIGHT+SAND; `hbm:textures/armor/goggles.png` / vanilla iron layer |
| Meteorite swords | 12 | `meteorite_sword`, `_seared`, `_reforged`, `_hardened`, `_alloyed`, `_machined`, `_treated`, `_etched`, `_bred`, `_irradiated`, `_fused`, `_baleful` | 1, unbreakable (uses 0) | combat | shared `meteorite_sword.png` handheld model; `MeteoriteSwordItem` attack totals 9,10,12.5,15,17.5,20,22.5,25,30,35,50,75; tier 4/0/50/200 repair `plate_paa`; italic `$`-split desc |

Reused already-ported items/lookups (not re-registered): `rag_damp`, `rag_piss`, `demon_core_closed`,
`particle_empty`, `cladding_iron` (`CombatRegistration`), `circuit_star` (`MissingItems2Registration`), and
`rune_isa` (`MissingItems2Registration`; plain stack-1 item, no glint). `rune_isa` recipe was added; its existing
lang/model/texture were left untouched.

Dead/nonexistent original ids skipped: `crystal_energy`, `particle_aelectron`, `particle_aproton`,
`toolbox_legacy` (only stale `ignoreMappings` references, no item/texture/table entry). Also skipped: `detonator_de`
(block/item absent), `book_of_` (requires unported `page_of_*` pages, container/GUI book, gavel/balefire; Bobmazon
offer already skipped), `spawn_ufo` absent, advanced-tool recipes (`bismuth/starmetal/volcanic_*`) blocked by absent
items, and the rock-mill `rock.swamp` peat-briquette source (no rock mill in port; peat briquette item itself exists).
`insert_doxium` has no crafting recipe in the 1.7.10 source (item/durability only).

## 2. Recipes and table changes

### JSON recipes (141 files + 1 item tag)

| Type | Count | Details |
|---|---:|---|
| Crafting shaped/shapeless | 58 | upgrades 7; crystals/runes/plushies 9; rag/robes/bismuth/liquidator 13; cladding/inserts 17; gas_tester/goggles/ashglasses/cigarette/sword 5; tools/toolbox/deadman/fishing dynamite 7. Exact original patterns, keys and counts (cigarette x16, rag x4, crystal_pulsar x32, etc.); `fluid_barrel_full` uses `forge:partial_nbt` `{"Fluid":24}` (PEROXIDE id 24); `bismuth_boots` reused existing JSON; all tags validated (`forge:*`, `hbm:any_plastic_ingot`, `minecraft:wool`, `forge:glass_panes`). |
| Smelting | 10 | briquette coal/lignite/wood -> coke_coal/coke_lignite/charcoal (1.0 XP); rag_damp/rag_piss -> rag (0.1); `#hbm:scrap_plastic` -> ingot_polymer (0.1); meteorite_sword -> seared and ingot_meteorite/forged/blade self-heat with result NBT `heat:200` (0 XP). |
| Crystallizer (`recipes/crystallizer`) | 43 | 24 scrap_plastic -> circuit_star_piece (600t, PEROXIDE 500); 18 dye rows (6 dusts x WOODOIL/FISHOIL/LIGHTOIL 100mB, 20t, product 0.15, output 4 dye; black=coal tag, white=titanium tag, red=powder_iron, yellow=tungsten tag, green=copper tag, blue=cobalt tag); meteorite_sword_treated -> etched (600t, PEROXIDE 500). |
| Shredder (`recipes/shredder`) | 26 | All 26 bobbleheads -> mapped `scrap_plastic_*` (NONE->board_blank; STRENGTH->bridge_bios; ...; WOLF->graphical_card), count 1. |
| Blast furnace | 3 | `blast_meteor_sword` (cobalt tag + sword_hardened -> alloyed, 1200t), `blast_meteor` (cobalt tag + powder_meteorite -> ingot_meteorite, 600t), `blast_starmetal` (saturnite tag + ingot_meteorite -> ingot_starmetal, 600t). |
| Assembly | 1 | `assembly/satellite_xenium_resonator` (ass.xenrelay): cast gold plate tag x16, photo_panel x32, crystal_xen x1, circuit_bismoid x24, part_generic_lde x4, circuit_controller_advanced x1 -> satellite_xenium_resonator, 1200t, 25000 power. |
| Item tag | 1 | `data/hbm/tags/items/scrap_plastic.json` lists all 24 scrap ids for the polymer smelting recipe. |

### Java recipe tables / counts

| Table | Old | New | Change |
|---|---:|---:|---|
| Combination (code) | 50 | 53 | +3 briquette rows: coal -> coke_coal + COALCREOSOTE 150; lignite -> coke_lignite + COALCREOSOTE 100; wood -> charcoal + WOODOIL 500. |
| Press (code) | 36 | 40 | FLAT 7 -> 11: meteorite_sword_reforged -> hardened; coal/lignite dust tags -> briquettes; powder_sawdust -> briquette_wood. |
| Legacy blast furnace (code) | 10 | 13 | Activated cobalt tag + powder_meteorite -> ingot_meteorite; saturnite + ingot_meteorite -> ingot_starmetal x2; sword_hardened + cobalt tag -> sword_alloyed. |
| Breeder (code) | 30 | 31 | + meteorite_sword_etched -> meteorite_sword_bred, flux 1000. |
| Anvil smithing (code) | 18 | 21 | + 3 hot-smithing rows (tier 3): 2 ingot_meteorite -> forged; 2 forged -> blade; seared + forged -> reforged. New `AnvilSmithingHotRecipe`. |
| Anvil construction (code) | 158 | 161 | Appended: wings_limp (16 bone+4 leather+24 feather, t2), demon_core_open (1 man_core+4 beryllium ingots+1 screwdriver, t3), plate_armor_fau (4 ingot_meteorite_forged+1 desh ingot+1 billet_yharonite, t6). |
| Crystallizer (datapack) | 286 | 329 | +24 +18 +1. |
| Shredder (datapack) | 139 | 165 | +26. |
| Assembly (datapack) | 557 / 554 available | 558 / 555 available | +1; copper index stays 477. |
| Particle accelerator DEFAULTS | 8 rows | 9 rows | + particle_sparkticle + particle_higgs @ 70000 -> particle_digamma, null. |

### Machine / behaviour edits

- `AssemblyEntity`: while processing, battery slot `meteorite_sword_alloyed` -> `meteorite_sword_machined`.
- `ChemicalPlantEntity`: after a successful `didProcess`, battery slot `meteorite_sword_machined` -> `meteorite_sword_treated`.
- `ZirnoxEntity`: while on, any rod slot holding `meteorite_sword_bred` -> `meteorite_sword_irradiated`.
- `FusionBreederEntity`: `canProcessSolid` accepts `meteorite_sword_irradiated` with empty output; `processSolid` consumes one and writes `meteorite_sword_fused`.
- `TurretMaxwellEntity.scanUpgrades`: scans `upgrade_5g -> fiveG`, `upgrade_screm -> screm`. (Original 5G astolfization potion branch remains inert: potion unported.)
- `HazardRegistry`: `insert_polonium` 100F, `demon_core_open` 5F, `demon_core_closed` 100000F.
- `HazmatRegistration.getRadiationResistance(ItemStack)`: adds fitted cladding `RadCladdingItem.rad` from armor-mod NBT.
- `MaskRegistration.RAGS`: repair supplier now `rag` (lazy).
- `Digamma`: made public; added `applyData(entity, amount)` (creative and 200-tick join grace ignored, full digamma suit/stability checked, then increment).
- `ArmorModItem`: Properties constructor overload for durable inserts.
- `UniNodespace`: public `linkCount(PowerNet)` / `linkPositions(PowerNet)`.
- `DynamiteStickEntity`: persistent `fishing` flag; fishing explosion dispatch to `FishingDynamite`.
- `MiscItemsEvents` (FORGE): `ItemTossEvent` sets dropped armor invulnerable when obsidian cladding fitted.

## 3. Behaviour details and deviations

- **Briquettes**: burn values exact (2000/1600/400/1200); combination/smelting/press rows as above.
- **Rag**: water block/fluid check converts dropped stack to `rag_damp` preserving count; right-click spends 1 and adds `rag_piss`; tooltip `item.rag.desc` split on `$`; `MaskRegistration.RAGS` repair changed to `rag`.
- **Cigarette**: 30-tick bow use animation, stack 16; finish shrinks by 1 (also creative as original) and applies +100 RAD (contamination config permitting) and plays `player.cough` at 1/1; tooltip 4 exact red lines. Omitted: black lung/asbestos (`HbmLivingProps` unported), helmet `no9` achievement, smoke `AuxParticlePacketNT`.
- **Digamma particle**: container item `particle_empty`; inventory tick server player calls `Digamma.applyData(player, 1/60)`; dropped on ground removed (quasar entity unported); exact 6-line tooltip (`trait.hlParticle` with `1.67*10³⁴a`, `trait.hlPlayer` with `3.0s`, blank, `[trait.digamma]`, `333.3mDRX/s`, `[trait.drop]`).
- **Digamma diagnostic**: right-click plays `item.techBoop` and sends the four original diagnostic chat lines (`===== Ϝ DIGAMMA DIAGNOSTIC Ϝ =====`, exposure, influence/half-life, resistance N/A); digamma values use truncation `((int)(v*100))/100`.
- **MKU syringe**: `hurtEnemy` sets persistent `hfr_contagion = 216000` (3h), plays `item.syringe`, shrinks 1, returns false; red `?` tooltip; stack 64. MKU crafting handler/world loot book not ported.
- **Demon core open**: dropped on ground server replaces with `demon_core_closed` and spawns a `screwdriver` item at same position; tooltip `[trait.drop]` red.
- **Crystal xen**: stack 1; dropped on ground server runs ported `ExplosionChaos.floater` (radius 25 sphere, digitized `r2/2` check, lift blocks by 75) and `move` (radius 25, entities moved up 75 with original Dinnerbone/Grumm/jeb_ naming), then discards. `crystal_horn`/`charred` are lore items with `$` split desc.
- **Cladding**: exact yellow rad-resistance tooltip/desc; `cladding_obsidian` dark-purple tooltip and dropped-armor invulnerability via ItemTossEvent. `HazmatRegistration` adds cladding rad to resistance.
- **Inserts**: durability, stat tooltips (including original doxium `+400% damage` label and speed desc guarded by `explosionMod != 1F` quirk), HP line, `+100 RAD/s` for polonium; `modDamage` multiplies generic/projectile/explosion multipliers using `DamageTypeTags.IS_PROJECTILE/IS_EXPLOSION`, increments NBT insert damage, removes at max, era spawns 0.05 non-fire explosion; `modUpdate` polonium adds 100 RAD; `getModifiers` movement speed `(-1+speed) MULTIPLY_TOTAL` with armor-type UUID when speed != 1 and null otherwise.
- **Gas sensor**: extra-slot armor mod and inventory item; every 20 server ticks scans 7x3x7 (step 2) around eye; poison gas blocks play `item.techBoop` 2.0/1.5. Original `weapon.follyAquired` explosive warning is absent from the port `sounds.json` catalog and is omitted.
- **Upgrades**: all 7 use `MachineUpgradeItem(SPECIAL, 0)`, stack 1; existing mining-laser upgrade branches now reachable via `hasUpgrade` (nullifier/smelter/shredder/centrifuge/crystallizer/screm) and Maxwell 5G/screm flags. 5G astolfization potion branch omitted (potion unported).
- **Toolbox**: 24-slot `items` list NBT (`slot` byte + `ItemStack.save`); non-sneak `moveRows` rotates rows/hotbar, drops extra hotbar toolboxes with exact red messages, refuses toolboxes inside box (custom menu `Slot` enforces via `canPlaceItem`), 6000-byte gzip compressed overflow warning/eject/reset; sneak opens `ToolboxMenu` via `NetworkHooks.openScreen` with 60 slots at exact coordinates (17+18j, 49+18i / 8+18j, 129+18i / 8+18i, 187); `ToolboxScreen` uses copied `textures/gui/gui_toolbox.png` (176x211), title `container.toolBox` or custom name, close removes `isOpen` and sets `rand`. Deviations: original two-pass open/closed icon and crate open/close sounds not ported; menu slot click swap protection replicated (`ClickType.SWAP` selected and hotbar selected slot index 51+selected ignored).
- **Dead man's detonator**: sneak-use stores `x/y/z`, sends `Position set!` and plays `item.techBoop` 2/1; tooltip 4 lines; dropped item calls `BombBlock.explode` when tagged position is a bomb block, then radius-0 fire explosion (`ExplosionInteraction.TNT`) and discards. `detonator_de` skipped (item absent).
- **Oil detector**: exact server scan pattern and chat colors/messages (`item.oil_detector.bullseye/detected/noOil`), tooltip desc1/desc2, `item.techBleep`, swing.
- **Survey scanner**: exact 11x11 column scan step 2 and 5x5 bedrock-layer scan + resource name chat lines; swing. Deviations: marker `AuxParticlePacketNT` packets omitted; `block_beryllium` + `entanglement_kit` useOn travels to Nether via `ServerPlayer.teleportTo` with 1/8 coordinate scaling instead of portal placement.
- **Ore density scanner**: server every 5 ticks sends 6 type lines + tier/bore fluid line through `Player.displayClientMessage(line,false)` (original PlayerInformPacket replaced by chat); exact density truncation/colour thresholds and translation keys; all 7 keys added to lang fragments.
- **Analysis tool**: `Analyzable` interface added; useOn reads debug lines from block or block entity implementing it, yellow chat; no existing ported block implements it and dummyable core lookup is skipped. Returns PASS otherwise.
- **Power net tool**: 7 exact red tooltip lines (radius 20); on cable (`IEnergyConnector`) prints start/id, links count (`UniNodespace.linkCount`), providers, receivers, formatted `energyTracker HE/t`, end/id; invalid/no node prints `Error: No network found!`; debug particles over link positions omitted (positions exposed by `UniNodespace.linkPositions`).
- **Fishing dynamite**: stack 16, throw/fuse/bounce identical to stick dynamite; explosion radius 3 at y+0.25 non-destructive (no block damage), then 15 random attempts in 15-cube; water check (`FluidTags.WATER`), fishing loot via vanilla `gameplay/fishing/fish` sub-table with luck 0 as speed-100 stand-in (original `FishingHooks.getRandomFishable(rand,chance,0,100)`), spawned vanilla `ItemEntity` at block center with motionY=1 (original `EntityItemBuoyant` not ported). Dispenser behaviour not ported.
- **Wings limp**: plate-slot armor mod, applicable to chest, "Can be worn on its own!" tooltip, red desc, glide logic (ground check, fall distance reset, -0.4 fall clamp, sneak redirects -0.2*fall along look vector); worn model rendering omitted; `wings_murk` branch omitted.
- **Goggles / ash glasses**: iron helmet stats with LIGHT+SAND hazard ability, stack 1; goggles armor texture `hbm:textures/armor/goggles.png`, ashglasses vanilla iron layer. Custom armor models and blur overlays omitted.
- **Meteorite swords**: twelve named swords, `HbmSwordItem` modifier = total - 1, attack speed -2.4, tier uses 0 / speed 50 / enchant 200 / harvest 4 / repair `plate_paa` (resolved lazily), stack 1; italic `$`-split desc from `item.hbm.<id>.desc`.
- **Hot smithing**: `AnvilSmithingHotRecipe.doesStackMatch` requires >= 0.5 heat for hot inputs, ignores transient NBT heat for exact-item ingredients (like original ComparableStack), and averages input heat fractions on hot-to-hot output.
- **Lang fragments**: `merge/miscitems1/lang_<code>.json` for 10 locales (`de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`, `pt_br`, `ru_ru`, `uk_ua`, `zh_cn`), 174 keys each, all new item keys + tooltip/message/trait/digamma/bedrock type keys; missing translations fall back to en_US (notably fr_FR mostly English, and missing desc keys in de/it/ja/pl/etc.). Existing lang JSON files were not edited.

## 4. Tests and count updates

New `MiscItemsGameTests` (batch `miscitems1`, template `blast_layout`): 8 tests covering all 132 registrations/stack sizes, byte-identical textures, models, 10 lang fragments, recipe counts and representative recipes (combination/press/crystallizer/shredder/blast/assembly/breeder/crafting/smelting), hot smithing, Zirnox/Fusion/Turret/Assembly hooks, cladding/insert/hazard/event/sensor behaviours, rag/cigarette/digamma/MKU, crystal floater, deadman, tools/power net/fishing, and toolbox NBT/rotation/menu/overflow helper.

Existing tests updated for real count/absence changes (no assertions weakened):
- Press 36/7 -> 40/11: `PressStampGameTests`, `Loot2GameTests`, `RecipeUnblock1GameTests`.
- Anvil construction 158 -> 161: `AnvilRecipePortGameTests` (`TOTAL_CONSTRUCTION`), `OreProc2GameTests`, `PartsAutoGameTests`, `PipesGameTests`, `Recipes2bGameTests`, `RecipeUnblock1GameTests`.
- Anvil smithing 18 -> 21: `AnvilGameTests`.
- Assembly 557/554 -> 558/555 (copper index stays 477): `AssemblyDataGameTests`, `AssemblyFluidGameTests`, `AssemblyGameTests`, `ClientGui2GameTests`, `DetonGameTests`, `ExpGameTests`, `PartsAutoGameTests`, `PipesGameTests`, `Recipes2bGameTests`, `Turrets2GameTests`.
- Crystallizer 286 -> 329: `OreProcGameTests`, `OreProc2GameTests`, `Recipes2bGameTests`, `Bedrock1GameTests`, `OreWorldGameTests`; absent-family assertions in `OreProc2GameTests`/`OreWorldGameTests` now assert the new real recipe ids present.
- Shredder 139 -> 165: `Bedrock1GameTests`, `OreWorldGameTests`.
- Combination 50 -> 53: `Bedrock1GameTests`, `Recipes2bGameTests`, `UtilMachinesGameTests`, `RecipeUnblock1GameTests` (old unflattened `hbm:briquette` absence kept).
- Legacy blast 10 -> 13: `Legacy2GameTests`.
- Breeder 30 -> 31 and sword row now present: `BreedRodGameTests`, `ReactorLegacyGameTests`.
- Absence/blocked-list updates: `RecipeUnblock1GameTests` (press blocker `meteorite_sword_reforged` removed; anvil `demon_core_open`/`wings_limp`/`ingot_meteorite_forged` removed and `plate_armor_fau` recipe required), `PartsAutoGameTests` (removed `satellite_xenium_resonator` from blocked assembly list), `ArmorSetGameTests` (removed now-added bismuth/liquidator/robes recipes from skipped list), `UpgradeManagerGameTests` (`upgrade_smelter` now registered SPECIAL tier 0), `Audio1GameTests` (`upgrade_screm` also asserts registered), `MedGameTests` (`syringe_mkunicorn` now asserts registered), `MaskGameTests` (rags repair now asserts `rag`).

Final verification (after deleting `run/world`):
`.\gradlew.bat build runGameTestServer --console=plain`
Result: `========= 2611 GAME TESTS COMPLETE ======================` / `All 2611 required tests passed :)` / `BUILD SUCCESSFUL` (18m 49s). Tail saved in `merge/miscitems1/TEST_OUTPUT.txt`. Flaky default-batch interference from the new tests was avoided by registering them in their own `miscitems1` batch; this is not a weakening of any test.

## 5. New and modified files (line counts)

New Java (`src/main/java/com/hbm/port/item/miscitems`, 36 files; plus 1 anvil file): `AnalysisToolItem` 45, `Analyzable` 12, `BurnItem` 19, `ChemicalDyeType` 37, `CigaretteItem` 50, `CircuitComponentType` 18, `Contagion` 19, `CrystalXenItem` 89, `DeadmanDetonatorItem` 77, `DemonCoreItem` 35, `DigammaDiagnosticItem` 49, `DigammaParticleItem` 59, `FishingDynamite` 66, `FishingDynamiteItem` 29, `InsertItem` 131, `LoreItem` 22, `MeteoriteSwordItem` 60, `MiscItemsClientSetup` 27, `MiscItemsEvents` 26, `MiscItemsGameTests` 974, `MiscItemsRegistration` 177, `MkunicornItem` 32, `ObsidianCladdingItem` 27, `OilDetectorItem` 70, `OreDensityScannerItem` 81, `PlasticScrapType` 48, `PowerNetToolItem` 75, `RadCladdingItem` 29, `RagItem` 51, `SensorItem` 79, `SurveyScannerItem` 124, `ToolboxInventory` 93, `ToolboxItem` 226, `ToolboxMenu` 76, `ToolboxScreen` 28, `WingsLimpItem` 65; `machine/anvil/AnvilSmithingHotRecipe` 29.

New assets/data: 85 byte-identical texture copies (83 new files; `rune_isa.png` and `cigarette.png` already existed identically), 1 GUI texture, 1 armor texture, 132 item models, 141 recipe JSONs, 1 item tag, 10 lang fragments, `NOTES.md`, `TEST_OUTPUT.txt`.

Modified existing Java (46 files): `ArmorModItem`, `LegacyBlastRecipes`, `Legacy2GameTests`, `Particle`, `Digamma`, `Digamma`-related `HazardRegistry`, `UniNodespace`, `HazmatRegistration`, `MaskRegistration`, `MaskGameTests`, `ArmorSetGameTests`, `AnvilRecipes`, `AnvilGameTests`, `AnvilRecipePortGameTests`, `AnvilSmithingHotRecipe` (new), `AssemblyEntity`, `AssemblyDataGameTests`, `AssemblyFluidGameTests`, `AssemblyGameTests`, `ChemicalPlantEntity`, `ZirnoxEntity`, `FusionBreederEntity`, `BreederRecipes`, `BreederRecipes` tests (`BreedRodGameTests`, `ReactorLegacyGameTests`), `TurretMaxwellEntity`, `Turrets2GameTests`, `DynamiteStickEntity`, `CombinationRecipes`, `PressRecipes`, `PressStampGameTests`, `UtilMachinesGameTests`, `RecipeUnblock1GameTests`, `Bedrock1GameTests`, `OreProcGameTests`, `OreProc2GameTests`, `OreWorldGameTests`, `Recipes2bGameTests`, `ClientGui2GameTests`, `DetonGameTests`, `ExpGameTests`, `Loot2GameTests`, `PartsAutoGameTests`, `PipesGameTests`, `UpgradeManagerGameTests`, `Audio1GameTests`, `MedGameTests`.
