package com.hbm.port.block.lighting;

import com.hbm.port.entity.glyphid.EntityGlyphid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

class BlockLantern extends Block {
    static final IntegerProperty PART = IntegerProperty.create("part", 0, 4);

    BlockLantern(int light) {
        super(Properties.of().strength(3).sound(SoundType.METAL).noOcclusion().lightLevel(state -> light));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (int i = 1; i <= 4; i++) {
            if (level.isOutsideBuildHeight(pos.above(i)) || !level.getBlockState(pos.above(i)).canBeReplaced()) return null;
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        for (int i = 1; i <= 4; i++) level.setBlockAndUpdate(pos.above(i), state.setValue(PART, i));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        super.onRemove(state, level, pos, next, moving);
        if (next.is(this) || level.isClientSide) return;
        BlockPos base = pos.below(state.getValue(PART));
        for (int i = 0; i <= 4; i++) {
            BlockPos part = base.above(i);
            BlockState other = level.getBlockState(part);
            if (other.is(this) && other.getValue(PART) == i) level.removeBlock(part, false);
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && state.getValue(PART) == 0) level.scheduleTick(pos, this, 20 - (int) (level.getGameTime() % 20));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Vec3 center = Vec3.atCenterOf(pos).add(0, 5, 0);
        for (EntityGlyphid bug : level.getEntitiesOfClass(EntityGlyphid.class, new AABB(center, center).inflate(7.5))) {
            bug.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
        }
        level.scheduleTick(pos, this, 20);
    }
}
