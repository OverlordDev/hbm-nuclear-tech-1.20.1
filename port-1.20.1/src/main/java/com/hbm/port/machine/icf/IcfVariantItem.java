package com.hbm.port.machine.icf;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * The item form of the two metadata blocks of this slice. 1.7.10 used one item id with metadata;
 * 1.20.1 uses one block state property, so the item carries the state in the vanilla
 * {@code BlockStateTag} NBT and this item only adds the variant-specific name.
 *
 * <p>The inventory icon is the base variant model because 1.20.1 item models cannot select on a
 * block state tag. Placed blocks and dropped items keep the exact variant; only the icon of the
 * non-zero variants is shared. Documented in the slice notes.</p>
 */
public class IcfVariantItem extends BlockItem {
    private final String[] names;

    public IcfVariantItem(Block block, Properties properties, String... names) {
        super(block, properties);
        this.names = names;
    }

    /** {@code BlockEnumMulti.getSubItems}: one creative stack per original metadata value. */
    public static ItemStack stack(Item item, int variant) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTagElement("BlockStateTag").putInt("variant", variant);
        return stack;
    }

    public static int variant(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return 0;
        CompoundTag state = tag.getCompound("BlockStateTag");
        if (!state.contains("variant")) return 0;
        try {
            return Integer.parseInt(state.get("variant").getAsString());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.descriptionId(stack));
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return this.descriptionId(stack);
    }

    private String descriptionId(ItemStack stack) {
        String base = this.getDescriptionId();
        int variant = variant(stack);
        if (variant <= 0 && this.names.length > 0 && this.names[0] != null) {
            return base + "." + this.names[0];
        }
        if (variant >= 0 && variant < this.names.length && this.names[variant] != null) {
            return base + "." + this.names[variant];
        }
        return base;
    }
}
