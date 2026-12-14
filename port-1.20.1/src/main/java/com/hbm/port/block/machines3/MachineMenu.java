package com.hbm.port.block.machines3;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class MachineMenu extends AbstractContainerMenu {
    final MachineEntity machine;
    final int size;

    MachineMenu(int id, Inventory player, FriendlyByteBuf buf) {
        this(id, player, (MachineEntity) player.player.level().getBlockEntity(buf.readBlockPos()));
    }

    MachineMenu(int id, Inventory player, MachineEntity m) {
        super(Machines3Registration.MENU.get(), id);
        machine = m;
        size = m.inventory.getContainerSize();
        if (m.mill) {
            slot(0, 152, 91);
            slot(1, 35, 90);
            for (int i = 0; i < 3; i++) slot(i + 2, 8 + i * 18, 27);
            for (int i = 0; i < 3; i++) slot(i + 5, 80 + i * 18, 27);
        } else {
            slot(0, 57, 62);
            for (int i = 0; i < 6; i++) slot(i + 1, 125 + i % 2 * 18, 26 + i / 2 * 18);
        }
        int y = m.mill ? 138 : 132;
        for (int i = 0; i < 27; i++) addSlot(new Slot(player, i + 9, 8 + i % 9 * 18, y + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(player, i, 8 + i * 18, y + 58));
        addDataSlots(new ContainerData() {
            @Override public int getCount() { return 7; }
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> m.recipe == null ? -1 : RockRecipes.ALL.indexOf(m.recipe);
                    case 1 -> m.input.getFill();
                    case 2 -> m.output.getFill();
                    case 3 -> (int) m.power;
                    case 4 -> (int) Math.ceil(m.progress * 70);
                    case 5 -> m.amount;
                    default -> m.metal == null ? -1 : m.metal.id();
                };
            }
            @Override public void set(int i, int value) {
                switch (i) {
                    case 0 -> {
                        m.recipe = value < 0 ? null : RockRecipes.ALL.get(value);
                        if (m.recipe != null) m.recipe.configure(m);
                    }
                    case 1 -> m.input.setFill(value & 65535);
                    case 2 -> m.output.setFill(value & 65535);
                    case 3 -> m.power = value;
                    case 4 -> m.progress = value / 70D;
                    case 5 -> m.amount = value & 65535;
                    case 6 -> m.metal = com.hbm.port.machine.foundry.MoltenMaterials.byId(value);
                }
            }
        });
    }

    private void slot(int index, int x, int y) {
        addSlot(new Slot(machine.inventory, index, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(index, stack); }
        });
    }
    @Override public boolean stillValid(Player player) {
        return !machine.isRemoved() && player.distanceToSqr(machine.core.getCenter()) <= (machine.caster ? 128 : 64);
    }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (!machine.mill || id < 0 || id >= RockRecipes.ALL.size() || !stillValid(player)) return false;
        machine.recipe = RockRecipes.ALL.get(id);
        machine.recipe.configure(machine);
        machine.setChanged();
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (stack.isEmpty() || !(index < size ? moveItemStackTo(stack, size, slots.size(), true) : moveItemStackTo(stack, 0, size, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }
}
