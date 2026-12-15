package com.hbm.port.block.gases;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.material.medical.MedicalRegistration;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockGasRadonTomb}: colour (0.1, 0.3, 0.1), 1/3 UP else DOWN, horizontal
 * fallback. Living entities lose radaway and radx, receive 0.5 RAD with RAD_BYPASS and 10 asbestos
 * with no protection check. Per tick: 1/10 chance to turn grass below into coarse dirt (1/5) or
 * waste_earth (4/5) and to clear original plant/leaves materials (non-solid blocks); 1/600 chance
 * to dissipate.
 */
public class GasRadonTombBlock extends GasBlock {
    /** 1.7.10 Material.grass/leaves/plants/vine blocks that are not normal cubes. */
    private static final Set<Block> TOMB_FLORA = Set.of(Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN,
            Blocks.DEAD_BUSH, Blocks.VINE, Blocks.GLOW_LICHEN, Blocks.LILY_PAD, Blocks.SUGAR_CANE,
            Blocks.MELON_STEM, Blocks.PUMPKIN_STEM, Blocks.ATTACHED_MELON_STEM, Blocks.ATTACHED_PUMPKIN_STEM,
            Blocks.NETHER_WART, Blocks.COCOA, Blocks.SWEET_BERRY_BUSH, Blocks.SEAGRASS, Blocks.TALL_SEAGRASS,
            Blocks.KELP, Blocks.KELP_PLANT, Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM, Blocks.CRIMSON_FUNGUS,
            Blocks.WARPED_FUNGUS, Blocks.CRIMSON_ROOTS, Blocks.WARPED_ROOTS, Blocks.NETHER_SPROUTS,
            Blocks.TWISTING_VINES, Blocks.TWISTING_VINES_PLANT, Blocks.WEEPING_VINES, Blocks.WEEPING_VINES_PLANT,
            Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT, Blocks.SPORE_BLOSSOM, Blocks.HANGING_ROOTS,
            Blocks.PINK_PETALS, Blocks.TORCHFLOWER, Blocks.PITCHER_PLANT, Blocks.SMALL_DRIPLEAF,
            Blocks.BIG_DRIPLEAF_STEM, Blocks.BAMBOO_SAPLING);

    public GasRadonTombBlock(Properties properties) {
        super(0.1F, 0.3F, 0.1F, properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) return;
        living.removeEffect(MedicalRegistration.RADAWAY_EFFECT.get());
        living.removeEffect(MedicalRegistration.RADX_EFFECT.get());
        RadiationContamination.contaminate(living, ContaminationType.RAD_BYPASS, 0.5F);
        GasExposure.incrementAsbestos(living, 10);
    }

    @Override
    public Direction getFirstDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) return Direction.UP;
        return Direction.DOWN;
    }

    @Override
    public Direction getSecondDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return randomHorizontal(random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide) {
            if (random.nextInt(10) == 0) {
                BlockPos below = pos.below();
                BlockState belowState = level.getBlockState(below);
                Block block = belowState.getBlock();
                if (block == Blocks.GRASS_BLOCK) {
                    if (random.nextInt(5) == 0) {
                        level.setBlockAndUpdate(below, Blocks.COARSE_DIRT.defaultBlockState());
                    } else {
                        level.setBlockAndUpdate(below, DecoRegistration.WASTE_EARTH.get().defaultBlockState());
                    }
                }
                if (isTombFlora(belowState) && !belowState.isSolidRender(level, below)) {
                    level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
            if (random.nextInt(600) == 0) {
                removeGas(level, pos);
                return;
            }
        }
        super.tick(state, level, pos, random);
    }

    /** Original {@code Material.grass/leaves/plants/vine && !isNormalCube()} mapped to 1.20.1 tags/blocks. */
    static boolean isTombFlora(BlockState state) {
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.CROPS)
                || state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.TALL_FLOWERS)) {
            return true;
        }
        return TOMB_FLORA.contains(state.getBlock());
    }
}
