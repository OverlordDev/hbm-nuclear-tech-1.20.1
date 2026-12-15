package com.hbm.port.block.conveyor;

import com.hbm.port.HbmPort;
import com.hbm.port.block.crane.CraneBlock;
import com.hbm.port.block.crane.CraneBoxerEntity;
import com.hbm.port.block.crane.CraneInserterBlock;
import com.hbm.port.block.crane.CraneInserterEntity;
import com.hbm.port.block.crane.CranePartitionerEntity;
import com.hbm.port.block.crane.CraneRegistration;
import com.hbm.port.block.crane.CraneRouterEntity;
import com.hbm.port.block.crane.CraneSplitterEntity;
import com.hbm.port.block.crane.CraneUnboxerEntity;
import com.hbm.port.block.crane.CraneGrabberEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * End-to-end tests for the wired conveyor/crane transport network: packages as real entities,
 * belts carrying items between crane endpoints, and the original packaging rules. Everything is
 * built in open sky above the test structure (like {@link ConveyorGameTests}) and driven by
 * ticking the spawned moving entities directly, which keeps the geometry deterministic.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Conveyor1GameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    private static final int SKY_Y = 250;

    @GameTest(template = "empty", batch = "conveyor1")
    public static void packageEntityRegistrationAndNbt(GameTestHelper helper) {
        if (!BuiltInRegistries.ENTITY_TYPE.getKey(ConveyorRegistration.MOVING_PACKAGE.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, "entity_c_package"))) {
            helper.fail("The moving package entity id is not entity_c_package"); return;
        }
        var type = ConveyorRegistration.MOVING_PACKAGE.get();
        if (type.getDimensions().width != 0.5F || type.getDimensions().height != 0.5F) {
            helper.fail("The moving package size is not the original 0.5 cube"); return;
        }

        BlockPos pos = base(helper);
        clear(helper, pos, 4);

        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(5);
        sword.getOrCreateTag().putString("probe", "package");
        ItemStack[] source = {new ItemStack(Items.DIRT, 3), sword};
        EntityMovingPackage moving = new EntityMovingPackage(helper.getLevel());
        moving.setItemStacks(source);
        source[0].setCount(9);
        source[1] = new ItemStack(Items.STONE);
        if (moving.getItemStacks()[0].getCount() != 3 || !moving.getItemStacks()[1].is(Items.DIAMOND_SWORD)) {
            helper.fail("setItemStacks did not copy the contents"); return;
        }
        moving.setPos(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D);

        CompoundTag tag = moving.saveWithoutId(new CompoundTag());
        if (tag.getInt("count") != 2 || !tag.contains("contents", Tag.TAG_LIST)) {
            helper.fail("The package NBT lost its count/contents tags"); return;
        }
        ListTag list = tag.getList("contents", Tag.TAG_COMPOUND);
        if (list.size() != 2 || list.getCompound(0).getByte("slot") != 0 || list.getCompound(1).getByte("slot") != 1) {
            helper.fail("The package NBT slot bytes changed"); return;
        }
        EntityMovingPackage restored = new EntityMovingPackage(helper.getLevel());
        restored.load(tag);
        if (!ItemStack.matches(restored.getItemStacks()[0], new ItemStack(Items.DIRT, 3))
                || !ItemStack.matches(restored.getItemStacks()[1], sword)) {
            helper.fail("The package contents did not survive NBT"); return;
        }

        /* A hole in the slot list loads as an empty slot, not a null. */
        EntityMovingPackage holey = new EntityMovingPackage(helper.getLevel());
        holey.setItemStacks(new ItemStack[]{null, new ItemStack(Items.STONE, 2)});
        CompoundTag holeTag = holey.saveWithoutId(new CompoundTag());
        if (holeTag.getInt("count") != 2 || holeTag.getList("contents", Tag.TAG_COMPOUND).size() != 1) {
            helper.fail("An empty package slot was written to NBT"); return;
        }
        EntityMovingPackage holeRestored = new EntityMovingPackage(helper.getLevel());
        holeRestored.load(holeTag);
        if (!holeRestored.getItemStacks()[0].isEmpty() || !holeRestored.getItemStacks()[1].is(Items.STONE)) {
            helper.fail("The package slot hole did not round-trip"); return;
        }

        /* A hit spills every contained stack beside the belt. */
        moving.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        List<ItemEntity> spilled = droppedNear(helper.getLevel(), pos, 1.5D);
        if (!moving.isRemoved() || spilled.size() != 2
                || countDropped(spilled, Items.DIRT) != 3 || countDropped(spilled, Items.DIAMOND_SWORD) != 1) {
            helper.fail("The hit did not spill both package stacks as drops"); return;
        }
        for (ItemEntity drop : spilled) drop.discard();

        /* Right-click hands every stack to the player. */
        Player player = helper.makeMockPlayer();
        EntityMovingPackage picked = new EntityMovingPackage(helper.getLevel());
        picked.setItemStacks(new ItemStack[]{new ItemStack(Items.STONE, 4), new ItemStack(Items.DIRT, 2)});
        picked.setPos(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D);
        picked.interact(player, net.minecraft.world.InteractionHand.MAIN_HAND);
        if (!picked.isRemoved() || countOf(player, Items.STONE) != 4 || countOf(player, Items.DIRT) != 2) {
            helper.fail("Right-click pickup did not deliver both package stacks"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "conveyor1")
    public static void straightAndCurvedBeltsCarryItems(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        for (int i = 0; i < 8; i++) belt(helper, pos.east(i), Direction.WEST);

        EntityMovingItem item = moving(helper, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D,
                new ItemStack(Items.STONE));
        for (int i = 0; i < 5; i++) item.tick();
        if (!near(item.getX(), pos.getX() + 0.5D)) {
            helper.fail("The straight item moved during the five tick warmup"); return;
        }
        for (int i = 0; i < 16; i++) item.tick();
        if (!near(item.getX(), pos.getX() + 1.5D) || !near(item.getY(), pos.getY() + 0.25D)
                || !near(item.getZ(), pos.getZ() + 0.5D)) {
            helper.fail("The straight item is not exactly 16 steps east at x=" + item.getX()); return;
        }
        for (int i = 0; i < 80 && !item.isRemoved(); i++) item.tick();
        if (item.isRemoved() || item.getX() < pos.getX() + 6.0D) {
            helper.fail("The straight item did not travel six blocks, x=" + item.getX()); return;
        }
        item.discard();

        /* Left curve facing north: enter from the north side, turn east in the far corner. */
        BlockPos curvePos = pos.south(3);
        helper.getLevel().setBlockAndUpdate(curvePos, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, Direction.NORTH)
                .setValue(BendableConveyorBlock.CURVE, ConveyorCurve.LEFT));
        for (int i = 1; i <= 4; i++) belt(helper, curvePos.east(i), Direction.WEST);
        EntityMovingItem curving = moving(helper, curvePos.getX() + 0.5D, curvePos.getY() + 0.25D,
                curvePos.getZ() + 0.05D, new ItemStack(Items.DIRT));
        for (int i = 0; i < 80 && !curving.isRemoved() && curving.getX() <= curvePos.getX() + 2.5D; i++) {
            curving.tick();
        }
        if (curving.isRemoved() || curving.getX() <= curvePos.getX() + 2.5D
                || Math.abs(curving.getZ() - (curvePos.getZ() + 0.5D)) > 0.3D) {
            helper.fail("The left curve did not turn the item east, x=" + curving.getX()
                    + " z=" + curving.getZ()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "conveyor1")
    public static void chuteAndLiftCarryItemsVertically(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);

        /* Two chutes over a belt: fast descent, then eastward belt travel. */
        belt(helper, pos, Direction.WEST);
        for (int i = 1; i <= 4; i++) belt(helper, pos.east(i), Direction.WEST);
        helper.getLevel().setBlockAndUpdate(pos.above(), ConveyorRegistration.CONVEYOR_CHUTE.get()
                .defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.WEST));
        helper.getLevel().setBlockAndUpdate(pos.above(2), ConveyorRegistration.CONVEYOR_CHUTE.get()
                .defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.WEST));
        EntityMovingItem falling = moving(helper, pos.getX() + 0.5D, pos.getY() + 2.5D, pos.getZ() + 0.5D,
                new ItemStack(Items.STONE));
        for (int i = 0; i < 6; i++) falling.tick();
        if (!near(falling.getY(), pos.getY() + 2.5D - 0.3125D)) {
            helper.fail("The chute column did not descend at 5x on the first moving tick, y=" + falling.getY()); return;
        }
        for (int i = 0; i < 60 && !falling.isRemoved(); i++) falling.tick();
        if (falling.isRemoved() || !near(falling.getY(), pos.getY() + 0.25D) || falling.getX() <= pos.getX() + 2.0D) {
            helper.fail("The item did not land on the belt and travel east, x=" + falling.getX()
                    + " y=" + falling.getY()); return;
        }
        falling.discard();

        /* Two lift segments: rise, eject off the top segment onto the catch belts. */
        BlockPos liftPos = pos.south(3);
        helper.getLevel().setBlockAndUpdate(liftPos, ConveyorRegistration.CONVEYOR_LIFT.get()
                .defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.NORTH));
        helper.getLevel().setBlockAndUpdate(liftPos.above(), ConveyorRegistration.CONVEYOR_LIFT.get()
                .defaultBlockState().setValue(ConveyorBlockBase.FACING, Direction.NORTH));
        for (int i = 1; i <= 3; i++) belt(helper, liftPos.above().south(i), Direction.NORTH);
        EntityMovingItem rising = moving(helper, liftPos.getX() + 0.5D, liftPos.getY() + 0.25D,
                liftPos.getZ() + 0.5D, new ItemStack(Items.DIRT));
        for (int i = 0; i < 120 && !rising.isRemoved() && rising.getZ() <= liftPos.getZ() + 2.5D; i++) {
            rising.tick();
        }
        if (rising.isRemoved() || !near(rising.getY(), liftPos.getY() + 1.25D)
                || rising.getZ() <= liftPos.getZ() + 2.5D) {
            helper.fail("The lift did not rise and eject onto the catch belts, y=" + rising.getY()
                    + " z=" + rising.getZ()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "conveyor1")
    public static void extractorBeltInserterChainDelivers(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        helper.getLevel().setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(pos.east(), CraneRegistration.CRANE_EXTRACTOR.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.EAST));
        belt(helper, pos.east(2), Direction.WEST);
        belt(helper, pos.east(3), Direction.WEST);
        helper.getLevel().setBlockAndUpdate(pos.east(4), CraneRegistration.CRANE_INSERTER.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.WEST));
        helper.getLevel().setBlockAndUpdate(pos.east(5), Blocks.CHEST.defaultBlockState());

        Container source = (Container) helper.getLevel().getBlockEntity(pos);
        Container target = (Container) helper.getLevel().getBlockEntity(pos.east(5));
        CraneInserterEntity inserter = (CraneInserterEntity) helper.getLevel().getBlockEntity(pos.east(4));
        var extractor = (com.hbm.port.block.crane.CraneExtractorEntity) helper.getLevel().getBlockEntity(pos.east());
        if (source == null || target == null || inserter == null || extractor == null) {
            helper.fail("Extractor chain block entities are missing"); return;
        }
        CraneInserterBlock inserterBlock = (CraneInserterBlock) CraneRegistration.CRANE_INSERTER.get();
        EntityMovingItem probe = moving(helper, 0.0D, 0.0D, 0.0D, new ItemStack(Items.STONE));
        if (inserterBlock.canItemEnter(helper.getLevel(), pos.east(4), Direction.EAST, probe)
                || !inserterBlock.canItemEnter(helper.getLevel(), pos.east(4), Direction.WEST, probe)) {
            helper.fail("The inserter does not accept items only from its facing side"); return;
        }

        source.setItem(0, new ItemStack(Items.STONE, 5));
        if (!extractor.pull(source, Direction.WEST, 1)) {
            helper.fail("The extractor sent nothing onto the belt"); return;
        }
        List<EntityMovingItem> travelling = movingAt(helper.getLevel(), pos.east(2));
        if (travelling.size() != 1) { helper.fail("No moving item spawned on the first belt"); return; }
        tickUntilRemoved(travelling.get(0), 120);
        if (!travelling.get(0).isRemoved() || countOf(target, Items.STONE) != 1 || !inserter.isEmpty()
                || source.getItem(0).getCount() != 4) {
            helper.fail("The item did not ride the belts into the target chest through the inserter"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "conveyor1")
    public static void grabberMovesBeltItemsBetweenBelts(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        belt(helper, pos, Direction.EAST);
        helper.getLevel().setBlockAndUpdate(pos.east(), CraneRegistration.CRANE_GRABBER.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.EAST));
        belt(helper, pos.east(2), Direction.EAST);
        var grabber = (CraneGrabberEntity) helper.getLevel().getBlockEntity(pos.east());
        if (grabber == null) { helper.fail("Grabber was not created"); return; }

        EntityMovingItem lane = new EntityMovingItem(helper.getLevel());
        lane.setItemStack(new ItemStack(Items.STONE, 7));
        lane.setPos(pos.east(2).getX() + 0.9D, pos.getY() + 0.25D, pos.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(lane);
        for (int i = 0; i < 10; i++) lane.tick();
        if (lane.isRemoved() || lane.getX() >= pos.east(2).getX() + 0.8125D) {
            helper.fail("The lane item did not travel into the grabber scan box, x=" + lane.getX()); return;
        }
        if (grabber.grab(1) != 7 || !lane.isRemoved()) {
            helper.fail("The grabber did not take the whole travelling stack"); return;
        }
        List<EntityMovingItem> respawned = movingAt(helper.getLevel(), pos);
        if (respawned.size() != 1 || respawned.get(0).getItemStack().getCount() != 7) {
            helper.fail("The grabbed stack did not respawn on the output belt"); return;
        }
        EntityMovingItem next = respawned.get(0);
        double startX = next.getX();
        for (int i = 0; i < 16; i++) next.tick();
        if (next.isRemoved() || next.getX() >= startX - 0.5D) {
            helper.fail("The respawned item did not travel away from the grabber, x=" + next.getX()); return;
        }

        EntityMovingItem second = new EntityMovingItem(helper.getLevel());
        second.setItemStack(new ItemStack(Items.DIRT, 3));
        second.setPos(pos.east(2).getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(second);
        grabber.tick();
        if (second.isRemoved() || second.getItemStack().getCount() != 3) {
            helper.fail("The grabber grabbed during its cooldown"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "conveyor1")
    public static void routerSortsItemsAndPackages(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        belt(helper, pos, Direction.WEST);
        helper.getLevel().setBlockAndUpdate(pos.east(), CraneRegistration.CRANE_ROUTER.get()
                .defaultBlockState());
        belt(helper, pos.east().north(), Direction.SOUTH);
        belt(helper, pos.east(2), Direction.WEST);
        var router = (CraneRouterEntity) helper.getLevel().getBlockEntity(pos.east());
        if (router == null) { helper.fail("Router was not created"); return; }
        router.modes[Direction.NORTH.get3DDataValue()] = CraneRouterEntity.MODE_WHITELIST;
        router.modes[Direction.EAST.get3DDataValue()] = CraneRouterEntity.MODE_WILDCARD;
        router.setItem(Direction.NORTH.get3DDataValue() * CraneRouterEntity.PATTERN_SLOTS, new ItemStack(Items.DIRT));
        router.patterns[Direction.NORTH.get3DDataValue()].modes()[0] =
                com.hbm.port.block.crane.CranePatternMatcher.MODE_EXACT;

        EntityMovingItem dirt = registeredItem(helper, pos.getX() + 0.5D, pos.getY() + 0.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.DIRT, 5));
        tickUntilRemoved(dirt, 80);
        if (!dirt.isRemoved()) { helper.fail("The dirt item never entered the router"); return; }
        List<EntityMovingItem> north = movingAt(helper.getLevel(), pos.east().north());
        if (north.size() != 1 || !north.get(0).getItemStack().is(Items.DIRT)
                || north.get(0).getItemStack().getCount() != 5) {
            helper.fail("The router did not spawn the dirt on the north belt"); return;
        }
        EntityMovingItem routed = north.get(0);
        double startZ = routed.getZ();
        for (int i = 0; i < 16; i++) routed.tick();
        if (routed.isRemoved() || routed.getZ() >= startZ - 0.5D) {
            helper.fail("The routed item did not travel north, z=" + routed.getZ()); return;
        }
        routed.discard();

        EntityMovingPackage pack = new EntityMovingPackage(helper.getLevel());
        pack.setItemStacks(new ItemStack[]{new ItemStack(Items.STONE, 2), new ItemStack(Items.DIRT, 1)});
        pack.setPos(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(pack);
        tickUntilRemoved(pack, 80);
        List<EntityMovingPackage> northPacks = packagesAt(helper.getLevel(), pos.east().north());
        List<EntityMovingPackage> eastPacks = packagesAt(helper.getLevel(), pos.east(2));
        if (!pack.isRemoved() || northPacks.size() != 1 || northPacks.get(0).getItemStacks().length != 1
                || !northPacks.get(0).getItemStacks()[0].is(Items.DIRT)
                || eastPacks.size() != 1 || eastPacks.get(0).getItemStacks().length != 1
                || !eastPacks.get(0).getItemStacks()[0].is(Items.STONE)) {
            helper.fail("The router did not package-split onto the north and east belts"); return;
        }

        router.modes[Direction.NORTH.get3DDataValue()] = CraneRouterEntity.MODE_NONE;
        router.modes[Direction.EAST.get3DDataValue()] = CraneRouterEntity.MODE_NONE;
        router.routeItem(new ItemStack(Items.SAND, 1));
        List<ItemEntity> dropped = droppedNear(helper.getLevel(), pos.east(), 0.75D);
        if (countDropped(dropped, Items.SAND) != 1) {
            helper.fail("An unsortable item was not dropped at the router"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "conveyor1")
    public static void boxerUnboxerInserterChainAndFluidPackages(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        helper.getLevel().setBlockAndUpdate(pos, CraneRegistration.CRANE_BOXER.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.WEST));
        belt(helper, pos.east(), Direction.WEST);
        helper.getLevel().setBlockAndUpdate(pos.east(2), CraneRegistration.CRANE_UNBOXER.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.EAST));
        belt(helper, pos.east(3), Direction.WEST);
        helper.getLevel().setBlockAndUpdate(pos.east(4), CraneRegistration.CRANE_INSERTER.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.WEST));
        helper.getLevel().setBlockAndUpdate(pos.east(5), Blocks.CHEST.defaultBlockState());
        var boxer = (CraneBoxerEntity) helper.getLevel().getBlockEntity(pos);
        var unboxer = (CraneUnboxerEntity) helper.getLevel().getBlockEntity(pos.east(2));
        Container chest = (Container) helper.getLevel().getBlockEntity(pos.east(5));
        if (boxer == null || unboxer == null || chest == null) {
            helper.fail("Boxer chain block entities are missing"); return;
        }

        /* Fluid packaging: full fluid-container stacks are boxed unchanged, NBT included. */
        boxer.mode = CraneBoxerEntity.MODE_4;
        for (int i = 0; i < 4; i++) boxer.setItem(i, new ItemStack(Items.WATER_BUCKET));
        boxer.getItem(1).getOrCreateTag().putString("probe", "fluid");
        if (!boxer.packFullStacks()) { helper.fail("The boxer refused four full fluid stacks"); return; }
        List<EntityMovingPackage> packed = packagesAt(helper.getLevel(), pos.east());
        if (packed.size() != 1 || packed.get(0).getItemStacks().length != 4) {
            helper.fail("No fluid package spawned on the belt"); return;
        }
        EntityMovingPackage fluidPack = packed.get(0);
        for (ItemStack stack : fluidPack.getItemStacks()) {
            if (!stack.is(Items.WATER_BUCKET) || stack.getCount() != 1) {
                helper.fail("A fluid stack was altered by packaging"); return;
            }
        }
        if (!"fluid".equals(fluidPack.getItemStacks()[2].getTag().getString("probe"))) {
            helper.fail("The tagged fluid bucket lost its NBT in the reversed package"); return;
        }
        EntityMovingPackage restored = new EntityMovingPackage(helper.getLevel());
        restored.load(fluidPack.saveWithoutId(new CompoundTag()));
        if (!ItemStack.matches(restored.getItemStacks()[2], fluidPack.getItemStacks()[2])) {
            helper.fail("The fluid package did not survive NBT"); return;
        }
        tickUntilRemoved(fluidPack, 80);
        if (!fluidPack.isRemoved()) { helper.fail("The fluid package never reached the unboxer"); return; }
        for (int i = 0; i < 4; i++) {
            if (!unboxer.getItem(i).is(Items.WATER_BUCKET)) {
                helper.fail("The unboxer did not unpack the fluid package"); return;
            }
        }

        unboxer.setItem(CraneUnboxerEntity.SLOT_STACK, new ItemStack(CraneRegistration.UPGRADE_STACK_1.get()));
        if (!unboxer.ejectTick()) { helper.fail("The unboxer ejected no fluid stack"); return; }
        List<EntityMovingItem> fluids = movingAt(helper.getLevel(), pos.east(3));
        if (fluids.size() != 1 || !fluids.get(0).getItemStack().is(Items.WATER_BUCKET)) {
            helper.fail("No fluid moving item spawned after the unboxer"); return;
        }
        tickUntilRemoved(fluids.get(0), 80);
        if (countOf(chest, Items.WATER_BUCKET) != 1) {
            helper.fail("The fluid stack did not reach the chest through the inserter"); return;
        }

        /* Item packaging: only full stacks, reversed order, partial stacks stay behind. */
        unboxer.clearContent();
        boxer.clearContent();
        boxer.setItem(0, new ItemStack(Items.DIRT, 64));
        boxer.setItem(1, new ItemStack(Items.STONE, 64));
        boxer.setItem(2, new ItemStack(Items.SAND, 64));
        boxer.setItem(3, new ItemStack(Items.GRAVEL, 64));
        boxer.setItem(4, new ItemStack(Items.COBBLESTONE, 32));
        if (!boxer.packFullStacks()) { helper.fail("The boxer refused four full item stacks"); return; }
        if (boxer.packFullStacks()) { helper.fail("The boxer packed a partial stack"); return; }
        List<EntityMovingPackage> itemPacks = packagesAt(helper.getLevel(), pos.east());
        if (itemPacks.size() != 1) { helper.fail("No item package spawned on the belt"); return; }
        ItemStack[] contents = itemPacks.get(0).getItemStacks();
        if (!contents[0].is(Items.GRAVEL) || !contents[3].is(Items.DIRT)) {
            helper.fail("The item package is not in reversed slot order"); return;
        }
        tickUntilRemoved(itemPacks.get(0), 80);
        if (!unboxer.getItem(0).is(Items.GRAVEL) || !unboxer.getItem(3).is(Items.DIRT)) {
            helper.fail("The unboxer did not unpack the item package"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "conveyor1")
    public static void inserterPoweredDestroyerAndBlockedDrops(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        helper.getLevel().setBlockAndUpdate(pos, CraneRegistration.CRANE_INSERTER.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.WEST));
        helper.getLevel().setBlockAndUpdate(pos.east(), Blocks.CHEST.defaultBlockState());
        Container chest = (Container) helper.getLevel().getBlockEntity(pos.east());
        var inserter = (CraneInserterEntity) helper.getLevel().getBlockEntity(pos);
        CraneInserterBlock inserterBlock = (CraneInserterBlock) CraneRegistration.CRANE_INSERTER.get();
        if (chest == null || inserter == null) { helper.fail("Inserter chain was not created"); return; }

        EntityMovingItem first = moving(helper, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D,
                new ItemStack(Items.STONE, 3));
        first.enterBlock(inserterBlock, pos, Direction.WEST);
        if (!first.isRemoved() || countOf(chest, Items.STONE) != 3 || !inserter.isEmpty()) {
            helper.fail("The unpowered inserter did not deliver straight to the chest"); return;
        }

        helper.getLevel().setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        EntityMovingItem powered = moving(helper, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D,
                new ItemStack(Items.STONE, 2));
        powered.enterBlock(inserterBlock, pos, Direction.WEST);
        if (!powered.isRemoved() || countOf(chest, Items.STONE) != 3 || countOf(inserter, Items.STONE) != 2) {
            helper.fail("The powered inserter did not buffer instead of delivering"); return;
        }

        for (int i = 0; i < CraneInserterEntity.INVENTORY_SIZE; i++) {
            inserter.setItem(i, new ItemStack(Items.STONE, 64));
        }
        EntityMovingItem voided = moving(helper, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D,
                new ItemStack(Items.STONE, 1));
        voided.enterBlock(inserterBlock, pos, Direction.WEST);
        if (!voided.isRemoved() || countDropped(droppedNear(helper.getLevel(), pos, 1.5D), Items.STONE) != 0) {
            helper.fail("The destroyer inserter did not void the overflow"); return;
        }
        inserter.destroyer = false;
        EntityMovingItem dropped = moving(helper, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D,
                new ItemStack(Items.DIRT, 1));
        dropped.enterBlock(inserterBlock, pos, Direction.WEST);
        if (!dropped.isRemoved() || countDropped(droppedNear(helper.getLevel(), pos, 1.5D), Items.DIRT) != 1) {
            helper.fail("The non-destroyer inserter did not drop the overflow"); return;
        }
        helper.getLevel().setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());

        /* Still-blocked: a belt ending at a solid wall drops its load instead of losing it. */
        BlockPos wallLine = pos.south(3);
        for (int i = 0; i < 3; i++) belt(helper, wallLine.east(i), Direction.WEST);
        helper.getLevel().setBlockAndUpdate(wallLine.east(3), Blocks.STONE.defaultBlockState());
        EntityMovingItem blocked = moving(helper, wallLine.getX() + 0.5D, wallLine.getY() + 0.25D,
                wallLine.getZ() + 0.5D, new ItemStack(Items.GRAVEL, 6));
        for (int i = 0; i < 100 && !blocked.isRemoved(); i++) blocked.tick();
        List<ItemEntity> wallDrops = droppedNear(helper.getLevel(), wallLine.east(3), 1.5D);
        if (!blocked.isRemoved() || countDropped(wallDrops, Items.GRAVEL) != 6
                || wallDrops.stream().filter(drop -> drop.getItem().is(Items.GRAVEL)).findFirst()
                        .map(drop -> drop.lifespan).orElse(-1) != 1200) {
            helper.fail("The blocked belt item was not dropped with the original 1200 lifespan"); return;
        }
        for (ItemEntity drop : wallDrops) drop.discard();

        EntityMovingPackage blockedPack = new EntityMovingPackage(helper.getLevel());
        blockedPack.setItemStacks(new ItemStack[]{new ItemStack(Items.DIRT, 2), new ItemStack(Items.SAND, 1)});
        blockedPack.setPos(wallLine.getX() + 0.5D, wallLine.getY() + 0.25D, wallLine.getZ() + 0.5D);
        for (int i = 0; i < 100 && !blockedPack.isRemoved(); i++) blockedPack.tick();
        List<ItemEntity> packDrops = droppedNear(helper.getLevel(), wallLine.east(3), 1.5D);
        if (!blockedPack.isRemoved() || countDropped(packDrops, Items.DIRT) != 2
                || countDropped(packDrops, Items.SAND) != 1) {
            helper.fail("The blocked package did not spill both stacks"); return;
        }
        for (ItemEntity drop : packDrops) drop.discard();

        /* Breaking the belt under a load drops it on the next tick. */
        BlockPos breakPos = pos.south(5);
        belt(helper, breakPos, Direction.WEST);
        EntityMovingItem doomed = moving(helper, breakPos.getX() + 0.5D, breakPos.getY() + 0.25D,
                breakPos.getZ() + 0.5D, new ItemStack(Items.STONE, 4));
        for (int i = 0; i < 8; i++) doomed.tick();
        helper.getLevel().destroyBlock(breakPos, false);
        doomed.tick();
        if (!doomed.isRemoved() || countDropped(droppedNear(helper.getLevel(), breakPos, 1.5D), Items.STONE) != 4) {
            helper.fail("Breaking the belt did not drop the riding item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "conveyor1")
    public static void splitterAndPartitionerRideTheNetwork(GameTestHelper helper) {
        BlockPos pos = base(helper);
        clear(helper, pos, 6);
        belt(helper, pos, Direction.WEST);
        helper.getLevel().setBlockAndUpdate(pos.east(), CraneRegistration.CRANE_SPLITTER.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.SOUTH));
        belt(helper, pos.east(2), Direction.WEST);
        var splitter = (CraneSplitterEntity) helper.getLevel().getBlockEntity(pos.east());
        if (splitter == null) { helper.fail("Splitter was not created"); return; }

        EntityMovingItem input = registeredItem(helper, pos.getX() + 0.1D, pos.getY() + 0.25D,
                pos.getZ() + 0.5D, new ItemStack(Items.STONE, 8));
        tickUntilRemoved(input, 60);
        if (!input.isRemoved()) { helper.fail("The splitter never consumed the input item"); return; }
        List<EntityMovingItem> halves = movingNear(helper.getLevel(), pos.east(), 2.5D);
        int total = 0;
        int stacks = 0;
        for (EntityMovingItem half : halves) {
            if (half.getItemStack().is(Items.STONE) && half.getItemStack().getCount() == 4) {
                stacks++;
                total += 4;
            }
            half.tick();
        }
        if (halves.size() != 2 || stacks != 2 || total != 8) {
            helper.fail("The splitter did not respawn two 4-stone halves, found " + stacks
                    + " halves of " + total + " stone"); return;
        }

        BlockPos line = pos.south(3);
        belt(helper, line, Direction.WEST);
        helper.getLevel().setBlockAndUpdate(line.east(), CraneRegistration.CRANE_PARTITIONER.get()
                .defaultBlockState().setValue(CraneBlock.FACING, Direction.WEST));
        belt(helper, line.east(2), Direction.WEST);
        var partitioner = (CranePartitionerEntity) helper.getLevel().getBlockEntity(line.east());
        if (partitioner == null) { helper.fail("Partitioner was not created"); return; }

        EntityMovingItem flesh = registeredItem(helper, line.getX() + 0.5D, line.getY() + 0.25D,
                line.getZ() + 0.5D, new ItemStack(Items.ROTTEN_FLESH, 3));
        tickUntilRemoved(flesh, 60);
        if (!flesh.isRemoved() || partitioner.getItem(0).getCount() != 3) {
            helper.fail("The flesh did not enter the partitioner queue"); return;
        }
        partitioner.tick();
        List<EntityMovingItem> batches = movingAt(helper.getLevel(), line.east());
        int fleshTotal = 0;
        for (EntityMovingItem batch : batches) {
            if (batch.getItemStack().is(Items.ROTTEN_FLESH)) fleshTotal += batch.getItemStack().getCount();
        }
        if (batches.size() != 3 || fleshTotal != 3 || !partitioner.getItem(0).isEmpty()) {
            helper.fail("The partitioner did not respawn three 1-flesh batches on itself"); return;
        }
        for (EntityMovingItem batch : batches) batch.discard();

        EntityMovingItem dirt = registeredItem(helper, line.getX() + 0.5D, line.getY() + 0.25D,
                line.getZ() + 0.5D, new ItemStack(Items.DIRT, 2));
        tickUntilRemoved(dirt, 60);
        if (!dirt.isRemoved() || !partitioner.getItem(45).is(Items.DIRT) || partitioner.getItem(45).getCount() != 2) {
            helper.fail("The dirt did not land in the partitioner declog queue"); return;
        }
        helper.succeed();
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

    private static void belt(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.getLevel().setBlockAndUpdate(pos, ConveyorRegistration.CONVEYOR.get().defaultBlockState()
                .setValue(ConveyorBlockBase.FACING, facing));
    }

    private static EntityMovingItem moving(GameTestHelper helper, double x, double y, double z, ItemStack stack) {
        EntityMovingItem item = new EntityMovingItem(helper.getLevel());
        item.setItemStack(stack);
        item.setPos(x, y, z);
        return item;
    }

    private static EntityMovingItem registeredItem(GameTestHelper helper, double x, double y, double z, ItemStack stack) {
        EntityMovingItem item = moving(helper, x, y, z, stack);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static void tickUntilRemoved(EntityMovingConveyorObject entity, int maxTicks) {
        for (int i = 0; i < maxTicks && !entity.isRemoved(); i++) entity.tick();
    }

    private static List<EntityMovingItem> movingNear(net.minecraft.world.level.Level level, BlockPos pos, double radius) {
        return level.getEntitiesOfClass(EntityMovingItem.class, new AABB(pos).inflate(radius));
    }

    private static List<EntityMovingPackage> packagesNear(net.minecraft.world.level.Level level, BlockPos pos, double radius) {
        return level.getEntitiesOfClass(EntityMovingPackage.class, new AABB(pos).inflate(radius));
    }

    /** Moving items whose position cell is exactly {@code cell} (neighbouring cells excluded). */
    private static List<EntityMovingItem> movingAt(net.minecraft.world.level.Level level, BlockPos cell) {
        return movingNear(level, cell, 0.75D).stream()
                .filter(item -> BlockPos.containing(item.position()).equals(cell)).toList();
    }

    private static List<EntityMovingPackage> packagesAt(net.minecraft.world.level.Level level, BlockPos cell) {
        return packagesNear(level, cell, 0.75D).stream()
                .filter(item -> BlockPos.containing(item.position()).equals(cell)).toList();
    }

    private static List<ItemEntity> droppedNear(net.minecraft.world.level.Level level, BlockPos pos, double radius) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(radius));
    }

    private static int countDropped(List<ItemEntity> drops, net.minecraft.world.item.Item item) {
        int total = 0;
        for (ItemEntity drop : drops) if (drop.getItem().is(item)) total += drop.getItem().getCount();
        return total;
    }

    private static int countOf(Container container, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).is(item)) total += container.getItem(i).getCount();
        }
        return total;
    }

    private static int countOf(Player player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) total += player.getInventory().getItem(i).getCount();
        }
        return total;
    }

    private static boolean near(double actual, double expected) {
        return Math.abs(actual - expected) < 1.0E-6D;
    }
}
