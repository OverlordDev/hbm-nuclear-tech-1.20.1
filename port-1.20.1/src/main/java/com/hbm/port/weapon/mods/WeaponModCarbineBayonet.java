package com.hbm.port.weapon.mods;

import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.GunState;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import java.util.function.BiConsumer;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code WeaponModCarbineBayonet}: sets the inspect duration/cancel and the secondary
 * press handler shared with the original {@code XFactory44.SMACK_A_FUCKER}. The original inspect
 * STAB animation and the timer-15 orchestra stab damage belong to the unported animation/orchestra
 * layer and are documented as reduced in {@code merge/weaponmods1/NOTES.md}.
 */
public class WeaponModCarbineBayonet extends WeaponModBase {

    public WeaponModCarbineBayonet(int id) {
        super(id, "BAYONET");
    }

    @Override
    public <T> T eval(T base, ItemStack gun, String key, Object parent) {
        if (key.equals(GunConfig.I_INSPECTDURATION)) return cast(30, base);
        if (key.equals(GunConfig.CON_ONPRESSSECONDARY)) return cast(SMACK_A_FUCKER, base);
        if (key.equals(GunConfig.I_INSPECTCANCEL)) return cast(false, base);
        return base;
    }

    public static final BiConsumer<ItemStack, LambdaContext> SMACK_A_FUCKER = (stack, ctx) -> {
        if (ItemGunBase.getState(stack, ctx.configIndex) == GunState.IDLE
                || ItemGunBase.getLastAnim(stack, ctx.configIndex) == GunAnimation.CYCLE) {
            ItemGunBase.setIsAiming(stack, false);
            ItemGunBase.setState(stack, ctx.configIndex, GunState.DRAWING);
            ItemGunBase.setTimer(stack, ctx.configIndex, ctx.config.getInspectDuration(stack));
            ItemGunBase.setLastAnim(stack, ctx.configIndex, GunAnimation.INSPECT);
            ItemGunBase.setAnimTimer(stack, ctx.configIndex, 0);
        }
    };
}
