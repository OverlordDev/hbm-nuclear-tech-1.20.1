package com.hbm.port.block.machines7;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

enum Media {
    DRIVE_FLASH_EMPTY, DRIVE_DISK_EMPTY, DRIVE_FLASH_BROKEN, DRIVE_DISK_BROKEN,
    DRIVE_FLASH_FLIGHTSIM, DRIVE_FLASH_PARTICLESIM, DRIVE_DISK_FLIGHTDATA, DRIVE_DISK_FLIGHTDATA_PROCESSED,
    DRIVE_DISK_ORBITDATA, DRIVE_DISK_ORBITDATA_PROCESSED, DRIVE_KLAUS;

    RegistryObject<Item> item;
    ItemStack stack(int count) { return new ItemStack(item.get(), count); }
    static final class Drive extends Item {
        final Media type;
        Drive(Media type) { super(new Properties()); this.type = type; }
    }

    static int indicator(ItemStack s) {
        if (s.isEmpty()) return 0;
        if (!(s.getItem() instanceof Drive d)) return 1;
        return switch (d.type) {
            case DRIVE_DISK_EMPTY, DRIVE_FLASH_EMPTY -> 2;
            case DRIVE_DISK_BROKEN, DRIVE_FLASH_BROKEN -> 1;
            default -> 3;
        };
    }
}
