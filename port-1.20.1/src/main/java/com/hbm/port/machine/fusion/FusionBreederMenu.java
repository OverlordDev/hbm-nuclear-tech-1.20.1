package com.hbm.port.machine.fusion;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerFusionBreeder}: the identifier slot at (26, 72), the input at (48, 45),
 * the take-only output at (112, 45) and the original player inventory at (8, 118) and (8, 176) for
 * the 176 x 200 {@code gui_fusion_breeder.png}.
 */
public class FusionBreederMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public FusionBreederMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FusionBreederEntity.INVENTORY_SIZE), new SimpleContainerData(Fusion2Data.BREEDER_COUNT));
    }

    public FusionBreederMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(FusionStage2Registration.FUSION_BREEDER_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, FusionBreederEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, Fusion2Data.BREEDER_COUNT);

        this.addSlot(new Slot(container, FusionBreederEntity.SLOT_IDENTIFIER, 26, 72));
        this.addSlot(new Slot(container, FusionBreederEntity.SLOT_INPUT, 48, 45));
        this.addSlot(new Slot(container, FusionBreederEntity.SLOT_OUTPUT, 112, 45) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 118 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 176));
        this.addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container instanceof FusionBreederEntity breeder ? breeder.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code ContainerFusionBreeder.transferStackInSlot}: identifier first, then the input. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < FusionBreederEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, FusionBreederEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, FusionBreederEntity.SLOT_IDENTIFIER, FusionBreederEntity.SLOT_IDENTIFIER + 1, false)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, FusionBreederEntity.SLOT_INPUT, FusionBreederEntity.SLOT_INPUT + 1, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    public double neutronEnergy() { return FusionData.readDouble(this.data, Fusion2Data.BR_NEUTRON); }
    public double progress() { return FusionData.readDouble(this.data, Fusion2Data.BR_PROGRESS); }
    public double capacity() { return FusionBreederEntity.CAPACITY; }
    public int tank0Fill() { return FusionData.readInt2(this.data, Fusion2Data.BR_TANK0_FILL); }
    public int tank0Type() { return this.data.get(Fusion2Data.BR_TANK0_TYPE); }
    public int tank1Fill() { return FusionData.readInt2(this.data, Fusion2Data.BR_TANK1_FILL); }
    public int tank1Type() { return this.data.get(Fusion2Data.BR_TANK1_TYPE); }
    public int tankCapacity() { return FusionBreederEntity.TANK_CAPACITY; }
}
