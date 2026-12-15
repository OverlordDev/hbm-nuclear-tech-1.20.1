package com.hbm.port.block.final1;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code TileEntityCyberCrab}: {@code age} counts up every server tick; once it
 * exceeds 200 with air above and a player within 25 blocks, a crab spawns if fewer than five
 * cyber crabs are in the 11x6x11 box around the block (one in five is a tesla crab), and
 * {@code age} resets whether or not a crab spawned. {@code age} is never written to NBT,
 * matching the original. Crab types are looked up by registry id; see {@link MobSpawn}.
 */
public class MeteorSpawnerBlockEntity extends BlockEntity {
    public int age;

    public MeteorSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(Final1Registration.METEOR_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MeteorSpawnerBlockEntity tile) {
        tile.tick();
    }

    /** {@code TileEntityCyberCrab.updateEntity}, server side. */
    public void tick() {
        if (level == null || level.isClientSide) return;
        age++;
        BlockPos p = worldPosition;
        if (age > 200 && level.getBlockState(p.above()).is(Blocks.AIR)
                && level.getNearestPlayer(p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 25.0, player -> true) != null) {
            AABB box = new AABB(p.getX() - 5, p.getY() - 2, p.getZ() - 5, p.getX() + 6, p.getY() + 4, p.getZ() + 6);
            int crabs = 0;
            for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
                var type = entity.getType();
                if (type == MobSpawn.type("entity_cyber_crab") || type == MobSpawn.type("entity_tesla_crab")) crabs++;
            }
            if (crabs < 5) {
                String id = level.random.nextInt(5) == 0 ? "entity_tesla_crab" : "entity_cyber_crab";
                MobSpawn.spawn(level, MobSpawn.create(level, id), p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 0F);
            }
            age = 0;
        }
    }
}
