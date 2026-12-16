package com.hbm.port.world.world2.dungeon.room;

import com.hbm.port.block.crate.CrateRegistration;
import com.hbm.port.block.jungle.JungleRegistration;
import com.hbm.port.world.world2.dungeon.CellularDungeon;
import com.hbm.port.world.world2.dungeon.CellularDungeonRoom;
import com.hbm.port.world.world2.dungeon.DungeonDirection;
import com.hbm.port.world.world2.dungeon.DungeonToolbox;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.JungleDungeon;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.world.generator.room.JungleDungeonRoom}: the common jungle room.
 * The base main job writes the floor, air volume and ceiling and then rolls the original
 * 1-in-10 lava floor, 1-in-10 jungle crate, 1-in-5 floor-hole attempt; walls are queued as
 * separate timed jobs with the original 3 x 3 door openings.
 */
public class JungleDungeonRoom extends CellularDungeonRoom {
    public JungleDungeonRoom(CellularDungeon parent) {
        super(parent);
    }

    @Override
    public void generateMain(Level world, int x, int y, int z) {
        if (!(this.parent instanceof JungleDungeon)) return;

        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                DungeonToolbox.generateBox(world, x, y, z, parent.width, 1, parent.width, parent.floor);
                DungeonToolbox.generateBox(world, x, y + 1, z, parent.width, parent.height - 1, parent.width,
                        Blocks.AIR.defaultBlockState());
                DungeonToolbox.generateBox(world, x, y + parent.height - 1, z, parent.width, 1, parent.width,
                        parent.ceiling);

                int rtd = world.getRandom().nextInt(50);

                // 1:10 chance to have a lava floor
                if (rtd < 5) {
                    List<BlockState> metas = new ArrayList<>();
                    metas.add(JungleBlocks.cracked());
                    metas.add(JungleBlocks.lava());
                    metas.add(JungleBlocks.lava());
                    DungeonToolbox.generateBox(world, x + parent.width / 2 - 1, y, z + parent.width / 2 - 1,
                            3, 1, 3, metas);

                // 1:5 chance to have a jungle crate
                } else if (rtd < 10) {
                    world.setBlock(new BlockPos(x + 1 + world.getRandom().nextInt(parent.width - 1), y + 1,
                            z + 1 + world.getRandom().nextInt(parent.width - 1)),
                            CrateRegistration.JUNGLE.get().defaultBlockState(), 2);

                // 1:5 chance to try for making a hole
                } else if (rtd < 20) {
                    if (!((JungleDungeon) parent).hasHole) {
                        boolean punched = false;
                        for (int a = 0; a < 3; a++) {
                            for (int b = 0; b < 3; b++) {
                                BlockState bl = world.getBlockState(new BlockPos(x + 1 + a, y - 4, z + 1 + b));
                                if (world.getBlockState(new BlockPos(x + 1 + a, y - 1, z + 1 + b)).is(Blocks.AIR)) {
                                    if (JungleBlocks.isBrick(bl) || bl.is(JungleRegistration.TRAP.get())) {
                                        world.setBlock(new BlockPos(x + 1 + a, y, z + 1 + b),
                                                JungleBlocks.fragile(), 3);
                                        punched = true;
                                    }
                                }
                            }
                        }
                        if (punched) ((JungleDungeon) parent).hasHole = true;
                    }
                }
            }
        });
    }

    @Override
    public void generateWall(Level world, int x, int y, int z, DungeonDirection wall, boolean door) {
        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                if (wall == DungeonDirection.NORTH) {
                    DungeonToolbox.generateBox(world, x, y + 1, z, parent.width, parent.height - 2, 1, parent.wall);
                    if (door) {
                        DungeonToolbox.generateBox(world, x + parent.width / 2 - 1, y + 1, z, 3, 3, 1,
                                Blocks.AIR.defaultBlockState());
                    }
                }
                if (wall == DungeonDirection.SOUTH) {
                    DungeonToolbox.generateBox(world, x, y + 1, z + parent.width - 1, parent.width, parent.height - 2,
                            1, parent.wall);
                    if (door) {
                        DungeonToolbox.generateBox(world, x + parent.width / 2 - 1, y + 1, z + parent.width - 1,
                                3, 3, 1, Blocks.AIR.defaultBlockState());
                    }
                }
                if (wall == DungeonDirection.WEST) {
                    DungeonToolbox.generateBox(world, x, y + 1, z, 1, parent.height - 2, parent.width, parent.wall);
                    if (door) {
                        DungeonToolbox.generateBox(world, x, y + 1, z + parent.width / 2 - 1, 1, 3, 3,
                                Blocks.AIR.defaultBlockState());
                    }
                }
                if (wall == DungeonDirection.EAST) {
                    DungeonToolbox.generateBox(world, x + parent.width - 1, y + 1, z, 1, parent.height - 2,
                            parent.width, parent.wall);
                    if (door) {
                        DungeonToolbox.generateBox(world, x + parent.width - 1, y + 1, z + parent.width / 2 - 1,
                                1, 3, 3, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        });
    }

    protected static boolean isPlainBrick(BlockState state) {
        return JungleBlocks.isBrick(state);
    }

    protected static boolean isBrickOrTrap(BlockState state) {
        return JungleBlocks.isBrickOrTrap(state);
    }

    protected static BlockState trap(int ordinal) {
        return JungleBlocks.trap(ordinal);
    }
}
