package com.hbm.port.block.miscmat;

import com.hbm.port.block.deco.DecoRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * {@code block_meteor_molten}: BlockOre(Material.rock, true).noFortune(), hardness 15,
 * resistance 360, light 0.75 (11), stone sound. Random tick cools it to {@code block_meteor_cobble}
 * with the 0.5 "random.fizz" sound; walking burns for 5 seconds; player destruction leaves lava;
 * {@code getItemDropped} returns null (empty loot table).
 */
final class MoltenMeteor extends Block {
    MoltenMeteor() {
        super(MiscMatRegistration.solid(15F, 360F).lightLevel(state -> 11).randomTicks());
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        entity.setSecondsOnFire(5);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlockAndUpdate(pos, DecoRegistration.BLOCK_METEOR_COBBLE.get().defaultBlockState());
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                2.6F + (random.nextFloat() - random.nextFloat()) * 0.8F);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean harvest, FluidState fluid) {
        boolean removed = super.onDestroyedByPlayer(state, level, pos, player, harvest, fluid);
        if (removed && !level.isClientSide) level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
        return removed;
    }
}
