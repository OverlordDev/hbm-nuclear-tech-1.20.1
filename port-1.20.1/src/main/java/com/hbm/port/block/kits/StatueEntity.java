package com.hbm.port.block.kits;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Port of {@code TileEntityDecoBlockAltF}: heals and feeds players within four blocks every tick. */
public class StatueEntity extends BlockEntity {
    public StatueEntity(BlockPos pos, BlockState state) {
        super(com.hbm.port.item.kits.KitRegistration.STATUE_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, StatueEntity entity) {
        if (level.isClientSide) return;
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(4.0D))) {
            if (player.position().distanceToSqr(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) > 16.0D) continue;
            player.addEffect(new MobEffectInstance(MobEffects.HEAL, 5, 99, true, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 5, 99, true, true, true));
        }
    }
}
