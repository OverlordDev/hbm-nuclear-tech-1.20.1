package com.hbm.port.item.armorfood;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.armor.ArmorUtil;
import com.hbm.port.material.armor.powered.PoweredArmorHandler;
import com.hbm.port.material.armor.powered.PoweredArmorItem;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code ItemModTesla} ({@code back_tesla}): chestplate-only mod. Every tick the
 * original called {@code TileEntityTesla.zap} at the wearer's position (y + 1.25, radius 5)
 * when the piece and the whole electric suit are powered, and had a one-in-five chance to spend
 * one charge ({@code armor.damageItem(1, entity)}). The port reuses the exact ported zap logic
 * of the tesla coil; the placed-mod renderer ({@code ModelBackTesla}) is client-only and omitted.
 */
public class BackTeslaItem extends ArmorModItem {
    private static final ResourceKey<DamageType> ELECTRICITY = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("hbm", "electricity"));
    /** {@code TileEntityTesla.range}. */
    private static final double RANGE = 10.0D;
    private final List<Vec3> targets = new ArrayList<>();

    public BackTeslaItem() {
        super(ArmorModHandler.plate_only, false, true, false, false);
    }

    public List<Vec3> targets() {
        return List.copyOf(targets);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Zaps nearby entities (requires full electric set)")
                .withStyle(ChatFormatting.YELLOW));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (zaps nearby entities)")
                .withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide || !(entity instanceof Player player)) return;
        if (!(armor.getItem() instanceof PoweredArmorItem)) return;
        if (PoweredArmorHandler.wornSet(player) == null) return;
        targets.clear();
        targets.addAll(zap((ServerLevel) entity.level(),
                new Vec3(player.getX(), player.getY() + 1.25D, player.getZ()), 5D, player));
        if (!targets.isEmpty() && player.getRandom().nextInt(5) == 0) {
            armor.hurtAndBreak(1, player, broken -> { });
        }
    }

    /** {@code TileEntityTesla.zap(world, x, y, z, radius, source)}. */
    static List<Vec3> zap(ServerLevel level, Vec3 origin, double radius, Entity source) {
        List<Vec3> result = new ArrayList<>();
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
                result.add(entity.position().add(0, crab.targetOffsetY(), 0));
                entity.heal(crab.heal());
                continue;
            }
            if (crab == ArmorUtil.CrabAction.CYBER) {
                result.add(middle);
                continue;
            }
            result.add(middle);
            if (entity instanceof Creeper creeper) {
                if (!creeper.isPowered()) {
                    CompoundTag tag = new CompoundTag();
                    creeper.addAdditionalSaveData(tag);
                    tag.putBoolean("powered", true);
                    creeper.readAdditionalSaveData(tag);
                }
                continue;
            }
            if (entity instanceof Player player && ArmorUtil.checkForFaraday(player)) continue;
            if (entity.hurt(electricity(level), damage(entity.getMaxHealth(), nearby.size()))) {
                HbmSounds.play(level, middle.x, middle.y, middle.z, "weapon.tesla", 1.0F, 1.0F);
            }
        }
        return result;
    }

    private static float damage(float maxHealth, int count) {
        return Math.min(20F, Math.max(3F, maxHealth * 0.5F)) / count;
    }

    private static DamageSource electricity(ServerLevel level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ELECTRICITY)) {
            @Override public boolean is(TagKey<DamageType> tag) {
                return tag == DamageTypeTags.BYPASSES_ARMOR || tag == DamageTypeTags.BYPASSES_RESISTANCE
                        || tag == DamageTypeTags.BYPASSES_ENCHANTMENTS || super.is(tag);
            }
        };
    }
}
