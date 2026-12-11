package com.hbm.port.machine.steelfurnace;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilIngredient;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SteelFurnaceGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void placesCoreAndSeventeenPartsForEveryFacing(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(ANCHOR);

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            BlockPos anchor = core.relative(facing);
            if (!((SteelFurnaceItem) SteelFurnaceRegistration.STEEL_FURNACE_ITEM.get()).place(placementContext(player, anchor)).consumesAction()) {
                helper.fail("Placement failed for facing " + facing);
                return;
            }

            BlockState state = helper.getLevel().getBlockState(core);
            if (!state.is(SteelFurnaceRegistration.STEEL_FURNACE.get()) || state.getValue(SteelFurnaceBlock.FACING) != facing) {
                helper.fail("Core missing or rotated wrong for facing " + facing);
                return;
            }

            int parts = 0;
            for (BlockPos pos : SteelFurnaceLayout.occupiedPositions(core)) {
                if (pos.equals(core)) continue;
                BlockState part = helper.getLevel().getBlockState(pos);
                if (!part.is(SteelFurnaceRegistration.STEEL_FURNACE_PART.get()) || !SteelFurnacePartBlock.core(pos, part).equals(core)) {
                    helper.fail("Part missing or pointing at another core for facing " + facing);
                    return;
                }
                parts++;
            }
            if (parts != 17) { helper.fail("Expected 17 parts for facing " + facing + " but found " + parts); return; }

            SteelFurnaceBlock.dismantle(helper.getLevel(), core, false);
            for (BlockPos pos : SteelFurnaceLayout.occupiedPositions(core)) helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        BlockPos blocked = core.relative(Direction.WEST).above();
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        if (((SteelFurnaceItem) SteelFurnaceRegistration.STEEL_FURNACE_ITEM.get()).updatePlacementContext(placementContext(player, core.relative(Direction.SOUTH))) != null) {
            helper.fail("Placement accepted an obstructed volume");
            return;
        }
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void breakingOnePartDropsOneCore(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        BlockPos core = helper.absolutePos(ANCHOR);
        ((SteelFurnaceItem) SteelFurnaceRegistration.STEEL_FURNACE_ITEM.get()).place(placementContext(player, core.relative(Direction.SOUTH)));
        if (!helper.getLevel().getBlockState(core).is(SteelFurnaceRegistration.STEEL_FURNACE.get())) {
            helper.fail("Setup failed to place the steel furnace");
            return;
        }
        helper.getLevel().destroyBlock(core.relative(Direction.WEST), false);

        for (BlockPos pos : SteelFurnaceLayout.occupiedPositions(core)) {
            if (!helper.getLevel().getBlockState(pos).isAir()) { helper.fail("Structure survived the removal of a part"); return; }
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4),
                entity -> entity.getItem().is(SteelFurnaceRegistration.STEEL_FURNACE_ITEM.get()));
        int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        if (drops.size() != 1 || count != 1) { helper.fail("Expected exactly one steel furnace drop, got " + drops.size() + " stacks / " + count + " items"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pullsHeatFromFireboxBelow(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, SteelFurnaceRegistration.STEEL_FURNACE.get());
        SteelFurnaceEntity furnace = (SteelFurnaceEntity) helper.getBlockEntity(ANCHOR);
        helper.setBlock(ANCHOR.below(), FireboxRegistration.FIREBOX.get());
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(ANCHOR.below());
        if (furnace == null || firebox == null) { helper.fail("Missing block entities"); return; }

        firebox.heatEnergy = 5000;
        furnace.heat = 0;
        tick(helper, core, furnace);
        if (furnace.heat != 250 || firebox.heatEnergy != 4750) {
            helper.fail("5% diffusion pull is wrong: furnace " + furnace.heat + ", firebox " + firebox.heatEnergy);
            return;
        }

        furnace.heat = 90000;
        firebox.heatEnergy = 100000;
        tick(helper, core, furnace);
        if (furnace.heat != 90500 || firebox.heatEnergy != 99500) {
            helper.fail("Heat pull did not clamp or consume the right amount: furnace " + furnace.heat + ", firebox " + firebox.heatEnergy);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void threeLanesSmeltIn40000HeatUnits(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;
        for (int lane = 0; lane < 3; lane++) setup.furnace.setItem(lane, new ItemStack(Items.IRON_ORE));

        for (int i = 0; i < 399; i++) tickAtHeat(helper, setup, 34333);
        for (int lane = 0; lane < 3; lane++) {
            if (setup.furnace.progress[lane] != 39900 || !setup.furnace.getItem(lane + 3).isEmpty()) {
                helper.fail("Lane " + lane + " did not stop one tick short of 40000TU");
                return;
            }
        }

        tickAtHeat(helper, setup, 34333);
        for (int lane = 0; lane < 3; lane++) {
            ItemStack input = setup.furnace.getItem(lane);
            ItemStack output = setup.furnace.getItem(lane + 3);
            if (!input.isEmpty() || !output.is(Items.IRON_INGOT) || output.getCount() != 1 || setup.furnace.progress[lane] != 0) {
                helper.fail("Lane " + lane + " did not smelt exactly one iron ingot at 40000TU");
                return;
            }
            if (setup.furnace.bonus[lane] != 25) { helper.fail("Lane " + lane + " did not receive the 25% ore bonus"); return; }
        }
        if (setup.furnace.heat != 34033) { helper.fail("Heat after the smelting tick is " + setup.furnace.heat + " instead of 34033"); return; }
        if (!setup.furnace.wasOn) { helper.fail("wasOn was not set while smelting"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void bonusOutputForOre(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;
        setup.furnace.setItem(0, new ItemStack(Items.IRON_ORE, 4));

        for (int i = 0; i < 1600; i++) tickAtHeat(helper, setup, 34333);
        ItemStack output = setup.furnace.getItem(3);
        if (!output.is(Items.IRON_INGOT) || output.getCount() != 5 || setup.furnace.bonus[0] != 0) {
            helper.fail("Four ore smelts did not yield four ingots plus one bonus ingot");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void bonusOutputForLogs(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;
        setup.furnace.setItem(0, new ItemStack(Items.OAK_LOG, 2));

        for (int i = 0; i < 800; i++) tickAtHeat(helper, setup, 34333);
        ItemStack output = setup.furnace.getItem(3);
        if (!output.is(Items.CHARCOAL) || output.getCount() != 3 || setup.furnace.bonus[0] != 0) {
            helper.fail("Two log smelts did not yield two charcoal plus one bonus charcoal");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blocksWhenHeatIsLow(GameTestHelper helper) {
        Setup setup = setup(helper);
        if (setup == null) return;
        setup.furnace.setItem(0, new ItemStack(Items.IRON_ORE));

        tickAtHeat(helper, setup, 30000);
        if (setup.furnace.progress[0] != 0 || !setup.furnace.getItem(3).isEmpty() || setup.furnace.wasOn || setup.furnace.heat != 30000) {
            helper.fail("Furnace processed with less than one third of the maximum heat");
            return;
        }

        tickAtHeat(helper, setup, 33333);
        if (setup.furnace.progress[0] != 0 || setup.furnace.heat != 33333 || !setup.furnace.wasOn) {
            helper.fail("Furnace did not idle at exactly one third of the maximum heat");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadRestoresLanes(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, SteelFurnaceRegistration.STEEL_FURNACE.get());
        SteelFurnaceEntity furnace = (SteelFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing steel furnace block entity"); return; }
        for (int lane = 0; lane < 3; lane++) furnace.setItem(lane, new ItemStack(Items.IRON_ORE));
        furnace.heat = 40000;
        tick(helper, core, furnace);

        CompoundTag tag = furnace.saveWithFullMetadata();
        SteelFurnaceEntity restored = new SteelFurnaceEntity(core, helper.getLevel().getBlockState(core));
        restored.load(tag);
        if (restored.heat != furnace.heat || restored.progress[0] != furnace.progress[0]
                || restored.progress[1] != furnace.progress[1] || restored.progress[2] != furnace.progress[2]
                || !restored.lastItem(0).is(Items.IRON_ORE) || !restored.getItem(0).is(Items.IRON_ORE)) {
            helper.fail("Heat, progress or lastItems did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sidedAutomationFollowsTheOriginalRules(GameTestHelper helper) {
        helper.setBlock(ANCHOR, SteelFurnaceRegistration.STEEL_FURNACE.get());
        SteelFurnaceEntity furnace = (SteelFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing steel furnace block entity"); return; }
        int[] expected = {0, 1, 2, 3, 4, 5};
        for (Direction side : Direction.values()) {
            if (!Arrays.equals(furnace.getSlotsForFace(side), expected)) {
                helper.fail("Accessible slots are not {0..5} on side " + side);
                return;
            }
        }
        if (!furnace.canPlaceItemThroughFace(0, new ItemStack(Items.IRON_ORE), Direction.UP)) { helper.fail("Input rejected a smeltable item"); return; }
        if (furnace.canPlaceItemThroughFace(0, new ItemStack(Items.DIRT), Direction.UP)) { helper.fail("Input accepted a non-smeltable item"); return; }
        if (furnace.canPlaceItemThroughFace(3, new ItemStack(Items.IRON_INGOT), Direction.DOWN)) { helper.fail("Output slot can be filled"); return; }
        if (!furnace.canTakeItemThroughFace(3, new ItemStack(Items.IRON_INGOT), Direction.DOWN)) { helper.fail("Output cannot be extracted"); return; }
        if (furnace.canTakeItemThroughFace(0, new ItemStack(Items.IRON_ORE), Direction.DOWN)) { helper.fail("Input can be extracted"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beamAndGrateRecipesMatchTheOriginal(GameTestHelper helper) {
        CraftingRecipe beam = (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "steel_beam")).orElseThrow(() -> new IllegalStateException("Missing steel_beam recipe"));
        TransientCraftingContainer grid = grid(helper);
        for (int i = 0; i < 3; i++) grid.setItem(i * 3, new ItemStack(HbmPort.INGOT_STEEL.get()));
        if (!beam.matches(grid, helper.getLevel()) || beam.assemble(grid, helper.getLevel().registryAccess()).getCount() != 8
                || !beam.assemble(grid, helper.getLevel().registryAccess()).is(SteelFurnaceRegistration.STEEL_BEAM_ITEM.get())) {
            helper.fail("Three steel ingots do not craft eight steel beams");
            return;
        }

        CraftingRecipe grate = (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "steel_grate")).orElseThrow(() -> new IllegalStateException("Missing steel_grate recipe"));
        grid = grid(helper);
        grid.setItem(0, new ItemStack(SteelFurnaceRegistration.STEEL_BEAM_ITEM.get()));
        grid.setItem(1, new ItemStack(SteelFurnaceRegistration.STEEL_BEAM_ITEM.get()));
        grid.setItem(3, new ItemStack(SteelFurnaceRegistration.STEEL_BEAM_ITEM.get()));
        grid.setItem(4, new ItemStack(SteelFurnaceRegistration.STEEL_BEAM_ITEM.get()));
        if (!grate.matches(grid, helper.getLevel()) || grate.assemble(grid, helper.getLevel().registryAccess()).getCount() != 4
                || !grate.assemble(grid, helper.getLevel().registryAccess()).is(SteelFurnaceRegistration.STEEL_GRATE_ITEM.get())) {
            helper.fail("Four steel beams do not craft four steel grates");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anvilConstructionRecipesMatchTheOriginal(GameTestHelper helper) {
        List<AnvilConstructionRecipe> recipes = AnvilRecipes.getConstruction();

        AnvilConstructionRecipe firebox = find(recipes, FireboxRegistration.FIREBOX_ITEM.get());
        if (firebox == null || firebox.tierLower != 2 || firebox.input.size() != 3) {
            helper.fail("Firebox construction recipe is missing, has the wrong tier or the wrong ingredient count");
            return;
        }
        requireIngredient(helper, firebox, new ItemStack(Items.FURNACE), 1, "vanilla furnace");
        requireIngredient(helper, firebox, new ItemStack(HbmPort.PLATE_STEEL.get()), 8, "steel plates");
        requireIngredient(helper, firebox, new ItemStack(HbmPort.INGOT_COPPER.get()), 8, "copper ingots");

        AnvilConstructionRecipe furnace = find(recipes, SteelFurnaceRegistration.STEEL_FURNACE_ITEM.get());
        if (furnace == null || furnace.tierLower != 2 || furnace.input.size() != 5) {
            helper.fail("Steel furnace construction recipe is missing, has the wrong tier or the wrong ingredient count");
            return;
        }
        requireIngredient(helper, furnace, new ItemStack(Items.STONE_BRICKS), 16, "stone bricks");
        requireIngredient(helper, furnace, new ItemStack(Items.IRON_INGOT), 4, "iron ingots");
        requireIngredient(helper, furnace, new ItemStack(HbmPort.PLATE_STEEL.get()), 16, "steel plates");
        requireIngredient(helper, furnace, new ItemStack(HbmPort.INGOT_COPPER.get()), 8, "copper ingots");
        requireIngredient(helper, furnace, new ItemStack(SteelFurnaceRegistration.STEEL_GRATE.get()), 16, "steel grates");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelFurnaceMenuKeepsOriginalSlots(GameTestHelper helper) {
        helper.setBlock(ANCHOR, SteelFurnaceRegistration.STEEL_FURNACE.get());
        SteelFurnaceEntity furnace = (SteelFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing steel furnace block entity"); return; }
        Player player = helper.makeMockPlayer();
        SteelFurnaceMenu menu = new SteelFurnaceMenu(0, player.getInventory(), furnace, furnace.data());
        if (menu.slots.size() != 42) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 42"); return; }

        int[][] expected = {{35, 17}, {35, 35}, {35, 53}, {125, 17}, {125, 35}, {125, 53}, {8, 84}, {8, 142}, {152, 142}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 6, 33, 41};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Slot " + indexes[i] + " is at the wrong position");
                return;
            }
        }
        if (!menu.getSlot(0).mayPlace(new ItemStack(Items.IRON_ORE)) || menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Input slot validation does not follow the smelting registry");
            return;
        }
        if (menu.getSlot(3).mayPlace(new ItemStack(Items.IRON_INGOT))) { helper.fail("Output slot accepted an item"); return; }
        furnace.progress[0] = 40000;
        furnace.progress[1] = 12345;
        furnace.bonus[2] = 75;
        furnace.heat = 100000;
        if (menu.progress(0) != 40000 || menu.progress(1) != 12345 || menu.bonus(2) != 75 || menu.heat() != 100000) {
            helper.fail("Menu data did not reconstruct values above the short range");
            return;
        }
        helper.succeed();
    }

    private static Setup setup(GameTestHelper helper) {
        BlockPos core = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, SteelFurnaceRegistration.STEEL_FURNACE.get());
        SteelFurnaceEntity furnace = (SteelFurnaceEntity) helper.getBlockEntity(ANCHOR);
        helper.setBlock(ANCHOR.below(), FireboxRegistration.FIREBOX.get());
        FireboxEntity source = (FireboxEntity) helper.getBlockEntity(ANCHOR.below());
        if (furnace == null || source == null) { helper.fail("Missing block entities"); return null; }
        return new Setup(core, furnace, source);
    }

    private static void tick(GameTestHelper helper, BlockPos pos, SteelFurnaceEntity furnace) {
        SteelFurnaceEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), furnace);
    }

    /** Keeps the heat constant (source and furnace equal -> diff 0) so burn is exactly (heat - 33333) / 10. */
    private static void tickAtHeat(GameTestHelper helper, Setup setup, int heat) {
        setup.furnace.heat = heat;
        setup.source.heatEnergy = heat;
        tick(helper, setup.core, setup.furnace);
    }

    private static AnvilConstructionRecipe find(List<AnvilConstructionRecipe> recipes, Item item) {
        for (AnvilConstructionRecipe recipe : recipes) {
            if (recipe.getDisplay().is(item)) return recipe;
        }
        return null;
    }

    private static void requireIngredient(GameTestHelper helper, AnvilConstructionRecipe recipe, ItemStack sample, int count, String name) {
        for (AnvilIngredient ingredient : recipe.input) {
            if (ingredient.stacksize == count && ingredient.matches(sample)) return;
        }
        helper.fail("Construction recipe is missing " + count + " x " + name);
    }

    private static TransientCraftingContainer grid(GameTestHelper helper) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        return new TransientCraftingContainer(menu, 3, 3);
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(SteelFurnaceRegistration.STEEL_FURNACE_ITEM.get()),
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

    private record Setup(BlockPos core, SteelFurnaceEntity furnace, FireboxEntity source) { }
}
