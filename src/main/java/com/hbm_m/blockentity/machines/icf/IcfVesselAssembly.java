package com.hbm_m.blockentity.machines.icf;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.icf.IcfStructuralCoreBlock;
import com.hbm_m.block.machines.icf.IcfVesselComponentBlock;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Literal TileEntityICFStruct:50scaffold+117welded+240bolted+onecore. */
public final class IcfVesselAssembly {
    public enum Kind {CORE,SCAFFOLD,VESSEL_RAW,VESSEL_WELDED,STRUCTURE_RAW,STRUCTURE_BOLTED}
    public record Cell(BlockPos offset,Kind kind){}
    private static final List<Cell> CELLS=layout0();
    private static final List<Cell> PORTS=CELLS.stream().filter(c->!automationFaces(c.offset(),Direction.NORTH).isEmpty()).toList();
    private static final ThreadLocal<Integer> MUTATING=ThreadLocal.withInitial(()->0);
    private IcfVesselAssembly(){}
    private static List<Cell> layout0(){var cells=new ArrayList<Cell>();for(int i=-8;i<=8;i++){
        for(int w=-1;w<=1;w++)cells.add(new Cell(new BlockPos(i,0,-w),i==0&&w==0?Kind.CORE:Kind.SCAFFOLD));
        for(int y=1;y<=5;y++){int width=y==1||y==5?1:2;for(int w=-width;w<=width;w++)cells.add(new Cell(new BlockPos(i,y,-w),w==0&&y==3||Math.abs(i)<=2?Kind.VESSEL_WELDED:Kind.STRUCTURE_BOLTED));}
    }if(cells.size()!=408)throw new IllegalStateException("ICF source408-cell layout mismatch");return List.copyOf(cells);}
    public static List<Cell> layout(){return CELLS;}
    public static List<Cell> automationCells(){return PORTS;}
    public static Block component(Kind kind){return switch(kind){case CORE->ModBlocks.STRUCT_ICF_CORE.get();case SCAFFOLD->ModBlocks.ICF_COMPONENT.get();case VESSEL_RAW->ModBlocks.ICF_COMPONENT_VESSEL.get();case VESSEL_WELDED->ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get();case STRUCTURE_RAW->ModBlocks.ICF_COMPONENT_STRUCTURE.get();case STRUCTURE_BOLTED->ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get();};}
    public static BlockPos position(BlockPos core,BlockPos offset,Direction facing){return core.offset(MultiblockStructureHelper.rotate(offset,facing));}
    public static List<BlockPos> positions(BlockPos core,Direction facing){return CELLS.stream().map(c->position(core,c.offset(),facing)).toList();}
    public static boolean isMutating(){return MUTATING.get()>0;}
    public static void mutate(Runnable action){int old=MUTATING.get();MUTATING.set(old+1);try{action.run();}finally{MUTATING.set(old);}}
    public static boolean allLoaded(ServerLevel level,BlockPos core,Direction facing){if(level.isOutsideBuildHeight(core)||level.isOutsideBuildHeight(core.above(5)))return false;int xRadius=facing.getAxis()==Direction.Axis.Z?8:2,zRadius=facing.getAxis()==Direction.Axis.Z?2:8;for(int x=(core.getX()-xRadius)>>4;x<=((core.getX()+xRadius)>>4);x++)for(int z=(core.getZ()-zRadius)>>4;z<=((core.getZ()+zRadius)>>4);z++)if(!level.hasChunk(x,z))return false;return true;}
    public static Set<Direction> automationFaces(BlockPos offset,Direction facing){Direction local=null;if(offset.equals(BlockPos.ZERO))local=Direction.DOWN;else if(offset.equals(new BlockPos(0,5,0)))local=Direction.UP;else if(offset.getY()==3&&Math.abs(offset.getX())==6&&Math.abs(offset.getZ())==2)local=offset.getZ()<0?Direction.NORTH:Direction.SOUTH;if(local==null)return Set.of();Direction world=local.getAxis()==Direction.Axis.Y?local:switch(facing){case SOUTH->local.getOpposite();case EAST->local.getClockWise();case WEST->local.getCounterClockWise();default->local;};return Set.of(world);}
    public static boolean assemble(ServerLevel level,BlockPos core){
        if(!(level.getBlockEntity(core) instanceof IcfCoreBlockEntity source))return false;var facing=source.getBlockState().getValue(IcfStructuralCoreBlock.FACING);if(!allLoaded(level,core,facing))return false;
        for(var cell:CELLS){var at=position(core,cell.offset(),facing);if(!level.getBlockState(at).is(component(cell.kind())))return false;if(cell.kind()!=Kind.CORE&&(!(level.getBlockEntity(at) instanceof IcfComponentBlockEntity part)||part.getControllerPos()!=null||level.getBlockState(at).getValue(IcfVesselComponentBlock.ASSEMBLED)))return false;}
        var retained=source.getRetainedState();mutate(()->{level.setBlock(core,ModBlocks.ICF.get().defaultBlockState().setValue(com.hbm_m.block.machines.icf.MachineIcfBlock.FACING,facing),3);if(!(level.getBlockEntity(core) instanceof MachineIcfBlockEntity vessel))throw new IllegalStateException("ICF vessel registration missing");if(!retained.isEmpty())vessel.load(retained);for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=position(core,cell.offset(),facing);var part=(IcfComponentBlockEntity)level.getBlockEntity(at);part.setControllerPos(core);var sides=automationFaces(cell.offset(),facing);part.setPartRole(sides.isEmpty()?PartRole.DEFAULT:PartRole.UNIVERSAL_CONNECTOR);part.setAllowedEnergySides(Set.of());part.setAllowedFluidSides(sides);level.setBlock(at,level.getBlockState(at).setValue(IcfVesselComponentBlock.ASSEMBLED,true),3);}vessel.markAssembled();});return true;
    }
    public static boolean formed(ServerLevel level,MachineIcfBlockEntity vessel){var core=vessel.getBlockPos();var facing=vessel.getFacing();if(!allLoaded(level,core,facing)||!level.getBlockState(core).is(ModBlocks.ICF.get()))return false;for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=position(core,cell.offset(),facing);var state=level.getBlockState(at);if(!state.is(component(cell.kind()))||!state.getValue(IcfVesselComponentBlock.ASSEMBLED)||!(level.getBlockEntity(at) instanceof IcfComponentBlockEntity part)||!core.equals(part.getControllerPos()))return false;}return true;}
    public static CompoundTag portableRetainedState(CompoundTag source){var tag=source.copy();tag.remove("lastIcfTick");tag.putLong("laserDisplay",0);tag.putLong("maxLaserDisplay",0);tag.putLong("heatupDisplay",0);tag.putInt("consumptionDisplay",0);tag.putInt("outputDisplay",0);tag.putBoolean("activeDisplay",false);return tag;}
    public static void dismantle(ServerLevel level,MachineIcfBlockEntity vessel,BlockPos broken){
        if(isMutating())return;var core=vessel.getBlockPos();var facing=vessel.getFacing();var retained=vessel.saveWithoutMetadata();vessel.dropInventoryContents();retained.put("inventory",vessel.getInventory().serializeNBT().copy());
        mutate(()->{Kind brokenKind=Kind.CORE;for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=position(core,cell.offset(),facing);if(at.equals(broken))brokenKind=cell.kind();if(!level.hasChunkAt(at)||!(level.getBlockEntity(at) instanceof IcfComponentBlockEntity part)||!core.equals(part.getControllerPos()))continue;part.detach();if(!at.equals(broken))level.setBlock(at,level.getBlockState(at).setValue(IcfVesselComponentBlock.ASSEMBLED,false),3);}
            if(core.equals(broken)){var item=new ItemStack(ModBlocks.STRUCT_ICF_CORE.get());var data=new CompoundTag();data.put("RetainedIcf",portableRetainedState(retained));item.getOrCreateTag().put("BlockEntityTag",data);Containers.dropItemStack(level,core.getX()+.5,core.getY()+.5,core.getZ()+.5,item);}else{level.setBlock(core,ModBlocks.STRUCT_ICF_CORE.get().defaultBlockState().setValue(IcfStructuralCoreBlock.FACING,facing),3);if(level.getBlockEntity(core) instanceof IcfCoreBlockEntity recovered)recovered.setRetainedState(retained);if(broken!=null)Containers.dropItemStack(level,broken.getX()+.5,broken.getY()+.5,broken.getZ()+.5,new ItemStack(component(brokenKind)));}});
    }
}
