package com.hbm.port.block.conveyor;

import com.hbm.port.HbmPort;
import com.hbm.port.material.tool.special.SpecialToolRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the conveyor slice: the original ids and values, the exact movement speeds,
 * the double/triple lanes, the dropped item pickup, the enterable-block insertion, the chute and
 * lift behaviour, the bend routing, the screwdriver rotations and conversions, the NBT tag and the
 * drops.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ConveyorGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    /** The belts are built in open sky so no neighbouring test structure can obstruct them. */
    private static final int SKY_Y = 250;
    private static final double EPSILON = 1.0E-9D;

    @GameTest(template = "empty")
    public static void conveyorFamilyIsRegistered(GameTestHelper helper) {
        if (!checkBlock(helper, "conveyor", ConveyorRegistration.CONVEYOR.get())) return;
        if (!checkBlock(helper, "conveyor_express", ConveyorRegistration.CONVEYOR_EXPRESS.get())) return;
        if (!checkBlock(helper, "conveyor_double", ConveyorRegistration.CONVEYOR_DOUBLE.get())) return;
        if (!checkBlock(helper, "conveyor_triple", ConveyorRegistration.CONVEYOR_TRIPLE.get())) return;
        if (!checkBlock(helper, "conveyor_chute", ConveyorRegistration.CONVEYOR_CHUTE.get())) return;
        if (!checkBlock(helper, "conveyor_lift", ConveyorRegistration.CONVEYOR_LIFT.get())) return;

        if (!BuiltInRegistries.ENTITY_TYPE.getKey(ConveyorRegistration.MOVING_ITEM.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "entity_c_item"))) {
            helper.fail("The moving item entity id changed"); return;
        }
        EntityType<?> type = ConveyorRegistration.MOVING_ITEM.get();
        if (type.getDimensions().width != 0.375F || type.getDimensions().height != 0.375F) {
            helper.fail("The moving item size changed"); return;
        }

        if (ConveyorKind.REGULAR.speedMultiplier != 1.0D || ConveyorKind.EXPRESS.speedMultiplier != 3.0D
                || ConveyorKind.DOUBLE.speedMultiplier != 1.0D || ConveyorKind.TRIPLE.speedMultiplier != 1.0D) {
            helper.fail("A belt speed multiplier changed"); return;
        }
        if (!ConveyorKind.REGULAR.snakesAndLadders || ConveyorKind.EXPRESS.snakesAndLadders
                || ConveyorKind.DOUBLE.snakesAndLadders || ConveyorKind.TRIPLE.snakesAndLadders) {
            helper.fail("The snakes-and-ladders flags changed"); return;
        }
        if (ConveyorKind.REGULAR.wandMeta != 0 || ConveyorKind.EXPRESS.wandMeta != 1
                || ConveyorKind.DOUBLE.wandMeta != 2 || ConveyorKind.TRIPLE.wandMeta != 3) {
            helper.fail("The wand metadata mapping changed"); return;
        }
        if (EntityMovingItem.MOVE_SPEED != 0.0625D || EntityMovingItem.CRAM_MAX != 25
                || !EntityMovingItem.CRAM_EXPLODE) {
            helper.fail("The moving item constants changed"); return;
        }
        if (ConveyorRegistration.CONVEYOR.get().defaultBlockState().getProperties().size() != 2
                || ConveyorRegistration.CONVEYOR_CHUTE.get().defaultBlockState().getProperties().size() != 1
                || ConveyorRegistration.CONVEYOR_LIFT.get().defaultBlockState().getProperties().size() != 1) {
            helper.fail("The block state properties changed (12 belt states, 4 chute, 4 lift)"); return;
        }
        if (ConveyorRegistration.CONVEYOR.get().defaultBlockState().getProperties().stream()
                .noneMatch(property -> property == BendableConveyorBlock.CURVE)) {
            helper.fail("The belt is missing its curve property"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beltsMoveItemsAtTheOriginalSpeed(GameTestHelper helper) {
        if (!speedRun(helper, ConveyorKind.REGULAR)) return;
        if (!speedRun(helper, ConveyorKind.EXPRESS)) return;
        if (!speedRun(helper, ConveyorKind.DOUBLE)) return;
        if (!speedRun(helper, ConveyorKind.TRIPLE)) return;
        helper.succeed();
    }

    private static boolean speedRun(GameTestHelper helper, ConveyorKind kind) {
        BlockPos start = base(helper);
        clear(helper, start, 4);

        Block block = belt(kind);
        for (int i = 0; i < 6; i++) {
            helper.getLevel().setBlockAndUpdate(start.south(i),
                    block.defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.NORTH));
        }

        EntityMovingItem item = movingItem(helper, start.getX() + (kind == ConveyorKind.DOUBLE ? 0.25D : 0.5D),
                start.getY() + 0.25D, start.getZ() + 0.5D, new ItemStack(Items.STONE));
        double laneX = item.getX();
        double z0 = item.getZ();

        for (int tick = 1; tick <= 5; tick++) {
            item.tick();
            if (Math.abs(item.getZ() - z0) > EPSILON) {
                helper.fail(kind + ": the item moved before the five tick warmup"); return false;
            }
        }
        if (item.conveyorTicks() != 5) {
            helper.fail(kind + ": the warmup counter is " + item.conveyorTicks()); return false;
        }

        double perTick = 0.0625D * kind.speedMultiplier;
        for (int tick = 1; tick <= 6; tick++) {
            double expected = z0 + perTick * tick;
            item.tick();
            if (Math.abs(item.getZ() - expected) > EPSILON) {
                helper.fail(kind + ": after " + tick + " moving ticks z is " + item.getZ()
                        + " instead of " + expected); return false;
            }
        }
        if (Math.abs(item.getY() - (start.getY() + 0.25D)) > EPSILON
                || Math.abs(item.getX() - laneX) > EPSILON) {
            helper.fail(kind + ": the belt line drifted"); return false;
        }
        return true;
    }

    @GameTest(template = "empty")
    public static void doubleAndTripleBeltsUseTheOriginalLanes(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 4);

        BlockState doubleBelt = ConveyorRegistration.CONVEYOR_DOUBLE.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(pos, doubleBelt);
        ConveyorBlockBase doubleBlock = (ConveyorBlockBase) doubleBelt.getBlock();
        double middle = pos.getX() + 0.5D;
        if (!near(doubleBlock.getClosestSnappingPosition(helper.getLevel(), pos,
                new Vec3(pos.getX() + 0.35D, pos.getY() + 0.25D, pos.getZ() + 0.5D)).x, pos.getX() + 0.25D)) {
            helper.fail("The double belt did not snap the left lane to 0.25"); return;
        }
        if (!near(doubleBlock.getClosestSnappingPosition(helper.getLevel(), pos,
                new Vec3(pos.getX() + 0.65D, pos.getY() + 0.25D, pos.getZ() + 0.5D)).x, pos.getX() + 0.75D)) {
            helper.fail("The double belt did not snap the right lane to 0.75"); return;
        }
        if (!near(doubleBlock.getClosestSnappingPosition(helper.getLevel(), pos,
                new Vec3(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D)).x, middle - 0.25D)) {
            helper.fail("The double belt did not treat an exact centre as the left lane"); return;
        }

        BlockState tripleBelt = ConveyorRegistration.CONVEYOR_TRIPLE.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(pos, tripleBelt);
        ConveyorBlockBase tripleBlock = (ConveyorBlockBase) tripleBelt.getBlock();
        if (!near(tripleBlock.getClosestSnappingPosition(helper.getLevel(), pos,
                new Vec3(pos.getX() + 0.1D, pos.getY() + 0.25D, pos.getZ() + 0.5D)).x, pos.getX() + 0.1875D)
                || !near(tripleBlock.getClosestSnappingPosition(helper.getLevel(), pos,
                new Vec3(pos.getX() + 0.9D, pos.getY() + 0.25D, pos.getZ() + 0.5D)).x, pos.getX() + 0.8125D)
                || !near(tripleBlock.getClosestSnappingPosition(helper.getLevel(), pos,
                new Vec3(pos.getX() + 0.4D, pos.getY() + 0.25D, pos.getZ() + 0.5D)).x, middle)) {
            helper.fail("The triple belt lanes changed"); return;
        }

        if (!near(tripleBlock.getClosestSnappingPosition(helper.getLevel(), pos,
                new Vec3(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.1D)).z, pos.getZ() + 0.1D)
                || !near(doubleBlock.getClosestSnappingPosition(helper.getLevel(), pos,
                new Vec3(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.1D)).z, pos.getZ() + 0.1D)) {
            helper.fail("The lane belts stopped following the item along the belt"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beltsPickUpDroppedItems(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 4);
        BlockState state = ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(pos, state);
        Block belt = state.getBlock();

        ItemEntity young = new ItemEntity(helper.getLevel(), pos.getX() + 0.5D, pos.getY() + 0.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE, 3));
        belt.entityInside(state, helper.getLevel(), pos, young);
        if (young.isRemoved() || !helper.getLevel().getEntitiesOfClass(EntityMovingItem.class,
                new AABB(pos).inflate(2.0D)).isEmpty()) {
            helper.fail("A fresh dropped item was converted before ten ticks"); return;
        }

        /* ServerLevel bumps tickCount for every entity it ticks; the belt accepts only values above ten. */
        ItemEntity old = new ItemEntity(helper.getLevel(), pos.getX() + 0.5D, pos.getY() + 0.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE, 3));
        old.tickCount = 10;
        belt.entityInside(state, helper.getLevel(), pos, old);
        if (old.isRemoved()) { helper.fail("An item of exactly ten ticks was consumed"); return; }
        old.tickCount = 11;
        belt.entityInside(state, helper.getLevel(), pos, old);

        if (!old.isRemoved()) { helper.fail("The dropped item was not consumed by the belt"); return; }
        List<EntityMovingItem> items = helper.getLevel().getEntitiesOfClass(EntityMovingItem.class,
                new AABB(pos).inflate(2.0D));
        if (items.size() != 1) {
            helper.fail("Expected one moving item, found " + items.size()); return;
        }
        EntityMovingItem moving = items.get(0);
        if (!moving.getItemStack().is(Items.STONE) || moving.getItemStack().getCount() != 3) {
            helper.fail("The moving item lost its stack"); return;
        }
        if (!near(moving.getX(), pos.getX() + 0.5D) || !near(moving.getY(), pos.getY() + 0.25D)
                || !near(moving.getZ(), pos.getZ() + 0.5D)) {
            helper.fail("The moving item was not snapped onto the belt line"); return;
        }
        moving.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itemsAreInsertedIntoInventories(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);

        helper.getLevel().setBlockAndUpdate(pos, ConveyorRegistration.TEST_ENTERABLE.get()
                .defaultBlockState().setValue(ConveyorTestEnterableBlock.FACING, Direction.WEST));
        helper.getLevel().setBlockAndUpdate(pos.east(), Blocks.CHEST.defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(pos.east()) instanceof ChestBlockEntity chest)) {
            helper.fail("The test chest has no block entity"); return;
        }
        ConveyorTestEnterableBlock enterable = (ConveyorTestEnterableBlock) ConveyorRegistration.TEST_ENTERABLE.get();

        EntityMovingItem accepted = movingItem(helper, pos.getX() + 0.5D, pos.getY() + 0.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE, 2));
        accepted.enterBlock(enterable, pos, Direction.WEST);
        if (!accepted.isRemoved() || chest.getItem(0).getCount() != 2 || !chest.getItem(0).is(Items.STONE)) {
            helper.fail("The enterable block did not receive the item from its input side"); return;
        }

        EntityMovingItem rejected = movingItem(helper, pos.getX() + 0.5D, pos.getY() + 0.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE));
        rejected.enterBlock(enterable, pos, Direction.EAST);
        if (rejected.isRemoved() || chest.getItem(0).getCount() != 2) {
            helper.fail("The enterable block accepted an item from the wrong side"); return;
        }

        /* End to end: two belts push the item east into the enterable block. */
        for (int i = 1; i <= 2; i++) {
            helper.getLevel().setBlockAndUpdate(pos.west(i), ConveyorRegistration.CONVEYOR.get()
                    .defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.WEST));
        }
        EntityMovingItem travelling = movingItem(helper, pos.getX() - 1.5D, pos.getY() + 0.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE));
        for (int i = 0; i < 30; i++) travelling.tick();

        if (!travelling.isRemoved()) { helper.fail("The item never entered the inventory block"); return; }
        if (chest.getItem(0).getCount() != 3 || !chest.getItem(0).is(Items.STONE)) {
            helper.fail("The travelling item was not inserted into the chest, slot has "
                    + chest.getItem(0).getCount()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chuteDescendsAtTheOriginalSpeeds(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);

        ConveyorBlockBase chuteBlock = (ConveyorBlockBase) ConveyorRegistration.CONVEYOR_CHUTE.get();
        BlockState state = chuteBlock.defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.NORTH);
        BlockState belt = ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH);

        helper.getLevel().setBlockAndUpdate(pos.below(), belt);
        helper.getLevel().setBlockAndUpdate(pos, state);
        EntityMovingItem item = movingItem(helper, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE));
        for (int i = 0; i < 6; i++) item.tick();
        if (!near(item.getY(), pos.getY() + 0.5D - 0.3125D)) {
            helper.fail("A chute above a belt did not move the item down at 5x, y=" + item.getY()); return;
        }
        if (!near(item.getX(), pos.getX() + 0.5D) || !near(item.getZ(), pos.getZ() + 0.5D)) {
            helper.fail("The chute did not keep the item on its centre line"); return;
        }

        helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(pos, state);
        EntityMovingItem falling = movingItem(helper, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE));
        for (int i = 0; i < 6; i++) falling.tick();
        if (!near(falling.getY(), pos.getY() + 0.5D - 0.1875D)) {
            helper.fail("A chute under a falling item did not move it down at 3x, y=" + falling.getY()); return;
        }

        helper.getLevel().setBlockAndUpdate(pos, state);
        EntityMovingItem bottom = movingItem(helper, pos.getX() + 0.5D, pos.getY() + 0.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE));
        for (int i = 0; i < 6; i++) bottom.tick();
        if (!near(bottom.getZ(), pos.getZ() + 0.5D + 0.0625D) || !near(bottom.getY(), pos.getY() + 0.25D)) {
            helper.fail("A bottom chute did not act like a regular belt, z=" + bottom.getZ()); return;
        }

        if (chuteBlock.getInputDirection(state) != Direction.UP
                || chuteBlock.getOutputDirection(state) != Direction.DOWN) {
            helper.fail("The chute input/output directions changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void liftAscendsAndEjectsAtTheTop(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());

        ConveyorBlockBase liftBlock = (ConveyorBlockBase) ConveyorRegistration.CONVEYOR_LIFT.get();
        BlockState lower = liftBlock.defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.NORTH);
        BlockState upper = lower;
        helper.getLevel().setBlockAndUpdate(pos, lower);
        helper.getLevel().setBlockAndUpdate(pos.above(), upper);

        EntityMovingItem rising = movingItem(helper, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE));
        for (int i = 0; i < 6; i++) rising.tick();
        if (!near(rising.getY(), pos.getY() + 0.5D + 0.0625D)) {
            helper.fail("The lift did not move the item up at 0.0625, y=" + rising.getY()); return;
        }

        EntityMovingItem ejecting = movingItem(helper, pos.getX() + 0.5D, pos.getY() + 1.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE));
        for (int i = 0; i < 6; i++) ejecting.tick();
        if (!near(ejecting.getZ(), pos.getZ() + 0.5D + 0.0625D) || !near(ejecting.getY(), pos.getY() + 1.25D)) {
            helper.fail("The lift top did not eject the item along its facing, z=" + ejecting.getZ()); return;
        }

        if (!sameBox(upper.getCollisionShape(helper.getLevel(), pos.above()), 0.5D)
                || !sameBox(lower.getCollisionShape(helper.getLevel(), pos), 1.0D)) {
            helper.fail("The lift collision boxes changed"); return;
        }
        if (liftBlock.getInputDirection(lower) != Direction.DOWN
                || liftBlock.getOutputDirection(lower) != Direction.UP) {
            helper.fail("The lift input/output directions changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bendableBeltsRouteTheOriginalWay(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        ConveyorBlockBase belt = (ConveyorBlockBase) ConveyorRegistration.CONVEYOR.get();

        BlockState straight = belt.defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.NORTH)
                .setValue(BendableConveyorBlock.CURVE, ConveyorCurve.STRAIGHT);
        BlockState left = straight.setValue(BendableConveyorBlock.CURVE, ConveyorCurve.LEFT);
        BlockState right = straight.setValue(BendableConveyorBlock.CURVE, ConveyorCurve.RIGHT);

        if (belt.getOutputDirection(straight) != Direction.SOUTH) {
            helper.fail("The straight belt output changed"); return;
        }
        if (belt.getOutputDirection(left) != Direction.EAST || belt.getOutputDirection(right) != Direction.WEST) {
            helper.fail("The curve outputs changed"); return;
        }

        // Keep the entry point well inside the straight side (dX + dZ = 0.55 < 1.0); the old 0.1
        // offset sat exactly on the 1.0 boundary where double rounding depends on the origin.
        Vec3 entry = new Vec3(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.05D);
        // Clearly past the 1.0 corner threshold (0.1 + 0.95 = 1.05); 0.9/0.9 sat exactly on it.
        Vec3 farCorner = new Vec3(pos.getX() + 0.9D, pos.getY() + 0.25D, pos.getZ() + 0.95D);

        helper.getLevel().setBlockAndUpdate(pos, left);
        if (belt.getTravelDirection(helper.getLevel(), pos, entry) != Direction.NORTH
                || belt.getTravelDirection(helper.getLevel(), pos, farCorner) != Direction.WEST) {
            helper.fail("The left curve travel directions changed"); return;
        }
        Vec3 target = belt.getTravelLocation(helper.getLevel(), pos, farCorner, EntityMovingItem.MOVE_SPEED);
        if (!(target.x > farCorner.x)) { helper.fail("The left curve did not turn the item east"); return; }

        helper.getLevel().setBlockAndUpdate(pos, right);
        if (belt.getTravelDirection(helper.getLevel(), pos, entry) != Direction.NORTH
                || belt.getTravelDirection(helper.getLevel(), pos, farCorner) != Direction.EAST) {
            helper.fail("The right curve travel directions changed"); return;
        }
        target = belt.getTravelLocation(helper.getLevel(), pos, farCorner, EntityMovingItem.MOVE_SPEED);
        if (!(target.x < farCorner.x)) { helper.fail("The right curve did not turn the item west"); return; }

        if (BendableConveyorBlock.legacyMeta(straight) != 2
                || BendableConveyorBlock.legacyMeta(left) != 6
                || BendableConveyorBlock.legacyMeta(right) != 10
                || BendableConveyorBlock.legacyMeta(straight.setValue(ConveyorBlockBase.FACING, Direction.EAST)) != 5
                || BendableConveyorBlock.legacyMeta(left.setValue(ConveyorBlockBase.FACING, Direction.SOUTH)) != 7) {
            helper.fail("The legacy metadata mapping changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void screwdriverRotatesBendsAndConverts(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        Player player = helper.makeMockPlayer();
        Item screwdriver = SpecialToolRegistration.item("screwdriver");
        if (screwdriver == null) { helper.fail("The screwdriver is missing"); return; }

        helper.getLevel().setBlockAndUpdate(pos, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH));
        use(helper, player, screwdriver, pos, false);
        if (facing(helper, pos) != Direction.EAST) { helper.fail("The screwdriver did not rotate the belt"); return; }

        use(helper, player, screwdriver, pos, true);
        if (curve(helper, pos) != ConveyorCurve.LEFT) { helper.fail("Shift-click did not bend the belt left"); return; }
        use(helper, player, screwdriver, pos, true);
        if (curve(helper, pos) != ConveyorCurve.RIGHT) { helper.fail("Shift-click did not bend the belt right"); return; }
        use(helper, player, screwdriver, pos, true);
        if (!helper.getLevel().getBlockState(pos).is(ConveyorRegistration.CONVEYOR_LIFT.get())
                || facing(helper, pos) != Direction.EAST) {
            helper.fail("Shift-clicking a right curve did not convert the belt into a lift"); return;
        }

        helper.getLevel().setBlockAndUpdate(pos, ConveyorRegistration.CONVEYOR_EXPRESS.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH));
        use(helper, player, screwdriver, pos, true);
        use(helper, player, screwdriver, pos, true);
        use(helper, player, screwdriver, pos, true);
        if (!helper.getLevel().getBlockState(pos).is(ConveyorRegistration.CONVEYOR_EXPRESS.get())
                || curve(helper, pos) != ConveyorCurve.STRAIGHT) {
            helper.fail("The express belt did not cycle its curve back to straight"); return;
        }

        helper.getLevel().setBlockAndUpdate(pos, ConveyorRegistration.CONVEYOR_CHUTE.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH));
        use(helper, player, screwdriver, pos, true);
        if (!helper.getLevel().getBlockState(pos).is(ConveyorRegistration.CONVEYOR.get())
                || facing(helper, pos) != Direction.NORTH || curve(helper, pos) != ConveyorCurve.STRAIGHT) {
            helper.fail("A shift-clicked chute did not become a straight conveyor"); return;
        }

        helper.getLevel().setBlockAndUpdate(pos, ConveyorRegistration.CONVEYOR_LIFT.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH));
        use(helper, player, screwdriver, pos, true);
        if (!helper.getLevel().getBlockState(pos).is(ConveyorRegistration.CONVEYOR_CHUTE.get())
                || facing(helper, pos) != Direction.NORTH) {
            helper.fail("A shift-clicked lift did not become a chute"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void movingItemNbtDropsAndPickup(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);

        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        stack.setDamageValue(5);
        stack.getOrCreateTag().putString("probe", "conveyor");
        EntityMovingItem item = movingItem(helper, 0.0D, 0.0D, 0.0D, stack);

        CompoundTag tag = item.saveWithoutId(new CompoundTag());
        if (!tag.contains("Item")) { helper.fail("The moving item has no Item NBT tag"); return; }

        EntityMovingItem restored = new EntityMovingItem(helper.getLevel());
        restored.load(tag);
        if (!ItemStack.matches(restored.getItemStack(), stack) || restored.isRemoved()) {
            helper.fail("The moving item stack did not survive NBT"); return;
        }

        EntityMovingItem empty = new EntityMovingItem(helper.getLevel());
        CompoundTag emptyTag = empty.saveWithoutId(new CompoundTag());
        EntityMovingItem emptyRestored = new EntityMovingItem(helper.getLevel());
        emptyRestored.load(emptyTag);
        if (!emptyRestored.isRemoved()) { helper.fail("An empty moving item survived NBT"); return; }

        Block[] blocks = {ConveyorRegistration.CONVEYOR.get(), ConveyorRegistration.CONVEYOR_EXPRESS.get(),
                ConveyorRegistration.CONVEYOR_DOUBLE.get(), ConveyorRegistration.CONVEYOR_TRIPLE.get(),
                ConveyorRegistration.CONVEYOR_CHUTE.get(), ConveyorRegistration.CONVEYOR_LIFT.get()};
        for (Block block : blocks) {
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), pos, null,
                    null, ItemStack.EMPTY);
            if (drops.size() != 1 || !drops.get(0).is(block.asItem()) || drops.get(0).getCount() != 1) {
                helper.fail("The drops of " + BuiltInRegistries.BLOCK.getKey(block) + " changed"); return;
            }
            if (helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, BuiltInRegistries.BLOCK.getKey(block).getPath()))
                    .isPresent()) {
                helper.fail("A conveyor gained a recipe the original never had"); return;
            }
        }

        Player player = helper.makeMockPlayer();
        EntityMovingItem picked = movingItem(helper, 0.0D, 0.0D, 0.0D, new ItemStack(Items.STONE, 4));
        if (picked.interact(player, InteractionHand.MAIN_HAND) != InteractionResult.CONSUME
                || !picked.isRemoved() || countOf(player, Items.STONE) != 4) {
            helper.fail("The moving item could not be picked up"); return;
        }
        helper.succeed();
    }

    private static int countOf(Player player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static boolean checkBlock(GameTestHelper helper, String id, Block block) {
        ResourceLocation location = new ResourceLocation(HbmPort.MOD_ID, id);
        if (BuiltInRegistries.BLOCK.get(location) != block) {
            helper.fail("The block " + id + " is not registered under its original id"); return false;
        }
        BlockState state = block.defaultBlockState();
        if (Math.abs(state.getDestroySpeed(helper.getLevel(), BlockPos.ZERO) - 2.0F) > 1.0E-6F) {
            helper.fail("The hardness of " + id + " changed"); return false;
        }
        if (Math.abs(block.getExplosionResistance() - 2.0F) > 1.0E-6F) {
            helper.fail("The resistance of " + id + " changed"); return false;
        }
        Item item = BuiltInRegistries.ITEM.get(location);
        if (item == null || item == Items.AIR || item != block.asItem() || item.getMaxStackSize() != 64) {
            helper.fail("The block item of " + id + " is missing"); return false;
        }
        return true;
    }

    private static Block belt(ConveyorKind kind) {
        return switch (kind) {
            case REGULAR -> ConveyorRegistration.CONVEYOR.get();
            case EXPRESS -> ConveyorRegistration.CONVEYOR_EXPRESS.get();
            case DOUBLE -> ConveyorRegistration.CONVEYOR_DOUBLE.get();
            case TRIPLE -> ConveyorRegistration.CONVEYOR_TRIPLE.get();
        };
    }

    private static EntityMovingItem movingItem(GameTestHelper helper, double x, double y, double z,
            ItemStack stack) {
        EntityMovingItem item = new EntityMovingItem(helper.getLevel());
        item.setItemStack(stack);
        item.setPos(x, y, z);
        return item;
    }

    private static BlockPos base(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(POS);
        BlockPos sky = new BlockPos(pos.getX(), SKY_Y, pos.getZ());
        helper.getLevel().getChunk(sky.getX() >> 4, sky.getZ() >> 4);
        return sky;
    }

    private static void clear(GameTestHelper helper, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                helper.getLevel().setBlockAndUpdate(center.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 8; dy++) {
                    helper.getLevel().setBlockAndUpdate(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static void use(GameTestHelper helper, Player player, Item screwdriver, BlockPos pos, boolean sneak) {
        player.setShiftKeyDown(sneak);
        UseOnContext context = new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new ItemStack(screwdriver),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        screwdriver.useOn(context);
        player.setShiftKeyDown(false);
    }

    private static Direction facing(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getLevel().getBlockState(pos);
        return state.getValue(ConveyorBlockBase.FACING);
    }

    private static ConveyorCurve curve(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getLevel().getBlockState(pos);
        Property<ConveyorCurve> property = BendableConveyorBlock.CURVE;
        return state.hasProperty(property) ? state.getValue(property) : ConveyorCurve.STRAIGHT;
    }

    private static boolean sameBox(VoxelShape shape, double height) {
        AABB box = shape.bounds();
        return Math.abs(box.minX) < EPSILON && Math.abs(box.minY) < EPSILON && Math.abs(box.minZ) < EPSILON
                && Math.abs(box.maxX - 1.0D) < EPSILON && Math.abs(box.maxY - height) < EPSILON
                && Math.abs(box.maxZ - 1.0D) < EPSILON;
    }

    private static boolean near(double actual, double expected) {
        return Math.abs(actual - expected) < 1.0E-7D;
    }
}
