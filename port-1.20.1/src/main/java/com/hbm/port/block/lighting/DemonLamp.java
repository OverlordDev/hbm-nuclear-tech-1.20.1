package com.hbm.port.block.lighting;

import com.hbm.port.radiation.RadiationContamination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class DemonLamp extends DirectionalBlock {
    DemonLamp() {
        super(Properties.of().strength(3).sound(SoundType.METAL).lightLevel(state -> 15).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Vec3 center = Vec3.atCenterOf(pos);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(25))) {
            Vec3 delta = entity.getEyePosition().subtract(center);
            double distance = delta.length();
            Vec3 step = delta.normalize();
            float resistance = 0;
            for (int i = 1; i < distance; i++) {
                BlockPos sample = BlockPos.containing(center.add(step.scale(i)));
                resistance += level.getBlockState(sample).getExplosionResistance(level, sample, null);
            }
            if (distance > 0) RadiationContamination.contaminate(entity, RadiationContamination.ContaminationType.CREATIVE,
                    100000F / Math.max(1F, resistance) / (float) (distance * distance));
            if (distance < 2) entity.hurt(level.damageSources().inFire(), 100F);
        }
        level.scheduleTick(pos, this, 1);
    }
}
