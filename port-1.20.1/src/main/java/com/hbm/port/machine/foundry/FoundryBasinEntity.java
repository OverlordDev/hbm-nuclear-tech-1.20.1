package com.hbm.port.machine.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** {@code TileEntityFoundryBasin}: large (size 1) molds; cannot accept sideways flowing. */
public class FoundryBasinEntity extends FoundryCastingEntity {
    public FoundryBasinEntity(BlockPos pos, BlockState state) {
        super(FoundryRegistration.FOUNDRY_BASIN_ENTITY, pos, state, 2);
    }

    @Override public int getMoldSize() { return ItemMold.LARGE; }

    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return false; }
    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return stack; }
}
