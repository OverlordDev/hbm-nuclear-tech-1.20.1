package com.hbm.port.block.radio;

import com.hbm.port.block.bomb.ChargeBlock;
import com.hbm.port.block.bomb.ChargeBlockEntity;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Port of {@code com.hbm.world.gen.util.LogicBlockConditions}. */
public final class LogicBlockConditions {
    public static LinkedHashMap<String, Function<LogicBlock.TileEntityLogicBlock, Boolean>> conditions;

    public static Function<LogicBlock.TileEntityLogicBlock, Boolean> EMPTY = (tile) -> false;

    private static Function<LogicBlock.TileEntityLogicBlock, Boolean> playerCube(int radius) {
        return (tile) -> {
            Level world = tile.getLevel();
            BlockPos pos = tile.getBlockPos();
            AABB box = tileBox(pos, radius);
            return !world.getEntitiesOfClass(Player.class, box).isEmpty();
        };
    }

    /**
     * 1.7.10 built {@code getBoundingBox(x, y, z, x + 1, y - 2, z + 1).expand(n, n, n)} without
     * normalising the inverted Y pair, so the Y interval is {@code [y - n, y - 2 + n]}.
     */
    static AABB tileBox(BlockPos pos, int radius) {
        return new AABB(pos.getX() - radius, pos.getY() - radius, pos.getZ() - radius,
                pos.getX() + 1 + radius, pos.getY() - 2 + radius, pos.getZ() + 1 + radius);
    }

    public static Function<LogicBlock.TileEntityLogicBlock, Boolean> PLAYER_CUBE_3 = playerCube(3);
    public static Function<LogicBlock.TileEntityLogicBlock, Boolean> PLAYER_CUBE_5 = playerCube(5);
    public static Function<LogicBlock.TileEntityLogicBlock, Boolean> PLAYER_CUBE_25 = playerCube(25);

    public static Function<LogicBlock.TileEntityLogicBlock, Boolean> REDSTONE = (tile) ->
            tile.getLevel().hasNeighborSignal(tile.getBlockPos());

    public static Function<LogicBlock.TileEntityLogicBlock, Boolean> BOMB_CRANE = (tile) -> {
        Level world = tile.getLevel();
        BlockPos pos = tile.getBlockPos();
        if (tile.phase == 0) {
            BlockPos above = pos.above();
            world.setBlock(above, ExplosivesRegistration.CHARGE_C4.get().defaultBlockState()
                    .setValue(ChargeBlock.FACING, Direction.UP), 3);
            if (world.getBlockEntity(above) instanceof ChargeBlockEntity bomb) bomb.timer = 200;
        }
        return !world.getEntitiesOfClass(Player.class, tileBox(pos, 10)).isEmpty();
    };

    public static List<String> getConditionNames() {
        return new ArrayList<>(conditions.keySet());
    }

    private LogicBlockConditions() { }

    static {
        initialize();
    }

    public static void initialize() {
        conditions = new LinkedHashMap<>();
        conditions.put("EMPTY", EMPTY);
        conditions.put("PLAYER_CUBE_3", PLAYER_CUBE_3);
        conditions.put("PLAYER_CUBE_5", PLAYER_CUBE_5);
        conditions.put("PLAYER_CUBE_25", PLAYER_CUBE_25);
        conditions.put("BOMB_CRANE", BOMB_CRANE);
        conditions.put("REDSTONE", REDSTONE);
    }
}
