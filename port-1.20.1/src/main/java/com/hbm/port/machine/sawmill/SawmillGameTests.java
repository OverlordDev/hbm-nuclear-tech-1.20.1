package com.hbm.port.machine.sawmill;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SawmillGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void placesCoreAndSeventeenPartsForEveryFacing(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(ANCHOR);

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            BlockPos anchor = core.relative(facing);
            if (!((SawmillItem) SawmillRegistration.SAWMILL_ITEM.get()).place(placementContext(player, anchor)).consumesAction()) {
                helper.fail("Placement failed for facing " + facing);
                return;
            }

            BlockState state = helper.getLevel().getBlockState(core);
            if (!state.is(SawmillRegistration.SAWMILL.get()) || state.getValue(SawmillBlock.FACING) != facing) {
                helper.fail("Core missing or rotated wrong for facing " + facing);
                return;
            }

            int parts = 0;
            int ports = 0;
            for (BlockPos pos : SawmillLayout.occupiedPositions(core)) {
                if (pos.equals(core)) continue;
                BlockState part = helper.getLevel().getBlockState(pos);
                if (!part.is(SawmillRegistration.SAWMILL_PART.get()) || !SawmillPartBlock.core(pos, part).equals(core)) {
                    helper.fail("Part missing or pointing at another core for facing " + facing);
                    return;
                }
                boolean port = SawmillPartBlock.isPort(pos, part);
                if (port != SawmillLayout.ports(core).contains(pos)) {
                    helper.fail("Port flag does not match getAllPorts for facing " + facing);
                    return;
                }
                if (port) ports++;
                parts++;
            }
            if (parts != 17) { helper.fail("Expected 17 parts for facing " + facing + " but found " + parts); return; }
            if (ports != 4) { helper.fail("Expected 4 ports for facing " + facing + " but found " + ports); return; }

            SawmillBlock.dismantle(helper.getLevel(), core, false);
            for (BlockPos pos : SawmillLayout.occupiedPositions(core)) helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        BlockPos blocked = core.relative(Direction.WEST).above();
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        if (((SawmillItem) SawmillRegistration.SAWMILL_ITEM.get()).updatePlacementContext(placementContext(player, core.relative(Direction.SOUTH))) != null) {
            helper.fail("Placement accepted an obstructed volume");
            return;
        }
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void breakingOnePartDropsOneCoreAndTheContentsOnce(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(ANCHOR);

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            ((SawmillItem) SawmillRegistration.SAWMILL_ITEM.get()).place(placementContext(player, core.relative(facing)));
            if (!helper.getLevel().getBlockState(core).is(SawmillRegistration.SAWMILL.get())) { helper.fail("Setup failed to place the sawmill for facing " + facing); return; }
            SawmillEntity sawmill = (SawmillEntity) helper.getBlockEntity(ANCHOR);
            if (sawmill == null) { helper.fail("Missing sawmill block entity for facing " + facing); return; }
            sawmill.setItem(SawmillEntity.SLOT_OUTPUT, new ItemStack(Items.OAK_PLANKS, 6));

            helper.getLevel().destroyBlock(core.relative(Direction.WEST), false);

            for (BlockPos pos : SawmillLayout.occupiedPositions(core)) {
                if (!helper.getLevel().getBlockState(pos).isAir()) { helper.fail("Structure survived the removal of a part at " + pos + " for facing " + facing); return; }
            }
            List<ItemEntity> cores = drops(helper, core, SawmillRegistration.SAWMILL_ITEM.get());
            int coreCount = cores.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
            if (cores.size() != 1 || coreCount != 1) { helper.fail("Expected exactly one sawmill drop for facing " + facing + ", got " + cores.size() + " stacks / " + coreCount + " items"); return; }
            List<ItemEntity> contents = drops(helper, core, Items.OAK_PLANKS);
            int contentCount = contents.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
            if (contents.size() != 1 || contentCount != 6) { helper.fail("Expected the six planks once for facing " + facing + ", got " + contents.size() + " stacks / " + contentCount + " items"); return; }

            for (ItemEntity drop : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4))) drop.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pullsTenPercentOfTheHeatBelow(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;

        setup.source.heatEnergy = 5000;
        setup.sawmill.heat = 0;
        setup.sawmill.tryPullHeat();
        if (setup.sawmill.heat != 500 || setup.source.heatEnergy != 4500) {
            helper.fail("10% diffusion is wrong: sawmill " + setup.sawmill.heat + ", firebox " + setup.source.heatEnergy);
            return;
        }

        setup.source.heatEnergy = 5000;
        setup.sawmill.heat = 0;
        setup.sawmill.setItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG));
        tick(helper, setup.core, setup.sawmill);
        if (setup.sawmill.heat != 0 || setup.source.heatEnergy != 4500 || setup.sawmill.progress != 50) {
            helper.fail("A tick did not consume the pulled heat: heat " + setup.sawmill.heat + ", source " + setup.source.heatEnergy + ", progress " + setup.sawmill.progress);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void decaysHeatWithoutASource(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, SawmillRegistration.SAWMILL.get());
        SawmillEntity sawmill = (SawmillEntity) helper.getBlockEntity(ANCHOR);
        if (sawmill == null) { helper.fail("Missing sawmill block entity"); return; }

        sawmill.heat = 1000;
        sawmill.tryPullHeat();
        if (sawmill.heat != 999) { helper.fail("Heat should decay by heat/1000: " + sawmill.heat); return; }

        sawmill.heat = 500;
        sawmill.tryPullHeat();
        if (sawmill.heat != 499) { helper.fail("Heat should decay by one below 1000: " + sawmill.heat); return; }

        sawmill.heat = 0;
        sawmill.tryPullHeat();
        if (sawmill.heat != 0) { helper.fail("Heat should clamp at zero: " + sawmill.heat); return; }

        helper.setBlock(ANCHOR.below(), FireboxRegistration.FIREBOX.get());
        sawmill.heat = 500;
        sawmill.tryPullHeat();
        if (sawmill.heat != 499) { helper.fail("An empty heat source should still decay the heat: " + sawmill.heat); return; }

        sawmill.setItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG));
        sawmill.heat = 1000;
        tick(helper, core, sawmill);
        if (sawmill.progress != 99) { helper.fail("Progress should use the decayed heat, got " + sawmill.progress); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outputRecipesFollowTheOriginalOreDictionaryRules(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, SawmillRegistration.SAWMILL.get());
        SawmillEntity sawmill = (SawmillEntity) helper.getBlockEntity(ANCHOR);
        if (sawmill == null) { helper.fail("Missing sawmill block entity"); return; }

        ItemStack fromStick = sawmill.getOutput(new ItemStack(Items.STICK));
        if (!fromStick.is(SawmillRegistration.POWDER_SAWDUST.get()) || fromStick.getCount() != 1) { helper.fail("Sticks should become one sawdust"); return; }

        ItemStack fromPlanks = sawmill.getOutput(new ItemStack(Items.OAK_PLANKS));
        if (!fromPlanks.is(Items.STICK) || fromPlanks.getCount() != 6) { helper.fail("Planks should become six sticks"); return; }

        ItemStack fromSapling = sawmill.getOutput(new ItemStack(Items.OAK_SAPLING));
        if (!fromSapling.is(Items.STICK) || fromSapling.getCount() != 1) { helper.fail("Saplings should become one stick"); return; }

        ItemStack fromLog = sawmill.getOutput(new ItemStack(Items.OAK_LOG));
        int planksPerRecipe = recipeResult(helper, new ItemStack(Items.OAK_LOG)).getCount();
        if (!fromLog.is(Items.OAK_PLANKS) || fromLog.getCount() != planksPerRecipe * 6 / 4 || planksPerRecipe != 4) {
            helper.fail("Logs should become 6/4 of the 1x1 recipe output, got " + fromLog.getCount() + " from " + planksPerRecipe);
            return;
        }

        if (!sawmill.getOutput(new ItemStack(Items.DIRT)).isEmpty()) { helper.fail("Dirt should have no output"); return; }
        if (!sawmill.getOutput(ItemStack.EMPTY).isEmpty()) { helper.fail("An empty stack should have no output"); return; }

        if (SawmillEntity.sawdustChance(new ItemStack(SawmillRegistration.POWDER_SAWDUST.get())) != 0F
                || SawmillEntity.sawdustChance(new ItemStack(Items.STICK)) != 0.1F
                || SawmillEntity.sawdustChance(new ItemStack(Items.OAK_PLANKS)) != 0.5F) {
            helper.fail("Sawdust chances are not 0 / 10% / 50%");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void reachesSixHundredProgressAtMinimumHeat(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;
        setup.sawmill.setItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG));

        for (int i = 0; i < 59; i++) tickAtHeat(helper, setup, 100);
        if (setup.sawmill.progress != 590 || !setup.sawmill.getItem(SawmillEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("Sawmill did not stop one tick short of 600, progress " + setup.sawmill.progress);
            return;
        }

        tickAtHeat(helper, setup, 100);
        ItemStack output = setup.sawmill.getItem(SawmillEntity.SLOT_OUTPUT);
        if (setup.sawmill.progress != 0 || !setup.sawmill.getItem(SawmillEntity.SLOT_INPUT).isEmpty()
                || !output.is(Items.OAK_PLANKS) || output.getCount() != 6) {
            helper.fail("Sawmill did not complete exactly one log at 600 progress");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void completesWithinSixHundredTicksAtMinimumHeat(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;
        setup.sawmill.setItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG));

        for (int i = 0; i < 600; i++) tickAtHeat(helper, setup, 100);
        if (!setup.sawmill.getItem(SawmillEntity.SLOT_INPUT).isEmpty()) { helper.fail("The log was not consumed within 600 ticks"); return; }
        if (!setup.sawmill.getItem(SawmillEntity.SLOT_OUTPUT).is(Items.OAK_PLANKS) || setup.sawmill.getItem(SawmillEntity.SLOT_OUTPUT).getCount() != 6) {
            helper.fail("600 ticks did not produce exactly one log's worth of planks");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sawdustBonusUsesTheOriginalChances(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;

        int logBonuses = completions(helper, setup, Items.OAK_LOG, 200);
        if (logBonuses <= 40 || logBonuses >= 160) {
            helper.fail("Sawing 200 logs produced " + logBonuses + " sawdust, expected roughly half");
            return;
        }

        int plankBonuses = completions(helper, setup, Items.OAK_PLANKS, 200);
        if (plankBonuses <= 0 || plankBonuses >= 100) {
            helper.fail("Sawing 200 planks produced " + plankBonuses + " sawdust, expected roughly a tenth");
            return;
        }

        int stickBonuses = completions(helper, setup, Items.STICK, 40);
        if (stickBonuses != 0) { helper.fail("Sawing sticks produced a bonus " + stickBonuses + " times"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void inputSlotValidityMatchesTheOriginal(GameTestHelper helper) {
        helper.setBlock(ANCHOR, SawmillRegistration.SAWMILL.get());
        SawmillEntity sawmill = (SawmillEntity) helper.getBlockEntity(ANCHOR);
        if (sawmill == null) { helper.fail("Missing sawmill block entity"); return; }

        if (!sawmill.canPlaceItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG))) { helper.fail("A single log was rejected"); return; }
        if (sawmill.canPlaceItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG, 2))) { helper.fail("A stack of two logs was accepted"); return; }
        if (sawmill.canPlaceItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.DIRT))) { helper.fail("An item without output was accepted"); return; }
        if (sawmill.canPlaceItem(SawmillEntity.SLOT_OUTPUT, new ItemStack(Items.OAK_PLANKS))) { helper.fail("Output slot accepted an item"); return; }

        sawmill.setItem(SawmillEntity.SLOT_SECONDARY, new ItemStack(SawmillRegistration.POWDER_SAWDUST.get()));
        if (sawmill.canPlaceItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG))) { helper.fail("A non-empty machine accepted input"); return; }
        sawmill.setItem(SawmillEntity.SLOT_SECONDARY, ItemStack.EMPTY);

        sawmill.setItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG));
        if (sawmill.canPlaceItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG))) { helper.fail("A second log was accepted"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sidedAutomationFollowsTheOriginalRules(GameTestHelper helper) {
        helper.setBlock(ANCHOR, SawmillRegistration.SAWMILL.get());
        SawmillEntity sawmill = (SawmillEntity) helper.getBlockEntity(ANCHOR);
        if (sawmill == null) { helper.fail("Missing sawmill block entity"); return; }

        for (Direction side : Direction.values()) {
            int[] slots = sawmill.getSlotsForFace(side);
            if (slots.length != 3 || slots[0] != 0 || slots[1] != 1 || slots[2] != 2) { helper.fail("Accessible slots are not {0,1,2} on side " + side); return; }
        }
        if (!sawmill.canPlaceItemThroughFace(0, new ItemStack(Items.OAK_LOG), Direction.UP)) { helper.fail("Input rejected a log through a face"); return; }
        if (sawmill.canPlaceItemThroughFace(0, new ItemStack(Items.DIRT), Direction.UP)) { helper.fail("Input accepted dirt through a face"); return; }
        if (sawmill.canPlaceItemThroughFace(1, new ItemStack(Items.OAK_PLANKS), Direction.DOWN)) { helper.fail("Output slot can be filled through a face"); return; }
        if (!sawmill.canTakeItemThroughFace(1, new ItemStack(Items.OAK_PLANKS), Direction.DOWN)) { helper.fail("Output cannot be extracted through a face"); return; }
        if (!sawmill.canTakeItemThroughFace(2, new ItemStack(SawmillRegistration.POWDER_SAWDUST.get()), Direction.DOWN)) { helper.fail("Sawdust cannot be extracted through a face"); return; }
        if (sawmill.canTakeItemThroughFace(0, new ItemStack(Items.OAK_LOG), Direction.DOWN)) { helper.fail("Input can be extracted through a face"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadRestoresState(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, SawmillRegistration.SAWMILL.get());
        SawmillEntity sawmill = (SawmillEntity) helper.getBlockEntity(ANCHOR);
        if (sawmill == null) { helper.fail("Missing sawmill block entity"); return; }
        sawmill.setItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG));
        sawmill.setItem(SawmillEntity.SLOT_OUTPUT, new ItemStack(Items.OAK_PLANKS, 6));
        sawmill.setItem(SawmillEntity.SLOT_SECONDARY, new ItemStack(SawmillRegistration.POWDER_SAWDUST.get()));
        sawmill.heat = 1234;
        sawmill.progress = 456;
        sawmill.hasBlade = false;

        CompoundTag tag = sawmill.saveWithFullMetadata();
        SawmillEntity restored = new SawmillEntity(core, helper.getLevel().getBlockState(core));
        restored.load(tag);
        if (restored.heat != 1234 || restored.progress != 456 || restored.hasBlade) {
            helper.fail("Heat, progress or blade did not survive save and reload");
            return;
        }
        if (!restored.getItem(SawmillEntity.SLOT_INPUT).is(Items.OAK_LOG)
                || !restored.getItem(SawmillEntity.SLOT_OUTPUT).is(Items.OAK_PLANKS)
                || !restored.getItem(SawmillEntity.SLOT_SECONDARY).is(SawmillRegistration.POWDER_SAWDUST.get())) {
            helper.fail("Inventory did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void portsExposeTheCoreInventory(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        BlockPos core = helper.absolutePos(ANCHOR);
        ((SawmillItem) SawmillRegistration.SAWMILL_ITEM.get()).place(placementContext(player, core.relative(Direction.SOUTH)));
        if (!helper.getLevel().getBlockState(core).is(SawmillRegistration.SAWMILL.get())) { helper.fail("Setup failed to place the sawmill"); return; }

        BlockEntity port = helper.getLevel().getBlockEntity(core.east());
        IItemHandler handler = port == null ? null : port.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElse(null);
        if (handler == null) {
            helper.fail("The east extra port does not expose an item handler");
            return;
        }
        if (handler.getSlots() != 3) {
            helper.fail("The port item handler does not see the three slots");
            return;
        }
        BlockEntity plain = helper.getLevel().getBlockEntity(core.above());
        if (plain != null && plain.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent()) {
            helper.fail("A non-port dummy part exposes an item handler");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void withoutABladeNothingIsPulledOrSawn(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;
        setup.sawmill.hasBlade = false;
        setup.sawmill.setItem(SawmillEntity.SLOT_INPUT, new ItemStack(Items.OAK_LOG));
        setup.sawmill.progress = 300;
        setup.source.heatEnergy = 5000;

        tick(helper, setup.core, setup.sawmill);
        if (setup.source.heatEnergy != 5000 || setup.sawmill.progress != 300 || setup.sawmill.heat != 0) {
            helper.fail("A sawmill without a blade pulled heat or advanced its progress");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void manualInteractionFollowsTheOriginal(GameTestHelper helper) {
        helper.setBlock(ANCHOR, SawmillRegistration.SAWMILL.get());
        SawmillEntity sawmill = (SawmillEntity) helper.getBlockEntity(ANCHOR);
        if (sawmill == null) { helper.fail("Missing sawmill block entity"); return; }
        Player player = helper.makeMockPlayer();

        sawmill.hasBlade = false;
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SawmillRegistration.SAWBLADE.get(), 2));
        if (!SawmillEntity.interact(sawmill, player, InteractionHand.MAIN_HAND).consumesAction()) { helper.fail("Refitting a blade was rejected"); return; }
        if (!sawmill.hasBlade || player.getItemInHand(InteractionHand.MAIN_HAND).getCount() != 1) { helper.fail("The blade was not refitted from the held stack"); return; }

        ItemStack logs = new ItemStack(Items.OAK_LOG, 8);
        player.setItemInHand(InteractionHand.MAIN_HAND, logs);

        if (!SawmillEntity.interact(sawmill, player, InteractionHand.MAIN_HAND).consumesAction()) { helper.fail("Inserting a log was rejected"); return; }
        if (!sawmill.getItem(SawmillEntity.SLOT_INPUT).is(Items.OAK_LOG) || sawmill.getItem(SawmillEntity.SLOT_INPUT).getCount() != 1) { helper.fail("The input slot does not hold one log"); return; }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getCount() != 7) { helper.fail("The held stack was not reduced by one"); return; }

        if (SawmillEntity.interact(sawmill, player, InteractionHand.MAIN_HAND).consumesAction()) { helper.fail("A second log was inserted"); return; }

        sawmill.setItem(SawmillEntity.SLOT_INPUT, ItemStack.EMPTY);
        sawmill.setItem(SawmillEntity.SLOT_OUTPUT, new ItemStack(Items.OAK_PLANKS, 6));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!SawmillEntity.interact(sawmill, player, InteractionHand.MAIN_HAND).consumesAction()) { helper.fail("Removing the output was rejected"); return; }
        if (!sawmill.getItem(SawmillEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("The output slot was not cleared"); return; }
        if (count(player, Items.OAK_PLANKS) != 6) { helper.fail("The planks did not reach the player inventory"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilConstructionRecipeMatchesTheOriginal(GameTestHelper helper) {
        AnvilConstructionRecipe recipe = null;
        for (AnvilConstructionRecipe candidate : AnvilRecipes.getConstruction()) {
            if (candidate.getDisplay().is(SawmillRegistration.SAWMILL_ITEM.get())) { recipe = candidate; break; }
        }
        if (recipe == null || recipe.tierLower != 2 || recipe.input.size() != 5) {
            helper.fail("Sawmill construction recipe is missing, has the wrong tier or the wrong ingredient count");
            return;
        }
        requireIngredient(helper, recipe, new ItemStack(Items.OAK_PLANKS), 16, "planks");
        requireIngredient(helper, recipe, new ItemStack(HbmPort.PLATE_STEEL.get()), 6, "steel plates");
        requireIngredient(helper, recipe, new ItemStack(HbmPort.INGOT_COPPER.get()), 8, "copper ingots");
        requireIngredient(helper, recipe, new ItemStack(Items.IRON_INGOT), 4, "iron ingots");
        requireIngredient(helper, recipe, new ItemStack(SawmillRegistration.SAWBLADE.get()), 1, "sawblade");
        helper.succeed();
    }

    private static Setup setup(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, SawmillRegistration.SAWMILL.get());
        SawmillEntity sawmill = (SawmillEntity) helper.getBlockEntity(ANCHOR);
        helper.setBlock(ANCHOR.below(), FireboxRegistration.FIREBOX.get());
        FireboxEntity source = (FireboxEntity) helper.getBlockEntity(ANCHOR.below());
        if (sawmill == null || source == null) { helper.fail("Missing block entities"); return null; }
        return new Setup(core, sawmill, source);
    }

    private static void tick(GameTestHelper helper, BlockPos pos, SawmillEntity sawmill) {
        SawmillEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), sawmill);
    }

    /** The sawmill clears its heat every tick, so the source is refilled to land on an exact pull. */
    private static void tickAtHeat(GameTestHelper helper, Setup setup, int heat) {
        setup.source.heatEnergy = heat * 10;
        tick(helper, setup.core, setup.sawmill);
    }

    /** Runs one full sawing operation just below the threshold and returns whether sawdust was added. */
    private static int completions(GameTestHelper helper, Setup setup, Item item, int runs) {
        int bonuses = 0;
        for (int i = 0; i < runs; i++) {
            setup.sawmill.setItem(SawmillEntity.SLOT_INPUT, new ItemStack(item));
            setup.sawmill.setItem(SawmillEntity.SLOT_OUTPUT, ItemStack.EMPTY);
            setup.sawmill.setItem(SawmillEntity.SLOT_SECONDARY, ItemStack.EMPTY);
            setup.sawmill.progress = SawmillEntity.PROCESSING_TIME - 10;
            tickAtHeat(helper, setup, 100);
            if (!setup.sawmill.getItem(SawmillEntity.SLOT_SECONDARY).isEmpty()) bonuses++;
        }
        return bonuses;
    }

    private static ItemStack recipeResult(GameTestHelper helper, ItemStack input) {
        List<CraftingRecipe> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        for (CraftingRecipe recipe : recipes) {
            if (recipe.getResultItem(helper.getLevel().registryAccess()).is(Items.OAK_PLANKS)
                    && !recipe.getIngredients().isEmpty() && recipe.getIngredients().get(0).test(input)) {
                return recipe.getResultItem(helper.getLevel().registryAccess());
            }
        }
        helper.fail("No 1x1 log to planks recipe found");
        return ItemStack.EMPTY;
    }

    private static List<ItemEntity> drops(GameTestHelper helper, BlockPos core, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4), entity -> entity.getItem().is(item));
    }

    private static int count(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) count += stack.getCount();
        return count;
    }

    private static void requireIngredient(GameTestHelper helper, AnvilConstructionRecipe recipe, ItemStack sample, int count, String name) {
        for (AnvilIngredient ingredient : recipe.input) {
            if (ingredient.stacksize == count && ingredient.matches(sample)) return;
        }
        helper.fail("Construction recipe is missing " + count + " x " + name);
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(SawmillRegistration.SAWMILL_ITEM.get()),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static float yawFor(Direction facing) {
        return switch (facing) {
            case NORTH -> 0F;
            case EAST -> 90F;
            case SOUTH -> 180F;
            case WEST -> 270F;
            default -> 0F;
        };
    }

    private record Setup(BlockPos core, SawmillEntity sawmill, FireboxEntity source) { }
}
