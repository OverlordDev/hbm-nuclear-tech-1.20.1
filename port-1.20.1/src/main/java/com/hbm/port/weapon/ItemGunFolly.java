package com.hbm.port.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of the {@code XFactoryFolly} Folly gun, an {@code ItemGunBaseNT} in the original. The
 * original fired only while aiming after the 100 tick {@code GunAnimation.SPINUP} animation; that
 * check is kept exactly in {@link Guns8Registration#FOLLY_CONFIG}. The keybind layer is not ported,
 * so the first right click starts the spin-up (the original's tertiary aim toggle) and the next one
 * fires once the animation timer has run out.
 */
public class ItemGunFolly extends ItemGunStandard {
    /** {@code XFactoryFolly.LAMBDA_CAN_FIRE}: {@code getAnimTimer(stack, index) < 100}. */
    public static final int SPINUP_DURATION = 100;

    public ItemGunFolly(Properties properties, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmmoAmount, GunConfig... configs) {
        super(properties, quality, defaultAmmo, defaultAmmoAmount, configs);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) return super.use(level, player, hand);
        if (getState(stack, 0) != GunState.IDLE) return InteractionResultHolder.pass(stack);

        if (!getIsAiming(stack) || getLastAnim(stack, 0) != GunAnimation.SPINUP) {
            if (!level.isClientSide) {
                setIsAiming(stack, true);
                setLastAnim(stack, 0, GunAnimation.SPINUP);
                setAnimTimer(stack, 0, 0);
                setState(stack, 0, GunState.DRAWING);
                setTimer(stack, 0, SPINUP_DURATION);
            }
            return InteractionResultHolder.success(stack);
        }
        return super.use(level, player, hand);
    }
}
