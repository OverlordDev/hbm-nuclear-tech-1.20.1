package com.hbm.port.entity.fx;

import com.hbm.port.machine.sawmill.SawmillRegistration;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntitySawblade} ({@code entity_stray_saw}): same physics as the cog; while not
 * in the ground the server lowers a stored orientation of 6..11 back by 6 each tick, and the
 * pickup stack is the sawmill {@code sawblade}.
 */
public class SawbladeEntity extends StrayProjectileEntity {
    public SawbladeEntity(EntityType<? extends SawbladeEntity> type, Level level) {
        super(type, level);
    }

    public SawbladeEntity(EntityType<? extends SawbladeEntity> type, Level level, double x, double y, double z) {
        super(type, level, x, y, z);
    }

    public SawbladeEntity(Level level, double x, double y, double z) {
        this(FxEntityRegistration.SAWBLADE.get(), level, x, y, z);
    }

    @Override
    public SawbladeEntity setOrientation(int rot) {
        super.setOrientation(rot);
        return this;
    }

    @Override
    protected void tickBeforePhysics() {
        int orientation = this.getOrientation();
        if (orientation >= 6 && !this.inGround) this.setOrientation(orientation - 6);
    }

    @Override
    protected ItemStack pickupStack() {
        return new ItemStack(SawmillRegistration.SAWBLADE.get());
    }
}
