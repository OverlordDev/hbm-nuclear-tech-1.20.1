package com.hbm.port.material.tool.advanced;

import com.google.common.collect.Multimap;
import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.material.tool.HbmAxeItem;
import com.hbm.port.material.tool.HbmPickaxeItem;
import com.hbm.port.material.tool.HbmShovelItem;
import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.ability.AvailableAbilities;
import com.hbm.port.material.tool.ability.IAbilityTool;
import com.hbm.port.material.tool.ability.IBaseAbility;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import com.hbm.port.material.tool.ability.ToolAbilityConfiguration;
import com.hbm.port.material.tool.ability.ToolPreset;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the CMB and desh tool sets.
 *
 * <p>The values come from {@code ModItems.initializeItem2} (lines 3931-4007) and
 * {@code MainRegistry.tMatCMB}/{@code tMatDesh}: the original material stats, the exact attack
 * damage totals and desh movement modifier, the ability lists, the SMELTER and VAMPIRE behaviours,
 * the ten recipes and the resources.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AdvancedToolGameTests {
    private static final String[] SETS = { "cmb", "desh" };
    private static final String[] TOOLS = { "sword", "pickaxe", "axe", "shovel", "hoe" };
    /** MainRegistry:118/120: tMatCMB/tMatDesh. */
    private static final int[] USES = { 8500, 0 };
    private static final float[] SPEED = { 40.0F, 7.5F };
    private static final int[] ENCHANTMENT = { 100, 10 };
    private static final int[] HARVEST_LEVEL = { 3, 2 };
    /** Original ItemSwordAbility/ItemToolAbility totals; the hoes keep the vanilla total of 1. */
    private static final float[][] TOTAL_DAMAGE = {
            { 35.0F, 10.0F, 30.0F, 8.0F, 1.0F },
            { 12.5F, 5.0F, 7.5F, 4.0F, 1.0F } };
    /** Original movement modifier: -0.05 on the desh pickaxe, axe and shovel, 0 everywhere else. */
    private static final double[][] MOVEMENT = {
            { 0.0D, 0.0D, 0.0D, 0.0D, 0.0D },
            { 0.0D, -0.05D, -0.05D, -0.05D, 0.0D } };
    private static final float[] ATTACK_SPEED = {
            AdvancedToolRegistration.SWORD_SPEED, AdvancedToolRegistration.PICKAXE_SPEED,
            AdvancedToolRegistration.AXE_SPEED, AdvancedToolRegistration.SHOVEL_SPEED,
            AdvancedToolRegistration.HOE_SPEED };
    private static final String[][] PATTERNS = {
            { "X", "X", "#" },
            { "XXX", " # ", " # " },
            { "XX", "X#", " #" },
            { "X", "#", "#" },
            { "XX", " #", " #" } };
    private static final int[] INGOT_COUNT = { 2, 3, 3, 1, 2 };
    private static final int[] STICK_COUNT = { 1, 2, 2, 2, 2 };

    @GameTest(template = "empty")
    public static void advancedToolsRegistered(GameTestHelper helper) {
        for (int set = 0; set < SETS.length; set++) {
            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = SETS[set] + "_" + TOOLS[tool];
                Item item = AdvancedToolRegistration.item(name);
                if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name)) != item) {
                    helper.fail("Missing advanced tool item " + name);
                    return;
                }
                if (!expectedClass(tool).isInstance(item)) {
                    helper.fail(name + " is not a " + expectedClass(tool).getSimpleName());
                    return;
                }
                ItemStack stack = new ItemStack(item);
                if (stack.getMaxStackSize() != 1) {
                    helper.fail(name + " has stack size " + stack.getMaxStackSize());
                    return;
                }
                if (stack.isDamageableItem() != (USES[set] > 0)) {
                    helper.fail(name + " has the wrong damageable state");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancedMaterialStatsMatchOriginal(GameTestHelper helper) {
        AdvancedToolMaterial[] materials = { AdvancedToolRegistration.CMB, AdvancedToolRegistration.DESH };
        Item[] repairItems = { MissingItems2Registration.item("ingot_combine_steel"),
                MissingItems2Registration.item("ingot_desh") };

        for (int set = 0; set < SETS.length; set++) {
            AdvancedToolMaterial material = materials[set];
            if (material.getUses() != USES[set] || material.getSpeed() != SPEED[set]
                    || material.getAttackDamageBonus() != 0F || material.getLevel() != HARVEST_LEVEL[set]
                    || material.getEnchantmentValue() != ENCHANTMENT[set]) {
                helper.fail("Material stats changed for " + SETS[set]);
                return;
            }
            if (material.repairItem() != repairItems[set]) {
                helper.fail("Wrong repair item for " + SETS[set]);
                return;
            }
            Ingredient repair = material.getRepairIngredient();
            if (repair.isEmpty() || !repair.test(new ItemStack(repairItems[set]))
                    || repair.test(new ItemStack(repairItems[(set + 1) % 2]))
                    || repair.test(new ItemStack(Items.IRON_INGOT))) {
                helper.fail("Repair ingredient is wrong for " + SETS[set]);
                return;
            }

            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = SETS[set] + "_" + TOOLS[tool];
                Item item = AdvancedToolRegistration.item(name);
                if (item.getMaxDamage() != USES[set] || item.getEnchantmentValue() != ENCHANTMENT[set]) {
                    helper.fail("Durability or enchantability does not match the original for " + name);
                    return;
                }
                if (!(item instanceof TieredItem tiered) || tiered.getTier() != material
                        || tiered.getTier().getLevel() != HARVEST_LEVEL[set]) {
                    helper.fail("Wrong tier or harvest level for " + name);
                    return;
                }
                ItemStack stack = new ItemStack(item);
                if (!item.isValidRepairItem(stack, new ItemStack(repairItems[set]))
                        || item.isValidRepairItem(stack, new ItemStack(repairItems[(set + 1) % 2]))) {
                    helper.fail("Repair check is wrong for " + name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancedAttackStatsMatchOriginal(GameTestHelper helper) {
        for (int set = 0; set < SETS.length; set++) {
            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = SETS[set] + "_" + TOOLS[tool];
                Item item = AdvancedToolRegistration.item(name);
                Multimap<Attribute, AttributeModifier> modifiers =
                        item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND);
                double damage = addition(modifiers, Attributes.ATTACK_DAMAGE);
                double speed = addition(modifiers, Attributes.ATTACK_SPEED);
                if (Math.abs(damage + 1.0 - TOTAL_DAMAGE[set][tool]) > 1.0E-4) {
                    helper.fail("Attack damage for " + name + " is " + (damage + 1.0)
                            + ", expected " + TOTAL_DAMAGE[set][tool]);
                    return;
                }
                if (Math.abs(speed - ATTACK_SPEED[tool]) > 1.0E-4) {
                    helper.fail("Attack speed for " + name + " is " + speed + ", expected " + ATTACK_SPEED[tool]);
                    return;
                }
                double movement = multiplication(modifiers, Attributes.MOVEMENT_SPEED);
                if (Math.abs(movement - MOVEMENT[set][tool]) > 1.0E-4) {
                    helper.fail("Movement modifier for " + name + " is " + movement
                            + ", expected " + MOVEMENT[set][tool]);
                    return;
                }
                int expectedModifiers = MOVEMENT[set][tool] == 0.0D ? 2 : 3;
                if (modifiers.size() != expectedModifiers) {
                    helper.fail(name + " has " + modifiers.size() + " attribute modifiers, expected "
                            + expectedModifiers);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancedAbilityListsMatchOriginal(GameTestHelper helper) {
        expectAbilities(helper, "cmb_sword", IWeaponAbility.STUN, 0, IWeaponAbility.VAMPIRE, 0);
        expectAbilities(helper, "cmb_pickaxe", IToolAreaAbility.RECURSION, 2, IToolHarvestAbility.SMELTER, 0,
                IToolHarvestAbility.SILK, 0, IToolHarvestAbility.LUCK, 2);
        expectAbilities(helper, "cmb_axe", IToolAreaAbility.RECURSION, 2, IToolHarvestAbility.SMELTER, 0,
                IToolHarvestAbility.SILK, 0, IToolHarvestAbility.LUCK, 2, IWeaponAbility.BEHEADER, 0);
        expectAbilities(helper, "cmb_shovel", IToolAreaAbility.RECURSION, 2, IToolHarvestAbility.SMELTER, 0,
                IToolHarvestAbility.SILK, 0, IToolHarvestAbility.LUCK, 2);

        expectAbilities(helper, "desh_sword", IWeaponAbility.STUN, 0);
        expectAbilities(helper, "desh_pickaxe", IToolAreaAbility.HAMMER, 0, IToolAreaAbility.HAMMER_FLAT, 0,
                IToolAreaAbility.RECURSION, 0, IToolHarvestAbility.SILK, 0, IToolHarvestAbility.LUCK, 1);
        expectAbilities(helper, "desh_axe", IToolAreaAbility.HAMMER, 0, IToolAreaAbility.HAMMER_FLAT, 0,
                IToolAreaAbility.RECURSION, 0, IToolHarvestAbility.SILK, 0, IToolHarvestAbility.LUCK, 1,
                IWeaponAbility.BEHEADER, 0);
        expectAbilities(helper, "desh_shovel", IToolAreaAbility.HAMMER, 0, IToolAreaAbility.HAMMER_FLAT, 0,
                IToolAreaAbility.RECURSION, 0, IToolHarvestAbility.SILK, 0, IToolHarvestAbility.LUCK, 1);

        for (String set : SETS) {
            Item hoe = AdvancedToolRegistration.item(set + "_hoe");
            if (hoe instanceof IAbilityTool) {
                helper.fail(set + "_hoe must not carry abilities");
                return;
            }
        }

        if (presetCount(helper, "cmb_pickaxe") != 5 || presetCount(helper, "cmb_axe") != 5
                || presetCount(helper, "cmb_shovel") != 5 || presetCount(helper, "desh_pickaxe") != 6
                || presetCount(helper, "desh_axe") != 6 || presetCount(helper, "desh_shovel") != 6
                || presetCount(helper, "cmb_sword") != 1 || presetCount(helper, "desh_sword") != 1) {
            helper.fail("The number of ability presets does not match the original ability lists");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void abilityTablesSmelterAndVampireMatchOriginal(GameTestHelper helper) {
        if (IToolHarvestAbility.SMELTER.levels() != 1
                || !"tool.ability.smelter".equals(IToolHarvestAbility.SMELTER.getName())
                || IToolHarvestAbility.SMELTER.sortOrder() != 103
                || !IToolHarvestAbility.SMELTER.isAllowed()
                || IToolHarvestAbility.getByName("tool.ability.smelter") != IToolHarvestAbility.SMELTER) {
            helper.fail("SMELTER registration or sort order changed");
            return;
        }
        if (IWeaponAbility.VAMPIRE.levels() != 5
                || !"weapon.ability.vampire".equals(IWeaponAbility.VAMPIRE.getName())
                || !" (2.0)".equals(IWeaponAbility.VAMPIRE.getExtension(0))
                || !" (50.0)".equals(IWeaponAbility.VAMPIRE.getExtension(4))
                || IWeaponAbility.VAMPIRE.sortOrder() != 202
                || !IWeaponAbility.VAMPIRE.isAllowed()
                || IWeaponAbility.getByName("weapon.ability.vampire") != IWeaponAbility.VAMPIRE) {
            helper.fail("VAMPIRE registration, level table or sort order changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smelterHarvestsOriginalDrops(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "cmb_pickaxe");
        HbmPickaxeItem pickaxe = (HbmPickaxeItem) stack.getItem();
        if (!selectPreset(helper, stack, IToolAreaAbility.NONE, IToolHarvestAbility.SMELTER)) return;

        BlockPos stone = new BlockPos(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(stone), Blocks.STONE.defaultBlockState());
        if (!pickaxe.onBlockStartBreak(stack, helper.absolutePos(stone), player)
                || !helper.getLevel().getBlockState(helper.absolutePos(stone)).isAir()) {
            helper.fail("SMELTER did not break the stone");
            return;
        }
        helper.assertItemEntityPresent(Items.STONE, stone, 1.0);
        if (stack.getDamageValue() != 1) {
            helper.fail("SMELTER did not use exactly one durability");
            return;
        }
        if (!stack.getTag().contains(ToolAbilityConfiguration.TAG_ABILITY)
                || !stack.getTag().contains(ToolAbilityConfiguration.TAG_PRESETS)) {
            helper.fail("The SMELTER preset was not written to NBT");
            return;
        }
        if (tool(stack).getConfiguration(stack).getActivePreset().harvestAbility != IToolHarvestAbility.SMELTER) {
            helper.fail("The SMELTER preset did not round-trip through NBT");
            return;
        }

        BlockPos ore = new BlockPos(2, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(ore), Blocks.IRON_ORE.defaultBlockState());
        if (!pickaxe.onBlockStartBreak(stack, helper.absolutePos(ore), player)) {
            helper.fail("SMELTER did not break the iron ore");
            return;
        }
        helper.assertItemEntityPresent(Items.IRON_INGOT, ore, 1.0);

        ItemStack plain = hold(player, "cmb_pickaxe");
        BlockPos normal = new BlockPos(3, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(normal), Blocks.STONE.defaultBlockState());
        if (!((HbmPickaxeItem) plain.getItem()).onBlockStartBreak(plain, helper.absolutePos(normal), player)) {
            helper.fail("The pickaxe did not handle a plain break");
            return;
        }
        helper.assertItemEntityPresent(Items.COBBLESTONE, normal, 1.0);

        ItemStack shovel = hold(player, "cmb_shovel");
        if (!selectPreset(helper, shovel, IToolAreaAbility.NONE, IToolHarvestAbility.SMELTER)) return;
        BlockPos dirt = new BlockPos(4, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(dirt), Blocks.DIRT.defaultBlockState());
        if (!((HbmShovelItem) shovel.getItem()).onBlockStartBreak(shovel, helper.absolutePos(dirt), player)) {
            helper.fail("SMELTER did not handle a non-smeltable block");
            return;
        }
        helper.assertItemEntityPresent(Items.DIRT, dirt, 1.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vampireDrainsHealth(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setHealth(20.0F);
        Player player = helper.makeMockSurvivalPlayer();
        player.setHealth(10.0F);
        ItemStack stack = hold(player, "cmb_sword");
        HbmSwordItem sword = (HbmSwordItem) stack.getItem();

        sword.hurtEnemy(stack, zombie, player);
        if (Math.abs(zombie.getHealth() - 18.0F) > 1.0E-4 || Math.abs(player.getHealth() - 12.0F) > 1.0E-4) {
            helper.fail("VAMPIRE damage or healing changed: zombie " + zombie.getHealth()
                    + ", player " + player.getHealth());
            return;
        }
        if (zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN) == null) {
            helper.fail("The CMB sword lost its STUN ability");
            return;
        }
        if (stack.getDamageValue() != 1) {
            helper.fail("The CMB sword did not lose one durability");
            return;
        }

        zombie.setHealth(1.0F);
        player.setHealth(10.0F);
        sword.hurtEnemy(stack, zombie, player);
        if (zombie.isAlive()) {
            helper.fail("VAMPIRE did not kill a mob left at or below zero health");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deshToolsAreUnbreakable(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "desh_pickaxe");
        if (stack.getMaxDamage() != 0 || stack.isDamageableItem() || stack.getMaxStackSize() != 1
                || stack.hurt(1, helper.getLevel().random, null)) {
            helper.fail("A desh tool is not unbreakable");
            return;
        }
        BlockPos stone = new BlockPos(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(stone), Blocks.STONE.defaultBlockState());
        HbmPickaxeItem pickaxe = (HbmPickaxeItem) stack.getItem();
        if (!pickaxe.onBlockStartBreak(stack, helper.absolutePos(stone), player)) {
            helper.fail("The desh pickaxe did not break stone");
            return;
        }
        if (stack.getDamageValue() != 0 || stack.getCount() != 1) {
            helper.fail("Breaking a block consumed a desh tool");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancedToolRecipes(GameTestHelper helper) {
        Item[] ingots = { MissingItems2Registration.item("ingot_combine_steel"),
                MissingItems2Registration.item("ingot_desh") };
        for (int set = 0; set < SETS.length; set++) {
            for (int tool = 0; tool < TOOLS.length; tool++) {
                String name = SETS[set] + "_" + TOOLS[tool];
                if (!checkRecipe(helper, name, PATTERNS[tool], new ItemStack(ingots[set]),
                        new ItemStack(Items.STICK), new ItemStack(AdvancedToolRegistration.item(name)),
                        INGOT_COUNT[tool], STICK_COUNT[tool], new ItemStack(Items.COPPER_INGOT))) {
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancedToolResources(GameTestHelper helper) {
        for (String set : SETS) {
            for (String tool : TOOLS) {
                String name = set + "_" + tool;
                if (!hasResource("/assets/hbm/textures/item/" + name + ".png")) {
                    helper.fail("Missing item texture for " + name);
                    return;
                }
                String model = readResource("/assets/hbm/models/item/" + name + ".json");
                // clientitems1: transformer-mapped tools use builtin/entity models (BEWLR)
                // and keep the item texture as the particle texture.
                if (model == null || !(model.contains("\"layer0\": \"hbm:item/" + name + "\"")
                        || model.contains("\"particle\": \"hbm:item/" + name + "\""))) {
                    helper.fail("Missing or wrong item model for " + name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancedToolCreativeEntries(GameTestHelper helper) {
        List<Item> creative = AdvancedToolRegistration.creativeItems();
        // CMB and desh (10), the decorated cobalt, starmetal and schrabidium sets (15), the two miner pickaxes and the desh blades.
        if (creative.size() != 28 || new HashSet<>(creative).size() != 28) {
            helper.fail("Expected 28 unique advanced creative tool entries, got " + creative.size());
            return;
        }
        for (String set : SETS) {
            for (String tool : TOOLS) {
                if (!creative.contains(AdvancedToolRegistration.item(set + "_" + tool))) {
                    helper.fail("Missing creative entry for " + set + "_" + tool);
                    return;
                }
            }
        }
        helper.succeed();
    }

    // region helpers

    private static Class<?> expectedClass(int tool) {
        return switch (tool) {
            case 0 -> AdvancedSwordItem.class;
            case 1 -> AdvancedPickaxeItem.class;
            case 2 -> AdvancedAxeItem.class;
            case 3 -> AdvancedShovelItem.class;
            case 4 -> HoeItem.class;
            default -> throw new IllegalArgumentException("Unknown tool " + tool);
        };
    }

    private static void expectAbilities(GameTestHelper helper, String name, Object... abilityLevelPairs) {
        Item item = AdvancedToolRegistration.item(name);
        if (!(item instanceof IAbilityTool tool)) {
            helper.fail(name + " does not implement the ability item interface");
            return;
        }

        AvailableAbilities available = tool.abilities();
        int expectedSize = abilityLevelPairs.length / 2;
        boolean toolSlots = item instanceof HbmPickaxeItem || item instanceof HbmAxeItem || item instanceof HbmShovelItem;
        if (toolSlots) expectedSize += 2;

        if (available.size() != expectedSize) {
            helper.fail(name + " has " + available.size() + " abilities, expected " + expectedSize);
            return;
        }
        if (toolSlots && (!available.supportsAbility(IToolAreaAbility.NONE)
                || !available.supportsAbility(IToolHarvestAbility.NONE))) {
            helper.fail(name + " lost its NONE ability slots");
            return;
        }
        if (!toolSlots && (available.supportsAbility(IToolAreaAbility.NONE)
                || available.supportsAbility(IToolHarvestAbility.NONE))) {
            helper.fail(name + " must not have tool ability slots");
            return;
        }

        for (int i = 0; i < abilityLevelPairs.length; i += 2) {
            IBaseAbility ability = (IBaseAbility) abilityLevelPairs[i];
            int level = (Integer) abilityLevelPairs[i + 1];
            if (available.maxLevel(ability) != level) {
                helper.fail(name + " has " + ability.getName() + " at level " + available.maxLevel(ability)
                        + ", expected " + level);
                return;
            }
        }
    }

    private static int presetCount(GameTestHelper helper, String name) {
        ItemStack stack = new ItemStack(AdvancedToolRegistration.item(name));
        return ((IAbilityTool) stack.getItem()).getConfiguration(stack).presets.size();
    }

    private static IAbilityTool tool(ItemStack stack) {
        return (IAbilityTool) stack.getItem();
    }

    private static ItemStack hold(Player player, String name) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AdvancedToolRegistration.item(name)));
        return player.getMainHandItem();
    }

    private static boolean selectPreset(GameTestHelper helper, ItemStack stack, IToolAreaAbility area,
            IToolHarvestAbility harvest) {
        IAbilityTool tool = tool(stack);
        ToolAbilityConfiguration config = tool.getConfiguration(stack);
        for (int i = 0; i < config.presets.size(); i++) {
            ToolPreset preset = config.presets.get(i);
            if (preset.areaAbility == area && preset.harvestAbility == harvest) {
                config.currentPreset = i;
                tool.setConfiguration(stack, config);
                return true;
            }
        }
        helper.fail("No preset with " + area.getName() + " / " + harvest.getName());
        return false;
    }

    private static double addition(Multimap<Attribute, AttributeModifier> modifiers, Attribute attribute) {
        double total = 0;
        for (AttributeModifier modifier : modifiers.get(attribute)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) total += modifier.getAmount();
        }
        return total;
    }

    private static double multiplication(Multimap<Attribute, AttributeModifier> modifiers, Attribute attribute) {
        double total = 0;
        for (AttributeModifier modifier : modifiers.get(attribute)) {
            if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL) total += modifier.getAmount();
        }
        return total;
    }

    /** Checks pattern, ingredient counts, crafting result and rejection of a foreign ingot. */
    private static boolean checkRecipe(GameTestHelper helper, String name, String[] pattern, ItemStack ingot,
            ItemStack stick, ItemStack expected, int ingotCount, int stickCount, ItemStack wrongItem) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name))
                .orElse(null);
        if (!(recipe instanceof ShapedRecipe shaped)) {
            helper.fail("Missing shaped recipe " + name);
            return false;
        }
        if (shaped.getWidth() != pattern[0].length() || shaped.getHeight() != pattern.length) {
            helper.fail("Wrong pattern size for " + name);
            return false;
        }
        List<Ingredient> ingredients = shaped.getIngredients();
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length(); col++) {
                char key = pattern[row].charAt(col);
                Ingredient actual = ingredients.get(col + row * shaped.getWidth());
                if (key == ' ') {
                    if (!actual.isEmpty()) {
                        helper.fail("Recipe " + name + " is not empty at " + col + "," + row);
                        return false;
                    }
                } else if (!actual.test(key == 'X' ? ingot : stick)) {
                    helper.fail("Recipe " + name + " has the wrong ingredient at " + col + "," + row);
                    return false;
                }
            }
        }
        int foundIngots = 0;
        int foundSticks = 0;
        for (Ingredient ingredient : ingredients) {
            if (ingredient.test(ingot)) foundIngots++;
            if (ingredient.test(stick)) foundSticks++;
        }
        if (foundIngots != ingotCount || foundSticks != stickCount) {
            helper.fail("Recipe " + name + " uses " + foundIngots + " ingots and " + foundSticks + " sticks");
            return false;
        }
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length(); col++) {
                char key = pattern[row].charAt(col);
                if (key == ' ') continue;
                grid.setItem(col + row * 3, (key == 'X' ? ingot : stick).copy());
            }
        }
        if (!shaped.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + name + " does not match its own pattern");
            return false;
        }
        ItemStack result = shaped.assemble(grid, helper.getLevel().registryAccess());
        if (!ItemStack.isSameItem(result, expected) || result.getCount() != 1) {
            helper.fail("Wrong result for " + name);
            return false;
        }
        grid.setItem(0, wrongItem.copy());
        if (shaped.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + name + " accepted " + wrongItem.getItem());
            return false;
        }
        return true;
    }

    private static boolean hasResource(String path) {
        try (InputStream stream = AdvancedToolGameTests.class.getResourceAsStream(path)) {
            return stream != null;
        } catch (IOException exception) {
            return false;
        }
    }

    private static String readResource(String path) {
        try (InputStream stream = AdvancedToolGameTests.class.getResourceAsStream(path)) {
            if (stream == null) return null;
            StringBuilder builder = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) builder.append(line).append('\n');
            }
            return builder.toString();
        } catch (IOException exception) {
            return null;
        }
    }

    // endregion helpers
}
