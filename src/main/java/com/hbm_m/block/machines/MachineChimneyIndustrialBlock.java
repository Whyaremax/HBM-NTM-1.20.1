package com.hbm_m.block.machines;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineChimneyIndustrialBlockEntity;
import com.hbm_m.multiblock.*;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
/** Source3x3x23 industrial stack; only four horizontal base faces accept smoke. */
public final class MachineChimneyIndustrialBlock extends AshFacilityBlock {
    public MachineChimneyIndustrialBlock(Properties properties){super(properties,23);
        var layers=new String[23][3];for(int y=0;y<23;y++)layers[y]=new String[]{"OOO","OOO","OOO"};layers[0]=new String[]{"ONO","WCE","OSO"};
        var n=MultiblockSideTuples.fluid(true,false,false,false,false,false);var s=MultiblockSideTuples.fluid(false,true,false,false,false,false);var w=MultiblockSideTuples.fluid(false,false,true,false,false,false);var e=MultiblockSideTuples.fluid(false,false,false,true,false,false);
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(layers,Map.of(),()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'N',PartRole.FLUID_CONNECTOR,'S',PartRole.FLUID_CONNECTOR,'W',PartRole.FLUID_CONNECTOR,'E',PartRole.FLUID_CONNECTOR),null,Map.of(),Map.of('N',n,'S',s,'W',w,'E',e));}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineChimneyIndustrialBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.CHIMNEY_INDUSTRIAL_BE.get(),MachineChimneyIndustrialBlockEntity::tick);}
}

