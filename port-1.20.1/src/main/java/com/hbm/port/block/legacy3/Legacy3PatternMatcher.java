package com.hbm.port.block.legacy3;

import com.hbm.port.machine.slopperradiolysis.BedrockOreItem;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModulePatternMatcher} for the custom machine template slots. Ore dictionary
 * names are replaced by Forge item tags; the exact/wildcard/tag cycle and NBT keys {@code mode<i>}
 * follow the original.
 */
public class Legacy3PatternMatcher {
    public static final String MODE_EXACT = "exact";
    public static final String MODE_WILDCARD = "wildcard";
    public static final String MODE_BEDROCK = "bedrock";
    public final String[] modes;

    public Legacy3PatternMatcher(int count) {
        this.modes = new String[Math.max(count, 0)];
    }

    public void initPatternSmart(Level world, ItemStack stack, int index) {
        if (world != null && world.isClientSide) return;
        if (index < 0 || index >= this.modes.length) return;
        if (stack == null || stack.isEmpty()) {
            this.modes[index] = null;
            return;
        }
        for (String prefix : new String[]{"ingots/", "blocks/", "dusts/", "nuggets/", "plates/"}) {
            List<String> tags = tagNames(stack);
            for (String tag : tags) {
                if (tag.contains(prefix)) {
                    this.modes[index] = tag;
                    return;
                }
            }
        }
        this.modes[index] = stack.getItem() instanceof BedrockOreItem ? MODE_BEDROCK : MODE_WILDCARD;
    }

    public void nextMode(Level world, ItemStack pattern, int index) {
        if (world != null && world.isClientSide) return;
        if (index < 0 || index >= this.modes.length) return;
        if (pattern == null || pattern.isEmpty()) {
            this.modes[index] = null;
            return;
        }
        String current = this.modes[index];
        if (current == null) {
            this.modes[index] = MODE_EXACT;
        } else if (MODE_EXACT.equals(current)) {
            this.modes[index] = pattern.getItem() instanceof BedrockOreItem ? MODE_BEDROCK : MODE_WILDCARD;
        } else if (MODE_BEDROCK.equals(current)) {
            this.modes[index] = MODE_WILDCARD;
        } else if (MODE_WILDCARD.equals(current)) {
            List<String> tags = tagNames(pattern);
            this.modes[index] = tags.isEmpty() ? MODE_EXACT : tags.get(0);
        } else {
            List<String> tags = tagNames(pattern);
            int pos = tags.indexOf(current);
            this.modes[index] = pos < 0 || pos + 1 >= tags.size() ? MODE_EXACT : tags.get(pos + 1);
        }
    }

    public boolean isValidForFilter(ItemStack filter, int index, ItemStack input) {
        if (filter == null || filter.isEmpty() || input == null || input.isEmpty()) return false;
        if (index < 0 || index >= this.modes.length) return false;
        String mode = this.modes[index];
        if (mode == null) {
            this.modes[index] = mode = MODE_EXACT;
        }
        if (MODE_EXACT.equals(mode)) return ItemStack.isSameItemSameTags(input, filter);
        if (MODE_WILDCARD.equals(mode)) return input.is(filter.getItem());
        if (MODE_BEDROCK.equals(mode)) {
            return input.is(filter.getItem()) && input.getItem() instanceof BedrockOreItem
                    && BedrockOreItem.grade(input) == BedrockOreItem.grade(filter);
        }
        return tagNames(input).contains(mode);
    }

    private static List<String> tagNames(ItemStack stack) {
        List<String> names = new ArrayList<>();
        stack.getTags().forEach(tag -> names.add(tag.location().toString()));
        names.sort(String::compareTo);
        return names;
    }

    public void readFromNBT(CompoundTag nbt) {
        for (int i = 0; i < this.modes.length; i++) {
            this.modes[i] = nbt.contains("mode" + i) ? nbt.getString("mode" + i) : null;
        }
    }

    public void writeToNBT(CompoundTag nbt) {
        for (int i = 0; i < this.modes.length; i++) {
            if (this.modes[i] != null) nbt.putString("mode" + i, this.modes[i]);
        }
    }

    public static String getLabel(@Nullable String mode) {
        if (mode == null) return null;
        if (MODE_EXACT.equals(mode)) return mode;
        if (MODE_WILDCARD.equals(mode)) return mode;
        if (MODE_BEDROCK.equals(mode)) return mode;
        return mode;
    }
}
