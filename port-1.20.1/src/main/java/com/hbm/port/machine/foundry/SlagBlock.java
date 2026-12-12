package com.hbm.port.machine.foundry;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.generic.BlockDynamicSlag}. The original coloured the texture with a
 * per-material RGB mutator; the port keeps the slag texture and stores the material only in NBT.
 */
public class SlagBlock extends BaseEntityBlock {
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 16);

    public SlagBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILL, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FILL); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SlagEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, pos, st, entity) -> {
            if (entity instanceof SlagEntity slag) slag.tickServer();
        };
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int fill = Math.max(1, state.getValue(FILL));
        return Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, fill / 16.0D, 1.0D);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof SlagEntity slag
                && slag.material != null && slag.amount > 0) {
            Block.popResource(level, pos, ItemScraps.create(new MoltenStack(slag.material, slag.amount)));
            slag.amount = 0;
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public void playerDestroy(Level level, net.minecraft.world.entity.player.Player player, BlockPos pos,
            BlockState state, @Nullable BlockEntity entity, net.minecraft.world.item.ItemStack tool) {
        // Drops come from onRemove so explosion/piston removal keeps the material too.
    }
}
