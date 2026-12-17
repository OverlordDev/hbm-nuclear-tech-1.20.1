package com.hbm.port.block.misc5;

import com.hbm.port.block.jungle.SpikesDamageType;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.generic.Spikes}: iron, hardness 2.5, resistance 5, no collision box. A living entity
 * that falls through it faster than 0.1 blocks per tick takes 100 spikes damage (bypasses armor) and the slicer
 * sound plays.
 */
public final class SpikesBlock extends Block {
    public SpikesBlock() {
        super(Properties.of().strength(2.5F, 5F).sound(SoundType.METAL).noOcclusion());
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity) || entity.getDeltaMovement().y >= -0.1D) return;
        if (entity.hurt(SpikesDamageType.of(level), 100F)) {
            HbmSounds.play(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, "entity.slicer", 1F, 1F);
        }
    }
}
