package com.hbm.port.machine.turret;

import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.CasingEjector;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityTurretFriendly}: the 5.56mm chaingun variant, a direct subclass of the
 * Chekhov in the original. Only the ammo table, the five tick cycle, the base damage 5 and the
 * casing ejector differ; the geometry, wording and everything else are inherited exactly.
 */
public class TurretFriendlyEntity extends TurretChekhovEntity {

    public TurretFriendlyEntity(BlockPos pos, BlockState state) {
        super(TurretRegistration.TURRET_FRIENDLY_ENTITY.get(), pos, state);
    }

    @Override public String turretId() { return "turret_friendly"; }
    @Override @Nullable public List<BulletConfig> getAmmoList() { return TurretAmmo.FRIENDLY; }
    @Override public int getDelay() { return 5; }
    @Override public float getBaseDamage() { return Guns8Registration.TURRET_FRIENDLY_DAMAGE; }

    private static final CasingEjector FRIENDLY_EJECTOR = new CasingEjector()
            .setMotion(-0.3D, 0.6D, 0D).setAngleRange(0.02F, 0.05F);

    @Override protected CasingEjector getEjector() { return FRIENDLY_EJECTOR; }
}
