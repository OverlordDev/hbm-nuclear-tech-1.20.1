package com.hbm.port.machine.bedrock;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Config of one {@code BedrockOre} worldgen call: {@code auto} (surface) or {@code nether}, plus the depth-rock filler. */
public record BedrockOreFeatureConfig(String mode, Block depthRock) implements FeatureConfiguration {
    public static final Codec<BedrockOreFeatureConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("mode").forGetter(BedrockOreFeatureConfig::mode),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("depth_rock").forGetter(BedrockOreFeatureConfig::depthRock))
            .apply(instance, BedrockOreFeatureConfig::new));
}
