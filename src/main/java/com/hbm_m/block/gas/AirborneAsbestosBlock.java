package com.hbm_m.block.gas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A visible fine-particle cloud and the sole asbestos exposure path.
 *
 * <p>Asbestos ores, powders, ingots, blocks, armor, recipes, inventories, and
 * machine processing are intentionally harmless. Exposure is server-authoritative
 * and occurs only while a living entity physically occupies this HBM block.</p>
 */
public final class AirborneAsbestosBlock extends Block {

    public AirborneAsbestosBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Legacy clouds dissipated rather than becoming permanent invisible traps.
        if (random.nextInt(50) == 0) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.MYCELIUM,
                    pos.getX() + random.nextDouble(),
                    pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(),
                    0.0D, 0.005D, 0.0D);
        }
    }
}
