package com.hbm.port.material.tool.special;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Test scaffolding for {@link SpecialToolGameTests}, in the same spirit as
 * {@code FluidTestContent}: blocks that expose the two ported block contracts without pretending to
 * be ported 1.7.10 machines.
 *
 * <p>{@link DrillableBlock} reproduces the {@code HAND_DRILL} branch of
 * {@code MachinePress.onScrew}: the original removed the machine block with
 * {@code world.setBlockToAir}. {@link RepairableBlock} reproduces the {@code IRepairable} contract
 * of {@code TileEntityMachineFluidTank}: one damaged flag and six steel plates as repair materials.
 * Neither block has an item form, loot table or creative tab entry.</p>
 */
public final class SpecialToolTestContent {
    private SpecialToolTestContent() { }

    /** {@code MachinePress.onScrew(..., ToolType.HAND_DRILL)}. */
    public static class DrillableBlock extends Block implements ISpecialToolable {
        public DrillableBlock(Properties properties) {
            super(properties);
        }

        @Override
        public boolean onToolUse(Level world, Player player, BlockPos pos, Direction side, float hitX, float hitY,
                float hitZ, SpecialToolType tool) {
            if (tool != SpecialToolType.HAND_DRILL) return false;
            if (!world.isClientSide) world.destroyBlock(pos, false);
            return true;
        }
    }

    /** {@code TileEntityMachineFluidTank.isDamaged/getRepairMaterials/repair}. */
    public static class RepairableBlock extends Block implements ISpecialRepairable {
        public static final BooleanProperty DAMAGED = BooleanProperty.create("damaged");

        public RepairableBlock(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(DAMAGED, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(DAMAGED);
        }

        @Override
        public boolean isDamaged(Level world, BlockPos pos, BlockState state) {
            return state.getValue(DAMAGED);
        }

        @Override
        public List<ItemStack> getRepairMaterials(Level world, BlockPos pos, BlockState state) {
            return List.of(new ItemStack(HbmPort.PLATE_STEEL.get(), 6));
        }

        @Override
        public void repair(Level world, BlockPos pos, BlockState state, Player player) {
            world.setBlockAndUpdate(pos, state.setValue(DAMAGED, false));
        }
    }
}
