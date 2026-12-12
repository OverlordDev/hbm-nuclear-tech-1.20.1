package com.hbm.port.material.pwr;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemPWRFuel}: the three tooltip lines are copied from {@code addInformation},
 * including the gold labels and the function-derived reaction label and fuel type.
 *
 * <p>The original item had no container and the default stack size of 64; the property passed in
 * by {@link PwrFuelRegistration} keeps that default.</p>
 */
public class PwrFuelItem extends Item {
    private final PwrFuel fuel;

    public PwrFuelItem(Properties properties, PwrFuel fuel) {
        super(properties);
        this.fuel = fuel;
    }

    public PwrFuel fuel() { return fuel; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String color = ChatFormatting.GOLD + "";
        String reset = ChatFormatting.RESET + "";
        tooltip.add(Component.literal(color + "Heat per flux: " + reset + fuel.heatEmission() + " TU"));
        tooltip.add(Component.literal(color + "Reaction function: " + reset + fuel.function().getLabelForFuel()));
        tooltip.add(Component.literal(color + "Fuel type: " + reset + fuel.function().getDangerFromFuel()));
    }
}
