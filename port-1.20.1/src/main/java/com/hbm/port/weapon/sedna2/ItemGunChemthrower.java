package com.hbm.port.weapon.sedna2;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunStandard;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.Receiver;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.impl.ItemGunChemthrower}. It keeps the original
 * 3000 mB {@link MagazineFluid}, the 3 mB per shot consumption, the 1 wear per shot and the
 * fill/empty helpers of {@code IFillableItem} (50 mB transfer per call, type locked as soon as the
 * tank is non-empty). The original {@code EntityChemical} spray is not ported; the original
 * {@code LAMBDA_CAN_FIRE}/{@code LAMBDA_FIRE} still gate and consume fuel and wear.
 */
public class ItemGunChemthrower extends ItemGunStandard implements com.hbm.port.api.fluid.IFillableItem {
    public static final int CONSUMPTION = 3;
    public static final int TRANSFER_SPEED = 50;

    public ItemGunChemthrower(Properties properties, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmmoAmount, GunConfig... configs) {
        super(properties, quality, defaultAmmo, defaultAmmoAmount, configs);
    }

    /** Original {@code acceptsFluid(FluidType, ItemStack)}: matching type or an empty tank accepts. */
    public boolean acceptsFluid(HbmFluid type, ItemStack stack) {
        return type != null && (getFluidType(stack) == type || getMagCount(stack) == 0);
    }

    /** Original {@code tryFill}: up to 50 mB per call, never past the magazine capacity. */
    public int tryFill(HbmFluid type, int amount, ItemStack stack) {
        if (!acceptsFluid(type, stack)) return amount;
        if (getMagCount(stack) == 0) setMagType(stack, type.getId());
        int fill = getMagCount(stack);
        int capacity = ((ItemGunBase) stack.getItem()).getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack).getCapacity(stack);
        int req = capacity - fill;
        int toFill = Math.min(amount, req);
        toFill = Math.min(toFill, TRANSFER_SPEED);
        setMagCount(stack, fill + toFill);
        return amount - toFill;
    }

    public HbmFluid getFluidType(ItemStack stack) {
        return HbmFluids.fromId(getMagType(stack));
    }

    public boolean providesFluid(HbmFluid type, ItemStack stack) {
        return getFluidType(stack) == type;
    }

    /** Original {@code tryEmpty}: up to 50 mB per call. */
    public int tryEmpty(HbmFluid type, int amount, ItemStack stack) {
        int fill = getMagCount(stack);
        int toUnload = Math.min(fill, amount);
        toUnload = Math.min(toUnload, TRANSFER_SPEED);
        setMagCount(stack, fill - toUnload);
        return toUnload;
    }

    public HbmFluid getFirstFluidType(ItemStack stack) { return getFluidType(stack); }
    public int getFill(ItemStack stack) { return getMagCount(stack); }

    public static int getMagType(ItemStack stack) {
        return ItemGunBase.getValueInt(stack, MagazineFluid.KEY_MAG_TYPE + 0);
    }
    public static void setMagType(ItemStack stack, int value) {
        ItemGunBase.setValueInt(stack, MagazineFluid.KEY_MAG_TYPE + 0, value);
    }
    public static int getMagCount(ItemStack stack) {
        return ItemGunBase.getValueInt(stack, MagazineFluid.KEY_MAG_COUNT + 0);
    }
    public static void setMagCount(ItemStack stack, int value) {
        ItemGunBase.setValueInt(stack, MagazineFluid.KEY_MAG_COUNT + 0, value);
    }

    /** Original {@code LAMBDA_CAN_FIRE}: magazine amount >= 3. */
    public static final BiFunction<ItemStack, LambdaContext, Boolean> LAMBDA_CAN_FIRE = (stack, ctx) ->
            ctx.config.getReceivers(stack)[0].getMagazine(stack).getAmount(stack, ctx.inventory) >= CONSUMPTION;

    /**
     * Original {@code LAMBDA_FIRE}: spawns {@code EntityChemical} with the held fluid, uses 3 mB and
     * adds 1 wear. The chemical cloud entity is unported, so only the consumption, wear and cycle
     * state are kept.
     */
    public static final BiConsumer<ItemStack, LambdaContext> LAMBDA_FIRE = (stack, ctx) -> {
        int index = ctx.configIndex;
        Receiver primary = ctx.config.getReceivers(stack)[0];
        IMagazine mag = primary.getMagazine(stack);
        mag.useUpAmmo(stack, ctx.inventory, CONSUMPTION);
        ItemGunBase.setWear(stack, index,
                Math.min(ItemGunBase.getWear(stack, index) + 1F, ctx.config.getDurability(stack)));
        ItemGunBase.setLastAnim(stack, index, GunAnimation.CYCLE);
    };
}
