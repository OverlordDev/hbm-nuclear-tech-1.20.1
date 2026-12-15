package com.hbm.port.block.power3;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.item.lock.IMuffled;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

abstract class PowerReceiver extends BlockEntity implements IEnergyReceiver, IMuffled {
    private boolean muffled;
    private boolean tilted;

    PowerReceiver(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    @Override public boolean isLoaded() { return !isRemoved() && level != null; }

    @Override public boolean isMuffled() { return muffled; }

    @Override public void setMuffled(boolean muffled) {
        this.muffled = muffled;
        setChanged();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        muffled = tag.getBoolean("muffled");
        tilted = tag.getBoolean("tilted");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("muffled", muffled);
        tag.putBoolean("tilted", tilted);
    }
}
