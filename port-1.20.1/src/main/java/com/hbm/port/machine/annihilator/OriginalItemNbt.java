package com.hbm.port.machine.annihilator;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * The 1.7.10 inventory NBT shape used by both machines: a {@code items} list of compounds, each with
 * a {@code slot} byte and the item written by {@code ItemStack.writeToNBT}. 1.20.1's
 * {@code ContainerHelper} uses {@code Items} instead, so the original keys are written manually.
 */
final class OriginalItemNbt {
    private OriginalItemNbt() { }

    static void write(CompoundTag tag, NonNullList<ItemStack> items) {
        ListTag list = new ListTag();
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) slot);
            stack.save(entry);
            list.add(entry);
        }
        tag.put("items", list);
    }

    static void read(CompoundTag tag, NonNullList<ItemStack> items) {
        items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot") & 255;
            if (slot >= 0 && slot < items.size()) items.set(slot, ItemStack.of(entry));
        }
    }
}
