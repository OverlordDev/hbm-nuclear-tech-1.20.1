package com.hbm.port.machine.fusion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Block item of {@code fusion_component}. 1.20.1 has no metadata, so the original item damage
 * (0..3) becomes the stack tag {@value #TAG_VARIANT} plus a matching {@code CustomModelData}
 * value for the item model override. The block state itself carries the variant; the tag is only
 * read when placing, cloning and naming.
 */
public class FusionComponentItem extends BlockItem {
    public static final String TAG_VARIANT = "FusionVariant";

    public FusionComponentItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static int variantOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Mth.clamp(tag.getInt(TAG_VARIANT), 0, 3);
    }

    public static ItemStack createStack(int variant, int count) {
        ItemStack stack = new ItemStack(FusionRegistration.FUSION_COMPONENT_ITEM.get(), count);
        if (variant > 0) {
            stack.getOrCreateTag().putInt(TAG_VARIANT, variant);
            stack.getOrCreateTag().putInt("CustomModelData", variant);
        }
        return stack;
    }

    /** {@code BlockToolConversion.getUnlocalizedName}: the variant suffix before {@code .name}. */
    @Override
    public String getDescriptionId(ItemStack stack) {
        int variant = variantOf(stack);
        if (variant <= 0 || variant > FusionComponentBlock.SUFFIXES.length) return super.getDescriptionId(stack);
        return super.getDescriptionId(stack) + FusionComponentBlock.SUFFIXES[variant - 1];
    }
}
