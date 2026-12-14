package com.hbm.port.block.door;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the six segments of the blast door column, the port of
 * {@code com.hbm.blocks.machine.DummyBlockBlast} ({@code ModBlocks.dummy_block_blast}: iron,
 * hardness 10, resistance 10,000, {@code block_steel} texture, no creative tab, no drop, pick block
 * gives the blast door item).
 *
 * <p>{@link #PART} is the distance to the core (1 = directly above it, 6 = the lintel), which the
 * original kept in the {@code TileEntityDummy} target. The core is found by scanning down, so no
 * block entity is needed. Removing a segment destroys the core with drops, exactly like the
 * original {@code breakBlock} (which used the {@link #safeBreak} guard for the door's own
 * removals); the door entity uses the same guard.</p>
 */
public class BlastDoorPartBlock extends Block {
    public static final IntegerProperty PART = IntegerProperty.create("part", 1, BlastDoorBlock.SEGMENTS);
    /** {@code DummyBlockBlast.safeBreak}: true while the door itself removes a segment. */
    public static boolean safeBreak;

    public BlastDoorPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    /** {@code DummyBlockBlast.onBlockActivated}: forwards to the core, no sneaking check. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(level, pos);
        if (core != null && level.getBlockEntity(core) instanceof BlastDoorEntity door
                && (!door.isLocked() || door.canAccess(player))) {
            door.tryToggle();
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!safeBreak && !state.is(next.getBlock())) {
            BlockPos core = core(level, pos);
            if (core != null) level.destroyBlock(core, true);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    /** The core below this segment, or {@code null} if the column is gone. */
    @Nullable public static BlockPos core(Level level, BlockPos pos) {
        for (int i = 1; i <= BlastDoorBlock.SEGMENTS; i++) {
            BlockPos candidate = pos.below(i);
            if (level.getBlockState(candidate).is(DoorRegistration.BLAST_DOOR.get())) return candidate;
        }
        return null;
    }
}
