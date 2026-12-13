# Advanced tool sets — CMB and desh swords, pickaxes, axes, shovels and hoes

Slice root: `com.hbm.port.material.tool.advanced` (port project `port-1.20.1`).
Original source of truth: `com.hbm.items.ModItems.initializeItem2` lines 3931-4007,
`com.hbm.main.MainRegistry` lines 118/120 (materials) and 313/315 (repair items),
`com.hbm.crafting.ToolRecipes` lines 50-59, `com.hbm.handler.ability.IToolHarvestAbility.SMELTER`,
`com.hbm.handler.ability.IWeaponAbility.VAMPIRE`, and the original `assets/hbm/lang/*.lang` and
`assets/hbm/textures/items/<name>.png` files.

## What is ported

Ten items, all with the original ids, textures, recipes, material values and ability lists:

| item | material | uses | efficiency | harvest | ench. | attack total | attack speed | movement | repair |
|---|---|---:|---:|---:|---:|---:|---:|---:|---|
| `cmb_sword` | tMatCMB | 8500 | 40.0 | 3 | 100 | 35.0 | -2.4 | 0 | `ingot_combine_steel` |
| `cmb_pickaxe` | tMatCMB | 8500 | 40.0 | 3 | 100 | 10.0 | -2.8 | 0 | `ingot_combine_steel` |
| `cmb_axe` | tMatCMB | 8500 | 40.0 | 3 | 100 | 30.0 | -3.0 | 0 | `ingot_combine_steel` |
| `cmb_shovel` | tMatCMB | 8500 | 40.0 | 3 | 100 | 8.0 | -3.0 | 0 | `ingot_combine_steel` |
| `cmb_hoe` | tMatCMB | 8500 | 40.0 | 3 | 100 | 1.0 (vanilla hoe) | 0.0 | 0 | `ingot_combine_steel` |
| `desh_sword` | tMatDesh | 0 | 7.5 | 2 | 10 | 12.5 | -2.4 | 0 | `ingot_desh` |
| `desh_pickaxe` | tMatDesh | 0 | 7.5 | 2 | 10 | 5.0 | -2.8 | -0.05 | `ingot_desh` |
| `desh_axe` | tMatDesh | 0 | 7.5 | 2 | 10 | 7.5 | -3.0 | -0.05 | `ingot_desh` |
| `desh_shovel` | tMatDesh | 0 | 7.5 | 2 | 10 | 4.0 | -3.0 | -0.05 | `ingot_desh` |
| `desh_hoe` | tMatDesh | 0 | 7.5 | 2 | 10 | 1.0 (vanilla hoe) | 0.0 | 0 | `ingot_desh` |

The attack totals are the original `ItemSwordAbility`/`ItemToolAbility` constructor values
(`35F`, `10F`, `30F`, `8F`, `12.5F`, `5F`, `7.5F`, `4F`). `ItemToolAbility#getItemAttributeModifiers`
overrode the material damage with that field, so the material's 55/2.0 damage bonus is not added a
second time. 1.20.1 adds the player's base 1, so the item modifier is the total minus one.

`tMatDesh` has `maxUses = 0`. In 1.7.10 that made the tool non-damageable and therefore unbreakable;
1.20.1 keeps the same `maxDamage == 0` meaning, but does not force the stack size to one. All ten
items are built with `Item.Properties().stacksTo(1)` (the original `ItemTool`/`ItemSword` constructor
always did `setMaxStackSize(1)`), so desh tools are unbreakable and still stack to one.

The desh pickaxe/axe/shovel keep the original `movement = -0.05` attribute modifier (operation 1,
multiply total). 1.7.10 allowed the attack and movement modifiers to share one UUID because they are
different attributes; 1.20.1 needs a stable separate UUID, so `AdvancedAttributes` uses
`c3a2d9e4-6b1f-4a8c-9d2e-5f7a1b3c4d6e` for movement.

Repair uses the exact item, not an item tag: the original called
`tMatCMB.setRepairItem(new ItemStack(ModItems.ingot_combine_steel))` and
`tMatDesh.setRepairItem(new ItemStack(ModItems.ingot_desh))`, and this port has no
`forge:ingots/cmb` or `forge:ingots/desh` data tag.

## Ability lists (exactly `ModItems`)

| item | abilities |
|---|---|
| `cmb_sword` | STUN 0, VAMPIRE 0 |
| `cmb_pickaxe` | RECURSION 2, SMELTER 0, SILK 0, LUCK 2 |
| `cmb_axe` | RECURSION 2, SMELTER 0, SILK 0, LUCK 2, BEHEADER 0 |
| `cmb_shovel` | RECURSION 2, SMELTER 0, SILK 0, LUCK 2 |
| `cmb_hoe` | none |
| `desh_sword` | STUN 0 |
| `desh_pickaxe` | HAMMER 0, HAMMER_FLAT 0, RECURSION 0, SILK 0, LUCK 1 |
| `desh_axe` | HAMMER 0, HAMMER_FLAT 0, RECURSION 0, SILK 0, LUCK 1, BEHEADER 0 |
| `desh_shovel` | HAMMER 0, HAMMER_FLAT 0, RECURSION 0, SILK 0, LUCK 1 |
| `desh_hoe` | none |

No ability levels were changed. CMB pickaxe/axe/shovel get five presets (none, RECURSION, SMELTER,
SILK, LUCK); desh pickaxe/axe/shovel get six (none, HAMMER, HAMMER_FLAT, RECURSION, SILK, LUCK);
the swords have only the none preset; the hoes are not `IAbilityTool`s.

## SMELTER

`SMELTER` was not in the port, so the original harvest ability was ported to
`IToolHarvestAbility.SMELTER` (`tool.ability.smelter`, sort order `103`, gated by the new
`ToolAbilityConfig.abilityFurnace` default `true`). It is also in `IToolHarvestAbility.ABILITIES`, so
`tool.ability.smelter` names in preset NBT resolve again.

Behaviour: collect `Block.getDrops(state, serverLevel, pos, blockEntity)` (i.e. with fortune 0 and no
tool, like the original `getDrops(..., 0)`), replace every drop that has a `RecipeType.SMELTING`
recipe with the recipe result multiplied by the drop count, then call
`ToolAbilityBreaker.harvestBlock(doesSmelt, ...)`. If at least one drop smelted, the block is removed
without default drops and the transformed list is spawned at the reference position; otherwise the
normal drop path runs. This is the original `harvestBlock(doesSmelt, ...)` control flow, including
the one-durability cost.

## VAMPIRE

`VAMPIRE` was not in the port either. `IWeaponAbility.VAMPIRE` (`weapon.ability.vampire`, sort order
`202`, level table `{2, 3, 5, 10, 50}`) is used at level 0 by `cmb_sword` and keeps the original
logic: skip targets already at or below zero health, subtract the amount from `LivingEntity` health,
call `LivingEntity.die(DamageSource.magic)` if that reaches zero, and heal the player by the same
amount. It is in `IWeaponAbility.ABILITIES` for NBT name resolution.

## Recipes

All ten recipes exist; every ingredient is present in the port (`ingot_combine_steel`, `ingot_desh`
from `MissingItems2Registration`, and `minecraft:stick`). They are the original `ToolRecipes`
patterns with the ingot as an exact item (no `forge:ingots/*` tag exists for these two metals):

| tool | pattern | ingots | sticks |
|---|---|---:|---:|
| sword | `X` / `X` / `#` | 2 | 1 |
| pickaxe | `XXX` / ` # ` / ` # ` | 3 | 2 |
| axe | `XX` / `X#` / ` #` | 3 | 2 |
| shovel | `X` / `#` / `#` | 1 | 2 |
| hoe | `XX` / ` #` / ` #` | 2 | 2 |

## Registration and resources

`AdvancedToolRegistration` registers the ten items during `RegisterEvent`; the item instances are
constructed inside the event because Forge 47.4.29's `Item` constructor creates an intrusive holder
and throws `Registry is already frozen` outside the registry event. The class is annotated
`@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = MOD)`, so the slice works without editing
`HbmPort`. `register(IEventBus)` is the explicit entry point requested by the merge contract; both
paths are guarded (`busRegistered`, `itemsRegistered`, per-tab flags), so adding the call to
`HbmPort` later cannot double-register or double-add creative entries.

Ten textures were copied from the original `assets/hbm/textures/items/<name>.png` to the 1.20.1
`assets/hbm/textures/item/<name>.png` path; ten `item/generated` models point at them. Ten language
fragments live in `merge/advtools/lang_<locale>.json` (all ten port locales) with the twelve new keys
`item.hbm.cmb_*`, `item.hbm.desh_*`, `tool.ability.smelter`, `weapon.ability.vampire`. Values are the
original `.lang` values; the two ability keys missing from `fr_FR.lang` fall back to the English text.
Existing language JSONs were not edited.

## Tests

`AdvancedToolGameTests` (11 tests, `@GameTestHolder(HbmPort.MOD_ID)`, `@PrefixGameTestTemplate(false)`,
template `empty`):

* `advancedToolsRegistered` — ids, classes, stack size one, damageable state.
* `advancedMaterialStatsMatchOriginal` — uses/efficiency/harvest/enchantability, tier identity,
  exact repair item and repair checks.
* `advancedAttackStatsMatchOriginal` — attack totals, attack speeds, desh movement `-0.05` and the
  exact modifier counts.
* `advancedAbilityListsMatchOriginal` — every ability and level, NONE slots, hoe absence, preset
  counts.
* `abilityTablesSmelterAndVampireMatchOriginal` — SMELTER/VAMPIRE names, level tables, sort orders
  and `getByName`.
* `smelterHarvestsOriginalDrops` — stone → stone, iron ore → iron ingot, one durability, preset NBT
  round-trip, normal cobblestone under the default preset, non-smeltable dirt drop.
* `vampireDrainsHealth` — 2 damage/2 heal at level 0, STUN still applied, lethal drain kills.
* `deshToolsAreUnbreakable` — `maxDamage == 0`, non-damageable, `hurt` refused, block break does not
  consume the stack.
* `advancedToolRecipes` — pattern, ingredient counts, assembled result, foreign-ingot rejection.
* `advancedToolResources` — ten textures and ten models.
* `advancedToolCreativeEntries` — ten unique entries.

Baseline before this slice: 1128 tests, all passing. Final run:
`All 1139 required tests passed :)`, `BUILD SUCCESSFUL in 7m 26s` (full tail in
`merge/advtools/TEST_OUTPUT.txt`).

## Deviations

1. **Attack speed.** 1.7.10 had no attack speed. The port uses the vanilla 1.20.1 diamond-class
   speed of each tool type (sword -2.4, pickaxe -2.8, axe -3.0, shovel -3.0, hoe 0.0), exactly like
   the existing steel/titanium/cobalt `ToolRegistration`. Damage, durability, speed, harvest level
   and enchantability are the originals.
2. **Movement UUID.** The original reused the item modifier UUID for the attack damage and movement
   modifiers (different attributes). 1.20.1 gets a dedicated movement UUID; the amount and operation
   are unchanged.
3. **SMELTER backend.** 1.20.1 has no `FurnaceRecipes` singleton; the recipe manager with
   `RecipeType.SMELTING` is used. It is the same recipe set (vanilla furnace recipes, including
   modded ones). Drops are collected with fortune 0 and no tool, matching the original `getDrops`
   call. Output counts are multiplied by the input drop count, as the original did after copying the
   recipe result. The no-default-drops branch is the existing `ToolAbilityBreaker.harvestBlock`,
   which also calls `Block.destroy` to clean up block entities; for container blocks that drops the
   contents where the original `setBlockToAir` left them unspawned.
4. **Desh stack size.** Desh keeps `maxDamage == 0` (unbreakable) but needs an explicit `stacksTo(1)`
   because 1.20.1 does not couple durability to stack size. This restores the original
   `ItemTool`/`ItemSword` behaviour rather than changing it.
5. **Creative tabs.** The 1.7.10 tool sets had no `setCreativeTab` call. The port adds the swords to
   `COMBAT` and the other tools to `TOOLS_AND_UTILITIES`, matching the existing
   steel/titanium/cobalt slice. This is the only player-visible addition beyond the original.
6. **Lang JSONs.** The ten language fragments are separate merge files and are not applied to the
   existing `assets/hbm/lang/*.json`; that is left to the merge step as required.
7. **Shared classes.** `HbmSwordItem`, `HbmPickaxeItem`, `HbmAxeItem` and `HbmShovelItem` received
   an additive `Item.Properties` constructor overload used only by the advanced items; their
   existing constructors delegate to it with `new Item.Properties()`, so the steel/titanium/cobalt
   slice is unchanged.
