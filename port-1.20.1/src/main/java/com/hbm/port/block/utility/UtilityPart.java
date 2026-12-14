package com.hbm.port.block.utility;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.tile.IHeatSource;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

final class UtilityPart extends BaseEntityBlock implements ISpecialToolable {
    static final IntegerProperty ROLE = IntegerProperty.create("role", 0, 3);
    private static final int SHELL = 0, POWER = 1, FLUID = 2, HEAT = 3;
    UtilityPart() { super(Properties.of().strength(5, 10).noOcclusion().noLootTable()); }

    static Map<BlockPos, Integer> layout(BlockPos core, BlockState state) {
        Map<BlockPos, Integer> parts = new LinkedHashMap<>();
        Direction d = state.getValue(UtilityBlock.FACING);
        switch (((UtilityBlock) state.getBlock()).id) {
            case "heater_electric" -> {
                for (int i = -1; i <= 2; i++) for (int j = -1; j <= 1; j++) {
                    parts.put(core.relative(d, i).relative(d.getClockWise(), j), i == 2 && j == 0 ? POWER : SHELL);
                }
            }
            case "heater_oilburner" -> {
                for (BlockPos p : BlockPos.betweenClosed(core.offset(-1, 0, -1), core.offset(1, 1, 1))) {
                    parts.put(p.immutable(), p.getY() == core.getY() && p.distManhattan(core) == 1 ? FLUID : SHELL);
                }
                parts.put(core.above().relative(d.getOpposite()), HEAT);
            }
            case "machine_well" -> {
                for (BlockPos p : BlockPos.betweenClosed(core.offset(-1, 1, -1), core.offset(1, 9, 1))) parts.put(p.immutable(), SHELL);
                for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) parts.put(core.offset(x, 0, z), SHELL);
            }
        }
        parts.remove(core);
        return parts;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(ROLE); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return create(pos, state); }
    static Link create(BlockPos pos, BlockState state) {
        return switch (state.getValue(ROLE)) {
            case POWER -> new Power(pos, state);
            case FLUID -> new Fluid(pos, state);
            case HEAT -> new Heat(pos, state);
            default -> new Link(pos, state);
        };
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof Link link && link.target() instanceof UtilityEntity tile) {
            return tile.getBlockState().use(level, player, hand, hit.withPosition(link.core));
        }
        return InteractionResult.PASS;
    }
    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (level.isClientSide) return tool == SpecialToolType.SCREWDRIVER;
        return level.getBlockEntity(pos) instanceof Link link && link.target() instanceof HeaterEntity.Electric tile
                && ((UtilityBlock) tile.getBlockState().getBlock()).onToolUse(level, player, link.core, side, x, y, z, tool);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (next.is(this)) return;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Link link && link.target() instanceof UtilityEntity) {
            level.destroyBlock(link.core, true);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    static class Link extends BlockEntity {
        BlockPos core;
        Link(BlockPos pos, BlockState state) { super(UtilityRegistration.LINK.get(), pos, state); }
        BlockEntity target() { return core == null || level == null || !level.hasChunkAt(core) ? null : level.getBlockEntity(core); }
        public boolean isLoaded() { return !isRemoved() && target() != null; }
        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            if (core != null) tag.putLong("core", core.asLong());
        }
        @Override public void load(CompoundTag tag) { super.load(tag); core = BlockPos.of(tag.getLong("core")); }
    }
    static final class Power extends Link implements IEnergyReceiver {
        Power(BlockPos pos, BlockState state) { super(pos, state); }
        @Override public long getPower() { return target() instanceof HeaterEntity.Electric e ? e.getPower() : 0; }
        @Override public long getMaxPower() { return target() instanceof HeaterEntity.Electric e ? e.getMaxPower() : 0; }
        @Override public void setPower(long power) { if (target() instanceof HeaterEntity.Electric e) e.setPower(power); }
    }
    static final class Fluid extends Link implements IFluidStandardTransceiver {
        Fluid(BlockPos pos, BlockState state) { super(pos, state); }
        @Override public HbmFluidTank[] getReceivingTanks() {
            return target() instanceof HeaterEntity.Burner b ? b.getReceivingTanks() : HbmFluidTank.EMPTY_ARRAY;
        }
        @Override public HbmFluidTank[] getAllTanks() { return getReceivingTanks(); }
        @Override public HbmFluidTank[] getSendingTanks() {
            return target() instanceof HeaterEntity.Burner b ? b.getSendingTanks() : HbmFluidTank.EMPTY_ARRAY;
        }
    }
    static final class Heat extends Link implements IHeatSource {
        Heat(BlockPos pos, BlockState state) { super(pos, state); }
        @Override public int getHeatStored() { return target() instanceof HeaterEntity.Burner b ? b.heat : 0; }
        @Override public void useUpHeat(int amount) { if (target() instanceof HeaterEntity.Burner b) b.useUpHeat(amount); }
    }
}
