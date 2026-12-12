package com.hbm.port.machine.foundry;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFoundryTank}. Capacity is the original {@code BLOCK.q(4)} (2592 quanta);
 * it first pushes down into another tank, then feeds adjacent crucible acceptors, then equalises
 * with neighbouring tanks. The original renderer/connections are replaced by a plain cube model.
 */
public class FoundryTankEntity extends BlockEntity implements FoundryAcceptor {
    public static final int CAPACITY = MoltenShapes.BLOCK.q(4);

    public MoltenMaterial type;
    public int amount;
    public int nextUpdate;

    public FoundryTankEntity(BlockPos pos, BlockState state) {
        super(FoundryRegistration.FOUNDRY_TANK_ENTITY, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FoundryTankEntity entity) {
        entity.tickServer();
    }

    public void tickServer() {
        Level level = getLevel();
        if (level == null || level.isClientSide) return;
        if (type == null && amount != 0) amount = 0;

        nextUpdate--;
        if (nextUpdate <= 0 && amount > 0 && type != null) {
            boolean hasOp = false;
            nextUpdate = level.random.nextInt(6) + 5;

            BlockPos belowPos = worldPosition.below();
            if (level.getBlockEntity(belowPos) instanceof FoundryTankEntity tank
                    && (tank.type == null || tank.type == type) && tank.amount < CAPACITY) {
                tank.type = type;
                int toFill = Math.min(amount, CAPACITY - tank.amount);
                amount -= toFill;
                tank.amount += toFill;
                tank.setChanged();
                hasOp = true;
            }

            List<Direction> directions = List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
            if (!hasOp) {
                for (Direction dir : directions) {
                    BlockPos pos = worldPosition.relative(dir);
                    if (level.getBlockState(pos).getBlock() instanceof FoundryAcceptor acceptor && !level.getBlockState(pos).is(FoundryRegistration.FOUNDRY_CHANNEL)) {
                        MoltenStack offer = new MoltenStack(type, amount);
                        if (acceptor.canAcceptPartialFlow(level, pos, dir.getOpposite(), offer)) {
                            MoltenStack left = acceptor.flow(level, pos, dir.getOpposite(), offer);
                            if (left == null) {
                                type = null;
                                amount = 0;
                            } else {
                                amount = left.amount;
                            }
                            hasOp = true;
                            break;
                        }
                    }
                }
            }

            if (!hasOp) {
                for (Direction dir : directions) {
                    BlockPos pos = worldPosition.relative(dir);
                    if (level.getBlockEntity(pos) instanceof FoundryTankEntity neighbor
                            && (neighbor.type == null || neighbor.type == type || neighbor.amount == 0)) {
                        neighbor.type = type;
                        if (level.random.nextInt(5) == 0) {
                            int buffer = amount;
                            amount = neighbor.amount;
                            neighbor.amount = buffer;
                        } else {
                            int diff = amount - neighbor.amount;
                            if (diff > 0) {
                                diff /= 2;
                                amount -= diff;
                                neighbor.amount += diff;
                            }
                        }
                        neighbor.setChanged();
                    }
                }
            }
            setChanged();
        }
    }

    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return standardCheck(stack); }
    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) { return standardAdd(stack); }
    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return side == Direction.UP && standardCheck(stack);
    }
    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) { return standardAdd(stack); }

    private boolean standardCheck(MoltenStack stack) {
        if (type != null && type != stack.material && amount > 0) return false;
        return amount < CAPACITY;
    }

    private MoltenStack standardAdd(MoltenStack stack) {
        type = stack.material;
        if (stack.amount + amount <= CAPACITY) {
            amount += stack.amount;
            setChanged();
            return null;
        }
        int required = CAPACITY - amount;
        amount = CAPACITY;
        stack.amount -= required;
        setChanged();
        return stack;
    }

    @Override public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        type = MoltenMaterials.byId(tag.getInt("type"));
        amount = tag.getInt("amount");
    }

    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("type", type == null ? -1 : type.id());
        tag.putInt("amount", amount);
    }
}
