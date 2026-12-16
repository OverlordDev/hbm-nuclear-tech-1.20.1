package com.hbm.port.machine.bedrock;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Worldgen bridge for {@code BedrockOre}: the placed feature fixes the bedrock layer (absolute
 * Y 0) and the 1-in-10 rarity; this feature adds the original {@code i + rand.nextInt(2) + 8}
 * chunk-centre offset and runs {@code generateAuto} or the nether weighted pick.
 */
public class BedrockOreFeature extends Feature<BedrockOreFeatureConfig> {
    public BedrockOreFeature(Codec<BedrockOreFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<BedrockOreFeatureConfig> context) {
        BlockPos origin = context.origin();
        int x = origin.getX() + context.random().nextInt(2) + 8;
        int z = origin.getZ() + context.random().nextInt(2) + 8;
        int placed = "nether".equals(context.config().mode())
                ? BedrockOreGeneration.generateNether(context.level(), x, z, origin.getY(), context.config().depthRock(), context.random())
                : BedrockOreGeneration.generateAuto(context.level(), x, z, origin.getY(), context.config().depthRock(), context.random());
        return placed > 0;
    }
}
