package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKControlManual}. The original power surge is applied in
 * {@link #getMult()} while the rods are being inserted: when the target is below the starting
 * level and the move is not finished, the sine surge is added to the extraction. The color
 * groups of the console GUI are not ported in stage 1 (the console is out of scope).
 */
public class RbmkControlManualEntity extends RbmkControlEntity {
    public double startingLevel;

    public RbmkControlManualEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public boolean isModerated() {
        return this.getBlockState().getBlock() instanceof RbmkControlBlock block && block.moderated;
    }

    @Override
    public void setTarget(double target) {
        this.targetLevel = target;
        this.startingLevel = this.level;
    }

    @Override
    public double getMult() {
        double surge = 0;
        if (this.targetLevel < this.startingLevel && Math.abs(this.level - this.targetLevel) > 0.01D) {
            surge = Math.sin(Math.pow(1D - this.level, 15) * Math.PI) * (this.startingLevel - this.targetLevel)
                    * RBMKDials.getSurgeMod(this.getLevel());
        }
        return this.level + surge;
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("startingLevel", this.startingLevel);
        tag.putDouble("mult", this.getMult());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.startingLevel = tag.getDouble("startingLevel");
    }
}
