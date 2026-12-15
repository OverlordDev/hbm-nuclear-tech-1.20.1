package com.hbm.port.block.soyuz;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;

enum Layout {
    LAMBDA(7, 7, new int[][] {
        {1,0,7,7,7,7}, {2,-2,7,-6,7,7}, {2,-2,-6,7,7,7}, {2,-2,7,7,7,-6}, {2,-2,7,7,-6,7}
    }),
    SOYUZ(2, 27, new int[][] {
        {2,0,2,2,2,2}, {3,0,2,1,1,2}, {2,-2,2,2,-2,10}, {2,-2,10,-2,2,10},
        {3,-3,9,1,1,9}, {1,0,2,2,-6,10}, {1,0,10,-6,2,2}, {1,0,10,-6,-6,10},
        {0,0,0,0,-10,58,2,0,0}, {1,-1,0,0,-56,58,2,0,0},
        {0,0,0,0,-10,58,-10,0,0}, {1,-1,0,0,-56,58,-10,0,0},
        {2,0,2,1,7,-3}, {2,0,2,1,7,-3,-7,0,0}, {0,0,1,1,7,-3,-4,2,0},
        {1,-1,5,5,7,-3,-4,2,0}, {3,-2,4,4,7,-3,-4,2,0}, {6,-4,3,3,7,-3,-4,2,0},
        {51,-7,2,2,7,-3,-4,2,0}, {7,0,-2,3,2,2,0,0,5}
    }),
    LEGACY(0, 27, new int[][] {
        {0,1,6,6,6,6}, {-2,4,-3,6,-3,6}, {-2,4,6,-3,-3,6}, {-2,4,6,-3,6,-3},
        {-2,4,-3,6,6,-3}, {0,4,1,1,-6,8}, {0,4,2,2,9,-5}
    }),
    CAPSULE(0, 19, new int[0][]), CORE(0, 0, new int[0][]);

    final int offset, slots;
    final int[][] boxes;

    Layout(int offset, int slots, int[][] boxes) {
        this.offset = offset;
        this.slots = slots;
        this.boxes = boxes;
    }

    // XR dimensions are up, down, north, south, west, east in the SOUTH frame.
    Set<BlockPos> cells(BlockPos origin, Direction dir) {
        return cells(origin, dir, false);
    }

    Set<BlockPos> cells(BlockPos origin, Direction dir, boolean clearance) {
        Set<BlockPos> result = new LinkedHashSet<>();
        Direction rot = dir.getCounterClockWise();
        for (int[] b : boxes) {
            // LaunchpadSoyuz.checkRequirement checks a different last box from fillSpace.
            if (clearance && this == SOYUZ && b == boxes[boxes.length - 1]) b = new int[]{7,0,-6,7,7,-3,-4,0,0};
            BlockPos center = b.length == 6 ? origin : origin.relative(dir, b[6]).above(b[7]).relative(rot, b[8]);
            for (int y = -b[1]; y <= b[0]; y++) for (int z = -b[2]; z <= b[3]; z++) {
                BlockPos row = center.above(y).relative(dir, z);
                for (int x = -b[4]; x <= b[5]; x++) result.add(row.relative(rot, x));
            }
        }
        return result;
    }

    boolean port(int forward, int y, int side) {
        if (this == LEGACY) return y == 0 && Math.max(Math.abs(forward), Math.abs(side)) == 6;
        if (y != 1) return false;
        if (this == LAMBDA) return forward == 7 && side <= -2 && side >= -6;
        return ((forward == 2 || forward == -10) && socket(side)) || (side == -10 && socket(forward));
    }

    private static boolean socket(int n) { return n == 1 || n == -1 || n == -7 || n == -9; }

    // Inclusive x,y,z bounds relative to the construction core, grouped by material.
    static final int[][] COMPONENTS = {
        {-6,3,-6,6,4,6}, {-1,3,-8,1,4,-7}, {-2,3,7,2,4,9}, {-2,51,5,2,51,9}, {-1,38,-8,1,38,-6},
        {3,0,3,6,2,6}, {-6,0,3,-3,2,6}, {-6,0,-6,-3,2,-3}, {3,0,-6,6,2,-3},
        {-1,0,-8,1,2,-6}, {-2,0,5,2,2,9}, {-1,5,6,1,50,8}, {0,5,-7,0,37,-7}
    };

    static void assemble(Level level, BlockPos p) {
        Block smooth = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "concrete_smooth"));
        Block concrete = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", "concrete"));
        for (int i = 0; i < COMPONENTS.length; i++) {
            int[] b = COMPONENTS[i];
            for (BlockPos q : BlockPos.betweenClosed(p.offset(b[0], b[1], b[2]), p.offset(b[3], b[4], b[5]))) {
                Block found = level.getBlockState(q).getBlock();
                if (i < 5 ? found != SoyuzRegistration.PLATE.get() : i < 11 ? found != concrete && found != smooth
                        : found != SoyuzRegistration.SCAFFOLD.get()) return;
            }
        }
        for (int i : new int[]{3, 4, 10, 11, 12}) {
            int[] b = COMPONENTS[i];
            for (BlockPos q : BlockPos.betweenClosed(p.offset(b[0], b[1], b[2]), p.offset(b[3], b[4], b[5]))) {
                level.removeBlock(q, false);
            }
        }
        level.removeBlock(p, false);
        ((SoyuzBlock) SoyuzRegistration.LEGACY.get()).form(level, p.above(4), Direction.EAST);
    }
}
