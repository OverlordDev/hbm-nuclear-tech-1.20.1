package com.hbm.port.block.depth;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Config of one {@code DepthDeposit.generateCondition*} call: ore core, filler stratum, replaced rock, sphere size and ore fill. */
public record DepthDepositConfig(Block ore, Block filler, Block target, int size, double fill)
        implements FeatureConfiguration {
    public static final Codec<DepthDepositConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("ore").forGetter(DepthDepositConfig::ore),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("filler").forGetter(DepthDepositConfig::filler),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("target").forGetter(DepthDepositConfig::target),
            Codec.INT.fieldOf("size").forGetter(DepthDepositConfig::size),
            Codec.DOUBLE.fieldOf("fill").forGetter(DepthDepositConfig::fill))
            .apply(instance, DepthDepositConfig::new));
}
