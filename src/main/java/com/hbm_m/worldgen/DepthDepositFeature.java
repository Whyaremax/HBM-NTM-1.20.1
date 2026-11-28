package com.hbm_m.worldgen;

import com.hbm_m.config.ModClothConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Legacy DepthDeposit geometry, translated to the dimension's minimum height.
 * The sealed bottom layer is never touched; only natural vanilla host rock is
 * replaced, never arbitrary structures or already-generated resource blocks.
 */
public final class DepthDepositFeature extends Feature<DepthDepositConfiguration> {
    public DepthDepositFeature() { super(DepthDepositConfiguration.CODEC); }

    public static boolean isHost(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE) || state.is(Blocks.BEDROCK);
    }

    @Override public boolean place(FeaturePlaceContext<DepthDepositConfiguration> context) {
        if (!ModClothConfig.get().enableDepthDeposits) return false;
        var level = context.level(); var random = context.random(); var config = context.config(); var center = context.origin();
        int radius = config.radius(), placed = 0;
        var at = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x++) for (int y = -radius; y <= radius; y++) for (int z = -radius; z <= radius; z++) {
            at.set(center.getX() + x, center.getY() + y, center.getZ() + z);
            if (at.getY() <= level.getMinBuildHeight() || at.getY() >= level.getMaxBuildHeight() || !level.ensureCanWrite(at)) continue;
            if (!isHost(level.getBlockState(at))) continue;
            double distance = Math.sqrt(x * x + y * y + z * z);
            // Preserve the source's two separate random surface perturbations.
            if (distance + random.nextInt(2) < radius * config.fill()) {
                level.setBlock(at, config.ore(), 2); placed++;
            } else if (distance + random.nextInt(2) <= radius) {
                level.setBlock(at, config.filler(), 2);
            }
        }
        return placed > 0;
    }
}
