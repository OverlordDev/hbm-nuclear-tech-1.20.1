package com.hbm.port.material.tool.special;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.IRepairable}: the damage/repair contract the blowtorch and the
 * acetylene welding torch use on a block.
 *
 * <p>The original interface lived on the multiblock tile entity and its helpers resolved the core
 * from a dummy part. The port receives the queried position and state directly, so a plain block,
 * a block entity or a multiblock part can all implement it. {@code List<AStack>} became
 * {@code List<ItemStack>} because the port has no ore-dictionary stack type; the stack count is the
 * required amount and matching uses {@link ItemStack#isSameItemSameTags}. The repair itself is
 * binary in the original ({@code isDamaged} is one boolean, e.g. {@code hasExploded}); there is no
 * partial damage value to restore.</p>
 */
public interface ISpecialRepairable {
    boolean isDamaged(Level world, BlockPos pos, BlockState state);

    List<ItemStack> getRepairMaterials(Level world, BlockPos pos, BlockState state);

    void repair(Level world, BlockPos pos, BlockState state, Player player);
}
