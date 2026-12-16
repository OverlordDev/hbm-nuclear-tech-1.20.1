package com.hbm.port.machine.ammopress;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code MachineAmmoPress}, a {@code BlockDummyable} with the original footprint
 * {@code {up=1, down=0, north=0, south=0, west=1, east=1}}: three blocks on one horizontal axis,
 * two tall and one block deep, with the core in the bottom centre. As in
 * {@code MultiblockHandlerXR.rotate}, the long axis is along X when the player faces north/south
 * and along Z when the player faces east/west. Hardness 5, resistance 10, {@code block_steel}.
 */
public class AmmoPressBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final BooleanProperty ALONG_Z = BooleanProperty.create("along_z");

    public AmmoPressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ALONG_Z, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ALONG_Z);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AmmoPressEntity(pos, state); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean alongZ = context.getHorizontalDirection().getAxis() == Direction.Axis.X;
        return defaultBlockState().setValue(ALONG_Z, alongZ);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, AmmoPressRegistration.AMMO_PRESS_ENTITY.get(), AmmoPressEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos core, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) createParts(level, core, state.getValue(ALONG_Z));
    }

    public static void createParts(Level level, BlockPos core, boolean alongZ) {
        for (int part = 0; part < AmmoPressPartBlock.PART_COUNT; part++) {
            int[] offset = AmmoPressPartBlock.offset(part, alongZ);
            level.setBlock(core.offset(offset[0], offset[1], offset[2]),
                    AmmoPressRegistration.AMMO_PRESS_PART.get().defaultBlockState()
                            .setValue(AmmoPressPartBlock.PART, part).setValue(AmmoPressPartBlock.ALONG_Z, alongZ), 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AmmoPressEntity press && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, press, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, state.getValue(ALONG_Z), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes the whole structure. Contents are dropped once at the core; the broken block's loot table drops the item. */
    public static void dismantle(Level level, BlockPos core, boolean alongZ, boolean dropContents) {
        if (!level.hasChunkAt(core)) return;
        if (!DISMANTLING.get().add(core.immutable())) return;
        try {
            if (dropContents && level.getBlockEntity(core) instanceof AmmoPressEntity press) {
                Containers.dropContents(level, core, press);
            }
            if (level.getBlockState(core).is(AmmoPressRegistration.AMMO_PRESS.get())) level.removeBlock(core, false);
            for (int part = 0; part < AmmoPressPartBlock.PART_COUNT; part++) {
                int[] offset = AmmoPressPartBlock.offset(part, alongZ);
                BlockPos pos = core.offset(offset[0], offset[1], offset[2]);
                if (level.hasChunkAt(pos) && level.getBlockState(pos).is(AmmoPressRegistration.AMMO_PRESS_PART.get())) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            DISMANTLING.get().remove(core);
            if (DISMANTLING.get().isEmpty()) DISMANTLING.remove();
        }
    }

    public static boolean canPlace(Level level, BlockPos core, boolean alongZ) {
        if (level.isOutsideBuildHeight(core) || level.isOutsideBuildHeight(core.above())) return false;
        if (!level.getBlockState(core).canBeReplaced()) return false;
        if (!level.getBlockState(core.above()).canBeReplaced()) return false;
        for (int part = 0; part < AmmoPressPartBlock.PART_COUNT; part++) {
            int[] offset = AmmoPressPartBlock.offset(part, alongZ);
            if (!level.getBlockState(core.offset(offset[0], offset[1], offset[2])).canBeReplaced()) return false;
        }
        return true;
    }

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);
}
