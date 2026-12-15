package com.hbm.port.explosion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** {@code DropChanceMutatorStandard}: always returns its fixed chance. */
public class DropChanceMutatorStandard implements IDropChanceMutator {
    private final float chance;

    public DropChanceMutatorStandard(float chance) {
        this.chance = chance;
    }

    @Override
    public float mutateDropChance(ExplosionVNT explosion, BlockState state, BlockPos pos, float chance) {
        return this.chance;
    }
}
