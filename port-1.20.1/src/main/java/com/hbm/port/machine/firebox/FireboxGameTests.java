package com.hbm.port.machine.firebox;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FireboxGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void placesCoreAndEightPartsForEveryFacing(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(ANCHOR);

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            BlockPos anchor = core.relative(facing);
            if (!((FireboxItem) FireboxRegistration.FIREBOX_ITEM.get()).place(placementContext(player, anchor)).consumesAction()) {
                helper.fail("Placement failed for facing " + facing);
                return;
            }

            BlockState state = helper.getLevel().getBlockState(core);
            if (!state.is(FireboxRegistration.FIREBOX.get()) || state.getValue(FireboxBlock.FACING) != facing) {
                helper.fail("Core missing or rotated wrong for facing " + facing);
                return;
            }

            int parts = 0;
            for (BlockPos pos : FireboxLayout.occupiedPositions(core)) {
                if (pos.equals(core)) continue;
                BlockState part = helper.getLevel().getBlockState(pos);
                if (!part.is(FireboxRegistration.FIREBOX_PART.get()) || !FireboxPartBlock.core(pos, part).equals(core)) {
                    helper.fail("Part missing or pointing at another core for facing " + facing);
                    return;
                }
                parts++;
            }
            if (parts != 8) { helper.fail("Expected 8 parts for facing " + facing + " but found " + parts); return; }

            FireboxBlock.dismantle(helper.getLevel(), core, false);
            for (BlockPos pos : FireboxLayout.occupiedPositions(core)) helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        BlockPos blocked = core.relative(Direction.WEST);
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.STONE.defaultBlockState());
        player.setYRot(yawFor(Direction.SOUTH));
        player.setYHeadRot(yawFor(Direction.SOUTH));
        if (((FireboxItem) FireboxRegistration.FIREBOX_ITEM.get()).updatePlacementContext(placementContext(player, core.relative(Direction.SOUTH))) != null) {
            helper.fail("Placement accepted an obstructed volume");
            return;
        }
        helper.getLevel().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void burningCoalStoresExactHeat(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, FireboxRegistration.FIREBOX.get());
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(ANCHOR);
        if (firebox == null) { helper.fail("Missing firebox block entity"); return; }
        firebox.setItem(FireboxEntity.SLOT_FUEL_A, new ItemStack(Items.COAL));

        tick(helper, pos, firebox);
        if (firebox.burnTime != 2000 || firebox.maxBurnTime != 2000 || firebox.burnHeat != 200 || firebox.heatEnergy != 200 || !firebox.wasOn) {
            helper.fail("First tick did not load coal and produce 200HU");
            return;
        }
        if (!firebox.getItem(FireboxEntity.SLOT_FUEL_A).isEmpty()) { helper.fail("Coal was not consumed when loading"); return; }

        for (int i = 0; i < 99; i++) tick(helper, pos, firebox);
        if (firebox.burnTime != 1901 || firebox.heatEnergy != 20000) {
            helper.fail("Heat after 100 ticks is not 20000 or burn time is not 1901");
            return;
        }

        for (int i = 0; i < 400; i++) tick(helper, pos, firebox);
        if (firebox.heatEnergy != FireboxEntity.MAX_HEAT || firebox.burnTime != 1501) {
            helper.fail("Heat did not cap at 100000 after 500 ticks");
            return;
        }

        for (int i = 0; i < 20; i++) tick(helper, pos, firebox);
        if (firebox.heatEnergy != FireboxEntity.MAX_HEAT || firebox.burnTime != 1501) {
            helper.fail("Burn time kept draining while the firebox was full");
            return;
        }
        if (!helper.getLevel().getBlockState(pos).getValue(FireboxBlock.LIT)) { helper.fail("Lit blockstate was not set"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void secondFuelSlotOnlyLoadsWhenTheBufferIsEmpty(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, FireboxRegistration.FIREBOX.get());
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(ANCHOR);
        if (firebox == null) { helper.fail("Missing firebox block entity"); return; }
        firebox.setItem(FireboxEntity.SLOT_FUEL_A, new ItemStack(Items.COAL));
        firebox.setItem(FireboxEntity.SLOT_FUEL_B, new ItemStack(Items.COAL));

        tick(helper, pos, firebox);
        if (firebox.burnTime != 2000 || !firebox.getItem(FireboxEntity.SLOT_FUEL_B).is(Items.COAL)) {
            helper.fail("Second fuel slot was consumed while the buffer was full");
            return;
        }
        for (int i = 0; i < 5; i++) tick(helper, pos, firebox);
        if (firebox.burnTime != 1995 || !firebox.getItem(FireboxEntity.SLOT_FUEL_B).is(Items.COAL)) {
            helper.fail("Second fuel slot was consumed during normal burning");
            return;
        }

        firebox.burnTime = 1;
        tick(helper, pos, firebox);
        if (firebox.burnTime != 0) { helper.fail("Last burn tick did not drain the buffer"); return; }
        tick(helper, pos, firebox);
        if (firebox.burnTime != 2000 || !firebox.getItem(FireboxEntity.SLOT_FUEL_B).isEmpty()) {
            helper.fail("Second fuel slot was not loaded after the buffer emptied");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heatSourceClampsAtZero(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, FireboxRegistration.FIREBOX.get());
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(ANCHOR);
        if (firebox == null) { helper.fail("Missing firebox block entity"); return; }

        firebox.heatEnergy = 500;
        if (firebox.getHeatStored() != 500) { helper.fail("getHeatStored does not return the stored heat"); return; }
        firebox.useUpHeat(200);
        if (firebox.getHeatStored() != 300) { helper.fail("useUpHeat did not subtract heat"); return; }
        firebox.useUpHeat(1000);
        if (firebox.getHeatStored() != 0) { helper.fail("useUpHeat did not clamp at zero"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fireboxMenuKeepsOriginalSlots(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, FireboxRegistration.FIREBOX.get());
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(ANCHOR);
        if (firebox == null) { helper.fail("Missing firebox block entity"); return; }
        Player player = helper.makeMockPlayer();
        FireboxMenu menu = new FireboxMenu(0, player.getInventory(), firebox, firebox.data());

        if (menu.slots.size() != 38) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 38"); return; }
        int[][] expected = {{44, 27}, {62, 27}, {8, 86}, {8, 144}, {152, 144}};
        int[] indexes = {0, 1, 2, 29, 37};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Slot " + indexes[i] + " is at the wrong position");
                return;
            }
        }
        if (!menu.getSlot(0).mayPlace(new ItemStack(Items.COAL)) || menu.getSlot(1).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("Fuel slot validation does not follow the burn module");
            return;
        }
        if (firebox.playersUsing() != 1) { helper.fail("Opening the menu did not increment playersUsing"); return; }
        firebox.heatEnergy = 100000;
        firebox.burnTime = 4321;
        firebox.maxBurnTime = 5000;
        if (menu.heat() != 100000 || menu.burnTime() != 4321 || menu.maxBurnTime() != 5000) {
            helper.fail("Menu data did not reconstruct values above the short range");
            return;
        }
        menu.removed(player);
        if (firebox.playersUsing() != 0) { helper.fail("Closing the menu did not decrement playersUsing"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadRestoresBurnState(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        helper.setBlock(ANCHOR, FireboxRegistration.FIREBOX.get());
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(ANCHOR);
        if (firebox == null) { helper.fail("Missing firebox block entity"); return; }
        firebox.setItem(FireboxEntity.SLOT_FUEL_A, new ItemStack(Items.COAL, 2));
        for (int i = 0; i < 10; i++) tick(helper, pos, firebox);

        CompoundTag tag = firebox.saveWithFullMetadata();
        FireboxEntity restored = new FireboxEntity(pos, helper.getLevel().getBlockState(pos));
        restored.load(tag);
        if (restored.heatEnergy != firebox.heatEnergy || restored.burnTime != firebox.burnTime
                || restored.maxBurnTime != firebox.maxBurnTime || restored.burnHeat != firebox.burnHeat
                || !restored.getItem(FireboxEntity.SLOT_FUEL_A).is(Items.COAL)) {
            helper.fail("Burn state did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    private static void tick(GameTestHelper helper, BlockPos pos, FireboxEntity firebox) {
        FireboxEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), firebox);
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(FireboxRegistration.FIREBOX_ITEM.get()),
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
