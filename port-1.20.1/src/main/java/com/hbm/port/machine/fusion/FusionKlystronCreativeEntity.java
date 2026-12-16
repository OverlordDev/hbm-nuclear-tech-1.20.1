package com.hbm.port.machine.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
 * here as it was there. The client fan animation ({@code fan/prevFan/fanSpeed}) and its
 * {@code isConnected} sync follow the original client branch.</p>
 */
public class FusionKlystronCreativeEntity extends BlockEntity {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 4, worldPosition.getY(), worldPosition.getZ() - 4,
                worldPosition.getX() + 5, worldPosition.getY() + 5, worldPosition.getZ() + 5);
    }

    public boolean isConnected;
    /** Original client fan animation: {@code fan/prevFan/fanSpeed}. */
    public float fan;
    public float prevFan;
    public float fanSpeed;
    public static final float FAN_ACCELERATION = 0.125F;
    private int syncTimer;
    private boolean syncedConnected;

    public FusionKlystronCreativeEntity(BlockPos pos, BlockState state) {
        super(FusionRegistration.FUSION_KLYSTRON_CREATIVE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionKlystronCreativeEntity klystron) {
        klystron.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, FusionKlystronCreativeEntity klystron) {
        klystron.tickClientAnimation();
    }

    /** Original client branch: the fan driven by the synced {@code isConnected} flag. */
    public void tickClientAnimation() {
        if (this.isConnected) this.fanSpeed += FAN_ACCELERATION;
        else this.fanSpeed -= FAN_ACCELERATION;
        this.fanSpeed = Math.max(0F, Math.min(5F, this.fanSpeed));
        this.prevFan = this.fan;
        this.fan += this.fanSpeed;
        if (this.fan >= 360F) {
            this.fan -= 360F;
            this.prevFan -= 360F;
        }
    }

    public void tick() {
        if (!(this.level instanceof ServerLevel server)) return;
        BlockPos node = FusionKlystronEntity.nodePos(this.worldPosition, FusionKlystronBlock.facing(this.getBlockState()));
        FusionNodes.getOrCreate(server, FusionNodes.Kind.KLYSTRON, node);
        FusionNodes.addProvider(server, FusionNodes.Kind.KLYSTRON, node, this);
        this.isConnected = FusionKlystronEntity.provideKyU(server, node, FusionRecipes.MAX_INPUT);
        if (++this.syncTimer >= 100 || this.syncedConnected != this.isConnected) {
            this.syncTimer = 0;
            this.syncedConnected = this.isConnected;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("isConnected", this.isConnected);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        this.isConnected = tag.getBoolean("isConnected");
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }
}
