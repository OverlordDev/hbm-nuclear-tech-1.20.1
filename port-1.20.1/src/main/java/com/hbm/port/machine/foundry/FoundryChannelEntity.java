package com.hbm.port.machine.foundry;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFoundryChannel}. The five-tick flow timer, the four horizontal
 * directions, the last-flow priority, the 1:4 swap and the equalisation are kept. The original
 * UniNodespace network is replaced by a bounded flood fill that enforces the same "one material per
 * channel network" rule for pouring.
 */
public class FoundryChannelEntity extends BlockEntity implements FoundryAcceptor {
    public static final int CAPACITY = MoltenShapes.INGOT.q(2);

    public MoltenMaterial type;
    public int amount;
    public int nextUpdate;
    public int lastFlow;

    public FoundryChannelEntity(BlockPos pos, BlockState state) {
        super(FoundryRegistration.FOUNDRY_CHANNEL_ENTITY, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FoundryChannelEntity entity) {
        entity.tickServer();
    }

    public void tickServer() {
        Level level = getLevel();
        if (level == null || level.isClientSide) return;
        if (type == null && amount != 0) amount = 0;

        nextUpdate--;
        if (nextUpdate <= 0 && amount > 0 && type != null) {
            nextUpdate = 5;
            flow(level);
        }
        if (amount == 0) {
            lastFlow = 0;
            nextUpdate = 5;
        }
    }

    private void flow(Level level) {
        List<Direction> directions = new ArrayList<>(List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST));
        shuffle(directions, level);
        if (lastFlow >= 2 && lastFlow <= 5) {
            Direction previous = Direction.from3DDataValue(lastFlow);
            if (directions.remove(previous)) directions.add(previous);
        }

        boolean hasOp = false;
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
                    setChanged();
                    break;
                }
            }
        }

        if (!hasOp) {
            for (Direction dir : directions) {
                BlockPos pos = worldPosition.relative(dir);
                if (level.getBlockEntity(pos) instanceof FoundryChannelEntity neighbor) {
                    if (neighbor.type == null || neighbor.type == type || neighbor.amount == 0) {
                        neighbor.type = type;
                        neighbor.lastFlow = dir.getOpposite().get3DDataValue();
                        if (level.random.nextInt(5) == 0 || amount == 1) {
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
                        setChanged();
                    }
                }
            }
        }
    }

    private static void shuffle(List<Direction> directions, Level level) {
        for (int i = directions.size() - 1; i > 0; i--) {
            int j = level.random.nextInt(i + 1);
            Direction buffer = directions.get(i);
            directions.set(i, directions.get(j));
            directions.set(j, buffer);
        }
    }

    /// ACCEPTOR ///
    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        if (!networkAccepts(level, stack.material)) return false;
        return standardCheck(stack);
    }

    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return standardAdd(stack);
    }

    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        return standardCheck(stack);
    }

    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        return standardAdd(stack);
    }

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

    /** Replacement for the foundry network's single-material constraint. */
    private boolean networkAccepts(Level level, MoltenMaterial material) {
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(worldPosition);
        visited.add(worldPosition);
        while (!queue.isEmpty() && visited.size() <= 512) {
            BlockPos current = queue.poll();
            for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
                BlockPos next = current.relative(dir);
                if (!visited.add(next) || !level.hasChunkAt(next)) continue;
                if (!(level.getBlockEntity(next) instanceof FoundryChannelEntity channel)) continue;
                if (channel.type != null && channel.type != material && channel.amount > 0) return false;
                queue.add(next);
            }
        }
        return true;
    }

    @Override public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        type = MoltenMaterials.byId(tag.getInt("type"));
        amount = tag.getInt("amount");
        lastFlow = tag.getByte("flow");
    }

    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("type", type == null ? -1 : type.id());
        tag.putInt("amount", amount);
        tag.putByte("flow", (byte) lastFlow);
    }

    @Nullable public MoltenMaterial material() { return type; }
}
