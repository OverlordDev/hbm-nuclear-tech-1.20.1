package com.hbm.port.block.watz;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.radiation.RadiationData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class WatzGameTests {
    private static BlockPos center(GameTestHelper h) { return h.absolutePos(new BlockPos(6, 1, 6)); }
    private static WatzEntity core(GameTestHelper h) {
        BlockPos pos = center(h);
        h.getLevel().setBlockAndUpdate(pos, WatzRegistration.WATZ.get().defaultBlockState());
        return (WatzEntity) h.getLevel().getBlockEntity(pos);
    }
    private static void tick(WatzEntity c) { WatzEntity.tick(c.getLevel(), c.getBlockPos(), c.getBlockState(), c); }
    private static ItemStack fuel(WatzPellet.Type type) { return new ItemStack(type.fresh.get()); }

    @GameTest(template = "zirnox_layout")
    public static void watzSixIronBlocks(GameTestHelper h) {
        for (var entry : List.of(WatzRegistration.WATZ, WatzRegistration.COOLER, WatzRegistration.ELEMENT,
                WatzRegistration.END, WatzRegistration.PUMP, WatzRegistration.STRUCT)) {
            Block block = entry.get();
            BlockState state = block.defaultBlockState();
            h.assertTrue(ForgeRegistries.ITEMS.getValue(entry.getId()) == block.asItem() && block.asItem() != Items.AIR, "Missing item " + entry.getId());
            h.assertTrue(state.getDestroySpeed(h.getLevel(), center(h)) == 5 && block.getExplosionResistance() == 10, "Strength " + entry.getId());
            h.assertTrue(state.getSoundType() == SoundType.STONE && state.requiresCorrectToolForDrops(), "Sound/tool " + entry.getId());
            h.assertTrue(state.getLightEmission() == (entry == WatzRegistration.STRUCT ? 15 : 0), "Light " + entry.getId());
        }
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzLayoutAndTenPorts(GameTestHelper h) {
        Level level = h.getLevel();
        BlockPos pos = center(h);
        String[] rows = {"..SSS..", ".SCECS.", "SCEEECS", "SEEKEES", "SCEEECS", ".SCECS.", "..SSS.."};
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 7; z++) {
                for (int x = 0; x < 7; x++) {
                    BlockState state = switch (rows[z].charAt(x)) {
                        case 'S' -> WatzRegistration.END.get().defaultBlockState().setValue(StabilityBlock.BOLTED, true);
                        case 'C' -> WatzRegistration.COOLER.get().defaultBlockState();
                        case 'E' -> WatzRegistration.ELEMENT.get().defaultBlockState();
                        case 'K' -> (y == 0 ? WatzRegistration.STRUCT : WatzRegistration.COOLER).get().defaultBlockState();
                        default -> null;
                    };
                    if (state != null) level.setBlockAndUpdate(pos.offset(x - 3, y, z - 3), state);
                }
            }
        }
        BlockPos edge = pos.east(3);
        level.setBlockAndUpdate(edge, WatzRegistration.END.get().defaultBlockState());
        WatzStructure.check(level, pos);
        h.assertTrue(level.getBlockEntity(pos) instanceof WatzStructure.Checker, "Accepted unbolted casing");
        level.setBlockAndUpdate(edge, WatzRegistration.END.get().defaultBlockState().setValue(StabilityBlock.BOLTED, true));
        WatzStructure.check(level, pos);
        h.assertTrue(level.getBlockEntity(pos) instanceof WatzEntity, "Assembly failed");
        int cells = 0, ports = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, 0, -3), pos.offset(3, 2, 3))) {
            if (level.getBlockState(p).is(WatzRegistration.WATZ.get())) cells++;
            if (level.getBlockEntity(p) instanceof WatzPort port) {
                h.assertTrue(port.getFluidCore() == level.getBlockEntity(pos), "Wrong port owner");
                ports++;
            }
        }
        h.assertTrue(cells == 111 && ports == 9, "Expected 111 cells and nine proxies plus core");
        level.removeBlock(edge, false);
        h.assertTrue(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.west(3)), "Orphaned parts");
        int bolts = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).stream().map(ItemEntity::getItem)
                .filter(s -> s.is(WatzRegistration.BOLT.get())).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(bolts == 192, "Dismantling did not return 192 bolts");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzRivetConsumesFour(GameTestHelper h) {
        BlockPos pos = center(h);
        Player player = h.makeMockPlayer();
        player.getInventory().setItem(0, new ItemStack(WatzRegistration.TOOL.get()));
        player.getInventory().setItem(1, new ItemStack(WatzRegistration.BOLT.get(), 3));
        BlockState state = WatzRegistration.END.get().defaultBlockState();
        h.getLevel().setBlockAndUpdate(pos, state);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        state.use(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getLevel().getBlockState(pos) == state && player.getInventory().getItem(1).getCount() == 3, "Partial consumption");
        player.getInventory().setItem(2, new ItemStack(WatzRegistration.BOLT.get(), 2));
        state.use(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        BlockState result = h.getLevel().getBlockState(pos);
        h.assertTrue(result.getValue(StabilityBlock.BOLTED) && player.getInventory().getItem(2).getCount() == 1, "Rivet conversion");
        h.assertTrue(Block.getDrops(result, h.getLevel(), pos, null).get(0).is(WatzRegistration.BOLTED.get()), "Riveted drop");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzPressurePumpSignal(GameTestHelper h) {
        WatzEntity c = core(h);
        Level level = h.getLevel();
        BlockPos pump = center(h).above(3);
        level.setBlockAndUpdate(pump, WatzRegistration.PUMP.get().defaultBlockState());
        tick(c);
        h.assertTrue(!c.on && level.getBlockState(pump.above()).getValue(WatzPump.TOP), "Unpowered pump");
        h.assertTrue(level.getBlockState(pump.above()).isFaceSturdy(level, pump.above(), Direction.UP), "Missing top support");
        level.setBlockAndUpdate(pump.above(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        tick(c);
        h.assertTrue(c.on, "Power at y+5 did not start the reactor");
        level.destroyBlock(pump.above(), true);
        tick(c);
        h.assertTrue(!c.on && level.isEmptyBlock(pump), "Broken pump stayed active");
        int count = level.getEntitiesOfClass(ItemEntity.class, new AABB(pump).inflate(2)).stream().map(ItemEntity::getItem)
                .filter(s -> s.is(WatzRegistration.PUMP.get().asItem())).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(count == 1, "Expected one pump drop, got " + count);
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzDirectPlacement(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        Level level = h.getLevel();
        BlockPos pos = center(h);
        BlockPos edge = pos.relative(player.getDirection().getOpposite(), 3);
        ItemStack stack = new ItemStack(WatzRegistration.WATZ.get());
        BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(edge), Direction.UP, edge.below(), false);
        level.setBlockAndUpdate(edge.below(), Blocks.STONE.defaultBlockState());
        BlockPlaceContext context = new BlockPlaceContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, stack, hit);
        Block block = WatzRegistration.WATZ.get();
        level.setBlockAndUpdate(pos.above(2), Blocks.STONE.defaultBlockState());
        h.assertTrue(block.getStateForPlacement(context) == null, "Accepted obstructed top layer");
        level.removeBlock(pos.above(2), false);
        h.assertTrue(((net.minecraft.world.item.BlockItem) stack.getItem()).place(context).consumesAction(), "Placement failed");
        h.assertTrue(level.getBlockEntity(pos) instanceof WatzEntity && level.getBlockState(pos.above(2)).is(block), "Wrong placement offset");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzFluxAndAbsorption(GameTestHelper h) {
        WatzEntity c = core(h);
        c.setItem(0, fuel(WatzPellet.Type.SCHRABIDIUM));
        c.setItem(1, fuel(WatzPellet.Type.BORON));
        int[] shared = {0, 0, 0, 64000};
        c.react(null, shared, true);
        h.assertTrue(c.baseFlux == 2000 && Math.abs(c.reactionFlux - 3002.942618223414) < 1E-9, "Schrabidium flux");
        h.assertTrue(c.heat == 80058 && shared[2] == 40 && WatzPellet.remaining(c.getItem(1)) == 499980000, "Absorber yield, heat or mud");
        c.react(null, shared, true);
        h.assertTrue(Math.abs(WatzPellet.remaining(c.getItem(1)) - 499929970.5738178) < 1E-6, "Feedback flux");
        c.react(null, shared, false);
        h.assertTrue(c.reactionFlux == 0 && c.baseFlux == 0, "Shutdown flux");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzCoolantAndHeatLoss(GameTestHelper h) {
        WatzEntity c = core(h);
        c.heat = 15000;
        c.tanks[0].setFill(20);
        tick(c);
        h.assertTrue(c.heat == 11880 && c.tanks[0].getFill() == 10 && c.tanks[1].getFill() == 10, "300 TU cycle or 1% loss");
        c.tanks[1].setFill(63999);
        tick(c);
        h.assertTrue(c.heat == 11464 && c.tanks[1].getFill() == 64000 && c.tanks[0].getFill() == 9, "Hot tank limit");
        h.assertTrue(c.getReceivingTanks().length == 1 && c.getSendingTanks().length == 2 && !c.canConnect(HbmFluids.WATER, Direction.UP), "Fluid IO");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzStackOrderAndGravity(GameTestHelper h) {
        WatzEntity lower = core(h);
        BlockPos p = center(h).above(3);
        h.getLevel().setBlockAndUpdate(p, lower.getBlockState());
        WatzEntity upper = (WatzEntity) h.getLevel().getBlockEntity(p);
        lower.heat = upper.heat = 1500;
        upper.tanks[0].setFill(1);
        upper.setItem(0, fuel(WatzPellet.Type.HES));
        lower.setItem(1, fuel(WatzPellet.Type.LES));
        upper.setItem(1, new ItemStack(WatzPellet.Type.DU.spent.get()));
        tick(lower);
        h.assertTrue(lower.heat == 1500, "Lower segment ticked independently");
        tick(upper);
        h.assertTrue(lower.heat == 1188 && upper.heat == 1485 && lower.tanks[1].getFill() == 1 && lower.display[3] == 128000, "Bottom-first cooling");
        h.assertTrue(upper.getItem(0).isEmpty() && lower.getItem(0).is(WatzPellet.Type.HES.fresh.get()), "Pellet fall");
        h.assertTrue(lower.getItem(1).is(WatzPellet.Type.DU.spent.get()) && upper.getItem(1).is(WatzPellet.Type.LES.fresh.get()), "Spent exchange");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzLocksMenuAndNbt(GameTestHelper h) {
        WatzEntity c = core(h);
        Player player = h.makeMockPlayer();
        player.setPos(Vec3.atCenterOf(center(h)));
        WatzMenu menu = new WatzMenu(1, player.getInventory(), c);
        c.setItem(23, fuel(WatzPellet.Type.HEN));
        c.heat = c.displayHeat = 123456;
        c.tanks[2].setFill(63333);
        c.reactionFlux = 100001.25;
        h.assertTrue(menu.slots.size() == 60 && menu.clickMenuButton(player, 0) && menu.value(4) == 123456 && menu.flux() == 100001.25, "Menu sync");
        WatzEntity copy = new WatzEntity(center(h), c.getBlockState());
        copy.load(c.saveWithoutMetadata());
        h.assertTrue(copy.heat == 123456 && copy.tanks[2].getFill() == 63333 && copy.reactionFlux == 100001.25, "NBT numeric state");
        h.assertTrue(copy.locked && copy.canPlaceItem(23, fuel(WatzPellet.Type.HEN)) && !copy.canPlaceItem(23, fuel(WatzPellet.Type.HES))
                && !copy.canPlaceItem(0, fuel(WatzPellet.Type.HEN)) && !copy.canTakeItemThroughFace(23, copy.getItem(23), Direction.DOWN), "Locked IO");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzAllPelletsDeplete(GameTestHelper h) {
        WatzEntity c = core(h);
        for (WatzPellet.Type type : WatzPellet.Type.values()) {
            ItemStack stack = fuel(type);
            h.assertTrue(stack.getMaxStackSize() == 16 && WatzPellet.remaining(stack) == 500000000, "Initial yield " + type);
            stack.getOrCreateTag().putDouble("yield", 1);
            c.setItem(type.ordinal(), stack);
        }
        c.react(null, new int[]{0, 0, 0, 64000}, true);
        for (WatzPellet.Type type : WatzPellet.Type.values()) {
            ItemStack spent = c.getItem(type.ordinal());
            h.assertTrue(spent.is(type.spent.get()) && c.canTakeItemThroughFace(type.ordinal(), spent, Direction.UP), "Depletion " + type);
        }
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void watzMudOverflow(GameTestHelper h) {
        WatzEntity c = core(h);
        BlockPos pos = center(h);
        Level level = h.getLevel();
        c.tanks[2].setFill(64000);
        tick(c);
        h.assertTrue(!c.isRemoved(), "Exact capacity triggered overflow");
        c.setItem(0, fuel(WatzPellet.Type.SCHRABIDIUM));
        level.setBlockAndUpdate(pos.above(3), WatzRegistration.PUMP.get().defaultBlockState());
        level.setBlockAndUpdate(pos.above(5), Blocks.REDSTONE_BLOCK.defaultBlockState());
        float before = RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ());
        tick(c);
        float after = RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ());
        RadiationData.set(level, pos.getX(), pos.getY(), pos.getZ(), before);
        h.assertTrue(c.isRemoved() && level.isEmptyBlock(pos.above(5)) && after == before + 1000, "Overflow cleanup/radiation");
        h.assertTrue(level.getBlockState(pos.east(3).above()).getValue(StabilityBlock.BOLTED) && level.getBlockState(pos.north()).is(WatzRegistration.ELEMENT.get()), "Broken columns");
        h.succeed();
    }
}
