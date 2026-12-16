package com.hbm.port.world.world2.dungeon.room;

import com.hbm.port.world.world2.dungeon.CellularDungeon;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class JungleDungeonRoomWeakness extends JungleDungeonRoom {
    public JungleDungeonRoomWeakness(CellularDungeon parent) { super(parent); }

    @Override
    public void generateMain(final Level world, final int x, final int y, final int z) {
        super.generateMain(world, x, y, z);
        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                for (int a = 1; a < 4; a++) {
                    for (int b = 1; b < 4; b++) {
                        if (world.getRandom().nextInt(2) == 0) {
                            BlockPos pos = new BlockPos(x + a, y, z + b);
                            if (isPlainBrick(world.getBlockState(pos))) {
                                world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_WEAKNESS), 3);
                            }
                        }
                    }
                }
            }
        });
    }
}
