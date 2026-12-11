package com.hbm.port.machine;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNet;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Fluid-stage-2 integration tests: blast furnace port parts resolve to the core through
 * {@code IFluidProxy}, and the flue gas produced by the furnace travels through a FLUE duct into
 * the steel barrel. Everything is driven directly (furnace ticks, duct ticks and
 * {@link FluidNodespace#tick}) so the tests do not depend on the server tick event.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlastFurnaceFluidGameTests {
    private static final BlockPos CORE = new BlockPos(0, 1, 1);
    private static final BlockPos PORT_SOUTH = new BlockPos(0, 1, 2);
    private static final BlockPos DUCT = new BlockPos(0, 1, 3);
    private static final BlockPos BARREL = new BlockPos(0, 1, 4);

    @GameTest(template = "empty")
    public static void portPartsResolveToTheCoreOnce(GameTestHelper helper) {
        FluidNodespace.clearAll();
        BlockPos firstPort = new BlockPos(1, 0, 0);
        BlockPos secondPort = new BlockPos(0, 0, 1);
        BlockPos ductPos = new BlockPos(1, 0, 1);

        helper.setBlock(BlockPos.ZERO, HbmPort.BLAST_FURNACE.get());
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(firstPort),
                HbmPort.BLAST_FURNACE_PART.get().defaultBlockState().setValue(BlastFurnacePartBlock.DX, 2)
                        .setValue(BlastFurnacePartBlock.DY, 0).setValue(BlastFurnacePartBlock.DZ, 1)
                        .setValue(BlastFurnacePartBlock.PORT, true));
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(secondPort),
                HbmPort.BLAST_FURNACE_PART.get().defaultBlockState().setValue(BlastFurnacePartBlock.DX, 1)
                        .setValue(BlastFurnacePartBlock.DY, 0).setValue(BlastFurnacePartBlock.DZ, 2)
                        .setValue(BlastFurnacePartBlock.PORT, true));

        BlastFurnaceEntity furnace = (BlastFurnaceEntity) helper.getBlockEntity(BlockPos.ZERO);
        BlastFurnacePortEntity first = (BlastFurnacePortEntity) helper.getBlockEntity(firstPort);
        BlastFurnacePortEntity second = (BlastFurnacePortEntity) helper.getBlockEntity(secondPort);
        if (furnace == null || first == null || second == null) {
            helper.fail("Missing blast furnace core or port block entity"); return;
        }
        if (first.getFluidCore() != furnace || second.getFluidCore() != furnace) {
            helper.fail("A port part did not resolve to its blast furnace core"); return;
        }

        FluidDuctEntity duct = placeDuct(helper, ductPos, HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        FluidNode node = duct.getNode();
        FluidNet net = node == null ? null : node.net;
        if (net == null) { helper.fail("Duct net was not established"); return; }
        if (net.providerCount() != 1 || net.receiverCount() != 1) {
            helper.fail("Port parts subscribed the core " + net.providerCount() + "/" + net.receiverCount() + " times"); return;
        }
        if (net.getProviderEntries().iterator().next() != (IFluidUser) furnace) {
            helper.fail("The subscribed provider is not the blast furnace core"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout", timeoutTicks = 40)
    public static void flueFlowsThroughDuctIntoBarrelAndStopsWhenBroken(GameTestHelper helper) {
        FluidNodespace.clearAll();
        BlockState coreState = HbmPort.BLAST_FURNACE.get().defaultBlockState();
        helper.setBlock(CORE, HbmPort.BLAST_FURNACE.get());
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(PORT_SOUTH),
                HbmPort.BLAST_FURNACE_PART.get().defaultBlockState().setValue(BlastFurnacePartBlock.DX, 1)
                        .setValue(BlastFurnacePartBlock.DY, 0).setValue(BlastFurnacePartBlock.DZ, 2)
                        .setValue(BlastFurnacePartBlock.PORT, true));
        helper.setBlock(BARREL, BarrelRegistration.BARREL_STEEL.get());

        BlastFurnaceEntity furnace = (BlastFurnaceEntity) helper.getBlockEntity(CORE);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(BARREL);
        if (furnace == null || barrel == null) { helper.fail("Missing furnace or barrel block entity"); return; }
        barrel.setTankType(HbmFluids.FLUE);

        produceFlue(helper, furnace, coreState, 900);
        if (furnace.flueTank().getFill() != 1_000 || furnace.airTank().getFill() != 0) {
            helper.fail("Furnace did not produce a full 1,000 mB of flue gas: " + furnace.flueTank().getFill()); return;
        }

        FluidDuctEntity duct = placeDuct(helper, DUCT, HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        // Provider speed is max(fill * 50 / capacity, 8), so the drain slows down as the tank empties.
        for (int tick = 0; tick < 200; tick++) FluidNodespace.tick(helper.getLevel());

        if (barrel.tank.getFill() != 1_000 || furnace.flueTank().getFill() != 0) {
            helper.fail("Flue gas did not reach the barrel: barrel=" + barrel.tank.getFill() + " furnace=" + furnace.flueTank().getFill()); return;
        }
        if (barrel.tank.getTankType() != HbmFluids.FLUE || furnace.airTank().getTankType() != HbmFluids.AIRBLAST) {
            helper.fail("AIRBLAST and FLUE mixed tank types"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(DUCT), false);
        produceFlue(helper, furnace, coreState, 900);
        if (furnace.flueTank().getFill() != 1_000) {
            helper.fail("Furnace did not refill its flue tank after the duct was broken: " + furnace.flueTank().getFill()); return;
        }
        for (int tick = 0; tick < 25; tick++) FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 1_000) {
            helper.fail("A broken duct still delivered fluid: " + barrel.tank.getFill()); return;
        }

        FluidDuctEntity replacement = placeDuct(helper, DUCT, HbmFluids.FLUE);
        replacement.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        for (int tick = 0; tick < 200; tick++) FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 2_000 || furnace.flueTank().getFill() != 0) {
            helper.fail("Replacing the duct did not resume the flow: barrel=" + barrel.tank.getFill() + " furnace=" + furnace.flueTank().getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airInputFlowsThroughPortIntoBlastTank(GameTestHelper helper) {
        FluidNodespace.clearAll();
        BlockPos core = BlockPos.ZERO;
        BlockPos port = new BlockPos(1, 0, 0);
        BlockPos ductPos = new BlockPos(1, 0, 1);
        BlockPos providerPos = new BlockPos(1, 0, 2);

        helper.setBlock(core, HbmPort.BLAST_FURNACE.get());
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(port),
                HbmPort.BLAST_FURNACE_PART.get().defaultBlockState().setValue(BlastFurnacePartBlock.DX, 2)
                        .setValue(BlastFurnacePartBlock.DY, 0).setValue(BlastFurnacePartBlock.DZ, 1)
                        .setValue(BlastFurnacePartBlock.PORT, true));
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());

        BlastFurnaceEntity furnace = (BlastFurnaceEntity) helper.getBlockEntity(core);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (furnace == null || provider == null) { helper.fail("Missing furnace or air provider"); return; }
        provider.tank.setTankType(HbmFluids.AIRBLAST);
        provider.tank.setFill(500);

        FluidDuctEntity duct = placeDuct(helper, ductPos, HbmFluids.AIRBLAST);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        if (furnace.airTank().getFill() != 500 || provider.tank.getFill() != 0) {
            helper.fail("Blast air did not enter the furnace through the port: " + furnace.airTank().getFill()); return;
        }
        if (furnace.flueTank().getFill() != 0 || furnace.airTank().getTankType() != HbmFluids.AIRBLAST) {
            helper.fail("Blast air and flue gas tanks are not separated"); return;
        }
        helper.succeed();
    }

    /** One blast furnace operation with coal and the standard steel recipe: 800 ticks, 1,000 mB flue. */
    private static void produceFlue(GameTestHelper helper, BlastFurnaceEntity furnace, BlockState state, int ticks) {
        furnace.setItem(0, new ItemStack(Items.COAL, 2));
        furnace.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        furnace.setItem(2, new ItemStack(Items.SAND));
        for (int tick = 0; tick < ticks; tick++) BlastFurnaceEntity.serverTick(helper.getLevel(), furnace.getBlockPos(), state, furnace);
    }

    private static FluidDuctEntity placeDuct(GameTestHelper helper, BlockPos pos, com.hbm.port.api.fluid.HbmFluid fluid) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(pos);
        duct.setFluidType(fluid);
        return duct;
    }
}
