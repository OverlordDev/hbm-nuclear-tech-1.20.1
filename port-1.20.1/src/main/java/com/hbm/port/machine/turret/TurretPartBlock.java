package com.hbm.port.machine.turret;

import com.hbm.port.block.multiblock.DummyBlock;
import com.hbm.port.block.multiblock.MultiblockHelper;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible shell cell shared by the dummyable turrets, migrated to the shared dummyable layer
 * ({@code dummyable1}). The state stores the cell offset from the core (DX/DZ biased by 2, DY the
 * vertical offset), covering both the light 2x2 footprint and the artillery footprint. One shell
 * block serves every turret core, so {@link #coreBlock()} is {@code null} and use/removal resolve
 * the actual core block from the core cell, like the original same-block dummy metadata.
 */
public class TurretPartBlock extends DummyBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 4);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 1);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 4);
    private static final VoxelShape COLLISION = Shapes.box(0D, 0D, 0D, 1D, 0.5D, 1D);

    public TurretPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 2).setValue(DY, 0).setValue(DZ, 2));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ);
    }

    @Override @Nullable public Block coreBlock() { return null; }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) {
        return pos.offset(2 - state.getValue(DX), -state.getValue(DY), 2 - state.getValue(DZ));
    }

    /** Same half-height collision as the turret cores. */
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = this.coreOf(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        BlockState coreState = level.getBlockState(core);
        if (!(coreState.getBlock() instanceof TurretBaseBlock)) return InteractionResult.PASS;
        BlockHitResult retargeted = new BlockHitResult(hit.getLocation(), hit.getDirection(), core, hit.getType() == HitResult.Type.MISS);
        return coreState.getBlock().use(coreState, level, core, player, hand, retargeted);
    }

    /** Breaking a shell dismantles the whole turret with a single core drop. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !moving && !level.isClientSide && !MultiblockHelper.isSafeRemove()) {
            BlockPos core = this.coreOf(pos, state);
            if (level.hasChunkAt(core)) {
                Block coreBlock = level.getBlockState(core).getBlock();
                if (coreBlock instanceof TurretBaseBlock) {
                    MultiblockHelper.dismantle(level, core, coreBlock, this, true, null);
                }
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
