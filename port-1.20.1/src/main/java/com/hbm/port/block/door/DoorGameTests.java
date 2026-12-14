package com.hbm.port.block.door;

import com.hbm.port.HbmPort;
import com.hbm.port.material.Components;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the door family: the original ids, values and sounds; the two block shape and
 * the 1.7.10 hinge rule; the original collision boxes of all four facings and both hinges; the
 * right click and redstone toggle of both halves; the steel trapdoor's hand opening and ladder
 * collision; the seven block blast door column, its segment schedule, its redstone latch, its
 * neighbour chain, its drops and its NBT.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DoorGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    /** The doors are built in open sky so no neighbouring test structure can obstruct a column. */
    private static final int SKY_Y = 250;
    private static final double EPSILON = 1.0E-6D;
    private static final double PANEL = 0.1875D;

    @GameTest(template = "empty")
    public static void doorFamilyIsRegistered(GameTestHelper helper) {
        if (!checkBlock(helper, "door_metal", DoorRegistration.DOOR_METAL.get(), 5.0F, 5.0F, true)) return;
        if (!checkBlock(helper, "door_office", DoorRegistration.DOOR_OFFICE.get(), 10.0F, 10.0F, true)) return;
        if (!checkBlock(helper, "door_bunker", DoorRegistration.DOOR_BUNKER.get(), 10.0F, 100.0F, true)) return;
        if (!checkBlock(helper, "door_red", DoorRegistration.DOOR_RED.get(), 10.0F, 100.0F, true)) return;
        if (!checkBlock(helper, "trapdoor_steel", DoorRegistration.TRAPDOOR_STEEL.get(), 3.0F, 8.0F, true)) return;
        if (!checkBlock(helper, "blast_door", DoorRegistration.BLAST_DOOR.get(), 10.0F, 1_000.0F, true)) return;
        if (!checkBlock(helper, "blast_door_part", DoorRegistration.BLAST_DOOR_PART.get(), 10.0F, 10_000.0F, false)) return;

        if (!soundId(helper, DoorRegistration.OPEN_DOOR, "block.open_door")
                || !soundId(helper, DoorRegistration.REACTOR_START, "block.reactor_start")
                || !soundId(helper, DoorRegistration.REACTOR_STOP, "block.reactor_stop")) return;

        /* BlockModDoor played hbm:block.openDoor for opening and closing alike. */
        if (DoorRegistration.DOOR_SET.doorOpen() != DoorRegistration.OPEN_DOOR
                || DoorRegistration.DOOR_SET.doorClose() != DoorRegistration.OPEN_DOOR
                || !DoorRegistration.DOOR_SET.canOpenByHand()) {
            helper.fail("The door block set does not carry the original openDoor sound on both slots"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(DoorRegistration.BLAST_DOOR_ENTITY.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "blast_door"))) {
            helper.fail("The blast door block entity id changed"); return;
        }
        if (BlastDoorBlock.SEGMENTS != 6 || BlastDoorEntity.MOVING_SEGMENTS != 5
                || BlastDoorEntity.OPEN_TICKS != 100 || BlastDoorEntity.STEP_TICKS != 20
                || NTMTrapdoorBlock.LADDER_THICKNESS != 0.125D) {
            helper.fail("The blast door or trapdoor constants changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doorsPlaceTwoBlocksAtTheOriginalRotation(GameTestHelper helper) {
        BlockPos base = base(helper);
        float[] yaws = {0F, 90F, 180F, 270F};
        Direction[] facings = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
        for (int i = 0; i < yaws.length; i++) {
            BlockPos pos = base.offset(0, 0, i * 2);
            floor(helper, pos);
            Player player = player(helper, yaws[i]);
            if (!placeDoor(helper, pos, player, DoorRegistration.DOOR_METAL.get())) {
                helper.fail("The metal door was not placed for yaw " + yaws[i]); return;
            }
            BlockState lower = helper.getLevel().getBlockState(pos);
            BlockState upper = helper.getLevel().getBlockState(pos.above());
            if (!lower.is(DoorRegistration.DOOR_METAL.get()) || !upper.is(DoorRegistration.DOOR_METAL.get())) {
                helper.fail("The door does not occupy two blocks for yaw " + yaws[i]); return;
            }
            if (lower.getValue(ModDoorBlock.HALF) != DoubleBlockHalf.LOWER
                    || upper.getValue(ModDoorBlock.HALF) != DoubleBlockHalf.UPPER) {
                helper.fail("The door halves are swapped for yaw " + yaws[i]); return;
            }
            if (lower.getValue(ModDoorBlock.FACING) != facings[i] || upper.getValue(ModDoorBlock.FACING) != facings[i]) {
                helper.fail("Yaw " + yaws[i] + " did not map to " + facings[i]); return;
            }
            if (lower.getValue(ModDoorBlock.OPEN) || lower.getValue(ModDoorBlock.POWERED)
                    || upper.getValue(ModDoorBlock.OPEN) || upper.getValue(ModDoorBlock.POWERED)) {
                helper.fail("The door was not placed closed and unpowered for yaw " + yaws[i]); return;
            }
            if (lower.getValue(ModDoorBlock.HINGE) != DoorHingeSide.LEFT) {
                helper.fail("A free standing door is not hinged left"); return;
            }
        }

        /* Two full cubes on the near side flip the hinge to the right. */
        BlockPos solid = base.offset(8, 0, 0);
        floor(helper, solid);
        helper.getLevel().setBlockAndUpdate(solid.west(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(solid.west().above(), Blocks.STONE.defaultBlockState());
        placeDoor(helper, solid, player(helper, 0F), DoorRegistration.DOOR_METAL.get());
        if (helper.getLevel().getBlockState(solid).getValue(ModDoorBlock.HINGE) != DoorHingeSide.RIGHT) {
            helper.fail("A door with two full cubes on the near side is not hinged RIGHT"); return;
        }

        /* An existing door on the far side flips it as well: the original double door rule. */
        BlockPos far = base.offset(8, 0, 3);
        floor(helper, far);
        placeDoor(helper, far.east(), player(helper, 0F), DoorRegistration.DOOR_METAL.get());
        placeDoor(helper, far, player(helper, 0F), DoorRegistration.DOOR_METAL.get());
        if (helper.getLevel().getBlockState(far).getValue(ModDoorBlock.HINGE) != DoorHingeSide.RIGHT) {
            helper.fail("A door with an existing door on the far side is not hinged RIGHT"); return;
        }

        /* A powered block next to the door does not place it open (the 1.7.10 item never checked power). */
        BlockPos powered = base.offset(8, 0, 6);
        floor(helper, powered);
        helper.getLevel().setBlockAndUpdate(powered.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        placeDoor(helper, powered, player(helper, 0F), DoorRegistration.DOOR_METAL.get());
        if (helper.getLevel().getBlockState(powered).getValue(ModDoorBlock.OPEN)) {
            helper.fail("The door was placed open next to a powered block"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doorCollisionMatchesTheOriginalPanels(GameTestHelper helper) {
        BlockPos pos = base(helper);
        floor(helper, pos);
        placeDoor(helper, pos, player(helper, 0F), DoorRegistration.DOOR_METAL.get());
        BlockState state = helper.getLevel().getBlockState(pos);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (DoorHingeSide hinge : DoorHingeSide.values()) {
                for (boolean open : new boolean[]{false, true}) {
                    BlockState probe = state.setValue(ModDoorBlock.FACING, facing)
                            .setValue(ModDoorBlock.HINGE, hinge).setValue(ModDoorBlock.OPEN, open);
                    if (!sameBox(probe.getCollisionShape(helper.getLevel(), pos), originalPanel(facing, hinge, open))) {
                        helper.fail("The panel box of " + facing + "/" + hinge + "/open=" + open + " changed"); return;
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doorsToggleOnRightClickAndOnRedstone(GameTestHelper helper) {
        BlockPos pos = base(helper);
        floor(helper, pos);
        placeDoor(helper, pos, player(helper, 0F), DoorRegistration.DOOR_METAL.get());

        if (!use(helper, pos).consumesAction()) { helper.fail("Right clicking the door did nothing"); return; }
        if (!openState(helper, pos)) { helper.fail("Right clicking the lower half did not open both halves"); return; }
        use(helper, pos);
        if (openState(helper, pos)) { helper.fail("The second right click did not close both halves"); return; }
        use(helper, pos.above());
        if (!openState(helper, pos)) { helper.fail("Right clicking the upper half did not open both halves"); return; }
        use(helper, pos.above());
        if (openState(helper, pos)) { helper.fail("Right clicking the upper half again did not close the door"); return; }

        helper.getLevel().setBlockAndUpdate(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (!openState(helper, pos)) { helper.fail("Redstone at the lower half did not open the door"); return; }
        if (!helper.getLevel().getBlockState(pos).getValue(ModDoorBlock.POWERED)
                || !helper.getLevel().getBlockState(pos.above()).getValue(ModDoorBlock.POWERED)) {
            helper.fail("The powered state did not follow the redstone"); return;
        }
        helper.getLevel().setBlockAndUpdate(pos.west(), Blocks.AIR.defaultBlockState());
        if (openState(helper, pos)) { helper.fail("Removing the redstone did not close the door"); return; }

        /* Powering the upper half alone has to work, exactly like the original's two position check. */
        helper.getLevel().setBlockAndUpdate(pos.above().west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        if (!openState(helper, pos)) { helper.fail("Redstone at the upper half did not open the door"); return; }
        helper.getLevel().setBlockAndUpdate(pos.above().west(), Blocks.AIR.defaultBlockState());
        if (openState(helper, pos)) { helper.fail("The door stayed open after the upper half lost its power"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steelTrapdoorKeepsTheOriginalBehaviour(GameTestHelper helper) {
        BlockPos pos = base(helper);
        floor(helper, pos);
        if (!placeBlock(helper, pos, player(helper, 0F), DoorRegistration.TRAPDOOR_STEEL.get())) {
            helper.fail("The steel trapdoor was not placed"); return;
        }
        BlockState state = helper.getLevel().getBlockState(pos);
        if (!state.is(DoorRegistration.TRAPDOOR_STEEL.get()) || state.getValue(NTMTrapdoorBlock.HALF) != Half.BOTTOM) {
            helper.fail("The trapdoor was not placed in the bottom half"); return;
        }
        /* The original bypassed the vanilla iron trapdoor restriction: a bare hand opens it. */
        if (!use(helper, pos).consumesAction()) { helper.fail("Right clicking the trapdoor did nothing"); return; }
        if (!helper.getLevel().getBlockState(pos).getValue(NTMTrapdoorBlock.OPEN)) {
            helper.fail("The steel trapdoor did not open by hand"); return;
        }
        use(helper, pos);
        if (helper.getLevel().getBlockState(pos).getValue(NTMTrapdoorBlock.OPEN)) {
            helper.fail("The steel trapdoor did not close by hand"); return;
        }

        /* Open above a ladder: climbable and a 1/8 collision panel instead of the vanilla 3/16. */
        helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.LADDER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH));
        BlockState openNorth = helper.getLevel().getBlockState(pos).setValue(NTMTrapdoorBlock.OPEN, true)
                .setValue(NTMTrapdoorBlock.FACING, Direction.NORTH);
        if (!openNorth.isLadder(helper.getLevel(), pos, null)) {
            helper.fail("An open trapdoor above a ladder is not climbable"); return;
        }
        Direction[] facings = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        double[][] boxes = {{0, 0, 1 - 0.125D, 1, 1, 1}, {0, 0, 0, 1, 1, 0.125D},
                {1 - 0.125D, 0, 0, 1, 1, 1}, {0, 0, 0, 0.125D, 1, 1}};
        for (int i = 0; i < facings.length; i++) {
            BlockState probe = openNorth.setValue(NTMTrapdoorBlock.FACING, facings[i]);
            double[] expected = boxes[i];
            AABB wanted = new AABB(expected[0], expected[1], expected[2], expected[3], expected[4], expected[5]);
            if (!sameBox(probe.getCollisionShape(helper.getLevel(), pos), wanted)) {
                helper.fail("The ladder collision of " + facings[i] + " is "
                        + probe.getCollisionShape(helper.getLevel(), pos).bounds() + " instead of " + wanted
                        + " (ladderShape=" + NTMTrapdoorBlock.isLadderShape(probe, helper.getLevel(), pos)
                        + ", climbable=" + probe.isLadder(helper.getLevel(), pos, null) + ")"); return;
            }
        }
        helper.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        if (openNorth.isLadder(helper.getLevel(), pos, null)) {
            helper.fail("The trapdoor is climbable without a ladder below"); return;
        }
        if (!sameBox(openNorth.getCollisionShape(helper.getLevel(), pos),
                new AABB(0, 0, 1 - PANEL, 1, 1, 1))) {
            helper.fail("The vanilla 3/16 trapdoor collision was not kept without a ladder"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blastDoorBuildsTheSevenBlockColumn(GameTestHelper helper) {
        BlockPos base = base(helper);
        float[] yaws = {0F, 90F, 180F, 270F};
        Direction[] facings = {Direction.EAST, Direction.NORTH, Direction.EAST, Direction.NORTH};
        for (int i = 0; i < yaws.length; i++) {
            BlockPos core = base.offset(i * 3, 0, 0);
            if (!placeBlock(helper, core, player(helper, yaws[i]), DoorRegistration.BLAST_DOOR.get())) {
                helper.fail("The blast door was not placed for yaw " + yaws[i]); return;
            }
            BlockState state = helper.getLevel().getBlockState(core);
            if (!state.is(DoorRegistration.BLAST_DOOR.get()) || state.getValue(BlastDoorBlock.FACING) != facings[i]) {
                helper.fail("Yaw " + yaws[i] + " did not map to " + facings[i]); return;
            }
            for (int part = 1; part <= BlastDoorBlock.SEGMENTS; part++) {
                BlockState segment = helper.getLevel().getBlockState(core.above(part));
                if (!segment.is(DoorRegistration.BLAST_DOOR_PART.get())
                        || segment.getValue(BlastDoorPartBlock.PART) != part) {
                    helper.fail("Segment " + part + " is missing or mislabelled"); return;
                }
            }
            if (helper.getLevel().getBlockEntity(core) == null) { helper.fail("The blast door has no block entity"); return; }
            if (helper.getLevel().getBlockState(core.above(7)).is(DoorRegistration.BLAST_DOOR_PART.get())) {
                helper.fail("The blast door is taller than seven blocks"); return;
            }
        }

        /* An obstruction above the core aborts the placement and destroys the core, like func_147480_a. */
        BlockPos blocked = base.offset(16, 0, 0);
        helper.getLevel().setBlockAndUpdate(blocked.above(4), Blocks.STONE.defaultBlockState());
        placeBlock(helper, blocked, player(helper, 0F), DoorRegistration.BLAST_DOOR.get());
        if (!helper.getLevel().getBlockState(blocked).isAir()) {
            helper.fail("A blocked blast door kept its core"); return;
        }
        for (int part = 1; part <= BlastDoorBlock.SEGMENTS; part++) {
            if (helper.getLevel().getBlockState(blocked.above(part)).is(DoorRegistration.BLAST_DOOR_PART.get())) {
                helper.fail("A blocked blast door left segment " + part + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blastDoorFollowsTheOriginalSegmentSchedule(GameTestHelper helper) {
        BlockPos core = base(helper);
        placeBlock(helper, core, player(helper, 0F), DoorRegistration.BLAST_DOOR.get());
        BlastDoorEntity door = door(helper, core);
        if (door == null) { helper.fail("The blast door has no block entity"); return; }

        door.open();
        if (door.state != BlastDoorEntity.STATE_MOVING || !door.isOpening) {
            helper.fail("open() did not start the opening move"); return;
        }
        for (int tick = 1; tick <= BlastDoorEntity.OPEN_TICKS; tick++) {
            door.tick();
            int removed = Math.min(BlastDoorEntity.MOVING_SEGMENTS, tick / BlastDoorEntity.STEP_TICKS + 1);
            for (int part = 1; part <= BlastDoorBlock.SEGMENTS; part++) {
                boolean present = helper.getLevel().getBlockState(core.above(part)).is(DoorRegistration.BLAST_DOOR_PART.get());
                boolean expected = part > removed;
                if (present != expected) {
                    helper.fail("Tick " + tick + ": segment " + part + " present=" + present + ", expected " + expected); return;
                }
            }
        }
        if (door.state != BlastDoorEntity.STATE_OPEN || door.timer != BlastDoorEntity.OPEN_TICKS) {
            helper.fail("The door did not finish opening after 100 ticks"); return;
        }
        if (!helper.getLevel().getBlockState(core.above(6)).is(DoorRegistration.BLAST_DOOR_PART.get())) {
            helper.fail("The lintel of the open door is gone"); return;
        }

        /* One idle tick clears the timer, like the original's `state != 1 -> timer = 0`. */
        door.tick();
        if (door.timer != 0) { helper.fail("The idle tick did not reset the timer"); return; }

        /* Closing restores 5, 4, 3, 2, 1 at 20, 40, 60, 80 and 100 ticks; segment 1 comes back last. */
        door.close();
        if (door.state != BlastDoorEntity.STATE_MOVING || door.isOpening) {
            helper.fail("close() did not start the closing move"); return;
        }
        int[] restoreTicks = {100, 80, 60, 40, 20};
        for (int tick = 1; tick <= BlastDoorEntity.OPEN_TICKS; tick++) {
            door.tick();
            for (int part = 1; part <= BlastDoorEntity.MOVING_SEGMENTS; part++) {
                boolean present = helper.getLevel().getBlockState(core.above(part)).is(DoorRegistration.BLAST_DOOR_PART.get());
                boolean expected = tick >= restoreTicks[part - 1];
                if (present != expected) {
                    helper.fail("Closing tick " + tick + ": segment " + part + " present=" + present + ", expected " + expected); return;
                }
            }
        }
        if (door.state != BlastDoorEntity.STATE_CLOSED) { helper.fail("The door did not finish closing"); return; }
        for (int part = 1; part <= BlastDoorBlock.SEGMENTS; part++) {
            if (!helper.getLevel().getBlockState(core.above(part)).is(DoorRegistration.BLAST_DOOR_PART.get())) {
                helper.fail("Segment " + part + " did not come back"); return;
            }
        }

        /* Right clicks: the core and every segment toggle the same door. */
        use(helper, core);
        if (door.state != BlastDoorEntity.STATE_MOVING || !door.isOpening) {
            helper.fail("Right clicking the core did not open the door"); return;
        }
        finish(helper, door);
        if (door.state != BlastDoorEntity.STATE_OPEN) { helper.fail("The door did not finish opening"); return; }
        use(helper, core.above(6));
        if (door.state != BlastDoorEntity.STATE_MOVING || door.isOpening) {
            helper.fail("Right clicking a segment did not close the door"); return;
        }
        finish(helper, door);
        if (door.state != BlastDoorEntity.STATE_CLOSED) { helper.fail("The door did not finish closing again"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blastDoorRedstoneAndNeighbourChain(GameTestHelper helper) {
        BlockPos first = base(helper);
        BlockPos second = first.east();
        placeBlock(helper, first, player(helper, 0F), DoorRegistration.BLAST_DOOR.get());
        placeBlock(helper, second, player(helper, 0F), DoorRegistration.BLAST_DOOR.get());
        BlastDoorEntity a = door(helper, first);
        BlastDoorEntity b = door(helper, second);
        if (a == null || b == null) { helper.fail("One of the two blast doors has no block entity"); return; }

        /* One rising edge opens both, the latch swallows the following ticks. */
        a.tick();
        if (a.state != BlastDoorEntity.STATE_CLOSED) { helper.fail("The door opened without redstone"); return; }
        helper.getLevel().setBlockAndUpdate(first.above(6).west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        a.tick();
        if (!a.isOpening || a.state != BlastDoorEntity.STATE_MOVING) { helper.fail("Redstone did not open the door"); return; }
        if (b.state != BlastDoorEntity.STATE_MOVING || !b.isOpening) {
            helper.fail("The neighbouring door did not open with it"); return;
        }
        if (!a.redstoned) { helper.fail("The redstone latch was not set"); return; }
        finish(helper, a);
        finish(helper, b);
        if (a.state != BlastDoorEntity.STATE_OPEN || b.state != BlastDoorEntity.STATE_OPEN) {
            helper.fail("The doors did not finish opening"); return;
        }

        /* A locked neighbour with different pins is not dragged along by the chain. */
        b.setPins(4242);
        b.lock();
        a.setPins(1);
        a.tryToggle();
        if (a.state != BlastDoorEntity.STATE_MOVING || a.isOpening) { helper.fail("The unlocked door did not start closing"); return; }
        if (b.state != BlastDoorEntity.STATE_OPEN) { helper.fail("The locked neighbour was toggled through the chain"); return; }
        finish(helper, a);
        if (a.state != BlastDoorEntity.STATE_CLOSED) { helper.fail("The door did not finish closing"); return; }

        /* The original precedence: `!locked && powered(core) || powered(lintel)`. */
        helper.getLevel().setBlockAndUpdate(second.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        b.tick();
        if (b.state != BlastDoorEntity.STATE_OPEN) { helper.fail("A locked door reacted to the core redstone"); return; }
        helper.getLevel().setBlockAndUpdate(second.east(), Blocks.AIR.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(second.above(6).east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        b.tick();
        if (b.state != BlastDoorEntity.STATE_MOVING || b.isOpening) {
            helper.fail("A locked door did not close from the lintel redstone"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doorDropsAndBlastDoorNbt(GameTestHelper helper) {
        BlockPos pos = base(helper);
        floor(helper, pos);
        placeDoor(helper, pos, player(helper, 0F), DoorRegistration.DOOR_BUNKER.get());
        BlockState lower = helper.getLevel().getBlockState(pos);
        BlockState upper = helper.getLevel().getBlockState(pos.above());
        if (!dropsOnly(helper, lower, pos, DoorRegistration.DOOR_BUNKER.get().asItem(), 1)) {
            helper.fail("The lower door half does not drop one door"); return;
        }
        if (!dropsOnly(helper, upper, pos.above(), null, 0)) {
            helper.fail("The upper door half drops an item, the original returned null"); return;
        }
        helper.getLevel().destroyBlock(pos, false);
        if (!helper.getLevel().getBlockState(pos.above()).isAir()) {
            helper.fail("Breaking the lower half left the upper half behind"); return;
        }

        floor(helper, pos);
        placeBlock(helper, pos, player(helper, 0F), DoorRegistration.TRAPDOOR_STEEL.get());
        if (!dropsOnly(helper, helper.getLevel().getBlockState(pos), pos, DoorRegistration.TRAPDOOR_STEEL.get().asItem(), 1)) {
            helper.fail("The steel trapdoor does not drop itself"); return;
        }

        BlockPos core = pos.offset(6, 0, 0);
        placeBlock(helper, core, player(helper, 0F), DoorRegistration.BLAST_DOOR.get());
        if (!helper.getLevel().getBlockState(core).is(DoorRegistration.BLAST_DOOR.get())) {
            helper.fail("The blast door could not be placed for the drop test"); return;
        }
        if (!dropsOnly(helper, helper.getLevel().getBlockState(core), core, DoorRegistration.BLAST_DOOR.get().asItem(), 1)) {
            helper.fail("The blast door core does not drop itself"); return;
        }
        if (!dropsOnly(helper, helper.getLevel().getBlockState(core.above(2)), core.above(2), null, 0)) {
            helper.fail("A blast door segment dropped an item"); return;
        }
        BlastDoorEntity door = door(helper, core);
        if (door == null) { helper.fail("The blast door has no block entity"); return; }
        door.setPins(9876);
        door.lock();
        door.setMod(0.35D);
        door.open();
        for (int i = 0; i < 25; i++) door.tick();
        CompoundTag saved = door.saveWithFullMetadata();
        BlastDoorEntity restored = new BlastDoorEntity(core, helper.getLevel().getBlockState(core));
        restored.load(saved);
        if (restored.state != door.state || restored.timer != door.timer || restored.isOpening != door.isOpening
                || restored.redstoned != door.redstoned || restored.sysTime != door.sysTime
                || restored.getPins() != 9876 || !restored.isLocked() || restored.getMod() != 0.35D) {
            helper.fail("The blast door state did not survive NBT"); return;
        }
        if (!saved.getBoolean("isOpening") || saved.getInt("state") != BlastDoorEntity.STATE_MOVING
                || saved.getInt("timer") != 25 || saved.getInt("lock") != 9876
                || !saved.getBoolean("isLocked") || saved.getDouble("lockMod") != 0.35D) {
            helper.fail("The blast door NBT keys changed"); return;
        }

        /* Breaking a segment destroys the core; breaking the core removes the column. */
        helper.getLevel().destroyBlock(core.above(3), false);
        if (!helper.getLevel().getBlockState(core).isAir()) { helper.fail("Breaking a segment kept the core"); return; }
        for (int part = 1; part <= BlastDoorBlock.SEGMENTS; part++) {
            if (helper.getLevel().getBlockState(core.above(part)).is(DoorRegistration.BLAST_DOOR_PART.get())) {
                helper.fail("Breaking a segment left segment " + part + " behind"); return;
            }
        }
        placeBlock(helper, core, player(helper, 0F), DoorRegistration.BLAST_DOOR.get());
        helper.getLevel().destroyBlock(core, false);
        for (int part = 1; part <= BlastDoorBlock.SEGMENTS; part++) {
            if (helper.getLevel().getBlockState(core.above(part)).is(DoorRegistration.BLAST_DOOR_PART.get())) {
                helper.fail("Breaking the core left segment " + part + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doorRecipesUseTheOriginalIngredients(GameTestHelper helper) {
        if (!crafts(helper, "door_metal", new ItemStack[]{
                new ItemStack(Components.PLATE_IRON.get()), new ItemStack(Components.PLATE_IRON.get()),
                new ItemStack(HbmPort.PLATE_STEEL.get()), new ItemStack(HbmPort.PLATE_STEEL.get()),
                new ItemStack(Components.PLATE_IRON.get()), new ItemStack(Components.PLATE_IRON.get())},
                DoorRegistration.DOOR_METAL.get().asItem())) return;
        if (!crafts(helper, "door_office", new ItemStack[]{
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Components.PLATE_IRON.get()), new ItemStack(Components.PLATE_IRON.get()),
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)},
                DoorRegistration.DOOR_OFFICE.get().asItem())) return;
        if (!crafts(helper, "door_bunker", new ItemStack[]{
                new ItemStack(HbmPort.PLATE_STEEL.get()), new ItemStack(HbmPort.PLATE_STEEL.get()),
                new ItemStack(HbmPort.PLATE_LEAD.get()), new ItemStack(HbmPort.PLATE_LEAD.get()),
                new ItemStack(HbmPort.PLATE_STEEL.get()), new ItemStack(HbmPort.PLATE_STEEL.get())},
                DoorRegistration.DOOR_BUNKER.get().asItem())) return;
        if (!crafts(helper, "trapdoor_steel",
                new ItemStack[]{new ItemStack(Items.OAK_TRAPDOOR), new ItemStack(HbmPort.INGOT_STEEL.get())},
                DoorRegistration.TRAPDOOR_STEEL.get().asItem())) return;

        /* The original had no recipe for these two: creative only. */
        for (String name : new String[]{"door_red", "blast_door"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).isPresent()) {
                helper.fail(name + " gained a recipe the original never had"); return;
            }
        }
        helper.succeed();
    }

    private static boolean checkBlock(GameTestHelper helper, String id, Block block, float hardness,
            float resistance, boolean hasItem) {
        ResourceLocation location = new ResourceLocation(HbmPort.MOD_ID, id);
        if (BuiltInRegistries.BLOCK.get(location) != block) {
            helper.fail("The block " + id + " is not registered under its original id"); return false;
        }
        BlockState state = block.defaultBlockState();
        if (Math.abs(state.getDestroySpeed(helper.getLevel(), BlockPos.ZERO) - hardness) > EPSILON) {
            helper.fail("The hardness of " + id + " changed"); return false;
        }
        if (Math.abs(block.getExplosionResistance() - resistance) > EPSILON) {
            helper.fail("The resistance of " + id + " changed"); return false;
        }
        if (hasItem) {
            if (BuiltInRegistries.ITEM.get(location) != block.asItem() || !(block.asItem() instanceof BlockItem item)
                    || item.getBlock() != block) {
                helper.fail("The block item of " + id + " is missing"); return false;
            }
        } else if (BuiltInRegistries.ITEM.containsKey(location)) {
            helper.fail("The segment " + id + " must not have an item, like the original dummy"); return false;
        }
        return true;
    }

    private static boolean soundId(GameTestHelper helper, net.minecraft.sounds.SoundEvent sound, String path) {
        ResourceLocation expected = new ResourceLocation(HbmPort.MOD_ID, path);
        if (!expected.equals(BuiltInRegistries.SOUND_EVENT.getKey(sound))) {
            helper.fail("The sound " + path + " is not registered"); return false;
        }
        return true;
    }

    private static BlockPos base(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(POS);
        BlockPos sky = new BlockPos(pos.getX(), SKY_Y, pos.getZ());
        helper.getLevel().getChunk(sky.getX() >> 4, sky.getZ() >> 4);
        return sky;
    }

    private static void floor(GameTestHelper helper, BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.getLevel().setBlockAndUpdate(pos.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy <= 6; dy++) {
                    helper.getLevel().setBlockAndUpdate(pos.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static Player player(GameTestHelper helper, float yaw) {
        Player player = helper.makeMockPlayer();
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        return player;
    }

    private static boolean placeDoor(GameTestHelper helper, BlockPos pos, Player player, Block block) {
        return placeBlock(helper, pos, player, block)
                && helper.getLevel().getBlockState(pos).is(block)
                && helper.getLevel().getBlockState(pos.above()).is(block);
    }

    private static boolean placeBlock(GameTestHelper helper, BlockPos pos, Player player, Block block) {
        ItemStack stack = new ItemStack(block);
        BlockItem item = (BlockItem) block.asItem();
        InteractionResult result = item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        return result.consumesAction();
    }

    private static InteractionResult use(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getLevel().getBlockState(pos);
        return state.use(helper.getLevel(), helper.makeMockPlayer(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static boolean openState(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockState(pos).getValue(ModDoorBlock.OPEN)
                && helper.getLevel().getBlockState(pos.above()).getValue(ModDoorBlock.OPEN);
    }

    private static void finish(GameTestHelper helper, BlastDoorEntity door) {
        for (int i = 0; i < BlastDoorEntity.OPEN_TICKS + 1; i++) door.tick();
    }

    private static BlastDoorEntity door(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(pos) instanceof BlastDoorEntity door ? door : null;
    }

    /**
     * {@code BlockModDoor.func_150011_b}: the closed panel sits on the facing side, the open panel on
     * the hinge side, always 3/16 thick. {@code j == 0} is east, 1 south, 2 west, 3 north.
     */
    private static AABB originalPanel(Direction facing, DoorHingeSide hinge, boolean open) {
        double t = PANEL;
        boolean right = hinge == DoorHingeSide.RIGHT;
        return switch (facing) {
            case EAST -> open ? (right ? new AABB(0, 0, 1 - t, 1, 1, 1) : new AABB(0, 0, 0, 1, 1, t))
                    : new AABB(0, 0, 0, t, 1, 1);
            case SOUTH -> open ? (right ? new AABB(0, 0, 0, t, 1, 1) : new AABB(1 - t, 0, 0, 1, 1, 1))
                    : new AABB(0, 0, 0, 1, 1, t);
            case WEST -> open ? (right ? new AABB(0, 0, 0, 1, 1, t) : new AABB(0, 0, 1 - t, 1, 1, 1))
                    : new AABB(1 - t, 0, 0, 1, 1, 1);
            case NORTH -> open ? (right ? new AABB(1 - t, 0, 0, 1, 1, 1) : new AABB(0, 0, 0, t, 1, 1))
                    : new AABB(0, 0, 1 - t, 1, 1, 1);
            default -> new AABB(0, 0, 0, 1, 1, 1);
        };
    }

    private static boolean sameBox(VoxelShape shape, AABB expected) {
        AABB box = shape.bounds();
        return Math.abs(box.minX - expected.minX) < EPSILON && Math.abs(box.minY - expected.minY) < EPSILON
                && Math.abs(box.minZ - expected.minZ) < EPSILON && Math.abs(box.maxX - expected.maxX) < EPSILON
                && Math.abs(box.maxY - expected.maxY) < EPSILON && Math.abs(box.maxZ - expected.maxZ) < EPSILON;
    }

    private static boolean dropsOnly(GameTestHelper helper, BlockState state, BlockPos pos,
            net.minecraft.world.item.Item item, int count) {
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), pos, null, null, ItemStack.EMPTY);
        if (count == 0) return drops.isEmpty();
        return drops.size() == 1 && drops.get(0).is(item) && drops.get(0).getCount() == count;
    }

    /** Builds the original {@code addRecipeAuto} grid (2 wide, 3 tall, row major) and crafts it. */
    private static boolean crafts(GameTestHelper helper, String name, ItemStack[] ingredients,
            net.minecraft.world.item.Item expected) {
        CraftingRecipe recipe = (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) { helper.fail("The recipe " + name + " is missing"); return false; }
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < ingredients.length; i++) {
            grid.setItem((i % 2) + (i / 2) * 3, ingredients[i]);
        }
        if (!recipe.matches(grid, helper.getLevel())) {
            helper.fail("The recipe " + name + " does not accept the original grid"); return false;
        }
        ItemStack result = recipe.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(expected) || result.getCount() != 1) {
            helper.fail("The recipe " + name + " does not output the original item"); return false;
        }
        return true;
    }
}
