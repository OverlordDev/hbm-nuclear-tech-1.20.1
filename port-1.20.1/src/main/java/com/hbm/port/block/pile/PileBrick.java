package com.hbm.port.block.pile;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

final class PileBrick extends Graphite implements ISpecialToolable {
    private int probe(Level l, BlockPos p, Direction d, int limit) {
        int n = 0;
        while (n < limit && l.getBlockState(p.relative(d, n + 1)).is(this)) n++;
        return n;
    }

    static boolean error(Player player, String message, boolean result) {
        player.sendSystemMessage(Component.literal(message));
        return result;
    }

    @Override public boolean onToolUse(Level l, Player player, BlockPos p, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (tool != SpecialToolType.HAND_DRILL || side.getAxis().isVertical()) return false;
        if (l.isClientSide) return true;
        Direction d = side.getOpposite(), left = d.getCounterClockWise();
        int up = probe(l, p, Direction.UP, 14), down = probe(l, p, Direction.DOWN, 14 - up);
        int a = probe(l, p, left, 14), b = probe(l, p, left.getOpposite(), 14 - a);
        int back = probe(l, p, d, 15);
        if (up + down < 4) return error(player, "Height too low (<5)", true);
        if (a + b < 4) return error(player, "Width too low (<5)", true);
        if (back < 4) return error(player, "Depth too low (<5)", true);
        if (up == 0 || down == 0 || a == 0 || b == 0) return error(player, "Core cannot be on an edge", true);
        Map<BlockPos, Integer> volume = new LinkedHashMap<>();
        for (int h = -down; h <= up; h++) {
            for (int v = -a; v <= b; v++) {
                for (int i = 0; i <= back; i++) {
                    BlockPos q = p.above(h).relative(left, -v).relative(d, i);
                    if (!l.getBlockState(q).is(this)) return error(player, "Graphite block missing", true);
                    int edges = (h == -down || h == up ? 1 : 0) + (v == -a || v == b ? 1 : 0) + (i == 0 || i == back ? 1 : 0);
                    volume.put(q, q.equals(p) ? 1 : edges > 1 ? 8 : 0);
                }
            }
        }
        volume.forEach((q, role) -> {
            l.setBlockAndUpdate(q, PileBlock.state(role));
            PileEntity part = (PileEntity) l.getBlockEntity(q);
            part.core = p.immutable();
            if (role == 1) part.sim = new Simulation(part, d.getAxis(), up, down, a, b, back + 1);
            part.setChanged();
        });
        return true;
    }
}
