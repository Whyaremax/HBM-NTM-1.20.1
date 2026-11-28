package com.hbm_m.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** The original depth deposit's spherical ore core and depth-stone shell. */
public record DepthDepositConfiguration(BlockState ore, BlockState filler, int radius, double fill)
        implements FeatureConfiguration {
    public static final Codec<DepthDepositConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockState.CODEC.fieldOf("ore").forGetter(DepthDepositConfiguration::ore),
            BlockState.CODEC.fieldOf("filler").forGetter(DepthDepositConfiguration::filler),
            Codec.intRange(1, 8).fieldOf("radius").forGetter(DepthDepositConfiguration::radius),
            Codec.doubleRange(0.1D, 1D).fieldOf("fill").forGetter(DepthDepositConfiguration::fill)
    ).apply(instance, DepthDepositConfiguration::new));

    public DepthDepositConfiguration {
        if (ore == null || filler == null || radius < 1 || radius > 8 || !Double.isFinite(fill) || fill < .1D || fill > 1D)
            throw new IllegalArgumentException("Invalid depth-deposit definition");
    }
}
