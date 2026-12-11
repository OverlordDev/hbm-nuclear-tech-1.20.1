# Steel / Titanium / Cobalt tools port

Source: `src/main/java/com/hbm` (1.7.10) -> `port-1.20.1` (Forge 47.4.29, MC 1.20.1, Java 17).
All material values, damage values and recipe patterns below are copied from the original.

## Source references

- `MainRegistry:115-116,121` - `tMatSteel`, `tMatTitan`, `tMatCobalt`.
- `ModItems:3898-3914,4009-4023` - item registrations and constructor damage values.
- `items/tool/ItemToolAbility.java:122-135,158-170,223-252,267-274` - tool type sets,
  `hitEntity`, dig speed, harvest check and attribute modifiers.
- `items/tool/ItemSwordAbility.java:30-34,51-67,70-76` - sword attributes and `hitEntity`.
- `items/tool/ModHoe.java` - plain `ItemHoe` with the same `ToolMaterial`.
- `crafting/ToolRecipes.java:35-49,202-227` - tool recipe calls and patterns.
- `src/main/resources/assets/hbm/textures/items/<name>.png` - item sprites.
- `src/main/resources/assets/hbm/lang/<locale>.lang` - 15 display names per locale.

## Materials (`HbmToolMaterial`)

1.7.10 `ToolMaterial` stores harvest level, uses, efficiency, damage versus entities and
enchantability. `ItemToolAbility`/`ItemSwordAbility` overwrite the final attack damage with their
own constructor value, so the original material damage (2.0/2.5/2.5) is not reused as a 1.20.1 tier
bonus. `getAttackDamageBonus()` is therefore 0 and the exact totals live on the items.

| material | uses | speed | attack bonus | harvest level | enchantability | repair tag |
|---|---|---|---|---|---|---|
| steel (`HBM_STEEL`) | 750 | 8.0 | 0 | 3 | 10 | `forge:ingots/steel` |
| titanium (`HBM_TITANIUM`) | 1000 | 9.0 | 0 | 3 | 15 | `forge:ingots/titanium` |
| cobalt (`HBM_COBALT`) | 750 | 9.0 | 0 | 3 | 60 | `forge:ingots/cobalt` |

The repair tag is a port addition required by the task. The original custom materials were made
with `EnumHelper.addToolMaterial(...)` and had no repair stack configured.

The tiers are not registered with `TierSortingRegistry`. For an unsorted tier Forge falls back to
the vanilla harvest-level comparison (`level < 3` cannot harvest the diamond tag, and so on), which
is exactly the 1.7.10 `harvestLevel` rule.

## Items and attack stats

15 items, max stack 1, durability bar, no NBT state. 1.20.1 adds the player's base 1 to the item
attack damage modifier, so `modifier = original total - 1`.

| item | original total | 1.20.1 modifier | attack speed | item class |
|---|---|---|---|---|
| steel_sword | 6.0 | 5.0 | -2.4 | `HbmSwordItem` |
| steel_pickaxe | 4.0 | 3.0 | -2.8 | `HbmPickaxeItem` |
| steel_axe | 5.0 | 4.0 | -3.0 | `AxeItem` |
| steel_shovel | 3.0 | 2.0 | -3.0 | `ShovelItem` |
| steel_hoe | 1.0 (vanilla hoe) | 0.0 | 0.0 | `HoeItem` |
| titanium_sword | 6.5 | 5.5 | -2.4 | `HbmSwordItem` |
| titanium_pickaxe | 4.5 | 3.5 | -2.8 | `HbmPickaxeItem` |
| titanium_axe | 5.5 | 4.5 | -3.0 | `AxeItem` |
| titanium_shovel | 3.5 | 2.5 | -3.0 | `ShovelItem` |
| titanium_hoe | 1.0 (vanilla hoe) | 0.0 | 0.0 | `HoeItem` |
| cobalt_sword | 12.0 | 11.0 | -2.4 | `HbmSwordItem` |
| cobalt_pickaxe | 4.0 | 3.0 | -2.8 | `HbmPickaxeItem` |
| cobalt_axe | 6.0 | 5.0 | -3.0 | `AxeItem` |
| cobalt_shovel | 3.5 | 2.5 | -3.0 | `ShovelItem` |
| cobalt_hoe | 1.0 (vanilla hoe) | 0.0 | 0.0 | `HoeItem` |

`SwordItem` and `PickaxeItem` take the 1.20.1 damage as an `int`. Titanium needs the fractional
6.5/4.5 totals and steel/cobalt share the same classes, so `HbmSwordItem` and `HbmPickaxeItem`
extend the vanilla classes and rebuild the main-hand attack damage modifier from the exact float.
No other behavior is overridden.

Attack speed did not exist in 1.7.10. The port uses the vanilla diamond speed of each class
(sword -2.4, pickaxe -2.8, axe -3.0, shovel -3.0, hoe 0.0), matching the original harvest level 3.
Hoes keep the original `ModHoe` material and the vanilla hoe damage total of 1.

No movement speed attribute is emitted. The original `ItemToolAbility`/`ItemSwordAbility` used
`movement = 0` and a speed modifier of 0; on 1.20.1 the equivalent is simply no modifier.

## Recipes

Files `data/hbm/recipes/<item>.json`, result count 1, key `X` = `forge:ingots/<material>`,
key `#` = `minecraft:stick`. Patterns are exactly `ToolRecipes.patternSword` etc.

| tool | pattern | ingots | sticks |
|---|---|---|---|
| sword | `X` / `X` / `#` | 2 | 1 |
| pickaxe | `XXX` / ` # ` / ` # ` | 3 | 2 |
| axe | `XX` / `X#` / ` #` | 3 | 2 |
| shovel | `X` / `#` / `#` | 1 | 2 |
| hoe | `XX` / ` #` / ` #` | 2 | 2 |

## Resources and lang

Textures are copied byte-for-byte from `textures/items/<name>.png` to
`assets/hbm/textures/item/<name>.png`. Models are `minecraft:item/generated` with
`hbm:item/<name>`.

Lang fragments are in `merge/tools/lang_<code>.json` with 1.20.1 keys (`item.hbm.<name>`), values
taken from the matching original `.lang`. All ten locales have all 15 names except `fr_fr`, which
has no cobalt tool lines in the original; those five values fall back to `en_US`:

- `item.hbm.cobalt_sword`, `item.hbm.cobalt_pickaxe`, `item.hbm.cobalt_axe`,
  `item.hbm.cobalt_shovel`, `item.hbm.cobalt_hoe`.

The existing lang JSON files were not edited.

## Registration

`ToolRegistration.register(IEventBus)` is idempotent. Because the task forbids editing
`HbmPort.java`, the class is also a `@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = MOD)`
that calls `register(...)` from `FMLConstructModEvent`. This is the same temporary pattern the
armor slice used. During integration, add `ToolRegistration.register(modBus)` to `HbmPort` and
remove the annotation/construct listener; the guard prevents double registration.

Creative placement is a port decision (1.7.10 had a single mod tab): the three swords go to
`COMBAT`, the other twelve tools to `TOOLS_AND_UTILITIES`, mirroring vanilla.

## Omitted HBM abilities

The whole HBM ability system is out of scope. For these items the original registered:

| item | original abilities |
|---|---|
| steel_sword | STUN |
| steel_pickaxe | RECURSION |
| steel_axe | RECURSION, BEHEADER |
| steel_shovel | RECURSION |
| titanium_axe | BEHEADER |
| cobalt_pickaxe | RECURSION 1, SILK, LUCK 0 |
| cobalt_axe | RECURSION 1, SILK, LUCK 0, BEHEADER |
| cobalt_shovel | RECURSION 1, SILK, LUCK 0 |
| all other seven items | none |

Consequences, all intentional: no area/vein mining, no beheading, no stun, no built-in silk touch
or luck, no ability GUI/HUD/keybind/NBT presets, no ability packet and no depth-rock breaker
(`isShears` and `rockBreaker` were false on these items in the original too). Vanilla enchantments
still work, including Silk Touch and Fortune.

## Mining behavior differences

- 1.7.10 `getDigSpeed` boosted the tool for its `EnumToolType` material/block sets
  (pickaxe: `iron`, `anvil`, `rock`, `glass` plus a block list; axe: wood/plants/vine and a block
  list; shovel: clay/sand/ground/snow/craftedSnow and a block list). 1.20.1 uses the
  `mineable/pickaxe`, `mineable/axe` and `mineable/shovel` block tags. Blocks outside those tags
  (for example glass and ice for the pickaxe) lose the original speed boost, and material-based
  boosts for untagged blocks are gone.
- 1.7.10 `canHarvestBlock` returned true when `getDigSpeed(...) > 1` (or the SILK preset was
  active). 1.20.1 requires the block to be in the tool's tag and the tier to be high enough. With
  harvest level 3 every vanilla tier requirement is satisfied; the difference is the tag check.
- Per-hit durability: the original `ItemToolAbility.hitEntity` damaged pickaxes, axes and shovels
  by 1. 1.20.1 `DiggerItem` damages them by 2. Swords damage 1 in both. The original `ItemHoe`
  (and therefore `ModHoe`) did not override `hitEntity`, so an entity hit cost 0 durability; the
  1.20.1 `HoeItem` costs 2.
- Block-breaking durability is 1 for both the original and the 1.20.1 digger/sword classes.

## Verification

`gradlew.bat build runGameTestServer --console=plain` from `port-1.20.1`, with `run/world`
deleted first. 281 pre-existing tests plus 8 new `ToolGameTests` = 289. The tail is in
`merge/tools/TEST_OUTPUT.txt`.

New tests:

1. `toolItemsRegistered` - all 15 items in the registry, expected class, stack 1, damageable.
2. `toolTiersMatchOriginal` - uses, speed, attack bonus 0, harvest level 3, enchantability,
   repair tag, item max damage and tier identity.
3. `toolAttackStatsMatchOriginal` - total attack damage, attack speed, no movement modifier and
   no extra attributes.
4. `toolRepairIngredients` - correct ingot tag accepted, other ingots rejected,
   `isValidRepairItem` agrees.
5. `toolRecipes` - exact shape, empty slots, exact ingot/stick counts, result and foreign-ingot
   rejection for all 15 recipes.
6. `toolCreativeEntries` - 15 unique creative entries.
7. `toolResources` - 15 textures and 15 models exist and the model layer points at the item.
8. `toolAbilitiesOmitted` - exact vanilla class identity (no ability subclass) and only the
   vanilla tool action of the class, no foreign actions. Area mining, beheading, stun and built-in
   silk/luck have no 1.20.1 API object to assert against, so their absence is documented above.
