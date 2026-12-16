package com.hbm.port.world.world2.dungeon.room;

import com.hbm.port.world.world2.dungeon.CellularDungeon;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class JungleDungeonRoomArrowFire extends JungleDungeonRoom {
    public JungleDungeonRoomArrowFire(CellularDungeon parent) { super(parent); }

    @Override
    public void generateMain(final Level world, final int x, final int y, final int z) {
        super.generateMain(world, x, y, z);
        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
                    @Override
                    public void work() {
                        BlockPos pos = new BlockPos(x + parent.width / 2, y + 2, z);
                        if (isPlainBrick(world.getBlockState(pos))) {
                            world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_FLAMING_ARROW), 3);
                        }
                        pos = new BlockPos(x + parent.width / 2, y + 2, z + parent.width - 1);
                        if (isPlainBrick(world.getBlockState(pos))) {
                            world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_FLAMING_ARROW), 3);
                        }
                        pos = new BlockPos(x, y + 2, z + parent.width / 2);
                        if (isPlainBrick(world.getBlockState(pos))) {
                            world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_FLAMING_ARROW), 3);
                        }
                        pos = new BlockPos(x + parent.width - 1, y + 2, z + parent.width / 2);
                        if (isPlainBrick(world.getBlockState(pos))) {
                            world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_FLAMING_ARROW), 3);
                        }
                    }
                });
            }
        });
    }
}
