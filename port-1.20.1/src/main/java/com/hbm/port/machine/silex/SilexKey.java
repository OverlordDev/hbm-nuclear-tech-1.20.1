package com.hbm.port.machine.silex;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The SILEX input buffer key, the 1.20 replacement for the original
 * {@code ComparableStack current} plus the {@code fluid_icon} pseudo-item.
 *
 * <p>The original machine stored the currently processed input as a {@code ComparableStack}: either
 * a real item (an ingot or waste item) or {@code ModItems.fluid_icon} with the fluid id as its
 * metadata. {@code fluid_icon} is not part of the port's item set, so the two cases are modelled
 * directly: an item key or a fluid key. Equality is the {@link ItemStack#isSameItemSameTags} rule
 * for items (the original compared item and metadata at stack size one) and fluid identity for
 * fluids.</p>
 *
 * <p>NBT keeps the original {@code item} and {@code meta} keys; because 1.20.1 items have no stable
 * numeric id, {@code item} stores the registry name and {@code meta} the damage value. Custom stack
 * NBT (for example the RBMK pellet damage state) is stored under {@code stackTag} so it survives a
 * reload. Fluid keys use an additional {@code fluid} key, which the original expressed through the
 * item metadata.</p>
 */
public final class SilexKey {
    private final ItemStack stack;
    private final HbmFluid fluid;

    private SilexKey(ItemStack stack, HbmFluid fluid) {
        this.stack = stack;
        this.fluid = fluid;
    }

    /** A single-item key; the caller must pass a non-empty stack. */
    public static SilexKey item(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return new SilexKey(copy, HbmFluids.NONE);
    }

    public static SilexKey fluid(HbmFluid fluid) {
        return new SilexKey(ItemStack.EMPTY, fluid);
    }

    public boolean isFluid() {
        return !this.fluid.isNone();
    }

    public ItemStack stack() {
        return this.stack;
    }

    public HbmFluid fluid() {
        return this.fluid;
    }

    public boolean sameAs(SilexKey other) {
        if (other == null) return false;
        if (this.isFluid() || other.isFluid()) return this.fluid == other.fluid && this.isFluid() == other.isFluid();
        return ItemStack.isSameItemSameTags(this.stack, other.stack);
    }

    /** The original {@code current.toStack().getDisplayName()}: the fluid icon is named after its fluid. */
    public Component displayName() {
        return this.isFluid() ? Component.translatable(this.fluid.getUnlocalizedName()) : this.stack.getHoverName();
    }

    public void save(CompoundTag tag) {
        if (this.isFluid()) {
            tag.putString("fluid", this.fluid.getName());
        } else {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(this.stack.getItem());
            tag.putString("item", id.toString());
            tag.putInt("meta", this.stack.getDamageValue());
            if (this.stack.hasTag()) tag.put("stackTag", this.stack.getTag().copy());
        }
    }

    /** Reads a key written by {@link #save}; {@code null} when the entry is empty or its item is gone. */
    @Nullable public static SilexKey load(CompoundTag tag) {
        String fluid = tag.getString("fluid");
        if (!fluid.isEmpty()) {
            HbmFluid type = HbmFluids.fromName(fluid);
            return type.isNone() ? null : fluid(type);
        }
        String item = tag.getString("item");
        if (item.isEmpty()) return null;
        Item resolved = BuiltInRegistries.ITEM.get(new ResourceLocation(item));
        if (resolved == Items.AIR) return null;
        ItemStack stack = new ItemStack(resolved);
        boolean restoredTag = false;
        if (tag.contains("stackTag")) {
            CompoundTag saved = tag.getCompound("stackTag");
            if (!saved.isEmpty()) {
                stack.setTag(saved.copy());
                restoredTag = true;
            }
        }
        int meta = tag.getInt("meta");
        if (!restoredTag && meta != 0) stack.setDamageValue(meta);
        return item(stack);
    }
}
