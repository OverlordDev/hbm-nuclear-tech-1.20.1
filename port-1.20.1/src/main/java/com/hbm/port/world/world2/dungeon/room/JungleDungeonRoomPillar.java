package com.hbm.port.world.world2.dungeon.room;

import com.hbm.port.world.world2.dungeon.CellularDungeon;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class JungleDungeonRoomPillar extends JungleDungeonRoom {
    public JungleDungeonRoomPillar(CellularDungeon parent) { super(parent); }

    @Override
    public void generateMain(final Level world, final int x, final int y, final int z) {
        super.generateMain(world, x, y, z);
        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                for (int a = 0; a < 3; a++) {
                    for (int b = 0; b < 3; b++) {
                        if (a == 1 && b == 1) continue;
                        BlockPos pos = new BlockPos(x + 1 + a, y + 4, z + 1 + b);
                        if (isBrickOrTrap(world.getBlockState(pos))) {
                            world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_PILLAR), 3);
                        }
                    }
                }
            }
        });
    }
}
