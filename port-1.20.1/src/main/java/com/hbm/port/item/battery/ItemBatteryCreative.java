package com.hbm.port.item.battery;

import com.hbm.port.api.energy.IBatteryItem;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;

/**
 * Port of {@code com.hbm.items.machine.ItemBatteryCreative}: an unbreakable battery whose charge,
 * capacity and both rates are all effectively infinite ({@code Long.MAX_VALUE} and
 * {@code Long.MAX_VALUE / 100}), and whose charge cannot be changed at all.
 */
public class ItemBatteryCreative extends Item implements IBatteryItem {

    public ItemBatteryCreative(Properties properties) {
        super(properties);
    }

    @Override public void chargeBattery(ItemStack stack, long amount) { }
    @Override public void setCharge(ItemStack stack, long amount) { }
    @Override public void dischargeBattery(ItemStack stack, long amount) { }

    @Override public long getCharge(ItemStack stack) { return Long.MAX_VALUE / 2L; }
    @Override public long getMaxCharge(ItemStack stack) { return Long.MAX_VALUE; }
    @Override public long getChargeRate(ItemStack stack) { return Long.MAX_VALUE / 100L; }
    @Override public long getDischargeRate(ItemStack stack) { return Long.MAX_VALUE / 100L; }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Energy stored: infinite"));
    }
}
