package com.hbm_m.block.machines.fusion;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.FusionMachineBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBoilerBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockSideTuples;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Source-sized physical attachments; no virtual range or free-standing one-block ports. */
public abstract class FusionAttachmentBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper structure;
    private final int offset;
    protected FusionAttachmentBlock(Properties properties,int width,int length,int coreRow,int offset,boolean boiler){
        super(properties);this.offset=offset;registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        String[][] layers=new String[4][length];
        for(int y=0;y<4;y++)for(int z=0;z<length;z++){
            char[] row="O".repeat(width).toCharArray();
            if(y==0&&z==coreRow)row[width/2]='C';
            if(boiler&&y==0&&(z==coreRow+1||z==coreRow-2)){row[0]='L';row[width-1]='R';}
            layers[y][z]=new String(row);
        }
        var left=MultiblockSideTuples.energy(false,false,true,false,false,false);
        var right=MultiblockSideTuples.energy(false,false,false,true,false,false);
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(layers,Map.of(),
                ()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'L',PartRole.FLUID_CONNECTOR,'R',PartRole.FLUID_CONNECTOR),
                null,Map.of(),boiler?Map.of('L',left,'R',right):Map.of());
    }
    @Override public int getOffset(){return offset;}
    @Override public MultiblockStructureHelper getStructureHelper(){return structure;}
    @Override public PartRole getPartRole(BlockPos pos){return structure.resolvePartRole(pos,this);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        if(!super.canSurvive(state,level,pos))return false;
        for(var local:structure.getStructureMap().keySet()){
            var at=structure.getRotatedPos(pos,local,state.getValue(FACING));if(at.equals(pos))continue;
            if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;
            if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&pos.equals(part.getControllerPos()))continue;
            if(!level.getBlockState(at).canBeReplaced())return false;
        }return true;
    }
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){
        super.onPlace(state,level,pos,old,moving);
        if(!level.isClientSide&&!state.is(old.getBlock())&&canSurvive(state,level,pos)){
            placeMultiblockStructure(level,pos,state);
            if(level.getBlockEntity(pos) instanceof FusionMachineBlockEntity be)be.refreshStructure();
        }
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!level.isClientSide&&!state.is(next.getBlock())){
            if(level.getBlockEntity(pos) instanceof FusionMachineBlockEntity be)be.dropInventoryContents();
            structure.destroyStructure(level,pos,state.getValue(FACING));
        }super.onRemove(state,level,pos,next,moving);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){
        var stack=new ItemStack(this);
        if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineFusionBoilerBlockEntity boiler)
            stack.getOrCreateTag().put("BlockEntityTag",boiler.portableState());
        return List.of(stack);
    }
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}
    @Override public VoxelShape getCustomMasterVoxelShape(BlockState state){return structure.generateShapeFromParts(state.getValue(FACING));}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return getCustomMasterVoxelShape(state);}
}
