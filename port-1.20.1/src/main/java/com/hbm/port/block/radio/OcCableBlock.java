package com.hbm.port.block.radio;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Port of {@code com.hbm.blocks.network.BlockOpenComputersCablePaintable}. */
public class OcCableBlock extends Block implements EntityBlock, ISpecialToolable {
    static final BooleanProperty HIDDEN = BooleanProperty.create("hidden");

    OcCableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HIDDEN, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HIDDEN);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new OcCableEntity(pos, state); }

    /** Practical 1.20.1 equivalent of the original {@code renderAsNormalBlock() && block != this} check. */
    static boolean paintable(Level level, BlockPos pos, Block block, Block self) {
        if (block == null || block == self) return false;
        BlockState state = block.defaultBlockState();
        return state.getRenderShape() == RenderShape.MODEL && state.isCollisionShapeFullBlock(level, pos)
                && state.canOcclude() && !state.hasBlockEntity();
    }

    static OcCableEntity.OCColors dyeColor(ItemStack stack) {
        if (stack.getItem() instanceof DyeItem dye) {
            return switch (dye.getDyeColor()) {
                case BLACK -> OcCableEntity.OCColors.BLACK;
                case RED -> OcCableEntity.OCColors.RED;
                case GREEN -> OcCableEntity.OCColors.GREEN;
                case BROWN -> OcCableEntity.OCColors.BROWN;
                case BLUE -> OcCableEntity.OCColors.BLUE;
                case PURPLE -> OcCableEntity.OCColors.PURPLE;
                case CYAN -> OcCableEntity.OCColors.CYAN;
                case LIGHT_GRAY -> OcCableEntity.OCColors.LIGHTGRAY;
                case GRAY -> OcCableEntity.OCColors.GRAY;
                case PINK -> OcCableEntity.OCColors.PINK;
                case LIME -> OcCableEntity.OCColors.LIME;
                case YELLOW -> OcCableEntity.OCColors.YELLOW;
                case LIGHT_BLUE -> OcCableEntity.OCColors.LIGHTBLUE;
                case MAGENTA -> OcCableEntity.OCColors.MAGENTA;
                case ORANGE -> OcCableEntity.OCColors.ORANGE;
                case WHITE -> OcCableEntity.OCColors.WHITE;
            };
        }
        return null;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return InteractionResult.PASS;
        if (stack.getItem() instanceof BlockItem item) {
            Block paint = item.getBlock();
            if (paintable(level, pos, paint, this) && level.getBlockEntity(pos) instanceof OcCableEntity pipe
                    && pipe.block == null) {
                pipe.block = paint;
                pipe.meta = stack.getDamageValue() & 15;
                pipe.sync();
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        } else if (stack.is(ItemTags.create(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("forge", "dyes")))
                && level.getBlockEntity(pos) instanceof OcCableEntity pipe) {
            OcCableEntity.OCColors color = dyeColor(stack);
            pipe.setColor((color == null ? OcCableEntity.OCColors.NONE : color).getColor());
            if (!level.isClientSide) level.sendBlockUpdated(pos, state, state, 3);
        }
        return InteractionResult.PASS;
    }

    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z,
            SpecialToolType tool) {
        if (tool == SpecialToolType.SCREWDRIVER) {
            if (level.getBlockEntity(pos) instanceof OcCableEntity pipe && pipe.block != null) {
                if (!level.isClientSide) {
                    pipe.block = null;
                    pipe.sync();
                }
                return true;
            }
        }
        if (tool == SpecialToolType.DEFUSER) {
            if (!level.isClientSide) {
                BlockState state = level.getBlockState(pos);
                if (state.hasProperty(HIDDEN)) level.setBlock(pos, state.setValue(HIDDEN, !state.getValue(HIDDEN)), 3);
            }
            return true;
        }
        return false;
    }
}
