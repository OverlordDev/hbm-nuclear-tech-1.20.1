package com.hbm.port.machine.fusion;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Port of {@code BlockFusionComponent} (a {@code BlockToolConversion} with the variants
 * {@code .bscco_welded}, {@code .blanket} and {@code .motor}).
 *
 * <p>The original block has four metadata values: 0 is the plain BSCCO coil block from the
 * assembly machine, 1 is the torch-welded BSCCO coil, 2 the reactor blanket and 3 the reactor
 * piping. The three torus layers store exactly those metadata values, which the port keeps as the
 * {@link #VARIANT} property (0..3). The item chooses the variant through the stack tag written by
 * {@link FusionComponentItem}; plain placement without a tag gives variant 0.</p>
 */
public class FusionComponentBlock extends Block {
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 3);
    /** Suffixes of the original {@code addVariant} call, index = variant - 1. */
    public static final String[] SUFFIXES = {".bscco_welded", ".blanket", ".motor"};

    public FusionComponentBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VARIANT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(VARIANT, FusionComponentItem.variantOf(context.getItemInHand()));
    }

    /** The original metadata item: the variant survives mining, pick-block and drops. */
    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (!level.isClientSide) {
            Block.popResource(level, pos, FusionComponentItem.createStack(state.getValue(VARIANT), 1));
        }
    }

    @Override
    public ItemStack getCloneItemStack(net.minecraft.world.level.BlockGetter level, BlockPos pos, BlockState state) {
        return FusionComponentItem.createStack(state.getValue(VARIANT), 1);
    }
}
