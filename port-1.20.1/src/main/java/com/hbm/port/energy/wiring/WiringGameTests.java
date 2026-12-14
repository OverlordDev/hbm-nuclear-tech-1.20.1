package com.hbm.port.energy.wiring;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent.ProviderEntity;
import com.hbm.port.energy.PowerTestContent.ReceiverEntity;
import com.hbm.port.energy.UniNodespace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WiringGameTests {
    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlockPos BASE = new BlockPos(4, 1, 4);

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) h.fail(message);
    }

    private static WiringEntity place(GameTestHelper h, BlockPos pos, RegistryObject<Block> block, Direction face) {
        BlockState state = block.get().defaultBlockState().setValue(WiringBlock.FACING, face);
        h.setBlock(pos, state);
        block.get().setPlacedBy(h.getLevel(), h.absolutePos(pos), state, null, ItemStack.EMPTY);
        return (WiringEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    private static void tick(WiringEntity entity) {
        WiringEntity.serverTick(entity.getLevel(), entity.getBlockPos(), entity.getBlockState(), entity);
    }

    @GameTest(template = "empty")
    public static void wiringRegistryAndTransformer(GameTestHelper h) {
        check(h, WiringRegistration.BLOCKS.getEntries().size() == 10, "block count");
        for (RegistryObject<Block> entry : WiringRegistration.BLOCKS.getEntries()) {
            Block block = entry.get();
            check(h, block.asItem() != Items.AIR && ForgeRegistries.ITEMS.getKey(block.asItem()).equals(entry.getId()), "item " + entry.getId());
            check(h, block.defaultDestroyTime() == 5 && block.getExplosionResistance() == 10, "strength " + entry.getId());
        }
        h.setBlock(CENTER, WiringRegistration.TRANSFORMER.get());
        check(h, h.getLevel().getBlockEntity(h.absolutePos(CENTER)) == null, "plain transformer");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void manualSwitchOpensCircuit(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(CENTER);
        h.setBlock(CENTER, WiringRegistration.SWITCH.get());
        h.setBlock(CENTER.east(), Blocks.REDSTONE_BLOCK);
        CableEntity cable = (CableEntity) level.getBlockEntity(pos);
        cable.tick(level);
        check(h, UniNodespace.getNode(level, pos) == null, "redstone changed manual switch");
        Player player = h.makeMockPlayer();
        level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(player.position(), Direction.UP, pos, false));
        cable.tick(level);
        check(h, UniNodespace.getNode(level, pos) != null, "switch did not close");
        WiringRegistration.SWITCH.get().use(level.getBlockState(pos), level, pos, player, InteractionHand.MAIN_HAND, null);
        check(h, UniNodespace.getNode(level, pos) == null, "stale switch node");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void detectorReadsRedstone(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(CENTER);
        h.setBlock(CENTER, WiringRegistration.DETECTOR.get());
        level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        ((CableEntity) level.getBlockEntity(pos)).tick(level);
        check(h, UniNodespace.getNode(level, pos) != null && !level.getBlockState(pos).isSignalSource(), "detector input");
        level.removeBlock(pos.east(), false);
        check(h, UniNodespace.getNode(level, pos) == null, "detector stayed closed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deprecatedDiodeConductsAcrossFacing(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(CENTER);
        h.setBlock(CENTER, WiringRegistration.DIODE.get().defaultBlockState().setValue(ControlBlock.FACING, Direction.UP));
        h.setBlock(CENTER.west(), EnergyRegistration.POWER_TEST_PROVIDER.get());
        h.setBlock(CENTER.east(), EnergyRegistration.POWER_TEST_RECEIVER.get());
        ((ProviderEntity) level.getBlockEntity(pos.west())).power = 1000;
        CableEntity cable = (CableEntity) level.getBlockEntity(pos);
        cable.tick(level);
        UniNodespace.tick(level);
        check(h, cable.getNode().connections.length == 6 && ((ReceiverEntity) level.getBlockEntity(pos.east())).power == 1000, "diode inherited cable");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void connectorRangeAndMounts(GameTestHelper h) {
        WiringEntity a = place(h, CENTER, WiringRegistration.CONNECTOR, Direction.EAST);
        check(h, a.range == 10 && a.canConnect(Direction.WEST) && !a.canConnect(Direction.EAST), "single mounting side");
        WiringEntity b = new WiringEntity(a.getBlockPos().east(10), a.getBlockState());
        check(h, a.connect(b) == 0 && a.connect(a) == 2, "10m inclusive and self check");
        BlockState heavy = WiringRegistration.SUPER.get().defaultBlockState().setValue(WiringBlock.FACING, Direction.EAST);
        WiringEntity c = new WiringEntity(b.getBlockPos(), heavy);
        check(h, c.range == 100 && c.point().x == c.getBlockPos().getX() + 0.875 && a.connect(c) == 3, "shorter mount limit");
        check(h, c.connect(new WiringEntity(c.getBlockPos().east(100), heavy)) == 0
                && c.connect(new WiringEntity(c.getBlockPos().east(101), heavy)) == 3, "100m boundary");
        h.succeed();
    }

    @GameTest(template = "assemblyfactory_layout")
    public static void pylonWireTransfersAndDisconnects(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(BASE);
        WiringEntity a = place(h, BASE.west(2), WiringRegistration.PYLON, Direction.NORTH);
        WiringEntity b = place(h, BASE.east(2), WiringRegistration.STEEL, Direction.SOUTH);
        check(h, a.range == 25 && b.range == 25 && a.point().y == pos.getY() + 5.5 && !b.canConnect(Direction.DOWN), "pylon geometry");
        h.setBlock(BASE.west(3), EnergyRegistration.POWER_TEST_PROVIDER.get());
        h.setBlock(BASE.east(3), EnergyRegistration.POWER_TEST_RECEIVER.get());
        ((ProviderEntity) level.getBlockEntity(pos.west(3))).power = 700;
        tick(a);
        tick(b);
        UniNodespace.tick(level);
        check(h, a.connect(b) == 0, "pylon link");
        UniNodespace.tick(level);
        check(h, ((ReceiverEntity) level.getBlockEntity(pos.east(3))).power == 700, "remote HE transfer");
        ItemStack dye = new ItemStack(Items.RED_DYE, 2);
        check(h, a.dye(dye) && !a.dye(dye) && dye.getCount() == 1 && a.color == 11743532, "legacy dye");
        WiringEntity copy = new WiringEntity(a.getBlockPos(), a.getBlockState());
        copy.load(a.saveWithoutMetadata());
        check(h, copy.links.equals(a.links) && copy.color == a.color, "wire persistence");
        level.removeBlock(a.getBlockPos().above(4), false);
        check(h, b.links.isEmpty() && level.isEmptyBlock(a.getBlockPos()), "top break cleanup");
        h.succeed();
    }

    @GameTest(template = "assemblyfactory_layout")
    public static void substationCornerPorts(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(BASE);
        WiringEntity station = place(h, BASE, WiringRegistration.SUBSTATION, Direction.NORTH);
        WiringEntity single = new WiringEntity(pos.east(4), WiringRegistration.PYLON.get().defaultBlockState());
        check(h, station.range == 20 && station.point().y == pos.getY() + 5.25 && station.connect(single) == 1, "quad only");
        h.setBlock(BASE.north(2).east(), EnergyRegistration.POWER_TEST_PROVIDER.get());
        h.setBlock(BASE.south(2).west(), EnergyRegistration.POWER_TEST_RECEIVER.get());
        ((ProviderEntity) level.getBlockEntity(pos.north(2).east())).power = 950;
        tick(station);
        UniNodespace.tick(level);
        check(h, station.nodes.size() == 5 && ((ReceiverEntity) level.getBlockEntity(pos.south(2).west())).power == 950, "corner transfer");
        check(h, level.getBlockState(pos.above(4).east(2).south()).is(WiringRegistration.SUBSTATION.get()), "5x3x5 extent");
        h.succeed();
    }

    @GameTest(template = "assemblyfactory_layout")
    public static void cableDrumJoinsLiveSubstations(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        WiringEntity a = place(h, BASE.north(2), WiringRegistration.SUBSTATION, Direction.NORTH);
        WiringEntity b = place(h, BASE.south(2), WiringRegistration.SUBSTATION, Direction.SOUTH);
        tick(a);
        tick(b);
        UniNodespace.tick(level);
        check(h, a.nodes.get(0).net != b.nodes.get(0).net, "separate stations before wiring");
        Player player = h.makeMockPlayer();
        ItemStack drum = new ItemStack(WiringRegistration.DRUM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, drum);
        for (WiringEntity e : new WiringEntity[] {a, b}) {
            BlockPos part = e.getBlockPos().above(2).east();
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(part), Direction.UP, part, false);
            drum.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        }
        UniNodespace.tick(level);
        check(h, a.links.contains(b.getBlockPos()) && b.links.contains(a.getBlockPos()), "drum resolved both cores");
        check(h, a.nodes.get(0).net == b.nodes.get(0).net && drum.getCount() == 1, "live quadruple link");
        level.removeBlock(b.getBlockPos(), false);
        check(h, a.links.isEmpty() && level.isEmptyBlock(b.getBlockPos().above(2).east()), "substation cleanup");
        h.succeed();
    }

    @GameTest(template = "assemblyfactory_layout")
    public static void separatorSurveyAndRedstone(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(BASE);
        WiringEntity entity = place(h, BASE, WiringRegistration.SEPARATOR, Direction.NORTH);
        Separator s = entity.separator;
        check(h, s.configured == 1000 && s.priority == ConnectionPriority.NORMAL && s.outputDirection() == Direction.EAST, "separator defaults");
        h.setBlock(BASE.west(2), EnergyRegistration.POWER_TEST_PROVIDER.get());
        h.setBlock(BASE.east(2), EnergyRegistration.POWER_TEST_RECEIVER.get());
        ProviderEntity source = (ProviderEntity) level.getBlockEntity(pos.west(2));
        ReceiverEntity sink = (ReceiverEntity) level.getBlockEntity(pos.east(2));
        sink.speed = 80;
        tick(entity);
        UniNodespace.tick(level);
        source.power = 500;
        tick(entity);
        check(h, s.actual == 80 && entity.nodes.get(0).net != entity.nodes.get(1).net, "demand and isolation");
        UniNodespace.tick(level);
        tick(entity);
        UniNodespace.tick(level);
        check(h, sink.power >= 80 && source.power + sink.power + s.power == 500, "separator conservation");
        level.setBlockAndUpdate(pos.east().south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        tick(entity);
        check(h, s.redstone && s.input.getReceiverSpeed() == 0 && s.output.getProviderSpeed() == 0, "port redstone");
        h.succeed();
    }

    @GameTest(template = "assemblyfactory_layout")
    public static void separatorLimitPersistenceAndMeter(GameTestHelper h) {
        WiringEntity entity = place(h, BASE, WiringRegistration.SEPARATOR, Direction.EAST);
        Separator s = entity.separator;
        s.configure(Long.MAX_VALUE, ConnectionPriority.HIGH);
        check(h, s.configured == 10_000_000_000L && s.output.canConnect(Direction.SOUTH) && !s.input.canConnect(Direction.SOUTH), "max and direction");
        s.input.setPower(600);
        s.configure(-1, ConnectionPriority.HIGHEST);
        tick(entity);
        check(h, s.configured == 0 && s.actual == 600 && s.input.getReceiverSpeed() == 0 && s.output.getProviderSpeed() == 600, "drain mismatch");
        s.output.usePower(500);
        tick(entity);
        check(h, s.lastTick() == 500 && s.second == 0, "tick meter");
        tick(entity);
        check(h, s.second == 500, "previous second");
        WiringEntity copy = new WiringEntity(entity.getBlockPos(), entity.getBlockState());
        copy.load(entity.saveWithoutMetadata());
        check(h, copy.separator.power == 100 && copy.separator.priority == ConnectionPriority.HIGHEST && copy.separator.configured == 0, "separator NBT");
        h.succeed();
    }
}
