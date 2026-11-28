package com.hbm_m.advancement;

import java.util.UUID;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Consecutive live generation by one machine and its recorded operator. */
public final class GenerationStreak {
    private final String advancement;
    private final long minimumPerTick;
    private final int requiredTicks;
    private long lastTick = Long.MIN_VALUE;
    private int ticks;
    private UUID operator;

    public GenerationStreak(String advancement, long minimumPerTick, int requiredTicks) {
        this.advancement = advancement;
        this.minimumPerTick = minimumPerTick;
        this.requiredTicks = requiredTicks;
    }

    public void record(BlockEntity reactor, long tick, long generated) {
        if (generated < minimumPerTick || tick == lastTick) return;
        UUID currentOperator = Milestones.operator(reactor);
        if (currentOperator == null) return;
        if (lastTick != tick - 1 || !currentOperator.equals(operator)) ticks = 0;
        lastTick = tick;
        operator = currentOperator;
        if (ticks < requiredTicks) ticks++;
        if (ticks == requiredTicks) Milestones.award(reactor, advancement);
    }
}
