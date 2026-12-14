package com.hbm.port.machine.reactorlegacy;

import com.hbm.port.machine.ShortSync;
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
 * Port of {@code com.hbm.inventory.container.ContainerMachineReactorBreeding}: the input at
 * (35, 35), the {@code SlotCraftingOutput} at (125, 35), the three player rows at (8, 84) and the
 * hotbar at (8, 142). The original shift-click ranges are preserved literally, including
 * {@code index <= 2} and the rod-only merge into slot 0.
 */
public class BreedingReactorMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public BreedingReactorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(BreedingReactorEntity.INVENTORY_SIZE),
                new SimpleContainerData(BreedingReactorEntity.DATA_COUNT));
    }

    public BreedingReactorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ReactorLegacyRegistration.MACHINE_REACTOR_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, BreedingReactorEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, BreedingReactorEntity.DATA_COUNT);

        addSlot(new Slot(container, BreedingReactorEntity.SLOT_INPUT, 35, 35));
        addSlot(new Slot(container, BreedingReactorEntity.SLOT_OUTPUT, 125, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        addDataSlots(data);
    }

    public int flux() { return ShortSync.join(this.data.get(BreedingReactorEntity.DATA_FLUX_LOW),
            this.data.get(BreedingReactorEntity.DATA_FLUX_HIGH)); }

    /** {@code getProgressScaled(70)} from the synced 1/10,000 progress. */
    public int progressScaled(int scale) {
        return (int) ((long) this.data.get(BreedingReactorEntity.DATA_PROGRESS) * scale / 10000L);
    }

    public float progress() { return this.data.get(BreedingReactorEntity.DATA_PROGRESS) / 10000F; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof BreedingReactorEntity breeder ? breeder.stillValid(player)
                : this.container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return original;

        ItemStack stack = slot.getItem();
        original = stack.copy();

        // Original: if(index <= 2) merge into 2..size, else breeding rods into slot 0.
        if (index <= 2) {
            if (!this.moveItemStackTo(stack, 2, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BreedingRodItem) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
