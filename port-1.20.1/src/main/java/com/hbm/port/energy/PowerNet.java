package com.hbm.port.energy;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import java.util.AbstractMap.SimpleImmutableEntry;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Random;
import java.util.Set;

/**
 * Port of api.hbm.energymk2.PowerNetMK2. The transfer algorithm, priority handling,
 * provider/receiver speed caps, rounding compensation and energyTracker are unchanged.
 */
public class PowerNet {
    private final Set<IEnergyProvider> providers = new LinkedHashSet<>();
    private final Set<IEnergyReceiver> receivers = new LinkedHashSet<>();
    private final Random rand;
    public long energyTracker;

    public PowerNet() {
        this(new Random());
    }

    public PowerNet(Random rand) {
        this.rand = rand;
    }

    public void resetTrackers() {
        this.energyTracker = 0L;
    }

    public void addProvider(IEnergyProvider provider) {
        providers.add(provider);
    }

    public void removeProvider(IEnergyProvider provider) {
        providers.remove(provider);
    }

    public void addReceiver(IEnergyReceiver receiver) {
        receivers.add(receiver);
    }

    public void removeReceiver(IEnergyReceiver receiver) {
        receivers.remove(receiver);
    }

    public int providerCount() {
        return providers.size();
    }

    public int receiverCount() {
        return receivers.size();
    }

    public Iterable<IEnergyReceiver> receivers() {
        return java.util.Collections.unmodifiableSet(receivers);
    }

    public boolean hasLinks() {
        return !providers.isEmpty() || !receivers.isEmpty();
    }

    public void update() {
        if (providers.isEmpty() || receivers.isEmpty()) return;

        List<Entry<IEnergyProvider, Long>> providerList = new ArrayList<>();
        long totalPowerInNetwork = 0;
        long powerAvailable = 0;

        Iterator<IEnergyProvider> provIt = providers.iterator();
        while (provIt.hasNext()) {
            IEnergyProvider entry = provIt.next();
            if (isBadLink(entry)) {
                provIt.remove();
                continue;
            }
            long src = Math.min(entry.getPower(), entry.getProviderSpeed());
            if (src > 0) {
                providerList.add(new SimpleImmutableEntry<>(entry, src));
                powerAvailable += src;
                totalPowerInNetwork += entry.getPower();
            }
        }

        int priorityCount = IEnergyReceiver.ConnectionPriority.values().length;
        @SuppressWarnings("unchecked")
        List<Entry<IEnergyReceiver, Long>>[] receiversByPriority = new List[priorityCount];
        for (int i = 0; i < priorityCount; i++) receiversByPriority[i] = new ArrayList<>();
        long[] demand = new long[priorityCount];
        long totalDemand = 0;

        Iterator<IEnergyReceiver> recIt = receivers.iterator();
        while (recIt.hasNext()) {
            IEnergyReceiver entry = recIt.next();
            if (isBadLink(entry)) {
                recIt.remove();
                continue;
            }
            long rec = Math.min(entry.getMaxPower() - entry.getPower(), entry.getReceiverSpeed());
            if (rec > 0) {
                int priority = entry.getPriority().ordinal();
                receiversByPriority[priority].add(new SimpleImmutableEntry<>(entry, rec));
                demand[priority] += rec;
                totalDemand += rec;
            }
        }

        long toTransfer = Math.min(powerAvailable, totalDemand);
        long energyUsed = 0;

        for (int i = priorityCount - 1; i >= 0; i--) {
            List<Entry<IEnergyReceiver, Long>> list = receiversByPriority[i];
            long priorityDemand = demand[i];

            for (Entry<IEnergyReceiver, Long> entry : list) {
                double weight = (double) entry.getValue() / (double) priorityDemand;
                long toSend = (long) Math.min(Math.max(toTransfer * weight, 0D), entry.getValue());
                energyUsed += toSend - entry.getKey().transferPower(toSend);
            }

            toTransfer -= energyUsed;
        }

        long leftover = energyUsed;

        for (Entry<IEnergyProvider, Long> entry : providerList) {
            double weight = (double) entry.getValue() / (double) powerAvailable;
            long toUse = (long) Math.max(energyUsed * weight, 0D);
            entry.getKey().usePower(toUse);
            leftover -= toUse;
        }

        int iterationsLeft = 100;
        while (iterationsLeft > 0 && leftover > 0 && !providerList.isEmpty()) {
            iterationsLeft--;
            Entry<IEnergyProvider, Long> selected = providerList.get(rand.nextInt(providerList.size()));
            IEnergyProvider scapegoat = selected.getKey();
            long toUse = Math.min(leftover, Math.max(scapegoat.getPower(), 0));
            scapegoat.usePower(toUse);
            leftover -= toUse;
        }

        long powerAvailableAfter = 0;
        Iterator<IEnergyProvider> provIt2 = providers.iterator();
        while (provIt2.hasNext()) {
            IEnergyProvider entry = provIt2.next();
            long src = Math.max(entry.getPower(), 0);
            if (src > 0) powerAvailableAfter += src;
        }

        this.energyTracker += totalPowerInNetwork - powerAvailableAfter;
    }

    private boolean isBadLink(IEnergyProvider entry) {
        return !entry.isLoaded();
    }

    private boolean isBadLink(IEnergyReceiver entry) {
        return !entry.isLoaded();
    }
}
