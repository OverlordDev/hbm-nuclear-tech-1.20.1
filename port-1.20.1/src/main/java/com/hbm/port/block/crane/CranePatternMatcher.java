package com.hbm.port.block.crane;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.module.ModulePatternMatcher} for the cranes.
 *
 * <p>The original stored ore-dictionary key names; the port stores the item tag id
 * ({@code forge:ingots/steel}) in the very same mode strings, because the port has no ore dictionary
 * and every original ore entry is a tag here. The modes are:</p>
 * <ul>
 *   <li>{@code exact} - item and damage match, NBT ignored ({@code isItemEqual});</li>
 *   <li>{@code wildcard} - item only;</li>
 *   <li>any other string - the item carries that tag.</li>
 * </ul>
 *
 * <p>NBT keys, the four-state cycle and {@code isValidForFilter}'s null-to-exact side effect are the
 * original {@code readFromNBT}/{@code writeToNBT}/{@code nextMode}/{@code isValidForFilter}.
 * {@code initPatternStandard} and {@code initPatternSmart} keep their roles; {@code smart} tries the
 * original prefix order ingot, block, dust, nugget, plate against the tag paths.</p>
 */
public final class CranePatternMatcher {
    public static final String MODE_EXACT = "exact";
    public static final String MODE_WILDCARD = "wildcard";
    private static final String[] SMART_PREFIXES = {"ingots/", "storage_blocks/", "dusts/", "nuggets/", "plates/"};

    private final String[] modes;

    public CranePatternMatcher(int count) {
        this.modes = new String[count];
    }

    public String[] modes() { return this.modes; }

    public String mode(int index) { return this.modes[index]; }

    public void initPatternStandard(ItemStack stack, int index) {
        this.modes[index] = stack.isEmpty() ? null : MODE_WILDCARD;
    }

    public void initPatternSmart(ItemStack stack, int index) {
        if (stack.isEmpty()) { this.modes[index] = null; return; }
        List<String> tags = tagNames(stack);
        for (String prefix : SMART_PREFIXES) {
            for (String tag : tags) {
                if (tagPath(tag).startsWith(prefix)) { this.modes[index] = tag; return; }
            }
        }
        this.modes[index] = MODE_WILDCARD;
    }

    /** {@code nextMode}: null -> exact -> wildcard -> first tag -> ... -> exact. */
    public void nextMode(ItemStack pattern, int index) {
        if (pattern.isEmpty()) { this.modes[index] = null; return; }
        String mode = this.modes[index];
        if (mode == null) {
            this.modes[index] = MODE_EXACT;
        } else if (MODE_EXACT.equals(mode)) {
            this.modes[index] = MODE_WILDCARD;
        } else if (MODE_WILDCARD.equals(mode)) {
            List<String> tags = tagNames(pattern);
            this.modes[index] = tags.isEmpty() ? MODE_EXACT : tags.get(0);
        } else {
            List<String> tags = tagNames(pattern);
            int position = tags.indexOf(mode);
            if (tags.size() < 2 || position < 0 || position == tags.size() - 1) {
                this.modes[index] = MODE_EXACT;
            } else {
                this.modes[index] = tags.get(position + 1);
            }
        }
    }

    public boolean isValidForFilter(ItemStack filter, int index, ItemStack input) {
        String mode = this.modes[index];
        if (mode == null) this.modes[index] = mode = MODE_EXACT;
        if (input.isEmpty() || filter.isEmpty()) return false;
        if (MODE_EXACT.equals(mode)) {
            return input.getItem() == filter.getItem() && input.getDamageValue() == filter.getDamageValue();
        }
        if (MODE_WILDCARD.equals(mode)) return input.getItem() == filter.getItem();
        TagKey<Item> key = TagKey.create(net.minecraft.core.registries.Registries.ITEM, new ResourceLocation(mode));
        return input.is(key);
    }

    public static List<String> tagNames(ItemStack stack) {
        List<String> names = new ArrayList<>(stack.getTags().map(tag -> tag.location().toString()).toList());
        names.sort(String::compareTo);
        return names;
    }

    private static String tagPath(String tag) {
        int colon = tag.indexOf(':');
        return colon < 0 ? tag : tag.substring(colon + 1);
    }

    public void readFromNBT(CompoundTag tag) {
        for (int i = 0; i < this.modes.length; i++) {
            this.modes[i] = tag.contains("mode" + i) ? tag.getString("mode" + i) : null;
        }
    }

    public void writeToNBT(CompoundTag tag) {
        for (int i = 0; i < this.modes.length; i++) {
            if (this.modes[i] != null) tag.putString("mode" + i, this.modes[i]);
        }
    }

    /** The original English tooltip labels. */
    public static String label(String mode) {
        if (mode == null) return "";
        return switch (mode) {
            case MODE_EXACT -> "Item and meta match";
            case MODE_WILDCARD -> "Item matches";
            default -> "Ore dict key matches: " + mode;
        };
    }
}
