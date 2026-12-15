package com.hbm.port.block.wands;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Original {@code BlockWandStructure.getUnlocalizedName}: metadata 0 save, 1 load. */
public class WandStructureItem extends BlockItem {
    WandStructureItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static boolean isLoad(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return false;
        CompoundTag state = tag.getCompound("BlockStateTag");
        return state.contains("load") && ("true".equalsIgnoreCase(state.getString("load")) || state.getBoolean("load"));
    }

    public static ItemStack stack(boolean load) {
        ItemStack stack = new ItemStack(WandsRegistration.WAND_STRUCTURE_ITEM.get());
        if (load) {
            CompoundTag state = new CompoundTag();
            state.putString("load", "true");
            stack.getOrCreateTag().put("BlockStateTag", state);
        }
        return stack;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return isLoad(stack) ? "block.hbm.wand_structure.load" : "block.hbm.wand_structure.save";
    }

    @Override
    public String getDescriptionId() {
        return "block.hbm.wand_structure.save";
    }
}
