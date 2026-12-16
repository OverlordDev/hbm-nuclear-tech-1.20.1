package com.hbm.port.block.radio;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.entity.mob2.Mob2Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Port of {@code com.hbm.tileentity.machine.TileEntityRadiobox}. */
public class RadioboxEntity extends BlockEntity implements IEnergyReceiver {
    long power;
    public static long maxPower = 500000;
    public boolean infinite = false;

    RadioboxEntity(BlockPos pos, BlockState state) {
        super(RadioRegistration.RADIOBOX_ENTITY.get(), pos, state);
    }

    void tick() {
        if (level == null || level.isClientSide) return;
        if (!getBlockState().getValue(RadioboxBlock.ON) || (power < 25000 && !infinite)) return;
        if (!infinite) {
            power -= 25000;
            setChanged();
        }
        int range = 15;
        AABB box = new AABB(worldPosition.getX() - range, worldPosition.getY() - range, worldPosition.getZ() - range,
                worldPosition.getX() + range, worldPosition.getY() + range, worldPosition.getZ() + range);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
            if (Mob2Hooks.radioboxExempt(entity)) continue;
            if (entity instanceof Enemy && entity instanceof LivingEntity living) {
                living.hurt(RadioDamage.source(level, RadioDamage.ENERVATION), 20.0F);
            }
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("power", power);
        tag.putBoolean("infinite", infinite);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        power = tag.getLong("power");
        infinite = tag.getBoolean("infinite");
    }

    @Override public long getPower() { return power; }
    @Override public void setPower(long value) { power = value; }
    @Override public long getMaxPower() { return maxPower; }
    @Override public boolean isLoaded() { return level != null && !isRemoved() && level.hasChunkAt(worldPosition); }
    @Override public boolean canConnect(Direction side) { return side != null; }
}
