package com.hbm.port.machine.radutil;

import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationRegistration;
import com.hbm.port.radiation.contamination.Contamination;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityDecon}.
 *
 * <p>The original ticks on the server only and, for every {@code EntityLivingBase} inside
 * {@code (x - 0.5, y, z - 0.5) .. (x + 1.5, y + 2, z + 1.5)}, subtracts exactly 0.5 RAD, removes
 * the radiation potion effect and clears the entity's contamination effects
 * ({@code HbmLivingProps.getCont(e).clear()}). That dose, box, per-tick rate and full-list clear
 * are unchanged. The original's townaura particle packet is client-only cosmetics and is
 * omitted.</p>
 *
 * <p>The original stores nothing in NBT and neither does this block entity.</p>
 */
public class DeconEntity extends BlockEntity {
    /** Original {@code incrementRadiation(e, -0.5F)}. */
    public static final float RADIATION_PER_TICK = 0.5F;

    public DeconEntity(BlockPos pos, BlockState state) {
        super(RadUtilRegistration.DECON_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DeconEntity entity) {
        entity.tick();
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        double x = this.worldPosition.getX();
        double y = this.worldPosition.getY();
        double z = this.worldPosition.getZ();
        AABB box = new AABB(x - 0.5D, y, z - 0.5D, x + 1.5D, y + 2.0D, z + 1.5D);

        for (LivingEntity entity : this.level.getEntitiesOfClass(LivingEntity.class, box)) {
            EntityRadiation.incrementRadiation(entity, -RADIATION_PER_TICK);
            entity.removeEffect(RadiationRegistration.RADIATION_EFFECT.get());
            Contamination.clearContamination(entity);
        }
    }
}
