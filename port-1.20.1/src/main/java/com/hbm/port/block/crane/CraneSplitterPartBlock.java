package com.hbm.port.block.crane;

import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.block.conveyor.IConveyorBelt;
import com.hbm.port.block.conveyor.IConveyorItem;
import com.hbm.port.block.conveyor.IConveyorPackage;
import com.hbm.port.block.conveyor.IEnterableBlock;
import com.hbm.port.block.multiblock.MultiblockHelper;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.phys.Vec3;

/**
 * The physical dummy cell of the conveyor splitter, migrated in {@code dummyable3}: the
 * original {@code CraneSplitter} is a two-cell {@code BlockDummyable} (dimensions
 * {@code {0, 0, 0, 0, 0, 1}}, offset 0) whose counter-clockwise neighbour is a second full
 * splitter cell carrying its own tile entity. This block is that cell: it carries a
 * {@link CraneSplitterEntity} like the original dummy metadata, and as a belt its travel
 * direction is the dummy metadata direction rotated up - clockwise of the counter-clockwise
 * neighbour direction, i.e. the core facing itself. Items entering it resolve to the core
 * splitter, whose ratios alone are used, exactly like the original {@code findCore} path.
 */
public class CraneSplitterPartBlock extends BaseEntityBlock implements IDummyPart, IConveyorBelt, IEnterableBlock, ISpecialToolable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public CraneSplitterPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraneSplitterEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_SPLITTER_ENTITY.get(), CraneBlockEntity::tick);
    }

    /** The dummy sits counter-clockwise of the core, so the core is clockwise of the dummy. */
    @Override public BlockPos coreOf(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return facing.getAxis().isHorizontal() ? pos.relative(facing.getClockWise()) : pos;
    }

    @Override public Block coreBlock() { return CraneRegistration.CRANE_SPLITTER.get(); }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return ((CraneSplitterPartBlock) state.getBlock()).coreOf(pos, state);
    }

    /** {@code CraneSplitter.getTravelDirection} for the dummy cell: facing rotated up. */
    public Direction getTravelDirection(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() != this) return Direction.NORTH;
        return state.getValue(FACING);
    }

    @Override public boolean canItemStay(BlockGetter level, BlockPos pos, Vec3 itemPos) { return true; }

    @Override public Vec3 getTravelLocation(BlockGetter level, BlockPos pos, Vec3 itemPos, double speed) {
        Direction dir = this.getTravelDirection(level, pos, itemPos);
        Vec3 snap = this.getClosestSnappingPosition(level, pos, itemPos);
        double destX = snap.x - dir.getStepX() * speed;
        double destY = snap.y - dir.getStepY() * speed;
        double destZ = snap.z - dir.getStepZ() * speed;
        double motionX = destX - itemPos.x;
        double motionY = destY - itemPos.y;
        double motionZ = destZ - itemPos.z;
        double len = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
        if (len < 1.0E-7D) return itemPos;
        return new Vec3(itemPos.x + motionX / len * speed, itemPos.y + motionY / len * speed,
                itemPos.z + motionZ / len * speed);
    }

    @Override public Vec3 getClosestSnappingPosition(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        Direction dir = this.getTravelDirection(level, pos, itemPos);
        double x = Mth.clamp(itemPos.x, pos.getX(), pos.getX() + 1.0D);
        double z = Mth.clamp(itemPos.z, pos.getZ(), pos.getZ() + 1.0D);
        double posX = pos.getX() + 0.5D;
        double posZ = pos.getZ() + 0.5D;
        if (dir.getStepX() != 0) posX = x;
        if (dir.getStepZ() != 0) posZ = z;
        return new Vec3(posX, pos.getY() + 0.25D, posZ);
    }

    @Override public boolean canItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        return this.getTravelDirection(level, pos, null) == dir;
    }

    @Override public void onItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        if (entity == null || entity.getItemStack().isEmpty()) return;
        if (MultiblockHelper.getCoreEntity(level, pos) instanceof CraneSplitterEntity splitter) {
            splitter.enterFromBelt(entity.getItemStack());
        }
    }

    @Override public boolean canPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) { return false; }

    @Override public void onPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) { }

    /** Original {@code onScrew} on the dummy cell edits the core's right ratio. */
    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, SpecialToolType tool) {
        if (MultiblockHelper.getCoreEntity(level, pos) instanceof CraneSplitterEntity splitter) {
            return splitter.adjustRatioCell(level, player, tool, true);
        }
        return false;
    }

    /** {@code BlockDummyable.onNeighborBlockChange}: an orphan dummy removes itself. */
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !moving && !level.isClientSide && !MultiblockHelper.isSafeRemove()) {
            MultiblockHelper.dismantle(level, coreOf(pos, state), coreBlock(), this, true, null);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
