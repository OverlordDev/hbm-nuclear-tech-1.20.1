package com.hbm.port.block.power3;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.item.lock.IMuffled;
import com.hbm.port.tileport.MachinePorts;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared base of the charger station and the tesla coil. Both originals run
 * {@code setupPowerPorts(getPorts())} + {@code updateAllPorts()} + {@code receivePower()} every
 * tick, so the port group lives here and subclasses only supply their port definitions.
 */
abstract class PowerReceiver extends BlockEntity implements IEnergyReceiver, IMuffled, IPortManaged {
    private boolean muffled;
    private boolean tilted;

    /** {@code setupPowerPorts}/{@code updateAllPorts}/{@code receivePower} group. */
    public final MachinePorts ports = new MachinePorts(this);

    PowerReceiver(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    /** The subclass's {@code getPorts()} table. */
    protected abstract PortDef[] tilePorts();

    /** The original per-tick port calls, in order. */
    protected final void tickPorts(ServerLevel level) {
        this.ports.setupPowerPorts(tilePorts());
        this.ports.updateAllPorts(level);
        this.ports.receivePower(level);
    }

    @Override public boolean isLoaded() { return !isRemoved() && level != null; }

    @Override public void onChunkUnloaded() {
        destroyPorts();
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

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
