package com.hbm.port.machine.battery;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shell cell of the battery socket, the FEnSU and the BAT9000, the 1.20 equivalent of the
 * {@code BlockDummyable} dummies. Like the 1.7.10 dummies it renders the {@code block_steel}
 * texture, so the machine volume is the original steel mass rather than a hollow outline. Every
 * part stores its signed offset from the core, so the core can be resolved without knowing the
 * facing, which may already be gone when a shell is broken.
 */
public class BatteryPartBlock extends BaseEntityBlock {
    /** Offsets are stored biased because vanilla integer properties cannot be negative. */
    public static final int DX_BIAS = 4;
    public static final int DZ_BIAS = 4;
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 2 * DX_BIAS);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 9);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 2 * DZ_BIAS);
    private static final VoxelShape SHAPE = Shapes.block();

    public BatteryPartBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(DX, DX_BIAS).setValue(DY, 0).setValue(DZ, DZ_BIAS));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BatteryPartEntity(pos, state);
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(DX_BIAS - state.getValue(DX), -state.getValue(DY), DZ_BIAS - state.getValue(DZ));
    }

    /** All three machines are opened from any shell cell, like {@code standardOpenBehavior}. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof BatteryTankEntity tank) return tank.use(player, player.getItemInHand(hand));
        if (level.getBlockEntity(core) instanceof BatterySocketEntity socket) {
            player.openMenu(socket);
            return InteractionResult.CONSUME;
        }
        if (level.getBlockEntity(core) instanceof BatteryReddEntity redd) {
            player.openMenu(redd);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return 0;
        BlockEntity be = level.getBlockEntity(core);
        if (be instanceof BatterySocketEntity socket) return socket.getComparatorPower();
        if (be instanceof BatteryReddEntity redd) return redd.getComparatorPower();
        if (be instanceof BatteryTankEntity tank) return tank.getComparatorPower();
        return 0;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BatteryMultiblocks.dismantle(level, core(pos, state), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
