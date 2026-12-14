package com.hbm.port.block.conveyor;

import com.hbm.port.material.tool.special.ISpecialToolable;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.network.BlockConveyorBase}: the shared belt plate of the six
 * conveyor blocks.
 *
 * <p>The original has no tile entity, no redstone handling and no container; every piece of state
 * lives in the 1.7.10 metadata and in the moving-item entity. The port therefore has no block
 * entity either: {@code FACING} replaces metadata {@code 2..5} and
 * {@link BendableConveyorBlock#CURVE} replaces {@code 6..13}. The original
 * {@code onEntityCollidedWithBlock} is {@link #entityInside}: a dropped {@link ItemEntity} older
 * than ten ticks is replaced by a {@link EntityMovingItem} snapped onto the belt line.</p>
 *
 * <p>Values: {@code Material.iron}, hardness 2, resistance 2 (all six {@code ModBlocks} entries
 * use {@code setHardness(2.0F).setResistance(2.0F)}), no harvest level, no explicit step sound
 * (1.7.10 {@code Block} defaults to the stone step sound), collision and outline
 * {@code (0, 0, 0, 1, 0.25, 1)}.</p>
 */
public abstract class ConveyorBlockBase extends Block implements IConveyorBelt, ISpecialToolable {
    /** {@code BlockConveyorBase}'s belt facing: the side items enter from, the original metadata. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The belt plate: {@code setBlockBounds(0, 0, 0, 1, 0.25, 1)}. */
    protected static final VoxelShape BELT_SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.25D, 1.0D);
    /** The top lift segment: {@code setBlockBounds(0, 0, 0, 1, 0.5, 1)}. */
    protected static final VoxelShape LIFT_TOP_SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 1.0D);

    protected ConveyorBlockBase(Properties properties) {
        super(properties);
    }

    /** The original belt always keeps the item; no belt variant overrides this. */
    @Override
    public boolean canItemStay(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        return true;
    }

    /** {@code BlockConveyorBase.getInputDirection}: metadata orientation, i.e. the FACING value. */
    public Direction getInputDirection(BlockState state) {
        return state.getValue(FACING);
    }

    /** {@code BlockConveyorBase.getOutputDirection}: the opposite of the input side. */
    public Direction getOutputDirection(BlockState state) {
        return this.getInputDirection(state).getOpposite();
    }

    /** {@code BlockConveyorBase.getTravelDirection}; the base belt travels opposite its facing. */
    public Direction getTravelDirection(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        return this.getInputDirection(level.getBlockState(pos));
    }

    /**
     * {@code BlockConveyorBase.getTravelLocation}. The destination is the snapping point moved one
     * speed unit against the travel direction; the item then advances exactly {@code speed} along
     * the line towards it. The zero-length guard only avoids the original's division by zero when
     * an item already sits exactly on that point.
     */
    @Override
    public Vec3 getTravelLocation(BlockGetter level, BlockPos pos, Vec3 itemPos, double speed) {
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

    @Override
    public Vec3 getClosestSnappingPosition(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        Direction dir = this.getTravelDirection(level, pos, itemPos);
        Vec3 clamped = clampToBlock(pos, itemPos);
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;
        if (dir.getStepX() != 0) x = clamped.x;
        if (dir.getStepZ() != 0) z = clamped.z;
        return new Vec3(x, pos.getY() + 0.25D, z);
    }

    /** {@code MathHelper.clamp_double(pos, x, x + 1)} for the two horizontal axes. */
    protected static Vec3 clampToBlock(BlockPos pos, Vec3 itemPos) {
        return new Vec3(Mth.clamp(itemPos.x, pos.getX(), pos.getX() + 1.0D), itemPos.y,
                Mth.clamp(itemPos.z, pos.getZ(), pos.getZ() + 1.0D));
    }

    /**
     * {@code BlockConveyorBase.onEntityCollidedWithBlock}: every dropped item older than ten ticks
     * is converted into the moving-item entity. The original checked {@code ticksExisted > 10},
     * which is {@code tickCount > 10} here.
     */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide) return;
        if (!(entity instanceof ItemEntity item) || item.tickCount <= 10 || !item.isAlive()) return;

        EntityMovingItem moving = new EntityMovingItem(level);
        moving.setItemStack(item.getItem().copy());
        Vec3 snap = this.getClosestSnappingPosition(level, pos, item.position());
        moving.setPos(snap.x, snap.y, snap.z);
        level.addFreshEntity(moving);
        item.discard();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BELT_SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return BELT_SHAPE;
    }

    /** {@code onBlockPlacedBy}: yaw 0/90/180/270 maps to the original 2/5/3/4 metadata. */
    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
