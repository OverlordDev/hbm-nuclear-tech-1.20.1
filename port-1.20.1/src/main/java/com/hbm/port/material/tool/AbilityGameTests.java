package com.hbm.port.material.tool;

import com.hbm.port.HbmPort;
import com.hbm.port.material.tool.ability.AvailableAbilities;
import com.hbm.port.material.tool.ability.IAbilityTool;
import com.hbm.port.material.tool.ability.IBaseAbility;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import com.hbm.port.material.tool.ability.ToolAbilityActivation;
import com.hbm.port.material.tool.ability.ToolAbilityBreaker;
import com.hbm.port.material.tool.ability.ToolAbilityConfiguration;
import com.hbm.port.material.tool.ability.ToolPreset;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Game tests for the ported HBM tool-ability framework.
 *
 * <p>Everything here is checked against the original 1.7.10 sources: the ability lists of
 * {@code ModItems.initializeItem2}, the level tables in {@code IToolAreaAbility}/
 * {@code IToolHarvestAbility}/{@code IWeaponAbility}, the RECURSION flood fill and HAMMER cube,
 * SILK/LUCK enchantment handling, BEHEADER/STUN effects and the preset NBT/activation path.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AbilityGameTests {
    @GameTest(template = "empty")
    public static void abilityTablesMatchOriginal(GameTestHelper helper) {
        expectAbilities(helper, "steel_sword", IWeaponAbility.STUN, 0);
        expectAbilities(helper, "steel_pickaxe", IToolAreaAbility.RECURSION, 0);
        expectAbilities(helper, "steel_axe", IToolAreaAbility.RECURSION, 0, IWeaponAbility.BEHEADER, 0);
        expectAbilities(helper, "steel_shovel", IToolAreaAbility.RECURSION, 0);

        expectAbilities(helper, "titanium_sword");
        expectAbilities(helper, "titanium_pickaxe");
        expectAbilities(helper, "titanium_axe", IWeaponAbility.BEHEADER, 0);
        expectAbilities(helper, "titanium_shovel");

        expectAbilities(helper, "cobalt_sword");
        expectAbilities(helper, "cobalt_pickaxe", IToolAreaAbility.RECURSION, 1, IToolHarvestAbility.SILK, 0,
                IToolHarvestAbility.LUCK, 0);
        expectAbilities(helper, "cobalt_axe", IToolAreaAbility.RECURSION, 1, IToolHarvestAbility.SILK, 0,
                IToolHarvestAbility.LUCK, 0, IWeaponAbility.BEHEADER, 0);
        expectAbilities(helper, "cobalt_shovel", IToolAreaAbility.RECURSION, 1, IToolHarvestAbility.SILK, 0,
                IToolHarvestAbility.LUCK, 0);

        for (String metal : new String[] {"steel", "titanium", "cobalt"}) {
            Item hoe = ToolRegistration.item(metal + "_hoe");
            if (hoe instanceof IAbilityTool) {
                helper.fail(metal + "_hoe must not carry abilities");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void abilityLevelTablesMatchOriginal(GameTestHelper helper) {
        if (IToolAreaAbility.RECURSION.levels() != 7 || !" (3)".equals(IToolAreaAbility.RECURSION.getExtension(0))
                || !" (10)".equals(IToolAreaAbility.RECURSION.getExtension(6))) {
            helper.fail("RECURSION radius table changed");
            return;
        }
        if (IToolAreaAbility.HAMMER.levels() != 4 || !" (1)".equals(IToolAreaAbility.HAMMER.getExtension(0))
                || !" (4)".equals(IToolAreaAbility.HAMMER.getExtension(3))) {
            helper.fail("HAMMER range table changed");
            return;
        }
        if (IToolAreaAbility.HAMMER_FLAT.levels() != 4 || !" (4)".equals(IToolAreaAbility.HAMMER_FLAT.getExtension(3))) {
            helper.fail("HAMMER_FLAT range table changed");
            return;
        }
        if (IToolAreaAbility.EXPLOSION.levels() != 4 || !" (2.5)".equals(IToolAreaAbility.EXPLOSION.getExtension(0))
                || !" (15.0)".equals(IToolAreaAbility.EXPLOSION.getExtension(3))) {
            helper.fail("EXPLOSION strength table changed");
            return;
        }
        if (IToolHarvestAbility.LUCK.levels() != 6 || !" (1)".equals(IToolHarvestAbility.LUCK.getExtension(0))
                || !" (9)".equals(IToolHarvestAbility.LUCK.getExtension(5))) {
            helper.fail("LUCK power table changed");
            return;
        }
        if (IWeaponAbility.STUN.levels() != 5 || !" (2)".equals(IWeaponAbility.STUN.getExtension(0))
                || !" (15)".equals(IWeaponAbility.STUN.getExtension(4))) {
            helper.fail("STUN duration table changed");
            return;
        }
        if (IToolHarvestAbility.SILK.levels() != 1 || IWeaponAbility.BEHEADER.levels() != 1) {
            helper.fail("SILK/BEHEADER should have a single level");
            return;
        }
        if (!"tool.ability.recursion".equals(IToolAreaAbility.RECURSION.getName())
                || !"tool.ability.hammer".equals(IToolAreaAbility.HAMMER.getName())
                || !"tool.ability.hammer_flat".equals(IToolAreaAbility.HAMMER_FLAT.getName())
                || !"tool.ability.explosion".equals(IToolAreaAbility.EXPLOSION.getName())
                || !"tool.ability.silktouch".equals(IToolHarvestAbility.SILK.getName())
                || !"tool.ability.luck".equals(IToolHarvestAbility.LUCK.getName())
                || !"weapon.ability.beheader".equals(IWeaponAbility.BEHEADER.getName())
                || !"weapon.ability.stun".equals(IWeaponAbility.STUN.getName())) {
            helper.fail("Ability translation keys changed");
            return;
        }
        if (IToolAreaAbility.RECURSION.sortOrder() != 1 || IToolAreaAbility.HAMMER.sortOrder() != 2
                || IToolAreaAbility.HAMMER_FLAT.sortOrder() != 3 || IToolAreaAbility.EXPLOSION.sortOrder() != 4
                || IToolHarvestAbility.SILK.sortOrder() != 101 || IToolHarvestAbility.LUCK.sortOrder() != 102
                || IWeaponAbility.STUN.sortOrder() != 203 || IWeaponAbility.BEHEADER.sortOrder() != 208) {
            helper.fail("Ability sort order changed");
            return;
        }
        if (IToolAreaAbility.EXPLOSION.allowsHarvest(0) || !IToolAreaAbility.RECURSION.allowsHarvest(0)) {
            helper.fail("allowsHarvest does not match the original");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recursionBreaksOriginalShape(GameTestHelper helper) {
        BlockPos ref = new BlockPos(1, 2, 2);
        for (int x = 1; x <= 5; x++) helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(x, 2, 2)),
                Blocks.OAK_LOG.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(1, 2, 3)), Blocks.OAK_LOG.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(1, 2, 4)), Blocks.OAK_LOG.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(3, 3, 2)), Blocks.STONE.defaultBlockState());

        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "steel_axe");
        if (!selectPreset(helper, stack, IToolAreaAbility.RECURSION, IToolHarvestAbility.NONE)) return;

        HbmAxeItem axe = (HbmAxeItem) stack.getItem();
        if (!axe.onBlockStartBreak(stack, helper.absolutePos(ref), player)) {
            helper.fail("onBlockStartBreak did not handle the vein miner");
            return;
        }

        for (int x = 1; x <= 4; x++) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(x, 2, 2))).isAir()) {
                helper.fail("RECURSION (3) did not break the connected log at x=" + x);
                return;
            }
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(5, 2, 2))).is(Blocks.OAK_LOG)) {
            helper.fail("RECURSION broke a log outside its radius");
            return;
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(1, 2, 3))).isAir()
                || !helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(1, 2, 4))).isAir()) {
            helper.fail("RECURSION did not follow the diagonal branch");
            return;
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(3, 3, 2))).is(Blocks.STONE)) {
            helper.fail("RECURSION broke a different block type");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hammerBreaksOriginalCube(GameTestHelper helper) {
        BlockPos ref = new BlockPos(1, 1, 1);
        for (int x = 0; x <= 2; x++) {
            for (int y = 0; y <= 2; y++) {
                for (int z = 0; z <= 2; z++) {
                    helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(x, y, z)),
                            Blocks.STONE.defaultBlockState());
                }
            }
        }

        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "steel_pickaxe");
        HbmPickaxeItem pickaxe = (HbmPickaxeItem) stack.getItem();

        // HAMMER is not on these tools, but the framework keeps it; drive it directly.
        IToolAreaAbility.HAMMER.onDig(0, helper.getLevel(), helper.absolutePos(ref), player, pickaxe);
        for (int x = 0; x <= 2; x++) {
            for (int y = 0; y <= 2; y++) {
                for (int z = 0; z <= 2; z++) {
                    boolean isRef = x == 1 && y == 1 && z == 1;
                    boolean air = helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(x, y, z))).isAir();
                    if (isRef ? air : !air) {
                        helper.fail("HAMMER (1) did not produce a 3x3x3 cube at " + x + "," + y + "," + z);
                        return;
                    }
                }
            }
        }
        pickaxe.breakExtraBlock(helper.getLevel(), helper.absolutePos(ref), player, helper.absolutePos(ref));
        if (!helper.getLevel().getBlockState(helper.absolutePos(ref)).isAir()) {
            helper.fail("The reference block was not broken by breakExtraBlock");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void silkTouchDropsTheBlockItself(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "cobalt_pickaxe");
        HbmPickaxeItem pickaxe = (HbmPickaxeItem) stack.getItem();

        BlockPos plain = new BlockPos(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(plain), Blocks.STONE.defaultBlockState());
        if (!pickaxe.onBlockStartBreak(stack, helper.absolutePos(plain), player)) {
            helper.fail("The pickaxe did not handle a plain break");
            return;
        }
        helper.assertItemEntityPresent(Items.COBBLESTONE, plain, 1.0);

        BlockPos silk = new BlockPos(2, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(silk), Blocks.STONE.defaultBlockState());
        if (!selectPreset(helper, stack, IToolAreaAbility.NONE, IToolHarvestAbility.SILK)) return;
        if (!pickaxe.onBlockStartBreak(stack, helper.absolutePos(silk), player)) {
            helper.fail("The pickaxe did not handle a silk touch break");
            return;
        }
        helper.assertItemEntityPresent(Items.STONE, silk, 1.0);
        if (stack.isEnchanted() || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, stack) != 0) {
            helper.fail("Silk touch was left on the tool after the harvest");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void luckAppliesOriginalFortune(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "cobalt_pickaxe");

        IToolHarvestAbility.LUCK.preHarvestAll(0, helper.getLevel(), player);
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack) != 1) {
            helper.fail("Fortune 1 was not applied at LUCK level 0");
            return;
        }
        IToolHarvestAbility.LUCK.postHarvestAll(0, helper.getLevel(), player);
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack) != 0) {
            helper.fail("Fortune was not removed after the harvest");
            return;
        }

        IToolHarvestAbility.LUCK.preHarvestAll(5, helper.getLevel(), player);
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack) != 9) {
            helper.fail("Fortune 9 was not applied at LUCK level 5");
            return;
        }
        ToolAbilityBreaker.restoreEnchantments(stack, null);

        BlockPos ore = new BlockPos(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(ore), Blocks.DIAMOND_ORE.defaultBlockState());
        if (!selectPreset(helper, stack, IToolAreaAbility.NONE, IToolHarvestAbility.LUCK)) return;
        HbmPickaxeItem pickaxe = (HbmPickaxeItem) stack.getItem();
        if (!pickaxe.onBlockStartBreak(stack, helper.absolutePos(ore), player)) {
            helper.fail("The pickaxe did not handle a fortune break");
            return;
        }
        helper.assertItemEntityPresent(Items.DIAMOND, ore, 1.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beheaderDropsHeads(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, pos);
        zombie.setHealth(0.0F);

        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "steel_axe");
        HbmAxeItem axe = (HbmAxeItem) stack.getItem();
        axe.hurtEnemy(stack, zombie, player);

        helper.assertItemEntityPresent(Items.ZOMBIE_HEAD, pos, 1.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stunAppliesOriginalEffects(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));

        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "steel_sword");
        HbmSwordItem sword = (HbmSwordItem) stack.getItem();
        sword.hurtEnemy(stack, zombie, player);

        MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        MobEffectInstance weakness = zombie.getEffect(MobEffects.WEAKNESS);
        if (slow == null || weakness == null) {
            helper.fail("STUN did not apply its effects");
            return;
        }
        if (slow.getAmplifier() != 4 || weakness.getAmplifier() != 4 || slow.getDuration() < 39
                || slow.getDuration() > 40 || weakness.getDuration() > 40) {
            helper.fail("STUN effect strength or duration changed: " + slow.getAmplifier() + "/"
                    + slow.getDuration());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void activationCyclesPresets(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "cobalt_pickaxe");
        IAbilityTool tool = (IAbilityTool) stack.getItem();

        ToolAbilityConfiguration config = tool.getConfiguration(stack);
        if (config.presets.size() != 4 || !config.getActivePreset().isNone()) {
            helper.fail("Unexpected default presets: " + config.presets.size());
            return;
        }

        IToolAreaAbility[] expectedArea = {IToolAreaAbility.RECURSION, IToolAreaAbility.NONE, IToolAreaAbility.NONE};
        IToolHarvestAbility[] expectedHarvest = {IToolHarvestAbility.NONE, IToolHarvestAbility.SILK, IToolHarvestAbility.LUCK};
        for (int step = 0; step < 3; step++) {
            if (!ToolAbilityActivation.cycle(player, stack, false)) {
                helper.fail("Cycle failed at step " + step);
                return;
            }
            config = tool.getConfiguration(stack);
            if (config.currentPreset != step + 1
                    || config.getActivePreset().areaAbility != expectedArea[step]
                    || config.getActivePreset().harvestAbility != expectedHarvest[step]) {
                helper.fail("Cycle produced the wrong preset at step " + step);
                return;
            }
        }
        if (!stack.getTag().contains("ability") || !stack.getTag().contains("abilityPresets")) {
            helper.fail("The preset was not written to the item NBT");
            return;
        }
        ToolAbilityActivation.cycle(player, stack, false);
        if (tool.getConfiguration(stack).currentPreset != 0) {
            helper.fail("Cycling did not wrap back to the first preset");
            return;
        }
        ToolAbilityActivation.cycle(player, stack, false);
        ToolAbilityActivation.cycle(player, stack, true);
        if (tool.getConfiguration(stack).currentPreset != 0) {
            helper.fail("Sneak-click did not go back to the first preset");
            return;
        }

        ItemStack sword = hold(player, "steel_sword");
        if (ToolAbilityActivation.cycle(player, sword, false)) {
            helper.fail("A tool with a single preset must not cycle");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void activationRightClickEvent(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = hold(player, "cobalt_axe");
        IAbilityTool tool = (IAbilityTool) stack.getItem();

        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
        if (tool.getConfiguration(stack).currentPreset != 1) {
            helper.fail("Right click did not cycle the tool ability");
            return;
        }

        BlockPos chest = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        int before = tool.getConfiguration(stack).currentPreset;
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(chest), Direction.UP, chest, false);
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND,
                chest, hit));
        if (tool.getConfiguration(stack).currentPreset != before) {
            helper.fail("Right clicking an interactive block must not cycle the ability");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void presetNbtRoundTrip(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ToolRegistration.item("cobalt_axe"));
        IAbilityTool tool = (IAbilityTool) stack.getItem();

        ToolAbilityConfiguration config = new ToolAbilityConfiguration();
        config.presets = new ArrayList<>();
        config.presets.add(new ToolPreset(IToolAreaAbility.RECURSION, 1, IToolHarvestAbility.LUCK, 0));
        config.presets.add(new ToolPreset(IToolAreaAbility.NONE, 0, IToolHarvestAbility.SILK, 0));
        config.currentPreset = 1;
        ToolAbilityConfiguration.set(stack, config);

        if (!stack.getTag().contains("ability") || !stack.getTag().contains("abilityPresets")) {
            helper.fail("The preset NBT keys changed");
            return;
        }

        ToolAbilityConfiguration read = ToolAbilityConfiguration.get(tool, stack);
        if (read.currentPreset != 1 || read.presets.size() != 2) {
            helper.fail("The preset NBT did not round-trip");
            return;
        }
        ToolPreset first = read.presets.get(0);
        ToolPreset second = read.presets.get(1);
        if (first.areaAbility != IToolAreaAbility.RECURSION || first.areaAbilityLevel != 1
                || first.harvestAbility != IToolHarvestAbility.LUCK || first.harvestAbilityLevel != 0
                || second.harvestAbility != IToolHarvestAbility.SILK) {
            helper.fail("Preset contents changed during the NBT round-trip: " + first.areaAbility.getName()
                    + "/" + first.areaAbilityLevel + " + " + first.harvestAbility.getName() + "/"
                    + first.harvestAbilityLevel + ", second " + second.harvestAbility.getName());
            return;
        }

        ToolAbilityConfiguration foreign = new ToolAbilityConfiguration();
        foreign.presets = new ArrayList<>();
        foreign.presets.add(new ToolPreset(IToolAreaAbility.HAMMER, 3, IToolHarvestAbility.NONE, 0));
        foreign.currentPreset = 0;
        ToolAbilityConfiguration.set(stack, foreign);
        ToolPreset restricted = ToolAbilityConfiguration.get(tool, stack).getActivePreset();
        if (restricted.areaAbility != IToolAreaAbility.NONE) {
            helper.fail("restrictTo did not remove an ability the tool does not support");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void configurationDefaultsAndTooltip(GameTestHelper helper) {
        ItemStack steelPick = new ItemStack(ToolRegistration.item("steel_pickaxe"));
        IAbilityTool steelTool = (IAbilityTool) steelPick.getItem();
        ToolAbilityConfiguration steelConfig = steelTool.getConfiguration(steelPick);
        if (steelConfig.presets.size() != 2 || !steelConfig.getActivePreset().isNone()
                || steelConfig.presets.get(1).areaAbility != IToolAreaAbility.RECURSION
                || steelConfig.presets.get(1).areaAbilityLevel != 0) {
            helper.fail("The steel pickaxe default presets changed");
            return;
        }

        ItemStack cobaltPick = new ItemStack(ToolRegistration.item("cobalt_pickaxe"));
        IAbilityTool cobaltTool = (IAbilityTool) cobaltPick.getItem();
        ToolAbilityConfiguration cobaltConfig = cobaltTool.getConfiguration(cobaltPick);
        if (cobaltConfig.presets.size() != 4 || !cobaltConfig.presets.get(0).isNone()) {
            helper.fail("The cobalt pickaxe default presets changed");
            return;
        }

        List<Component> tooltip = new ArrayList<>();
        steelTool.abilities().addInformation(tooltip);
        boolean recursionLine = tooltip.size() > 1
                && tooltip.get(1).toString().contains("tool.ability.recursion");
        if (tooltip.size() != 4 || !"Abilities: ".equals(tooltip.get(0).getString()) || !recursionLine) {
            helper.fail("The ability tooltip block changed: " + tooltip);
            return;
        }
        helper.succeed();
    }

    // region helpers

    private static void expectAbilities(GameTestHelper helper, String name, Object... abilityLevelPairs) {
        Item item = ToolRegistration.item(name);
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

    private static ItemStack hold(Player player, String name) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ToolRegistration.item(name)));
        return player.getMainHandItem();
    }

    private static boolean selectPreset(GameTestHelper helper, ItemStack stack, IToolAreaAbility area,
            IToolHarvestAbility harvest) {
        IAbilityTool tool = (IAbilityTool) stack.getItem();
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

    // endregion helpers
}
