package com.hbm.port.material.tool.special;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.material.tool.ability.IAbilityTool;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.ToolAbilityConfiguration;
import com.hbm.port.material.tool.ability.ToolPreset;
import com.google.common.collect.Multimap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the ported specialty tools: screwdriver, desh screwdriver, hand drill, desh hand
 * drill, blowtorch, acetylene welding torch and chainsaw.
 *
 * <p>Every expectation comes from the 1.7.10 sources: the {@code ModItems} constructors (durability
 * 100/0, blowie fuel tanks, chainsaw tier and fuel), {@code ItemTooling.onItemUse},
 * {@code ItemBlowtorch.onItemUse}, {@code ItemToolAbilityFueled.setDamage} and the chainsaw ability
 * list. The two test blocks expose the ported {@code IToolable}/ {@code IRepairable} contracts.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SpecialToolGameTests {
    private static final String[] TOOL_IDS = {"screwdriver", "screwdriver_desh", "hand_drill",
            "hand_drill_desh", "blowtorch", "acetylene_torch", "chainsaw"};
    /** ModItems.initializeItem(): the two ItemTooling durabilities, 100 and 0 (desh). */
    private static final int[] DURABILITY = {100, 0, 100, 0, 0, 0, 1};

    @GameTest(template = "empty")
    public static void specialToolsRegistered(GameTestHelper helper) {
        for (int i = 0; i < TOOL_IDS.length; i++) {
            String name = TOOL_IDS[i];
            Item item = SpecialToolRegistration.item(name);
            if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name)) != item) {
                helper.fail("Missing specialty tool " + name);
                return;
            }
            ItemStack stack = new ItemStack(item);
            if (stack.getMaxStackSize() != 1) {
                helper.fail(name + " must be a single item");
                return;
            }
            if (item.getMaxDamage() != DURABILITY[i]) {
                helper.fail(name + " has durability " + item.getMaxDamage() + ", expected " + DURABILITY[i]);
                return;
            }
        }

        if (SpecialToolRegistration.creativeItems().size() != TOOL_IDS.length) {
            helper.fail("The creative tab list must contain exactly the seven tools");
            return;
        }
        if (SpecialToolType.getType(new ItemStack(SpecialToolRegistration.item("screwdriver"))) != SpecialToolType.SCREWDRIVER
                || SpecialToolType.getType(new ItemStack(SpecialToolRegistration.item("hand_drill"))) != SpecialToolType.HAND_DRILL
                || SpecialToolType.getType(new ItemStack(SpecialToolRegistration.item("blowtorch"))) != SpecialToolType.TORCH
                || SpecialToolType.getType(new ItemStack(SpecialToolRegistration.item("acetylene_torch"))) != SpecialToolType.TORCH
                || SpecialToolType.getType(new ItemStack(Items.STICK)) != null) {
            helper.fail("ToolType dispatch does not match the original registration");
            return;
        }

        // Only recipes whose ingredients all exist in the port are added (see merge/tools/NOTES.md).
        if (!hasRecipe(helper, "screwdriver", SpecialToolRegistration.item("screwdriver"))
                || !hasRecipe(helper, "screwdriver_desh", SpecialToolRegistration.item("screwdriver_desh"))
                || !hasRecipe(helper, "hand_drill", SpecialToolRegistration.item("hand_drill"))
                || !hasRecipe(helper, "hand_drill_desh", SpecialToolRegistration.item("hand_drill_desh"))) {
            helper.fail("A ported specialty tool recipe is missing");
            return;
        }
        if (hasRecipe(helper, "blowtorch", SpecialToolRegistration.item("blowtorch"))
                || hasRecipe(helper, "acetylene_torch", SpecialToolRegistration.item("acetylene_torch"))
                || hasRecipe(helper, "chainsaw", SpecialToolRegistration.item("chainsaw"))) {
            helper.fail("Fueled tools must stay creative-only: 1.20.1 shaped results cannot carry the empty-fuel NBT");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void screwdriverRotatesDirectionalBlockAndWears(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack screwdriver = hold(player, "screwdriver");

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos), Blocks.FURNACE.defaultBlockState());
        BlockState before = helper.getLevel().getBlockState(helper.absolutePos(pos));
        Direction facing = before.getValue(BlockStateProperties.HORIZONTAL_FACING);

        if (!screwdriver.getItem().useOn(useContext(helper, player, pos)).consumesAction()) {
            helper.fail("The screwdriver did not handle the rotation");
            return;
        }
        BlockState after = helper.getLevel().getBlockState(helper.absolutePos(pos));
        if (after.getValue(BlockStateProperties.HORIZONTAL_FACING) != facing.getClockWise()) {
            helper.fail("The screwdriver did not rotate the block clockwise");
            return;
        }
        if (screwdriver.getDamageValue() != 1) {
            helper.fail("The screwdriver did not wear one point, damage=" + screwdriver.getDamageValue());
            return;
        }

        screwdriver.getItem().useOn(useContext(helper, player, pos));
        if (screwdriver.getDamageValue() != 2) {
            helper.fail("The second rotation did not wear a second point");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void handDrillDismantlesToolableBlock(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack drill = hold(player, "hand_drill");

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos),
                SpecialToolRegistration.block("special_tool_test_drillable").defaultBlockState());
        if (!drill.getItem().useOn(useContext(helper, player, pos)).consumesAction()) {
            helper.fail("The hand drill did not handle the HAND_DRILL action");
            return;
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
            helper.fail("The hand drill did not dismantle the toolable block");
            return;
        }
        if (drill.getDamageValue() != 1) {
            helper.fail("The hand drill did not wear one point");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deshToolsDoNotWear(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack screwdriver = hold(player, "screwdriver_desh");
        if (screwdriver.isDamageableItem() || screwdriver.getMaxDamage() != 0) {
            helper.fail("The desh screwdriver must be unbreakable (durability 0)");
            return;
        }

        BlockPos furnace = new BlockPos(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(furnace), Blocks.FURNACE.defaultBlockState());
        screwdriver.getItem().useOn(useContext(helper, player, furnace));
        if (screwdriver.getDamageValue() != 0) {
            helper.fail("The desh screwdriver wore a damage point");
            return;
        }

        ItemStack drill = hold(player, "hand_drill_desh");
        BlockPos block = new BlockPos(3, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(block),
                SpecialToolRegistration.block("special_tool_test_drillable").defaultBlockState());
        drill.getItem().useOn(useContext(helper, player, block));
        if (!helper.getLevel().getBlockState(helper.absolutePos(block)).isAir()
                || drill.getDamageValue() != 0 || drill.isDamageableItem()) {
            helper.fail("The desh hand drill must act without wearing");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blowtorchRepairsWithOriginalMaterialsAndGas(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack torch = hold(player, "blowtorch");
        player.getInventory().add(new ItemStack(HbmPort.PLATE_STEEL.get(), 6));

        if (torch.getItem() != SpecialToolRegistration.item("blowtorch")
                || ((BlowtorchItem) torch.getItem()).getFill(torch, HbmFluids.GAS) != BlowtorchItem.GAS_CAPACITY) {
            helper.fail("A new blowtorch must start with a full 4,000 mB gas tank");
            return;
        }

        BlockPos pos = new BlockPos(1, 1, 1);
        SpecialToolTestContent.RepairableBlock repairable =
                (SpecialToolTestContent.RepairableBlock) SpecialToolRegistration.block("special_tool_test_repairable");
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos), repairable.defaultBlockState());

        if (!torch.getItem().useOn(useContext(helper, player, pos)).consumesAction()) {
            helper.fail("The blowtorch did not repair the damaged block");
            return;
        }
        BlockState repaired = helper.getLevel().getBlockState(helper.absolutePos(pos));
        if (repaired.getValue(SpecialToolTestContent.RepairableBlock.DAMAGED)) {
            helper.fail("The repairable block is still damaged");
            return;
        }
        if (count(player, HbmPort.PLATE_STEEL.get()) != 0) {
            helper.fail("The six steel plates were not consumed");
            return;
        }
        int gas = ((BlowtorchItem) torch.getItem()).getFill(torch, HbmFluids.GAS);
        if (gas != BlowtorchItem.GAS_CAPACITY - BlowtorchItem.GAS_COST) {
            helper.fail("The blowtorch spent " + (BlowtorchItem.GAS_CAPACITY - gas) + " mB, expected 250");
            return;
        }

        // A repaired block is not damaged, so the action fails and costs nothing.
        torch.getItem().useOn(useContext(helper, player, pos));
        if (((BlowtorchItem) torch.getItem()).getFill(torch, HbmFluids.GAS) != gas) {
            helper.fail("The blowtorch spent gas on an intact block");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void acetyleneTorchSpendsBothFluids(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack torch = hold(player, "acetylene_torch");
        player.getInventory().add(new ItemStack(HbmPort.PLATE_STEEL.get(), 6));
        BlowtorchItem item = (BlowtorchItem) torch.getItem();

        if (item.getFill(torch, HbmFluids.UNSATURATEDS) != BlowtorchItem.UNSATURATEDS_CAPACITY
                || item.getFill(torch, HbmFluids.OXYGEN) != BlowtorchItem.OXYGEN_CAPACITY) {
            helper.fail("The acetylene torch must start with 8,000 mB unsaturateds and 16,000 mB oxygen");
            return;
        }

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos),
                SpecialToolRegistration.block("special_tool_test_repairable").defaultBlockState());
        if (!torch.getItem().useOn(useContext(helper, player, pos)).consumesAction()) {
            helper.fail("The acetylene torch did not repair the damaged block");
            return;
        }
        if (item.getFill(torch, HbmFluids.UNSATURATEDS) != BlowtorchItem.UNSATURATEDS_CAPACITY - 20
                || item.getFill(torch, HbmFluids.OXYGEN) != BlowtorchItem.OXYGEN_CAPACITY - 10) {
            helper.fail("The acetylene torch did not spend 20 mB unsaturateds + 10 mB oxygen");
            return;
        }
        if (count(player, HbmPort.PLATE_STEEL.get()) != 0) {
            helper.fail("The acetylene repair did not consume the six steel plates");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chainsawFellsSmallTree(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack chainsaw = hold(player, "chainsaw");
        selectRecursionPreset(helper, chainsaw);

        BlockPos base = new BlockPos(1, 1, 1);
        BlockPos[] logs = {base, new BlockPos(1, 2, 1), new BlockPos(1, 3, 1), new BlockPos(1, 4, 1),
                new BlockPos(2, 2, 1)};
        for (BlockPos log : logs) {
            helper.getLevel().setBlockAndUpdate(helper.absolutePos(log), Blocks.OAK_LOG.defaultBlockState());
        }
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(1, 5, 1)),
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        BlockPos outside = new BlockPos(1, 1, 8);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(outside), Blocks.OAK_LOG.defaultBlockState());

        ChainsawItem item = (ChainsawItem) chainsaw.getItem();
        if (!item.onBlockStartBreak(chainsaw, helper.absolutePos(base), player)) {
            helper.fail("The chainsaw did not handle the felling break");
            return;
        }
        for (BlockPos log : logs) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(log)).isAir()) {
                helper.fail("The chainsaw did not fell the log at " + log);
                return;
            }
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(1, 5, 1))).is(Blocks.OAK_LEAVES)) {
            helper.fail("The chainsaw felled the leaves");
            return;
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(outside)).is(Blocks.OAK_LOG)) {
            helper.fail("The chainsaw felled a log outside RECURSION (5)");
            return;
        }
        if (item.getFuel(chainsaw) != ChainsawItem.MAX_FUEL - logs.length) {
            helper.fail("Expected one mB of fuel per felled log, fuel=" + item.getFuel(chainsaw));
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chainsawFuelAndAttributesMatchOriginal(GameTestHelper helper) {
        ItemStack stack = new ItemStack(SpecialToolRegistration.item("chainsaw"));
        ChainsawItem item = (ChainsawItem) stack.getItem();

        if (stack.getMaxDamage() != 1 || item.getFuel(stack) != ChainsawItem.MAX_FUEL
                || ChainsawItem.CHAINSAW_TIER.getUses() != 1_500
                || ChainsawItem.CHAINSAW_TIER.getSpeed() != 50.0F
                || ChainsawItem.CHAINSAW_TIER.getLevel() != 3
                || ChainsawItem.CHAINSAW_TIER.getEnchantmentValue() != 0
                || ChainsawItem.CHAINSAW_TIER.getAttackDamageBonus() != 0.0F) {
            helper.fail("The chainsaw tier or fuel capacity does not match tMatChainsaw/5,000 mB");
            return;
        }
        if (((IAbilityTool) item).abilities().maxLevel(IToolAreaAbility.RECURSION) != 2
                || ((IAbilityTool) item).abilities().maxLevel(IToolHarvestAbility.SILK) != 0
                || ((IAbilityTool) item).abilities().maxLevel(ChainsawWeaponAbility.CHAINSAW) != 1
                || ((IAbilityTool) item).abilities().maxLevel(
                        com.hbm.port.material.tool.ability.IWeaponAbility.BEHEADER) != 0) {
            helper.fail("The chainsaw ability list changed (SILK 0, RECURSION 2, CHAINSAW 1, BEHEADER 0)");
            return;
        }

        Multimap<Attribute, AttributeModifier> modifiers = item.getDefaultAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        double attack = 0.0D;
        boolean movement = false;
        for (AttributeModifier modifier : modifiers.get(Attributes.ATTACK_DAMAGE)) attack += modifier.getAmount();
        for (AttributeModifier modifier : modifiers.get(Attributes.MOVEMENT_SPEED)) {
            if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL
                    && Math.abs(modifier.getAmount() + 0.05D) < 1.0E-6D) {
                movement = true;
            }
        }
        if (Math.abs(attack - 25.0D) > 1.0E-6D || !movement) {
            helper.fail("Chainsaw attack damage must be 25 and movement -0.05, got " + attack);
            return;
        }

        Player player = helper.makeMockSurvivalPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos), log);
        item.mineBlock(stack, helper.getLevel(), log, helper.absolutePos(pos), player);
        if (item.getFuel(stack) != ChainsawItem.MAX_FUEL - 1) {
            helper.fail("Mining did not spend one mB of fuel");
            return;
        }
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 1));
        item.hurtEnemy(stack, zombie, player);
        if (item.getFuel(stack) != ChainsawItem.MAX_FUEL - 2) {
            helper.fail("Hitting an entity did not spend one mB of fuel");
            return;
        }

        item.setFuel(stack, 0);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos), log);
        if (item.canOperate(stack) || item.getDestroySpeed(stack, log) != 1.0F
                || item.onBlockStartBreak(stack, helper.absolutePos(pos), player)
                || !helper.getLevel().getBlockState(helper.absolutePos(pos)).is(Blocks.OAK_LOG)) {
            helper.fail("An empty chainsaw must not mine or fell");
            return;
        }
        if (!item.isBarVisible(stack) || item.getBarWidth(stack) != 0) {
            helper.fail("An empty chainsaw must show an empty bar");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chainsawKillDropsNitra(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack chainsaw = hold(player, "chainsaw");
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setHealth(0.0F);

        ((ChainsawItem) chainsaw.getItem()).hurtEnemy(chainsaw, zombie, player);

        // ceil(20 / 10) = 2 small nitra pieces for a full-health zombie's maximum health.
        helper.assertItemEntityPresent(BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "nitra_small")),
                new BlockPos(1, 2, 1), 3.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toolNbtAndDurabilityRoundTrip(GameTestHelper helper) {
        ItemStack screwdriver = new ItemStack(SpecialToolRegistration.item("screwdriver"));
        screwdriver.setDamageValue(42);
        ItemStack loaded = ItemStack.of(screwdriver.save(new CompoundTag()));
        if (loaded.getItem() != screwdriver.getItem() || loaded.getDamageValue() != 42
                || loaded.getMaxDamage() != 100) {
            helper.fail("The screwdriver damage did not round-trip");
            return;
        }

        ItemStack remainder = screwdriver.getItem().getCraftingRemainingItem(screwdriver);
        if (remainder.getDamageValue() != 43) {
            helper.fail("The crafting remainder must add one damage point");
            return;
        }

        ItemStack chainsaw = new ItemStack(SpecialToolRegistration.item("chainsaw"));
        ChainsawItem chainsawItem = (ChainsawItem) chainsaw.getItem();
        chainsawItem.setFuel(chainsaw, 1234);
        ItemStack chainsawLoaded = ItemStack.of(chainsaw.save(new CompoundTag()));
        if (chainsawLoaded.getTag() == null || !chainsawLoaded.getTag().contains("fuel")
                || ((ChainsawItem) chainsawLoaded.getItem()).getFuel(chainsawLoaded) != 1234) {
            helper.fail("The chainsaw fuel NBT did not round-trip");
            return;
        }

        ItemStack torch = new ItemStack(SpecialToolRegistration.item("blowtorch"));
        ((BlowtorchItem) torch.getItem()).setFill(torch, HbmFluids.GAS, 2500);
        ItemStack torchLoaded = ItemStack.of(torch.save(new CompoundTag()));
        if (((BlowtorchItem) torchLoaded.getItem()).getFill(torchLoaded, HbmFluids.GAS) != 2500) {
            helper.fail("The blowtorch fill NBT did not round-trip");
            return;
        }

        if (SpecialToolRegistration.item("screwdriver").isValidRepairItem(screwdriver,
                new ItemStack(HbmPort.INGOT_STEEL.get()))) {
            helper.fail("The original tools had setNoRepair()");
            return;
        }
        helper.succeed();
    }

    // region helpers

    private static ItemStack hold(Player player, String name) {
        ItemStack stack = new ItemStack(SpecialToolRegistration.item(name));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    private static UseOnContext useContext(GameTestHelper helper, Player player, BlockPos relative) {
        BlockPos absolute = helper.absolutePos(relative);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
    }

    private static int count(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.getItem() == item) total += stack.getCount();
        }
        return total;
    }

    private static boolean hasRecipe(GameTestHelper helper, String id, Item result) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, id)).orElse(null);
        return recipe != null && recipe.getResultItem(helper.getLevel().registryAccess()).is(result);
    }

    private static void selectRecursionPreset(GameTestHelper helper, ItemStack stack) {
        ToolAbilityConfiguration config = ((IAbilityTool) stack.getItem()).getConfiguration(stack);
        List<ToolPreset> presets = config.presets;
        for (int i = 0; i < presets.size(); i++) {
            if (presets.get(i).areaAbility == IToolAreaAbility.RECURSION
                    && presets.get(i).harvestAbility == IToolHarvestAbility.NONE) {
                config.currentPreset = i;
                ((IAbilityTool) stack.getItem()).setConfiguration(stack, config);
                return;
            }
        }
        helper.fail("The chainsaw has no RECURSION preset");
    }

    // endregion helpers
}
