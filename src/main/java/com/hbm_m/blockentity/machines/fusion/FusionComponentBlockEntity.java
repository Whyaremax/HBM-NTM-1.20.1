package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.block.machines.fusion.FusionComponentBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.multiblock.PartRole;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Preserves visible component identity and real physical port roles after assembly. */
public final class FusionComponentBlockEntity extends UniversalMachinePartBlockEntity {
    public FusionComponentBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.FUSION_COMPONENT_BE.get(),pos,state);}
    public MachineFusionTorusBlockEntity reactor(){var owner=getControllerPos();return owner!=null&&level!=null&&level.hasChunkAt(owner)&&level.getBlockEntity(owner) instanceof MachineFusionTorusBlockEntity torus?torus:null;}
    public void detach(){invalidateCaps();setControllerPos(null);setPartRole(PartRole.DEFAULT);setAllowedEnergySides(Set.of());setAllowedFluidSides(Set.of());reviveCaps();}
    public static void tick(Level level,BlockPos pos,BlockState state,FusionComponentBlockEntity be){
        if(level instanceof ServerLevel&&be.getControllerPos()!=null&&level.hasChunkAt(be.getControllerPos())&&Math.floorMod(level.getGameTime()+pos.asLong(),20)==0&&be.reactor()==null){be.detach();if(state.hasProperty(FusionComponentBlock.ASSEMBLED))level.setBlock(pos,state.setValue(FusionComponentBlock.ASSEMBLED,false),3);}
        UniversalMachinePartBlockEntity.tick(level,pos,state,be);
    }
}
