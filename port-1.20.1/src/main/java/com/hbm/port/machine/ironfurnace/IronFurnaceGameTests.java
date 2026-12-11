package com.hbm.port.machine.ironfurnace;

import com.hbm.port.HbmPort;
import com.hbm.port.module.ModuleBurnTime;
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
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class IronFurnaceGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void placesCoreAndSevenPartsForEveryFacing(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos anchor = helper.absolutePos(ANCHOR);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            BlockPlaceContext context = placementContext(player, anchor);
            BlockPlaceContext updated = ((IronFurnaceItem) IronFurnaceRegistration.IRON_FURNACE_ITEM.get()).updatePlacementContext(context);
            if (updated == null) { helper.fail("Placement refused for facing " + facing); return; }
            ((IronFurnaceItem) IronFurnaceRegistration.IRON_FURNACE_ITEM.get()).place(updated);

            BlockState state = helper.getLevel().getBlockState(anchor);
            if (!state.is(IronFurnaceRegistration.IRON_FURNACE.get()) || state.getValue(IronFurnaceBlock.FACING) != facing) {
                helper.fail("Core missing or rotated wrong for facing " + facing);
                return;
            }
            int parts = 0;
            for (BlockPos pos : IronFurnaceLayout.occupiedPositions(anchor, facing)) {
                if (pos.equals(anchor)) continue;
                BlockState part = helper.getLevel().getBlockState(pos);
                if (!part.is(IronFurnaceRegistration.IRON_FURNACE_PART.get()) || !IronFurnacePartBlock.core(pos, part).equals(anchor)) {
                    helper.fail("Part missing or pointing at another core for facing " + facing);
                    return;
                }
                parts++;
            }
            if (parts != 7) { helper.fail("Expected 7 parts for facing " + facing + " but found " + parts); return; }
            IronFurnaceBlock.dismantle(helper.getLevel(), anchor, facing, true);
            for (BlockPos pos : IronFurnaceLayout.occupiedPositions(anchor, facing)) helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        BlockPos blocked = anchor.relative(Direction.NORTH).above(1);
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
        BlockPlaceContext refused = ((IronFurnaceItem) IronFurnaceRegistration.IRON_FURNACE_ITEM.get()).updatePlacementContext(placementContext(player, anchor));
        if (refused != null) { helper.fail("Placement accepted an obstructed volume"); return; }
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlots(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, IronFurnaceRegistration.IRON_FURNACE.get());
        IronFurnaceEntity furnace = (IronFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing iron furnace block entity"); return; }
        Player player = helper.makeMockPlayer();
        IronFurnaceMenu menu = new IronFurnaceMenu(0, player.getInventory(), furnace, new SimpleContainerData(4));
        if (menu.slots.size() != 41) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 41"); return; }
        int[][] expected = {{53, 17}, {53, 53}, {71, 53}, {125, 35}, {17, 35}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(i).x != expected[i][0] || menu.getSlot(i).y != expected[i][1]) {
                helper.fail("Slot " + i + " is at the wrong position");
                return;
            }
        }
        if (menu.getSlot(5).x != 8 || menu.getSlot(5).y != 84 || menu.getSlot(32).x != 8 || menu.getSlot(32).y != 142) {
            helper.fail("Player inventory slots are misplaced");
            return;
        }
        if (menu.getSlot(3).mayPlace(new ItemStack(Items.IRON_INGOT)) || menu.getSlot(4).mayPlace(new ItemStack(Items.IRON_INGOT))) {
            helper.fail("Output or upgrade slot accepted an item");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coalSmeltsInExactly160Ticks(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, IronFurnaceRegistration.IRON_FURNACE.get());
        IronFurnaceEntity furnace = (IronFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing iron furnace block entity"); return; }
        furnace.setItem(IronFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));
        furnace.setItem(IronFurnaceEntity.SLOT_FUEL_A, new ItemStack(Items.COAL));

        for (int i = 0; i < 159; i++) tick(helper, pos, furnace);
        if (!furnace.getItem(IronFurnaceEntity.SLOT_OUTPUT).isEmpty() || furnace.progress() != 159) {
            helper.fail("Furnace finished early or lost progress at tick 159");
            return;
        }
        tick(helper, pos, furnace);
        ItemStack output = furnace.getItem(IronFurnaceEntity.SLOT_OUTPUT);
        if (!output.is(Items.IRON_INGOT) || output.getCount() != 1 || furnace.progress() != 0) {
            helper.fail("Coal did not smelt an iron ingot in exactly 160 ticks");
            return;
        }
        if (!furnace.getItem(IronFurnaceEntity.SLOT_INPUT).isEmpty() || furnace.maxBurnTime() != 2000 || furnace.burnTime() != 1840) {
            helper.fail("Input consumption or coal burn time is incorrect");
            return;
        }
        if (!helper.getLevel().getBlockState(pos).getValue(IronFurnaceBlock.LIT)) {
            helper.fail("Lit blockstate was not updated while smelting");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelIsNotBurnedWhileIdle(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, IronFurnaceRegistration.IRON_FURNACE.get());
        IronFurnaceEntity furnace = (IronFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing iron furnace block entity"); return; }
        furnace.setItem(IronFurnaceEntity.SLOT_FUEL_A, new ItemStack(Items.COAL));

        tick(helper, pos, furnace);
        if (furnace.burnTime() != 2000 || furnace.progress() != 0) { helper.fail("Fuel was not loaded into the burn buffer"); return; }
        for (int i = 0; i < 100; i++) tick(helper, pos, furnace);
        if (furnace.burnTime() != 2000 || furnace.progress() != 0 || helper.getLevel().getBlockState(pos).getValue(IronFurnaceBlock.LIT)) {
            helper.fail("Furnace burned fuel while idle");
            return;
        }
        furnace.setItem(IronFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));
        for (int i = 0; i < 5; i++) tick(helper, pos, furnace);
        if (furnace.burnTime() != 1995) { helper.fail("Burn buffer did not drain one tick per smelt"); return; }
        furnace.setItem(IronFurnaceEntity.SLOT_INPUT, ItemStack.EMPTY);
        for (int i = 0; i < 20; i++) tick(helper, pos, furnace);
        if (furnace.burnTime() != 1995 || furnace.progress() != 0) {
            helper.fail("Removing the input did not stop fuel consumption");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelCategoryMultipliersMatchTheOriginal(GameTestHelper helper) {
        ModuleBurnTime module = IronFurnaceEntity.createBurnModule();
        if (module.getBurnTime(new ItemStack(Items.COAL)) != 2000) { helper.fail("Coal multiplier is not 1.25"); return; }
        if (module.getBurnTime(new ItemStack(HbmPort.LIGNITE.get())) != 1500) { helper.fail("Lignite multiplier is not 1.25"); return; }
        if (module.getBurnTime(new ItemStack(HbmPort.POWDER_COAL.get())) != 2000) { helper.fail("Coal dust is not treated as coal"); return; }
        if (module.getBurnTime(new ItemStack(Items.CHARCOAL)) != 1600) { helper.fail("Charcoal received the coal bonus"); return; }
        if (module.getMod(ModuleBurnTime.COKE) != 1.5) { helper.fail("Coke multiplier is not 1.5"); return; }
        if (module.getMod(ModuleBurnTime.SOLID) != 2 || module.getMod(ModuleBurnTime.ROCKET) != 2 || module.getMod(ModuleBurnTime.BALEFIRE) != 2) {
            helper.fail("Solid fuel, rocket fuel or balefire multiplier is wrong");
            return;
        }
        if (module.getTimeDesc().isEmpty()) { helper.fail("Burn time bonus description is empty"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadRestoresBurnAndProgress(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, IronFurnaceRegistration.IRON_FURNACE.get());
        IronFurnaceEntity furnace = (IronFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing iron furnace block entity"); return; }
        furnace.setItem(IronFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE, 2));
        furnace.setItem(IronFurnaceEntity.SLOT_FUEL_A, new ItemStack(Items.COAL));
        for (int i = 0; i < 10; i++) tick(helper, pos, furnace);

        CompoundTag tag = furnace.saveWithFullMetadata();
        IronFurnaceEntity restored = new IronFurnaceEntity(pos, helper.getLevel().getBlockState(pos));
        restored.load(tag);
        if (restored.burnTime() != furnace.burnTime() || restored.maxBurnTime() != furnace.maxBurnTime()
                || restored.progress() != furnace.progress() || !restored.getItem(IronFurnaceEntity.SLOT_INPUT).is(Items.IRON_ORE)) {
            helper.fail("Burn time or progress did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void breakingOnePartDismantlesEverythingAndDropsOneCore(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        BlockPos core = helper.absolutePos(ANCHOR);
        ((IronFurnaceItem) IronFurnaceRegistration.IRON_FURNACE_ITEM.get()).place(placementContext(player, core));
        if (!helper.getLevel().getBlockState(core).is(IronFurnaceRegistration.IRON_FURNACE.get())) {
            helper.fail("Setup failed to place the iron furnace");
            return;
        }
        BlockPos part = core.relative(Direction.NORTH).above(1);
        helper.getLevel().destroyBlock(part, false);

        for (BlockPos pos : IronFurnaceLayout.occupiedPositions(core, Direction.SOUTH)) {
            if (!helper.getLevel().getBlockState(pos).isAir()) { helper.fail("Structure survived the removal of a part"); return; }
        }
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(4),
                entity -> entity.getItem().is(IronFurnaceRegistration.IRON_FURNACE_ITEM.get()));
        int count = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        if (drops.size() != 1 || count != 1) { helper.fail("Expected exactly one iron furnace drop, got " + drops.size() + " stacks / " + count + " items"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sidedAutomationFollowsTheOriginalRules(GameTestHelper helper) {
        helper.setBlock(ANCHOR, IronFurnaceRegistration.IRON_FURNACE.get());
        IronFurnaceEntity furnace = (IronFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing iron furnace block entity"); return; }
        if (!Arrays.equals(furnace.getSlotsForFace(Direction.UP), new int[]{0, 1, 2, 3})
                || !Arrays.equals(furnace.getSlotsForFace(Direction.DOWN), new int[]{0, 1, 2, 3})) {
            helper.fail("Accessible slots are not {0,1,2,3} on every side");
            return;
        }
        if (!furnace.canPlaceItemThroughFace(0, new ItemStack(Items.IRON_ORE), Direction.UP)) { helper.fail("Input rejected a smeltable item"); return; }
        if (furnace.canPlaceItemThroughFace(0, new ItemStack(Items.DIRT), Direction.UP)) { helper.fail("Input accepted a non-smeltable item"); return; }
        if (!furnace.canPlaceItemThroughFace(1, new ItemStack(Items.COAL), Direction.NORTH)) { helper.fail("Fuel slot rejected coal"); return; }
        if (furnace.canPlaceItemThroughFace(2, new ItemStack(Items.DIRT), Direction.NORTH)) { helper.fail("Second fuel slot accepted a non-fuel"); return; }
        if (furnace.canPlaceItemThroughFace(3, new ItemStack(Items.IRON_INGOT), Direction.DOWN)) { helper.fail("Output slot can be filled"); return; }
        if (furnace.canPlaceItemThroughFace(4, new ItemStack(Items.COAL), Direction.DOWN)) { helper.fail("Upgrade slot can be filled"); return; }
        if (!furnace.canTakeItemThroughFace(3, new ItemStack(Items.IRON_INGOT), Direction.DOWN)) { helper.fail("Output cannot be extracted"); return; }
        if (furnace.canTakeItemThroughFace(0, new ItemStack(Items.IRON_ORE), Direction.DOWN)
                || furnace.canTakeItemThroughFace(1, new ItemStack(Items.COAL), Direction.DOWN)) {
            helper.fail("Input or fuel can be extracted");
            return;
        }
        var handler = furnace.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(IllegalStateException::new);
        if (handler.insertItem(0, new ItemStack(Items.DIRT), false).getCount() != 1) { helper.fail("Item handler bypassed the slot rule"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void craftingRecipeMatchesTheOriginal(GameTestHelper helper) {
        CraftingRecipe recipe = (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", "furnace_iron")).orElseThrow(() -> new IllegalStateException("Missing furnace_iron recipe"));
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < 3; i++) grid.setItem(i, new ItemStack(Items.IRON_INGOT));
        grid.setItem(3, new ItemStack(Items.IRON_INGOT));
        grid.setItem(4, new ItemStack(Items.FURNACE));
        grid.setItem(5, new ItemStack(Items.IRON_INGOT));
        for (int i = 6; i < 9; i++) grid.setItem(i, new ItemStack(Items.STONE_BRICKS));
        if (!recipe.matches(grid, helper.getLevel())) { helper.fail("Iron furnace recipe does not match III / IFI / BBB"); return; }
        ItemStack result = recipe.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(IronFurnaceRegistration.IRON_FURNACE_ITEM.get()) || result.getCount() != 1) { helper.fail("Iron furnace recipe result is wrong"); return; }
        grid.setItem(8, new ItemStack(Items.STONE));
        if (recipe.matches(grid, helper.getLevel())) { helper.fail("Iron furnace recipe accepted the wrong bottom row"); return; }
        helper.succeed();
    }

    private static void tick(GameTestHelper helper, BlockPos pos, IronFurnaceEntity furnace) {
        IronFurnaceEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), furnace);
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(IronFurnaceRegistration.IRON_FURNACE_ITEM.get()),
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
}
