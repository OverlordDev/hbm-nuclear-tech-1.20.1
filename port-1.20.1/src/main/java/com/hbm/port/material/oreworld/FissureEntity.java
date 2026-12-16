package com.hbm.port.material.oreworld;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardSender;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockFissure.TileEntityFissure} ({@code tileentity_fissure} in the original
 * mappings): one 1,000 mB LAVA tank refilled to 1,000 every tick and offered to the port's
 * {@code TilePortShapes.around} port group. The original {@code updateEntity} ran
 * {@code setupFluidPorts(getPorts())}, {@code updatePortFIFO()} and {@code lava.setFill(1_000)}
 * every server tick; the tank is not saved in NBT (the original has no write/read NBT).
 */
public class FissureEntity extends BlockEntity implements IFluidStandardSender {
    public static final int TANK_CAPACITY = 1_000;
    public final HbmFluidTank lava = new HbmFluidTank(HbmFluids.LAVA, TANK_CAPACITY);
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] cachedPorts;

    public FissureEntity(BlockPos pos, BlockState state) {
        super(OreWorldRegistration.FISSURE_ENTITY.get(), pos, state);
    }

    /** {@code getPorts}: {@code TilePortShapes.around(x, y, z)}, cached. */
    public PortDef[] getPorts() {
        if (this.cachedPorts == null) this.cachedPorts = TilePortShapes.around(this.worldPosition);
        return this.cachedPorts;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FissureEntity entity) {
        entity.tick();
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.level instanceof ServerLevel server) {
            this.ports.setupFluidPorts(this.getPorts());
            this.ports.updatePortFIFO(server);
        }
        this.lava.setFill(TANK_CAPACITY);
    }

    @Override
    public HbmFluidTank[] getAllTanks() {
        return new HbmFluidTank[]{this.lava};
    }

    @Override
    public HbmFluidTank[] getSendingTanks() {
        return new HbmFluidTank[]{this.lava};
    }

    @Override
    public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && type == HbmFluids.LAVA;
    }
}
