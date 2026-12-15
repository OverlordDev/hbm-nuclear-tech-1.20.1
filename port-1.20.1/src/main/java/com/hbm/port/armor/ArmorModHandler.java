package com.hbm.port.armor;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.handler.ArmorModHandler}: armor mods are stored as full item stacks in
 * the {@code ntm_armor_mods} compound of the armor piece, one per slot key {@code mod_slot_<n>}.
 * Slot indices and the modifier UUIDs are the original ones.
 */
public final class ArmorModHandler {
    public static final int helmet_only = 0;
    public static final int plate_only = 1;
    public static final int legs_only = 2;
    public static final int boots_only = 3;
    public static final int servos = 4;
    public static final int cladding = 5;
    public static final int kevlar = 6;
    public static final int extra = 7;
    public static final int battery = 8;

    public static final int MOD_SLOTS = 9;

    public static final UUID[] UUIDs = {
            UUID.fromString("8d6e5c77-133e-4056-9c80-a9e42a1a0b65"),
            UUID.fromString("b1b7ee0e-1d14-4400-8037-f7f2e02f21ca"),
            UUID.fromString("30b50d2a-4858-4e5b-88d4-3e3612224238"),
            UUID.fromString("426ee0d0-7587-4697-aaef-4772ab202e78")};
    public static final UUID[] fixedUUIDs = {
            UUID.fromString("e572caf4-3e65-4152-bc79-c4d4048cbd29"),
            UUID.fromString("bed30902-8a6a-4769-9f65-2a9b67469fff"),
            UUID.fromString("baebf7b3-1eda-4a14-b233-068e2493e9a2"),
            UUID.fromString("28016c1b-d992-4324-9409-a9f9f0ffb85c")};

    public static final String MOD_COMPOUND_KEY = "ntm_armor_mods";
    public static final String MOD_SLOT_KEY = "mod_slot_";

    private ArmorModHandler() { }

    /** Whether the mod may be applied to this armor piece (original applicability rule). */
    public static boolean isApplicable(ItemStack armor, ItemStack mod) {
        if (armor == null || armor.isEmpty() || mod == null || mod.isEmpty()) return false;
        if (!(armor.getItem() instanceof ArmorItem armorItem)) return false;
        if (!(mod.getItem() instanceof ArmorModItem aMod)) return false;
        return switch (armorItem.getType()) {
            case HELMET -> aMod.helmet;
            case CHESTPLATE -> aMod.chestplate;
            case LEGGINGS -> aMod.leggings;
            case BOOTS -> aMod.boots;
        };
    }

    /** Stores the mod stack in its slot, overriding any mod already there. */
    public static void applyMod(ItemStack armor, ItemStack mod) {
        CompoundTag nbt = armor.getOrCreateTag();
        CompoundTag mods = nbt.getCompound(MOD_COMPOUND_KEY);
        int slot = ((ArmorModItem) mod.getItem()).type;
        CompoundTag cmp = new CompoundTag();
        mod.save(cmp);
        mods.put(MOD_SLOT_KEY + slot, cmp);
        nbt.put(MOD_COMPOUND_KEY, mods);
    }

    public static void removeMod(ItemStack armor, int slot) {
        if (armor == null || armor.isEmpty()) return;
        CompoundTag nbt = armor.getOrCreateTag();
        CompoundTag mods = nbt.getCompound(MOD_COMPOUND_KEY);
        mods.remove(MOD_SLOT_KEY + slot);
        if (mods.isEmpty()) clearMods(armor);
        else nbt.put(MOD_COMPOUND_KEY, mods);
    }

    public static void clearMods(ItemStack armor) {
        if (armor == null || !armor.hasTag()) return;
        armor.getTag().remove(MOD_COMPOUND_KEY);
    }

    public static boolean hasMods(ItemStack armor) {
        return armor != null && !armor.isEmpty() && armor.hasTag()
                && armor.getTag().contains(MOD_COMPOUND_KEY);
    }

    /** All mods by slot; entries that no longer load are cleaned out, as in the original. */
    public static ItemStack[] pryMods(ItemStack armor) {
        ItemStack[] slots = new ItemStack[MOD_SLOTS];
        if (!hasMods(armor)) return slots;
        CompoundTag mods = armor.getTag().getCompound(MOD_COMPOUND_KEY);
        for (int i = 0; i < MOD_SLOTS; i++) {
            ItemStack stack = ItemStack.of(mods.getCompound(MOD_SLOT_KEY + i));
            if (!stack.isEmpty()) slots[i] = stack;
            else removeMod(armor, i);
        }
        return slots;
    }

    public static ItemStack pryMod(ItemStack armor, int slot) {
        if (!hasMods(armor)) return null;
        CompoundTag mods = armor.getTag().getCompound(MOD_COMPOUND_KEY);
        ItemStack stack = ItemStack.of(mods.getCompound(MOD_SLOT_KEY + slot));
        if (!stack.isEmpty()) return stack;
        removeMod(armor, slot);
        return null;
    }
}
