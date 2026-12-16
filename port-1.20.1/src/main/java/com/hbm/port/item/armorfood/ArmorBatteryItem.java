package com.hbm.port.item.armorfood;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;

/**
 * Port of {@code ItemModBattery}: battery-slot mod for every armor type carrying the original
 * efficiency multiplier 1.25 ({@code armor_battery}), 1.5 ({@code armor_battery_mk2}) or 2.0
 * ({@code armor_battery_mk3}). {@code PoweredArmorItem.getMaxCharge} multiplies the piece's
 * {@code maxPower} by this value exactly like {@code ArmorFSBPowered.getMaxCharge}.
 */
public class ArmorBatteryItem extends ArmorModItem {
    private final double multiplier;

    public ArmorBatteryItem(double multiplier) {
        super(ArmorModHandler.battery, true, true, true, true);
        this.multiplier = multiplier;
    }

    /** The original public {@code mod} field. */
    public double multiplier() {
        return multiplier;
    }
}
