package com.hbm.port.item.battery;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.battery.BatteryFormat;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemBattery}: the generic HE battery with capacity, charge
 * rate and discharge rate as item properties, stored in the {@code charge} NBT long.
 *
 * <p>The original showed a durability bar from {@code getDurabilityForDisplay}; 1.20.1 expresses
 * the same value through {@link #isBarVisible} and {@link #getBarWidth}. The tooltip is the
 * original three lines.</p>
 */
public class ItemBattery extends Item implements IBatteryItem {
    protected final long maxCharge;
    protected final long chargeRate;
    protected final long dischargeRate;

    public ItemBattery(long maxCharge, long chargeRate, long dischargeRate, Properties properties) {
        super(properties);
        this.maxCharge = maxCharge;
        this.chargeRate = chargeRate;
        this.dischargeRate = dischargeRate;
    }

    public long maxCharge() { return this.maxCharge; }

    @Override public void chargeBattery(ItemStack stack, long amount) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putLong(this.getChargeTagName(), tag.getLong(this.getChargeTagName()) + amount);
    }

    @Override public void setCharge(ItemStack stack, long amount) {
        stack.getOrCreateTag().putLong(this.getChargeTagName(), amount);
    }

    @Override public void dischargeBattery(ItemStack stack, long amount) {
        CompoundTag tag = stack.getOrCreateTag();
        if (tag.contains(this.getChargeTagName())) tag.putLong(this.getChargeTagName(), tag.getLong(this.getChargeTagName()) - amount);
        else tag.putLong(this.getChargeTagName(), this.maxCharge - amount);
    }

    @Override public long getCharge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(this.getChargeTagName())) return tag.getLong(this.getChargeTagName());
        stack.getOrCreateTag().putLong(this.getChargeTagName(), this.maxCharge);
        return this.maxCharge;
    }

    @Override public long getMaxCharge(ItemStack stack) { return this.maxCharge; }
    @Override public long getChargeRate(ItemStack stack) { return this.chargeRate; }
    @Override public long getDischargeRate(ItemStack stack) { return this.dischargeRate; }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }

    @Override public int getBarWidth(ItemStack stack) {
        long max = Math.max(this.getMaxCharge(stack), 1L);
        return (int) Math.min(13L, Math.max(0L, this.getCharge(stack) * 13L / max));
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        long charge = stack.hasTag() ? this.getCharge(stack) : this.maxCharge;
        tooltip.add(Component.literal("Energy stored: " + BatteryFormat.shortNumber(charge) + "/"
                + BatteryFormat.shortNumber(this.maxCharge) + "HE").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Charge rate: " + BatteryFormat.shortNumber(this.chargeRate) + "HE/t")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Discharge rate: " + BatteryFormat.shortNumber(this.dischargeRate) + "HE/t")
                .withStyle(ChatFormatting.GRAY));
    }
}
