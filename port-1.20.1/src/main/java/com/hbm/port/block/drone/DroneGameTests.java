package com.hbm.port.block.drone;

import com.hbm.port.HbmPort;
import com.hbm.port.block.crate.Crate2Registration;
import com.hbm.port.block.drone.DroneRegistration.Role;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DroneGameTests {
    private static final BlockPos P = new BlockPos(1, 1, 1);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static DroneNode place(GameTestHelper h, Role role, BlockPos relative) {
        BlockPos pos = h.absolutePos(relative);
        if (role.title == null) h.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        h.getLevel().setBlockAndUpdate(pos, role.block.get().defaultBlockState());
        return (DroneNode) h.getLevel().getBlockEntity(pos);
    }

    private static BlockHitResult hit(BlockPos pos) { return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false); }

    @GameTest(template = "empty")
    public static void droneRegistrationsValuesLootAndRecipes(GameTestHelper h) {
        String[] names = {"drone_dock", "drone_crate_provider", "drone_crate_requester", "drone_waypoint", "drone_waypoint_request"};
        for (Role role : Role.values()) {
            ResourceLocation id = new ResourceLocation("hbm", names[role.ordinal()]);
            Block block = role.block.get();
            var state = block.defaultBlockState();
            BlockPos pos = h.absolutePos(P);
            h.assertTrue(ForgeRegistries.BLOCKS.getValue(id) == block && ForgeRegistries.ITEMS.getValue(id) == block.asItem(), id + " registration");
            h.assertTrue(state.getDestroySpeed(h.getLevel(), pos) == 0.1F && block.getExplosionResistance() == 10F, id + " strength");
            h.assertTrue(state.getSoundType() == SoundType.STONE && state.requiresCorrectToolForDrops() == (role.ordinal() < 3), id + " material");
            h.assertTrue(state.isCollisionShapeFullBlock(h.getLevel(), pos) == (role.ordinal() < 3), id + " collision");
            var drops = Block.getDrops(state, h.getLevel(), pos, place(h, role, P));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()), id + " loot");
            var recipe = h.getLevel().getRecipeManager().byKey(id).orElseThrow();
            var result = recipe.getResultItem(h.getLevel().registryAccess());
            h.assertTrue(result.is(block.asItem()) && result.getCount() == (role.ordinal() < 3 ? 1 : 4), id + " recipe");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneDockLayoutAccessAndReturn(GameTestHelper h) {
        DockEntity dock = (DockEntity) place(h, Role.DOCK, P);
        Player player = h.makeMockPlayer();
        DroneMenu menu = dock.createMenu(1, player.getInventory(), player);
        h.assertTrue(dock.getSlotsForFace(Direction.DOWN).length == 0 && menu.slots.size() == 45, "sealed nine-slot dock");
        h.assertTrue(menu.getSlot(0).x == 62 && menu.getSlot(8).x == 98 && menu.getSlot(8).y == 53, "dock layout");
        h.assertTrue(menu.getSlot(9).y == 103 && menu.getSlot(36).y == 161, "player layout");
        Vec3 center = Vec3.atCenterOf(dock.getBlockPos());
        player.setPos(center.add(8, 0, 8));
        h.assertTrue(menu.stillValid(player), "distance squared 128 inclusive");
        player.setPos(center.add(8, 1, 8));
        h.assertTrue(!menu.stillValid(player), "distance squared 129");
        dock.setItem(0, new ItemStack(Items.PAPER, 63));
        h.assertTrue(dock.dock(new ItemStack(Items.PAPER), new ItemStack(Items.APPLE)), "return");
        h.assertTrue(dock.getItem(0).getCount() == 64 && dock.getItem(1).is(Items.APPLE), "returned cargo");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneProviderOffersAndPickup(GameTestHelper h) {
        DockEntity tile = (DockEntity) place(h, Role.PROVIDER, P);
        Player p = h.makeMockPlayer();
        DroneMenu menu = tile.createMenu(1, p.getInventory(), p);
        p.getInventory().setItem(9, new ItemStack(Items.APPLE, 42));
        menu.quickMoveStack(p, 9);
        h.assertTrue(menu.getSlot(0).x == 62 && tile.getItem(0).getCount() == 42, "provider shift click");
        for (Direction d : Direction.values()) h.assertTrue(tile.getSlotsForFace(d).length == 9 && tile.canPlaceItemThroughFace(8, tile.getItem(0), d)
                && !tile.canTakeItemThroughFace(0, tile.getItem(0), d), "insert only");
        var offers = tile.offers();
        var cargo = tile.pickup(new DockEntity.Request(new ItemStack(Items.APPLE), "exact"));
        cargo.shrink(1);
        h.assertTrue(offers.get(0).getCount() == 42 && cargo.getCount() == 41 && tile.isEmpty(), "snapshot and whole-stack pickup");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneRequesterPatternModesAndPersistence(GameTestHelper h) {
        DockEntity tile = (DockEntity) place(h, Role.REQUESTER, P);
        Player p = h.makeMockPlayer();
        DroneMenu menu = tile.createMenu(1, p.getInventory(), p);
        h.assertTrue(menu.slots.size() == 54 && menu.getSlot(0).x == 98 && menu.getSlot(9).x == 26 && menu.getSlot(17).y == 53, "requester layout");
        menu.setCarried(new ItemStack(Items.IRON_INGOT, 32));
        menu.clicked(0, 0, ClickType.PICKUP, p);
        h.assertTrue(tile.getItem(0).getCount() == 1 && menu.getCarried().getCount() == 32 && "wildcard".equals(menu.mode(0)), "ghost pattern");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 1, ClickType.PICKUP, p);
        h.assertTrue(menu.mode(0).contains(":") && tile.requests().size() == 1, "tag mode");
        tile.setItem(10, new ItemStack(Items.IRON_INGOT));
        h.assertTrue(tile.requests().size() == 1, "wrong paired stock");
        tile.setItem(9, new ItemStack(Items.IRON_INGOT));
        CompoundTag saved = tile.saveWithoutMetadata();
        saved.putString("name", "Test");
        tile.clearContent();
        tile.load(saved);
        h.assertTrue(saved.contains("mode0") && saved.contains("items") && tile.getDisplayName().getString().equals("Test")
                && tile.requests().isEmpty() && tile.getItem(0).is(Items.IRON_INGOT), "fulfilled after reload");
        menu.clicked(0, 0, ClickType.PICKUP, p);
        h.assertTrue(tile.getItem(0).isEmpty() && menu.mode(0) == null, "clear filter");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneRequesterUnloadAndRealDrops(GameTestHelper h) {
        DockEntity tile = (DockEntity) place(h, Role.REQUESTER, P);
        tile.setItem(0, new ItemStack(Items.DIAMOND));
        tile.setItem(17, new ItemStack(Items.APPLE, 62));
        ItemStack cargo = new ItemStack(Items.APPLE, 4);
        tile.unload(cargo);
        h.assertTrue(cargo.isEmpty() && tile.getItem(17).getCount() == 64 && tile.getItem(9).getCount() == 2, "merge then first empty");
        h.assertTrue(tile.getSlotsForFace(Direction.UP)[0] == 9 && tile.canTakeItemThroughFace(17, cargo, Direction.UP)
                && !tile.canPlaceItemThroughFace(9, cargo, Direction.DOWN), "output only");
        BlockPos pos = tile.getBlockPos();
        h.getLevel().removeBlock(pos, false);
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos));
        h.assertTrue(drops.stream().allMatch(e -> e.getItem().is(Items.APPLE)) && drops.stream().mapToInt(e -> e.getItem().getCount()).sum() == 66, "only stock spills");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneWaypointsSixFacesAndSupport(GameTestHelper h) {
        BlockPos pos = h.absolutePos(P);
        for (Role role : List.of(Role.TRANSPORT, Role.WAYPOINT)) {
            for (Direction d : Direction.values()) {
                var state = role.block.get().defaultBlockState().setValue(DroneWaypoint.FACING, d);
                AABB bounds = state.getShape(h.getLevel(), pos).bounds();
                h.assertTrue(bounds.getSize() == (0.625 + 0.25 + 0.25) / 3 && state.getCollisionShape(h.getLevel(), pos).isEmpty(), d + " ray box");
                h.assertTrue(bounds.getCenter().equals(new Vec3(0.5, 0.5, 0.5).relative(d, -0.1875)), d + " backing");
            }
            place(h, role, P);
            h.getLevel().removeBlock(pos.below(), false);
            h.assertTrue(h.getLevel().isEmptyBlock(pos), "lost support");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneTransportHeightAndArrival(GameTestHelper h) {
        var tile = (WaypointEntity.Transport) place(h, Role.TRANSPORT, P);
        BlockPos pos = tile.getBlockPos();
        Player p = h.makeMockPlayer();
        h.assertTrue(tile.getPoint().equals(pos.above(5)) && tile.next.getY() == -1, "defaults");
        tile.getBlockState().use(h.getLevel(), p, HAND, hit(pos));
        h.assertTrue(tile.height == 6, "right click");
        p.setShiftKeyDown(true);
        tile.getBlockState().use(h.getLevel(), p, HAND, hit(pos));
        h.assertTrue(tile.height == 5, "sneak");
        tile.addHeight(20);
        h.assertTrue(tile.height == 15, "upper clamp");
        tile.addHeight(-20);
        tile.setNextTarget(-3, 7, 9);
        CompoundTag tag = tile.saveWithoutMetadata();
        tile.addHeight(5);
        tile.load(tag);
        AABB box = new AABB(pos.above());
        h.assertTrue(tile.height == 1 && tile.targetFor(box, Vec3.ZERO).equals(new Vec3(-2.5, 7, 9.5)), "loaded target");
        h.assertTrue(tile.targetFor(box, new Vec3(0.05, 0, 0)) == null && tile.targetFor(new AABB(pos), Vec3.ZERO) == null, "speed and bounds");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneLinkerChainsCrateAndTransport(GameTestHelper h) {
        var tile = (WaypointEntity.Transport) place(h, Role.TRANSPORT, P);
        BlockPos pos = tile.getBlockPos(), crate = pos.east();
        h.getLevel().setBlockAndUpdate(crate, Crate2Registration.DRONE.get().defaultBlockState());
        Player p = h.makeMockPlayer();
        ItemStack linker = new ItemStack(DroneRegistration.LINKER.get());
        p.setItemInHand(HAND, linker);
        h.assertTrue(tile.getBlockState().use(h.getLevel(), p, HAND, hit(pos)) == InteractionResult.PASS, "linker pass");
        for (BlockPos point : List.of(pos, crate, pos)) linker.getItem().useOn(new UseOnContext(p, HAND, hit(point)));
        int[] target = h.getLevel().getBlockEntity(crate).saveWithoutMetadata().getIntArray("pos");
        h.assertTrue(tile.next.equals(crate.above()) && new BlockPos(target[0], target[1], target[2]).equals(tile.getPoint()), "two-way links");
        h.assertTrue(linker.getTag().getInt("x") == pos.getX(), "chain advances");
        linker.getItem().use(h.getLevel(), p, HAND);
        h.assertTrue(!linker.hasTag(), "clear");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void droneLogisticsWaypointAndPathLimit(GameTestHelper h) {
        var tile = (WaypointEntity) place(h, Role.WAYPOINT, P);
        BlockPos pos = tile.getBlockPos();
        h.assertTrue(tile.getBlockState().use(h.getLevel(), h.makeMockPlayer(), HAND, hit(pos)) == InteractionResult.PASS, "passive waypoint");
        h.assertTrue(tile.getPoint().equals(pos.above(5)) && !tile.saveWithoutMetadata().contains("pos"), "automatic node");
        tile.refresh();
        h.assertTrue(tile.local(2).get(tile.getPoint()).relay(), "relay published");
        var graph = new HashMap<BlockPos, DroneNode.Node>();
        for (int i = 0; i <= 11; i++) graph.put(pos.above(i), new DroneNode.Node(Role.WAYPOINT, true, Set.of(pos.above(i + 1)), List.of(), List.of(), 0));
        h.assertTrue(DroneNode.path(pos, pos.above(10), graph).size() == 9 && DroneNode.path(pos, pos.above(11), graph) == null, "10 hops");
        h.assertTrue(!DroneNode.hasPath(h.getLevel(), pos, pos.above(25)), "range");
        h.succeed();
    }
}
