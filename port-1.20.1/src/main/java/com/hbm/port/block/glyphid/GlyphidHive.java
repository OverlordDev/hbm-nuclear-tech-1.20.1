package com.hbm.port.block.glyphid;

import com.hbm.port.entity.glyphid.Glyphid2Registration;
import com.hbm.port.block.ladders.LaddersRegistration;
import com.hbm.port.world.loot.LootGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.world.feature.GlyphidHive.generateSmall}: the 11 x 11 x 5 hive
 * schematic a scout builds at the end of its five-step sequence and the worldgen hive used.
 *
 * <p>The schematic array, the {@code 4 - j} layer order, the {@code -5 / -2} offset and the
 * 1-in-3 spawner roll are the original ones. Substitutions: the original subtype metadata is now
 * three separate base/spawner blocks ({@link GlyphidBaseBlock}). The nest cells keep the original
 * three-way roll: skeleton skull (with the original random rotation), a {@code deco_loot} pile
 * filled by {@code LootGenerator.lootBones}, or — only when {@code loot} is set — a
 * {@code deco_loot} pile filled by {@code lootGlyphidHive}; the last falls back to hive wall
 * when {@code loot} is false, exactly like the original.</p>
 */
public final class GlyphidHive {
    public static final int[][][] SCHEMATIC_SMALL = new int[][][] {
        {
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
        },
        {
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,0,1,1,1,1,1,0,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,0,1,1,1,1,1,0,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
        },
        {
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,1,1,1,3,3,3,1,1,1,0},
            {0,1,1,1,3,3,3,1,1,1,0},
            {0,1,1,1,3,3,3,1,1,1,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
        },
        {
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,1,1,2,2,2,1,1,0,0},
            {0,1,1,2,2,2,2,2,1,1,0},
            {0,1,1,2,2,2,2,2,1,1,0},
            {0,1,1,2,2,2,2,2,1,1,0},
            {0,0,1,1,2,2,2,1,1,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
        },
        {
            {0,0,0,0,0,0,0,0,0,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,1,1,1,1,1,1,1,1,1,0},
            {0,1,1,1,1,1,1,1,1,1,0},
            {0,1,1,1,1,1,1,1,1,1,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,1,1,1,1,1,1,1,0,0},
            {0,0,0,0,1,1,1,0,0,0,0},
            {0,0,0,0,0,0,0,0,0,0,0},
        }
    };

    public static void generateSmall(LevelAccessor level, int x, int y, int z, RandomSource random,
                                     boolean infected, boolean loot) {
        int variant = infected ? 1 : 0;

        for (int i = 0; i < 11; i++) {
            for (int j = 0; j < 5; j++) {
                for (int k = 0; k < 11; k++) {
                    int block = SCHEMATIC_SMALL[4 - j][i][k];
                    BlockPos pos = new BlockPos(x + i - 5, y + j - 2, z + k - 5);

                    switch (block) {
                        case 1 -> level.setBlock(pos, base(variant), 2);
                        case 2 -> level.setBlock(pos,
                                random.nextInt(3) == 0 ? spawner(variant) : base(variant), 2);
                        case 3 -> {
                            int roll = random.nextInt(3);
                            if (roll == 0) {
                                level.setBlock(pos, Blocks.SKELETON_SKULL.defaultBlockState()
                                        .setValue(SkullBlock.ROTATION, random.nextInt(16)), 2);
                            } else if (roll == 1) {
                                level.setBlock(pos, LaddersRegistration.LOOT.get().defaultBlockState(), 2);
                                LootGenerator.lootBones(level, pos, random);
                            } else if (loot) {
                                level.setBlock(pos, LaddersRegistration.LOOT.get().defaultBlockState(), 2);
                                LootGenerator.lootGlyphidHive(level, pos, random);
                            } else {
                                level.setBlock(pos, base(variant), 2);
                            }
                        }
                        default -> { }
                    }
                }
            }
        }
    }

    public static BlockState base(int variant) {
        return switch (variant) {
            case 1 -> Glyphid2Registration.GLYPHID_BASE_INFESTED.get().defaultBlockState();
            case 2 -> Glyphid2Registration.GLYPHID_BASE_RAD.get().defaultBlockState();
            default -> Glyphid2Registration.GLYPHID_BASE.get().defaultBlockState();
        };
    }

    public static BlockState spawner(int variant) {
        return switch (variant) {
            case 1 -> Glyphid2Registration.GLYPHID_SPAWNER_INFESTED.get().defaultBlockState();
            case 2 -> Glyphid2Registration.GLYPHID_SPAWNER_RAD.get().defaultBlockState();
            default -> Glyphid2Registration.GLYPHID_SPAWNER.get().defaultBlockState();
        };
    }

    private GlyphidHive() { }
}
