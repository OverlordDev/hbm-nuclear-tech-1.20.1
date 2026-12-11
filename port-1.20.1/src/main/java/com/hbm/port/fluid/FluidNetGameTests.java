package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidProvider;
import com.hbm.port.api.fluid.IFluidReceiver;
import java.util.Random;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Algorithm tests for {@link FluidNet}: transfer, speed caps, priority weighting, pressure
 * buckets, the cumulative availability subtraction, long arithmetic and the seeded rounding pass.
 * The network is driven directly; no world blocks are involved.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidNetGameTests {

    @GameTest(template = "empty")
    public static void transfersFluidBetweenProviderAndReceiver(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider provider = new TestProvider(HbmFluids.FLUE, 1_000L);
        TestReceiver receiver = new TestReceiver(HbmFluids.FLUE, 1_000L);
        net.addProvider(provider);
        net.addReceiver(receiver);

        net.update();

        if (provider.available != 0L) helper.fail("Provider kept " + provider.available + " mB");
        else if (receiver.fill != 1_000L) helper.fail("Receiver holds " + receiver.fill + " mB instead of 1000");
        else if (net.fluidTracker != 1_000L) helper.fail("fluidTracker is " + net.fluidTracker + " instead of 1000");
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void providerAndReceiverSpeedsCapTheTransfer(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider provider = new TestProvider(HbmFluids.FLUE, 1_000L, 300L);
        TestReceiver receiver = new TestReceiver(HbmFluids.FLUE, 1_000L, 200L);
        net.addProvider(provider);
        net.addReceiver(receiver);

        net.update();

        if (receiver.fill != 200L) helper.fail("Receiver speed cap ignored: filled " + receiver.fill);
        else if (provider.available != 800L) helper.fail("Provider debited " + (1_000L - provider.available) + " instead of 200");
        else if (net.fluidTracker != 200L) helper.fail("fluidTracker is " + net.fluidTracker + " instead of 200");
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void highestPriorityReceiverIsServedFirst(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider provider = new TestProvider(HbmFluids.FLUE, 1_000L);
        TestReceiver highest = new TestReceiver(HbmFluids.FLUE, 1_000L);
        TestReceiver lowest = new TestReceiver(HbmFluids.FLUE, 1_000L);
        highest.priority = ConnectionPriority.HIGHEST;
        lowest.priority = ConnectionPriority.LOWEST;
        net.addProvider(provider);
        net.addReceiver(lowest);
        net.addReceiver(highest);

        net.update();

        if (highest.fill != 1_000L) helper.fail("HIGHEST receiver got " + highest.fill + " instead of 1000");
        else if (lowest.fill != 0L) helper.fail("LOWEST receiver got " + lowest.fill + " from an exhausted net");
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressureBucketsDoNotMix(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider lowPressure = new TestProvider(HbmFluids.FLUE, 500L, Long.MAX_VALUE, 0);
        TestProvider highPressure = new TestProvider(HbmFluids.FLUE, 500L, Long.MAX_VALUE, 2);
        TestReceiver receiver = new TestReceiver(HbmFluids.FLUE, 500L, Long.MAX_VALUE, 2);
        net.addProvider(lowPressure);
        net.addProvider(highPressure);
        net.addReceiver(receiver);

        net.update();

        if (receiver.fill != 500L) helper.fail("Pressure-2 receiver got " + receiver.fill);
        else if (highPressure.available != 0L) helper.fail("Pressure-2 provider kept " + highPressure.available);
        else if (lowPressure.available != 500L) helper.fail("Pressure-0 provider was drained to " + lowPressure.available);
        else if (net.fluidTracker != 500L) helper.fail("fluidTracker crosses pressure buckets: " + net.fluidTracker);
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void availabilityIsReducedByWhatHigherPrioritiesReceived(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider provider = new TestProvider(HbmFluids.FLUE, 1_000L);
        TestReceiver first = new TestReceiver(HbmFluids.FLUE, 400L);
        TestReceiver second = new TestReceiver(HbmFluids.FLUE, 400L);
        TestReceiver normal = new TestReceiver(HbmFluids.FLUE, 1_000L);
        first.priority = ConnectionPriority.HIGHEST;
        second.priority = ConnectionPriority.HIGHEST;
        net.addProvider(provider);
        net.addReceiver(first);
        net.addReceiver(second);
        net.addReceiver(normal);

        net.update();

        if (first.fill != 400L || second.fill != 400L) helper.fail("HIGHEST receivers got " + first.fill + "/" + second.fill);
        else if (normal.fill != 200L) helper.fail("NORMAL receiver got " + normal.fill + " instead of the 200 mB left by the cumulative subtraction");
        else if (provider.available != 0L) helper.fail("Provider kept " + provider.available);
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void weightedProviderDebitsFollowAvailability(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider large = new TestProvider(HbmFluids.FLUE, 300L);
        TestProvider small = new TestProvider(HbmFluids.FLUE, 100L);
        TestReceiver receiver = new TestReceiver(HbmFluids.FLUE, 200L);
        net.addProvider(large);
        net.addProvider(small);
        net.addReceiver(receiver);

        net.update();

        if (receiver.fill != 200L) helper.fail("Receiver got " + receiver.fill);
        else if (large.available != 150L) helper.fail("Large provider kept " + large.available + " instead of 150");
        else if (small.available != 50L) helper.fail("Small provider kept " + small.available + " instead of 50");
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void roundingLeftoverIsDistributed(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1234L));
        TestProvider first = new TestProvider(HbmFluids.FLUE, 100L);
        TestProvider second = new TestProvider(HbmFluids.FLUE, 100L);
        TestProvider third = new TestProvider(HbmFluids.FLUE, 100L);
        TestReceiver receiver = new TestReceiver(HbmFluids.FLUE, 100L);
        net.addProvider(first);
        net.addProvider(second);
        net.addProvider(third);
        net.addReceiver(receiver);

        net.update();

        long used = (100L - first.available) + (100L - second.available) + (100L - third.available);
        if (receiver.fill != 100L) helper.fail("Receiver got " + receiver.fill);
        else if (used != 100L) helper.fail("Rounding pass left " + (100L - used) + " mB unaccounted");
        else if (first.available < 66L || second.available < 66L || third.available < 66L) helper.fail("A provider was over-debited");
        else if (net.fluidTracker != 100L) helper.fail("fluidTracker is " + net.fluidTracker);
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void longValuesAboveIntRangeAreTransferred(GameTestHelper helper) {
        long amount = 4_000_000_000L;
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider provider = new TestProvider(HbmFluids.FLUE, amount);
        TestReceiver receiver = new TestReceiver(HbmFluids.FLUE, amount);
        net.addProvider(provider);
        net.addReceiver(receiver);

        net.update();

        if (receiver.fill != amount) helper.fail("Receiver holds " + receiver.fill + " instead of " + amount);
        else if (provider.available != 0L) helper.fail("Provider kept " + provider.available);
        else if (net.fluidTracker != amount) helper.fail("fluidTracker is " + net.fluidTracker + " instead of " + amount);
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unloadedProviderIsPruned(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider provider = new TestProvider(HbmFluids.FLUE, 500L);
        TestReceiver receiver = new TestReceiver(HbmFluids.FLUE, 500L);
        provider.loaded = false;
        net.addProvider(provider);
        net.addReceiver(receiver);

        net.update();

        if (net.providerCount() != 0) helper.fail("Unloaded provider is still in providerEntries");
        else if (receiver.fill != 0L) helper.fail("Unloaded provider still transferred " + receiver.fill);
        else if (net.fluidTracker != 0L) helper.fail("fluidTracker moved without a provider: " + net.fluidTracker);
        else helper.succeed();
    }

    @GameTest(template = "empty")
    public static void trackerAccumulatesAndResets(GameTestHelper helper) {
        FluidNet net = new FluidNet(HbmFluids.FLUE, new Random(1L));
        TestProvider provider = new TestProvider(HbmFluids.FLUE, 1_000L);
        TestReceiver receiver = new TestReceiver(HbmFluids.FLUE, 1_000L, 100L);
        net.addProvider(provider);
        net.addReceiver(receiver);

        net.update();
        net.update();
        if (receiver.fill != 200L) helper.fail("Two capped updates moved " + receiver.fill + " instead of 200");
        if (net.fluidTracker != 200L) helper.fail("Two updates tracked " + net.fluidTracker + " instead of 200");
        net.resetTrackers();
        if (net.fluidTracker != 0L) helper.fail("resetTrackers left " + net.fluidTracker);
        else helper.succeed();
    }

    /// FAKES ///

    private static class TestProvider implements IFluidProvider {
        final HbmFluid fluid;
        final int pressure;
        long available;
        long speed;
        boolean loaded = true;

        TestProvider(HbmFluid fluid, long available) {
            this(fluid, available, Long.MAX_VALUE, 0);
        }

        TestProvider(HbmFluid fluid, long available, long speed) {
            this(fluid, available, speed, 0);
        }

        TestProvider(HbmFluid fluid, long available, long speed, int pressure) {
            this.fluid = fluid;
            this.available = available;
            this.speed = speed;
            this.pressure = pressure;
        }

        @Override public HbmFluidTank[] getAllTanks() { return HbmFluidTank.EMPTY_ARRAY; }
        @Override public boolean isLoaded() { return this.loaded; }
        @Override public boolean canConnect(HbmFluid type, Direction side) { return true; }

        @Override
        public long getFluidAvailable(HbmFluid type, int pressure) {
            return type == this.fluid && pressure == this.pressure ? this.available : 0L;
        }

        @Override
        public void useUpFluid(HbmFluid type, int pressure, long amount) {
            if (type == this.fluid && pressure == this.pressure) this.available -= amount;
        }

        @Override
        public long getProviderSpeed(HbmFluid type, int pressure) {
            return this.speed;
        }

        @Override
        public int[] getProvidingPressureRange(HbmFluid type) {
            return type == this.fluid ? new int[] {this.pressure, this.pressure} : DEFAULT_PRESSURE_RANGE;
        }
    }

    private static class TestReceiver implements IFluidReceiver {
        final HbmFluid fluid;
        final int pressure;
        long capacity;
        long fill;
        long speed;
        boolean loaded = true;
        ConnectionPriority priority = ConnectionPriority.NORMAL;

        TestReceiver(HbmFluid fluid, long capacity) {
            this(fluid, capacity, Long.MAX_VALUE, 0);
        }

        TestReceiver(HbmFluid fluid, long capacity, long speed) {
            this(fluid, capacity, speed, 0);
        }

        TestReceiver(HbmFluid fluid, long capacity, long speed, int pressure) {
            this.fluid = fluid;
            this.capacity = capacity;
            this.speed = speed;
            this.pressure = pressure;
        }

        @Override public HbmFluidTank[] getAllTanks() { return HbmFluidTank.EMPTY_ARRAY; }
        @Override public boolean isLoaded() { return this.loaded; }
        @Override public boolean canConnect(HbmFluid type, Direction side) { return true; }

        @Override
        public long transferFluid(HbmFluid type, int pressure, long amount) {
            if (type != this.fluid || pressure != this.pressure) return amount;
            long accepted = Math.min(amount, Math.max(this.capacity - this.fill, 0L));
            this.fill += accepted;
            return amount - accepted;
        }

        @Override
        public long getDemand(HbmFluid type, int pressure) {
            return type == this.fluid && pressure == this.pressure ? this.capacity - this.fill : 0L;
        }

        @Override
        public long getReceiverSpeed(HbmFluid type, int pressure) {
            return this.speed;
        }

        @Override
        public int[] getReceivingPressureRange(HbmFluid type) {
            return type == this.fluid ? new int[] {this.pressure, this.pressure} : DEFAULT_PRESSURE_RANGE;
        }

        @Override
        public ConnectionPriority getFluidPriority() {
            return this.priority;
        }
    }
}
