package com.hbm.port.machine.pwr;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.pwr.PwrFuelItem;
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
 * Port of {@code com.hbm.inventory.container.ContainerPWR}: the fuel slot at (53, 5), the
 * take-only output slot at (89, 32), the fluid identifier slot at (8, 59) and the original player
 * inventory at (8, 106) and (8, 164).
 *
 * <p>The original control-rod field sends an {@code NBTControlPacket} with
 * {@code control = 100 - level}; here the level is encoded in the menu button id
 * {@code 1000 + level}, and the server clamps it to 0..100. All other values come through
 * {@link PwrData}.</p>
 */
public class PwrMenu extends AbstractContainerMenu {
    public static final int BUTTON_ROD_BASE = 1000;

    private final Container container;
    private final ContainerData data;

    public PwrMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(PwrControllerEntity.INVENTORY_SIZE), new SimpleContainerData(PwrData.COUNT));
    }

    public PwrMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(PwrRegistration.PWR_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, PwrControllerEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, PwrData.COUNT);

        this.addSlot(new Slot(container, PwrControllerEntity.SLOT_FUEL, 53, 5) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof PwrFuelItem; }
        });
        this.addSlot(new Slot(container, PwrControllerEntity.SLOT_OUTPUT, 89, 32) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        this.addSlot(new Slot(container, PwrControllerEntity.SLOT_IDENTIFIER, 8, 59) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 106 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 164));
        this.addDataSlots(data);
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof PwrControllerEntity controller ? controller.stillValid(player) : this.container.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (id < BUTTON_ROD_BASE || id > BUTTON_ROD_BASE + 100) return false;
        if (!(this.container instanceof PwrControllerEntity controller) || !controller.stillValid(player)) return false;
        controller.setRodTarget(100 - (id - BUTTON_ROD_BASE));
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= PwrControllerEntity.SLOT_IDENTIFIER) {
            if (!this.moveItemStackTo(stack, PwrControllerEntity.SLOT_IDENTIFIER + 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, PwrControllerEntity.SLOT_IDENTIFIER, PwrControllerEntity.SLOT_IDENTIFIER + 1, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, PwrControllerEntity.SLOT_FUEL, PwrControllerEntity.SLOT_FUEL + 1, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    public long coreHeat() { return PwrData.readLong(this.data, PwrData.CORE_HEAT); }
    public long hullHeat() { return PwrData.readLong(this.data, PwrData.HULL_HEAT); }
    public long coreHeatCapacity() { return PwrData.readLong(this.data, PwrData.CORE_HEAT_CAPACITY); }
    public double flux() { return PwrData.readDouble(this.data, PwrData.FLUX); }
    public double progress() { return PwrData.readDouble(this.data, PwrData.PROGRESS); }
    public double processTime() { return PwrData.readDouble(this.data, PwrData.PROCESS_TIME); }
    public double rodLevel() { return PwrData.readDouble(this.data, PwrData.ROD_LEVEL); }
    public double rodTarget() { return PwrData.readDouble(this.data, PwrData.ROD_TARGET); }
    public int typeLoaded() { return PwrData.unsign(this.data.get(PwrData.TYPE_LOADED)); }
    public int amountLoaded() { return this.data.get(PwrData.AMOUNT_LOADED); }
    public int rodCount() { return this.data.get(PwrData.ROD_COUNT); }
    public int heatexCount() { return this.data.get(PwrData.HEATEX_COUNT); }
    public int channelCount() { return this.data.get(PwrData.CHANNEL_COUNT); }
    public int sourceCount() { return this.data.get(PwrData.SOURCE_COUNT); }
    public int heatsinkCount() { return this.data.get(PwrData.HEATSINK_COUNT); }
    public int connections() { return this.data.get(PwrData.CONNECTIONS); }
    public int connectionsControlled() { return this.data.get(PwrData.CONNECTIONS_CONTROLLED); }
    public int tank0Fill() { return PwrData.readInt2(this.data, PwrData.TANK0_FILL); }
    public int tank0TypeId() { return this.data.get(PwrData.TANK0_TYPE); }
    public int tank1Fill() { return PwrData.readInt2(this.data, PwrData.TANK1_FILL); }
    public int tank1TypeId() { return this.data.get(PwrData.TANK1_TYPE); }
    public boolean assembled() { return this.data.get(PwrData.ASSEMBLED) != 0; }

    public long hullHeatCapacity() { return PwrControllerEntity.HULL_HEAT_CAPACITY_BASE; }
}
