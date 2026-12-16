package com.hbm.port.weapon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * The generic Sedna gun of the black-powder family: one or more {@link GunConfig}s and the shared
 * {@link BulletMK4Entity} projectile. The original {@code ItemGunBaseNT} subclasses in this family
 * only differed by config data, so the port needs no per-gun class. Bullet configs flagged
 * {@code setBeam()} spawn a {@link BeamBulletEntity} instead, which is how {@code XFactoryEnergy}
 * wires its five energy weapons; configs flagged {@code setRocket(...)} spawn a
 * {@link RocketEntity}, which is how {@code XFactoryRocket} wires its launchers.
 *
 * <p>The stored default ammo is the original {@code setDefaultAmmo(EnumAmmo, amount)} value. In
 * 1.7.10 it was only used to fill ammo containers; it does not preload a freshly crafted gun, and
 * neither does it here.</p>
 */
public class ItemGunStandard extends ItemGunBase {
    public final BulletConfig defaultAmmo;
    public final int defaultAmmoAmount;

    public ItemGunStandard(Properties properties, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmmoAmount, GunConfig... configs) {
        super(properties, configs);
        this.quality = quality;
        this.defaultAmmo = defaultAmmo;
        this.defaultAmmoAmount = defaultAmmoAmount;
    }

    @Override
    protected boolean spawnProjectile(ItemStack stack, LambdaContext ctx, BulletConfig bullet, float damage,
            float spread, float divergence) {
        Receiver receiver = ctx.config.getReceivers(ItemStack.EMPTY)[0];
        boolean aiming = ItemGunBase.getIsAiming(stack);
        double side = aiming ? receiver.getScopedOffsetSide(ItemStack.EMPTY) : receiver.getOffsetSide(ItemStack.EMPTY);
        double height = aiming ? receiver.getScopedOffsetHeight(ItemStack.EMPTY) : receiver.getOffsetHeight(ItemStack.EMPTY);
        double forward = aiming ? receiver.getScopedOffsetForward(ItemStack.EMPTY) : receiver.getOffsetForward(ItemStack.EMPTY);
        if (bullet.beam) {
            BeamBulletEntity beam = new BeamBulletEntity(ctx.entity.level(), ctx.entity, bullet, damage, spread,
                    side, height, forward);
            ctx.entity.level().addFreshEntity(beam);
            onProjectileSpawned(stack, ctx, bullet, beam);
            return true;
        }
        if (bullet.rocket) {
            int targetId = ItemGunBase.getLockonTarget(stack);
            Entity target = targetId < 0 ? null : ctx.entity.level().getEntity(targetId);
            RocketEntity rocket = new RocketEntity(ctx.entity.level(), ctx.entity, bullet, damage, spread,
                    side, height, forward, target);
            ctx.entity.level().addFreshEntity(rocket);
            onProjectileSpawned(stack, ctx, bullet, rocket);
            return true;
        }
        BulletMK4Entity projectile = new BulletMK4Entity(ctx.entity.level(), ctx.entity, bullet, damage, spread,
                side, height, forward);
        ctx.entity.level().addFreshEntity(projectile);
        onProjectileSpawned(stack, ctx, bullet, projectile);
        return true;
    }
}
