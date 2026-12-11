package com.hbm.port.energy;

import com.hbm.port.api.energy.IEnergyConnector;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityCableBaseNT}. The node is created lazily on
 * the first server tick (or reused if one already exists at this position) and destroyed when the
 * block or the chunk goes away, which invalidates the net and makes the remaining nodes rebuild it
 * on the next nodespace pass, exactly like the original.
 *
 * <p>{@link TileEntityCableSwitch} (the redstone-controlled variant) is not ported because the
 * switch block itself is out of scope for this stage.</p>
 */
public class CableEntity extends BlockEntity implements IEnergyConnector {
    @Nullable private PowerNode node;

    public CableEntity(BlockPos pos, BlockState state) {
        this(EnergyRegistration.RED_CABLE_ENTITY.get(), pos, state);
    }

    protected CableEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CableEntity cable) {
        if (level instanceof ServerLevel serverLevel) cable.tick(serverLevel);
    }

    /** {@code TileEntityCableBaseNT.updateEntity}, server side only. */
    public void tick(ServerLevel level) {
        if (this.node == null || this.node.expired) {
            this.node = UniNodespace.getNode(level, this.worldPosition);
            if (this.node == null || this.node.expired) {
                this.node = createNode();
                UniNodespace.createNode(level, this.node);
            }
        }
    }

    /** {@code IEnergyConductorMK2.createNode()}: all six standard connections. */
    public PowerNode createNode() {
        return new PowerNode(this.worldPosition);
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != null;
    }

    @Nullable
    public PowerNode getNode() {
        return this.node;
    }

    @Override
    public void setRemoved() {
        if (this.level instanceof ServerLevel serverLevel) destroyNode(serverLevel);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (this.level instanceof ServerLevel serverLevel) destroyNode(serverLevel);
        super.onChunkUnloaded();
    }

    private void destroyNode(ServerLevel level) {
        PowerNode current = this.node;
        this.node = null;
        if (current != null) UniNodespace.destroyNode(level, current);
        else UniNodespace.destroyNode(level, this.worldPosition);
    }
}
