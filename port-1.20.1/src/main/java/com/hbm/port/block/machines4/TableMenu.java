package com.hbm.port.block.machines4;

import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.mods.WeaponModManager;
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

/**
 * Port of {@code ContainerWeaponTable} / {@code ContainerArmorTable}. The weapon half now wires
 * into {@link WeaponModManager}: placing a gun loads its installed upgrades for config 0, mod
 * slots accept only applicable/mutex-free mods and preview-install them live, switching configs
 * commits the current config and loads the next, taking the gun out consumes the applicable mods
 * into its {@code KEY_MOD_LIST_<cfg>} NBT, and closing strips mods and returns both gun and mods.
 */
public class TableMenu extends AbstractContainerMenu {
    public final boolean armor;
    public final int host;
    public final DataSlot config = DataSlot.standalone();
    private final SimpleContainer table;
    private boolean handlingTake;

    public TableMenu(int id, Inventory inventory, boolean armor) {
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
                    if (armor) return ArmorUpgrades.accepts(table.getItem(host), stack, getContainerSlot());
                    ItemStack gun = table.getItem(host);
                    return gun.getItem() instanceof ItemGunBase
                            && WeaponModManager.isApplicable(gun, stack, config.get(), true);
                }
                @Override public void set(ItemStack stack) {
                    super.set(stack);
                    if (!armor) refreshWeaponMods();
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
                if (armor) {
                    for (int i = 0; i < host; i++) table.setItem(i, ArmorUpgrades.read(stack, i));
                } else if (!stack.isEmpty() && stack.getItem() instanceof ItemGunBase) {
                    ItemStack[] mods = WeaponModManager.getUpgradeItems(stack, 0);
                    for (int i = 0; i < host; i++) {
                        table.setItem(i, i < mods.length && mods[i] != null ? mods[i] : ItemStack.EMPTY);
                    }
                }
            }
            @Override public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                if (!armor && !handlingTake && stack.getItem() instanceof ItemGunBase) takeWeapon(stack);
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

    private ItemStack[] modStacks() {
        ItemStack[] mods = new ItemStack[host];
        for (int i = 0; i < host; i++) mods[i] = table.getItem(i);
        return mods;
    }

    private void refreshWeaponMods() {
        ItemStack gun = table.getItem(host);
        if (!(gun.getItem() instanceof ItemGunBase)) return;
        WeaponModManager.install(gun, config.get(), modStacks());
    }

    /** Original {@code onPickupFromSlot}: installs current slots into the gun and consumes applicable mods. */
    private void takeWeapon(ItemStack gun) {
        int cfg = config.get();
        WeaponModManager.install(gun, cfg, modStacks());
        for (int i = 0; i < host; i++) {
            ItemStack mod = table.getItem(i);
            if (WeaponModManager.isApplicable(gun, mod, cfg, false)) table.setItem(i, ItemStack.EMPTY);
        }
        config.set(0);
    }

    @Override public boolean stillValid(Player player) { return true; }

    @Override public boolean clickMenuButton(Player player, int index) {
        ItemStack gunStack = table.getItem(host);
        if (armor || !(gunStack.getItem() instanceof ItemGunBase gun)
                || index < 0 || index >= gun.getConfigCount()) return false;
        int old = config.get();
        WeaponModManager.install(gunStack, old, modStacks());
        for (int i = 0; i < host; i++) {
            ItemStack mod = table.getItem(i);
            if (WeaponModManager.isApplicable(gunStack, mod, old, false)) table.setItem(i, ItemStack.EMPTY);
        }
        config.set(index);
        ItemStack[] mods = WeaponModManager.getUpgradeItems(gunStack, index);
        for (int i = 0; i < Math.min(mods.length, host); i++) {
            table.setItem(i, mods[i] == null ? ItemStack.EMPTY : mods[i]);
        }
        return true;
    }

    private boolean inventoryHasRoomFor(Player player, ItemStack stack) {
        for (ItemStack slot : player.getInventory().items) {
            if (slot.isEmpty()) return true;
            if (ItemStack.isSameItemSameTags(slot, stack) && slot.getCount() < slot.getMaxStackSize()) return true;
        }
        return false;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int inventory = host + 1;
        if (index <= host) {
            if (!armor && index == host && stack.getItem() instanceof ItemGunBase) {
                if (!inventoryHasRoomFor(player, stack)) return ItemStack.EMPTY;
                handlingTake = true;
                try {
                    takeWeapon(stack);
                    if (!moveItemStackTo(stack, inventory, slots.size(), true)) return ItemStack.EMPTY;
                    if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
                    else slot.setChanged();
                    slot.onTake(player, copy);
                } finally {
                    handlingTake = false;
                }
                return copy;
            }
            boolean equipped = armor && index == host && moveItemStackTo(stack, inventory, slots.size(), false);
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
        if (!armor && base.getItem() instanceof ItemGunBase) WeaponModManager.uninstall(base, config.get());
        for (int i = 0; i < host; i++) {
            ItemStack mod = table.removeItemNoUpdate(i);
            if (mod.isEmpty()) continue;
            if (armor) ArmorUpgrades.write(base, i, ItemStack.EMPTY);
            player.drop(mod, false);
        }
        if (!base.isEmpty()) player.drop(base, false);
    }
}
