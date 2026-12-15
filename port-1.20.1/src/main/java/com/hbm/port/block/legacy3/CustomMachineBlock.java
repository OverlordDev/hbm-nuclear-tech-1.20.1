package com.hbm.port.block.legacy3;

import com.hbm.port.block.wands.WandsRegistration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

/** Port of {@code BlockCustomMachine}: facing block with light 15, terminal textures and structure controller. */
public class CustomMachineBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public CustomMachineBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CustomMachineEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, Legacy3Registration.CUSTOM_MACHINE_ENTITY.get(), CustomMachineEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.getBlockEntity(pos) instanceof CustomMachineEntity tile) {
            if (tile.checkStructure()) {
                if (player instanceof ServerPlayer serverPlayer) {
                    NetworkHooks.openScreen(serverPlayer,
                            new net.minecraft.world.SimpleMenuProvider((id, inv, p) -> new CustomMachineMenu(id, inv, tile),
                                    tile.getDisplayName()),
                            buf -> {
                                buf.writeBlockPos(pos);
                                buf.writeUtf(tile.machineType == null ? "" : tile.machineType);
                            });
                }
            } else if (player.getItemInHand(hand).is(WandsRegistration.WAND_S_ITEM.get())) {
                tile.buildStructure();
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        if (!(level.getBlockEntity(pos) instanceof CustomMachineEntity tile)) return;
        if (stack.hasTag() && stack.getTag().contains("machineType")) {
            tile.machineType = stack.getTag().getString("machineType");
            if (Legacy3CustomMachines.get(tile.machineType) != null) {
                tile.init();
                tile.setChanged();
            }
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof CustomMachineEntity tile) {
            ItemStack stack = new ItemStack(Legacy3Registration.CUSTOM_MACHINE_ITEM.get());
            if (tile.config != null) stack.getOrCreateTag().putString("machineType", tile.config.unlocalizedName);
            return List.of(stack);
        }
        return List.of();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult hit, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof CustomMachineEntity tile && tile.config != null) {
            ItemStack stack = new ItemStack(Legacy3Registration.CUSTOM_MACHINE_ITEM.get());
            stack.getOrCreateTag().putString("machineType", tile.config.unlocalizedName);
            return stack;
        }
        return super.getCloneItemStack(state, hit, level, pos, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof CustomMachineEntity tile) {
                for (int i = 0; i < tile.getContainerSize(); i++) {
                    if (i >= 10 && i <= 15) continue;
                    ItemStack stack = tile.getItem(i);
                    if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                            pos.getZ() + 0.5D, stack);
                }
                level.updateNeighbourForOutputSignal(pos, this);
            }
            super.onRemove(state, level, pos, next, moving);
        } else if (!state.is(next.getBlock())) {
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
