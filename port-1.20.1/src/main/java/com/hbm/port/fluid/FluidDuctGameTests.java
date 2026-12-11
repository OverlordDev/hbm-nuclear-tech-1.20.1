package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * End-to-end tests for the universal fluid duct: a real provider block, a real duct and a real
 * receiver block, driven through {@link FluidNodespace#tick(net.minecraft.server.level.ServerLevel)}
 * and the duct's own tick. {@link FluidTestContent} supplies the FLUE tanks.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidDuctGameTests {
    private static final BlockPos DUCT = new BlockPos(1, 1, 1);
    private static final BlockPos WEST = new BlockPos(0, 1, 1);
    private static final BlockPos EAST = new BlockPos(2, 1, 1);

    @GameTest(template = "empty")
    public static void providerTransfersThroughDuctToReceiver(GameTestHelper helper) {
        FluidNodespace.clearAll();
        helper.setBlock(WEST, FluidRegistration.FLUID_TEST_PROVIDER.get());
        helper.setBlock(EAST, FluidRegistration.FLUID_TEST_RECEIVER.get());
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(WEST);
        FluidTestContent.ReceiverEntity receiver = (FluidTestContent.ReceiverEntity) helper.getBlockEntity(EAST);
        provider.tank.setFill(600);
        receiver.tank.setFill(0);

        FluidDuctEntity duct = placeDuct(helper, DUCT, HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        FluidNode node = duct.getNode();
        if (node == null || !node.hasValidNet()) {
            helper.fail("Duct net was not established");
            return;
        }
        FluidNet net = node.net;
        if (net.providerCount() != 1 || net.receiverCount() != 1) {
            helper.fail("Adjacency scan subscribed " + net.providerCount() + " providers and " + net.receiverCount() + " receivers");
            return;
        }
        if (provider.tank.getFill() != 0 || receiver.tank.getFill() != 600) {
            helper.fail("Fluid did not move through the duct: provider=" + provider.tank.getFill() + " receiver=" + receiver.tank.getFill());
            return;
        }
        if (net.fluidTracker != 600L) {
            helper.fail("fluidTracker is " + net.fluidTracker + " instead of 600");
            return;
        }

        FluidNodespace.tick(helper.getLevel());
        if (provider.tank.getFill() != 0 || receiver.tank.getFill() != 600) {
            helper.fail("Idle net kept moving fluid");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void handlerMustAcceptTheDuctSide(GameTestHelper helper) {
        FluidNodespace.clearAll();
        helper.setBlock(EAST, FluidRegistration.FLUID_TEST_RECEIVER.get());
        FluidTestContent.ReceiverEntity receiver = (FluidTestContent.ReceiverEntity) helper.getBlockEntity(EAST);
        receiver.connectable = false;

        FluidDuctEntity duct = placeDuct(helper, DUCT, HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        FluidNet net = duct.getNode() == null ? null : duct.getNode().net;
        if (net == null) {
            helper.fail("Duct net was not established");
            return;
        }
        if (net.receiverCount() != 0) {
            helper.fail("A receiver that refuses the duct side was subscribed");
            return;
        }

        receiver.connectable = true;
        for (int i = 0; i < FluidNodespace.HANDLER_REFRESH_INTERVAL; i++) FluidNodespace.tick(helper.getLevel());
        if (net.receiverCount() != 1) {
            helper.fail("Periodic re-scan did not pick up the newly accepting receiver");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressureMismatchTransfersNothing(GameTestHelper helper) {
        FluidNodespace.clearAll();
        helper.setBlock(WEST, FluidRegistration.FLUID_TEST_PROVIDER.get());
        helper.setBlock(EAST, FluidRegistration.FLUID_TEST_RECEIVER.get());
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(WEST);
        FluidTestContent.ReceiverEntity receiver = (FluidTestContent.ReceiverEntity) helper.getBlockEntity(EAST);
        provider.tank.withPressure(0).setFill(400);
        receiver.tank.withPressure(2);

        FluidDuctEntity duct = placeDuct(helper, DUCT, HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        if (provider.tank.getFill() != 400 || receiver.tank.getFill() != 0) {
            helper.fail("Fluid crossed pressure buckets: provider=" + provider.tank.getFill() + " receiver=" + receiver.tank.getFill());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ductItemPlacesTypedEntity(GameTestHelper helper) {
        FluidNodespace.clearAll();
        BlockPos support = new BlockPos(1, 0, 1);
        helper.setBlock(support, Blocks.STONE);
        Player player = helper.makeMockPlayer();
        ItemStack stack = FluidDuctItem.create(HbmFluids.FLUE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absoluteSupport = helper.absolutePos(support);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absoluteSupport), Direction.UP, absoluteSupport, false);
        InteractionResult result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));

        if (!result.consumesAction()) {
            helper.fail("Placing the duct item did not succeed: " + result);
            return;
        }
        if (!(helper.getBlockEntity(DUCT) instanceof FluidDuctEntity duct)) {
            helper.fail("Placing the duct item created no duct entity");
            return;
        }
        if (duct.getFluidType() != HbmFluids.FLUE) {
            helper.fail("Placed duct carries " + duct.getFluidType() + " instead of FLUE");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingDuctDropsTypedItem(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FluidDuctEntity duct = placeDuct(helper, DUCT, HbmFluids.AIRBLAST);
        List<ItemStack> drops = Block.getDrops(duct.getBlockState(), helper.getLevel(), helper.absolutePos(DUCT), duct);
        if (drops.size() != 1) {
            helper.fail("Duct loot table dropped " + drops.size() + " stacks instead of 1");
            return;
        }
        ItemStack drop = drops.get(0);
        if (!drop.is(FluidRegistration.FLUID_DUCT_ITEM.get())) {
            helper.fail("Duct dropped " + drop);
            return;
        }
        if (FluidDuctItem.getFluid(drop) != HbmFluids.AIRBLAST) {
            helper.fail("Dropped duct carries " + FluidDuctItem.getFluid(drop) + " instead of AIRBLAST");
            return;
        }
        helper.succeed();
    }

    private static FluidDuctEntity placeDuct(GameTestHelper helper, BlockPos pos, HbmFluid fluid) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        if (!(helper.getBlockEntity(pos) instanceof FluidDuctEntity duct)) throw new IllegalStateException("No duct entity at " + pos);
        duct.setFluidType(fluid);
        return duct;
    }
}
