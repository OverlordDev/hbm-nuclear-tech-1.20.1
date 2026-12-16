package com.hbm.port.entity.train;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.block.rails.IRailNTM.MoveContext;
import com.hbm.port.block.rails.IRailNTM.RailCheckType;
import com.hbm.port.block.rails.IRailNTM.TrackGauge;
import com.hbm.port.block.rails.RailDummyBlock;
import com.hbm.port.block.rails.RailVec3;
import com.hbm.port.block.rails.RailsRegistration;
import com.hbm.port.entity.train.EntityRailCarBase.BoundingBoxDummyEntity;
import com.hbm.port.entity.train.EntityRailCarBase.LogicalTrainUnit;
import com.hbm.port.entity.train.EntityRailCarRidable.SeatDummyEntity;
import com.hbm.port.entity.train.ItemTrain.EnumTrainType;
import com.hbm.port.machine.battery.BatteryRegistration;
import java.io.InputStream;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Contract tests for the ported train system (batch {@code train1}). */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TrainGameTests {
    private static final double EPS = 2.0E-3D;

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, name);
    }

    private static void near(GameTestHelper h, double actual, double expected, String what) {
        h.assertTrue(Math.abs(actual - expected) <= EPS, what + " expected " + expected + " got " + actual);
    }

    private static Player placeRail(GameTestHelper h, Block block, BlockPos placedAbs, float yaw) {
        Player player = h.makeMockPlayer();
        player.setYRot(yaw);
        ItemStack stack = new ItemStack(block.asItem());
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(placedAbs), Direction.UP, placedAbs, false));
        ((BlockItem) stack.getItem()).place(context);
        return player;
    }

    /** Places standard straights facing SOUTH with cores at x=8, z = coreZs. */
    private static BlockPos origin(GameTestHelper h) {
        return h.absolutePos(BlockPos.ZERO);
    }

    private static void placeSouthStraights(GameTestHelper h, int... coreZs) {
        BlockPos o = origin(h);
        Block straight = RailsRegistration.RAIL_LARGE_STRAIGHT.get();
        for (int z : coreZs) placeRail(h, straight, o.offset(8, 1, z + 2), 180.0F);
    }

    /** Snaps a train onto a rail the way {@code ItemTrain} does and registers its LTU/render pos. */
    private static <T extends EntityRailCarBase> T spawnSnapped(GameTestHelper h, T train, Vec3 hit, float yaw) {
        train.setPos(hit.x(), hit.y(), hit.z());
        train.setYRot(yaw);
        BlockPos anchor = train.getCurrentAnchorPos();
        RailVec3 core = train.getRelPosAlongRail(anchor, 0.0D, new MoveContext(RailCheckType.CORE, 0.0D));
        h.assertTrue(core != null, "spawn snap failed at " + hit);
        train.setPos(core.x, core.y, core.z);
        RailVec3 front = train.getRelPosAlongRail(anchor, train.getLengthSpan(),
                new MoveContext(RailCheckType.FRONT, train.getCollisionSpan() - train.getLengthSpan()));
        RailVec3 back = train.getRelPosAlongRail(anchor, -train.getLengthSpan(),
                new MoveContext(RailCheckType.BACK, train.getCollisionSpan() - train.getLengthSpan()));
        h.assertTrue(front != null && back != null, "spawn bogies failed at " + hit);
        h.getLevel().addFreshEntity(train);
        LogicalTrainUnit ltu = LogicalTrainUnit.generateTrain(train);
        ltu.setRenderPos(train, front, back);
        return train;
    }

    private static int countIn(GameTestHelper h, Class<? extends Entity> type, Entity near) {
        AABB box = near.getBoundingBox().inflate(4.0D, 4.0D, 4.0D);
        return h.getLevel().getEntitiesOfClass(type, box).size();
    }

    @GameTest(template = "empty", batch = "train1")
    public static void registrationValuesAndNbt(GameTestHelper h) {
        var level = h.getLevel();
        h.assertTrue(ForgeRegistries.ENTITY_TYPES.getValue(id("entity_ntm_cargo_tram"))
                == TrainRegistration.CARGO_TRAM.get(), "tram entity id");
        h.assertTrue(ForgeRegistries.ENTITY_TYPES.getValue(id("entity_ntm_cargo_tram_trailer"))
                == TrainRegistration.CARGO_TRAM_TRAILER.get(), "trailer entity id");
        h.assertTrue(ForgeRegistries.ENTITY_TYPES.getValue(id("entity_ntm_seat_dummy"))
                == TrainRegistration.SEAT_DUMMY.get(), "seat dummy id");
        h.assertTrue(ForgeRegistries.ENTITY_TYPES.getValue(id("entity_ntm_bounding_dummy"))
                == TrainRegistration.BOUNDING_DUMMY.get(), "bounding dummy id");
        h.assertTrue(TrainRegistration.CARGO_TRAM.get().getDimensions().width == 5.0F
                && TrainRegistration.CARGO_TRAM.get().getDimensions().height == 2.0F, "tram size 5x2");
        h.assertTrue(TrainRegistration.CARGO_TRAM_TRAILER.get().getDimensions().width == 5.0F
                && TrainRegistration.CARGO_TRAM_TRAILER.get().getDimensions().height == 2.0F, "trailer size 5x2");
        h.assertTrue(TrainRegistration.SEAT_DUMMY.get().getDimensions().width == 0.5F
                && TrainRegistration.SEAT_DUMMY.get().getDimensions().height == 0.1F, "seat dummy size");
        h.assertTrue(TrainRegistration.BOUNDING_DUMMY.get().getDimensions().width == 2.0F
                && TrainRegistration.BOUNDING_DUMMY.get().getDimensions().height == 1.0F, "bounding dummy size");
        h.assertTrue(ForgeRegistries.ITEMS.getValue(id("train")) == TrainRegistration.TRAIN.get(), "train item id");
        h.assertTrue(ForgeRegistries.ITEMS.getValue(id("train_cargo_tram_trailer"))
                == TrainRegistration.TRAIN_CARGO_TRAM_TRAILER.get(), "trailer item id");
        h.assertTrue(ForgeRegistries.ITEMS.getValue(id("coupling_tool"))
                == TrainRegistration.COUPLING_TOOL.get(), "coupling tool id");
        h.assertTrue(TrainRegistration.TRAIN.get().getMaxStackSize() == 1
                && TrainRegistration.TRAIN_CARGO_TRAM_TRAILER.get().getMaxStackSize() == 1
                && TrainRegistration.COUPLING_TOOL.get().getMaxStackSize() == 1, "item stack sizes 1");
        h.assertTrue(((ItemTrain) TrainRegistration.TRAIN.get()).type() == EnumTrainType.CARGO_TRAM
                && ((ItemTrain) TrainRegistration.TRAIN_CARGO_TRAM_TRAILER.get()).type()
                == EnumTrainType.CARGO_TRAM_TRAILER, "item kinds");

        TrainCargoTram tram = new TrainCargoTram(level);
        h.assertTrue(tram.getContainerSize() == 29 && tram.getMaxPower() == 1000 && tram.getPowerConsumption() == 10
                && tram.getChargeSlot() == 28 && tram.hasChargeSlot(), "tram power/slots");
        h.assertTrue(tram.getPoweredAcceleration() == 0.01D && tram.getPassivBrake() == 0.95D
                && tram.getMaxPoweredSpeed() == 0.5D && tram.getMaxRailSpeed() == 1.0D, "tram speeds");
        h.assertTrue(tram.getGauge() == TrackGauge.STANDARD && tram.getLengthSpan() == 1.5D
                && tram.getCollisionSpan() == 2.5D && tram.getCouplingDist(EntityRailCarBase.TrainCoupling.FRONT) == 2.75D
                && tram.getCouplingDist(null) == 0.0D, "tram spans/coupling");
        h.assertTrue(!tram.shouldRiderSit() && tram.getPassengerSeats().length == 2
                && tram.getDummies().length == 3, "tram seats/dummies");
        TrainCargoTramTrailer trailer = new TrainCargoTramTrailer(level);
        h.assertTrue(trailer.getContainerSize() == 45 && trailer.getCurrentSpeed() == 0.0D
                && trailer.getMaxRailSpeed() == 1.0D && trailer.getGauge() == TrackGauge.STANDARD, "trailer values");

        tram.setItem(0, new ItemStack(Items.STICK, 7));
        tram.setItem(5, new ItemStack(Items.COBBLESTONE, 3));
        tram.setPower(555);
        CompoundTag tag = new CompoundTag();
        tram.saveWithoutId(tag);
        TrainCargoTram copy = new TrainCargoTram(level);
        copy.load(tag);
        h.assertTrue(copy.getItem(0).is(Items.STICK) && copy.getItem(0).getCount() == 7
                && copy.getItem(5).is(Items.COBBLESTONE) && copy.getItem(5).getCount() == 3, "cargo NBT roundtrip");
        h.assertTrue(copy.getPower() == 0, "power is not saved (original behaviour)");

        BoundingBoxDummyEntity dummy = new BoundingBoxDummyEntity(level);
        CompoundTag dummyTag = new CompoundTag();
        dummy.saveWithoutId(dummyTag);
        dummy.load(dummyTag);
        h.assertTrue(dummy.isRemoved(), "bounding dummy discards itself on NBT load");
        SeatDummyEntity seat = new SeatDummyEntity(level);
        CompoundTag seatTag = new CompoundTag();
        seat.saveWithoutId(seatTag);
        seat.load(seatTag);
        h.assertTrue(seat.isRemoved(), "seat dummy discards itself on NBT load");
        h.succeed();
    }

    @GameTest(template = "oil_layout", batch = "train1")
    public static void straightTravelExactAndUpdateMotion(GameTestHelper h) {
        BlockPos o = origin(h);
        placeSouthStraights(h, 4, 9, 14);
        TrainCargoTram tram = spawnSnapped(h, new TrainCargoTram(h.getLevel()),
                new Vec3(o.getX() + 8.4D, o.getY() + 1.1D, o.getZ() + 5.3D), 180.0F);
        near(h, tram.getX(), o.getX() + 8.0D, "snap x");
        near(h, tram.getY(), o.getY() + 1.1875D, "snap y");
        near(h, tram.getZ(), o.getZ() + 5.3D, "snap z");
        railVecNear(h, tram.getRelPosAlongRail(tram.getCurrentAnchorPos(), 1.0D,
                new MoveContext(RailCheckType.CORE, 0.0D)), o.getX() + 8.0D, o.getY() + 1.1875D, o.getZ() + 4.3D,
                "rel travel 1.0 north");
        Player driver = h.makeMockPlayer();
        h.assertTrue(driver.startRiding(tram, true), "driver mounts");
        double z0 = tram.getZ();
        tram.engineSpeed = 0.0D;
        for (int i = 0; i < 5; i++) {
            driver.zza = 1.0F;
            EntityRailCarBase.updateMotion(h.getLevel());
        }
        near(h, z0 - tram.getZ(), 0.15D, "5 ticks accel 0.01..0.05 travel");
        near(h, tram.getX(), o.getX() + 8.0D, "travel x stays");
        near(h, Math.abs(tram.getYRot()), 180.0D, "travel yaw north (generateYaw gives -180)");
        near(h, tram.cachedSpeed, 0.05D, "cached speed");
        h.succeed();
    }

    @GameTest(template = "oil_layout", batch = "train1")
    public static void curveTravelExactAndIntegration(GameTestHelper h) {
        BlockPos o = origin(h);
        BlockPos k = o.offset(9, 1, 8);
        placeRail(h, RailsRegistration.RAIL_LARGE_STRAIGHT.get(), o.offset(9, 1, 13), 180.0F);
        placeRail(h, RailsRegistration.RAIL_LARGE_CURVE.get(), k, 180.0F);
        placeRail(h, RailsRegistration.RAIL_LARGE_STRAIGHT.get(), o.offset(0, 1, 5), 270.0F);
        TrainCargoTram tram = spawnSnapped(h, new TrainCargoTram(h.getLevel()),
                new Vec3(k.getX() + 0.4D, k.getY() + 0.1D, k.getZ() + 3.4D), 180.0F);
        double halfArc = 4.0D * Math.PI / 2.0D / 2.0D;
        tram.setPos(k.getX(), k.getY() + 0.1875D, k.getZ() + 2.5D);
        tram.setYRot(180.0F);
        RailVec3 end = tram.getRelPosAlongRail(new BlockPos(k.getX(), k.getY(), k.getZ() + 2), 1.5D + halfArc,
                new MoveContext(RailCheckType.CORE, 0.0D));
        railVecNear(h, end, k.getX() - 1.17157287525381D, k.getY() + 0.1875D, k.getZ() - 1.82842712474619D,
                "curve half arc");
        tram.setPos(k.getX(), k.getY() + 0.1875D, k.getZ() + 2.5D);
        tram.setYRot(180.0F);
        tram.renderX = tram.getX();
        tram.renderY = tram.getY();
        tram.renderZ = tram.getZ();
        for (int i = 0; i < 25 && tram.isOnRail; i++) {
            tram.engineSpeed = 0.3D;
            EntityRailCarBase.updateMotion(h.getLevel());
        }
        h.assertTrue(tram.isOnRail && tram.getX() < k.getX() - 2.0D && tram.getZ() < k.getZ() - 0.5D,
                "curve integration pos " + tram.getX() + "," + tram.getY() + "," + tram.getZ()
                        + " yaw " + tram.getYRot() + " onRail " + tram.isOnRail);
        h.succeed();
    }

    @GameTest(template = "oil_layout", batch = "train1")
    public static void switchWaypointTravelToggleAndItemGuard(GameTestHelper h) {
        BlockPos o = origin(h);
        BlockPos core = o.offset(8, 1, 8);
        placeRail(h, RailsRegistration.RAIL_LARGE_SWITCH.get(), core.relative(Direction.SOUTH, 7), 180.0F);
        TrainCargoTram tram = spawnSnapped(h, new TrainCargoTram(h.getLevel()),
                new Vec3(core.getX() + 0.2D, core.getY() + 0.1D, core.getZ() + 0.5D), 0.0F);
        railVecNear(h, tram.getRelPosAlongRail(core, 2.0D, new MoveContext(RailCheckType.CORE, 0.0D)),
                core.getX(), core.getY() + 0.1875D, core.getZ() + 2.5D, "switch main travel");
        var be = (com.hbm.port.block.rails.RailCoreBlockEntity) h.getLevel().getBlockEntity(core);
        h.assertTrue(be != null && !be.isSwitched, "switch starts on main");
        Player player = h.makeMockPlayer();
        player.getInventory().setItem(0, TrainRegistration.trainStack(EnumTrainType.CARGO_TRAM));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(core), Direction.UP, core, false);
        InteractionResult guarded = h.getLevel().getBlockState(core).use(h.getLevel(), player,
                InteractionHand.MAIN_HAND, hit);
        h.assertTrue(guarded == InteractionResult.PASS && !be.isSwitched, "train item guard blocks toggle");
        player.getInventory().setItem(0, ItemStack.EMPTY);
        InteractionResult toggled = h.getLevel().getBlockState(core).use(h.getLevel(), player,
                InteractionHand.MAIN_HAND, hit);
        h.assertTrue(toggled == InteractionResult.SUCCESS && be.isSwitched, "click toggles to side");
        double nodeX = core.getX() + 0.5D - 4.25D;
        double nodeZ = core.getZ() + 0.5D - 0.5D;
        double seg1 = Math.sqrt(1.0D + 0.3125D * 0.3125D);
        double ux = 0.3125D / seg1;
        double uz = 1.0D / seg1;
        double startX = nodeX + ux * 0.1D;
        double startZ = nodeZ + uz * 0.1D;
        float yaw = EntityRailCarBase.generateYaw(
                new RailVec3(startX + ux, 0.0D, startZ + uz), new RailVec3(startX - ux, 0.0D, startZ - uz));
        tram.setPos(startX, core.getY() + 0.1875D, startZ);
        tram.setYRot(yaw);
        tram.renderX = tram.getX();
        tram.renderY = tram.getY();
        tram.renderZ = tram.getZ();
        RailVec3 side = tram.getRelPosAlongRail(tram.getCurrentAnchorPos(), 2.0D,
                new MoveContext(RailCheckType.CORE, 0.0D));
        double seg2 = Math.sqrt(1.0D + 0.5625D * 0.5625D);
        double frac = (2.0D - (seg1 - 0.1D)) / seg2;
        double expectX = core.getX() + 0.5D - 3.9375D + 0.5625D * frac;
        double expectZ = core.getZ() + 0.5D + 0.5D + 1.0D * frac;
        h.assertTrue(side != null && !Double.isNaN(side.x) && !Double.isNaN(side.z),
                "switch side travel result " + side + " anchor " + tram.getCurrentAnchorPos()
                        + " block " + h.getLevel().getBlockState(tram.getCurrentAnchorPos()));
        railVecNear(h, side, expectX, core.getY() + 0.1875D, expectZ, "switch side travel after toggle");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "train1")
    public static void brakingAccelerationPowerAndFuel(GameTestHelper h) {
        var level = h.getLevel();
        TrainCargoTram tram = new TrainCargoTram(level);
        tram.setPos(h.absolutePos(new BlockPos(1, 1, 1)).getCenter());
        level.addFreshEntity(tram);
        Player driver = h.makeMockPlayer();
        h.assertTrue(driver.startRiding(tram, true), "driver mounts");
        driver.zza = 1.0F;
        near(h, tram.getCurrentSpeed(), 0.01D, "accel tick 1");
        near(h, tram.getCurrentSpeed(), 0.02D, "accel tick 2");
        near(h, tram.getCurrentSpeed(), 0.03D, "accel tick 3");
        h.assertTrue(tram.getPower() == 0 && tram.canAccelerate(), "electric quirk: runs at 0 power, consumeFuel no-op");
        driver.zza = 0.0F;
        tram.engineSpeed = 0.05D;
        h.assertTrue(tram.shouldUseEngineBrake(driver), "engine brake below 0.1");
        near(h, tram.getCurrentSpeed(), 0.0475D, "engine brake multiplies 0.95");
        tram.engineSpeed = 0.5D;
        h.assertTrue(!tram.shouldUseEngineBrake(driver), "no engine brake at 0.5");
        near(h, tram.getCurrentSpeed(), 0.5D, "coasts without brake at >=0.1 (original)");
        driver.zza = -1.0F;
        near(h, tram.getCurrentSpeed(), 0.49D, "reverse accel");
        tram.engineSpeed = 10.0D;
        driver.zza = 1.0F;
        near(h, tram.getCurrentSpeed(), 0.5D, "clamped to powered max");
        driver.stopRiding();
        tram.engineSpeed = 0.5D;
        near(h, tram.getCurrentSpeed(), 0.475D, "passive brake without rider");

        ItemStack potato = new ItemStack(BatteryRegistration.BATTERY_POTATO.get());
        tram.setPower(0);
        tram.setItem(28, potato);
        tram.tick();
        h.assertTrue(tram.getPower() == 100, "battery charges 100/tick got " + tram.getPower());
        h.assertTrue(((IBatteryItem) potato.getItem()).getCharge(potato) == 900L, "battery discharged 100");
        tram.tick();
        h.assertTrue(tram.getPower() == 200, "battery charges second tick");
        tram.setItem(28, new ItemStack(BatteryRegistration.BATTERY_CREATIVE.get()));
        tram.setPower(0);
        tram.tick();
        h.assertTrue(tram.getPower() == tram.getMaxPower(), "creative battery fills to max");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "train1")
    public static void cargoInventoryMenusAndSeats(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = h.absolutePos(new BlockPos(1, 1, 1));
        TrainCargoTram tram = new TrainCargoTram(level);
        tram.setPos(p.getX() + 0.5D, p.getY() + 0.2D, p.getZ() + 0.5D);
        tram.renderX = tram.getX();
        tram.renderY = tram.getY();
        tram.renderZ = tram.getZ();
        level.addFreshEntity(tram);
        tram.setItem(0, new ItemStack(Items.COBBLESTONE, 100));
        h.assertTrue(tram.getItem(0).getCount() == 64, "stack limit caps at 64");
        tram.setItem(1, new ItemStack(Items.STICK, 5));
        h.assertTrue(tram.countOccupiedSlots() == 2, "occupied count");
        h.assertTrue(tram.removeItem(1, 2).getCount() == 2 && tram.getItem(1).getCount() == 3, "removeItem splits");
        h.assertTrue(tram.removeItemNoUpdate(1).getCount() == 3 && tram.getItem(1).isEmpty(), "removeItemNoUpdate");
        Player player = h.makeMockPlayer();
        player.setPos(tram.getX(), tram.getY(), tram.getZ());
        h.assertTrue(tram.stillValid(player), "stillValid near");
        player.setPos(tram.getX() + 100.0D, tram.getY(), tram.getZ());
        h.assertTrue(!tram.stillValid(player), "stillValid far (>8 blocks)");
        player.setPos(tram.getX(), tram.getY(), tram.getZ());
        TrainCargoTramMenu menu = new TrainCargoTramMenu(1, player.getInventory(), tram);
        h.assertTrue(menu.slots.size() == 65 && menu.slots.get(28).getContainerSlot() == 28
                && menu.stillValid(player), "tram menu slots");
        TrainCargoTramTrailer trailer = new TrainCargoTramTrailer(level);
        trailer.setPos(tram.getX(), tram.getY(), tram.getZ());
        TrainCargoTramTrailerMenu trailerMenu = new TrainCargoTramTrailerMenu(2, player.getInventory(), trailer);
        h.assertTrue(trailerMenu.slots.size() == 81, "trailer menu slots");

        player.setPos(tram.renderX + 0.375D, tram.renderY + 0.8D, tram.renderZ + 0.5D);
        player.setXRot(90.0F);
        player.setYRot(0.0F);
        h.assertTrue(tram.getNearestSeat(player) == -1, "driver seat nearest when looking down at it");
        h.assertTrue(tram.interact(player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS
                && player.getVehicle() == tram, "driver mounts train");
        h.assertTrue(tram.getControllingPassenger() == player, "driver is controlling passenger");
        tram.positionRider(player);
        near(h, player.getX(), tram.renderX + 0.375D, "rider pos x");
        near(h, player.getY(), tram.renderY + 2.375D, "rider pos y");
        near(h, player.getZ(), tram.renderZ + 0.5D, "rider pos z");
        player.stopRiding();

        Player passenger = h.makeMockPlayer();
        double seatX = tram.renderX + 0.5D;
        passenger.setPos(seatX, tram.renderY + 1.75D - 1.62D, tram.renderZ - 1.5D);
        passenger.setXRot(90.0F);
        h.assertTrue(tram.getNearestSeat(passenger) == 0, "passenger seat 0 nearest got "
                + tram.getNearestSeat(passenger) + " eye " + passenger.getEyePosition()
                + " view " + passenger.getViewVector(1.0F) + " yaw " + passenger.getYRot()
                + " tramYaw " + tram.getYRot()
                + " paxSeats " + tram.passengerSeats[0] + "," + tram.passengerSeats[1]);
        tram.interact(passenger, InteractionHand.MAIN_HAND);
        SeatDummyEntity dummy = tram.passengerSeats[0];
        h.assertTrue(dummy != null && passenger.getVehicle() == dummy && dummy.seatIndex() == 0
                && dummy.trainId() == tram.getId(), "passenger seat dummy spawned and mounted");
        dummy.positionRider(passenger);
        near(h, passenger.getX(), tram.renderX + 0.5D, "seat rider x");
        near(h, passenger.getY(), tram.renderY + 1.75D, "seat rider y");
        passenger.stopRiding();
        tram.tick();
        h.assertTrue(tram.passengerSeats[0] == null && dummy.isRemoved(), "seat dummy cleaned up when rider leaves");
        h.succeed();
    }

    @GameTest(template = "oil_layout", batch = "train1")
    public static void couplingTramAndTrailerLinking(GameTestHelper h) {
        BlockPos o = origin(h);
        placeSouthStraights(h, 2, 7, 12);
        TrainCargoTramTrailer trailer = spawnSnapped(h, new TrainCargoTramTrailer(h.getLevel()),
                new Vec3(o.getX() + 8.4D, o.getY() + 1.1D, o.getZ() + 3.4D), 0.0F);
        TrainCargoTram tram = spawnSnapped(h, new TrainCargoTram(h.getLevel()),
                new Vec3(o.getX() + 8.4D, o.getY() + 1.1D, o.getZ() + 8.9D), 0.0F);
        Player player = h.makeMockPlayer();
        player.getInventory().setItem(0, new ItemStack(TrainRegistration.COUPLING_TOOL.get()));
        player.setPos(trailer.getX(), trailer.getY(), trailer.getZ());
        InteractionResult result = trailer.interact(player, InteractionHand.MAIN_HAND);
        h.assertTrue(trailer.coupledFront == tram && tram.coupledBack == trailer,
                "coupling linked trailer front to tram back");
        h.assertTrue(result == InteractionResult.PASS, "trailer returns original false after coupling");
        LogicalTrainUnit ltu = LogicalTrainUnit.generateTrain(trailer);
        h.assertTrue(ltu.trains().length == 2 && trailer.ltuIndex == 0 && tram.ltuIndex == 1, "LTU generated");
        Player driver = h.makeMockPlayer();
        h.assertTrue(driver.startRiding(tram, true), "driver mounts tram");
        double trailerZ0 = trailer.getZ();
        double tramZ0 = tram.getZ();
        for (int i = 0; i < 10; i++) {
            driver.zza = 1.0F;
            tram.engineSpeed = (i == 0 ? 0.0D : tram.engineSpeed);
            EntityRailCarBase.updateMotion(h.getLevel());
        }
        h.assertTrue(tram.isOnRail && trailer.isOnRail, "coupled pair stays on rail");
        h.assertTrue(trailer.getZ() > trailerZ0 + 0.05D && tram.getZ() > tramZ0 + 0.2D,
                "coupled trailer follows tram: trailer " + trailerZ0 + "->" + trailer.getZ()
                        + " tram " + tramZ0 + "->" + tram.getZ());
        h.succeed();
    }

    @GameTest(template = "oil_layout", batch = "train1")
    public static void collisionDummiesDerailedAndNoDrops(GameTestHelper h) {
        BlockPos o = origin(h);
        placeSouthStraights(h, 8);
        TrainCargoTram tram = spawnSnapped(h, new TrainCargoTram(h.getLevel()),
                new Vec3(o.getX() + 8.4D, o.getY() + 1.1D, o.getZ() + 8.4D), 0.0F);
        tram.setItem(0, new ItemStack(Items.STICK, 4));
        tram.tick();
        h.assertTrue(tram.initDummies && tram.dummies.length == 3, "bounding dummies initialized");
        for (BoundingBoxDummyEntity dummy : tram.dummies) {
            h.assertTrue(dummy.train == tram && dummy.dummyWidth() == 2.0F && dummy.dummyHeight() == 1.0F
                    && dummy.trainId() == tram.getId(), "dummy fields");
        }
        h.assertTrue(countIn(h, BoundingBoxDummyEntity.class, tram) >= 3, "dummies spawned in level");
        int itemsBefore = countIn(h, net.minecraft.world.entity.item.ItemEntity.class, tram);
        h.assertTrue(tram.dummies[0].hurt(h.getLevel().damageSources().generic(), 1.0F) && tram.isRemoved(),
                "dummy hurt forwards to train and destroys it");
        int itemsAfter = countIn(h, net.minecraft.world.entity.item.ItemEntity.class, tram);
        h.assertTrue(itemsAfter == itemsBefore, "no drops on destruction (original behaviour)");

        TrainCargoTram derailed = new TrainCargoTram(h.getLevel());
        derailed.setPos(o.getX() + 8.5D, o.getY() + 2.0D, o.getZ() + 8.5D);
        derailed.setYRot(0.0F);
        derailed.renderX = derailed.getX();
        derailed.renderY = derailed.getY();
        derailed.renderZ = derailed.getZ();
        h.getLevel().addFreshEntity(derailed);
        derailed.isOnRail = false;
        derailed.cachedSpeed = 0.1D;
        double z0 = derailed.getZ();
        derailed.tick();
        near(h, derailed.getZ() - z0, 0.1D, "derailed moves by cachedSpeed");
        near(h, derailed.cachedSpeed, 0.095D, "derailed speed decays 0.95");
        h.succeed();
    }

    @GameTest(template = "oil_layout", batch = "train1")
    public static void itemPlacementGaugeTooltipAndRecipes(GameTestHelper h) {
        BlockPos o = origin(h);
        placeSouthStraights(h, 8);
        Player player = h.makeMockPlayer();
        player.setYRot(0.0F);
        player.setPos(o.getX() + 8.5D, o.getY() + 2.0D, o.getZ() + 8.5D);
        ItemStack tramStack = TrainRegistration.trainStack(EnumTrainType.CARGO_TRAM);
        BlockPos straightPos = o.offset(8, 1, 8);
        BlockHitResult hit = new BlockHitResult(new Vec3(straightPos.getX() + 0.5D, straightPos.getY() + 0.1D,
                straightPos.getZ() + 0.5D), Direction.UP, straightPos, false);
        InteractionResult placed = tramStack.getItem().useOn(new UseOnContext(h.getLevel(), player,
                InteractionHand.MAIN_HAND, tramStack, hit));
        h.assertTrue(placed != InteractionResult.PASS && tramStack.isEmpty(), "tram item places tram, consumes item");
        h.assertTrue(countIn(h, TrainCargoTram.class, player) >= 1, "tram entity spawned");

        ItemStack trailerStack = TrainRegistration.trainStack(EnumTrainType.CARGO_TRAM_TRAILER);
        int tramsBefore = countIn(h, TrainCargoTramTrailer.class, player);
        InteractionResult placedTrailer = trailerStack.getItem().useOn(new UseOnContext(h.getLevel(), player,
                InteractionHand.MAIN_HAND, trailerStack, hit));
        h.assertTrue(placedTrailer != InteractionResult.PASS
                && countIn(h, TrainCargoTramTrailer.class, player) == tramsBefore + 1, "trailer item places trailer");

        BlockPos narrowPos = o.offset(2, 1, 2);
        h.setBlock(new BlockPos(2, 1, 2), RailsRegistration.RAIL_NARROW_STRAIGHT.get().defaultBlockState()
                .setValue(RailDummyBlock.PART, false).setValue(RailDummyBlock.FACING, Direction.SOUTH));
        ItemStack mismatch = TrainRegistration.trainStack(EnumTrainType.CARGO_TRAM);
        BlockHitResult narrowHit = new BlockHitResult(new Vec3(narrowPos.getX() + 0.5D, narrowPos.getY() + 0.1D,
                narrowPos.getZ() + 0.5D), Direction.UP, narrowPos, false);
        InteractionResult refused = mismatch.getItem().useOn(new UseOnContext(h.getLevel(), player,
                InteractionHand.MAIN_HAND, mismatch, narrowHit));
        h.assertTrue(refused == InteractionResult.PASS && mismatch.getCount() == 1, "gauge mismatch refuses placement");

        List<String> tramTip = tooltipStrings(new ItemStack(TrainRegistration.TRAIN.get()), player);
        h.assertTrue(tramTip.contains("Engine: Electric") && tramTip.contains("Gauge: Standard Gauge")
                && tramTip.contains("Max Speed: 10m/s") && tramTip.contains("Acceleration: 0.2m/s²")
                && tramTip.contains("Engine Brake Threshold: <1m/s") && tramTip.contains("Parking Brake: Yes"),
                "tram tooltip " + tramTip);
        List<String> trailerTip = tooltipStrings(new ItemStack(TrainRegistration.TRAIN_CARGO_TRAM_TRAILER.get()), player);
        h.assertTrue(!trailerTip.contains("Engine: Electric") && trailerTip.contains("Gauge: Standard Gauge")
                && trailerTip.contains("Max Speed: Yes") && trailerTip.contains("Parking Brake: No"),
                "trailer tooltip " + trailerTip);

        h.assertTrue(h.getLevel().getRecipeManager().byKey(id("train")).isEmpty()
                && h.getLevel().getRecipeManager().byKey(id("train_cargo_tram_trailer")).isEmpty()
                && h.getLevel().getRecipeManager().byKey(id("coupling_tool")).isEmpty(),
                "no recipes (original has none)");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "train1")
    public static void rendererAndAssetPresence(GameTestHelper h) {
        List<String> resources = List.of(
                "/assets/hbm/models/vehicles/tram.obj",
                "/assets/hbm/models/vehicles/tram_trailer.obj",
                "/assets/hbm/textures/models/trains/tram.png",
                "/assets/hbm/textures/models/trains/tram_trailer.png",
                "/assets/hbm/textures/gui/vehicles/gui_cargo_tram.png",
                "/assets/hbm/textures/gui/vehicles/gui_cargo_tram_trailer.png",
                "/assets/hbm/textures/item/train.cargo_tram.png",
                "/assets/hbm/textures/item/train.cargo_tram_trailer.png",
                "/assets/hbm/textures/item/coupling_tool.png",
                "/assets/hbm/models/item/train.json",
                "/assets/hbm/models/item/train_cargo_tram_trailer.json",
                "/assets/hbm/models/item/coupling_tool.json",
                "/com/hbm/port/entity/train/client/RenderTrainCargoTram.class",
                "/com/hbm/port/entity/train/client/RenderTrainCargoTramTrailer.class",
                "/com/hbm/port/entity/train/client/RenderEmpty.class",
                "/com/hbm/port/entity/train/client/TrainClient.class",
                "/com/hbm/port/entity/train/client/TrainCargoTramScreen.class",
                "/com/hbm/port/entity/train/client/TrainCargoTramTrailerScreen.class");
        for (String resource : resources) {
            try (InputStream stream = TrainGameTests.class.getResourceAsStream(resource)) {
                h.assertTrue(stream != null, resource + " present");
            } catch (java.io.IOException e) {
                h.assertTrue(false, resource + " readable");
            }
        }
        h.succeed();
    }

    private static List<String> tooltipStrings(ItemStack stack, Player player) {
        return stack.getTooltipLines(player, TooltipFlag.NORMAL).stream().map(Component::getString).toList();
    }

    private static void railVecNear(GameTestHelper h, RailVec3 v, double x, double y, double z, String what) {
        h.assertTrue(v != null, what + " null result");
        if (v == null) return;
        near(h, v.x, x, what + ".x");
        near(h, v.y, y, what + ".y");
        near(h, v.z, z, what + ".z");
    }
}
