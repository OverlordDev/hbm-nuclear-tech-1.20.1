package com.hbm.port.weapon.mods;

import com.hbm.port.armor.DamageResistanceHandler;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.Receiver;
import java.util.function.BiConsumer;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModPanzerschreckSawedOff}: draw duration 5 and a custom after-fire lambda
 * that sets the shooter on fire for 100 ticks and deals 4 fire damage. The original adds 100 to
 * {@code HbmLivingProps.fire} and attacks through the fire damage class; the port approximates the
 * non-vanilla burning property with the vanilla remaining-fire-ticks counter and attacks through
 * {@code DamageResistanceHandler.attackFromNT} with a fire damage source. The equip animation
 * override is not ported.
 */
public class WeaponModPanzerschreckSawedOff extends WeaponModBase {

    public WeaponModPanzerschreckSawedOff(int id) {
        super(id, "SHIELD");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(GunConfig.I_DRAWDURATION)) return cast(5, base);
        if (key.equals(Receiver.CON_ONFIRE)) return cast(LAMBDA_FIRE, base);
        return base;
    }

    public static final BiConsumer<ItemStack, LambdaContext> LAMBDA_FIRE = (stack, ctx) -> {
        if (ctx.entity == null) return;
        ctx.entity.setRemainingFireTicks(100);
        DamageResistanceHandler.attackFromNT(ctx.entity, ctx.entity.damageSources().onFire(), 4F, 0F, 0F);
    };
}
