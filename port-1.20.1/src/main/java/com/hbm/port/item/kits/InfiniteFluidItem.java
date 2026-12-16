package com.hbm.port.item.kits;

import com.hbm.port.api.fluid.HbmFluid;
import net.minecraft.world.item.Item;

/** Port of {@code com.hbm.items.machine.ItemInfiniteFluid} ({@code inf_water}, {@code inf_water_mk2}). */
public class InfiniteFluidItem extends Item {
    private final HbmFluid type;
    private final int amount;
    private final int chance;

    public InfiniteFluidItem(HbmFluid type, int amount, int chance, Properties properties) {
        super(properties);
        this.type = type;
        this.amount = amount;
        this.chance = chance;
    }

    public HbmFluid type() { return this.type; }
    public int amount() { return this.amount; }
    public int chance() { return this.chance; }
    public boolean allowPressure(int pressure) { return pressure == 0; }
}
