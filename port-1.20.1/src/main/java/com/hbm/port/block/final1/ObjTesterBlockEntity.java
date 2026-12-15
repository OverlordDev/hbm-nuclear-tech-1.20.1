package com.hbm.port.block.final1;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Port of {@code TileEntityObjTester}: no data, infinite render bounding box. */
public class ObjTesterBlockEntity extends BlockEntity {
    public ObjTesterBlockEntity(BlockPos pos, BlockState state) {
        super(Final1Registration.OBJ_ENTITY.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return BlockEntity.INFINITE_EXTENT_AABB;
    }
}
