package com.hbm.port.machine.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockDynamicSlag.TileEntitySlag}: one material per block, up to 16 blocks' worth
 * of quanta. Flows down first, then spreads sideways above one fifth of its capacity.
 */
public class SlagEntity extends BlockEntity {
    public static final int MAX_AMOUNT = MoltenShapes.BLOCK.q(16);

    public MoltenMaterial material;
    public int amount;

    public SlagEntity(BlockPos pos, BlockState state) {
        super(FoundryRegistration.SLAG_ENTITY, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SlagEntity entity) {
        entity.tickServer();
    }

    public void tickServer() {
        Level level = getLevel();
        if (level == null || level.isClientSide) return;
        if (amount <= 0 || material == null) {
            level.removeBlock(worldPosition, false);
            return;
        }
        if (amount > MAX_AMOUNT) amount = MAX_AMOUNT;
        updateFill();

        BlockPos belowPos = worldPosition.below();
        BlockState below = level.getBlockState(belowPos);
        if (worldPosition.getY() > level.getMinBuildHeight() && below.canBeReplaced()) {
            level.setBlock(belowPos, FoundryRegistration.SLAG.defaultBlockState(), 3);
            if (level.getBlockEntity(belowPos) instanceof SlagEntity slag) {
                slag.material = material;
                slag.amount = amount;
                slag.updateFill();
            }
            level.removeBlock(worldPosition, false);
            return;
        }
        if (level.getBlockEntity(belowPos) instanceof SlagEntity slag
                && slag.material == material && slag.amount < MAX_AMOUNT) {
            int transfer = Math.min(MAX_AMOUNT - slag.amount, amount);
            slag.amount += transfer;
            amount -= transfer;
            slag.updateFill();
            if (amount <= 0) level.removeBlock(worldPosition, false);
            setChanged();
            return;
        }

        int count = 0;
        Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (Direction dir : sides) {
            if (level.getBlockState(worldPosition.relative(dir)).canBeReplaced()) count++;
        }
        if (amount >= MAX_AMOUNT / 5 && count > 0) {
            int toSpread = Math.max(amount / (count * 2), 1);
            for (Direction dir : sides) {
                BlockPos spread = worldPosition.relative(dir);
                if (!level.getBlockState(spread).canBeReplaced()) continue;
                level.setBlock(spread, FoundryRegistration.SLAG.defaultBlockState(), 3);
                if (level.getBlockEntity(spread) instanceof SlagEntity slag) {
                    slag.material = material;
                    slag.amount = toSpread;
                    slag.updateFill();
                }
                amount -= toSpread;
            }
            setChanged();
        }
    }

    public void updateFill() {
        if (level == null || level.isClientSide) return;
        int fill = (int) Math.ceil((double) amount * 16.0D / MAX_AMOUNT);
        fill = Math.max(0, Math.min(16, fill));
        BlockState state = getBlockState();
        if (state.is(FoundryRegistration.SLAG) && state.getValue(SlagBlock.FILL) != fill) {
            level.setBlock(worldPosition, state.setValue(SlagBlock.FILL, fill), 3);
        }
    }

    @Override public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        material = MoltenMaterials.byId(tag.getInt("mat"));
        amount = tag.getInt("amount");
    }

    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        if (material != null) tag.putInt("mat", material.id());
        tag.putInt("amount", amount);
    }

    @Override public net.minecraft.nbt.CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
}
