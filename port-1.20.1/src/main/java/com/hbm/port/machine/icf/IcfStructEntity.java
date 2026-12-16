package com.hbm.port.machine.icf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityICFStruct}: once every 20 ticks the exact component scan of the original
 * runs and, when it matches, the structure block is replaced by the reactor core and the 407
 * invisible parts are filled.
 */
public class IcfStructEntity extends BlockEntity {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public IcfStructEntity(BlockPos pos, BlockState state) {
        super(IcfRegistration.ICF_STRUCT_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IcfStructEntity struct) {
        struct.tick();
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.level.getGameTime() % 20 != 0) return;
        this.tryAssemble();
    }

    /** {@code TileEntityICFStruct.updateEntity}: scan and convert; returns whether it converted. */
    public boolean tryAssemble() {
        if (this.level == null || this.level.isClientSide) return false;
        BlockState state = this.getBlockState();
        if (!state.is(IcfRegistration.ICF_STRUCT_CORE.get())) return false;
        Direction facing = state.getValue(IcfStructBlock.FACING);
        if (!IcfStructureLayout.matchesComponents(this.level, this.worldPosition, facing)) return false;
        IcfReactorBlock.placeCore(this.level, this.worldPosition, facing);
        return true;
    }
}
