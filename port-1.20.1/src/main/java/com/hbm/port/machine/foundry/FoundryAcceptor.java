package com.hbm.port.machine.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Port of {@code api.hbm.block.ICrucibleAcceptor}. */
public interface FoundryAcceptor {
    boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack);

    /** Returns the material that could not be accepted, or null when everything was accepted. */
    MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack);

    boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack);

    /** Returns the material that could not be accepted, or null when everything was accepted. */
    MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack);
}
