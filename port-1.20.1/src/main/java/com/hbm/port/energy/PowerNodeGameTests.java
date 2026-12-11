package com.hbm.port.energy;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the UNINOS power nodespace and the red cable. The nodespace tick is driven directly
 * through {@link UniNodespace#tick(net.minecraft.server.level.ServerLevel)} so the results do not
 * depend on {@code ServerTickEvent}; every test wipes the static nodespace first.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PowerNodeGameTests {
    private static final BlockPos CABLE = new BlockPos(1, 1, 1);
    private static final BlockPos EAST = new BlockPos(2, 1, 1);
    private static final BlockPos WEST = new BlockPos(0, 1, 1);

    @GameTest(template = "empty")
    public static void cableCreatesNode(GameTestHelper helper) {
        UniNodespace.clearAll();
        CableEntity cable = placeCable(helper, CABLE);
        if (cable.getNode() != null) { helper.fail("Cable created its node before the first server tick"); return; }

        cable.tick(helper.getLevel());
        PowerNode node = cable.getNode();
        if (node == null) { helper.fail("Cable did not create a node"); return; }
        if (!node.pos.equals(helper.absolutePos(CABLE))) { helper.fail("Cable node sits at " + node.pos); return; }
        if (node.connections.length != 6) { helper.fail("Cable node has " + node.connections.length + " connections instead of 6"); return; }

        UniNodespace.tick(helper.getLevel());
        if (!node.hasValidNet()) { helper.fail("Node did not join a net on the first nodespace pass"); return; }
        if (UniNodespace.netNodeCount(node.net) != 1) { helper.fail("Single cable net holds " + UniNodespace.netNodeCount(node.net) + " nodes"); return; }
        if (UniNodespace.nodeCount(helper.getLevel().dimension()) != 1) { helper.fail("Nodespace does not hold exactly one node"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adjacentCablesJoinOneNet(GameTestHelper helper) {
        UniNodespace.clearAll();
        CableEntity first = placeCable(helper, CABLE);
        CableEntity second = placeCable(helper, EAST);
        first.tick(helper.getLevel());
        second.tick(helper.getLevel());

        UniNodespace.tick(helper.getLevel());
        PowerNode a = first.getNode();
        PowerNode b = second.getNode();
        if (a == null || b == null) { helper.fail("A cable is missing its node"); return; }
        if (!a.hasValidNet() || a.net != b.net) { helper.fail("Adjacent cables are not in the same net"); return; }
        if (UniNodespace.netNodeCount(a.net) != 2) { helper.fail("Merged net holds " + UniNodespace.netNodeCount(a.net) + " nodes instead of 2"); return; }
        if (UniNodespace.activeNetCount() != 1) { helper.fail("Nodespace holds " + UniNodespace.activeNetCount() + " nets instead of 1"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void breakingCableInvalidatesAndRemainingNodeRejoins(GameTestHelper helper) {
        UniNodespace.clearAll();
        CableEntity first = placeCable(helper, CABLE);
        CableEntity second = placeCable(helper, EAST);
        first.tick(helper.getLevel());
        second.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());

        PowerNode node = first.getNode();
        if (node == null || !node.hasValidNet()) { helper.fail("Setup failed to establish a net"); return; }
        PowerNet net = node.net;
        if (UniNodespace.netNodeCount(net) != 2) { helper.fail("Setup net does not hold both nodes"); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(EAST), false);
        if (UniNodespace.getNode(helper.getLevel(), helper.absolutePos(EAST)) != null) { helper.fail("Breaking the cable left its node in nodespace"); return; }
        if (UniNodespace.isActiveNet(net)) { helper.fail("Breaking the cable did not invalidate the net"); return; }
        if (node.hasValidNet()) { helper.fail("Remaining node still reports a valid net after the break"); return; }

        first.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        if (!node.hasValidNet()) { helper.fail("Remaining node did not rejoin a net on the next nodespace pass"); return; }
        if (UniNodespace.netNodeCount(node.net) != 1) { helper.fail("Rebuilt net holds " + UniNodespace.netNodeCount(node.net) + " nodes instead of 1"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void providerAndReceiverExchangeThroughCableNet(GameTestHelper helper) {
        UniNodespace.clearAll();
        CableEntity cable = placeCable(helper, CABLE);
        helper.setBlock(WEST, EnergyRegistration.POWER_TEST_PROVIDER.get());
        helper.setBlock(EAST, EnergyRegistration.POWER_TEST_RECEIVER.get());
        PowerTestContent.ProviderEntity provider = (PowerTestContent.ProviderEntity) helper.getBlockEntity(WEST);
        PowerTestContent.ReceiverEntity receiver = (PowerTestContent.ReceiverEntity) helper.getBlockEntity(EAST);
        provider.power = 1_000L;
        receiver.power = 0L;

        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());

        PowerNode node = cable.getNode();
        if (node == null || !node.hasValidNet()) { helper.fail("Cable net was not established"); return; }
        PowerNet net = node.net;
        if (net.providerCount() != 1 || net.receiverCount() != 1) {
            helper.fail("Adjacency scan subscribed " + net.providerCount() + " providers and " + net.receiverCount() + " receivers");
            return;
        }
        if (provider.power != 0L || receiver.power != 1_000L) {
            helper.fail("Power did not move through the cable net: provider=" + provider.power + " receiver=" + receiver.power);
            return;
        }

        UniNodespace.tick(helper.getLevel());
        if (provider.power != 0L || receiver.power != 1_000L) { helper.fail("Idle net kept moving power"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void handlerMustAcceptTheCableSide(GameTestHelper helper) {
        UniNodespace.clearAll();
        CableEntity cable = placeCable(helper, CABLE);
        helper.setBlock(EAST, EnergyRegistration.POWER_TEST_PROVIDER.get());
        PowerTestContent.ProviderEntity provider = (PowerTestContent.ProviderEntity) helper.getBlockEntity(EAST);
        provider.connectable = false;
        provider.power = 500L;

        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        PowerNet net = cable.getNode() == null ? null : cable.getNode().net;
        if (net == null) { helper.fail("Cable net was not established"); return; }
        if (net.providerCount() != 0) { helper.fail("A provider that refuses the cable side was subscribed"); return; }

        provider.connectable = true;
        for (int i = 0; i < UniNodespace.HANDLER_REFRESH_INTERVAL; i++) UniNodespace.tick(helper.getLevel());
        if (net.providerCount() != 1) { helper.fail("Periodic re-scan did not pick up the newly accepting provider"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void unloadedHandlerIsPruned(GameTestHelper helper) {
        UniNodespace.clearAll();
        CableEntity cable = placeCable(helper, CABLE);
        helper.setBlock(EAST, EnergyRegistration.POWER_TEST_PROVIDER.get());
        PowerTestContent.ProviderEntity provider = (PowerTestContent.ProviderEntity) helper.getBlockEntity(EAST);
        provider.power = 500L;

        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        PowerNet net = cable.getNode() == null ? null : cable.getNode().net;
        if (net == null || net.providerCount() != 1) { helper.fail("Setup did not subscribe the provider"); return; }

        provider.loaded = false;
        for (int i = 0; i < UniNodespace.HANDLER_REFRESH_INTERVAL; i++) UniNodespace.tick(helper.getLevel());
        if (net.providerCount() != 0) { helper.fail("Unloaded provider is still subscribed to the net"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dimensionsDoNotShareNodes(GameTestHelper helper) {
        UniNodespace.clearAll();
        BlockPos pos = new BlockPos(3, 4, 5);
        PowerNode overworld = new PowerNode(pos);
        PowerNode nether = new PowerNode(pos);
        UniNodespace.createNode(Level.OVERWORLD, overworld);
        UniNodespace.createNode(Level.NETHER, nether);

        if (UniNodespace.getNode(Level.OVERWORLD, pos) != overworld) { helper.fail("Overworld node is not addressable"); return; }
        if (UniNodespace.getNode(Level.NETHER, pos) != nether) { helper.fail("Nether node is not addressable"); return; }
        if (UniNodespace.nodeCount(Level.OVERWORLD) != 1 || UniNodespace.nodeCount(Level.NETHER) != 1) {
            helper.fail("Nodes from different dimensions are stored together");
            return;
        }

        UniNodespace.tick(helper.getLevel());
        if (UniNodespace.getNode(Level.NETHER, pos) != nether) { helper.fail("Ticking one dimension changed another dimension's nodes"); return; }
        if (overworld.net != null && overworld.net == nether.net) { helper.fail("Nodes of two dimensions share one net"); return; }
        helper.succeed();
    }

    private static CableEntity placeCable(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, EnergyRegistration.RED_CABLE.get());
        if (!(helper.getBlockEntity(pos) instanceof CableEntity cable)) throw new IllegalStateException("No cable entity at " + pos);
        return cable;
    }
}
