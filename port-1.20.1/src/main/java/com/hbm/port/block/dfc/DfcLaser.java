package com.hbm.port.block.dfc;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.block.crate.LaserEnergyTarget;
import com.hbm.port.block.dfc.DfcRegistration.Role;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

abstract class DfcLaser extends DfcEntity implements LaserEnergyTarget, IFluidStandardReceiver {
    DfcLaser(Role role, BlockPos pos, BlockState state) {
        super(role, pos, state, new HbmFluidTank(HbmFluids.CRYOGEL, 64000));
    }

    boolean cool() {
        if (tanks[0].getFill() < 20) {
            level.setBlockAndUpdate(worldPosition, Blocks.LAVA.defaultBlockState());
            return false;
        }
        tanks[0].setFill(tanks[0].getFill() - 20);
        return true;
    }

    static final class Receiver extends DfcLaser implements IEnergyProvider {
        Receiver(BlockPos pos, BlockState state) { super(Role.RECEIVER, pos, state); }
        @Override public long getMaxPower() { return power; }
        @Override public void addEnergy(Level level, BlockPos pos, long energy, Direction dir) {
            if (dir.getOpposite() == facing()) {
                joules += energy;
                setChanged();
            } else {
                level.destroyBlock(pos, false);
                level.explode(null, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 2.5F, Level.ExplosionInteraction.BLOCK);
            }
        }

        @Override void tick() {
            power = joules * 5000;
            if (joules > 0 && !cool()) return;
            prev = joules;
            joules = 0;
            setChanged();
        }
    }

    static final class Emitter extends DfcLaser implements IEnergyReceiver {
        Emitter(BlockPos pos, BlockState state) { super(Role.EMITTER, pos, state); }
        @Override public long getMaxPower() { return 1000000000L; }
        @Override public void addEnergy(Level level, BlockPos pos, long energy, Direction dir) {
            if (dir.getOpposite() != facing()) {
                joules += energy;
                setChanged();
            }
        }

        @Override void tick() {
            watts = Mth.clamp(watts, 1, 100);
            beam = 0;
            if ((joules > 0 || prev > 0) && !cool()) return;
            long demand = getMaxPower() * watts / 2000;
            if (isOn && power >= demand) {
                power -= demand;
                joules += watts * 100;
            }
            prev = isOn ? joules : 0;
            if (prev > 0) fire(facing(), prev * 95 / 100);
            joules = 0;
            setChanged();
        }

        private void fire(Direction dir, long out) {
            for (int i = 1; i <= 50; i++) {
                beam = i;
                BlockPos pos = worldPosition.relative(dir, i);
                BlockState state = level.getBlockState(pos);
                BlockEntity entity = level.getBlockEntity(pos);
                if (state.getBlock() instanceof LaserEnergyTarget target) {
                    target.addEnergy(level, pos, out, dir);
                    break;
                }
                if (entity instanceof LaserEnergyTarget target) {
                    target.addEnergy(level, pos, out, dir);
                    break;
                }
                if (entity instanceof DfcCore core) {
                    out = core.burn(out);
                    continue;
                }
                if (state.isAir()) continue;
                if (state.getBlock() instanceof LiquidBlock) {
                    level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1, 1);
                    level.removeBlock(pos, false);
                } else if (state.getBlock().getExplosionResistance() < 6000 && level.random.nextInt(20) == 0) {
                    level.destroyBlock(pos, false);
                }
                break;
            }
            AABB bounds = new AABB(worldPosition).minmax(new AABB(worldPosition.relative(dir, beam))).deflate(.2);
            for (Entity entity : level.getEntities(null, bounds)) {
                entity.hurt(level.damageSources().magic(), 50);
                entity.setSecondsOnFire(10);
            }
        }
    }
}
