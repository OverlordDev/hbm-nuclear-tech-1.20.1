package com.hbm.port.world.world2.plants;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Configured-feature config for {@link LegacyFlowerFeature}: the plant block to scatter. */
public record LegacyFlowerConfiguration(Block state) implements FeatureConfiguration {
    public static final Codec<LegacyFlowerConfiguration> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(BuiltInRegistries.BLOCK.byNameCodec().fieldOf("state").forGetter(LegacyFlowerConfiguration::state))
                    .apply(instance, LegacyFlowerConfiguration::new));
}
