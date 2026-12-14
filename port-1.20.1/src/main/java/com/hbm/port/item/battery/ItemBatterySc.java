package com.hbm.port.item.battery;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.battery.BatteryFormat;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemBatterySC}: the self-charging radiovoltaic batteries.
 * They are always full, cannot be charged or discharged as an item, and therefore deliver their
 * whole capacity as discharge rate - which is why the battery socket treats them as a weapon
 * ("hazardous arcing") instead of a normal buffer.
 *
 * <p>The original enum uses item damage; the port registers one item per enum value, following the
 * port-wide no-metadata rule. The {@code battery_sc.desc} tooltip is kept.</p>
 */
public class ItemBatterySc extends Item implements IBatteryItem {
    private final long power;
    private final boolean empty;

    public ItemBatterySc(long power, boolean empty, Properties properties) {
        super(properties);
        this.power = power;
        this.empty = empty;
    }

    public long power() { return this.power; }
    public boolean empty() { return this.empty; }

    @Override public void chargeBattery(ItemStack stack, long amount) { }
    @Override public void setCharge(ItemStack stack, long amount) { }
    @Override public void dischargeBattery(ItemStack stack, long amount) { }

    @Override public long getCharge(ItemStack stack) { return this.power; }
    @Override public long getMaxCharge(ItemStack stack) { return this.power; }
    @Override public long getChargeRate(ItemStack stack) { return 0L; }
    @Override public long getDischargeRate(ItemStack stack) { return this.power; }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (this.power > 0) {
            tooltip.add(Component.literal("Discharge rate: " + BatteryFormat.shortNumber(this.power) + "HE/t")
                    .withStyle(ChatFormatting.YELLOW));
        }
        for (String line : Component.translatable("item.hbm.battery_sc.desc").getString().split("\n")) {
            tooltip.add(Component.literal(line).withStyle(ChatFormatting.RED));
        }
    }
}
