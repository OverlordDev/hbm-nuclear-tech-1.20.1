package com.hbm.port.world.world2.dungeon.room;

import com.hbm.port.world.world2.dungeon.CellularDungeon;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class JungleDungeonRoomFire extends JungleDungeonRoom {
    public JungleDungeonRoomFire(CellularDungeon parent) { super(parent); }

    @Override
    public void generateMain(final Level world, final int x, final int y, final int z) {
        super.generateMain(world, x, y, z);
        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                for (int a = 0; a < 3; a++) {
                    for (int b = 0; b < 3; b++) {
                        if (a == 1 && b == 1) continue;
                        BlockPos pos = new BlockPos(x + 1 + a, y, z + 1 + b);
                        BlockState bl = world.getBlockState(pos);
                        if (isBrickOrTrap(bl)) {
                            world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_FIRE), 3);
                        }
                    }
                }
            }
        });
    }
}
