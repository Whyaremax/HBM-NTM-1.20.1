package com.hbm_m.block.gas;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.util.ContaminationUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/** A confined HBM gas. It honors ordinary shielding and never strips treatment or applies asbestos. */
public final class TombGasBlock extends Block {
    private static final DustParticleOptions DRIFT = new DustParticleOptions(new Vector3f(.32F, .48F, .22F), 1.35F);

    public TombGasBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(DRIFT, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                pos.getZ() + random.nextDouble(), 0, 0, 0);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && ModClothConfig.get().enableRadiation && entity instanceof LivingEntity living
                && living.isAlive() && living.tickCount % 20 == 0 && pos.equals(BlockPos.containing(living.getEyePosition()))) {
            // A single exposure regardless of how many adjacent gas cells touch the entity.
            ContaminationUtil.contaminate(living, ContaminationUtil.HazardType.RADIATION,
                    ContaminationUtil.ContaminationType.CREATIVE, 10F);
        }
    }
}
