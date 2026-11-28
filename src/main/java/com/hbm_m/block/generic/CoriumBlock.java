package com.hbm_m.block.generic;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.radiation.ChunkRadiationManager;
import com.hbm_m.util.ContaminationUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Visible, removable HBM meltdown material; never assigns hazards through tags. */
public final class CoriumBlock extends Block {
    public CoriumBlock(Properties properties) { super(properties); }
    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // A bounded explicit source, not an unbounded per-tick radiation pump.
        float radiation = ChunkRadiationManager.getRadiation(level, pos.getX(), pos.getY(), pos.getZ());
        if (radiation < 25F) ChunkRadiationManager.incrementRad(level, pos.getX(), pos.getY(), pos.getZ(), Math.min(1F, 25F - radiation));
    }
    @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living
                && !(living instanceof Player player && player.isCreative())) {
            if (ModClothConfig.get().enableHotHazard) { living.setSecondsOnFire(4); living.hurt(level.damageSources().hotFloor(), 4F); }
            if (level.getGameTime() % 20 == 0 && ModClothConfig.get().enableRadiation)
                ContaminationUtil.contaminate(living, ContaminationUtil.HazardType.RADIATION, ContaminationUtil.ContaminationType.CREATIVE, 5F);
        }
        super.stepOn(level, pos, state, entity);
    }
}
