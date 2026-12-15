package com.hbm.port.block.machines4;

import com.hbm.port.weapon.ItemGunBase;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

final class TableMenu extends AbstractContainerMenu {
    final boolean armor;
    final int host;
    final DataSlot config = DataSlot.standalone();
    private final SimpleContainer table;

    TableMenu(int id, Inventory inventory, boolean armor) {
        super((armor ? Machines4Registration.ARMOR_MENU : Machines4Registration.WEAPON_MENU).get(), id);
        this.armor = armor;
        host = armor ? 9 : 7;
        table = new SimpleContainer(host + 1);
        addDataSlot(config);
        int[] x = {48, 84, 120, 156, 156, 120, 84, 48, 30};
        int[] y = {27, 27, 27, 45, 81, 99, 99, 99, 63};
        for (int i = 0; i < host; i++) {
            addSlot(new Slot(table, i, armor ? x[i] : 44 + 18 * i, armor ? y[i] : 108) {
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    // No weapon_mod_* items are registered in this port.
                    return armor && ArmorUpgrades.accepts(table.getItem(host), stack, getContainerSlot());
                }
                @Override public void setChanged() {
                    super.setChanged();
                    if (armor && !table.getItem(host).isEmpty()) ArmorUpgrades.write(table.getItem(host), getContainerSlot(), getItem());
                }
            });
        }
        addSlot(new Slot(table, host, armor ? 66 : 8, armor ? 63 : 108) {
            @Override public int getMaxStackSize() { return 1; }
            @Override public boolean mayPlace(ItemStack stack) {
                return armor ? stack.getItem() instanceof ArmorItem : !hasItem() && stack.getItem() instanceof ItemGunBase;
            }
            @Override public void set(ItemStack stack) {
                super.set(stack);
                config.set(0);
                if (armor) for (int i = 0; i < host; i++) table.setItem(i, ArmorUpgrades.read(stack, i));
            }
            @Override public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                if (!hasItem()) set(ItemStack.EMPTY);
            }
        });
        if (armor) for (int i = 0; i < 4; i++) {
            EquipmentSlot equipment = EquipmentSlot.byTypeAndIndex(EquipmentSlot.Type.ARMOR, 3 - i);
            addSlot(new Slot(inventory, 39 - i, 5, 36 + i * 18) {
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) { return stack.canEquip(equipment, inventory.player); }
                @Override public boolean mayPickup(Player player) { return player.isCreative() || !EnchantmentHelper.hasBindingCurse(getItem()); }
            });
        }
        for (int i = 0; i < 36; i++) {
            int row = i < 27 ? 18 * (i / 9) : 58;
            addSlot(new Slot(inventory, (i + 9) % 36, (armor ? 30 : 8) + 18 * (i % 9), (armor ? 140 : 158) + row));
        }
    }

    @Override public boolean stillValid(Player player) { return true; }

    @Override public boolean clickMenuButton(Player player, int index) {
        if (armor || !(table.getItem(host).getItem() instanceof ItemGunBase gun) || index < 0 || index >= gun.getConfigCount()) return false;
        config.set(index);
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int inventory = armor ? 14 : 8;
        if (index <= host) {
            boolean equipped = armor && index == host && moveItemStackTo(stack, host + 1, inventory, false);
            if (!equipped && !moveItemStackTo(stack, inventory, slots.size(), true)) return ItemStack.EMPTY;
        } else if (getSlot(host).mayPlace(stack)) {
            if (!moveItemStackTo(stack, host, host + 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, host, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, copy);
        return copy;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide) return;
        ItemStack base = table.removeItemNoUpdate(host);
        for (int i = 0; i < host; i++) {
            ItemStack mod = table.removeItemNoUpdate(i);
            if (mod.isEmpty()) continue;
            if (armor) ArmorUpgrades.write(base, i, ItemStack.EMPTY);
            player.drop(mod, false);
        }
        if (!base.isEmpty()) player.drop(base, false);
    }
}
