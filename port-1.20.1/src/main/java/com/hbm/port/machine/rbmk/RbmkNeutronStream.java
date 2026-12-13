package com.hbm.port.machine.rbmk;

import com.hbm.port.radiation.RadiationData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code RBMKNeutronHandler.RBMKNeutronStream} without the node cache: every rod emits
 * four cardinal streams after it burns (eight diagonal rays for the ReaSim channels), and the
 * streams are resolved at the start of the next simulation tick. The interaction order is the
 * original one (moderator, receiver/control, reflector, absorber) and all attenuation factors
 * come from {@link RBMKDials}.
 *
 * <p>The step geometry is the original {@code floor(0.5 + vector * i)}, so the cardinal streams
 * land on the same cells as before and the ReaSim diagonals advance like the original rays.
 * Stage 3 also adds the original chunk-radiation spray: every empty or partly blocked cell loses
 * {@code flux * 0.05 * (1 - hits / columnHeight)} RAD/s, every lid-less RBMK column
 * {@code flux * 0.05}, and the final cell is irradiated once more with the remaining flux, with
 * the original {@code origin + vector} fallback.</p>
 */
public final class RbmkNeutronStream {
    public final RbmkColumnEntity origin;
    public final double dirX;
    public final double dirZ;
    public double fluxQuantity;
    public double fluxRatio;

    public RbmkNeutronStream(RbmkColumnEntity origin, int dirX, int dirZ, double flux, double ratio) {
        this(origin, (double) dirX, (double) dirZ, flux, ratio);
    }

    public RbmkNeutronStream(RbmkColumnEntity origin, double dirX, double dirZ, double flux, double ratio) {
        this.origin = origin;
        this.dirX = dirX;
        this.dirZ = dirZ;
        this.fluxQuantity = flux;
        this.fluxRatio = ratio;
    }

    public void run(ServerLevel level) {
        if (fluxQuantity == 0D) return;
        if (origin.isRemoved() || origin.getLevel() != level) return;

        int moderatedCount = 0;
        int range = RBMKDials.getFluxRange(level);
        int columnHeight = columnHeight(level);
        RbmkColumnEntity lastColumn = null;
        BlockPos lastPos = null;

        for (int i = 1; i <= range; i++) {
            if (fluxQuantity == 0D) return;

            int x = (int) Math.floor(0.5D + this.dirX * i);
            int z = (int) Math.floor(0.5D + this.dirZ * i);
            BlockPos pos = origin.getBlockPos().offset(x, 0, z);
            lastPos = pos;
            lastColumn = null;

            BlockEntity target = level.getBlockEntity(pos);
            if (!(target instanceof RbmkColumnEntity column)) {
                int hits = getHits(level, pos);
                if (hits == columnHeight) return;
                if (hits > 0) {
                    irradiate(level, pos, hits);
                    fluxQuantity *= 1D - (double) hits / columnHeight;
                    continue;
                }
                irradiate(level, pos, 0);
                continue;
            }

            RbmkType type = column.getRbmkType();
            if (type == RbmkType.OTHER) continue;
            lastColumn = column;

            if (!column.hasLid()) {
                RadiationData.increment(level, pos.getX(), pos.getY(), pos.getZ(), (float) (this.fluxQuantity * 0.05F));
            }

            if (type == RbmkType.MODERATOR || column.isModerated()) {
                moderatedCount++;
                moderateStream(level);
            }

            if (column instanceof IRbmkFluxReceiver receiver) {
                if (type == RbmkType.ROD) {
                    RbmkRodEntity rod = (RbmkRodEntity) receiver;
                    if (rod.hasRod) {
                        rod.receiveFlux(this);
                        return;
                    }
                } else if (type == RbmkType.OUTGASSER) {
                    RbmkOutgasserEntity outgasser = (RbmkOutgasserEntity) receiver;
                    if (outgasser.canProcess()) {
                        receiver.receiveFlux(this);
                        return;
                    }
                }
            } else if (type == RbmkType.CONTROL_ROD) {
                RbmkControlEntity rod = (RbmkControlEntity) column;
                if (rod.level > 0.0D) {
                    fluxQuantity *= rod.getMult();
                    continue;
                }
                return;
            } else if (type == RbmkType.REFLECTOR) {
                if (origin.isModerated()) moderatedCount++;
                if (fluxRatio > 0 && moderatedCount > 0) {
                    for (int i2 = 0; i2 < moderatedCount; i2++) moderateStream(level);
                }
                double efficiency = RBMKDials.getReflectorEfficiency(level);
                if (efficiency != 1.0D) {
                    fluxQuantity *= efficiency;
                    continue;
                }
                if (origin instanceof RbmkRodEntity rod) rod.receiveFlux(this);
                return;
            } else if (type == RbmkType.ABSORBER) {
                column.heat += RBMKDials.getAbsorberHeatConversion(level) * fluxQuantity;
                double efficiency = RBMKDials.getAbsorberEfficiency(level);
                if (efficiency == 1D) return;
                fluxQuantity *= efficiency;
            }
        }

        if (lastPos == null) return;

        if (lastColumn == null) {
            // The original's last-node fallback: irradiate one step in front of the origin.
            int x = (int) Math.floor(0.5D + this.dirX);
            int z = (int) Math.floor(0.5D + this.dirZ);
            BlockPos fallback = origin.getBlockPos().offset(x, 0, z);
            irradiate(level, fallback, getHits(level, fallback));
        } else if (lastColumn.getRbmkType() == RbmkType.CONTROL_ROD && ((RbmkControlEntity) lastColumn).getMult() > 0D) {
            RbmkControlEntity control = (RbmkControlEntity) lastColumn;
            fluxQuantity *= control.getMult();
            int x = (int) Math.floor(0.5D + this.dirX);
            int z = (int) Math.floor(0.5D + this.dirZ);
            BlockPos after = control.getBlockPos().offset(x, 0, z);
            if (!(level.getBlockEntity(after) instanceof RbmkColumnEntity)) {
                irradiate(level, after, getHits(level, after));
            }
        }
    }

    /** {@code RBMKNeutronStream.irradiateFromFlux(pos, hits)}. */
    private void irradiate(ServerLevel level, BlockPos pos, int hits) {
        if (!level.isLoaded(pos)) return;
        int columnHeight = columnHeight(level);
        RadiationData.increment(level, pos.getX(), pos.getY(), pos.getZ(),
                (float) (this.fluxQuantity * 0.05F * (1D - (double) hits / columnHeight)));
    }

    private static int columnHeight(ServerLevel level) {
        return RBMKDials.getColumnHeight(level) + 1;
    }

    /** The original counts opaque cube blocks over the whole column height. */
    private static int getHits(ServerLevel level, BlockPos pos) {
        int hits = 0;
        int height = columnHeight(level);
        for (int h = 0; h < height; h++) {
            BlockPos sample = pos.above(h);
            if (!level.isLoaded(sample)) continue;
            BlockState state = level.getBlockState(sample);
            if (state.isSolidRender(level, sample)) hits++;
        }
        return hits;
    }

    public void moderateStream(ServerLevel level) {
        fluxRatio *= 1D - RBMKDials.getModeratorEfficiency(level);
    }
}
