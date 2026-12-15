package com.hbm.port.block.pile;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class PileEntity extends BlockEntity {
    BlockPos core;
    Simulation sim;

    PileEntity(BlockPos p, BlockState s) { super(PileRegistration.PART.get(), p, s); }

    Simulation controller() {
        if (sim != null) return sim;
        return core != null && level.hasChunkAt(core) && level.getBlockEntity(core) instanceof PileEntity e ? e.sim : null;
    }

    void tick() {
        if (sim != null) sim.tick();
        else if (core != null && level.hasChunkAt(core) && controller() == null) {
            level.setBlockAndUpdate(worldPosition, PileRegistration.BRICK.get().defaultBlockState());
        }
    }

    @Override protected void saveAdditional(CompoundTag n) {
        super.saveAdditional(n);
        if (sim != null) sim.save(n);
        else if (core != null) {
            n.putInt("cX", core.getX());
            n.putInt("cY", core.getY());
            n.putInt("cZ", core.getZ());
        }
    }

    @Override public void load(CompoundTag n) {
        super.load(n);
        if (n.contains("width")) {
            core = worldPosition;
            sim = new Simulation(this, n);
        } else if (n.contains("cY") && n.getInt("cY") != -999) core = new BlockPos(n.getInt("cX"), n.getInt("cY"), n.getInt("cZ"));
    }
}
