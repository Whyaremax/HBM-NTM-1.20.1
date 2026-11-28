package com.hbm_m.blockentity.machines.icf;
import com.hbm_m.block.machines.icf.IcfVesselComponentBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.multiblock.PartRole;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
public final class IcfComponentBlockEntity extends UniversalMachinePartBlockEntity {
    public IcfComponentBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.ICF_COMPONENT_BE.get(),pos,state);}
    public MachineIcfBlockEntity reactor(){var owner=getControllerPos();return owner!=null&&level!=null&&level.hasChunkAt(owner)&&level.getBlockEntity(owner) instanceof MachineIcfBlockEntity vessel?vessel:null;}
    public void detach(){invalidateCaps();setControllerPos(null);setPartRole(PartRole.DEFAULT);setAllowedEnergySides(Set.of());setAllowedFluidSides(Set.of());reviveCaps();}
    public static void tick(Level level,BlockPos pos,BlockState state,IcfComponentBlockEntity be){if(!(level instanceof ServerLevel))return;if(be.getControllerPos()!=null&&Math.floorMod(level.getGameTime()+pos.asLong(),20)==0&&level.hasChunkAt(be.getControllerPos())&&be.reactor()==null){be.detach();if(state.hasProperty(IcfVesselComponentBlock.ASSEMBLED))level.setBlock(pos,state.setValue(IcfVesselComponentBlock.ASSEMBLED,false),3);}if(be.getPartRole()==PartRole.UNIVERSAL_CONNECTOR)UniversalMachinePartBlockEntity.tick(level,pos,state,be);}
}
