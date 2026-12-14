package com.hbm.port.block.machines3;

import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

record VendingOffers(String id, int weight) {
    static final List<VendingOffers> SODA = List.of(new VendingOffers("bottle_nuka", 10), new VendingOffers("bottle_cherry", 5),
            new VendingOffers("bottle_quantum", 1), new VendingOffers("can_bepis", 10), new VendingOffers("can_luna", 10),
            new VendingOffers("can_mug", 10), new VendingOffers("can_breen", 1));
    static final List<VendingOffers> SNACKS = List.of(new VendingOffers("definitelyfood", 10), new VendingOffers("canned_conserve_beef", 5),
            new VendingOffers("canned_conserve_tube", 5), new VendingOffers("twinkie", 10), new VendingOffers("chocolate", 10));

    static ItemStack roll(boolean snacks, RandomSource random) {
        List<VendingOffers> pool = (snacks ? SNACKS : SODA).stream().filter(o -> Machines3Registration.item(o.id) != Items.AIR).toList();
        if (pool.isEmpty()) return ItemStack.EMPTY;
        int roll = random.nextInt(pool.stream().mapToInt(VendingOffers::weight).sum());
        for (var offer : pool) if ((roll -= offer.weight) < 0) return new ItemStack(Machines3Registration.item(offer.id));
        return ItemStack.EMPTY;
    }
}
