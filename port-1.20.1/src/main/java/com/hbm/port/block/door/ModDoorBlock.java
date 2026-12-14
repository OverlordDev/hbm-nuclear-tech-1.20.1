package com.hbm.port.block.door;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;

/**
 * Port of {@code com.hbm.blocks.generic.BlockModDoor}. The original is a verbatim copy of the
 * 1.7.10 door code (two blocks, 3/16 panel, combined meta for the halves, power on either half),
 * so the 1.20.1 {@link DoorBlock} reproduces it exactly:
 *
 * <ul>
 * <li>{@code BlockModDoor.func_150011_b} and {@code DoorBlock.getShape} produce the same six boxes:
 * a closed panel of 3/16 on the facing side and an open panel of 3/16 on the hinge side, for all
 * four facings and both hinges;</li>
 * <li>{@code onBlockActivated}/{@code func_150014_a} toggle with meta 2 (block update + render) and
 * play one sound at {@code rand * 0.1 + 0.9};</li>
 * <li>{@code onNeighborBlockChange} opens when the power reaches either half.</li>
 * </ul>
 *
 * <p>Two original details are restored on top of the vanilla block: the door is always placed
 * closed (the 1.7.10 item never consulted the redstone state, while {@code DoorBlock} would place
 * it open next to a powered block) and the hinge is decided by the original
 * {@code ItemModDoor.placeDoorBlock} rule instead of the vanilla mouse-position rule.</p>
 */
public class ModDoorBlock extends DoorBlock {

    public ModDoorBlock(Properties properties, BlockSetType type) {
        super(properties, type);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) return null;
        return state.setValue(OPEN, false).setValue(POWERED, false).setValue(HINGE, hingeSide(context));
    }

    /**
     * {@code ItemModDoor.placeDoorBlock}: the hinge is right when the far side already holds the
     * same door and the near side does not, or when the near side has more full cubes than the far
     * side (the two blocks above the floor are counted). The near side is
     * {@code facing.getClockWise()}, which is exactly the {@code offsetX/offsetZ} table of the
     * original ({@code meta 0 -> +Z}, {@code 1 -> -X}, {@code 2 -> -Z}, {@code 3 -> +X}).
     */
    public DoorHingeSide hingeSide(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction offset = context.getHorizontalDirection().getClockWise();
        BlockPos near = pos.relative(offset);
        BlockPos far = pos.relative(offset.getOpposite());
        int nearSolid = solid(level, near) + solid(level, near.above());
        int farSolid = solid(level, far) + solid(level, far.above());
        boolean nearDoor = door(level, near) || door(level, near.above());
        boolean farDoor = door(level, far) || door(level, far.above());
        if (farDoor && !nearDoor) return DoorHingeSide.RIGHT;
        return nearSolid > farSolid ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT;
    }

    private boolean door(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(this);
    }

    private static int solid(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isSolidRender(level, pos) ? 1 : 0;
    }
}
