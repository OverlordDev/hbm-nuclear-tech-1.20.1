package com.hbm.port.machine.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFusionCollector}.
 *
 * <p>The collector has no inventory, no tanks and no tick logic of its own: every tick it
 * subscribes itself as a plasma receiver of the node behind its block, and the torus counts it with
 * {@link FusionTorusEntity.IFusionCollectorBonus} to add the original 0.5 bonus speed per collector
 * and port. The original registration in {@code plasmaNode.net.addReceiver(this)} did not require
 * {@code IFusionPowerReceiver} either, which is why the collector is not one.</p>
 */
public class FusionCollectorEntity extends BlockEntity implements FusionTorusEntity.IFusionCollectorBonus {
    public FusionCollectorEntity(BlockPos pos, BlockState state) {
        super(FusionStage2Registration.FUSION_COLLECTOR_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionCollectorEntity collector) {
        collector.tick();
    }

    /** {@code TileEntityFusionCollector.updateEntity}, server side. */
    public void tick() {
        if (!(this.level instanceof ServerLevel server)) return;
        BlockPos node = FusionMachineBlock.rearNode(this.worldPosition, this.getBlockState());
        FusionNodes.addReceiver(server, FusionNodes.Kind.PLASMA, node, this);
    }
}
