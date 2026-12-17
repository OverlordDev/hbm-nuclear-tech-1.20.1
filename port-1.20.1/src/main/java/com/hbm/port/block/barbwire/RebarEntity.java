package com.hbm.port.block.barbwire;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidReceiver;
import com.hbm.port.block.deco.Deco2Registration;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RebarEntity extends BlockEntity implements IFluidReceiver {
    private static final int CAPACITY = 1000;
    private int progress;
    private ResourceLocation concrete;

    /** {@code TileEntityRebar.setup}: which concrete block this rebar hardens into. */
    public void setConcrete(ResourceLocation block) {
        this.concrete = block;
        setChanged();
    }

    RebarEntity(BlockPos pos, BlockState state) {
        super(BarbwireRegistration.REBAR_ENTITY.get(), pos, state);
    }

    @Override
    public boolean canConnect(HbmFluid type, Direction side) {
        return side == Direction.UP && type == HbmFluids.CONCRETE;
    }

    @Override
    public HbmFluidTank[] getAllTanks() {
        HbmFluidTank tank = new HbmFluidTank(HbmFluids.CONCRETE, CAPACITY);
        tank.setFill(progress);
        return new HbmFluidTank[]{tank};
    }

    @Override
    public long getDemand(HbmFluid type, int pressure) {
        return 10_000;
    }

    @Override
    public boolean isLoaded() {
        return !isRemoved() && level != null && level.hasChunkAt(worldPosition);
    }

    // Walk the loaded component on delivery so splits and chunk unloads need no cached network.
    private List<RebarEntity> lowestLayer() {
        List<RebarEntity> layer = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<RebarEntity> queue = new ArrayDeque<>();
        queue.add(this);
        visited.add(worldPosition);
        int lowest = worldPosition.getY();
        while (!queue.isEmpty()) {
            RebarEntity current = queue.remove();
            int y = current.worldPosition.getY();
            if (y < lowest) {
                lowest = y;
                layer.clear();
            }
            if (y == lowest) layer.add(current);
            for (Direction dir : Direction.values()) {
                BlockPos next = current.worldPosition.relative(dir);
                if (visited.add(next) && level.hasChunkAt(next) && level.getBlockEntity(next) instanceof RebarEntity link) queue.add(link);
            }
        }
        return layer;
    }

    @Override
    public long transferFluid(HbmFluid type, int pressure, long amount) {
        if (type != HbmFluids.CONCRETE || amount <= 0 || !isLoaded() || level.isClientSide) return amount;
        List<RebarEntity> layer = lowestLayer();
        long total = layer.stream().mapToLong(link -> link.progress).sum();
        int target = (int) Math.min(CAPACITY, (total + Math.min(amount, 50L * layer.size())) / layer.size());
        for (RebarEntity link : layer) {
            int delta = target - link.progress;
            if (delta <= 0 || delta > amount) continue;
            link.progress = target;
            link.setChanged();
            level.sendBlockUpdated(link.worldPosition, link.getBlockState(), link.getBlockState(), Block.UPDATE_CLIENTS);
            amount -= delta;
        }
        return amount;
    }

    float fillHeight() {
        return (float) progress / CAPACITY;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    void harden(Level world) {
        if (progress < CAPACITY) return;
        Block result = Deco2Registration.CONCRETE_REBAR.get();
        if (concrete != null && concrete.getNamespace().equals("hbm") && ForgeRegistries.BLOCKS.containsKey(concrete)) {
            String path = concrete.getPath();
            if (Set.of("concrete", "concrete_rebar", "concrete_smooth", "concrete_pillar").contains(path)
                    || path.startsWith("concrete_colored_")) result = ForgeRegistries.BLOCKS.getValue(concrete);
        }
        world.setBlockAndUpdate(worldPosition, result.defaultBlockState());
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("progress", progress);
        if (concrete != null) tag.putString("block", concrete.toString());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        progress = tag.getInt("progress");
        concrete = tag.contains("block") ? ResourceLocation.tryParse(tag.getString("block")) : null;
    }
}
