package com.hbm.port.weapon.sedna2;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunStandard;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.Receiver;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code com.hbm.items.weapon.sedna.impl.ItemGunDrill}. The 4000 mB liquid-engine magazine
 * accepts gasoline, leaded gasoline, coal gas and leaded coal gas; each use consumes 10 mB and
 * breaks the targeted block plus the 3x3x3 neighbourhood (only the centre while sneaking), or
 * damages a targeted living entity for the receiver's 10 base damage. The original
 * {@code IFillableItem}/{@code IBatteryItem} hooks are ported as the fluid methods below; the
 * electric-engine battery methods belong to the unported electric engine weapon mod, so the
 * drill's own magazine is the only engine here. The original reach/DT/piercing/fortune mod
 * accessors collapse to their unmodded defaults (reach 5, damage 10, 3x3 AoE).
 */
public class ItemGunDrill extends ItemGunStandard {
    public ItemGunDrill(Properties properties, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmmoAmount, GunConfig... configs) {
        super(properties, quality, defaultAmmo, defaultAmmoAmount, configs);
    }

    private MagazineLiquidEngine engine(ItemStack stack) {
        IMagazine magazine = ((ItemGunBase) stack.getItem()).getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);
        return magazine instanceof MagazineLiquidEngine liquid ? liquid : null;
    }

    /** Original {@code acceptsFluid(FluidType, ItemStack)}. */
    public boolean acceptsFluid(HbmFluid type, ItemStack stack) {
        MagazineLiquidEngine engine = engine(stack);
        return engine != null && engine.accepts(type);
    }

    /** Original {@code tryFill}: up to 50 mB per call, never past the 4000 mB tank. */
    public int tryFill(HbmFluid type, int amount, ItemStack stack) {
        MagazineLiquidEngine engine = engine(stack);
        if (engine == null) return amount;
        int toFill = Math.min(amount, 50);
        toFill = Math.min(toFill, engine.getCapacity(stack) - engine.getAmount(stack, null));
        engine.setAmount(stack, engine.getAmount(stack, null) + toFill);
        return amount - toFill;
    }

    public boolean providesFluid(HbmFluid type, ItemStack stack) { return false; }
    public int tryEmpty(HbmFluid type, int amount, ItemStack stack) { return amount; }

    public HbmFluid getFirstFluidType(ItemStack stack) {
        MagazineLiquidEngine engine = engine(stack);
        return engine == null ? null : engine.getFluidType();
    }

    public int getFill(ItemStack stack) {
        MagazineLiquidEngine engine = engine(stack);
        return engine == null ? 0 : engine.getAmount(stack, null);
    }

    /** Original {@code LAMBDA_DRILL_FIRE}: {@code doStandardFire(stack, ctx, CYCLE, true)}. */
    public static final BiConsumer<ItemStack, LambdaContext> LAMBDA_DRILL_FIRE = (stack, ctx) ->
            doStandardFire(stack, ctx);

    public static void doStandardFire(ItemStack stack, LambdaContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        int index = ctx.configIndex;
        Receiver primary = ctx.config.getReceivers(stack)[0];
        IMagazine mag = primary.getMagazine(stack);
        HitResult hit = player.pick(5.0D, 0.0F, false);
        if (hit.getType() == HitResult.Type.ENTITY && ((EntityHitResult) hit).getEntity() instanceof LivingEntity living) {
            float damage = primary.getBaseDamage(stack);
            living.hurt(player.damageSources().playerAttack(player), damage);
        } else if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos centre = ((BlockHitResult) hit).getBlockPos();
            int aoe = player.isShiftKeyDown() ? 0 : 1;
            for (int dx = -aoe; dx <= aoe; dx++) {
                for (int dy = -aoe; dy <= aoe; dy++) {
                    for (int dz = -aoe; dz <= aoe; dz++) {
                        breakExtraBlock(ctx.entity.level(), centre.offset(dx, dy, dz), player);
                    }
                }
            }
        }
        mag.useUpAmmo(stack, ctx.inventory, 10);
        ItemGunBase.setLastAnim(stack, index, GunAnimation.CYCLE);
    }

    /**
     * Original {@code XFactoryDrill.breakExtraBlock}: skips air and unbreakable blocks, otherwise
     * harvests the block with its drops (the original drill harvests every breakable block).
     */
    private static void breakExtraBlock(Level level, BlockPos pos, Player player) {
        if (level.isClientSide) return;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0F) return;
        if (level instanceof ServerLevel server) {
            server.destroyBlock(pos, true, player);
        }
    }
}
