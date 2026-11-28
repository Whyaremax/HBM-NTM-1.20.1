package com.hbm_m.block.generic;

import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.mob.CyberCrabEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Scheduled by vanilla, so unloaded assemblers do no work and timers survive a save. */
public final class CyberCrabAssemblerBlock extends Block {
    public static final int INTERVAL = 201;
    public static final int MAX_NEARBY = 5;

    public CyberCrabAssemblerBlock(Properties properties) { super(properties); }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        super.onPlace(state, level, pos, previous, moving);
        if (!level.isClientSide && !previous.is(this)) level.scheduleTick(pos, this, INTERVAL);
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, INTERVAL);
        var exit = pos.above();
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.isEmptyBlock(exit)
                || level.getNearestPlayer(exit.getX() + .5, exit.getY(), exit.getZ() + .5, 25, EntitySelector.NO_SPECTATORS) == null)
            return;
        var nearby = new AABB(pos.offset(-5, -2, -5), pos.offset(6, 4, 6));
        if (level.getEntitiesOfClass(CyberCrabEntity.class, nearby, CyberCrabEntity::isAlive).size() >= MAX_NEARBY) return;
        var crab = ModEntities.CYBER_CRAB.get().create(level);
        if (crab == null) return;
        crab.moveTo(exit.getX() + .5, exit.getY(), exit.getZ() + .5, random.nextFloat() * 360F, 0);
        if (level.noCollision(crab) && level.isUnobstructed(crab)) level.addFreshEntity(crab);
    }
}
