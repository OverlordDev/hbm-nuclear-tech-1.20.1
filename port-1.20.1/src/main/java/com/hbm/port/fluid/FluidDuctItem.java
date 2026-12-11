package com.hbm.port.fluid;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.items.machine.ItemFluidDuct}: the typed duct item.
 *
 * <p>1.7.10 encoded the fluid in the item damage value. 1.20.1 items no longer carry behaviour
 * metadata, so the fluid id lives in the stack's {@code CompoundTag} under {@code Fluid}. The
 * value is the {@link HbmFluid#getId()} of the internal registry, not a Forge fluid id. Placement
 * hands the type to the duct's block entity in
 * {@link #updateCustomBlockEntityTag(BlockPos, Level, Player, ItemStack, BlockState)}.</p>
 *
 * <p>Stage 1 has no crafting recipe for this item; it is only reachable from the creative tab and
 * from tests, exactly as documented in {@code merge/fluid/NOTES.md}.</p>
 */
public class FluidDuctItem extends BlockItem {
    public static final String NBT_FLUID = "Fluid";

    public FluidDuctItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static ItemStack create(HbmFluid fluid) {
        ItemStack stack = new ItemStack(FluidRegistration.FLUID_DUCT_ITEM.get());
        setFluid(stack, fluid);
        return stack;
    }

    public static HbmFluid getFluid(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(NBT_FLUID) ? HbmFluids.fromId(tag.getInt(NBT_FLUID)) : HbmFluids.NONE;
    }

    public static void setFluid(ItemStack stack, HbmFluid fluid) {
        stack.getOrCreateTag().putInt(NBT_FLUID, fluid.getId());
    }

    /** Called by {@code BlockItem.place} after the block entity exists. */
    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player, ItemStack stack, BlockState state) {
        if (level.getBlockEntity(pos) instanceof FluidDuctEntity duct) duct.setFluidType(getFluid(stack));
        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }
}
