package com.hbm_m.block.bomb;

import com.hbm_m.radiation.LocalRadiation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Bounded, persistent volcano source created by the tectonic missile.
 *
 * <p>The legacy core performed several unbounded explosions every ten ticks. This version keeps
 * its visible magma-channel identity while doing a fixed amount of work and never loading a chunk.
 * Breaking the core is the supported cleanup path; scheduled block ticks persist across restarts.</p>
 */
public final class VolcanoCoreBlock extends Block {
    private static final int UPDATE_TICKS = 10;
    private final boolean radioactive;

    public VolcanoCoreBlock(Properties properties, boolean radioactive) {
        super(properties);
        this.radioactive = radioactive;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!level.isClientSide) level.scheduleTick(pos, this, UPDATE_TICKS);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos).is(this)) return;

        // The characteristic 3x3 magma throat, capped at 26 bounded mutations per update.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dy != 0 || dz != 0) placeMagma(level, pos.offset(dx, dy, dz));
                }
            }
        }

        // Open/raise a narrow, irregular channel without synchronous radius scans.
        for (int index = 0; index < 8; index++) {
            int dx = random.nextInt(9) - 4;
            int dz = random.nextInt(9) - 4;
            int dy = random.nextInt(19) - 8;
            placeMagma(level, pos.offset(dx, dy, dz));
        }

        // One Gaussian-like surface melt sample per update preserves the volcanic spread at a safe rate.
        int sx = pos.getX() + random.nextInt(25) - 12;
        int sz = pos.getZ() + random.nextInt(25) - 12;
        BlockPos sample = new BlockPos(sx, pos.getY(), sz);
        if (level.hasChunkAt(sample)) {
            int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            placeMagma(level, new BlockPos(sx, Math.max(level.getMinBuildHeight(), surface - random.nextInt(4)), sz));
        }

        if (radioactive) {
            LocalRadiation.emit(level, pos, 0.25F, UPDATE_TICKS + 5);
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE,
                pos.getX() + 0.5D, pos.getY() + 2D, pos.getZ() + 0.5D,
                8, 1.5D, 2.5D, 1.5D, 0.03D);
        level.scheduleTick(pos, this, UPDATE_TICKS);
    }

    private static void placeMagma(ServerLevel level, BlockPos target) {
        if (target.getY() <= level.getMinBuildHeight() || target.getY() >= level.getMaxBuildHeight()) return;
        if (!level.hasChunkAt(target)) return;
        BlockState existing = level.getBlockState(target);
        if (existing.is(Blocks.LAVA) || existing.getBlock() instanceof VolcanoCoreBlock) return;
        BlockEntity blockEntity = level.getBlockEntity(target);
        if (blockEntity != null) return;
        float hardness = existing.getDestroySpeed(level, target);
        if (existing.isAir() || existing.canBeReplaced() || (hardness >= 0F && hardness < 30F)) {
            level.setBlock(target, Blocks.LAVA.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}

