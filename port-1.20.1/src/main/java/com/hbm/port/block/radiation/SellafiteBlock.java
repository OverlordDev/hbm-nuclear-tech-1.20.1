package com.hbm.port.block.radiation;

import com.hbm.port.missile.MissileRegistration;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.RadiationRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class SellafiteBlock extends Block {
    static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 5);

    SellafiteBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    public static int stage(ItemStack stack) {
        CompoundTag state = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
        return state == null ? 0 : STAGE.getValue(state.getString("stage")).orElse(0);
    }

    static ItemStack stack(int stage) {
        ItemStack stack = new ItemStack(RadiationBlocksRegistration.SELLAFIELD.get());
        stack.getOrCreateTagElement(BlockItem.BLOCK_STATE_TAG).putString("stage", Integer.toString(stage));
        return stack;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return stack(state.getValue(STAGE));
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        int stage = state.getValue(STAGE);
        if (!level.isClientSide && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(RadiationRegistration.RADIATION_EFFECT.get(), 600,
                    stage < 5 ? stage : stage * 2));
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        RadiationData.increment(level, pos.getX(), pos.getY(), pos.getZ(), 0.5F * (stage + 1));
        if (random.nextInt(stage == 0 ? 25 : 15) != 0) return;
        if (stage == 0) level.setBlockAndUpdate(pos, MissileRegistration.SELLAFIELD.get().defaultBlockState());
        else level.setBlock(pos, state.setValue(STAGE, stage - 1), UPDATE_CLIENTS);
    }
}
