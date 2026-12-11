package com.hbm.port.fluid;

import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.IFluidProvider;
import com.hbm.port.api.fluid.IFluidReceiver;
import com.hbm.port.api.fluid.IFluidUser;
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Random;
import java.util.Set;

/**
 * Port of {@code api.hbm.fluidmk2.FluidNetMK2}: the typed transfer network of one fluid.
 *
 * <p>The algorithm is kept instruction for instruction: providers and receivers are collected per
 * pressure bucket (0..{@link IFluidUser#HIGHEST_VALID_PRESSURE}), receiver demand is served from
 * {@link ConnectionPriority#HIGHEST} down to {@code LOWEST}, each priority's transfer is weighted by
 * its share of that priority's demand, and {@code totalAvailable} is reduced by the cumulative
 * {@code received[p]} after every priority (the original's subtraction behaviour). Provider debits
 * are weighted by the provider's share of the bucket, and the leftover from integer truncation is
 * distributed in at most 100 random passes.</p>
 *
 * <p>All amounts are {@code long}. The seeded {@link Random} injected through
 * {@link #FluidNet(HbmFluid, Random)} only drives the leftover pass, so tests can be exact.</p>
 */
public class FluidNet {
    private final Set<IFluidProvider> providerEntries = new LinkedHashSet<>();
    private final Set<IFluidReceiver> receiverEntries = new LinkedHashSet<>();
    private final HbmFluid type;
    private final Random rand;

    public long fluidTracker = 0L;

    public long totalFluidInNetwork;
    public final long[] fluidAvailable = new long[IFluidUser.HIGHEST_VALID_PRESSURE + 1];
    @SuppressWarnings("unchecked")
    public final List<Entry<IFluidProvider, Long>>[] providers = new List[IFluidUser.HIGHEST_VALID_PRESSURE + 1];
    public final long[][] fluidDemand = new long[IFluidUser.HIGHEST_VALID_PRESSURE + 1][ConnectionPriority.values().length];
    @SuppressWarnings("unchecked")
    public final List<Entry<IFluidReceiver, Long>>[][] receivers = new List[IFluidUser.HIGHEST_VALID_PRESSURE + 1][ConnectionPriority.values().length];
    public final long[] transfered = new long[IFluidUser.HIGHEST_VALID_PRESSURE + 1];

    public FluidNet(HbmFluid type) {
        this(type, new Random());
    }

    public FluidNet(HbmFluid type, Random rand) {
        this.type = type;
        this.rand = rand;
        for (int i = 0; i <= IFluidUser.HIGHEST_VALID_PRESSURE; i++) this.providers[i] = new ArrayList<>();
        for (int i = 0; i <= IFluidUser.HIGHEST_VALID_PRESSURE; i++) {
            for (int j = 0; j < ConnectionPriority.values().length; j++) this.receivers[i][j] = new ArrayList<>();
        }
    }

    public HbmFluid getType() {
        return this.type;
    }

    public Set<IFluidProvider> getProviderEntries() {
        return this.providerEntries;
    }

    public Set<IFluidReceiver> getReceiverEntries() {
        return this.receiverEntries;
    }

    public void addProvider(IFluidProvider provider) {
        this.providerEntries.add(provider);
    }

    public void removeProvider(IFluidProvider provider) {
        this.providerEntries.remove(provider);
    }

    public void addReceiver(IFluidReceiver receiver) {
        this.receiverEntries.add(receiver);
    }

    public void removeReceiver(IFluidReceiver receiver) {
        this.receiverEntries.remove(receiver);
    }

    public int providerCount() {
        return this.providerEntries.size();
    }

    public int receiverCount() {
        return this.receiverEntries.size();
    }

    public boolean hasLinks() {
        return !this.providerEntries.isEmpty() || !this.receiverEntries.isEmpty();
    }

    /** {@code NodeNet.resetTrackers()}. */
    public void resetTrackers() {
        this.fluidTracker = 0L;
    }

    /** {@code FluidNetMK2.update()}. */
    public void update() {
        if (this.providerEntries.isEmpty()) return;
        if (this.receiverEntries.isEmpty()) return;

        this.setupFluidProviders();
        this.setupFluidReceivers();
        this.transferFluid();

        this.cleanUp();
    }

    public void setupFluidProviders() {
        this.totalFluidInNetwork = 0;

        Iterator<IFluidProvider> iterator = this.providerEntries.iterator();

        while (iterator.hasNext()) {
            IFluidProvider provider = iterator.next();
            if (isBadLink(provider)) {
                iterator.remove();
                continue;
            }
            int[] pressureRange = provider.getProvidingPressureRange(this.type);
            for (int p = Math.max(0, pressureRange[0]); p <= Math.min(IFluidUser.HIGHEST_VALID_PRESSURE, pressureRange[1]); p++) {
                long available = Math.min(provider.getFluidAvailable(this.type, p), provider.getProviderSpeed(this.type, p));
                this.providers[p].add(new SimpleImmutableEntry<>(provider, available));
                this.fluidAvailable[p] += available;
                this.totalFluidInNetwork += provider.getFluidAvailable(this.type, p);
            }
        }
    }

    public void setupFluidReceivers() {
        Iterator<IFluidReceiver> iterator = this.receiverEntries.iterator();

        while (iterator.hasNext()) {
            IFluidReceiver receiver = iterator.next();
            if (isBadLink(receiver)) {
                iterator.remove();
                continue;
            }
            int[] pressureRange = receiver.getReceivingPressureRange(this.type);
            for (int p = Math.max(0, pressureRange[0]); p <= Math.min(IFluidUser.HIGHEST_VALID_PRESSURE, pressureRange[1]); p++) {
                long required = Math.min(receiver.getDemand(this.type, p), receiver.getReceiverSpeed(this.type, p));
                int priority = receiver.getFluidPriority().ordinal();
                this.receivers[p][priority].add(new SimpleImmutableEntry<>(receiver, required));
                this.fluidDemand[p][priority] += required;
            }
        }
    }

    public void transferFluid() {
        long[] received = new long[IFluidUser.HIGHEST_VALID_PRESSURE + 1];
        long[] notAccountedFor = new long[IFluidUser.HIGHEST_VALID_PRESSURE + 1];

        // if the pressure range were ever to increase, we might have to rethink this
        for (int p = 0; p <= IFluidUser.HIGHEST_VALID_PRESSURE; p++) {

            long totalAvailable = this.fluidAvailable[p];

            for (int i = ConnectionPriority.values().length - 1; i >= 0; i--) {

                long toTransfer = Math.min(this.fluidDemand[p][i], totalAvailable);
                if (toTransfer <= 0) continue;

                long priorityDemand = this.fluidDemand[p][i];

                for (Entry<IFluidReceiver, Long> entry : this.receivers[p][i]) {
                    double weight = (double) entry.getValue() / (double) (priorityDemand);
                    long toSend = (long) Math.max(toTransfer * weight, 0D);
                    toSend -= entry.getKey().transferFluid(this.type, p, toSend);
                    received[p] += toSend;
                }

                totalAvailable -= received[p];
            }

            notAccountedFor[p] = received[p];
        }

        for (int p = 0; p <= IFluidUser.HIGHEST_VALID_PRESSURE; p++) {
            for (Entry<IFluidProvider, Long> entry : this.providers[p]) {
                double weight = (double) entry.getValue() / (double) this.fluidAvailable[p];
                long toUse = (long) Math.max(received[p] * weight, 0D);
                entry.getKey().useUpFluid(this.type, p, toUse);
                notAccountedFor[p] -= toUse;
            }
        }

        for (int p = 0; p <= IFluidUser.HIGHEST_VALID_PRESSURE; p++) {

            int iterationsLeft = 100;
            while (iterationsLeft > 0 && notAccountedFor[p] > 0 && this.providers[p].size() > 0) {
                iterationsLeft--;

                Entry<IFluidProvider, Long> selected = this.providers[p].get(this.rand.nextInt(this.providers[p].size()));
                IFluidProvider scapegoat = selected.getKey();

                long toUse = Math.min(notAccountedFor[p], scapegoat.getFluidAvailable(this.type, p));
                scapegoat.useUpFluid(this.type, p, toUse);
                notAccountedFor[p] -= toUse;
            }
        }

        Iterator<IFluidProvider> iterator = this.providerEntries.iterator();
        long totalAfterTransfer = 0;

        while (iterator.hasNext()) {
            IFluidProvider provider = iterator.next();
            for (int p = 0; p <= IFluidUser.HIGHEST_VALID_PRESSURE; p++) {
                totalAfterTransfer += provider.getFluidAvailable(this.type, p);
            }
        }

        this.fluidTracker += this.totalFluidInNetwork - totalAfterTransfer;
    }

    public void cleanUp() {
        for (int i = 0; i <= IFluidUser.HIGHEST_VALID_PRESSURE; i++) {
            this.fluidAvailable[i] = 0;
            this.providers[i].clear();
            this.transfered[i] = 0;

            for (int j = 0; j < ConnectionPriority.values().length; j++) {
                this.fluidDemand[i][j] = 0;
                this.receivers[i][j].clear();
            }
        }
    }

    /** {@code NodeNet.isBadLink}: 1.20.1 tile removal is folded into {@link IFluidUser#isLoaded()}. */
    private static boolean isBadLink(IFluidUser entry) {
        return !entry.isLoaded();
    }
}
