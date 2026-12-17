package com.hbm.port.entity.drone;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.crate.Crate2Registration;
import com.hbm.port.block.crate.DroneCrateEntity;
import com.hbm.port.block.drone.DockEntity;
import com.hbm.port.block.drone.DroneLinkable;
import com.hbm.port.block.drone.DroneRegistration;
import com.hbm.port.block.drone.DroneRegistration.Role;
import com.hbm.port.entity.drone.ItemDrone.Kind;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Drone2GameTests {
    private static final BlockPos P = new BlockPos(1, 1, 1);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    /** Requesters left standing by earlier tests join the same network and win the dock's random pick. */
    private static void removeOtherDroneNodes(GameTestHelper h) {
        var level = h.getLevel();
        var center = new net.minecraft.world.level.ChunkPos(h.absolutePos(BlockPos.ZERO));
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            var chunk = level.getChunkSource().getChunkNow(center.x + x, center.z + z);
            if (chunk == null) continue;
            for (var entity : List.copyOf(chunk.getBlockEntities().values())) {
                if (entity.getClass().getPackageName().equals("com.hbm.port.block.drone")) {
                    if (entity instanceof net.minecraft.world.Container container) container.clearContent();
                    level.removeBlock(entity.getBlockPos(), false);
                }
            }
        }
    }

    private static DockEntity placeDock(GameTestHelper h, Role role, BlockPos relative) {
        BlockPos pos = h.absolutePos(relative);
        h.getLevel().setBlockAndUpdate(pos, role.block.get().defaultBlockState());
        return (DockEntity) h.getLevel().getBlockEntity(pos);
    }

    private static DroneLinkable placeWaypoint(GameTestHelper h, Role role, BlockPos relative) {
        BlockPos pos = h.absolutePos(relative);
        h.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(pos, role.block.get().defaultBlockState());
        return (DroneLinkable) h.getLevel().getBlockEntity(pos);
    }

    private static EntityDeliveryDrone spawnDelivery(GameTestHelper h, Vec3 at) {
        EntityDeliveryDrone drone = new EntityDeliveryDrone(h.getLevel());
        drone.setPos(at);
        h.getLevel().addFreshEntity(drone);
        return drone;
    }

    private static EntityRequestDrone spawnRequest(GameTestHelper h, Vec3 at) {
        EntityRequestDrone drone = new EntityRequestDrone(h.getLevel());
        drone.setPos(at);
        h.getLevel().addFreshEntity(drone);
        return drone;
    }

    private static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
    }

    @GameTest(template = "empty", batch = "drone2")
    public static void droneRegistrationItemsAndRecipes(GameTestHelper h) {
        h.assertTrue(ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("hbm", "entity_delivery_drone"))
                == DroneEntityRegistration.DELIVERY.get(), "delivery entity id");
        h.assertTrue(ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("hbm", "entity_request_drone"))
                == DroneEntityRegistration.REQUEST.get(), "request entity id");
        var dims = DroneEntityRegistration.DELIVERY.get().getDimensions();
        h.assertTrue(dims.width == 0.75F && dims.height == 0.75F, "original 0.75 hitbox");
        String[] ids = {"drone", "drone_patrol_chunkloading", "drone_patrol_express",
                "drone_patrol_express_chunkloading", "drone_request"};
        for (int i = 0; i < ids.length; i++) {
            var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", ids[i]));
            h.assertTrue(item == DroneEntityRegistration.DRONES.get(i).get()
                    && ((ItemDrone) item).kind().meta() == i, ids[i] + " variant order");
        }
        h.assertTrue(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "entity_delivery_drone_spawn_egg")) == Items.AIR
                && ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "entity_request_drone_spawn_egg")) == Items.AIR,
                "original had no spawn eggs");
        for (String recipe : List.of("drone", "drone_patrol_chunkloading", "drone_patrol_express",
                "drone_patrol_express_chunkloading", "drone_request")) {
            var found = h.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", recipe));
            h.assertTrue(found.isPresent(), recipe + " recipe");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "drone2")
    public static void droneItemPlacementSpawnsAndVariants(GameTestHelper h) {
        BlockPos pos = h.absolutePos(P);
        h.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        var player = h.makeMockPlayer();
        ItemStack express = new ItemStack(DroneEntityRegistration.item(Kind.PATROL_EXPRESS_CHUNKLOADING), 2);
        player.setItemInHand(HAND, express);
        express.getItem().useOn(new UseOnContext(player, HAND, hit(pos, Direction.UP)));
        var drones = h.getLevel().getEntitiesOfClass(EntityDeliveryDrone.class, new AABB(pos.above()).inflate(1));
        h.assertTrue(drones.size() == 1 && express.getCount() == 1, "spawn consumes one");
        EntityDeliveryDrone drone = drones.get(0);
        h.assertTrue(drone.isExpress() && drone.isChunkLoading() && drone.getSpeed() == 0.375D * 3, "express chunkloading flags");
        h.assertTrue(drone.getY() == pos.getY() + 1 && drone.getX() == pos.getX() + 0.5D, "spawn position");
        drone.discard();
        ItemStack request = DroneEntityRegistration.requestStack();
        request.setCount(2);
        player.setItemInHand(HAND, request);
        request.getItem().useOn(new UseOnContext(player, HAND, hit(pos, Direction.UP)));
        h.assertTrue(request.getCount() == 1
                && h.getLevel().getEntitiesOfClass(EntityRequestDrone.class, new AABB(pos.above()).inflate(1)).isEmpty(),
                "request item consumed without spawning");
        ItemStack patrol = new ItemStack(DroneEntityRegistration.item(Kind.PATROL), 1);
        player.setItemInHand(HAND, patrol);
        var result = patrol.getItem().useOn(new UseOnContext(player, HAND, hit(pos, Direction.DOWN)));
        h.assertTrue(result == net.minecraft.world.InteractionResult.PASS && patrol.getCount() == 1, "top face only");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "drone2")
    public static void droneFlightNbtAndPlayerHit(GameTestHelper h) {
        BlockPos base = h.absolutePos(new BlockPos(2, 2, 2));
        EntityDeliveryDrone drone = spawnDelivery(h, Vec3.atBottomCenterOf(base));
        drone.setItem(0, new ItemStack(Items.APPLE, 5));
        drone.fluidType = HbmFluids.WATER;
        drone.fluidAmount = 1234;
        drone.setAppearance(2);
        drone.setTarget(base.getX() + 3.5D, base.getY(), base.getZ() + 0.5D);
        CompoundTag tag = new CompoundTag();
        drone.addAdditionalSaveData(tag);
        EntityDeliveryDrone copy = new EntityDeliveryDrone(h.getLevel());
        copy.readAdditionalSaveData(tag);
        h.assertTrue(copy.getItem(0).is(Items.APPLE) && copy.getItem(0).getCount() == 5
                && copy.fluidType == HbmFluids.WATER && copy.fluidAmount == 1234
                && copy.getAppearance() == 2 && copy.targetX == base.getX() + 3.5D, "NBT round trip");
        var player = h.makeMockPlayer();
        var damage = new DamageSource(h.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.GENERIC), player);
        h.assertTrue(drone.hurt(damage, 1) == false && drone.isRemoved(), "player hit destroys");
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(2));
        h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(Items.APPLE) && e.getItem().getCount() == 5)
                && drops.stream().anyMatch(e -> e.getItem().is(DroneEntityRegistration.item(Kind.PATROL))),
                "cargo and drone item dropped");
        h.assertTrue(EntityDeliveryDrone.chunksAlongSegment(0, 0, 0, 0, 8).contains(new net.minecraft.world.level.ChunkPos(0, 0)),
                "chunk segment keeps own chunk");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "drone2")
    public static void droneFlightReachesTarget(GameTestHelper h) {
        BlockPos base = h.absolutePos(new BlockPos(2, 4, 2));
        EntityDeliveryDrone drone = spawnDelivery(h, Vec3.atBottomCenterOf(base));
        drone.setTarget(base.getX() + 3.5D, base.getY(), base.getZ() + 0.5D);
        h.runAfterDelay(12, () -> {
            h.assertTrue(drone.position().distanceTo(new Vec3(base.getX() + 3.5D, base.getY(), base.getZ() + 0.5D)) < 0.05D,
                    "arrived at target");
            h.assertTrue(drone.getSpeed() == 0.375D, "patrol speed");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "drone2")
    public static void droneCrateLoadUnloadItemsAndFluid(GameTestHelper h) {
        BlockPos pos = h.absolutePos(P);
        h.getLevel().setBlockAndUpdate(pos, Crate2Registration.DRONE.get().defaultBlockState());
        var crate = (DroneCrateEntity) h.getLevel().getBlockEntity(pos);
        crate.setItem(0, new ItemStack(Items.APPLE, 5));
        crate.setItem(1, new ItemStack(Items.DIAMOND, 2));
        crate.sendingMode = true;
        crate.itemType = true;
        crate.setNextTarget(pos.getX(), pos.getY() + 1, pos.getZ());
        EntityDeliveryDrone drone = spawnDelivery(h, Vec3.atBottomCenterOf(pos.above()));
        h.runAfterDelay(3, () -> {
            h.assertTrue(drone.getAppearance() == 1 && drone.getItem(0).is(Items.APPLE) && drone.getItem(0).getCount() == 5
                    && crate.getItem(0).isEmpty() && crate.getItem(1).isEmpty(), "crate loaded items");
            crate.sendingMode = false;
            h.runAfterDelay(3, () -> {
                h.assertTrue(drone.getAppearance() == 0 && drone.getItem(0).isEmpty()
                        && crate.getItem(0).is(Items.APPLE) && crate.getItem(1).is(Items.DIAMOND), "crate unloaded items");
                crate.itemType = false;
                crate.sendingMode = true;
                crate.tank.setTankType(HbmFluids.WATER);
                crate.tank.setFill(1000);
                h.runAfterDelay(3, () -> {
                    h.assertTrue(drone.getAppearance() == 2 && drone.fluidType == HbmFluids.WATER
                            && drone.fluidAmount == 1000 && crate.tank.getFill() == 0, "crate loaded fluid");
                    crate.sendingMode = false;
                    h.runAfterDelay(3, () -> {
                        h.assertTrue(drone.getAppearance() == 0 && drone.fluidAmount == 0
                                && crate.tank.getFill() == 1000, "crate unloaded fluid");
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "drone2")
    public static void droneWaypointRedirectsDeliveryDrone(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(2, 1, 2));
        var waypoint = placeWaypoint(h, Role.TRANSPORT, new BlockPos(2, 1, 2));
        BlockPos target = pos.offset(3, 2, 3);
        waypoint.setNextTarget(target.getX(), target.getY(), target.getZ());
        EntityDeliveryDrone drone = spawnDelivery(h, Vec3.atBottomCenterOf(waypoint.getPoint()));
        h.runAfterDelay(3, () -> {
            h.assertTrue(drone.targetX == target.getX() + 0.5D && drone.targetY == target.getY()
                    && drone.targetZ == target.getZ() + 0.5D, "waypoint retargeted drone");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "drone2", timeoutTicks = 300)
    public static void droneRequestProgramPickupUnloadDock(GameTestHelper h) {
        var provider = placeDock(h, Role.PROVIDER, new BlockPos(1, 1, 1));
        var requester = placeDock(h, Role.REQUESTER, new BlockPos(4, 1, 1));
        var dock = placeDock(h, Role.DOCK, new BlockPos(7, 1, 1));
        provider.setItem(0, new ItemStack(Items.APPLE, 5));
        EntityRequestDrone drone = spawnRequest(h, Vec3.atBottomCenterOf(provider.getPoint().above()));
        drone.program.add(new DockEntity.Request(new ItemStack(Items.APPLE), "exact"));
        drone.program.add(requester.getPoint());
        drone.program.add(EntityRequestDrone.DroneProgram.UNLOAD);
        drone.program.add(dock.getPoint());
        drone.program.add(EntityRequestDrone.DroneProgram.DOCK);
        h.succeedWhen(() -> {
            h.assertTrue(provider.isEmpty(), "provider picked up");
            h.assertTrue(requester.getItem(9).is(Items.APPLE) && requester.getItem(9).getCount() == 5, "requester unloaded");
            h.assertTrue(dock.getItem(0).is(DroneEntityRegistration.item(Kind.REQUEST)), "drone docked");
            h.assertTrue(drone.isRemoved(), "drone consumed by dock");
        });
    }

    @GameTest(template = "empty", batch = "drone2")
    public static void droneRequestEmptyProgramDropsItem(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(2, 3, 2));
        EntityRequestDrone drone = spawnRequest(h, Vec3.atBottomCenterOf(pos));
        h.runAfterDelay(3, () -> {
            h.assertTrue(drone.isRemoved(), "empty program self destructs");
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2));
            h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(DroneEntityRegistration.item(Kind.REQUEST))),
                    "request item dropped");
            h.succeed();
        });
    }

    /** Every block on the line of sight between the dock point and the requester point, with what the ray hits. */
    private static String rowAbove(GameTestHelper h, BlockPos dock) {
        StringBuilder out = new StringBuilder();
        for (int dx = 0; dx <= 6; dx++) {
            var state = h.getLevel().getBlockState(dock.offset(dx, 1, 0));
            out.append(dx).append('=').append(state.isAir() ? "air" : state.toString()).append(' ');
        }
        var hit = h.getLevel().clip(new net.minecraft.world.level.ClipContext(Vec3.atCenterOf(dock.above()),
                Vec3.atCenterOf(dock.above().east(6)), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, null));
        return out + "hit " + hit.getType() + " at " + hit.getBlockPos().toShortString() + " ("
                + h.getLevel().getBlockState(hit.getBlockPos()) + "), above dock = " + h.getLevel().getBlockState(dock.above())
                + ", inside = " + h.getLevel().getBlockState(BlockPos.containing(Vec3.atCenterOf(dock.above())));
    }

    @GameTest(template = "empty", batch = "drone2_dispatch", timeoutTicks = 600)
    public static void droneRequesterDispatchEndToEnd(GameTestHelper h) {
        // Everything stays in one chunk: the test ticket does not make a neighbouring chunk tick entities.
        // High above the plots and with an item of its own: nodes left by other drone tests stay out of its network.
        BlockPos plot = h.absolutePos(new BlockPos(1, 1, 1));
        BlockPos origin = new BlockPos((plot.getX() & ~15) + 4, plot.getY() + 40, (plot.getZ() & ~15) + 8)
                .subtract(h.absolutePos(BlockPos.ZERO));
        removeOtherDroneNodes(h);
        // Links need line of sight, and everything outside the template is terrain.
        BlockPos corner = h.absolutePos(origin);
        // The whole column above is cleared too and without neighbour updates: gravel or sand left overhead falls
        // into the box and blocks the line of sight, which only happened at some terrain positions.
        int top = h.getLevel().getMaxBuildHeight();
        for (BlockPos cell : BlockPos.betweenClosed(corner.offset(-2, -1, -3), new BlockPos(corner.getX() + 9, top - 1, corner.getZ() + 3))) {
            h.getLevel().setBlock(cell, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        var dock = placeDock(h, Role.DOCK, origin);
        var provider = placeDock(h, Role.PROVIDER, origin.offset(2, 0, 0));
        BlockPos waypointPos = h.absolutePos(origin.offset(4, 0, 0));
        h.getLevel().setBlockAndUpdate(waypointPos.below(), Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(waypointPos, Role.WAYPOINT.block.get().defaultBlockState());
        var requester = placeDock(h, Role.REQUESTER, origin.offset(6, 0, 0));
        provider.setItem(0, new ItemStack(Items.POISONOUS_POTATO, 5));
        requester.setItem(0, new ItemStack(Items.POISONOUS_POTATO));
        requester.matcher.nextMode(requester.getItem(0), 0);
        dock.setItem(0, DroneEntityRegistration.requestStack());
        BlockPos center = dock.getBlockPos();
        h.succeedWhen(() -> {
            h.assertTrue(provider.isEmpty(), "provider emptied by dispatch; dock slot 0 = " + dock.getItem(0)
                    + ", request drones nearby = " + h.getLevel().getEntitiesOfClass(EntityRequestDrone.class,
                            new AABB(center).inflate(64)).size()
                    + ", row above = " + rowAbove(h, center)
                    + ", same dock = " + (h.getLevel().getBlockEntity(center) == dock) + ", same provider = "
                    + (h.getLevel().getBlockEntity(provider.getBlockPos()) == provider) + ", fresh dock slot 0 = "
                    + (h.getLevel().getBlockEntity(center) instanceof DockEntity fresh ? fresh.getItem(0) : "none")
                    + ", fresh provider empty = " + (h.getLevel().getBlockEntity(provider.getBlockPos()) instanceof DockEntity freshProvider
                            ? String.valueOf(freshProvider.isEmpty()) : "none")
                    + ", dock removed = " + dock.isRemoved() + " (" + h.getLevel().getBlockState(center) + ")"
                    + ", provider removed = " + provider.isRemoved() + ", requester removed = " + requester.isRemoved()
                    + ", waypoint = " + h.getLevel().getBlockState(waypointPos)
                    + ", ticking = " + h.getLevel().shouldTickBlocksAt(center)
                    + ", line = " + h.getLevel().clip(new net.minecraft.world.level.ClipContext(Vec3.atCenterOf(center.above()),
                            Vec3.atCenterOf(requester.getBlockPos().above()), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE, null)).getType()
                    + ", " + com.hbm.port.block.drone.WaypointEntity.describeNetwork(h.getLevel()));
            h.assertTrue(requester.getItem(9).is(Items.POISONOUS_POTATO) && requester.getItem(9).getCount() == 5,
                    "requester stock delivered");
            boolean docked = false;
            for (int i = 0; i < dock.getContainerSize(); i++) {
                if (dock.getItem(i).is(DroneEntityRegistration.item(Kind.REQUEST))) docked = true;
            }
            h.assertTrue(docked, "drone item returned to dock");
            h.assertTrue(h.getLevel().getEntitiesOfClass(EntityRequestDrone.class,
                    new AABB(center).inflate(16)).isEmpty(), "no request drone left flying");
        });
    }

    @GameTest(template = "empty", batch = "drone2")
    public static void droneAssetsArePackaged(GameTestHelper h) {
        List<String> resources = List.of(
                "/assets/hbm/models/machines/drone.obj",
                "/assets/hbm/textures/models/machines/drone.png",
                "/assets/hbm/textures/models/machines/drone_express.png",
                "/assets/hbm/textures/models/machines/drone_request.png",
                "/assets/hbm/textures/item/drone.png",
                "/assets/hbm/textures/item/drone_patrol_chunkloading.png",
                "/assets/hbm/textures/item/drone_patrol_express.png",
                "/assets/hbm/textures/item/drone_patrol_express_chunkloading.png",
                "/assets/hbm/textures/item/drone_request.png",
                "/assets/hbm/models/item/drone.json",
                "/assets/hbm/models/item/drone_patrol_chunkloading.json",
                "/assets/hbm/models/item/drone_patrol_express.json",
                "/assets/hbm/models/item/drone_patrol_express_chunkloading.json",
                "/assets/hbm/models/item/drone_request.json");
        for (String resource : resources) {
            try (InputStream stream = Drone2GameTests.class.getResourceAsStream(resource)) {
                h.assertTrue(stream != null, resource + " present");
            } catch (java.io.IOException e) {
                h.assertTrue(false, resource + " readable");
            }
        }
        try (InputStream stream = Drone2GameTests.class.getResourceAsStream("/assets/hbm/models/machines/drone.obj")) {
            String obj = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            h.assertTrue(obj.contains("o Drone") && obj.contains("o Crate") && obj.contains("o Barrel"), "drone obj groups");
        } catch (java.io.IOException e) {
            h.assertTrue(false, "drone obj readable");
        }
        h.succeed();
    }
}
