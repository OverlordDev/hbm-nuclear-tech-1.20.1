package com.hbm.port.block.machines5;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

final class MachineBlock extends BaseEntityBlock {
    // Linear cell index, shifted so the bottom centre is always state zero.
    static final IntegerProperty CELL = IntegerProperty.create("cell", 0, 9 * 9 * 13 - 1);
    final String model;
    final int radius, height, width, volume;

    MachineBlock(String model, int radius, int height, int hardness, int resistance) {
        super(Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion());
        this.model = model;
        this.radius = radius;
        this.height = height;
        width = 2 * radius + 1;
        volume = width * width * height;
        registerDefaultState(defaultBlockState().setValue(CELL, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(CELL); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    BlockPos offset(int cell) {
        int i = (cell + radius * (width + 1)) % volume;
        return new BlockPos(i % width - radius, i / width / width, i / width % width - radius);
    }

    boolean port(BlockPos p) {
        int x = Math.abs(p.getX()), z = Math.abs(p.getZ());
        if (height == 1 || p.getY() != 0 && !(height == 12 && p.getY() == 11)) return false;
        if (height == 9) return x == 1 && z == 1;
        return Math.max(x, z) == radius && (Math.min(x, z) == 0 || radius == 4 && Math.min(x, z) == 3);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(CELL) == 0) return new MachineEntity(pos, state);
        return port(offset(state.getValue(CELL))) ? new MachinePort(pos, state) : null;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (height == 1 || state.getValue(CELL) != 0) return null;
        return createTickerHelper(type, Machines5Registration.ENTITY.get(), (world, pos, block, entity) -> {
            if (world.isClientSide) MachineRenderer.animate(entity);
            else entity.tick();
        });
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos core = context.getClickedPos().relative(context.getHorizontalDirection(), radius);
        int origin = 0;
        for (int i = 0; i < volume; i++) {
            BlockPos p = core.offset(offset(i));
            if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p) || !level.getBlockState(p).canBeReplaced()) return null;
            if (p.equals(context.getClickedPos())) origin = i;
        }
        return defaultBlockState().setValue(CELL, origin);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = pos.subtract(offset(state.getValue(CELL)));
        for (int i = 0; i < volume; i++) level.setBlock(core.offset(offset(i)), state.setValue(CELL, i), UPDATE_ALL);
        if (height == 9 && stack.getTagElement("tanks") != null && level.getBlockEntity(core) instanceof MachineEntity entity) {
            entity.readTanks(stack.getTagElement("tanks"));
            entity.setChanged();
        }
    }

    MachineEntity root(Level level, BlockPos pos, BlockState state) {
        BlockPos core = pos.subtract(offset(state.getValue(CELL)));
        return level.getBlockEntity(core) instanceof MachineEntity m && m.machine == this ? m : null;
    }

    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(CELL) != 0 && root(level, pos, state) instanceof MachineEntity) {
            level.destroyBlock(pos.subtract(offset(state.getValue(CELL))), false);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (state.is(next.getBlock())) return;
        if (!level.isClientSide) {
            if (state.getValue(CELL) == 0) {
                if (level.getBlockEntity(pos) instanceof MachineEntity m && m.vacuum) Containers.dropContents(level, pos, m.inventory);
                super.onRemove(state, level, pos, next, moved);
                for (int i = 1; i < volume; i++) {
                    BlockPos p = pos.offset(offset(i));
                    if (level.getBlockState(p) == state.setValue(CELL, i)) level.removeBlock(p, false);
                }
                return;
            }
            BlockPos core = pos.subtract(offset(state.getValue(CELL)));
            if (level.getBlockState(core) == defaultBlockState()) level.destroyBlock(core, true);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (state.getValue(CELL) != 0) return List.of();
        var drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineEntity m && m.vacuum) {
            for (var tank : m.tanks) if (tank.getFill() > 0) {
                for (var stack : drops) if (stack.is(asItem())) m.writeTanks(stack.getOrCreateTagElement("tanks"));
                break;
            }
        }
        return drops;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        var entity = root(level, pos, state);
        if (entity == null) return InteractionResult.PASS;
        var stack = player.getItemInHand(hand);
        if (entity.vacuum) {
            if (player instanceof ServerPlayer server) NetworkHooks.openScreen(server, new SimpleMenuProvider(
                    (id, inv, p) -> new VacuumMenu(id, inv, entity), Component.translatable("container.vacuumDistill")), entity.getBlockPos());
        } else if (entity.geo && stack.getItem() instanceof ItemFluidIdentifier) {
            if (!level.isClientSide) {
                var fluid = ItemFluidIdentifier.getPrimary(stack);
                entity.tanks[0].setTankType(fluid);
                entity.setChanged();
                player.sendSystemMessage(Component.literal("Changed type to ").append(Component.translatable(fluid.getUnlocalizedName())).append("!"));
            }
        } else return InteractionResult.PASS;
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
