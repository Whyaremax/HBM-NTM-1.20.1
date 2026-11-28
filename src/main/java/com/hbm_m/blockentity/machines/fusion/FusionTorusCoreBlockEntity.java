package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class FusionTorusCoreBlockEntity extends BlockEntity {
    private CompoundTag retained=new CompoundTag();
    public FusionTorusCoreBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.STRUCT_TORUS_CORE_BE.get(),pos,state);}
    public static void tick(Level level,BlockPos pos,BlockState state,FusionTorusCoreBlockEntity be){if(level instanceof ServerLevel server&&Math.floorMod(level.getGameTime()+pos.asLong(),20)==0)FusionTorusAssembly.assemble(server,pos);}
    public CompoundTag getRetainedState(){return retained.copy();}public void setRetainedState(CompoundTag tag){retained=tag.copy();setChanged();}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);if(!retained.isEmpty())tag.put("RetainedFusion",retained.copy());}
    @Override public void load(CompoundTag tag){super.load(tag);retained=tag.getCompound("RetainedFusion").copy();}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-7,0,-7),worldPosition.offset(8,5,8));}
}
