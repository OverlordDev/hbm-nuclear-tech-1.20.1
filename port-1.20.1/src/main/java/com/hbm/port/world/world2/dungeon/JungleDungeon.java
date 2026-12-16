package com.hbm.port.world.world2.dungeon;

import com.hbm.port.block.jungle.JungleRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.world.generator.JungleDungeon}: 5 x 5 x 25 x 25 cellular jungle
 * dungeon with the original palettes (2 floor, 116 wall, 2 ceiling entries) and the trailing
 * timed job that either punches the circle block into a random room of the bottom floor or
 * resets {@code hasHole}. The original singleton instance is shared across the three stacked
 * floors (y 20, 24, 28), so the timed circle jobs read the last composed cell map; that
 * behaviour is preserved.
 */
public class JungleDungeon extends CellularDungeon {
    public boolean hasHole = false;

    public JungleDungeon(int width, int height, int dimX, int dimZ, int tries, int branches) {
        super(width, height, dimX, dimZ, tries, branches);

        this.floor.add(JungleBlocks.brick());
        this.floor.add(JungleBlocks.cracked());

        for (int i = 0; i < 50; i++) {
            this.wall.add(JungleBlocks.brick());
            this.wall.add(JungleBlocks.cracked());
        }
        for (int i = 0; i < 16; i++) {
            this.wall.add(JungleBlocks.glyph(i));
        }

        this.ceiling.add(JungleBlocks.brick());
        this.ceiling.add(JungleBlocks.cracked());
    }

    @Override
    public void generate(Level world, int x, int y, int z, RandomSource rand) {
        super.generate(world, x, y, z, rand);

        TimedGenerator.addOp(world, new TimedGenerator.ITimedJob() {
            @Override
            public void work() {
                JungleDungeon that = JungleDungeon.this;
                if (!that.hasHole) {
                    List<int[]> rooms = new ArrayList<>();
                    for (int i = 0; i < that.cells.length; i++) {
                        for (int j = 0; j < that.cells[0].length; j++) {
                            if (that.cells[i][j] != null) rooms.add(new int[]{i, j});
                        }
                    }
                    if (!rooms.isEmpty()) {
                        int ix = x - dimX * width / 2;
                        int iz = z - dimZ * width / 2;
                        int[] room = rooms.get(world.getRandom().nextInt(rooms.size()));
                        world.setBlock(new BlockPos(ix + room[0] * (width - 1) + width / 2, y,
                                iz + room[1] * (width - 1) + width / 2), JungleRegistration.CIRCLE.get().defaultBlockState(), 3);
                    }
                }
                that.hasHole = false;
            }
        });
    }
}
