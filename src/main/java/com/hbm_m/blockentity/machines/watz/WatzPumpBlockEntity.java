package com.hbm_m.blockentity.machines.watz;

import com.hbm_m.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The original non-ticking two-high pump; it supplies no invented electrical energy. */
public final class WatzPumpBlockEntity extends BlockEntity {
    public WatzPumpBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.WATZ_PUMP_BE.get(),pos,state);}
    public boolean isPowered(){return level!=null&&level.hasChunkAt(worldPosition)&&
            (level.getSignal(worldPosition.above(2),Direction.DOWN)>0||level.hasNeighborSignal(worldPosition.above(2)));}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-1,0,-1),worldPosition.offset(2,2,2));}
}
