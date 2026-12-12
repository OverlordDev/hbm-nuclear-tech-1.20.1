package com.hbm.port.weapon;

import net.minecraft.world.item.ItemStack;

/**
 * The generic Sedna gun of the black-powder family: one or more {@link GunConfig}s and the shared
 * {@link BulletMK4Entity} projectile. The original {@code ItemGunBaseNT} subclasses in this family
 * only differed by config data, so the port needs no per-gun class.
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
    protected boolean spawnProjectile(LambdaContext ctx, BulletConfig bullet, float damage, float spread, float divergence) {
        Receiver receiver = ctx.config.getReceivers(ItemStack.EMPTY)[0];
        BulletMK4Entity projectile = new BulletMK4Entity(ctx.entity.level(), ctx.entity, bullet, damage, spread,
                receiver.getOffsetSide(ItemStack.EMPTY), receiver.getOffsetHeight(ItemStack.EMPTY),
                receiver.getOffsetForward(ItemStack.EMPTY));
        ctx.entity.level().addFreshEntity(projectile);
        return true;
    }
}
