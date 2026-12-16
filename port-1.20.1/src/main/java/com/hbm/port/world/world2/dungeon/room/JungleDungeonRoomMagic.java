package com.hbm.port.world.world2.dungeon.room;

import com.hbm.port.world.world2.dungeon.CellularDungeon;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class JungleDungeonRoomMagic extends JungleDungeonRoom {
    public JungleDungeonRoomMagic(CellularDungeon parent) { super(parent); }

    @Override
    public void generateMain(final Level world, final int x, final int y, final int z) {
        super.generateMain(world, x, y, z);
        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                int ix = world.getRandom().nextInt(3) + 1;
                int iz = world.getRandom().nextInt(3) + 1;
                BlockPos pos = new BlockPos(x + ix, y, z + iz);
                if (isPlainBrick(world.getBlockState(pos))) {
                    world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_MAGIC_CONVERSION), 3);
                }
            }
        });
    }
}
