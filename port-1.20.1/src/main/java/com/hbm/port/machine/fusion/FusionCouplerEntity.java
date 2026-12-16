package com.hbm.port.machine.fusion;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFusionCoupler}.
 *
 * <p>The coupler joins a plasma net to a klystron net: the klystron node on one lateral side is
 * subscribed as a provider, the plasma node on the other side as a receiver, and every plasma
 * packet the coupler receives is added to the first loaded {@link FusionTorusEntity} of the
 * klystron net as klystron energy. That is the original loop over
 * {@code klystronNode.net.receiverEntries} with its {@code instanceof TileEntityFusionTorus} test,
 * {@code isLoaded}/{@code isInvalid} guard and {@code break}. The two node cells are one block to
 * each side at {@code y + 2}, the collapsed form of the original {@code +rot} and {@code -rot}
 * offsets; see {@link FusionMachineBlock#lateralNode}.</p>
 */
public class FusionCouplerEntity extends BlockEntity implements IFusionPowerReceiver {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 4, worldPosition.getZ() + 2);
    }

    public FusionCouplerEntity(BlockPos pos, BlockState state) {
        super(FusionStage2Registration.FUSION_COUPLER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionCouplerEntity coupler) {
        coupler.tick();
    }

    public BlockPos klystronNode() {
        return FusionMachineBlock.lateralNode(this.worldPosition, this.getBlockState(), true);
    }

    public BlockPos plasmaNode() {
        return FusionMachineBlock.lateralNode(this.worldPosition, this.getBlockState(), false);
    }

    /** {@code TileEntityFusionCoupler.updateEntity}, server side. */
    public void tick() {
        if (!(this.level instanceof ServerLevel server)) return;
        BlockState state = this.getBlockState();
        Direction lateral = FusionMachineBlock.lateral(state);

        FusionNodes.getOrCreate(server, FusionNodes.Kind.KLYSTRON, this.klystronNode(), lateral);
        FusionNodes.addProvider(server, FusionNodes.Kind.KLYSTRON, this.klystronNode(), this);

        FusionNodes.getOrCreate(server, FusionNodes.Kind.PLASMA, this.plasmaNode(), lateral.getOpposite());
        FusionNodes.addReceiver(server, FusionNodes.Kind.PLASMA, this.plasmaNode(), this);
    }

    @Override public boolean receivesFusionPower() { return true; }

    @Override
    public void receiveFusionPower(long fusionPower, double neutronPower, float r, float g, float b) {
        if (!(this.level instanceof ServerLevel server)) return;
        List<Object> receivers = FusionNodes.receivers(server, FusionNodes.Kind.KLYSTRON, this.klystronNode());
        for (Object member : receivers) {
            if (member instanceof FusionTorusEntity torus && torus.isLoaded() && !torus.isRemoved()) {
                torus.addKlystronEnergy(fusionPower);
                break;
            }
        }
    }
}
