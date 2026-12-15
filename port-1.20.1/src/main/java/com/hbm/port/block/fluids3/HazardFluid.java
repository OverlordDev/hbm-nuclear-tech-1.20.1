package com.hbm.port.block.fluids3;

import com.hbm.port.block.fluids3.Fluids3Registration.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.ForgeFlowingFluid;

/** One fluid identity per liquid. The block tick owns the legacy flow simulation. */
final class HazardFluid extends ForgeFlowingFluid {
    private final Kind kind;

    HazardFluid(Kind kind) {
        super(new Properties(kind.type, kind.fluid, kind.fluid).explosionResistance(300).tickRate(kind.tickRate));
        this.kind = kind;
        registerDefaultState(defaultFluidState().setValue(LEVEL, kind.capacity));
    }

    @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
        super.createFluidStateDefinition(builder);
        builder.add(LEVEL);
    }

    @Override public boolean isSource(FluidState state) { return state.getValue(LEVEL) == kind.capacity; }
    @Override public int getAmount(FluidState state) { return state.getValue(LEVEL); }
    @Override public float getOwnHeight(FluidState state) { return 0.875F * getAmount(state) / kind.capacity; }
    @Override public BlockState createLegacyBlock(FluidState state) { return kind.block.get().amount(getAmount(state)); }
    @Override public void tick(Level level, BlockPos pos, FluidState state) { }
    @Override protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction dir) {
        return false;
    }
}
