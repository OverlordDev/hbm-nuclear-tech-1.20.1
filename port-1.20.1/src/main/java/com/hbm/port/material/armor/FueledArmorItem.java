package com.hbm.port.material.armor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ArmorFSBFueled}: the diesel suit's fuel tank, its fill/drain speeds and the
 * {@code isArmorEnabled} gate that makes an empty tank break the full set.
 *
 * <p>1.7.10 stored the tank as the {@code "fuel"} integer of the stack tag and started a fresh
 * stack at {@code maxFuel} on the first {@code getFill} call; both are kept, so a new diesel piece
 * arrives full and its bar shows the tank instead of the durability. The diesel values are the
 * original {@code Fluids.DIESEL, 64_000, 500, 50, 1}.</p>
 *
 * <p>Not ported, because neither exists in this port: the {@code IFillableItem} fluid identity
 * (only {@code hbm:airblast} and {@code hbm:flue} are registered, so {@link #tryFill} takes a
 * plain amount and cannot reject a wrong fluid) and {@code setDamage}'s conversion of durability
 * loss into fuel use (1.20.1 routes damage through {@code ItemStack}, and this slice must keep
 * durability as it was). The tank therefore only drains on the ten-tick clock; the fuel API is
 * what a later fluid-filler slice would call.</p>
 */
public class FueledArmorItem extends HbmArmorItem implements com.hbm.port.api.fluid.IFillableItem {
    public static final String FUEL_TAG = "fuel";

    private final int maxFuel;
    private final int fillRate;
    private final int consumption;
    private final int drain;

    public FueledArmorItem(HbmArmorMaterial material, ArmorItem.Type type, String texture,
            ArmorAbilities abilities, int maxFuel, int fillRate, int consumption, int drain) {
        this(material, type, texture, texture, abilities, maxFuel, fillRate, consumption, drain);
    }

    public FueledArmorItem(HbmArmorMaterial material, ArmorItem.Type type, String outerTexture, String innerTexture,
            ArmorAbilities abilities, int maxFuel, int fillRate, int consumption, int drain) {
        super(material, type, outerTexture, innerTexture, abilities, new Item.Properties().stacksTo(1));
        this.maxFuel = maxFuel;
        this.fillRate = fillRate;
        this.consumption = consumption;
        this.drain = drain;
    }

    /**
     * {@code ArmorFSBFueled.getFill}: a stack without the tank yet starts full, as it did in
     * 1.7.10. 1.20.1 gives every damageable stack a {@code {Damage:0}} tag right away, so the
     * "fresh stack" test is the missing {@code fuel} key rather than a missing tag.
     */
    public int getFuel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(FUEL_TAG)) {
            setFuel(stack, maxFuel);
            return maxFuel;
        }
        return tag.getInt(FUEL_TAG);
    }

    public void setFuel(ItemStack stack, int fuel) {
        stack.getOrCreateTag().putInt(FUEL_TAG, Mth.clamp(fuel, 0, maxFuel));
    }

    public int getMaxFuel() {
        return maxFuel;
    }

    /** {@code IFillableItem.getLoadSpeed}. */
    public int getFillRate() {
        return fillRate;
    }

    /** {@code ArmorFSBFueled.consumption}, one unit per point of durability in 1.7.10. */
    public int getConsumption() {
        return consumption;
    }

    /** {@code ArmorFSBFueled.drain}, lost per ten-tick tick while the set is worn. */
    public int getDrain() {
        return drain;
    }

    /** The fuel this suit burns: diesel (or cracked diesel); the desh suit overrides it with steam. */
    public boolean acceptsFuel(com.hbm.port.api.fluid.HbmFluid fluid) {
        return fluid == com.hbm.port.api.fluid.HbmFluids.DIESEL || fluid == com.hbm.port.api.fluid.HbmFluids.DIESEL_CRACK;
    }

    @Override
    public boolean acceptsFluid(com.hbm.port.api.fluid.HbmFluid fluid, ItemStack stack) {
        return acceptsFuel(fluid);
    }

    @Override
    public int tryFill(com.hbm.port.api.fluid.HbmFluid fluid, int amount, ItemStack stack) {
        return acceptsFuel(fluid) ? tryFill(stack, amount) : amount;
    }

    @Override
    public boolean providesFluid(com.hbm.port.api.fluid.HbmFluid fluid, ItemStack stack) {
        return false;
    }

    @Override
    public int tryEmpty(com.hbm.port.api.fluid.HbmFluid fluid, int amount, ItemStack stack) {
        return 0;
    }

    /** {@code IFillableItem.tryFill}: at most one {@code fillRate} step, never past the tank. */
    public int tryFill(ItemStack stack, int amount) {
        int accepted = Math.min(Math.min(amount, fillRate), maxFuel - getFuel(stack));
        if (accepted <= 0) return amount;
        setFuel(stack, getFuel(stack) + accepted);
        return amount - accepted;
    }

    /** The drain step of {@code ArmorFSBFueled.onArmorTick}. */
    public void drain(ItemStack stack) {
        if (drain <= 0) return;
        setFuel(stack, Math.max(getFuel(stack) - drain, 0));
    }

    /** {@code ArmorFSBFueled.isArmorEnabled}: no fuel means no full set. */
    @Override
    public boolean isArmorEnabled(ItemStack stack) {
        return getFuel(stack) > 0;
    }

    /** {@code showDurabilityBar}/{@code getDurabilityForDisplay} now describe the tank. */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getFuel(stack) < maxFuel;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * getFuel(stack) / maxFuel);
    }
}
