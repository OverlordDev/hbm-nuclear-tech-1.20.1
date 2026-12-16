package com.hbm.port.machine.ironfurnace;

import com.hbm.port.machine.assembly.MachineUpgradeItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class IronFurnaceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public IronFurnaceMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(5), new SimpleContainerData(4)); }

    public IronFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(IronFurnaceRegistration.IRON_FURNACE_MENU.get(), id);
        checkContainerSize(container, 5);
        checkContainerDataCount(data, 4);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, IronFurnaceEntity.SLOT_INPUT, 53, 17));
        addSlot(new Slot(container, IronFurnaceEntity.SLOT_FUEL_A, 53, 53));
        addSlot(new Slot(container, IronFurnaceEntity.SLOT_FUEL_B, 71, 53));
        addSlot(new FurnaceResultSlot(inventory.player, container, IronFurnaceEntity.SLOT_OUTPUT, 125, 35) {
            @Override public void onTake(Player player, ItemStack stack) {
                if (container instanceof IronFurnaceEntity furnace) furnace.awardExperience(player);
                super.onTake(player, stack);
            }
        });
        // SlotUpgrade of the original only accepts ItemMachineUpgrade.
        addSlot(new Slot(container, IronFurnaceEntity.SLOT_UPGRADE, 17, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    public int burnTime() { return data.get(0); }
    public int maxBurnTime() { return data.get(1); }
    public int progress() { return data.get(2); }
    public int processingTime() { return data.get(3); }

    /** Burn time bonus tooltip of the original GUIFurnaceIron (shown over the empty fuel slots). */
    public List<Component> fuelBonuses() { return IronFurnaceEntity.fuelBonuses(); }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /** Same ranges as ContainerFurnaceIron.transferStackInSlot: machine slots out, then machine slots in. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 5) {
            if (!moveItemStackTo(stack, 5, slots.size(), true)) return ItemStack.EMPTY;
            if (index == IronFurnaceEntity.SLOT_OUTPUT) slot.onQuickCraft(stack, original);
        } else if (!moveItemStackTo(stack, 0, 5, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
