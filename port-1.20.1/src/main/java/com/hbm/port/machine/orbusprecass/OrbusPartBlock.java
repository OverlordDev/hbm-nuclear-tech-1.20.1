package com.hbm.port.machine.orbusprecass;

import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.block.multiblock.MultiblockHelper;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraftforge.network.NetworkHooks;

/**
 * Invisible shell of the Orbus. The state stores the part offset from the core (X and Z biased by
 * two because the volume extends further on the behind/left side, Y uncompressed), so the core can
 * be resolved without knowing the facing. Every shell cell has a proxy block entity because the
 * original {@code MachineOrbus} gives every dummy cell a {@code TileEntityProxyCombo} and upgrades
 * eight of them to fluid ports.
 */
public class OrbusPartBlock extends BaseEntityBlock implements IDummyPart {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, OrbusLayout.BIAS_X + OrbusLayout.MAX_OFFSET);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, OrbusLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, OrbusLayout.BIAS_Z + OrbusLayout.MAX_OFFSET);

    public OrbusPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, OrbusLayout.BIAS_X).setValue(DY, 0).setValue(DZ, OrbusLayout.BIAS_Z));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(DX, DY, DZ); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new OrbusPartEntity(pos, state); }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(OrbusLayout.BIAS_X - state.getValue(DX), -state.getValue(DY), OrbusLayout.BIAS_Z - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return OrbusPrecassRegistration.MACHINE_ORBUS.get(); }

    // No isExtra override: the part state carries no PORT flag, and the original meta>=6
    // port cells cannot be told apart from the plain dummies without the facing, which
    // the state does not store. Every shell keeps its pre-existing fluid-proxy entity.

    /** {@code BlockDummyable.onNeighborBlockChange}: an orphan shell removes itself. */
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    @Override public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, false) : 0;
    }

    @Override public int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, true) : 0;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(OrbusPrecassRegistration.MACHINE_ORBUS.get())) return InteractionResult.PASS;
        if (!(level.getBlockEntity(core) instanceof OrbusEntity orbus)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (held.getItem() instanceof ItemFluidIdentifier) {
                var type = ItemFluidIdentifier.getPrimary(held);
                orbus.setTankType(type);
                player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!").withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.CONSUME;
        }

        if (player instanceof ServerPlayer serverPlayer) NetworkHooks.openScreen(serverPlayer, orbus, core);
        return InteractionResult.CONSUME;
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockPos core = core(pos, state);
        return level.hasChunkAt(core) && level.getBlockEntity(core) instanceof OrbusEntity orbus ? orbus.getComparatorPower() : 0;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) OrbusBlock.dismantle(level, core(pos, state), true, null);
        super.onRemove(state, level, pos, next, moving);
    }
}
