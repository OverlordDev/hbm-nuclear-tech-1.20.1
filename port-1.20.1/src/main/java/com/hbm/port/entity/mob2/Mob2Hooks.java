package com.hbm.port.entity.mob2;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Shared helpers for the mobs2 slice: data-driven ports of the original {@code ModDamageSource}
 * entries that had no port counterpart, the persisted {@code fbiMark}/{@code radMark} boss hooks
 * of {@code BossSpawnHandler}, the FBI/Drone exemptions of {@code TileEntityRadiobox}, and safe
 * sound playback for tags the original played even though its sound catalog lacked them.
 */
public final class Mob2Hooks {
    public static final ResourceKey<DamageType> BOXCAR = key("boxcar");
    public static final ResourceKey<DamageType> BOAT = key("boat");
    /** Original {@code ModDamageSource.turbofan} has damageType {@code blender}. */
    public static final ResourceKey<DamageType> TURBOFAN = key("blender");
    /** Original {@code ModDamageSource.causeCombineDamage} uses damageType {@code cmb}. */
    public static final ResourceKey<DamageType> COMBINE = key("cmb");
    /** Original {@code ModDamageSource.s_laser}. */
    public static final ResourceKey<DamageType> LASER = key("laser");
    public static final Set<String> CHOPPER_RESISTANT = Set.of("shrapnel", "nuclearBlast",
            "blackhole", "tau", "tauBlast", "subatomic", "subAtomic");

    private Mob2Hooks() { }

    private static ResourceKey<DamageType> key(String id) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(HbmPort.MOD_ID, id));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> type) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(type));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> type, Entity direct, Entity cause) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(type), direct, cause);
    }

    /** {@code EntityDamageUtil.attackEntityFromIgnoreIFrame}: retry after clearing a fresh i-frame window. */
    public static boolean attackIgnoreIFrame(LivingEntity target, DamageSource source, float amount) {
        if (target.hurt(source, amount)) return true;
        if (target.invulnerableTime > target.invulnerableDuration / 2) {
            target.invulnerableTime = 0;
            return target.hurt(source, amount);
        }
        return false;
    }

    /** {@code BossSpawnHandler.markFBI}: persisted until world time + 20 minutes. */
    public static void markFBI(Player player) {
        if (player == null || player.level().isClientSide) return;
        player.getPersistentData().putLong("fbiMark", player.level().getGameTime() + 20L * 60L * 20L);
    }

    public static long fbiMark(Player player) {
        return player.getPersistentData().getLong("fbiMark");
    }

    /** {@code HbmRegion.reactorZirnox}: eligible players are flagged for the elemental raid. */
    public static void markRad(Player player) {
        if (player == null || player.level().isClientSide) return;
        player.getPersistentData().putBoolean("radMark", true);
    }

    public static boolean hasRadMark(Player player) {
        return player.getPersistentData().getBoolean("radMark");
    }

    /** {@code TileEntityRadiobox}: FBI agents and their drones are skipped by the enervation field. */
    public static boolean radioboxExempt(Entity entity) {
        return entity instanceof EntityFBI || entity instanceof EntityFBIDrone;
    }

    /** Plays through {@link HbmSounds}; tags missing from the catalog stay silent like the original. */
    public static void tryPlay(Level level, String key, double x, double y, double z, float volume, float pitch) {
        if (level.isClientSide) return;
        try {
            HbmSounds.play(level, x, y, z, key, volume, pitch);
        } catch (IllegalArgumentException ignored) {
            // The original 1.7.10 catalog also lacked these keys (e.g. weapon.osiprShoot).
        }
    }

    public static Item item(String id) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, id));
        return item == net.minecraft.world.item.Items.AIR ? null : item;
    }

    public static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    /** Original {@code ModDamageSource.getIsTau}/{@code getIsSubatomic} equivalents. */
    public static boolean chopperResists(DamageSource source) {
        String msg = source.getMsgId();
        return CHOPPER_RESISTANT.contains(msg) || msg.startsWith("subAtomic")
                || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
    }
}
