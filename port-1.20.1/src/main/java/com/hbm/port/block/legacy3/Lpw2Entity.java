package com.hbm.port.block.legacy3;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntityMachineLPW2}: the original core tile entity has no logic or saved data. */
public class Lpw2Entity extends BlockEntity {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 10, worldPosition.getY(), worldPosition.getZ() - 10,
                worldPosition.getX() + 11, worldPosition.getY() + 7, worldPosition.getZ() + 11);
    }

    public Lpw2Entity(BlockPos pos, BlockState state) {
        super(Legacy3Registration.LPW2_ENTITY.get(), pos, state);
    }
}
