package com.hbm_m.blockentity.machines.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** A physical nozzle face. KyU/plasma are neither Forge energy nor ordinary fluids. */
public record FusionPort(BlockPos position,Direction outward,Kind kind) {
    public FusionPort { position=position.immutable();if(outward.getAxis()==Direction.Axis.Y)throw new IllegalArgumentException("Fusion nozzles are horizontal"); }
    public enum Kind { IGNITION_INPUT,IGNITION_OUTPUT,PLASMA_INPUT,PLASMA_OUTPUT }
}
