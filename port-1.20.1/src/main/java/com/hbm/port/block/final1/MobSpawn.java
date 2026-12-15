package com.hbm.port.block.final1;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Shared helpers for the two spawner block entities. The original mob classes
 * ({@code EntityUndeadSoldier}, {@code EntityCyberCrab}, {@code EntityTeslaCrab}) are not
 * ported in this tree; spawning looks the types up by their original registry ids
 * ({@code entity_ntm_undead_soldier}, {@code entity_cyber_crab}, {@code entity_tesla_crab})
 * and is a no-op while they are absent, so no invented substitute mob is spawned.
 */
final class MobSpawn {
    private MobSpawn() { }

    static EntityType<?> type(String id) {
        return ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("hbm", id));
    }

    static Entity create(Level level, String id) {
        EntityType<?> type = type(id);
        return type == null ? null : type.create(level);
    }

    /** {@code EntityUndeadSoldier.getCanSpawnHere}: difficulty, no collision, no liquid. */
    static boolean canSpawnHere(Level level, Entity entity) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.noCollision(entity, entity.getBoundingBox())
                && !level.containsAnyLiquid(entity.getBoundingBox());
    }

    /** Original {@code onSpawnWithEgg} call site; absent mob classes have no equivalent hook. */
    static void spawn(Level level, Entity entity, double x, double y, double z, float yaw) {
        if (entity == null) return;
        entity.moveTo(x, y, z, yaw, 0F);
        level.addFreshEntity(entity);
    }

    static BlockPos offsetPos(BlockPos pos, int dx, int dy, int dz) {
        return pos.offset(dx, dy, dz);
    }
}
