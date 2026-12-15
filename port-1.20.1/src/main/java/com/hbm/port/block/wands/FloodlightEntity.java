package com.hbm.port.block.wands;

import com.hbm.port.api.energy.IEnergyReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code Floodlight.TileEntityFloodlight}. */
public class FloodlightEntity extends BlockEntity implements IEnergyReceiver {
    public static final long MAX_POWER = 5_000L;
    public static final int LIGHT_COUNT = 15;

    public float rotation;
    public final BlockPos[] lightPos = new BlockPos[LIGHT_COUNT];
    public long power;
    public int delay;
    public boolean isOn;

    FloodlightEntity(BlockPos pos, BlockState state) {
        super(WandsRegistration.FLOODLIGHT_ENTITY.get(), pos, state);
    }

    /** Original {@code getPorts()}: the single power port attaches opposite the facing. */
    @Override
    public boolean canConnect(Direction side) {
        if (side == null) return false;
        BlockState state = getBlockState();
        if (!state.hasProperty(FloodlightBlock.FACING)) return true;
        return side == state.getValue(FloodlightBlock.FACING).getOpposite();
    }

    @Override
    public long getPower() {
        return power;
    }

    @Override
    public void setPower(long power) {
        if (this.power != power) {
            this.power = power;
            setChanged();
        }
    }

    @Override
    public long getMaxPower() {
        return MAX_POWER;
    }

    @Override
    public boolean isLoaded() {
        return !isRemoved() && level != null && level.hasChunkAt(worldPosition);
    }

    void tick() {
        if (level == null || level.isClientSide) return;
        if (delay > 0) {
            delay--;
            return;
        }
        if (power >= 100) {
            power -= 100;
            setChanged();
            if (!isOn) {
                isOn = true;
                castLights();
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            } else {
                long timer = level.getGameTime();
                if (timer % 5 == 0) {
                    timer = timer / 5;
                    castLight((int) Math.abs(timer % lightPos.length));
                }
            }
        } else if (isOn) {
            isOn = false;
            delay = 60;
            destroyLights();
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private void castLight(int index) {
        BlockPos newPos = getRayEndpoint(index);
        BlockPos oldPos = lightPos[index];
        lightPos[index] = null;
        if (newPos == null || !newPos.equals(oldPos)) {
            if (oldPos != null) {
                if (level.getBlockEntity(oldPos) instanceof FloodlightBeamEntity beam && beam.cache == this) {
                    level.setBlock(oldPos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        if (newPos == null) return;
        if (level.getBlockState(newPos).getBlock() == Blocks.AIR) {
            level.setBlock(newPos, WandsRegistration.FLOODLIGHT_BEAM.get().defaultBlockState(), 2);
            if (level.getBlockEntity(newPos) instanceof FloodlightBeamEntity beam) {
                beam.setSource(this, newPos.getX(), newPos.getY(), newPos.getZ(), index);
            }
            lightPos[index] = newPos;
        }
        if (level.getBlockState(newPos).getBlock() == WandsRegistration.FLOODLIGHT_BEAM.get()) {
            lightPos[index] = newPos;
        }
    }

    /** Original {@code getRayEndpoint}. */
    public BlockPos getRayEndpoint(int index) {
        if (index < 0 || index >= lightPos.length) return null;
        BlockState state = getBlockState();
        int meta = state.hasProperty(FloodlightBlock.FACING) ? state.getValue(FloodlightBlock.FACING).get3DDataValue() : 0;
        if (state.hasProperty(FloodlightBlock.HORIZONTAL) && state.getValue(FloodlightBlock.HORIZONTAL)) meta += 6;
        double dx = 1.0D, dy = 0.0D, dz = 0.0D;
        float[] angles = getVariation(index);
        float rotation = this.rotation;
        if (meta == 1 || meta == 7) rotation = 180F - rotation;
        if (meta == 6) rotation = 180F - rotation;
        {
            float angle = (float) (rotation / 180D * Math.PI) + angles[0];
            float c = Mth.cos(angle), s = Mth.sin(angle);
            double nx = dx * (double) c + dy * (double) s;
            double ny = dy * (double) c - dx * (double) s;
            dx = nx;
            dy = ny;
        }
        if (meta == 6 || meta == 7 || meta == 2) {
            float angle = (float) (Math.PI / 2D);
            float c = Mth.cos(angle), s = Mth.sin(angle);
            double nx = dx * (double) c + dz * (double) s;
            double nz = dz * (double) c - dx * (double) s;
            dx = nx;
            dz = nz;
        }
        if (meta == 3) {
            float angle = (float) (-(Math.PI / 2D));
            float c = Mth.cos(angle), s = Mth.sin(angle);
            double nx = dx * (double) c + dz * (double) s;
            double nz = dz * (double) c - dx * (double) s;
            dx = nx;
            dz = nz;
        }
        if (meta == 4) {
            float angle = (float) Math.PI;
            float c = Mth.cos(angle), s = Mth.sin(angle);
            double nx = dx * (double) c + dz * (double) s;
            double nz = dz * (double) c - dx * (double) s;
            dx = nx;
            dz = nz;
        }
        {
            float angle = angles[1];
            float c = Mth.cos(angle), s = Mth.sin(angle);
            double nx = dx * (double) c + dz * (double) s;
            double nz = dz * (double) c - dx * (double) s;
            dx = nx;
            dz = nz;
        }
        for (int i = 1; i < 64; i++) {
            int iX = Mth.floor(worldPosition.getX() + 0.5D + dx * i);
            int iY = Mth.floor(worldPosition.getY() + 0.5D + dy * i);
            int iZ = Mth.floor(worldPosition.getZ() + 0.5D + dz * i);
            if (iX == worldPosition.getX() && iY == worldPosition.getY() && iZ == worldPosition.getZ()) continue;
            BlockPos pos = new BlockPos(iX, iY, iZ);
            BlockState hit = level.getBlockState(pos);
            if (hit.getLightBlock(level, pos) < 15) continue;
            int fX = Mth.floor(worldPosition.getX() + 0.5D + dx * (i - 1));
            int fY = Mth.floor(worldPosition.getY() + 0.5D + dy * (i - 1));
            int fZ = Mth.floor(worldPosition.getZ() + 0.5D + dz * (i - 1));
            if (i > 1) return new BlockPos(fX, fY, fZ);
        }
        return null;
    }

    private float[] getVariation(int index) {
        return new float[]{
                (((index / 3) - 2) * 7.5F) / 180F * (float) Math.PI,
                (((index % 3) - 1) * 15F) / 180F * (float) Math.PI
        };
    }

    private void castLights() {
        for (int i = 0; i < lightPos.length; i++) castLight(i);
    }

    private void destroyLight(int index) {
        BlockPos pos = lightPos[index];
        if (pos != null && level.getBlockState(pos).getBlock() == WandsRegistration.FLOODLIGHT_BEAM.get()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    void destroyLights() {
        for (int i = 0; i < lightPos.length; i++) destroyLight(i);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("rotation", rotation);
        tag.putLong("power", power);
        tag.putBoolean("isOn", isOn);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        rotation = tag.getFloat("rotation");
        power = tag.getLong("power");
        isOn = tag.getBoolean("isOn");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
