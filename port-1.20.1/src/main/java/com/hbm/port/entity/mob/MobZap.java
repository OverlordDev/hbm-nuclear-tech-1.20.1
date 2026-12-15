package com.hbm.port.entity.mob;

import com.hbm.port.HbmPort;
import com.hbm.port.armor.ArmorUtil;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of the static {@code TileEntityTesla.zap} the tesla and taint crabs call every tick
 * ({@code EntityTeslaCrab.onLivingUpdate} / {@code EntityTaintCrab.onLivingUpdate}).
 *
 * <p>Every value is the original one: the AABB is the {@code radius} box around the origin, the
 * inner sphere test uses the static {@code TileEntityTesla.range = 10}, out-of-sight targets are
 * skipped, fellow crabs are healed (taint +15, tesla +10, cyber only targeted), creepers are
 * powered, faraday-suited players are spared and everyone else takes
 * {@code clamp(maxHealth * 0.5, 3, 20) / targets.size()} electricity damage with the
 * {@code weapon.tesla} sound on a successful hit. The returned points are the beam endpoints
 * the original renderers draw.</p>
 *
 * <p>Substitutions: {@code Library.isObstructed} becomes the port coil's collider raycast;
 * the creeper powering uses the same NBT round-trip the coil uses, as 1.20.1 exposes no
 * setter. Faraday and crab handling go through the ported {@code ArmorUtil}.</p>
 */
final class MobZap {
    private static final ResourceKey<DamageType> ELECTRICITY = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("hbm", "electricity"));
    /** {@code TileEntityTesla.range}. */
    static final double RANGE = 10.0D;
    private MobZap() { }

    static boolean faraday(Player player) {
        return ArmorUtil.checkForFaraday(player);
    }

    /** {@code MathHelper.clamp_float(e.getMaxHealth() * 0.5F, 3, 20) / targets.size()}. */
    static float damage(float maxHealth, int count) {
        return Math.min(20F, Math.max(3F, maxHealth * 0.5F)) / count;
    }

    static DamageSource electricity(Level level) {
        Holder<DamageType> holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ELECTRICITY);
        return new DamageSource(holder) {
            @Override public boolean is(TagKey<DamageType> tag) {
                return tag == DamageTypeTags.BYPASSES_ARMOR || tag == DamageTypeTags.BYPASSES_RESISTANCE
                        || tag == DamageTypeTags.BYPASSES_ENCHANTMENTS || super.is(tag);
            }
        };
    }

    /** Ignores the hurt i-frame window, like {@code attackEntityFromIgnoreIFrame}. */
    static void attackIgnoreIFrame(LivingEntity target, DamageSource source, float amount) {
        if (target.hurt(source, amount)) return;
        if (target.invulnerableTime > target.invulnerableDuration / 2) {
            target.invulnerableTime = 0;
            target.hurt(source, amount);
        }
    }

    /**
     * {@code TileEntityTesla.zap(world, x, y, z, radius, source)}. The denominator of the damage
     * formula is the full AABB candidate count, obstructed and exempt entities included.
     */
    static List<Vec3> zap(ServerLevel level, Vec3 origin, double radius, Entity source) {
        List<Vec3> targets = new ArrayList<>();
        AABB box = new AABB(origin.x - radius, origin.y - radius, origin.z - radius,
                origin.x + radius, origin.y + radius, origin.z + radius);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box);
        for (LivingEntity entity : nearby) {
            if (entity instanceof Ocelot || entity == source) continue;
            Vec3 middle = entity.position().add(0, entity.getBbHeight() / 2, 0);
            if (origin.distanceToSqr(middle) > RANGE * RANGE) continue;
            if (level.clip(new ClipContext(origin, middle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity))
                    .getType() != HitResult.Type.MISS) continue;
            ArmorUtil.CrabAction crab = ArmorUtil.crabAction(entity);
            if (crab == ArmorUtil.CrabAction.TAINT || crab == ArmorUtil.CrabAction.TESLA) {
                targets.add(entity.position().add(0, crab.targetOffsetY(), 0));
                entity.heal(crab.heal());
                continue;
            }
            if (crab == ArmorUtil.CrabAction.CYBER) {
                targets.add(middle);
                continue;
            }
            targets.add(middle);
            if (entity instanceof Creeper creeper) {
                if (!creeper.isPowered()) {
                    CompoundTag tag = new CompoundTag();
                    creeper.addAdditionalSaveData(tag);
                    tag.putBoolean("powered", true);
                    creeper.readAdditionalSaveData(tag);
                }
                continue;
            }
            if (entity instanceof Player player && faraday(player)) continue;
            if (entity.hurt(electricity(level), damage(entity.getMaxHealth(), nearby.size()))) {
                HbmSounds.play(level, middle.x, middle.y, middle.z, "weapon.tesla", 1.0F, 1.0F);
            }
        }
        return targets;
    }

    /** Unused placeholder keeping the mod id referenced by the damage key helpers above. */
    static ResourceLocation modId(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
