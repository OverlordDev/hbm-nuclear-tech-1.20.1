package com.hbm.port.block.legacy3;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Original {@code TileEntityMachineBase} inventory list: key {@code items}, byte tag {@code slot}. */
final class Legacy3Nbt {
    private Legacy3Nbt() { }

    static void loadItems(CompoundTag nbt, NonNullList<ItemStack> items) {
        ListTag list = nbt.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot") & 255;
            if (slot >= 0 && slot < items.size()) items.set(slot, ItemStack.of(entry));
        }
    }

    static void saveItems(CompoundTag nbt, NonNullList<ItemStack> items) {
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putByte("slot", (byte) i);
            list.add(entry);
        }
        nbt.put("items", list);
    }
}
