package com.hbm.port.block.bomb;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.bomb.TileEntityLandmine}.
 *
 * <p>Exact trigger logic: while not primed the range and height are doubled; a world-generated mine
 * with {@code waitingForPlayer} uses 25/25 and only rearms once a player is inside that box. The mine
 * requires air above, ignores water creatures and ambient entities, and returns on the first living
 * entity — which skips the arming step, so a mine placed next to a mob stays unarmed until the mob
 * leaves its doubled trigger box. {@code "primed"} and {@code "waiting"} are the original NBT keys.</p>
 */
public class LandmineBlockEntity extends BlockEntity {
    public boolean isPrimed;
    public boolean waitingForPlayer;

    public LandmineBlockEntity(BlockPos pos, BlockState state) {
        super(ExplosivesRegistration.LANDMINE_ENTITY.get(), pos, state);
    }

    /** {@code TileEntityLandmine.updateEntity}. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, LandmineBlockEntity mine) {
        if (!(state.getBlock() instanceof LandmineBlock landmine)) return;
        double range = landmine.kind().range();
        double height = landmine.kind().height();
        if (mine.waitingForPlayer) {
            range = 25D;
            height = 25D;
        } else if (!mine.isPrimed) {
            range *= 2D;
            height *= 2D;
        }

        if (!level.getBlockState(pos.above()).isAir()) return;

        AABB box = new AABB(pos.getX() - range, pos.getY() - height, pos.getZ() - range,
                pos.getX() + range + 1D, pos.getY() + height, pos.getZ() + range + 1D);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box)) {
            MobCategory category = entity.getType().getCategory();
            if (category == MobCategory.WATER_CREATURE || category == MobCategory.AMBIENT) continue;
            if (mine.waitingForPlayer) {
                if (entity instanceof Player) {
                    mine.waitingForPlayer = false;
                    mine.setChanged();
                    return;
                }
            } else if (entity instanceof LivingEntity) {
                if (mine.isPrimed) landmine.explode(level, pos);
                return;
            }
        }

        if (!mine.isPrimed && !mine.waitingForPlayer) {
            mine.isPrimed = true;
            mine.setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("primed", this.isPrimed);
        tag.putBoolean("waiting", this.waitingForPlayer);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.isPrimed = tag.getBoolean("primed");
        this.waitingForPlayer = tag.getBoolean("waiting");
    }
}
