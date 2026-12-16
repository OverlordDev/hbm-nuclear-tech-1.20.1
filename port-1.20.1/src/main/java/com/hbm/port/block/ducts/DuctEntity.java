package com.hbm.port.block.ducts;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.block.fluidvalves.FluidValves;
import com.hbm.port.block.signals.RadioEndpoint;
import com.hbm.port.api.fluid.IFluidConnector;
import com.hbm.port.api.fluid.IFluidPipe;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DuctEntity extends BlockEntity implements IFluidConnector, IFluidCopiable, RadioEndpoint.Provider, ComputerPeripheral {
    static final HbmFluid[] SMOKES = {HbmFluids.SMOKE, HbmFluids.SMOKE_LEADED, HbmFluids.SMOKE_POISON};
    private final FluidNode[] nodes;
    BlockState paint;
    private long deltaSecond;
    public long deltaTick, deltaLastSecond;

    private HbmFluid type = HbmFluids.NONE;

    static DuctEntity create(BlockPos pos, BlockState state) {
        return ((DuctBlock) state.getBlock()).exhaust ? new DuctEntity(pos, state) : new Universal(pos, state);
    }

    private static final class Universal extends DuctEntity implements IFluidPipe {
        Universal(BlockPos pos, BlockState state) { super(pos, state); }
    }

    private DuctEntity(BlockPos pos, BlockState state) {
        super(DuctsRegistration.ENTITY.get(), pos, state);
        nodes = new FluidNode[exhaust() ? SMOKES.length : 1];
    }

    boolean exhaust() { return !(this instanceof Universal); }
    public HbmFluid getFluidType() { return type; }
    public FluidNode getNode() { return nodes[0]; }

    public void setFluidType(HbmFluid next) {
        if (exhaust()) return;
        if (level instanceof ServerLevel server) FluidNodespace.destroyNode(server, worldPosition, type);
        nodes[0] = null;
        type = next == null ? HbmFluids.NONE : next;
        setChanged();
        sync();
    }

    @Override public boolean canConnect(HbmFluid type, Direction side) {
        if (!exhaust()) return side != null && !this.type.isNone() && type == this.type;
        if (side != null) for (HbmFluid smoke : SMOKES) if (type == smoke) return true;
        return false;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, DuctEntity duct) {
        if (level instanceof ServerLevel server) duct.tick(server);
    }

    public void tick(ServerLevel server) {
        if (!exhaust() && type.isNone()) return;
        for (int i = 0; i < nodes.length; i++) {
            HbmFluid fluid = exhaust() ? SMOKES[i] : type;
            if (nodes[i] != null && !nodes[i].expired && nodes[i].fluid == fluid) continue;
            nodes[i] = FluidNodespace.getNode(server, worldPosition, fluid);
            if (nodes[i] == null || nodes[i].expired) {
                nodes[i] = new FluidNode(fluid, worldPosition);
                FluidNodespace.createNode(server, nodes[i]);
            }
        }
        if (getBlockState().getBlock() instanceof DuctBlock.Gauge && getNode() != null && getNode().net != null && !getFluidType().isNone()) {
            long tick = deltaTick, second = deltaLastSecond;
            sample(server.getGameTime(), getNode().net.fluidTracker);
            if (tick != deltaTick || second != deltaLastSecond) sync();
        }
    }

    void sample(long time, long tracker) {
        deltaTick = tracker;
        if (time % 20 == 0) {
            deltaLastSecond = deltaSecond;
            deltaSecond = 0;
        }
        deltaSecond += deltaTick;
    }

    boolean gauge() { return getBlockState().getBlock() instanceof DuctBlock.Gauge; }

    /* Original TileEntityPipeGauge IRORValueProvider surface (gauge ducts only). */

    public String[] getFunctionInfo() { return new String[]{"VAL:deltatick", "VAL:deltasecond"}; }

    @Override
    public String provideRORValue(String name) {
        if (!gauge()) return null;
        if ("VAL:deltatick".equals(name)) return "" + deltaTick;
        if ("VAL:deltasecond".equals(name)) return "" + deltaLastSecond;
        return null;
    }

    /* ComputerPeripheral: exact original OC callbacks (ntm_fluid_gauge) for gauge ducts. */

    @Override public String componentName() { return gauge() ? "ntm_fluid_gauge" : null; }

    @Override public String[] methods() {
        return gauge() ? new String[]{"getTransfer", "getFluid", "getInfo"} : new String[0];
    }

    @Override
    public Object[] invoke(String method, Arguments args) throws Exception {
        if (!gauge()) throw new NoSuchMethodException(method);
        return switch (method) {
            case "getTransfer" -> new Object[]{deltaTick, deltaLastSecond};
            case "getFluid" -> new Object[]{getFluidType().getName()};
            case "getInfo" -> new Object[]{deltaTick, deltaLastSecond, getFluidType().getName(),
                    worldPosition.getX(), worldPosition.getY(), worldPosition.getZ()};
            default -> throw new NoSuchMethodException(method);
        };
    }

    @Override public void setRemoved() {
        if (level instanceof ServerLevel server) {
            for (FluidNode node : nodes) if (node != null) FluidNodespace.destroyNode(server, node);
        }
        super.setRemoved();
    }

    boolean allowed(BlockState state) {
        return !state.is(Blocks.GRASS_BLOCK) && !state.is(getBlockState().getBlock()) && state.getRenderShape() == RenderShape.MODEL
                && state.canOcclude() && !state.hasBlockEntity() && state.isCollisionShapeFullBlock(level, worldPosition);
    }

    void setPaint(BlockState state) {
        paint = state;
        setChanged();
        sync();
    }

    public CompoundTag getSettings() {
        CompoundTag tag = new CompoundTag();
        if (paint != null) tag.put("paintblock", NbtUtils.writeBlockState(paint));
        return tag;
    }

    public void pasteSettings(CompoundTag tag) {
        if (!(getBlockState().getBlock() instanceof DuctBlock.Paint) || !tag.contains("paintblock")) return;
        BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("paintblock"));
        if (allowed(state)) setPaint(state);
    }

    /// COPY TOOL ///

    /** Inherited {@code TileEntityPipeBaseNT.getFluidIDToCopy}; exhaust ducts copy nothing. */
    @Override public int[] getFluidIDToCopy() { return exhaust() ? new int[0] : new int[]{type.getId()}; }

    /**
     * Paintable ducts override the copy with the coating only, like the original nested
     * tile entities; plain exhaust ducts were never copiable ({@code null} snapshot).
     */
    @Override public CompoundTag getSettings(Level level, BlockPos pos) {
        if (getBlockState().getBlock() instanceof DuctBlock.Paint) return getSettings();
        if (exhaust()) return null;
        return IFluidCopiable.super.getSettings(level, pos);
    }

    @Override public void pasteSettings(CompoundTag nbt, int index, Level level,
            @javax.annotation.Nullable net.minecraft.world.entity.player.Player player, BlockPos pos) {
        if (getBlockState().getBlock() instanceof DuctBlock.Paint) {
            pasteSettings(nbt);
            return;
        }
        if (exhaust()) return;
        FluidValves.pastePipeType(level, pos, player, nbt, index, (IFluidPipe) this);
    }

    @Override public String[] infoForDisplay(Level level, BlockPos pos) {
        return exhaust() ? null : IFluidCopiable.super.infoForDisplay(level, pos);
    }

    private void sync() {
        if (level instanceof ServerLevel server) server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!exhaust()) tag.putInt("type", type.getId());
        if (paint != null) tag.put("block", NbtUtils.writeBlockState(paint));
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (!exhaust()) type = HbmFluids.fromId(tag.getInt("type"));
        paint = tag.contains("block") ? NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("block")) : null;
        deltaTick = Math.max(0L, tag.getLong("deltaTick"));
        deltaLastSecond = Math.max(0L, tag.getLong("deltaLastSecond"));
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        if (getBlockState().getBlock() instanceof DuctBlock.Gauge) {
            tag.putLong("deltaTick", deltaTick);
            tag.putLong("deltaLastSecond", deltaLastSecond);
        }
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
