package com.hbm.port.machine.ammopress;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** Invisible shell of the ammo press; {@code part} selects one of the five original dummy cells. */
public class AmmoPressPartBlock extends BaseEntityBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 4);
    public static final BooleanProperty ALONG_Z = BooleanProperty.create("along_z");
    public static final int PART_COUNT = 5;
    /** Original footprint cells relative to the core when the long axis is X: west, east, upper west, upper centre, upper east. */
    public static final int[][] OFFSETS_X = {{-1, 0, 0}, {1, 0, 0}, {-1, 1, 0}, {0, 1, 0}, {1, 1, 0}};
    /** The same cells when {@code MultiblockHandlerXR.rotate} turns the footprint onto the Z axis. */
    public static final int[][] OFFSETS_Z = {{0, 0, -1}, {0, 0, 1}, {0, 1, -1}, {0, 1, 0}, {0, 1, 1}};

    public AmmoPressPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(ALONG_Z, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART, ALONG_Z); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AmmoPressPartEntity(pos, state); }

    public static int[] offset(int part, boolean alongZ) { return (alongZ ? OFFSETS_Z : OFFSETS_X)[part]; }

    public static BlockPos core(BlockPos pos, BlockState state) {
        int[] offset = offset(state.getValue(PART), state.getValue(ALONG_Z));
        return pos.offset(-offset[0], -offset[1], -offset[2]);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof AmmoPressEntity press) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) NetworkHooks.openScreen(serverPlayer, press, core);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            AmmoPressBlock.dismantle(level, core(pos, state), state.getValue(ALONG_Z), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
