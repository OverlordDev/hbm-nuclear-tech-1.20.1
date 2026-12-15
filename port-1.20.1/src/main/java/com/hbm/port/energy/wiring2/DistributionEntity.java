package com.hbm.port.energy.wiring2;

import com.hbm.port.block.signals.RadioEndpoint;
import com.hbm.port.energy.CableEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

class DistributionEntity extends CableEntity {
    Block paint;

    DistributionEntity(BlockPos pos, BlockState state) {
        super(Wiring2Registration.CABLE.get(), pos, state);
    }

    static DistributionEntity create(BlockPos pos, BlockState state) {
        return state.is(Wiring2Registration.GAUGE.get()) ? new Gauge(pos, state) : new DistributionEntity(pos, state);
    }

    boolean allowed(Block block) {
        if (block == null || block == Blocks.GRASS_BLOCK || block == getBlockState().getBlock()) return false;
        BlockState state = block.defaultBlockState();
        return state.getRenderShape() == RenderShape.MODEL && state.isCollisionShapeFullBlock(level, worldPosition)
                && state.canOcclude() && !state.hasBlockEntity();
    }

    void setPaint(Block block) {
        paint = block;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public CompoundTag getSettings() {
        CompoundTag tag = new CompoundTag();
        if (paint != null) tag.putString("paintblock", ForgeRegistries.BLOCKS.getKey(paint).toString());
        return tag;
    }

    public void pasteSettings(CompoundTag tag) {
        Block block = readPaint(tag, "paintblock");
        if (getBlockState().is(Wiring2Registration.PAINT.get()) && allowed(block)) setPaint(block);
    }

    private static Block readPaint(CompoundTag tag, String key) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(key));
        return id == null || !ForgeRegistries.BLOCKS.containsKey(id) ? null : ForgeRegistries.BLOCKS.getValue(id);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (paint != null) tag.putString("block", ForgeRegistries.BLOCKS.getKey(paint).toString());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        paint = readPaint(tag, "block");
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    static final class Gauge extends DistributionEntity implements RadioEndpoint.Provider {
        long deltaTick, deltaSecond, deltaLastSecond;

        Gauge(BlockPos pos, BlockState state) { super(pos, state); }

        @Override public void tick(ServerLevel level) {
            super.tick(level);
            if (getNode().net == null) return;
            long tick = deltaTick, second = deltaLastSecond;
            sample(level.getGameTime(), getNode().net.energyTracker);
            if (tick != deltaTick || second != deltaLastSecond) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        void sample(long time, long value) {
            deltaTick = value;
            if (time % 20 == 0) {
                deltaLastSecond = deltaSecond;
                deltaSecond = 0;
            }
            deltaSecond += deltaTick;
        }

        @Override public String provideRORValue(String name) {
            return switch (name) {
                case "VAL:deltatick" -> Long.toString(deltaTick);
                case "VAL:deltasecond" -> Long.toString(deltaLastSecond);
                default -> null;
            };
        }

        @Override public CompoundTag getUpdateTag() {
            CompoundTag tag = super.getUpdateTag();
            tag.putLong("tick", deltaTick);
            tag.putLong("second", deltaLastSecond);
            return tag;
        }

        @Override public void load(CompoundTag tag) {
            super.load(tag);
            deltaTick = Math.max(0, tag.getLong("tick"));
            deltaLastSecond = Math.max(0, tag.getLong("second"));
        }
    }
}
