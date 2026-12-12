package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code RBMKNeutronHandler.RBMKNeutronStream} without the node cache: every rod emits
 * four cardinal streams after it burns, and the streams are resolved at the start of the next
 * simulation tick. The interaction order is the original one (moderator, receiver/control,
 * reflector, absorber) and all attenuation factors come from {@link RBMKDials}.
 *
 * <p>The original also sprays chunk radiation into every empty cell and at the end of the
 * stream; the port's radiation system is entity based, so the RBMK radiation spray is deferred
 * to the stage that ports chunk radiation (documented in {@code merge/rbmk/NOTES.md}). The
 * terminal control-rod branch of the original only re-applies the control factor for the
 * radiation spray and cannot feed a receiver, so it is omitted with the radiation.</p>
 */
public final class RbmkNeutronStream {
    public final RbmkColumnEntity origin;
    public final int dirX;
    public final int dirZ;
    public double fluxQuantity;
    public double fluxRatio;

    public RbmkNeutronStream(RbmkColumnEntity origin, int dirX, int dirZ, double flux, double ratio) {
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

        for (int i = 1; i <= range; i++) {
            if (fluxQuantity == 0D) return;

            BlockPos pos = origin.getBlockPos().offset(dirX * i, 0, dirZ * i);
            BlockEntity target = level.getBlockEntity(pos);

            if (!(target instanceof RbmkColumnEntity column)) {
                int hits = getHits(level, pos);
                if (hits == columnHeight(level)) return;
                if (hits > 0) fluxQuantity *= 1D - (double) hits / columnHeight(level);
                continue;
            }

            RbmkType type = column.getRbmkType();
            if (type == RbmkType.OTHER) continue;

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
    }

    private static int columnHeight(ServerLevel level) {
        return RBMKDials.getColumnHeight(level) + 1;
    }

    /** The original counts opaque cube blocks over the whole column height. */
    private static int getHits(ServerLevel level, BlockPos pos) {
        int hits = 0;
        int height = columnHeight(level);
        for (int h = 0; h < height; h++) {
            BlockState state = level.getBlockState(pos.above(h));
            if (state.isSolidRender(level, pos.above(h))) hits++;
        }
        return hits;
    }

    public void moderateStream(ServerLevel level) {
        fluxRatio *= 1D - RBMKDials.getModeratorEfficiency(level);
    }
}
