package com.hbm.port.weapon.sedna2;

import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.EnumAmmo;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunStandard;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.weapon.sedna.impl.ItemGunChargeThrower}. It keeps the original
 * {@code lasthook} NBT key and cleanup rule: in the RELOADING state (or when no longer held) the
 * recorded hook entity id is reset to -1. Firing a {@code CT_HOOK} round records the spawned
 * projectile's entity id (the original did this in the round's {@code onUpdate}). The grappling
 * pull/flight physics needs the HbmPlayerProps keybind state and {@code ArmorUtil}, which are not
 * ported; see {@code merge/weapons1/NOTES.md}.
 */
public class ItemGunChargeThrower extends ItemGunStandard {
    public static final String KEY_LASTHOOK = "lasthook";

    public ItemGunChargeThrower(Properties properties, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmmoAmount, GunConfig... configs) {
        super(properties, quality, defaultAmmo, defaultAmmoAmount, configs);
    }

    @Override
    protected void onProjectileSpawned(ItemStack stack, LambdaContext ctx, BulletConfig bullet, Entity projectile) {
        if (bullet.ammoType == EnumAmmo.CT_HOOK) setLastHook(stack, projectile.getId());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !(entity instanceof Player)) return;
        if (ItemGunBase.getState(stack, 0) == GunState.RELOADING) {
            if (getLastHook(stack) != -1) setLastHook(stack, -1);
        } else if (!selected) {
            if (getLastHook(stack) != -1) setLastHook(stack, -1);
        }
        /* Held grapple physics (HbmPlayerProps keybind state, ArmorUtil.resetFlightTime) is unported. */
    }

    public static int getLastHook(ItemStack stack) { return ItemGunBase.getValueInt(stack, KEY_LASTHOOK); }
    public static void setLastHook(ItemStack stack, int value) { ItemGunBase.setValueInt(stack, KEY_LASTHOOK, value); }
}
