package com.hbm.port.machine.zirnox;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.material.zirnox.ZirnoxRodItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerReactorZirnox}. The 24 rod slots keep the
 * original 7-row alternating coordinates, the fluid container in/out slots are at (154, 122) and
 * (172, 122), and the player inventory is the original 230 x 251 layout at (35, 169) and
 * (35, 227). Slot 25 is take-only, exactly like the original {@code SlotTakeOnly}.
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so heat, pressure and all three tank fills are
 * split into low/high 16-bit words. The two buttons replace the original
 * {@code NBTControlPacket} payloads: id 0 is {@code "control"} and id 1 is {@code "vent"}.</p>
 */
public class ZirnoxMenu extends AbstractContainerMenu {
    public static final int BUTTON_CONTROL = 0;
    public static final int BUTTON_VENT = 1;

    private final Container container;
    private final ContainerData data;

    public ZirnoxMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ZirnoxEntity.INVENTORY_SIZE), new SimpleContainerData(ZirnoxEntity.DATA_COUNT));
    }

    public ZirnoxMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ZirnoxRegistration.MACHINE_ZIRNOX_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, ZirnoxEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ZirnoxEntity.DATA_COUNT);

        // Rods, original coordinates.
        int[] rodX = {28, 64, 100, 10, 46, 82, 118, 28, 64, 100, 10, 46, 82, 118, 28, 64, 100, 10, 46, 82, 118, 28, 64, 100};
        int[] rodY = {10, 10, 10, 28, 28, 28, 28, 46, 46, 46, 64, 64, 64, 64, 82, 82, 82, 100, 100, 100, 100, 118, 118, 118};
        for (int i = 0; i < ZirnoxEntity.ROD_SLOTS; i++) {
            addSlot(new Slot(container, i, rodX[i], rodY[i]) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ZirnoxRodItem; }
            });
        }

        // Fluid IO: filled CO2 container in, emptied container out.
        addSlot(new Slot(container, ZirnoxEntity.SLOT_FLUID_IN, 154, 122));
        addSlot(new Slot(container, ZirnoxEntity.SLOT_FLUID_OUT, 172, 122) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 35 + col * 18, 169 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 35 + col * 18, 227));
        addDataSlots(data);
    }

    private int word(int low, int high) {
        return (this.data.get(high) << 16) | (this.data.get(low) & 0xFFFF);
    }

    public int heat() { return word(ZirnoxEntity.DATA_HEAT_LOW, ZirnoxEntity.DATA_HEAT_HIGH); }
    public int pressure() { return word(ZirnoxEntity.DATA_PRESSURE_LOW, ZirnoxEntity.DATA_PRESSURE_HIGH); }
    public int steamFill() { return word(ZirnoxEntity.DATA_STEAM_LOW, ZirnoxEntity.DATA_STEAM_HIGH); }
    public int waterFill() { return word(ZirnoxEntity.DATA_WATER_LOW, ZirnoxEntity.DATA_WATER_HIGH); }
    public int carbonDioxideFill() { return word(ZirnoxEntity.DATA_CARBON_DIOXIDE_LOW, ZirnoxEntity.DATA_CARBON_DIOXIDE_HIGH); }
    public boolean isOn() { return this.data.get(ZirnoxEntity.DATA_IS_ON) != 0; }
    public boolean isRedstonePowered() { return this.data.get(ZirnoxEntity.DATA_REDSTONE_POWERED) != 0; }
    public int steamTypeId() { return this.data.get(ZirnoxEntity.DATA_STEAM_TYPE); }
    public int waterTypeId() { return this.data.get(ZirnoxEntity.DATA_WATER_TYPE); }
    public int carbonDioxideTypeId() { return this.data.get(ZirnoxEntity.DATA_CARBON_DIOXIDE_TYPE); }

    public int steamCapacity() { return ZirnoxEntity.STEAM_CAPACITY; }
    public int waterCapacity() { return ZirnoxEntity.WATER_CAPACITY; }
    public int carbonDioxideCapacity() { return ZirnoxEntity.CARBON_DIOXIDE_CAPACITY; }

    /** The original temperature display: {@code heat * 1.0E-5 * 780 + 20}. */
    public int temperatureCelsius() { return (int) Math.round(this.heat() * 1.0E-5D * 780.0D + 20.0D); }
    /** The original pressure display: {@code pressure * 1.0E-5 * 30}. */
    public int pressureBar() { return (int) Math.round(this.pressure() * 1.0E-5D * 30.0D); }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ZirnoxEntity zirnox ? zirnox.stillValid(player) : this.container.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof ZirnoxEntity zirnox) || !zirnox.stillValid(player)) return false;
        return zirnox.handleButton(id);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= ZirnoxEntity.SLOT_FLUID_OUT) {
            if (!this.moveItemStackTo(stack, ZirnoxEntity.SLOT_FLUID_OUT + 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (com.hbm.port.fluid.container.FluidContainerSlots.canDrain(stack, HbmFluids.CARBONDIOXIDE)) {
            if (!this.moveItemStackTo(stack, ZirnoxEntity.SLOT_FLUID_IN, ZirnoxEntity.SLOT_FLUID_IN + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ZirnoxRodItem) {
            if (!this.moveItemStackTo(stack, 0, ZirnoxEntity.ROD_SLOTS, true)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
