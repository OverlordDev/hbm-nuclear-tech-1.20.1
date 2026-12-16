package com.hbm.port.world.world2.dungeon.room;

import com.hbm.port.world.world2.dungeon.CellularDungeon;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class JungleDungeonRoomSpiders extends JungleDungeonRoom {
    public JungleDungeonRoomSpiders(CellularDungeon parent) { super(parent); }

    @Override
    public void generateMain(final Level world, final int x, final int y, final int z) {
        super.generateMain(world, x, y, z);
        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                BlockPos pos = new BlockPos(x + 2, y + 4, z + 2);
                if (isPlainBrick(world.getBlockState(pos))) {
                    world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_SPIDERS), 3);
                }
            }
        });
    }
}
