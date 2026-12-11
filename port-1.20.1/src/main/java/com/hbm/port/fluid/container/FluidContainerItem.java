package com.hbm.port.fluid.container;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.machine.ItemFluidTank} (and the shared subtype/display/overlay
 * behaviour of {@code ItemCanister}).
 *
 * <p>1.7.10 stored the fluid in the item damage value and rendered a second, tinted icon pass.
 * Here the fluid id is the internal {@link HbmFluid#getId()} in the stack NBT under {@code Fluid}
 * (the same key as {@link com.hbm.port.fluid.FluidDuctItem}), and the tinted overlay is a second
 * model layer coloured by {@link ContainerClientEvents}. The item id still encodes the container
 * kind (tank, lead tank, barrel, pack, canister) while the NBT encodes the fluid, so one item id
 * covers every fluid like the original's damage subtypes.</p>
 *
 * <p>The display name uses the original lang strings under the port's {@code item.hbm.*} keys:
 * {@code item.hbm.fluid_tank_full} is {@code Universal Fluid Tank: %s} and resolves
 * {@code hbmfluid.<fluid>} for the argument.
 * {@code canister_full} is the one entry whose original name is a plain prefix plus a space
 * ({@code Canister:}), so it uses {@link #appendFluidName} instead of the format placeholder. The
 * empty items are plain {@link Item}s and keep their original empty names.</p>
 *
 * <p>{@code setContainerItem(empty)} is ported through {@link #getCraftingRemainingItem}: a full
 * container returns its empty counterpart when consumed by a recipe, exactly like the original
 * container item.</p>
 */
public class FluidContainerItem extends Item {
    public static final String NBT_FLUID = "Fluid";

    private final int capacity;
    private final boolean appendFluidName;
    private final Supplier<Item> emptyItem;

    public FluidContainerItem(Properties properties, int capacity, boolean appendFluidName, Supplier<Item> emptyItem) {
        super(properties);
        this.capacity = capacity;
        this.appendFluidName = appendFluidName;
        this.emptyItem = emptyItem;
    }

    /** Capacity of this container kind in mB; the registry stores the authoritative amount. */
    public int getCapacity() {
        return this.capacity;
    }

    public static ItemStack create(Item item, HbmFluid fluid) {
        ItemStack stack = new ItemStack(item);
        setFluid(stack, fluid);
        return stack;
    }

    public static HbmFluid getFluid(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(NBT_FLUID) ? HbmFluids.fromId(tag.getInt(NBT_FLUID)) : HbmFluids.NONE;
    }

    public static void setFluid(ItemStack stack, HbmFluid fluid) {
        stack.getOrCreateTag().putInt(NBT_FLUID, fluid.getId());
    }

    /** {@code ItemFluidTank.getItemStackDisplayName} / {@code ItemCanister.getItemStackDisplayName}. */
    @Override
    public Component getName(ItemStack stack) {
        Component fluidName = Component.translatable(getFluid(stack).getUnlocalizedName());
        if (this.appendFluidName) {
            return Component.translatable(this.getDescriptionId(stack)).append(" ").append(fluidName);
        }
        return Component.translatable(this.getDescriptionId(stack), fluidName);
    }

    /** {@code setContainerItem(ModItems.fluid_tank_empty)} and friends. */
    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return new ItemStack(this.emptyItem.get());
    }
}
