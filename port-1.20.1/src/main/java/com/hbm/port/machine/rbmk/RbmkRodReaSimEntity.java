package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKRodReaSim}: a ReaSim fuel channel scatters its output in eight
 * rays of 45 degrees instead of the four cardinal streams of a normal channel, each carrying
 * {@code 0.75} of the output flux. The first ray starts at a random multiple of 9 degrees, the
 * same {@code rand.nextInt(4) * 9D} rotation as the original.
 */
public class RbmkRodReaSimEntity extends RbmkRodEntity {

    public RbmkRodReaSimEntity(BlockPos pos, BlockState state) {
        super(RbmkStage3Registration.RBMK_ROD_REASIM_ENTITY.get(), pos, state);
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.FUEL_SIM;
    }

    /** {@code TileEntityRBMKRodReaSim.spreadFlux}. */
    @Override
    protected void spreadFlux(double flux, double ratio) {
        if (flux == 0D) return;
        if (!(this.level instanceof ServerLevel server)) return;

        RbmkSimulation simulation = RbmkSimulation.get(server);
        double start = server.random.nextInt(4) * 9D;
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(start + i * 45D);
            simulation.enqueue(new RbmkNeutronStream(this, Math.cos(angle), Math.sin(angle), flux * 0.75D, ratio));
        }
    }
}
