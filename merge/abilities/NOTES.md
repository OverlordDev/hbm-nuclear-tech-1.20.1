# HBM tool-ability framework — 1.20.1 / Forge 47.4.29 port

Slice: the HBM ability framework plus the original ability lists on the already-ported
steel / titanium / cobalt tools (pickaxe, axe, shovel, sword; hoes stay vanilla).

Package: `com.hbm.port.material.tool.ability`.

## Files

| Original (1.7.10) | Port (1.20.1) |
| --- | --- |
| `com.hbm.handler.ability.IBaseAbility` | `ability/IBaseAbility.java` |
| `com.hbm.handler.ability.IToolAreaAbility` | `ability/IToolAreaAbility.java` |
| `com.hbm.handler.ability.IToolHarvestAbility` | `ability/IToolHarvestAbility.java` |
| `com.hbm.handler.ability.IWeaponAbility` | `ability/IWeaponAbility.java` |
| `com.hbm.handler.ability.AvailableAbilities` | `ability/AvailableAbilities.java` |
| `com.hbm.handler.ability.ToolPreset` | `ability/ToolPreset.java` |
| `ItemToolAbility.Configuration` | `ability/ToolAbilityConfiguration.java` |
| `ItemToolAbility#breakExtraBlock` / `#standardDigPost` / `IToolHarvestAbility#harvestBlock` | `ability/ToolAbilityBreaker.java` |
| `ItemToolAbility` ability hooks | `ability/AbilityItems.java` + `IAbilityTool.java` |
| `ItemToolAbility#handleKeybind` (`ABILITY_CYCLE`) | `ability/ToolAbilityActivation.java` + `ToolAbilityEvents.java` |
| `HbmKeybinds` registration | `ability/AbilityRegistration.java` (called from `ToolRegistration#register`) |
| `com.hbm.config.ToolConfig` fields | `ability/ToolAbilityConfig.java` |

Item classes:

* `HbmPickaxeItem` and `HbmSwordItem` keep their exact float attack-damage attributes and now
  implement `IAbilityTool`.
* `HbmAxeItem` and `HbmShovelItem` are new subclasses of the vanilla `AxeItem`/`ShovelItem` the
  port already used; constructor values and attributes are unchanged.
* `ToolRegistration` applies the original `.addAbility(...)` lists; hoes are untouched.

## Ability table (from `ModItems.initializeItem2`, transferred exactly)

| Tool | Abilities (level) |
| --- | --- |
| steel_sword | STUN 0 |
| steel_pickaxe | RECURSION 0 |
| steel_axe | RECURSION 0, BEHEADER 0 |
| steel_shovel | RECURSION 0 |
| steel_hoe | — |
| titanium_sword | — |
| titanium_pickaxe | — |
| titanium_axe | BEHEADER 0 |
| titanium_shovel | — |
| titanium_hoe | — |
| cobalt_sword | — |
| cobalt_pickaxe | RECURSION 1, SILK 0, LUCK 0 |
| cobalt_axe | RECURSION 1, SILK 0, LUCK 0, BEHEADER 0 |
| cobalt_shovel | RECURSION 1, SILK 0, LUCK 0 |
| cobalt_hoe | — |

Pickaxes/axes/shovels also get the original `addToolAbilities()` NONE area + NONE harvest slots;
swords do not, exactly as in the original.

Level tables (unchanged):

* RECURSION radius `{3, 4, 5, 6, 7, 9, 10}`
* HAMMER / HAMMER_FLAT range `{1, 2, 3, 4}`
* EXPLOSION strength `{2.5, 5, 10, 15}`, `allowsHarvest` false
* LUCK fortune `{1, 2, 3, 4, 5, 9}`
* STUN duration seconds `{2, 3, 5, 10, 15}` -> slow + weakness, amplifier 4 (duration * 20 ticks)
* SILK and BEHEADER have one level
* Sort orders 0/1/2/3/4, 100/101/102 and 200/203/208; translation keys `tool.ability.*` /
  `weapon.ability.*` unchanged.

## Behaviour

* `Item#onBlockStartBreak` (Forge 1.20.1 hook, server side, called by `ServerPlayerGameMode`)
  mirrors the original: when the held stack can harvest the block, the active preset's harvest
  pre-hook runs, the area ability digs, the reference block is broken by the same path, the harvest
  post-hook runs. Returning `true` suppresses the vanilla break, exactly like the original.
* Block breaking is manual: `Block.getDrops` is evaluated with the held stack (so silk/fortune
  apply), the block is removed, drops are spawned at the reference block, the tool loses one
  durability per block and the player gets the block-mined stat. Each extra block fires
  `ForgeHooks.onBlockBreakEvent` for protection plugins, like the original did.
* RECURSION is the original flood fill: 26 shuffled neighbours, depth counter limited by
  `ToolAbilityConfig.recursionDepth`, Euclidean radius from the reference block, same block and
  same block state (redstone ore lit/unlit chained in 1.7.10 and still do), stone/netherrack
  skipped when the config disables them.
* SILK/LUCK add the enchantment to the held stack before the harvest and remove it afterwards; the
  harness snapshots the `Enchantments` list first and restores it, so a pre-existing enchantment is
  never lost (a bug the original had).
* BEHEADER only fires on a dead victim and drops the 1.20.1 equivalents of the 1.7.10 skull
  metadata: skeleton skull, 1/20 wither skull else 3 coal, zombie head, creeper head, 3 magma cream,
  3 slime balls, player head (name in `SkullOwner`), else 3 rotten flesh + 2 bones.
* `isCorrectToolForDrops` returns true while SILK is the active harvest ability, matching the
  original `canHarvestBlock` override.
* `isFoil` reproduces the original `hasEffect` glint while a preset is active.

## Activation

The original `ABILITY_CYCLE` keybind defaulted to key code `-99`, which is the right mouse button
(mouse button `1 - 100`). That is why the tooltip says "Right click to cycle through presets!" and
"Sneak-click to go to first preset!".

The port therefore wires the same default directly to the right-click events, server side:

* `PlayerInteractEvent.RightClickItem` (air) and `PlayerInteractEvent.RightClickBlock` (block whose
  `Block#use` is not overridden, the same guard as the original `onBlockActivated` declaring-class
  check) call `ToolAbilityActivation.cycle`.
* Cycling writes the preset index into the item NBT, shows the original preset message on the
  action bar and plays `random.orb` (`EXPERIENCE_ORB_PICKUP`) at the original 0.75/1.25 pitch.
* Sneak + right click jumps back to preset 0, as the original did.

No client packet and no `KeyMapping` were added: the right-click already reaches the server
authoritatively, so the original default activation is complete without them. `AbilityRegistration`
only registers the listener class on `MinecraftForge.EVENT_BUS`, and `ToolRegistration#register`
calls it, so `HbmPort.java` is untouched.

NBT keys are the original ones: `ability` (int) and `abilityPresets` (list of compounds with
`area`, `areaLevel`, `harvest`, `harvestLevel`). `ToolPreset#restrictTo` still clamps a stored
preset to the abilities the tool supports.

## Deliberate omissions / deviations

1. **No ability GUI and no crosshair HUD icon.** `GUIScreenToolAbility`, the texture and the
   `RenderGameOverlayEvent` icon are not ported; the "Alt-click to open customization GUI!" tooltip
   line is omitted with them. Presets are still fully editable through `ToolAbilityConfiguration`
   (the original `NBTItemControlPacket` GUI path).
2. **No rebindable keybind / keybind packet.** The original default binding is the right mouse
   button, which is what is implemented; a client `KeyMapping` plus `SimpleChannel` message would
   have duplicated that same path.
3. **Harvest abilities:** only SILK and LUCK are ported. SMELTER, SHREDDER, CENTRIFUGE,
   CRYSTALLIZER and MERCURY need recipe backends (and, for mercury, the mercury ingot) outside this
   slice, and none of the fifteen tools lists them.
4. **Weapon abilities:** only BEHEADER and STUN are ported; RADIATION, VAMPIRE, PHOSPHORUS, FIRE,
   CHAINSAW and BOBBLE are not listed on these tools and are omitted.
5. **EXPLOSION** uses the vanilla `Level#explode` BLOCK interaction instead of `ExplosionNT` with
   `ALLDROP | NOHURT | NOPARTICLE`: 1.20.1 has no "drop blocks but never hurt entities" mode, so
   entities can be damaged and the particle/sound behaviour differs. No ported tool uses EXPLOSION;
   its level table is exact.
6. **Tool eligibility** for area/harvest work uses the 1.20.1 `isCorrectToolForDrops` rule instead
   of the 1.7.10 per-material/per-block matrix (`ItemToolAbility.EnumToolType`). Consequence: some
   odd 1.7.10 cases (e.g. a pickaxe vein-mining glass) no longer trigger.
7. **Drop position:** drops are spawned at the reference block, matching the original
   `dropX/dropY/dropZ` redirection. Experience is not dropped (the original had that code commented
   out).
8. **Pipe special case:** the original `TileEntityPipeBaseNT` fluid-type check in RECURSION is not
   ported; no ducts exist in this slice.
9. **Config:** there is no Forge config for this slice. `ToolAbilityConfig` uses the defaults the
   original config declared (`recursionDepth = 1000`, `recursiveStone = false`,
   `recursiveNetherrack = false`, all ability toggles true). The original class fields held
   placeholder values (500/true/true) that `ToolConfig.loadFromConfig` always overwrote at startup.
10. **Hoe items** remain plain `HoeItem`s (no abilities in the original) and are not `IAbilityTool`.
11. `AvailableAbilities` keeps insertion order with a `LinkedHashMap` (the original comment asked
    for insertion order but used a `HashMap`); preset sorting is the original comparator.
12. BEHEADER's player head stores the player name in `SkullOwner`; 1.20.1 resolves that to a
    profile instead of the 1.7.10 display-name string.
13. `ToolGameTests#toolAbilitiesOmitted` asserted that no ability layer exists on the tools. That
    assertion is now the opposite of the feature, so it was renamed to
    `toolClassesAndVanillaActions` and checks the new item classes plus the unchanged vanilla tool
    actions. No other existing test was changed.

## Tests

`AbilityGameTests` adds 12 game tests:

* `abilityTablesMatchOriginal` — exact ability map for all fifteen tools (and no abilities on hoes).
* `abilityLevelTablesMatchOriginal` — level tables, extensions, translation keys, sort orders.
* `recursionBreaksOriginalShape` — steel axe RECURSION 0 on a log vein: connected logs within
  radius 3 break, the log at distance 4 stays, a different block type stays, the diagonal branch
  breaks.
* `hammerBreaksOriginalCube` — HAMMER 0 produces the 3x3x3 cube and `breakExtraBlock` breaks the
  reference block.
* `silkTouchDropsTheBlockItself` — plain pickaxe drops cobblestone, SILK drops stone and the
  enchantment is removed afterwards.
* `luckAppliesOriginalFortune` — fortune 1 at level 0, fortune 9 at level 5, removal after harvest,
  and a fortune break on diamond ore drops a diamond.
* `beheaderDropsHeads` — a dead zombie drops a zombie head.
* `stunAppliesOriginalEffects` — slow + weakness amplifier 4, 40 ticks (2 s at level 0).
* `activationCyclesPresets` — preset order, NBT write, wrap-around, sneak-to-first, single-preset
  tools do not cycle.
* `activationRightClickEvent` — the real `RightClickItem` event cycles; `RightClickBlock` on a chest
  does not.
* `presetNbtRoundTrip` — original NBT keys and preset round-trip, `restrictTo` drops a foreign
  ability.
* `configurationDefaultsAndTooltip` — default preset lists and the tooltip block.

Command (from `port-1.20.1`, `run/world` deleted first):

```
.\gradlew.bat build runGameTestServer --console=plain
```

Result: `All 653 required tests passed :)` (641 existing + 12 new), `BUILD SUCCESSFUL`.
The tail is in `TEST_OUTPUT.txt`.

## Lang

`merge/abilities/lang_<code>.json` for `de_de`, `en_us`, `fr_fr`, `it_it`, `ja_jp`, `pl_pl`,
`pt_br`, `ru_ru`, `uk_ua`, `zh_cn` with the eight ability-name keys the framework can display.
Values are the original `<code>.lang` values; `en_US` is used only where a locale has no value.
Existing lang JSONs were not modified.
