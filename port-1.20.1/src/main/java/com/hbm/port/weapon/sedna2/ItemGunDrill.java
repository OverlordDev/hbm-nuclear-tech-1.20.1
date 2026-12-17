package com.hbm.port.weapon.sedna2;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.armor.DamageResistanceHandler;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.ItemGunStandard;
import com.hbm.port.weapon.Receiver;
import com.hbm.port.weapon.mods.WeaponModDrill;
import com.hbm.port.weapon.mods.WeaponModManager;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code com.hbm.items.weapon.sedna.impl.ItemGunDrill}. Keeps the 4000 mB liquid-engine
 * magazine (gasoline, leaded gasoline, coal gas, leaded coal gas), 10 mB per use, 3x3x3 block
 * break (centre only while sneaking), 10 damage to living entities, the {@code IFillableItem}
 * helpers and the {@code IBatteryItem} methods that the electric-engine mod charges. The four
 * drill-bit mods supply reach, damage, DT negation, piercing, AoE, harvest level and the fuel
 * engine replacements through {@link WeaponModManager}.
 */
public class ItemGunDrill extends ItemGunStandard implements IBatteryItem, com.hbm.port.api.fluid.IFillableItem {
    public ItemGunDrill(Properties properties, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmmoAmount, GunConfig... configs) {
        super(properties, quality, defaultAmmo, defaultAmmoAmount, configs);
    }

    private MagazineLiquidEngine engine(ItemStack stack) {
        IMagazine magazine = ((ItemGunBase) stack.getItem()).getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);
        return magazine instanceof MagazineLiquidEngine liquid ? liquid : null;
    }

    private MagazineElectricEngine electricEngine(ItemStack stack) {
        IMagazine magazine = ((ItemGunBase) stack.getItem()).getConfig(stack, 0).getReceivers(stack)[0]
                .getMagazine(stack);
        return magazine instanceof MagazineElectricEngine electric ? electric : null;
    }

    /** Original {@code acceptsFluid(FluidType, ItemStack)}. */
    public boolean acceptsFluid(HbmFluid type, ItemStack stack) {
        MagazineLiquidEngine engine = engine(stack);
        return engine != null && engine.accepts(type);
    }

    /** Original {@code tryFill}: up to 50 mB per call, never past the engine capacity. The original
     * filled regardless of the passed fluid type (callers gate on {@link #acceptsFluid}); with no
     * liquid engine it returned 0. */
    public int tryFill(HbmFluid type, int amount, ItemStack stack) {
        MagazineLiquidEngine engine = engine(stack);
        if (engine == null) return 0;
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

    /* ---------------- original XFactoryDrill mod accessors ---------------- */

    /** {@code XFactoryDrill.getModdableReach(stack, 5.0D)}. */
    public static double getReach(ItemStack stack) {
        return WeaponModManager.eval(5.0D, stack, WeaponModDrill.D_REACH, stack.getItem(), 0);
    }

    /** {@code XFactoryDrill.getModdableDTNegation(stack, 2F)}. */
    public static float getDTNegation(ItemStack stack) {
        return WeaponModManager.eval(2F, stack, WeaponModDrill.F_DTNEG, stack.getItem(), 0);
    }

    /** {@code XFactoryDrill.getModdablePiercing(stack, 0.15F)}. */
    public static float getPiercing(ItemStack stack) {
        return WeaponModManager.eval(0.15F, stack, WeaponModDrill.F_PIERCE, stack.getItem(), 0);
    }

    /** {@code XFactoryDrill.getModdableAoE(stack, 1)}. */
    public static int getAoe(ItemStack stack) {
        return WeaponModManager.eval(1, stack, WeaponModDrill.I_AOE, stack.getItem(), 0);
    }

    /** {@code XFactoryDrill.getModdableHarvestLevel(stack, ToolMaterial.IRON.getHarvestLevel())}. */
    public static int getHarvestLevel(ItemStack stack) {
        return WeaponModManager.eval(2, stack, WeaponModDrill.I_HARVEST, stack.getItem(), 0);
    }

    /* ---------------- IBatteryItem: delegates to MagazineElectricEngine ---------------- */

    @Override
    public void chargeBattery(ItemStack stack, long amount) {
        MagazineElectricEngine engine = electricEngine(stack);
        if (engine != null) {
            engine.setAmount(stack, Math.min(engine.capacity, engine.getAmount(stack, null) + (int) amount));
        }
    }

    @Override
    public void setCharge(ItemStack stack, long amount) {
        MagazineElectricEngine engine = electricEngine(stack);
        if (engine != null) engine.setAmount(stack, (int) amount);
    }

    @Override
    public void dischargeBattery(ItemStack stack, long amount) {
        MagazineElectricEngine engine = electricEngine(stack);
        if (engine != null) {
            engine.setAmount(stack, Math.max(0, engine.getAmount(stack, null) - (int) amount));
        }
    }

    @Override
    public long getCharge(ItemStack stack) {
        MagazineElectricEngine engine = electricEngine(stack);
        return engine == null ? 0 : engine.getAmount(stack, null);
    }

    @Override
    public long getMaxCharge(ItemStack stack) {
        MagazineElectricEngine engine = electricEngine(stack);
        return engine == null ? 0 : engine.getCapacity(stack);
    }

    @Override public long getChargeRate(ItemStack stack) { return 50_000; }
    @Override public long getDischargeRate(ItemStack stack) { return 0; }

    /** Original {@code LAMBDA_DRILL_FIRE}: {@code doStandardFire(stack, ctx, CYCLE, true)}. */
    public static final BiConsumer<ItemStack, LambdaContext> LAMBDA_DRILL_FIRE = (stack, ctx) ->
            doStandardFire(stack, ctx);

    public static void doStandardFire(ItemStack stack, LambdaContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return;
        int index = ctx.configIndex;
        Receiver primary = ctx.config.getReceivers(stack)[0];
        IMagazine mag = primary.getMagazine(stack);
        HitResult hit = player.pick(getReach(stack), 0.0F, false);
        if (hit.getType() == HitResult.Type.ENTITY && ((EntityHitResult) hit).getEntity() instanceof LivingEntity living) {
            float damage = primary.getBaseDamage(stack);
            DamageResistanceHandler.attackFromNT(living, player.damageSources().playerAttack(player), damage,
                    getDTNegation(stack), getPiercing(stack));
        } else if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos centre = ((BlockHitResult) hit).getBlockPos();
            int aoe = player.isShiftKeyDown() ? 0 : getAoe(stack);
            breakExtraBlock(ctx.entity.level(), centre, player, stack);
            for (int dx = -aoe; dx <= aoe; dx++) {
                for (int dy = -aoe; dy <= aoe; dy++) {
                    for (int dz = -aoe; dz <= aoe; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        breakExtraBlock(ctx.entity.level(), centre.offset(dx, dy, dz), player, stack);
                    }
                }
            }
        }
        int ammoToUse = WeaponModManager.hasUpgrade(stack, 0, WeaponModManager.ID_ENGINE_ELECTRIC) ? 1_000 : 10;
        mag.useUpAmmo(stack, ctx.inventory, ammoToUse);
        ItemGunBase.setLastAnim(stack, index, GunAnimation.CYCLE);
    }

    /**
     * Original {@code XFactoryDrill.breakExtraBlock}: skips air and unbreakable blocks, otherwise
     * harvests the block with its drops. The gun stack is passed as the harvesting tool so the
     * Magnet/Sifter fortune enchantment applies to the drops.
     */
    private static void breakExtraBlock(Level level, BlockPos pos, Player player, ItemStack tool) {
        if (level.isClientSide) return;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0F) return;
        if (level instanceof ServerLevel server) {
            for (ItemStack drop : Block.getDrops(state, server, pos, null, player, tool)) {
                if (!drop.isEmpty()) net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5D,
                        pos.getY() + 0.5D, pos.getZ() + 0.5D, drop);
            }
            server.removeBlock(pos, false);
        }
    }
}
