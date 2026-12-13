package com.hbm.port.machine.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFusionKlystronCreative}.
 *
 * <p>Feeds {@code FusionRecipes.maxInput} (the largest ignition energy of the recipe table,
 * 10,000,000 KyU/t) into its klystron node every tick and tracks whether a torus accepted it. The
 * original has no inventory, no power buffer and no NBT at all; the connected flag is transient
 * here as it was there.</p>
 */
public class FusionKlystronCreativeEntity extends BlockEntity {
    public boolean isConnected;

    public FusionKlystronCreativeEntity(BlockPos pos, BlockState state) {
        super(FusionRegistration.FUSION_KLYSTRON_CREATIVE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionKlystronCreativeEntity klystron) {
        klystron.tick();
    }

    public void tick() {
        if (!(this.level instanceof ServerLevel server)) return;
        BlockPos node = FusionKlystronEntity.nodePos(this.worldPosition, FusionKlystronBlock.facing(this.getBlockState()));
        FusionNodes.getOrCreate(server, FusionNodes.Kind.KLYSTRON, node);
        FusionNodes.addProvider(server, FusionNodes.Kind.KLYSTRON, node, this);
        this.isConnected = FusionKlystronEntity.provideKyU(server, node, FusionRecipes.MAX_INPUT);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("isConnected", this.isConnected);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
