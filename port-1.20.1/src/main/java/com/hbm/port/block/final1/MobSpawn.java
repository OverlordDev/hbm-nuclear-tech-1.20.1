package com.hbm.port.block.final1;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Shared helpers for the two spawner block entities. The original mob registry ids
 * ({@code entity_ntm_undead_soldier}, {@code entity_cyber_crab}, {@code entity_tesla_crab}) are
 * resolved through the entity registry, so the spawners stay decoupled from the mob classes.
 * {@code entity_ntm_undead_soldier} is registered by the mobs2 slice; the {@link #finalizeSpawn}
 * helper runs the mob's {@code finalizeSpawn} (the 1.20.1 equivalent of the original
 * {@code onSpawnWithEgg(null)} call) so spawned undead soldiers receive their armor, gun and
 * zombie/skeleton type.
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

    /** Original {@code onSpawnWithEgg(null)} at the spawner call sites. */
    static void finalizeSpawn(Level level, Entity entity) {
        if (entity instanceof Mob mob && level instanceof ServerLevel server) {
            mob.finalizeSpawn(server, server.getCurrentDifficultyAt(mob.blockPosition()),
                    MobSpawnType.SPAWNER, null, null);
        }
    }

    /** Original {@code onSpawnWithEgg} call site; absent mob classes have no equivalent hook. */
    static void spawn(Level level, Entity entity, double x, double y, double z, float yaw) {
        if (entity == null) return;
        entity.moveTo(x, y, z, yaw, 0F);
        finalizeSpawn(level, entity);
        level.addFreshEntity(entity);
    }

    static BlockPos offsetPos(BlockPos pos, int dx, int dy, int dz) {
        return pos.offset(dx, dy, dz);
    }
}
