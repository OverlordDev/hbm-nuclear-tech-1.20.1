package com.hbm.port.energy;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PowerNetGameTests {
    private static final class FakeProvider implements IEnergyProvider {
        long power;
        long max;
        long speed;
        boolean loaded = true;
        FakeProvider(long power, long max) { this(power, max, max); }
        FakeProvider(long power, long max, long speed) { this.power = power; this.max = max; this.speed = speed; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return max; }
        @Override public boolean isLoaded() { return loaded; }
        @Override public long getProviderSpeed() { return speed; }
    }

    private static final class FakeReceiver implements IEnergyReceiver {
        long power;
        long max;
        long speed;
        boolean loaded = true;
        ConnectionPriority priority = ConnectionPriority.NORMAL;
        FakeReceiver(long power, long max) { this(power, max, max); }
        FakeReceiver(long power, long max, long speed) { this.power = power; this.max = max; this.speed = speed; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return max; }
        @Override public boolean isLoaded() { return loaded; }
        @Override public long getReceiverSpeed() { return speed; }
        @Override public ConnectionPriority getPriority() { return priority; }
    }

    @GameTest(template = "empty")
    public static void transfersSupplyToDemand(GameTestHelper helper) {
        PowerNet net = new PowerNet();
        FakeProvider provider = new FakeProvider(1_000, 1_000);
        FakeReceiver receiver = new FakeReceiver(0, 1_000);
        net.addProvider(provider);
        net.addReceiver(receiver);
        net.update();
        if (provider.power != 0 || receiver.power != 1_000 || net.energyTracker != 1_000) {
            helper.fail("PowerNet did not transfer the full supply");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void respectsSpeeds(GameTestHelper helper) {
        PowerNet net = new PowerNet();
        FakeProvider provider = new FakeProvider(10_000, 10_000, 100);
        FakeReceiver receiver = new FakeReceiver(0, 10_000, 25);
        net.addProvider(provider);
        net.addReceiver(receiver);
        net.update();
        if (provider.power != 9_975 || receiver.power != 25) {
            helper.fail("PowerNet ignored provider or receiver speed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void priorityOrdering(GameTestHelper helper) {
        PowerNet net = new PowerNet();
        FakeProvider provider = new FakeProvider(100, 100);
        FakeReceiver high = new FakeReceiver(0, 100);
        high.priority = IEnergyReceiver.ConnectionPriority.HIGH;
        FakeReceiver low = new FakeReceiver(0, 100);
        low.priority = IEnergyReceiver.ConnectionPriority.LOW;
        net.addProvider(provider);
        net.addReceiver(high);
        net.addReceiver(low);
        net.update();
        if (high.power != 100 || low.power != 0) {
            helper.fail("PowerNet did not respect priority ordering");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void transfersLongValues(GameTestHelper helper) {
        PowerNet net = new PowerNet();
        FakeProvider provider = new FakeProvider(5_000_000_000L, 5_000_000_000L);
        FakeReceiver receiver = new FakeReceiver(0, 5_000_000_000L);
        net.addProvider(provider);
        net.addReceiver(receiver);
        net.update();
        if (provider.power != 0 || receiver.power != 5_000_000_000L) {
            helper.fail("PowerNet truncated long values");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void prunesUnloadedHandlers(GameTestHelper helper) {
        PowerNet net = new PowerNet();
        FakeProvider provider = new FakeProvider(1_000, 1_000);
        provider.loaded = false;
        FakeReceiver receiver = new FakeReceiver(0, 1_000);
        net.addProvider(provider);
        net.addReceiver(receiver);
        net.update();
        if (net.providerCount() != 0 || receiver.power != 0) {
            helper.fail("PowerNet did not prune an unloaded provider");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void leavesRoundingRemainder(GameTestHelper helper) {
        PowerNet net = new PowerNet();
        FakeProvider provider = new FakeProvider(10, 10);
        FakeReceiver first = new FakeReceiver(0, 4);
        FakeReceiver second = new FakeReceiver(0, 4);
        FakeReceiver third = new FakeReceiver(0, 4);
        net.addProvider(provider);
        net.addReceiver(first);
        net.addReceiver(second);
        net.addReceiver(third);
        net.update();
        long delivered = first.power + second.power + third.power;
        if (delivered != 9 || provider.power != 1) {
            helper.fail("PowerNet rounding behavior changed: delivered=" + delivered + " left=" + provider.power);
            return;
        }
        helper.succeed();
    }
}
