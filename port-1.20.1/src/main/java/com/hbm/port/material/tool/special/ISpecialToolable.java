package com.hbm.port.material.tool.special;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Port of {@code api.hbm.block.IToolable}: a block that reacts to one of the HBM specialty tools.
 *
 * <p>1.7.10 called {@code onScrew(world, player, x, y, z, side, fX, fY, fZ, tool)} from
 * {@code ItemTooling.onItemUse} and {@code ItemBlowtorch.onItemUse}. The port keeps the same
 * arguments in 1.20.1 types: {@link BlockPos}, {@link Direction} and the three hit fractions
 * (0..1 inside the clicked block). The return value means "the action was performed", which is what
 * makes the tool wear one durability point / spend its gas.</p>
 */
public interface ISpecialToolable {
    boolean onToolUse(Level world, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, SpecialToolType tool);
}
