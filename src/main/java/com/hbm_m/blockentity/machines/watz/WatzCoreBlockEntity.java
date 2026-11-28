package com.hbm_m.blockentity.machines.watz;

import com.hbm_m.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Unassembled physical core, also the shielded owner of fluids retained during safe dismantling. */
public final class WatzCoreBlockEntity extends BlockEntity {
    private CompoundTag retained=new CompoundTag();
    public WatzCoreBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.STRUCT_WATZ_CORE_BE.get(),pos,state);}
    public static void tick(Level level,BlockPos pos,BlockState state,WatzCoreBlockEntity be){
        if(level instanceof ServerLevel server&&Math.floorMod(level.getGameTime()+pos.asLong(),20)==0)WatzAssembly.assemble(server,pos);
    }
    public CompoundTag getRetainedState(){return retained.copy();}
    public void setRetainedState(CompoundTag state){retained=state.copy();setChanged();}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);if(!retained.isEmpty())tag.put("RetainedWatz",retained.copy());}
    @Override public void load(CompoundTag tag){super.load(tag);retained=tag.getCompound("RetainedWatz").copy();}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-3,0,-3),worldPosition.offset(4,3,4));}
}
