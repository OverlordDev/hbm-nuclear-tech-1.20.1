package com.hbm.port.block.radiation;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

final class WasteLeaves extends Block {
    private static final ResourceLocation LAYER = new ResourceLocation(HbmPort.MOD_ID, "leaves_layer");

    WasteLeaves() {
        super(Properties.of().strength(0.1F, 0).sound(SoundType.GRASS).noOcclusion().randomTicks());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(30) != 0) return;
        level.removeBlock(pos, false);
        if (!level.isEmptyBlock(pos.below())) return;
        Block layer = ForgeRegistries.BLOCKS.getValue(LAYER);
        if (layer == null || layer == Blocks.AIR) return;
        FallingBlockEntity leaves = FallingBlockEntity.fall(level, pos, layer.defaultBlockState());
        leaves.time = 2;
        leaves.dropItem = false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(7) == 0 && level.isEmptyBlock(pos.below())) {
            level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), pos.getX() + random.nextDouble(),
                    pos.getY() - 0.05, pos.getZ() + random.nextDouble(), 0, 0, 0);
        }
    }
}
