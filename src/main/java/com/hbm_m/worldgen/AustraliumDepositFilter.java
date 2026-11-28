package com.hbm_m.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Limits ore starts to the original deposit at X/Z -400, without loading any neighbors. */
public final class AustraliumDepositFilter extends PlacementFilter {
    public static final AustraliumDepositFilter INSTANCE = new AustraliumDepositFilter();
    public static final Codec<AustraliumDepositFilter> CODEC = Codec.unit(INSTANCE);

    private AustraliumDepositFilter() {}

    @Override protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return inside(pos.getX()) && inside(pos.getZ());
    }

    private static boolean inside(int coordinate) { return coordinate >= -450 && coordinate <= -350; }

    @Override public PlacementModifierType<?> type() { return ModWorldGen.AUSTRALIUM_DEPOSIT.get(); }
}
