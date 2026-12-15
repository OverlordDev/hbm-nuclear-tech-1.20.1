package com.hbm.port.tileport;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.api.tile.PortType;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.machine.chemfactory.ChemFactoryBlock;
import com.hbm.port.machine.chemfactory.ChemFactoryEntity;
import com.hbm.port.machine.chemfactory.ChemFactoryLayout;
import com.hbm.port.machine.chemfactory.ChemFactoryRegistration;
import com.hbm.port.machine.cyclotron.CyclotronBlock;
import com.hbm.port.machine.cyclotron.CyclotronEntity;
import com.hbm.port.machine.cyclotron.CyclotronLayout;
import com.hbm.port.machine.cyclotron.CyclotronPartEntity;
import com.hbm.port.machine.cyclotron.CyclotronRegistration;
import com.hbm.port.machine.cyclotron.PurexBlock;
import com.hbm.port.machine.cyclotron.PurexEntity;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the {@code TilePort} layer (slice {@code tileport1}): the original
 * {@code TilePort}/{@code TilePortShapes}/{@code TileEntityLoadedBase} semantics on the port's
 * UniNodespace/FluidNodespace - cell setup, per-face conditions, FIFO subscription order,
 * per-cell slots, type-switch rebuilds, and real energy/fluid transfer through the migrated
 * batteries, chemical factory, cyclotron and PUREX. All expected tables are the 1.7.10 ones.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class TilePortGameTests {

    /// STUBS ///

    private static final class StubReceiver implements IEnergyReceiver {
        long power;
        final long max;

        StubReceiver(long max) { this.max = max; }

        @Override public long getPower() { return this.power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return this.max; }
        @Override public boolean isLoaded() { return true; }
    }

    private static final class StubTransceiver implements IFluidStandardTransceiver {
        private final HbmFluidTank[] in;
        private final HbmFluidTank[] out;

        StubTransceiver(HbmFluidTank[] in, HbmFluidTank[] out) {
            this.in = in;
            this.out = out;
        }

        @Override public HbmFluidTank[] getReceivingTanks() { return this.in; }
        @Override public HbmFluidTank[] getSendingTanks() { return this.out; }
        @Override public HbmFluidTank[] getAllTanks() {
            HbmFluidTank[] all = Arrays.copyOf(this.in, this.in.length + this.out.length);
            System.arraycopy(this.out, 0, all, this.in.length, this.out.length);
            return all;
        }
    }

    private static int connectionCount(PortDef[] defs) {
        int count = 0;
        for (PortDef def : defs) count += def.portConnections.length;
        return count;
    }

    private static Set<Direction> dirsOf(PortDef def) {
        java.util.Set<Direction> dirs = new java.util.LinkedHashSet<>();
        for (com.hbm.port.api.tile.DirPos con : def.portConnections) dirs.add(con.dir());
        return dirs;
    }

    /// 1. SHAPE TABLES ///

    @GameTest(template = "empty", batch = "tileport1")
    public static void shapesMatchOriginalTables(GameTestHelper helper) {
        BlockPos pos = new BlockPos(10, 5, 10);

        PortDef[] around = TilePortShapes.around(pos);
        if (around.length != 1 || around[0].portConnections.length != 6 || !around[0].portPositions[0].equals(pos)) {
            helper.fail("around: expected one 6-connection def at the core"); return;
        }
        if (TilePortShapes.horizontal(pos).length != 1 || TilePortShapes.horizontal(pos)[0].portConnections.length != 5) {
            helper.fail("horizontal: expected one 5-connection def"); return;
        }
        PortDef[] mixer = TilePortShapes.mixer(pos);
        if (mixer.length != 2 || mixer[0].portConnections.length != 5
                || !mixer[1].portPositions[0].equals(pos.above(2))
                || !dirsOf(mixer[1]).equals(Set.of(Direction.UP))) {
            helper.fail("mixer: expected side ring plus the y+2 top port"); return;
        }
        PortDef[] assembler = TilePortShapes.assembler(pos);
        if (assembler.length != 8 || connectionCount(assembler) != 12
                || !assembler[0].portPositions[0].equals(new BlockPos(9, 5, 9))
                || !dirsOf(assembler[0]).equals(Set.of(Direction.WEST, Direction.NORTH))) {
            helper.fail("assembler: expected 8 defs / 12 connections in declaration order"); return;
        }
        PortDef[] purex = TilePortShapes.purex(pos);
        if (purex.length != 16 || connectionCount(purex) != 20
                || !purex[0].portPositions[0].equals(new BlockPos(12, 5, 9))) {
            helper.fail("purex: expected 16 defs / 20 connections"); return;
        }
        PortDef[] comboven = TilePortShapes.comboven(pos);
        if (comboven.length != 16 || connectionCount(comboven) != 24
                || !comboven[8].portPositions[0].equals(comboven[0].portPositions[0].above(1))) {
            helper.fail("comboven: expected the assembler ring repeated one block up"); return;
        }
        if (TilePortShapes.refinery(pos).length != 4 || connectionCount(TilePortShapes.refinery(pos)) != 8) {
            helper.fail("refinery: expected 4 defs / 8 connections"); return;
        }
        if (TilePortShapes.flare(pos).length != 4 || connectionCount(TilePortShapes.flare(pos)) != 4) {
            helper.fail("flare: expected 4 defs / 4 connections"); return;
        }
        // solderer with facing NORTH: dir=NORTH, rot=WEST
        PortDef[] solderer = TilePortShapes.solderer(pos, Direction.NORTH);
        BlockPos[] cells = {new BlockPos(10, 5, 10), new BlockPos(9, 5, 10), new BlockPos(10, 5, 11), new BlockPos(9, 5, 11)};
        List<Set<Direction>> dirs = List.of(
                Set.of(Direction.NORTH, Direction.EAST),
                Set.of(Direction.NORTH, Direction.WEST),
                Set.of(Direction.SOUTH, Direction.EAST),
                Set.of(Direction.SOUTH, Direction.WEST));
        for (int i = 0; i < 4; i++) {
            if (!solderer[i].portPositions[0].equals(cells[i]) || !dirsOf(solderer[i]).equals(dirs.get(i))) {
                helper.fail("solderer def " + i + ": " + solderer[i].portPositions[0] + " " + dirsOf(solderer[i])); return;
            }
        }
        PortDef[] condenser = TilePortShapes.condenser(pos, Direction.NORTH);
        if (condenser.length != 6 || !condenser[0].portPositions[0].equals(new BlockPos(7, 6, 10))
                || !dirsOf(condenser[0]).equals(Set.of(Direction.WEST))) {
            helper.fail("condenser: expected 6 defs, first at x-3 facing west"); return;
        }
        PortDef[] liquefactor = TilePortShapes.liquefactor(pos);
        if (liquefactor.length != 6
                || !liquefactor[0].portPositions[0].equals(new BlockPos(10, 8, 10))
                || !liquefactor[1].portPositions[0].equals(pos)) {
            helper.fail("liquefactor: expected the six face-centred ports"); return;
        }
        if (TilePortShapes.auxTower(pos).length != 4 || TilePortShapes.bigTower(pos).length != 12) {
            helper.fail("towers: auxTower 4 defs, bigTower 12 defs"); return;
        }
        // PortDef.make / combine semantics
        PortDef made = PortDef.make(pos, Direction.EAST, Direction.UP);
        if (!made.portConnections[0].target().equals(pos.east()) || made.portConnections[1].target().equals(pos)) {
            helper.fail("make: connection targets must be pos + dir"); return;
        }
        PortDef combined = PortDef.combine(PortDef.make(pos, Direction.EAST), PortDef.make(pos.above(), Direction.UP));
        if (combined.portPositions.length != 2 || combined.portConnections.length != 2) {
            helper.fail("combine: positions and connections merge"); return;
        }
        PortDef withSlots = PortDef.make(pos, Direction.EAST).withSlots(new int[] {1, 2});
        if (!Arrays.equals(PortDef.combine(withSlots, PortDef.make(pos, Direction.UP).withSlots(new int[] {1, 2})).portSlots, new int[] {1, 2})
                || PortDef.combine(withSlots, PortDef.make(pos, Direction.UP)).portSlots != null) {
            helper.fail("combine: equal slot sets survive, mixed sets drop to null"); return;
        }
        helper.succeed();
    }

    /// 2. LIFECYCLE ///

    @GameTest(template = "empty", batch = "tileport1")
    public static void tilePortLifecycleDisableAndNone(GameTestHelper helper) {
        UniNodespace.clearAll();
        ServerLevel level = (ServerLevel) helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        StubReceiver owner = new StubReceiver(1_000L);

        TilePort port = new TilePort().setupOwner(owner)
                .setupPort(PortDef.make(pos, Direction.EAST)).setupType(PortType.POWER);
        port.update(level);
        if (port.powerNode() == null || port.powerNode().expired || UniNodespace.getNode(level, pos) != port.powerNode()) {
            helper.fail("update did not create and register the power node"); return;
        }
        port.update(level);
        if (port.timeSinceNetworkChange() < 1) {
            helper.fail("stable net must age timeSinceNetworkChange"); return;
        }
        // NONE fluid type disables the port and destroys the node on rebuild
        port.setupType(PortType.fluid(HbmFluids.NONE));
        if (!port.needsRebuild) { helper.fail("type change must flag needsRebuild"); return; }
        port.update(level);
        if (port.powerNode() != null || port.isEnabled() || UniNodespace.getNode(level, pos) != null) {
            helper.fail("NONE type must leave no node behind"); return;
        }
        // manual toggle
        port.setupType(PortType.POWER);
        port.update(level);
        if (port.powerNode() == null) { helper.fail("re-typed port must recreate its node"); return; }
        port.disable();
        port.update(level);
        if (port.powerNode() != null || port.isEnabled()) { helper.fail("disabled port must hold no node"); return; }
        port.enable();
        port.update(level);
        if (port.powerNode() == null || !port.isEnabled()) { helper.fail("re-enabled port must recreate its node"); return; }
        UniNodespace.clearAll();
        helper.succeed();
    }

    /// 3. FIFO SUBSCRIPTION ORDER ///

    @GameTest(template = "empty", batch = "tileport1")
    public static void powerSubscriptionFifoOrder(GameTestHelper helper) {
        UniNodespace.clearAll();
        ServerLevel level = (ServerLevel) helper.getLevel();
        BlockPos posA = helper.absolutePos(new BlockPos(4, 2, 4));
        BlockPos posB = posA.east();
        StubReceiver ownerA = new StubReceiver(1_000L);
        StubReceiver ownerB = new StubReceiver(1_000L);

        TilePort portA = new TilePort().setupOwner(ownerA).setupPort(PortDef.make(posA, Direction.EAST)).setupType(PortType.POWER);
        TilePort portB = new TilePort().setupOwner(ownerB).setupPort(PortDef.make(posB, Direction.WEST)).setupType(PortType.POWER);
        portA.update(level);
        portB.update(level);
        UniNodespace.tick(level);
        portA.update(level);
        portB.update(level);
        portA.checkSubscribe(level);
        portB.checkSubscribe(level);
        portB.checkSubscribe(level); // duplicate subscribe stays a no-op in the ordered set

        PowerNet net = portA.getPowerNet();
        if (net == null || net != portB.getPowerNet()) { helper.fail("adjacent mutual ports must share one net"); return; }
        List<IEnergyReceiver> order = new ArrayList<>();
        net.receivers().forEach(order::add);
        if (order.size() != 2 || net.receiverCount() != 2 || order.get(0) != ownerA || order.get(1) != ownerB) {
            helper.fail("FIFO order broken: " + order); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    /// 4. FLUID TYPE SWITCH ///

    @GameTest(template = "empty", batch = "tileport1")
    public static void fluidPortTypeSwitchRebuilds(GameTestHelper helper) {
        FluidNodespace.clearAll();
        ServerLevel level = (ServerLevel) helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        HbmFluidTank tank = new HbmFluidTank(HbmFluids.WATER, 1_000);
        StubTransceiver owner = new StubTransceiver(new HbmFluidTank[] {tank}, new HbmFluidTank[0]);

        TilePort port = new TilePort().setupOwner(owner)
                .setupPort(PortDef.make(pos, Direction.EAST)).setupType(PortType.fluid(tank.getTankType()));
        port.update(level);
        if (port.fluidNode() == null || port.fluidNode().fluid != HbmFluids.WATER) {
            helper.fail("water port node missing"); return;
        }
        com.hbm.port.fluid.FluidNode waterNode = port.fluidNode();
        port.setupType(PortType.fluid(HbmFluids.STEAM));
        port.update(level);
        if (!waterNode.expired || port.fluidNode() == null || port.fluidNode().fluid != HbmFluids.STEAM
                || port.fluidNode() == waterNode) {
            helper.fail("type switch must destroy the old node and create a steam node"); return;
        }
        port.setupType(PortType.fluid(HbmFluids.NONE));
        port.update(level);
        if (port.fluidNode() != null || port.isEnabled()) {
            helper.fail("NONE fluid must disable the port"); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    /// 5. BATTERY SOLDERER PORTS ///

    @GameTest(template = "empty", batch = "tileport1")
    public static void batteryChargesThroughSoldererPortOnly(GameTestHelper helper) {
        UniNodespace.clearAll();
        ServerLevel level = (ServerLevel) helper.getLevel();
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, BatteryRegistration.MACHINE_BATTERY_POTATO.get());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BatteryEntity battery)) {
            helper.fail("potato battery was not created"); return;
        }
        // default facing NORTH: solderer cells around the core, no vertical connections
        PortDef[] defs = battery.getPorts();
        if (defs.length != 4 || !defs[0].portPositions[0].equals(helper.absolutePos(pos))
                || !dirsOf(defs[0]).equals(Set.of(Direction.NORTH, Direction.EAST))) {
            helper.fail("battery ports are not the NORTH solderer table"); return;
        }

        // positive: cable + provider on the north side, inside the solderer connections
        BlockPos cablePos = pos.north();
        BlockPos sourcePos = pos.north().north();
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("missing cable/source"); return; }
        source.power = 100_000L;
        battery.power = 0L;
        for (int tick = 0; tick < 40; tick++) {
            battery.tick();
            cable.tick(level);
            UniNodespace.tick(level);
        }
        if (battery.power <= 0L) { helper.fail("battery did not charge through its north port: " + battery.power); return; }

        // negative: same rig directly above the battery - solderer has no UP connection
        helper.setBlock(cablePos, Blocks.AIR);
        helper.setBlock(sourcePos, Blocks.AIR);
        UniNodespace.clearAll();
        BlockPos cablePos2 = pos.above();
        BlockPos sourcePos2 = pos.above().above();
        helper.setBlock(cablePos2, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos2, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable2 = (CableEntity) helper.getBlockEntity(cablePos2);
        PowerTestContent.ProviderEntity source2 = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos2);
        if (cable2 == null || source2 == null) { helper.fail("missing upper cable/source"); return; }
        source2.power = 100_000L;
        battery.power = 0L;
        for (int tick = 0; tick < 40; tick++) {
            battery.tick();
            cable2.tick(level);
            UniNodespace.tick(level);
        }
        if (battery.power != 0L) { helper.fail("battery charged from above, outside its solderer ports: " + battery.power); return; }
        UniNodespace.clearAll();
        helper.succeed();
    }

    /// 6. CHEMFACTORY COOLANT LINE ///

    private static boolean isCoolantConnection(ChemFactoryEntity factory, GameTestHelper helper, ChemFactoryLayout.Port port) {
        BlockPos ductCell = helper.absolutePos(port.pos().relative(port.side()));
        for (com.hbm.port.api.tile.DirPos con : factory.getCoolantPort().portConnections) {
            if (con.target().equals(ductCell) && con.dir() == port.side()) return true;
        }
        return false;
    }

    @GameTest(template = "oil_layout", batch = "tileport1")
    public static void chemFactoryCoolantLineOnly(GameTestHelper helper) {
        FluidNodespace.clearAll();
        UniNodespace.clearAll();
        ChemFactoryEntity factory = buildChemFactory(helper);
        if (factory == null) { helper.fail("chemical factory core was not created"); return; }
        factory.lps.setFill(2_000);

        // corner ring port (layout entry 0): recipe fluid ports may pass there, spent steam may not
        ChemFactoryLayout.Port corner = ChemFactoryLayout.ports(new BlockPos(8, 6, 8), Direction.NORTH).get(0);
        if (isCoolantConnection(factory, helper, corner)) {
            helper.fail("layout entry 0 unexpectedly is a coolant connection"); return;
        }
        runSteamRig(helper, factory, corner);
        BarrelEntity cornerBarrel = lastBarrel;
        if (cornerBarrel == null || cornerBarrel.tank.getFill() != 0 || factory.lps.getFill() != 2_000) {
            helper.fail("spent steam flowed at a non-coolant corner port"); return;
        }
        clearSteamRig(helper, corner);

        ChemFactoryLayout.Port coolant = null;
        for (ChemFactoryLayout.Port candidate : ChemFactoryLayout.ports(new BlockPos(8, 6, 8), Direction.NORTH)) {
            if (isCoolantConnection(factory, helper, candidate)) coolant = candidate;
        }
        if (coolant == null) { helper.fail("no coolant port in the layout"); return; }
        runSteamRig(helper, factory, coolant);
        if (lastBarrel == null || lastBarrel.tank.getFill() != 2_000 || factory.lps.getFill() != 0) {
            helper.fail("spent steam did not flow through the coolant port"); return;
        }
        clearSteamRig(helper, coolant);
        FluidNodespace.clearAll();
        UniNodespace.clearAll();
        helper.succeed();
    }

    private static BarrelEntity lastBarrel;

    private static void runSteamRig(GameTestHelper helper, ChemFactoryEntity factory, ChemFactoryLayout.Port port) {
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        lastBarrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        duct.setFluidType(HbmFluids.SPENTSTEAM);
        lastBarrel.setTankType(HbmFluids.SPENTSTEAM);
        lastBarrel.tank.setFill(0);
        factory.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        factory.tick();
        FluidNodespace.tick(helper.getLevel());
    }

    private static void clearSteamRig(GameTestHelper helper, ChemFactoryLayout.Port port) {
        BlockPos ductPos = port.pos().relative(port.side());
        helper.setBlock(ductPos, Blocks.AIR);
        helper.setBlock(ductPos.relative(port.side()), Blocks.AIR);
        lastBarrel = null;
    }

    private static ChemFactoryEntity buildChemFactory(GameTestHelper helper) {
        BlockPos core = new BlockPos(8, 6, 8);
        Direction facing = Direction.NORTH;
        BlockPos anchor = core.relative(facing, 2);
        BlockState state = ChemFactoryRegistration.machineChemicalFactory().defaultBlockState().setValue(ChemFactoryBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ChemFactoryBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof ChemFactoryEntity factory ? factory : null;
    }

    /// 7. CYCLOTRON PORTS + CONDITIONAL SLOTS ///

    @GameTest(template = "oil_layout", batch = "tileport1")
    public static void cyclotronPortsSlotsAndPower(GameTestHelper helper) {
        UniNodespace.clearAll();
        ServerLevel level = (ServerLevel) helper.getLevel();
        CyclotronEntity cyclotron = buildCyclotron(helper);
        if (cyclotron == null) { helper.fail("cyclotron core was not created"); return; }
        BlockPos core = cyclotron.getBlockPos();

        PortDef[] defs = cyclotron.getPortDefs();
        List<CyclotronLayout.Port> layout = CyclotronLayout.ports(core);
        if (defs.length != 12 || layout.size() != 12) {
            helper.fail("cyclotron must expose twelve port defs: " + defs.length); return;
        }
        for (CyclotronLayout.Port port : layout) {
            boolean found = false;
            for (PortDef def : defs) {
                if (def.portPositions[0].equals(port.pos())
                        && dirsOf(def).equals(new java.util.LinkedHashSet<>(port.directions()))) found = true;
            }
            if (!found) { helper.fail("no TilePort def for layout port " + port); return; }
        }

        // per-cell conditional slots (EAST team), part agreement and the fallback set
        if (!Arrays.equals(cyclotron.getAccessibleSlotsFromSide(core.offset(2, 0, -1), Direction.EAST), new int[] {0, 3, 6, 7, 8})
                || !Arrays.equals(cyclotron.getAccessibleSlotsFromSide(core.offset(2, 0, 0), Direction.EAST), new int[] {1, 4, 6, 7, 8})
                || !Arrays.equals(cyclotron.getAccessibleSlotsFromSide(core.offset(2, 0, 1), Direction.EAST), new int[] {2, 5, 6, 7, 8})
                || !Arrays.equals(cyclotron.getAccessibleSlotsFromSide(core, Direction.DOWN), new int[] {6, 7, 8})) {
            helper.fail("cyclotron conditional slots do not match the original per-cell teams"); return;
        }
        if (!(level.getBlockEntity(core.offset(2, 0, -1)) instanceof CyclotronPartEntity part)
                || !Arrays.equals(part.getAccessibleSlotsFromSide(core.offset(2, 0, -1), Direction.EAST), new int[] {0, 3, 6, 7, 8})) {
            helper.fail("cyclotron part does not answer the core's conditional slots"); return;
        }

        // real power through the first ring port, cable further east
        BlockPos cablePos = core.offset(3, 0, -1);
        BlockPos sourcePos = core.offset(4, 0, -1);
        helper.getLevel().setBlockAndUpdate(cablePos, EnergyRegistration.RED_CABLE.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get().defaultBlockState());
        CableEntity cable = (CableEntity) level.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) level.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("missing cable/source"); return; }
        source.power = 1_000_000L;
        cyclotron.power = 0L;
        for (int tick = 0; tick < 60; tick++) {
            cyclotron.tick();
            cable.tick(level);
            UniNodespace.tick(level);
        }
        if (cyclotron.power <= 0L) { helper.fail("cyclotron did not charge through its ring port: " + cyclotron.power); return; }
        UniNodespace.clearAll();
        helper.succeed();
    }

    private static CyclotronEntity buildCyclotron(GameTestHelper helper) {
        BlockPos core = new BlockPos(8, 5, 8);
        Direction facing = Direction.NORTH;
        BlockPos anchor = core.relative(facing, CyclotronLayout.OFFSET);
        BlockState state = CyclotronRegistration.MACHINE_CYCLOTRON.get().defaultBlockState().setValue(CyclotronBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((CyclotronBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof CyclotronEntity cyclotron ? cyclotron : null;
    }

    /// 8. PUREX PORTS ///

    @GameTest(template = "oil_layout", batch = "tileport1")
    public static void purexPortsAndPower(GameTestHelper helper) {
        UniNodespace.clearAll();
        ServerLevel level = (ServerLevel) helper.getLevel();
        PurexEntity purex = buildPurex(helper);
        if (purex == null) { helper.fail("PUREX core was not created"); return; }
        BlockPos core = purex.getBlockPos();

        PortDef[] defs = purex.getPortDefs();
        if (defs.length != 16) { helper.fail("PUREX must expose sixteen port defs: " + defs.length); return; }
        for (PortDef def : defs) {
            if (def.portPositions.length != 1) { helper.fail("PUREX defs are single-cell many-to-many ports"); return; }
        }
        PortDef[] expected = TilePortShapes.purex(core);
        boolean shapesMatch = defs.length == expected.length;
        for (int i = 0; shapesMatch && i < defs.length; i++) {
            shapesMatch = Arrays.equals(defs[i].portPositions, expected[i].portPositions)
                    && Arrays.equals(defs[i].portConnections, expected[i].portConnections);
        }
        if (!shapesMatch) {
            helper.fail("PUREX defs do not reproduce TilePortShapes.purex"); return;
        }

        BlockPos cablePos = core.offset(3, 0, -1);
        BlockPos sourcePos = core.offset(4, 0, -1);
        helper.getLevel().setBlockAndUpdate(cablePos, EnergyRegistration.RED_CABLE.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get().defaultBlockState());
        CableEntity cable = (CableEntity) level.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) level.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("missing cable/source"); return; }
        source.power = 1_000_000L;
        purex.power = 0L;
        for (int tick = 0; tick < 60; tick++) {
            purex.tick();
            cable.tick(level);
            UniNodespace.tick(level);
        }
        if (purex.power <= 0L) { helper.fail("PUREX did not charge through its ring port: " + purex.power); return; }
        UniNodespace.clearAll();
        helper.succeed();
    }

    private static PurexEntity buildPurex(GameTestHelper helper) {
        BlockPos core = new BlockPos(8, 5, 8);
        Direction facing = Direction.NORTH;
        BlockPos anchor = core.relative(facing, 2);
        BlockState state = CyclotronRegistration.MACHINE_PUREX.get().defaultBlockState().setValue(PurexBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((PurexBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof PurexEntity purex ? purex : null;
    }

    /// 9. ADAPTIVE MODULE TOGGLES ///

    @GameTest(template = "empty", batch = "tileport1")
    public static void adaptiveModuleTogglesAndRebuilds(GameTestHelper helper) {
        FluidNodespace.clearAll();
        ServerLevel level = (ServerLevel) helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        HbmFluidTank inTank = new HbmFluidTank(HbmFluids.WATER, 1_000);
        HbmFluidTank outTank = new HbmFluidTank(HbmFluids.STEAM, 1_000);
        outTank.setFill(500);
        StubTransceiver owner = new StubTransceiver(new HbmFluidTank[] {inTank}, new HbmFluidTank[] {outTank});

        ModulePortManFluidAdaptive module = new ModulePortManFluidAdaptive(owner)
                .setInputTanks(inTank).setOutputTanks(outTank);
        PortDef[] defs = TilePortShapes.around(pos);
        module.update(level, defs);
        module.update(level, defs);
        if (module.inPorts[0].fluidNode() == null || module.outPorts[0].fluidNode() == null) {
            helper.fail("adaptive ports did not create their nodes"); return;
        }
        TilePort oldOut = module.outPorts[0];
        module.toggleOutput(outTank, false);
        module.update(level, defs);
        if (module.outPorts[0] != oldOut || module.outPorts[0].fluidNode() != null || module.outPorts[0].isEnabled()) {
            helper.fail("toggled-off output port must hold no node"); return;
        }
        module.toggleOutput(outTank, true);
        module.update(level, defs);
        if (module.outPorts[0].fluidNode() == null) {
            helper.fail("re-enabled output port must recreate its node"); return;
        }
        // shape identity change rebuilds every port with the new defs
        module.update(level, TilePortShapes.horizontal(pos));
        if (module.outPorts[0] == oldOut) {
            helper.fail("shape change must rebuild the port objects"); return;
        }
        module.destroy(level);
        FluidNodespace.clearAll();
        helper.succeed();
    }

    /// 10. LEGACY SCAN FALLBACK ///

    @GameTest(template = "empty", batch = "tileport1")
    public static void legacyScanFallbackStillConnects(GameTestHelper helper) {
        UniNodespace.clearAll();
        ServerLevel level = (ServerLevel) helper.getLevel();
        BlockPos providerPos = helper.absolutePos(new BlockPos(4, 2, 4));
        BlockPos cablePos = providerPos.east();
        BlockPos receiverPos = providerPos.east().east();
        helper.getLevel().setBlockAndUpdate(providerPos, EnergyRegistration.POWER_TEST_PROVIDER.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(cablePos, EnergyRegistration.RED_CABLE.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(receiverPos, EnergyRegistration.POWER_TEST_RECEIVER.get().defaultBlockState());
        CableEntity cable = (CableEntity) level.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) level.getBlockEntity(providerPos);
        PowerTestContent.ReceiverEntity receiver = (PowerTestContent.ReceiverEntity) level.getBlockEntity(receiverPos);
        if (cable == null || source == null || receiver == null) { helper.fail("missing legacy rig"); return; }
        if (receiver instanceof com.hbm.port.api.tile.IPortManaged) {
            helper.fail("test receiver must stay on the legacy scan path"); return;
        }
        source.power = 1_000L;
        receiver.power = 0L;
        for (int tick = 0; tick < 40; tick++) {
            cable.tick(level);
            UniNodespace.tick(level);
        }
        if (receiver.power != 1_000L || source.power != 0L) {
            helper.fail("legacy scan subscription broke: receiver=" + receiver.power + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }
}
