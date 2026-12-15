package com.hbm.port.item.deton;

import com.hbm.port.block.bomb.BombExplosion;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.weapon.ItemGrenadeDynamite(3)} through {@code ItemGenericGrenade} /
 * {@code ItemGrenade}: fuse 3 seconds (60 ticks), stack size 16. Right-click consumes one stick
 * (unless creative), plays the bow sound and throws the bouncy grenade entity.
 *
 * <p>The original explosion is {@code ExplosionVNT(..., 5)} with
 * {@code EntityProcessorCrossSmooth(1, 15)} and no block processor: entity damage only, no block
 * destruction. The generic explosion effect stands in for {@code ExplosionEffectWeapon}.</p>
 */
public class StickDynamiteItem extends Item {
    /** {@code new ItemGrenadeDynamite(3)} and {@code ItemGenericGrenade.getMaxTimer() == fuse * 20}. */
    public static final int FUSE_SECONDS = 3;
    public static final int FUSE_TICKS = FUSE_SECONDS * 20;
    /** {@code ItemGrenadeDynamite.explode}: radius 5, smooth damage 15, node distance 1. */
    public static final float BLAST_RADIUS = 5F;
    public static final float ENTITY_DAMAGE = 15F;

    public StickDynamiteItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        level.addFreshEntity(new DynamiteStickEntity(level, player));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 0.5F, 0.4F / (player.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    /** {@code ItemGrenadeDynamite.explode}. */
    public void explode(Entity grenade, LivingEntity thrower, Level level, double x, double y, double z) {
        BombExplosion.hurtSmooth(level, grenade, x, y, z, BLAST_RADIUS, 1F, ENTITY_DAMAGE, 1D);
        BombExplosion.effects(level, x, y, z, BLAST_RADIUS);
    }
}
