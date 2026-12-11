package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Nodespace tests for typed fluid nodes and the duct block entity. The nodespace tick is driven
 * directly through {@link FluidNodespace#tick(ServerLevel)} so the results do not depend on
 * {@code ServerTickEvent}; every test wipes the static nodespace first.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidNodeGameTests {
    private static final BlockPos DUCT = new BlockPos(1, 1, 1);
    private static final BlockPos EAST = new BlockPos(2, 1, 1);

    @GameTest(template = "empty")
    public static void ductCreatesTypedNode(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FluidDuctEntity duct = placeDuct(helper, DUCT, HbmFluids.FLUE);
        if (duct.getNode() != null) {
            helper.fail("Duct created its node before the first server tick");
            return;
        }

        duct.tick(helper.getLevel());
        FluidNode node = duct.getNode();
        if (node == null) {
            helper.fail("Duct did not create a node");
            return;
        }
        if (node.fluid != HbmFluids.FLUE) {
            helper.fail("Duct node carries " + node.fluid);
            return;
        }
        if (!node.positions[0].equals(helper.absolutePos(DUCT))) {
            helper.fail("Duct node sits at " + node.positions[0]);
            return;
        }
        if (node.positions.length != 1 || node.connections.length != 6) {
            helper.fail("Duct node has " + node.positions.length + " positions and " + node.connections.length + " connections");
            return;
        }

        FluidNodespace.tick(helper.getLevel());
        if (!node.hasValidNet()) {
            helper.fail("Node did not join a net on the first nodespace pass");
            return;
        }
        if (FluidNodespace.netNodeCount(node.net) != 1) {
            helper.fail("Single duct net holds " + FluidNodespace.netNodeCount(node.net) + " nodes");
            return;
        }
        if (FluidNodespace.nodeCount(helper.getLevel().dimension()) != 1) {
            helper.fail("Nodespace does not hold exactly one node");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adjacentDuctsOfSameFluidJoinOneNet(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FluidDuctEntity first = placeDuct(helper, DUCT, HbmFluids.FLUE);
        FluidDuctEntity second = placeDuct(helper, EAST, HbmFluids.FLUE);
        first.tick(helper.getLevel());
        second.tick(helper.getLevel());

        FluidNodespace.tick(helper.getLevel());
        FluidNode a = first.getNode();
        FluidNode b = second.getNode();
        if (a == null || b == null) {
            helper.fail("A duct is missing its node");
            return;
        }
        if (!a.hasValidNet() || a.net != b.net) {
            helper.fail("Adjacent FLUE ducts are not in the same net");
            return;
        }
        if (FluidNodespace.netNodeCount(a.net) != 2) {
            helper.fail("Merged net holds " + FluidNodespace.netNodeCount(a.net) + " nodes instead of 2");
            return;
        }
        if (FluidNodespace.activeNetCount() != 1) {
            helper.fail("Nodespace holds " + FluidNodespace.activeNetCount() + " nets instead of 1");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void differentFluidsDoNotJoin(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FluidDuctEntity flue = placeDuct(helper, DUCT, HbmFluids.FLUE);
        FluidDuctEntity airblast = placeDuct(helper, EAST, HbmFluids.AIRBLAST);
        flue.tick(helper.getLevel());
        airblast.tick(helper.getLevel());

        FluidNodespace.tick(helper.getLevel());
        FluidNode a = flue.getNode();
        FluidNode b = airblast.getNode();
        if (a == null || b == null) {
            helper.fail("A duct is missing its node");
            return;
        }
        if (!a.hasValidNet() || !b.hasValidNet()) {
            helper.fail("A typed duct did not get a net");
            return;
        }
        if (a.net == b.net) {
            helper.fail("FLUE and AIRBLAST ducts share one net");
            return;
        }
        if (FluidNodespace.netNodeCount(a.net) != 1 || FluidNodespace.netNodeCount(b.net) != 1) {
            helper.fail("Typed nets hold " + FluidNodespace.netNodeCount(a.net) + "/" + FluidNodespace.netNodeCount(b.net) + " nodes");
            return;
        }
        if (FluidNodespace.activeNetCount() != 2) {
            helper.fail("Nodespace holds " + FluidNodespace.activeNetCount() + " nets instead of 2");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void differentDimensionsDoNotJoin(GameTestHelper helper) {
        FluidNodespace.clearAll();
        BlockPos pos = new BlockPos(3, 4, 5);
        FluidNode overworld = new FluidNode(HbmFluids.FLUE, pos);
        FluidNode nether = new FluidNode(HbmFluids.FLUE, pos);
        FluidNodespace.createNode(Level.OVERWORLD, overworld);
        FluidNodespace.createNode(Level.NETHER, nether);

        if (FluidNodespace.getNode(Level.OVERWORLD, pos, HbmFluids.FLUE) != overworld) {
            helper.fail("Overworld node is not addressable");
            return;
        }
        if (FluidNodespace.getNode(Level.NETHER, pos, HbmFluids.FLUE) != nether) {
            helper.fail("Nether node is not addressable");
            return;
        }
        if (FluidNodespace.nodeCount(Level.OVERWORLD) != 1 || FluidNodespace.nodeCount(Level.NETHER) != 1) {
            helper.fail("Nodes from different dimensions are stored together");
            return;
        }

        FluidNodespace.tick(helper.getLevel());
        ServerLevel netherLevel = helper.getLevel().getServer().getLevel(Level.NETHER);
        if (netherLevel != null) FluidNodespace.tick(netherLevel);
        if (overworld.net != null && overworld.net == nether.net) {
            helper.fail("Nodes of two dimensions share one net");
            return;
        }
        if (FluidNodespace.getNode(Level.NETHER, pos, HbmFluids.FLUE) != nether) {
            helper.fail("Ticking the overworld changed the nether's nodes");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void breakingDuctInvalidatesAndRemainingNodeRejoins(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FluidDuctEntity first = placeDuct(helper, DUCT, HbmFluids.FLUE);
        FluidDuctEntity second = placeDuct(helper, EAST, HbmFluids.FLUE);
        first.tick(helper.getLevel());
        second.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        FluidNode node = first.getNode();
        if (node == null || !node.hasValidNet()) {
            helper.fail("Setup failed to establish a net");
            return;
        }
        FluidNet net = node.net;
        if (FluidNodespace.netNodeCount(net) != 2) {
            helper.fail("Setup net does not hold both nodes");
            return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(EAST), false);
        if (FluidNodespace.getNode(helper.getLevel(), helper.absolutePos(EAST), HbmFluids.FLUE) != null) {
            helper.fail("Breaking the duct left its node in nodespace");
            return;
        }
        if (FluidNodespace.isActiveNet(net)) {
            helper.fail("Breaking the duct did not invalidate the net");
            return;
        }
        if (node.hasValidNet()) {
            helper.fail("Remaining node still reports a valid net after the break");
            return;
        }

        first.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (!node.hasValidNet()) {
            helper.fail("Remaining node did not rejoin a net on the next nodespace pass");
            return;
        }
        if (FluidNodespace.netNodeCount(node.net) != 1) {
            helper.fail("Rebuilt net holds " + FluidNodespace.netNodeCount(node.net) + " nodes instead of 1");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void changingTypeDestroysOldNodeAndRebuilds(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FluidDuctEntity flue = placeDuct(helper, DUCT, HbmFluids.FLUE);
        FluidDuctEntity changed = placeDuct(helper, EAST, HbmFluids.FLUE);
        flue.tick(helper.getLevel());
        changed.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        FluidNode oldNode = changed.getNode();
        FluidNode neighbourNode = flue.getNode();
        if (oldNode == null || neighbourNode == null || oldNode.net != neighbourNode.net) {
            helper.fail("Setup did not join both ducts");
            return;
        }
        FluidNet oldNet = oldNode.net;

        changed.setFluidType(HbmFluids.AIRBLAST);
        if (changed.getNode() != null) {
            helper.fail("Type change kept the old node field");
            return;
        }
        if (!oldNode.expired) {
            helper.fail("Type change did not expire the old node");
            return;
        }
        if (FluidNodespace.getNode(helper.getLevel(), helper.absolutePos(EAST), HbmFluids.FLUE) != null) {
            helper.fail("Type change left the old FLUE node in nodespace");
            return;
        }
        if (FluidNodespace.isActiveNet(oldNet)) {
            helper.fail("Type change did not destroy the old net");
            return;
        }
        if (FluidNodespace.getNode(helper.getLevel(), helper.absolutePos(EAST), HbmFluids.AIRBLAST) != null) {
            helper.fail("Type change created the new node before the next tick");
            return;
        }

        changed.tick(helper.getLevel());
        FluidNode newNode = changed.getNode();
        if (newNode == null || newNode.fluid != HbmFluids.AIRBLAST) {
            helper.fail("Next tick did not create an AIRBLAST node");
            return;
        }
        FluidNodespace.tick(helper.getLevel());
        FluidNode restarted = flue.getNode();
        if (restarted == null || !restarted.hasValidNet() || !newNode.hasValidNet()) {
            helper.fail("Nets were not rebuilt after the type change");
            return;
        }
        if (restarted.net == newNode.net) {
            helper.fail("FLUE and AIRBLAST nets were joined after a type change");
            return;
        }
        if (FluidNodespace.activeNetCount() != 2) {
            helper.fail("Expected 2 active nets, found " + FluidNodespace.activeNetCount());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chunkUnloadKeepsNode(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FluidDuctEntity duct = placeDuct(helper, DUCT, HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        FluidNode node = duct.getNode();
        if (node == null) {
            helper.fail("Duct did not create a node");
            return;
        }

        duct.onChunkUnloaded();
        if (FluidNodespace.getNode(helper.getLevel(), helper.absolutePos(DUCT), HbmFluids.FLUE) != node) {
            helper.fail("onChunkUnloaded destroyed the duct's node; the original only clears its loaded flag");
            return;
        }
        duct.setRemoved();
        if (FluidNodespace.getNode(helper.getLevel(), helper.absolutePos(DUCT), HbmFluids.FLUE) != null) {
            helper.fail("setRemoved did not destroy the duct's node");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noneTypeCreatesNoNode(GameTestHelper helper) {
        FluidNodespace.clearAll();
        helper.setBlock(DUCT, FluidRegistration.FLUID_DUCT.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(DUCT);
        duct.tick(helper.getLevel());
        if (duct.getNode() != null) {
            helper.fail("A NONE duct created a node although NONE is disabled");
            return;
        }
        FluidNodespace.tick(helper.getLevel());
        if (FluidNodespace.nodeCount(helper.getLevel().dimension()) != 0) {
            helper.fail("NONE duct put a node into the nodespace");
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
