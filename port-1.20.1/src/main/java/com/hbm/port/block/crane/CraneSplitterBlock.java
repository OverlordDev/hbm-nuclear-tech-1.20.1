package com.hbm.port.block.crane;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import com.hbm.port.block.conveyor.IConveyorBelt;
import com.hbm.port.block.conveyor.IConveyorItem;
import com.hbm.port.block.conveyor.IConveyorPackage;
import com.hbm.port.block.conveyor.IEnterableBlock;
import com.hbm.port.block.multiblock.MultiblockHelper;
import net.minecraft.world.entity.LivingEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.blocks.network.CraneSplitter} (the original "Conveyor Splitter").
 *
 * <p>The original is a two-block {@code BlockDummyable} lying along the belt, with the core being
 * the left lane; it is both a belt and an enterable block. Migrated to a physical dummyable in
 * {@code dummyable3}: placement fills the counter-clockwise neighbour with a
 * {@link CraneSplitterPartBlock} carrying its own splitter tile entity, exactly like the
 * original dummy metadata cell. The belt travel direction of the core is the core's
 * {@code orientation.getRotation(UP)} (clockwise of the facing, as in the bendable belts),
 * items enter from that side, are split by {@link CraneSplitterEntity#enterFromBelt}, and the
 * two halves are re-spawned snapped with the original splitter snapping formula - the left
 * half on this cell, the right half on the physical dummy cell. Packages never enter.</p>
 */
public class CraneSplitterBlock extends CraneBlock implements IConveyorBelt, IEnterableBlock, IMultiblock {
    /** Original {@code getDimensions() {0, 0, 0, 0, 0, 1}} with {@code getOffset() 0}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{0, 0, 0, 0, 0, 1}, 0);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public net.minecraft.world.level.block.Block dummyBlock() { return CraneRegistration.CRANE_SPLITTER_PART.get(); }

    public CraneSplitterBlock(Properties properties) { super(properties); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraneSplitterEntity(pos, state);
    }

    /** The original dummyable places horizontally, like the partitioner; a blocked dummy cell refuses placement. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction facing = player == null ? Direction.NORTH : Direction.fromYRot(player.getYRot()).getOpposite();
        if (!facing.getAxis().isHorizontal()) facing = Direction.NORTH;
        BlockPos anchor = context.getClickedPos();
        if (!SHAPE.canPlace(context.getLevel(), anchor, anchor, facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    /** {@code fillSpace}: the counter-clockwise neighbour becomes the physical dummy cell. */
    @Override public void setPlacedBy(Level level, BlockPos anchor, BlockState state, @Nullable LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        if (!facing.getAxis().isHorizontal()) return;
        BlockPos dummy = anchor.relative(facing.getCounterClockWise());
        level.setBlock(dummy, CraneRegistration.CRANE_SPLITTER_PART.get().defaultBlockState()
                .setValue(CraneSplitterPartBlock.FACING, facing), 3);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                MultiblockHelper.dismantle(level, pos, this, CraneRegistration.CRANE_SPLITTER_PART.get(), false, state);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, com.hbm.port.material.tool.special.SpecialToolType tool) {
        if (!(level.getBlockEntity(pos) instanceof CraneSplitterEntity splitter)) return false;
        return splitter.adjustRatioCell(level, player, tool, false);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_SPLITTER_ENTITY.get(), CraneBlockEntity::tick);
    }

    /** {@code CraneSplitter.getTravelDirection} for the core cell: facing rotated UP (clockwise). */
    public Direction getTravelDirection(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() != this) return Direction.NORTH; // dummy-cell safety net; see CraneSplitterEntity
        Direction facing = state.getValue(FACING);
        return facing.getAxis().isHorizontal() ? facing.getClockWise() : facing;
    }

    @Override public boolean canItemStay(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        return true;
    }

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
        if (level.getBlockEntity(pos) instanceof CraneSplitterEntity splitter) {
            splitter.enterFromBelt(entity.getItemStack());
        }
    }

    @Override public boolean canPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        return false;
    }

    @Override public void onPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) { }
}
