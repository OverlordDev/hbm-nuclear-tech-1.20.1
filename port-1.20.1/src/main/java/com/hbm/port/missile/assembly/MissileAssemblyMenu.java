package com.hbm.port.missile.assembly;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineMissileAssembly} with the original
 * coordinates: five part slots at 8/26/44/62/80,36 and the take-only output at 152,36, then the
 * player inventory at 8,140 and the hotbar at 8,198.
 */
public class MissileAssemblyMenu extends AbstractContainerMenu {
    private final Container container;
    private final Container view;

    public MissileAssemblyMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MissileAssemblyEntity.SLOT_COUNT));
    }

    public MissileAssemblyMenu(int id, Inventory inventory, Container container) {
        super(MissileAssemblyRegistration.ASSEMBLY_MENU.get(), id);
        checkContainerSize(container, MissileAssemblyEntity.SLOT_COUNT);
        this.container = container;

        addSlot(new Slot(container, MissileAssemblyEntity.SLOT_CHIP, 8, 36));
        addSlot(new Slot(container, MissileAssemblyEntity.SLOT_WARHEAD, 26, 36));
        addSlot(new Slot(container, MissileAssemblyEntity.SLOT_FUSELAGE, 44, 36));
        addSlot(new Slot(container, MissileAssemblyEntity.SLOT_FINS, 62, 36));
        addSlot(new Slot(container, MissileAssemblyEntity.SLOT_THRUSTER, 80, 36));
        addSlot(new TakeOnlySlot(container, MissileAssemblyEntity.SLOT_OUTPUT, 152, 36));

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 140 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 198));
        }

        this.view = new Container() {
            @Override public int getContainerSize() { return MissileAssemblyEntity.SLOT_COUNT; }
            @Override public boolean isEmpty() { return false; }
            @Override public ItemStack getItem(int slot) { return slots.get(slot).getItem(); }
            @Override public ItemStack removeItem(int slot, int count) { return ItemStack.EMPTY; }
            @Override public ItemStack removeItemNoUpdate(int slot) { return ItemStack.EMPTY; }
            @Override public void setItem(int slot, ItemStack stack) { }
            @Override public void setChanged() { }
            @Override public boolean stillValid(Player player) { return true; }
            @Override public void clearContent() { }
        };
    }

    public int chipState() { return MissileAssemblyRules.chipState(view); }
    public int warheadState() { return MissileAssemblyRules.warheadState(view); }
    public int fuselageState() { return MissileAssemblyRules.fuselageState(view); }
    public int stabilityState() { return MissileAssemblyRules.stabilityState(view); }
    public int thrusterState() { return MissileAssemblyRules.thrusterState(view); }
    public boolean canBuild() { return MissileAssemblyRules.canBuild(view); }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /** Original {@code transferStackInSlot}: machine slots 0..5 to the player, everything else to 0..4. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= MissileAssemblyEntity.SLOT_OUTPUT) {
            if (!moveItemStackTo(stack, MissileAssemblyEntity.SLOT_COUNT, slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (!moveItemStackTo(stack, 0, MissileAssemblyEntity.SLOT_OUTPUT, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Original {@code AuxButtonPacket} button 0: build the missile. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && container instanceof MissileAssemblyEntity entity) entity.construct();
        return true;
    }

    /** Original {@code SlotTakeOnly}. */
    private static class TakeOnlySlot extends Slot {
        TakeOnlySlot(Container container, int slot, int x, int y) { super(container, slot, x, y); }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
    }
}
