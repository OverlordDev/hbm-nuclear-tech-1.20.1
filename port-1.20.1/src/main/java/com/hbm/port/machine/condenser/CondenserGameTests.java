package com.hbm.port.machine.condenser;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNet;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.turbine.IndustrialTurbineBlock;
import com.hbm.port.machine.turbine.IndustrialTurbineEntity;
import com.hbm.port.machine.turbine.TurbineLayout;
import com.hbm.port.machine.turbine.TurbineRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the steam condenser: block properties and loot, the two 100 mB tanks, the
 * one-to-one SPENTSTEAM to WATER conversion with its output-space limit, the empty-input and
 * waterTimer behaviour, the original NBT keys, discovery on all six faces through the fluid
 * nodespace, and the closed loop where an industrial turbine's spent steam travels through a real
 * duct into the condenser and comes back as water.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CondenserGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(8, 1, 6);
    private static final BlockPos CONDENSER = new BlockPos(4, 1, 9);

    @GameTest(template = "empty")
    public static void condenserBlockContractAndTanks(GameTestHelper helper) {
        Block block = CondenserRegistration.MACHINE_CONDENSER.get();
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, block);
        BlockPos absolute = helper.absolutePos(pos);
        BlockState state = helper.getLevel().getBlockState(absolute);

        if (state.getDestroySpeed(helper.getLevel(), absolute) != 5.0F || block.getExplosionResistance() != 10.0F) {
            helper.fail("Condenser hardness/resistance do not match the original 5/10");
            return;
        }
        if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Condenser is not tagged mineable with a pickaxe");
            return;
        }
        if (block.asItem() == Items.AIR) {
            helper.fail("Condenser block has no item");
            return;
        }
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), absolute, null, null, new ItemStack(Items.IRON_PICKAXE));
        if (drops.size() != 1 || !drops.get(0).is(block.asItem())) {
            helper.fail("Condenser loot table does not drop the machine");
            return;
        }
        Player player = helper.makeMockPlayer();
        InteractionResult use = state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        if (use.consumesAction()) {
            helper.fail("The condenser has no GUI, but a right click was consumed");
            return;
        }

        CondenserEntity condenser = helper.getBlockEntity(pos) instanceof CondenserEntity entity ? entity : null;
        if (condenser == null) {
            helper.fail("Condenser block entity was not created");
            return;
        }
        if (condenser.tanks.length != 2 || condenser.getAllTanks().length != 2) {
            helper.fail("Condenser does not own exactly two tanks");
            return;
        }
        if (condenser.inputTank().getTankType() != HbmFluids.SPENTSTEAM || condenser.inputTank().getMaxFill() != 100
                || condenser.inputTank().getFill() != 0) {
            helper.fail("Input tank is not an empty 100 mB SPENTSTEAM tank");
            return;
        }
        if (condenser.outputTank().getTankType() != HbmFluids.WATER || condenser.outputTank().getMaxFill() != 100
                || condenser.outputTank().getFill() != 0) {
            helper.fail("Output tank is not an empty 100 mB WATER tank");
            return;
        }
        if (condenser.getReceivingTanks().length != 1 || condenser.getReceivingTanks()[0] != condenser.inputTank()
                || condenser.getSendingTanks().length != 1 || condenser.getSendingTanks()[0] != condenser.outputTank()) {
            helper.fail("Transceiver tanks do not expose the input as receiving and the output as sending");
            return;
        }
        if (condenser.getPorts().size() != 6) {
            helper.fail("TilePortShapes.around should expose six connections, found " + condenser.getPorts().size());
            return;
        }
        for (Direction side : Direction.values()) {
            if (!condenser.getPorts().contains(new CondenserEntity.Port(absolute.relative(side), side))
                    || !condenser.canConnect(HbmFluids.SPENTSTEAM, side)
                    || !condenser.canConnect(HbmFluids.WATER, side)) {
                helper.fail("Condenser does not accept its two fluids on side " + side);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void convertsOneToOneAndRespectsOutputSpace(GameTestHelper helper) {
        CondenserEntity condenser = placeCondenser(helper, new BlockPos(1, 1, 1));
        if (condenser == null) {
            helper.fail("Condenser block entity was not created");
            return;
        }
        condenser.inputTank().setFill(80);
        condenser.outputTank().setFill(30);

        condenser.tick();
        if (condenser.inputTank().getFill() != 10 || condenser.outputTank().getFill() != 100 || condenser.throughput != 70) {
            helper.fail("70 mB of free output space did not convert 70 mB one-to-one: input="
                    + condenser.inputTank().getFill() + " output=" + condenser.outputTank().getFill()
                    + " throughput=" + condenser.throughput);
            return;
        }

        condenser.inputTank().setFill(100);
        condenser.outputTank().setFill(95);
        condenser.tick();
        if (condenser.inputTank().getFill() != 95 || condenser.outputTank().getFill() != 100
                || condenser.throughput != 5 || condenser.waterTimer != 20) {
            helper.fail("Five mB of free output space did not convert exactly five mB: input="
                    + condenser.inputTank().getFill() + " output=" + condenser.outputTank().getFill()
                    + " throughput=" + condenser.throughput);
            return;
        }

        condenser.inputTank().setFill(50);
        condenser.outputTank().setFill(100);
        condenser.tick();
        if (condenser.inputTank().getFill() != 50 || condenser.outputTank().getFill() != 100
                || condenser.throughput != 0) {
            helper.fail("A full output tank still converted spent steam");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emptyInputDoesNotConvert(GameTestHelper helper) {
        CondenserEntity condenser = placeCondenser(helper, new BlockPos(1, 1, 1));
        if (condenser == null) {
            helper.fail("Condenser block entity was not created");
            return;
        }
        for (int tick = 0; tick < 10; tick++) condenser.tick();
        if (condenser.inputTank().getFill() != 0 || condenser.outputTank().getFill() != 0
                || condenser.waterTimer != 0 || condenser.throughput != 0) {
            helper.fail("An empty spent steam tank produced water or a water timer pulse");
            return;
        }
        if (condenser.age != 0) {
            helper.fail("The original age counter did not wrap back to 0");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterTimerIsSetOnConversionAndCountsDown(GameTestHelper helper) {
        CondenserEntity condenser = placeCondenser(helper, new BlockPos(1, 1, 1));
        if (condenser == null) {
            helper.fail("Condenser block entity was not created");
            return;
        }
        condenser.inputTank().setFill(5);

        condenser.tick();
        if (condenser.waterTimer != 20 || condenser.outputTank().getFill() != 5) {
            helper.fail("A converting tick did not set waterTimer to 20: " + condenser.waterTimer);
            return;
        }

        condenser.inputTank().setFill(0);
        condenser.tick();
        if (condenser.waterTimer != 19) {
            helper.fail("waterTimer did not count down to 19: " + condenser.waterTimer);
            return;
        }
        condenser.tick();
        if (condenser.waterTimer != 18) {
            helper.fail("waterTimer did not count down to 18: " + condenser.waterTimer);
            return;
        }

        condenser.inputTank().setFill(1);
        condenser.tick();
        if (condenser.waterTimer != 20) {
            helper.fail("A new conversion did not reset waterTimer to 20: " + condenser.waterTimer);
            return;
        }
        condenser.inputTank().setFill(0);
        for (int tick = 0; tick < 25; tick++) condenser.tick();
        if (condenser.waterTimer != 0) {
            helper.fail("waterTimer did not stop at 0: " + condenser.waterTimer);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        CondenserEntity condenser = newCondenser();
        condenser.inputTank().setFill(42);
        condenser.outputTank().setFill(17);
        condenser.waterTimer = 7;

        CompoundTag saved = condenser.saveWithFullMetadata();
        if (saved.getInt("water") != 42 || saved.getInt("water_max") != 100
                || saved.getInt("water_type") != HbmFluids.SPENTSTEAM.getId()
                || saved.getInt("steam") != 17 || saved.getInt("steam_max") != 100
                || saved.getInt("steam_type") != HbmFluids.WATER.getId()) {
            helper.fail("Condenser NBT does not use the original water/steam tank keys");
            return;
        }
        if (saved.contains("waterTimer")) {
            helper.fail("The transient waterTimer must not be saved, exactly like the original");
            return;
        }

        CondenserEntity loaded = newCondenser();
        loaded.load(saved);
        if (loaded.inputTank().getTankType() != HbmFluids.SPENTSTEAM || loaded.inputTank().getFill() != 42
                || loaded.inputTank().getMaxFill() != 100
                || loaded.outputTank().getTankType() != HbmFluids.WATER || loaded.outputTank().getFill() != 17
                || loaded.outputTank().getMaxFill() != 100 || loaded.waterTimer != 0) {
            helper.fail("Condenser tanks did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void allSixSidesAreDiscoveredByFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        BlockPos center = new BlockPos(1, 1, 1);
        CondenserEntity condenser = placeCondenser(helper, center);
        if (condenser == null) {
            helper.fail("Condenser block entity was not created");
            return;
        }

        List<FluidDuctEntity> ducts = new ArrayList<>(6);
        int index = 0;
        for (Direction side : Direction.values()) {
            // Alternating types prove that both typed port groups cover all six faces.
            FluidDuctEntity duct = placeDuct(helper, center.relative(side),
                    index++ % 2 == 0 ? HbmFluids.SPENTSTEAM : HbmFluids.WATER);
            if (duct == null) {
                helper.fail("Missing duct on side " + side);
                return;
            }
            ducts.add(duct);
        }
        for (FluidDuctEntity duct : ducts) duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        for (FluidDuctEntity duct : ducts) {
            FluidNode node = duct.getNode();
            if (node == null || !node.hasValidNet()) {
                helper.fail("A side duct did not join a net");
                return;
            }
            FluidNet net = node.net;
            if (!net.getReceiverEntries().contains(condenser) || !net.getProviderEntries().contains(condenser)) {
                helper.fail("The condenser was not discovered on the " + duct.getFluidType() + " net");
                return;
            }
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "turbine_layout")
    public static void turbineSpentSteamThroughDuctBecomesWater(GameTestHelper helper) {
        FluidNodespace.clearAll();
        IndustrialTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) {
            helper.fail("Turbine core was not created");
            return;
        }
        turbine.tanks[0].setTankType(HbmFluids.STEAM);
        turbine.tanks[0].setFill(500);
        turbine.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        turbine.tanks[1].setFill(0);
        turbine.powerBuffer = 0L;
        turbine.flywheel_energy = 0L;
        turbine.maxPower = 0L;
        turbine.spin = 0D;

        turbine.tick();
        if (turbine.tanks[1].getFill() != 1) {
            helper.fail("The turbine did not produce one mB of spent steam: " + turbine.tanks[1].getFill());
            return;
        }

        CondenserEntity condenser = placeCondenser(helper, CONDENSER);
        if (condenser == null) {
            helper.fail("Condenser block entity was not created");
            return;
        }
        FluidDuctEntity first = placeDuct(helper, new BlockPos(6, 1, 9), HbmFluids.SPENTSTEAM);
        FluidDuctEntity second = placeDuct(helper, new BlockPos(5, 1, 9), HbmFluids.SPENTSTEAM);
        if (first == null || second == null) {
            helper.fail("Missing spent steam duct between the turbine and the condenser");
            return;
        }
        first.tick(helper.getLevel());
        second.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        if (turbine.tanks[1].getFill() != 0) {
            helper.fail("Spent steam did not leave the turbine through the duct: " + turbine.tanks[1].getFill());
            return;
        }
        if (condenser.inputTank().getFill() != 1) {
            helper.fail("The condenser did not receive the turbine's spent steam: " + condenser.inputTank().getFill());
            return;
        }

        condenser.tick();
        if (condenser.inputTank().getFill() != 0 || condenser.outputTank().getFill() != 1
                || condenser.outputTank().getTankType() != HbmFluids.WATER) {
            helper.fail("The condenser did not return the spent steam as one mB of water: spent="
                    + condenser.inputTank().getFill() + " water=" + condenser.outputTank().getFill());
            return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    private static CondenserEntity newCondenser() {
        return new CondenserEntity(BlockPos.ZERO, CondenserRegistration.MACHINE_CONDENSER.get().defaultBlockState());
    }

    private static CondenserEntity placeCondenser(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, CondenserRegistration.MACHINE_CONDENSER.get());
        return helper.getBlockEntity(pos) instanceof CondenserEntity condenser ? condenser : null;
    }

    private static FluidDuctEntity placeDuct(GameTestHelper helper, BlockPos pos, HbmFluid fluid) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        if (!(helper.getBlockEntity(pos) instanceof FluidDuctEntity duct)) return null;
        duct.setFluidType(fluid);
        return duct;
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
}
