package com.hbm.port.block.tanks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

final class VentBlock extends BaseEntityBlock {
    enum Kind { CHLORINE, CLOUD, PINK, SEAL }
    private static final Direction[] WALK = {Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN, Direction.SOUTH, Direction.NORTH};
    private static final ResourceLocation CHLORINE_GAS = new ResourceLocation("hbm", "chlorine_gas");
    final Kind kind;

    VentBlock(Kind kind) {
        super(Properties.of().strength(5, 10).requiresCorrectToolForDrops());
        this.kind = kind;
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new VentEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, TanksRegistration.VENT.get(), VentEntity::tick);
    }

    static final class VentEntity extends BlockEntity {
        final RandomSource random = RandomSource.create();

        VentEntity(BlockPos pos, BlockState state) { super(TanksRegistration.VENT.get(), pos, state); }

        static void tick(Level level, BlockPos pos, BlockState state, VentEntity vent) {
            if (!level.hasNeighborSignal(pos)) return;
            Kind kind = ((VentBlock) state.getBlock()).kind;
            if (kind == Kind.SEAL) {
                spread(level, pos, level.random);
                return;
            }
            double width = kind == Kind.CHLORINE ? 1.5 : kind == Kind.CLOUD ? 1.75 : 2;
            Vec3 offset = new Vec3(vent.random.nextGaussian(), vent.random.nextGaussian(), vent.random.nextGaussian()).scale(width);
            BlockPos target = pos.offset((int) offset.x, (int) offset.y, (int) offset.z);
            if (!level.getBlockState(target).isRedstoneConductor(level, target)) {
                level.addFreshEntity(new VentCloud(level, target, kind, offset.scale(.5)));
            }
        }
    }

    static Block gas() {
        return ForgeRegistries.BLOCKS.containsKey(CHLORINE_GAS) ? ForgeRegistries.BLOCKS.getValue(CHLORINE_GAS) : TanksRegistration.GAS.get();
    }

    static void spread(Level level, BlockPos pos, RandomSource random) {
        Block gas = gas();
        for (int index = 0; index <= 50; index++) {
            BlockState state = level.getBlockState(pos);
            if (state.canBeReplaced()) level.setBlockAndUpdate(pos, gas.defaultBlockState());
            state = level.getBlockState(pos);
            if (!state.is(gas) && !state.is(TanksRegistration.SEAL.get())) break;
            pos = pos.relative(WALK[random.nextInt(6)]);
        }
    }
}
