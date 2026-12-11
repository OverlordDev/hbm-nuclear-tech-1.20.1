package com.hbm.port.machine.firebox;

import com.hbm.port.machine.oven.OvenRegistration;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

/** The heater oven reuses ContainerFirebox unchanged, only its menu type and screen differ. */
public class HeaterOvenMenu extends FireboxMenu {
    public HeaterOvenMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(2), new SimpleContainerData(11));
    }

    public HeaterOvenMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(OvenRegistration.HEATER_OVEN_MENU.get(), id, inventory, container, data);
    }
}
