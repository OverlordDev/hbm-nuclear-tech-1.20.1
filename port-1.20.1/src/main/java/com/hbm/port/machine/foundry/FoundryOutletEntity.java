package com.hbm.port.machine.foundry;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code TileEntityFoundryOutlet}: material filter with invert, redstone invert, and a
 * four-block downward pour through the facing face. Capacity is 0 like the original.
 */
public class FoundryOutletEntity extends BlockEntity implements FoundryAcceptor {
    @Nullable public MoltenMaterial filter;
    public boolean invertFilter;
    public boolean invertRedstone;

    public FoundryOutletEntity(BlockPos pos, BlockState state) {
        this(FoundryRegistration.FOUNDRY_OUTLET_ENTITY, pos, state);
    }

    protected FoundryOutletEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public boolean isClosed() {
        return level != null && (invertRedstone ^ level.hasNeighborSignal(worldPosition));
    }

    public void tickServer() {
        // The original only re-renders the lock icon here; there is no state to advance.
    }

    @Nullable public BlockHitResult clip(Level level) {
        return FoundryUtil.clipDown(level, worldPosition.getX() + 0.5, worldPosition.getY() - 0.125,
                worldPosition.getZ() + 0.5, 3.75D);
    }

    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return false;
    }

    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return stack;
    }

    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        if (filter != null && (filter != stack.material ^ invertFilter)) return false;
        if (isClosed()) return false;
        Direction facing = getBlockState().getValue(FoundryOutletBlock.FACING);
        if (side != facing.getOpposite()) return false;

        BlockHitResult hit = clip(level);
        if (hit == null) return false;
        FoundryAcceptor acceptor = FoundryUtil.acceptorAt(level, hit.getBlockPos());
        if (acceptor == null) return false;
        return acceptor.canAcceptPartialPour(level, hit.getBlockPos(), hit.getLocation().x, hit.getLocation().y,
                hit.getLocation().z, Direction.UP, stack);
    }

    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        BlockHitResult hit = clip(level);
        if (hit == null) return stack;
        FoundryAcceptor acceptor = FoundryUtil.acceptorAt(level, hit.getBlockPos());
        if (acceptor == null) return stack;
        return acceptor.pour(level, hit.getBlockPos(), hit.getLocation().x, hit.getLocation().y,
                hit.getLocation().z, Direction.UP, stack);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        invertRedstone = tag.getBoolean("invert");
        invertFilter = tag.getBoolean("invertFilter");
        filter = MoltenMaterials.byId(tag.getShort("filter"));
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("invert", invertRedstone);
        tag.putBoolean("invertFilter", invertFilter);
        tag.putShort("filter", (short) (filter == null ? -1 : filter.id()));
    }
}
