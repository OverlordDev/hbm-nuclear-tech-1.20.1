package com.hbm.port.block.powergen2;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.network.NetworkHooks;

/**
 * Core block of the powergen2 dummyable family (steam engine, stirling variants, gas turbine,
 * heatex). Migrated to the shared dummyable layer in {@code dummyable3}: {@link IMultiblock}
 * carries each kind's exact original dimensions/offset - the gas turbine is
 * {@code MachineTurbineGas} with {@code {2, 0, 1, 1, 4, 5}}, offset 1, a port block does
 * exist port-side after all - while placement, the per-cell port masks and dismantling keep
 * the slice's own logic.
 */
final class MachineBlock extends BaseEntityBlock implements IMultiblock {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    final Machine kind;

    private static final MultiblockShape STEAM_SHAPE = new MultiblockShape(new int[]{1, 0, 5, 1, 1, 1}, 1);
    private static final MultiblockShape STIRLING_SHAPE = new MultiblockShape(new int[]{1, 0, 1, 1, 1, 1}, 1);
    private static final MultiblockShape GAS_SHAPE = new MultiblockShape(new int[]{2, 0, 1, 1, 4, 5}, 1);
    private static final MultiblockShape HEATER_SHAPE = new MultiblockShape(new int[]{0, 0, 1, 1, 1, 1}, 1);

    @Override public MultiblockShape shape() {
        return switch (this.kind) {
            case STEAM -> STEAM_SHAPE;
            case GAS -> GAS_SHAPE;
            case HEATER -> HEATER_SHAPE;
            default -> STIRLING_SHAPE;
        };
    }

    @Override public Block dummyBlock() { return Powergen2Registration.PART.get(); }

    static Properties properties() {
        return Properties.of().strength(5, 10).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops();
    }

    MachineBlock(Machine kind) {
        super(properties());
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (kind) {
            case GAS -> new GasTurbine(pos, state);
            case HEATER -> new HeatExchanger(pos, state);
            default -> new Engine(pos, state);
        };
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide && kind == Machine.GAS) return createTickerHelper(type, Powergen2Registration.GAS.get(), (world, pos, current, turbine) -> {
            if (!turbine.playing && turbine.rpm >= 10 && turbine.state != -1 && GasTurbine.clientSound != null) GasTurbine.clientSound.accept(turbine);
        });
        if (level.isClientSide) return createTickerHelper(type, Powergen2Registration.ENGINE.get(), (world, pos, current, engine) -> engine.animate());
        return (world, pos, current, entity) -> {
            if (entity instanceof Engine engine) engine.tick();
            if (entity instanceof GasTurbine turbine) turbine.tick(world.getGameTime());
            if (entity instanceof HeatExchanger heater) heater.tick(world.getGameTime());
        };
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos anchor = context.getClickedPos();
        Level level = context.getLevel();
        for (BlockPos cell : kind.cells(anchor.relative(facing, -1), facing)) {
            if (level.isOutsideBuildHeight(cell) || !level.hasChunkAt(cell) || !level.getWorldBorder().isWithinBounds(cell)
                    || !cell.equals(anchor) && !level.getBlockState(cell).canBeReplaced()) return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public void setPlacedBy(Level level, BlockPos anchor, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = anchor.relative(facing, -1);
        level.setBlock(core, state, 3);
        if (level.getBlockEntity(core) instanceof Engine engine && kind != Machine.STEAM && Engine.missing(stack)) engine.hasCog = false;
        for (BlockPos cell : kind.cells(core, facing)) {
            if (!cell.equals(core)) level.setBlock(cell, MachinePart.state(core, cell, kind.port(core, facing, cell) != 0), 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockEntity tile = level.getBlockEntity(pos);
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (tile instanceof HeatExchanger heater && stack.getItem() instanceof ItemFluidIdentifier) {
                heater.select(ItemFluidIdentifier.getPrimary(stack));
                return InteractionResult.CONSUME;
            }
        } else if (tile instanceof MenuProvider provider && player instanceof ServerPlayer server) {
            NetworkHooks.openScreen(server, provider);
            return InteractionResult.CONSUME;
        } else if (tile instanceof Engine engine && engine.repair(stack)) return InteractionResult.CONSUME;
        return InteractionResult.PASS;
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof Engine engine && !engine.hasCog) {
            for (ItemStack stack : drops) if (stack.is(asItem())) stack.getOrCreateTag().putBoolean("MissingCog", true);
        }
        return drops;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (state.is(next.getBlock())) return;
        if (!level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof MachineMenu.Owner owner) Containers.dropContents(level, pos, owner.items());
            for (BlockPos cell : kind.cells(pos, state.getValue(FACING))) {
                BlockState part = level.getBlockState(cell);
                if (part.getBlock() instanceof MachinePart && MachinePart.core(cell, part).equals(pos)) level.removeBlock(cell, false);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
