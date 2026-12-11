package com.hbm.port.machine.storage;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible shell of the machine fluid tank; 44 of them fill the 5 x 3 x 3 volume around the
 * core. The properties are the part's world offset from the core (DX/DZ have a +2 bias, DY is
 * the vertical offset), so the core can be found without knowing the facing direction.
 */
public class MachineFluidTankPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, MachineFluidTankLayout.LATERAL_RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, MachineFluidTankLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, MachineFluidTankLayout.LATERAL_RADIUS * 2);

    public MachineFluidTankPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 2).setValue(DY, 0).setValue(DZ, 2));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(DX, DY, DZ); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MachineFluidTankPartEntity(pos, state); }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(2 - state.getValue(DX), -state.getValue(DY), 2 - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (!(level.getBlockEntity(core) instanceof MachineFluidTankEntity tank)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (held.getItem() instanceof ItemFluidIdentifier) {
                var type = ItemFluidIdentifier.getPrimary(held);
                tank.setTankType(type);
                player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!").withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.CONSUME;
        }

        if (tank.hasExploded()) return InteractionResult.CONSUME;
        player.openMenu(tank);
        return InteractionResult.CONSUME;
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockPos core = core(pos, state);
        return level.hasChunkAt(core) && level.getBlockEntity(core) instanceof MachineFluidTankEntity tank ? tank.getComparatorPower() : 0;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            MachineFluidTankBlock.dismantle(level, core(pos, state), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
