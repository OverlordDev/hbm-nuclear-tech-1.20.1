package com.hbm.port.weapon.mods;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Port of {@code com.hbm.util.EnchantmentUtil} for the Fortune enchantment used by the drill's
 * Magnet/Sifter mods: reads and rewrites the vanilla {@code Enchantments} list on the gun stack.
 */
final class WeaponModManagerFortune {
    private static final String TAG_ENCHANTMENTS = "Enchantments";

    private WeaponModManagerFortune() { }

    static int get(ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, stack);
    }

    static void set(ItemStack stack, int level) {
        if (level <= 0 && !stack.hasTag()) return;
        CompoundTag tag = stack.getOrCreateTag();
        ListTag list = tag.getList(TAG_ENCHANTMENTS, Tag.TAG_COMPOUND);
        ResourceLocation fortuneId = BuiltInRegistries.ENCHANTMENT.getKey(Enchantments.BLOCK_FORTUNE);
        for (int i = list.size() - 1; i >= 0; i--) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("id"));
            if (fortuneId != null && fortuneId.equals(id)) list.remove(i);
        }
        if (level > 0 && fortuneId != null) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", fortuneId.toString());
            entry.putShort("lvl", (short) level);
            list.add(entry);
        }
        if (list.isEmpty()) tag.remove(TAG_ENCHANTMENTS);
        else tag.put(TAG_ENCHANTMENTS, list);
    }
}
