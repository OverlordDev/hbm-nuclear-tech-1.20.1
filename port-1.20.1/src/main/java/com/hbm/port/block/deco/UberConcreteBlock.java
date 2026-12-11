package com.hbm.port.block.deco;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Port of com.hbm.blocks.generic.BlockUberConcrete. The original stored the decay stage in the
 * block metadata and advanced it on random ticks with a chance of 1 in {@code meta + 1}; at stage
 * 15 the block vanished and was replaced by the broken variant or by falling debris. 1.20.1 has
 * no metadata, so the stage is the {@link #DAMAGE} block state property and the blockstate maps
 * each stage to the matching original texture (concrete_super, concrete_super_m0..m3).
 */
public class UberConcreteBlock extends Block {
    public static final int MAX_DAMAGE = 15;
    public static final IntegerProperty DAMAGE = IntegerProperty.create("damage", 0, MAX_DAMAGE);
    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    public UberConcreteBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(DAMAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DAMAGE);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int damage = state.getValue(DAMAGE);
        if (random.nextInt(damage + 1) > 0) return;
        if (damage < MAX_DAMAGE) {
            level.setBlock(pos, state.setValue(DAMAGE, damage + 1), 3);
            return;
        }
        level.removeBlock(pos, false);
        BlockState broken = Deco2Registration.CONCRETE_SUPER_BROKEN.get().defaultBlockState();
        if (level.getBlockState(pos.below()).isAir()) {
            level.setBlock(pos, broken, 3);
            return;
        }
        int start = random.nextInt(SIDES.length);
        for (int i = 0; i < SIDES.length; i++) {
            Direction direction = SIDES[(start + i) % SIDES.length];
            BlockPos side = pos.relative(direction);
            if (level.getBlockState(side).isAir() && level.getBlockState(side.below()).isAir()) {
                FallingBlockEntity debris = FallingBlockEntity.fall(level, side, broken);
                debris.dropItem = false;
                debris.setHurtsEntities(2.0F, 40);
                return;
            }
        }
        level.setBlock(pos, broken, 3);
    }

    /** The original listed the four horizontal sides and took the first one that could fall. */
    public static List<Direction> sides() {
        return List.of(SIDES);
    }
}
