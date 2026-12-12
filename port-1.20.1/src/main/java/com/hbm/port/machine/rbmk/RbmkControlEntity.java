package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKControl}: extraction level, target level and the original
 * 0.00277 per-tick movement (about 18 seconds for the full travel), scaled by the control
 * speed dial. {@code level} is the original extraction value: 0 blocks the stream completely,
 * 1 passes it unchanged. The ReaSim power requirement of the original is not ported because
 * only the manual, unpowered control block is in stage 1.
 */
public abstract class RbmkControlEntity extends RbmkColumnEntity {
    public static final double SPEED = 0.00277D;

    public double lastLevel;
    public double level;
    public double targetLevel;

    protected RbmkControlEntity(BlockPos pos, BlockState state) {
        super(RbmkRegistration.RBMK_CONTROL_ENTITY.get(), pos, state);
    }

    @Override
    public void tickColumn() {
        this.lastLevel = this.level;
        if (this.level < this.targetLevel) {
            this.level += SPEED * RBMKDials.getControlSpeed(this.getLevel());
            if (this.level > this.targetLevel) this.level = this.targetLevel;
        }
        if (this.level > this.targetLevel) {
            this.level -= SPEED * RBMKDials.getControlSpeed(this.getLevel());
            if (this.level < this.targetLevel) this.level = this.targetLevel;
        }
        super.tickColumn();
    }

    public void setTarget(double target) {
        this.targetLevel = target;
    }

    public double getMult() {
        return this.level;
    }

    @Override
    public RbmkType getRbmkType() {
        return RbmkType.CONTROL_ROD;
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.CONTROL;
    }

    /** {@code TileEntityRBMKControl.getNBTForConsole}. */
    @Override
    public CompoundTag getNBTForConsole() {
        CompoundTag data = new CompoundTag();
        data.putDouble("level", this.level);
        data.putDouble("targetLevel", this.targetLevel);
        return data;
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("level", this.level);
        tag.putDouble("targetLevel", this.targetLevel);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.level = tag.getDouble("level");
        this.targetLevel = tag.getDouble("targetLevel");
    }
}
