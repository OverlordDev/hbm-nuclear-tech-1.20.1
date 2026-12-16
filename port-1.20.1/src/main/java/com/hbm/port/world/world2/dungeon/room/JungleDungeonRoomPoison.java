package com.hbm.port.world.world2.dungeon.room;

import com.hbm.port.world.world2.dungeon.CellularDungeon;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class JungleDungeonRoomPoison extends JungleDungeonRoom {
    public JungleDungeonRoomPoison(CellularDungeon parent) { super(parent); }

    @Override
    public void generateMain(final Level world, final int x, final int y, final int z) {
        super.generateMain(world, x, y, z);
        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
                    @Override
                    public void work() {
                        for (int i = 1; i < 4; i++) {
                            BlockPos pos = new BlockPos(x, y + 2, z + i);
                            if (isPlainBrick(world.getBlockState(pos))) {
                                world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_POISON_DART), 3);
                            }
                        }
                        for (int i = 1; i < 4; i++) {
                            BlockPos pos = new BlockPos(x + parent.width - 1, y + 2, z + i);
                            if (isPlainBrick(world.getBlockState(pos))) {
                                world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_POISON_DART), 3);
                            }
                        }
                        for (int i = 1; i < 4; i++) {
                            BlockPos pos = new BlockPos(x + i, y + 2, z);
                            if (isPlainBrick(world.getBlockState(pos))) {
                                world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_POISON_DART), 3);
                            }
                        }
                        for (int i = 1; i < 4; i++) {
                            BlockPos pos = new BlockPos(x + i, y + 2, z + parent.width - 1);
                            if (isPlainBrick(world.getBlockState(pos))) {
                                world.setBlock(pos, JungleBlocks.trap(JungleBlocks.TRAP_POISON_DART), 3);
                            }
                        }
                    }
                });
            }
        });
    }
}
