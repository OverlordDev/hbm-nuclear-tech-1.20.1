package com.hbm.port.machine.ammopress;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModulePatternMatcher} for the autocrafter's nine template slots.
 *
 * <p>The original stores an ore-dictionary key as the mode string; 1.20.1 has no ore dictionary, so
 * the mode stores the equivalent Forge item tag ({@code forge:ingots/lead}). Exact and wildcard
 * keep the original names and semantics: an item id comparison. Because 1.7.10 metadata variants are
 * separate item ids in this port, the two modes are equivalent for the items the port registers;
 * both are kept so the right-click cycle and its labels stay original.</p>
 */
public final class AutocrafterPattern {
    public static final String MODE_EXACT = "exact";
    public static final String MODE_WILDCARD = "wildcard";
    private static final String[] TAG_PREFIXES = {"ingots/", "blocks/", "dusts/", "nuggets/", "plates/"};

    private final String[] modes;

    public AutocrafterPattern(int count) { this.modes = new String[count]; }

    public String mode(int index) { return index < 0 || index >= modes.length ? null : modes[index]; }

    public void initPatternSmart(Level level, ItemStack stack, int index) {
        if (level != null && level.isClientSide) return;
        if (index < 0 || index >= modes.length) return;
        if (stack.isEmpty()) {
            modes[index] = null;
            return;
        }
        List<String> tags = tags(stack);
        for (String prefix : TAG_PREFIXES) {
            for (String tag : tags) {
                if (tag.substring(tag.indexOf(':') + 1).startsWith(prefix)) {
                    modes[index] = tag;
                    return;
                }
            }
        }
        modes[index] = stack.isDamageableItem() || stack.hasTag() ? MODE_EXACT : MODE_WILDCARD;
    }

    public void nextMode(ItemStack pattern, int index) {
        if (index < 0 || index >= modes.length) return;
        if (pattern.isEmpty()) {
            modes[index] = null;
            return;
        }
        String mode = modes[index];
        List<String> tags = tags(pattern);
        if (mode == null) {
            modes[index] = MODE_EXACT;
        } else if (MODE_EXACT.equals(mode)) {
            modes[index] = MODE_WILDCARD;
        } else if (MODE_WILDCARD.equals(mode)) {
            modes[index] = tags.isEmpty() ? MODE_EXACT : tags.get(0);
        } else {
            int next = tags.indexOf(mode) + 1;
            modes[index] = next <= 0 || next >= tags.size() ? MODE_EXACT : tags.get(next);
        }
    }

    public boolean isValidForFilter(ItemStack filter, int index, ItemStack input) {
        if (filter.isEmpty() || input.isEmpty() || index < 0 || index >= modes.length) return false;
        String mode = modes[index];
        if (mode == null) modes[index] = mode = MODE_EXACT;
        if (MODE_EXACT.equals(mode) || MODE_WILDCARD.equals(mode)) return input.is(filter.getItem());
        TagKey<Item> tag = tag(mode);
        return tag != null && input.is(tag);
    }

    public void read(CompoundTag tag) {
        for (int i = 0; i < modes.length; i++) modes[i] = tag.contains("mode" + i) ? tag.getString("mode" + i) : null;
    }

    public void write(CompoundTag tag) {
        for (int i = 0; i < modes.length; i++) if (modes[i] != null) tag.putString("mode" + i, modes[i]);
    }

    public static String getLabel(String mode) {
        if (mode == null) return "";
        return switch (mode) {
            case MODE_EXACT -> "Item and meta match";
            case MODE_WILDCARD -> "Item matches";
            default -> "Ore dict key matches: " + mode;
        };
    }

    private static TagKey<Item> tag(String id) {
        try {
            return TagKey.create(Registries.ITEM, new ResourceLocation(id));
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static List<String> tags(ItemStack stack) {
        List<String> tags = new ArrayList<>();
        for (TagKey<Item> tag : stack.getTags().toList()) tags.add(tag.location().toString());
        Collections.sort(tags);
        return tags;
    }
}
