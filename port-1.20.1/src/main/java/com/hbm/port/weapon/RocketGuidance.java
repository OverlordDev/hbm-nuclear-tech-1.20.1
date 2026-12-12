package com.hbm.port.weapon;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of the lock-on search of {@code ItemGunStinger.getLockonTarget(EntityPlayer, double, double)}
 * and of the target bookkeeping of {@code ItemGunStinger.onUpdate} / {@code
 * XFactoryRocket.LAMBDA_MISSILE_LAUNCHER_PRIMARY_PRESS}.
 *
 * <p>The original only ran the search while the aim key was held (stinger additionally needed the
 * secondary key to start locking on and 60 ticks to finish). The port has no aim or secondary
 * keybind, so the search runs on the trigger pull instead: a target in the original 150 block /
 * 10 or 20 degree cone is acquired immediately and the stinger requires that lock to fire. The
 * 60 tick progress and the {@code item.techBleep} confirmation sound are not ported.</p>
 */
public final class RocketGuidance {

    /** Original {@code getLockonTarget}: closest entity inside the cone, or null. */
    public static Entity findTarget(Player player, double distance, double angleThreshold) {
        if (player == null) return null;
        double x = player.getX();
        double y = player.getY() + player.getEyeHeight();
        double z = player.getZ();

        Vec3 delta = player.getLookAngle().scale(distance);
        Vec3 origin = new Vec3(x, y, z);
        Vec3 look = origin.add(delta);
        /* 1.7.10 Vec3.rotateAroundYDeg; Vec3.yRot takes radians. */
        Vec3 left = origin.add(delta).yRot((float) Math.toRadians(-angleThreshold)).add(0D, 10D, 0D);
        Vec3 right = origin.add(delta).yRot((float) Math.toRadians(angleThreshold)).add(0D, -10D, 0D);
        double minX = Math.min(Math.min(look.x, left.x), Math.min(right.x, origin.x));
        double minY = Math.min(Math.min(look.y, left.y), Math.min(right.y, origin.y));
        double minZ = Math.min(Math.min(look.z, left.z), Math.min(right.z, origin.z));
        double maxX = Math.max(Math.max(look.x, left.x), Math.max(right.x, origin.x));
        double maxY = Math.max(Math.max(look.y, left.y), Math.max(right.y, origin.y));
        double maxZ = Math.max(Math.max(look.z, left.z), Math.max(right.z, origin.z));

        List<Entity> entities = player.level().getEntities(player,
                new AABB(minX, minY, minZ, maxX, maxY, maxZ));
        Entity closest = null;
        double closestAngle = 360D;
        for (Entity entity : entities) {
            if (entity.getBbHeight() < 0.5F || !entity.isPickable() || entity.isSpectator()) continue;
            Vec3 toEntity = new Vec3(entity.getX() - x, entity.getY() + entity.getBbHeight() / 2D - y,
                    entity.getZ() - z);
            double product = toEntity.dot(delta);
            double bottom = toEntity.length() * delta.length();
            if (bottom == 0D) continue;
            double angle = Math.abs(Math.acos(Math.max(-1D, Math.min(1D, product / bottom))) * 180D / Math.PI);
            if (angle < closestAngle && angle < angleThreshold) {
                closestAngle = angle;
                closest = entity;
            }
        }
        return closest;
    }

    /** Acquires (or validates) the target stored in the gun NBT, like the original lock-on update. */
    public static Entity acquire(ItemStack stack, Player player, Receiver receiver) {
        double range = receiver.getLockonRange(stack);
        Entity current = player.level().getEntity(ItemGunBase.getLockonTarget(stack));
        if (current != null && current.isAlive() && !current.isRemoved()
                && player.distanceToSqr(current) <= range * range) {
            ItemGunBase.setIsLockedOn(stack, true);
            return current;
        }
        Entity target = findTarget(player, range, receiver.getLockonAngle(stack));
        if (target == null) {
            ItemGunBase.setLockonTarget(stack, -1);
            ItemGunBase.setIsLockedOn(stack, false);
            return null;
        }
        ItemGunBase.setLockonTarget(stack, target.getId());
        ItemGunBase.setIsLockedOn(stack, true);
        return target;
    }

    private RocketGuidance() { }
}
