package com.hbm.port.machine.turbine;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.boiler.BoilerRegistration;
import com.hbm.port.machine.boiler.HeatBoilerBlock;
import com.hbm.port.machine.boiler.HeatBoilerEntity;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the industrial steam turbine: multiblock placement and dismantling, the seven
 * original port cells and their directions, the 100 mB -> 1 mB / 200 HE conversion, the flywheel
 * power target, empty input and full output behaviour, NBT keys, the power port through a real
 * PowerNet and cable, the boiler -> duct -> turbine chain, and single subscription of several ports
 * on one duct net.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class IndustrialTurbineGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(8, 1, 6);

    @GameTest(template = "turbine_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        if (!helper.getLevel().getBlockState(helper.absolutePos(CORE)).is(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get())) {
            helper.fail("The clicked anchor was not moved to the core position"); return;
        }
        if (!java.util.Arrays.equals(TurbineLayout.dimensions(), new int[]{2, 0, 3, 3, 1, 1}) || TurbineLayout.offset() != 3) {
            helper.fail("Turbine dimensions/offset do not match the original {2,0,3,3,1,1}/3"); return;
        }

        List<BlockPos> occupied = TurbineLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != TurbineLayout.VOLUME || occupied.size() != 63) {
            helper.fail("Turbine volume is not the 7 x 3 x 3 original volume: " + occupied.size()); return;
        }
        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!IndustrialTurbinePartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = TurbineLayout.isPort(CORE, FACING, pos);
            if (state.getValue(IndustrialTurbinePartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof IndustrialTurbinePortEntity port)
                        || port.getFluidCore() != turbine || port.getEnergyHandler() != turbine) {
                    helper.fail("Port part at " + pos + " does not resolve to the turbine core"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 7) { helper.fail("Expected seven port entities, found " + portEntities); return; }

        BlockPos core = helper.absolutePos(CORE);
        Direction lateral = FACING.getClockWise();
        List<TurbineLayout.Port> fluidPorts = List.of(
                new TurbineLayout.Port(core.relative(FACING, 3).relative(lateral), lateral),
                new TurbineLayout.Port(core.relative(FACING, 3).relative(lateral.getOpposite()), lateral.getOpposite()),
                new TurbineLayout.Port(core.relative(FACING, -1).relative(lateral), lateral),
                new TurbineLayout.Port(core.relative(FACING, -1).relative(lateral.getOpposite()), lateral.getOpposite()),
                new TurbineLayout.Port(core.relative(FACING, 3).above(2), Direction.UP),
                new TurbineLayout.Port(core.relative(FACING, -1).above(2), Direction.UP)
        );
        List<TurbineLayout.Port> powerPorts = List.of(
                new TurbineLayout.Port(core.relative(FACING, -3).above(1), FACING.getOpposite())
        );
        if (!turbine.getFluidPorts().equals(fluidPorts) || !turbine.getPowerPorts().equals(powerPorts)) {
            helper.fail("Port positions or directions do not match the original getAllPorts table"); return;
        }
        if (!turbine.canConnect(FACING.getOpposite()) || turbine.canConnect(FACING)
                || turbine.canConnect(lateral) || turbine.canConnect(Direction.UP)) {
            helper.fail("The energy portal is not restricted to the rear face"); return;
        }
        if (!turbine.canConnect(HbmFluids.STEAM, lateral) || !turbine.canConnect(HbmFluids.SPENTSTEAM, lateral)
                || turbine.canConnect(HbmFluids.STEAM, FACING) || turbine.canConnect(HbmFluids.STEAM, FACING.getOpposite())
                || turbine.canConnect(HbmFluids.WATER, lateral)) {
            helper.fail("Fluid connection filtering does not match the original canConnect(type, dir)"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.offset(1, 0, 0)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        if (turbine.isLoaded()) { helper.fail("The removed core still reports itself as loaded"); return; }

        turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void oneOperationConsumesHundredSteamIntoOneSpentSteam(GameTestHelper helper) {
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        setTanks(turbine, 500, 0);

        turbine.tick();
        if (turbine.tanks[0].getFill() != 400 || turbine.tanks[1].getFill() != 1) {
            helper.fail("100 mB steam did not become 1 mB spent steam: steam=" + turbine.tanks[0].getFill()
                    + " spent=" + turbine.tanks[1].getFill()); return;
        }
        if (!turbine.operational || turbine.info[0] != 100 || turbine.info[1] != 1 || turbine.info[2] != 200) {
            helper.fail("The operation info does not report 100 mB in, 1 mB out and 200 HE"); return;
        }
        if (turbine.powerBuffer != 200 || turbine.flywheel_energy != 0 || turbine.lastPowerTarget != 200) {
            helper.fail("200 HE did not travel through the flywheel into the power buffer: buffer="
                    + turbine.powerBuffer + " flywheel=" + turbine.flywheel_energy); return;
        }
        if (turbine.maxPower != 300_000 || Math.abs(turbine.spin - 200D / IndustrialTurbineEntity.FLYWHEEL_MAX_ENERGY) > 1.0E-12D) {
            helper.fail("maxPower/spin do not use the original ceiling and flywheel mass: max=" + turbine.maxPower
                    + " spin=" + turbine.spin); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void flywheelHoldsPowerAndReleasesTheOriginalTarget(GameTestHelper helper) {
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        setTanks(turbine, IndustrialTurbineEntity.INPUT_CAPACITY, 0);

        turbine.tick();
        if (turbine.tanks[0].getFill() != 600_000 || turbine.tanks[1].getFill() != 1_500) {
            helper.fail("A full tank did not consume 1,500 operations: steam=" + turbine.tanks[0].getFill()
                    + " spent=" + turbine.tanks[1].getFill()); return;
        }
        if (turbine.info[2] != 300_000 || turbine.flywheel_energy != 285_000 || turbine.powerBuffer != 15_000) {
            helper.fail("The flywheel target is not min(max(spin, 0.05) * maxPower, flywheel): generated="
                    + turbine.info[2] + " left=" + turbine.flywheel_energy + " released=" + turbine.powerBuffer); return;
        }
        if (turbine.maxPower != 300_000 || turbine.lastPowerTarget != 15_000 || Math.abs(turbine.spin - 0.006D) > 1.0E-12D) {
            helper.fail("The full-tank spin/target/maxPower values differ from the original: spin=" + turbine.spin
                    + " target=" + turbine.lastPowerTarget + " max=" + turbine.maxPower); return;
        }

        // The next tick consumes another 20% of the remaining steam and spins the flywheel up.
        turbine.tick();
        if (turbine.tanks[0].getFill() != 480_000 || turbine.tanks[1].getFill() != 2_700 || turbine.flywheel_energy != 510_000) {
            helper.fail("The second tick did not follow the geometric 20% consumption: steam=" + turbine.tanks[0].getFill()
                    + " spent=" + turbine.tanks[1].getFill() + " flywheel=" + turbine.flywheel_energy); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void emptySteamStopsConsumptionAndGeneration(GameTestHelper helper) {
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        setTanks(turbine, 0, 0);

        turbine.tick();
        if (turbine.tanks[0].getFill() != 0 || turbine.tanks[1].getFill() != 0 || turbine.flywheel_energy != 0
                || turbine.powerBuffer != 0 || turbine.operational || turbine.maxPower != 0) {
            helper.fail("An empty steam tank still produced power or spent steam"); return;
        }

        setTanks(turbine, 500, 0);
        turbine.tick();
        if (turbine.tanks[0].getFill() != 400 || turbine.powerBuffer != 200) {
            helper.fail("Setup operation did not run: steam=" + turbine.tanks[0].getFill() + " power=" + turbine.powerBuffer); return;
        }

        turbine.tanks[0].setFill(0);
        turbine.tanks[1].setFill(0);
        turbine.flywheel_energy = 0;
        turbine.maxPower = 0;
        turbine.tick();
        if (turbine.tanks[0].getFill() != 0 || turbine.tanks[1].getFill() != 0 || turbine.flywheel_energy != 0
                || turbine.powerBuffer != 0 || turbine.operational) {
            helper.fail("An emptied steam tank kept generating after the flywheel drained"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void fullSpentSteamTankStops(GameTestHelper helper) {
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        setTanks(turbine, IndustrialTurbineEntity.INPUT_CAPACITY, IndustrialTurbineEntity.OUTPUT_CAPACITY);

        turbine.tick();
        if (turbine.tanks[0].getFill() != IndustrialTurbineEntity.INPUT_CAPACITY
                || turbine.tanks[1].getFill() != IndustrialTurbineEntity.OUTPUT_CAPACITY
                || turbine.flywheel_energy != 0 || turbine.powerBuffer != 0 || turbine.operational) {
            helper.fail("A full spent steam tank still consumed steam"); return;
        }

        turbine.tanks[1].setFill(IndustrialTurbineEntity.OUTPUT_CAPACITY - 1);
        turbine.tick();
        if (turbine.tanks[0].getFill() != IndustrialTurbineEntity.INPUT_CAPACITY - 100
                || turbine.tanks[1].getFill() != IndustrialTurbineEntity.OUTPUT_CAPACITY
                || turbine.powerBuffer != 200) {
            helper.fail("One free mB of output space did not allow exactly one operation: steam="
                    + turbine.tanks[0].getFill() + " spent=" + turbine.tanks[1].getFill() + " power=" + turbine.powerBuffer); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void noSpentSteamWithoutInput(GameTestHelper helper) {
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        setTanks(turbine, 0, 0);

        for (int tick = 0; tick < 10; tick++) turbine.tick();
        if (turbine.tanks[1].getFill() != 0 || turbine.tanks[1].getTankType() != HbmFluids.SPENTSTEAM) {
            helper.fail("Empty steam input produced spent steam or lost the output tank type"); return;
        }

        turbine.tanks[0].setTankType(HbmFluids.WATER);
        turbine.tanks[0].setFill(1_000);
        turbine.tanks[1].setFill(5);
        turbine.tick();
        if (turbine.tanks[1].getTankType() != HbmFluids.NONE || turbine.tanks[1].getFill() != 0
                || turbine.tanks[0].getFill() != 1_000) {
            helper.fail("A non-coolable input did not disable and clear the spent steam tank"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        IndustrialTurbineEntity turbine = new IndustrialTurbineEntity(BlockPos.ZERO,
                TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get().defaultBlockState());
        turbine.tanks[0].setFill(123_456);
        turbine.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        turbine.tanks[1].setFill(654_321);
        turbine.powerBuffer = 777L;
        turbine.lastPowerTarget = 111L;
        turbine.flywheel_energy = 888L;
        turbine.maxPower = 999L;
        turbine.spin = 0.25D;

        CompoundTag saved = turbine.saveWithFullMetadata();
        if (saved.getInt("water") != 123_456 || saved.getInt("water_max") != IndustrialTurbineEntity.INPUT_CAPACITY
                || saved.getInt("water_type") != HbmFluids.STEAM.getId()
                || saved.getInt("steam") != 654_321 || saved.getInt("steam_max") != IndustrialTurbineEntity.OUTPUT_CAPACITY
                || saved.getInt("steam_type") != HbmFluids.SPENTSTEAM.getId()
                || saved.getLong("power") != 777L || saved.getLong("lastPowerTarget") != 111L
                || saved.getLong("flywheel_energy") != 888L || saved.getLong("maxPower") != 999L
                || saved.getDouble("spin") != 0.25D) {
            helper.fail("Turbine NBT does not use the original water/steam/power/flywheel keys"); return;
        }

        IndustrialTurbineEntity loaded = new IndustrialTurbineEntity(BlockPos.ZERO,
                TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.tanks[0].getTankType() != HbmFluids.STEAM || loaded.tanks[0].getFill() != 123_456
                || loaded.tanks[0].getMaxFill() != IndustrialTurbineEntity.INPUT_CAPACITY
                || loaded.tanks[1].getTankType() != HbmFluids.SPENTSTEAM || loaded.tanks[1].getFill() != 654_321
                || loaded.tanks[1].getMaxFill() != IndustrialTurbineEntity.OUTPUT_CAPACITY
                || loaded.powerBuffer != 777L || loaded.lastPowerTarget != 111L || loaded.flywheel_energy != 888L
                || loaded.maxPower != 999L || loaded.spin != 0.25D) {
            helper.fail("Turbine data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void powerPortFeedsPowerNetReceiver(GameTestHelper helper) {
        UniNodespace.clearAll();
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        BlockPos cablePos = CORE.relative(FACING, -4).above(1);
        BlockPos receiverPos = cablePos.west();
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(receiverPos, EnergyRegistration.POWER_TEST_RECEIVER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ReceiverEntity receiver = (PowerTestContent.ReceiverEntity) helper.getBlockEntity(receiverPos);
        if (cable == null || receiver == null) { helper.fail("Missing cable or test receiver"); return; }

        setTanks(turbine, 500, 0);
        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        PowerNet net = cable.getNode() == null ? null : cable.getNode().net;
        if (net == null) { helper.fail("The power port did not join the cable net"); return; }
        if (net.providerCount() != 1 || net.receiverCount() != 1) {
            helper.fail("The power net subscribed " + net.providerCount() + " providers and " + net.receiverCount() + " receivers");
            return;
        }

        turbine.tick();
        if (turbine.powerBuffer != 200) { helper.fail("The turbine did not buffer 200 HE: " + turbine.powerBuffer); return; }
        UniNodespace.tick(helper.getLevel());
        if (receiver.power != 200L || turbine.getPower() != 0L) {
            helper.fail("Power did not move from the rear port into the receiver: receiver=" + receiver.power
                    + " turbine=" + turbine.getPower()); return;
        }
        if (turbine.getMaxPower() != turbine.getPower()) {
            helper.fail("getMaxPower no longer mirrors the power buffer"); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void twoPortsOnOneDuctNetSubscribeTheCoreOnce(GameTestHelper helper) {
        FluidNodespace.clearAll();
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        List<FluidDuctEntity> ducts = new ArrayList<>();
        for (int dz = 0; dz <= 4; dz++) {
            FluidDuctEntity duct = placeDuct(helper, new BlockPos(6, 1, 5 + dz));
            if (duct == null) { helper.fail("Missing duct at z=" + (5 + dz)); return; }
            ducts.add(duct);
        }
        for (FluidDuctEntity duct : ducts) duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        FluidDuctEntity first = ducts.get(0);
        if (first.getNode() == null || !first.getNode().hasValidNet()) { helper.fail("The duct net was not established"); return; }
        // Every transceiver is subscribed as both provider and receiver; the identity sets must hold
        // the one core exactly once in each role even though two different ports touch this net.
        if (first.getNode().net.receiverCount() != 1 || first.getNode().net.providerCount() != 1) {
            helper.fail("Two ports of the same turbine were subscribed as " + first.getNode().net.receiverCount()
                    + " receivers and " + first.getNode().net.providerCount() + " providers"); return;
        }
        if (first.getNode().net.getType() != HbmFluids.STEAM) { helper.fail("The duct net is not a STEAM net"); return; }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void boilerDuctTurbineChain(GameTestHelper helper) {
        FluidNodespace.clearAll();
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        HeatBoilerEntity boiler = buildBoiler(helper, new BlockPos(2, 1, 2), FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        helper.setBlock(new BlockPos(2, 0, 2), FireboxRegistration.FIREBOX.get());
        FireboxEntity firebox = (FireboxEntity) helper.getBlockEntity(new BlockPos(2, 0, 2));
        if (firebox == null) { helper.fail("Missing firebox heat source"); return; }
        firebox.heatEnergy = HeatBoilerEntity.MAX_HEAT;
        boiler.waterTank().setTankType(HbmFluids.WATER);
        boiler.waterTank().setFill(HeatBoilerEntity.WATER_CAPACITY);
        boiler.tick();
        if (boiler.steamTank().getFill() != 160_000) {
            helper.fail("The boiler did not turn 16,000 mB water into 160,000 mB steam: " + boiler.steamTank().getFill()); return;
        }

        int[][] path = {{4, 1, 2}, {4, 1, 3}, {4, 1, 4}, {4, 1, 5}, {5, 1, 5}, {6, 1, 5}};
        List<FluidDuctEntity> ducts = new ArrayList<>();
        for (int[] p : path) {
            FluidDuctEntity duct = placeDuct(helper, new BlockPos(p[0], p[1], p[2]));
            if (duct == null) { helper.fail("Missing chain duct at " + p[0] + "," + p[1] + "," + p[2]); return; }
            ducts.add(duct);
        }
        for (FluidDuctEntity duct : ducts) duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (turbine.tanks[0].getFill() != 160_000 || boiler.steamTank().getFill() != 0) {
            helper.fail("Steam did not flow from the boiler into the turbine: turbine=" + turbine.tanks[0].getFill()
                    + " boiler=" + boiler.steamTank().getFill()); return;
        }

        turbine.tick();
        if (turbine.tanks[0].getFill() != 128_000 || turbine.tanks[1].getFill() != 320
                || turbine.powerBuffer != 15_000 || turbine.flywheel_energy != 49_000) {
            helper.fail("The turbine did not turn the boiler steam into spent steam and power: steam="
                    + turbine.tanks[0].getFill() + " spent=" + turbine.tanks[1].getFill()
                    + " power=" + turbine.powerBuffer + " flywheel=" + turbine.flywheel_energy); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    private static IndustrialTurbineEntity buildTurbine(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, TurbineLayout.OFFSET);
        BlockState state = TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get().defaultBlockState()
                .setValue(IndustrialTurbineBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((IndustrialTurbineBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof IndustrialTurbineEntity turbine ? turbine : null;
    }

    private static HeatBoilerEntity buildBoiler(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = BoilerRegistration.MACHINE_BOILER.get().defaultBlockState().setValue(HeatBoilerBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((HeatBoilerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof HeatBoilerEntity boiler ? boiler : null;
    }

    private static FluidDuctEntity placeDuct(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        if (!(helper.getBlockEntity(pos) instanceof FluidDuctEntity duct)) return null;
        duct.setFluidType(HbmFluids.STEAM);
        return duct;
    }

    private static void setTanks(IndustrialTurbineEntity turbine, int steam, int spent) {
        turbine.tanks[0].setTankType(HbmFluids.STEAM);
        turbine.tanks[0].setFill(steam);
        turbine.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        turbine.tanks[1].setFill(spent);
        turbine.powerBuffer = 0L;
        turbine.lastPowerTarget = 0L;
        turbine.flywheel_energy = 0L;
        turbine.maxPower = 0L;
        turbine.spin = 0D;
    }
}
