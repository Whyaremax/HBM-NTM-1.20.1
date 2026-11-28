package com.hbm_m.blockentity.machines.watz;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.WatzComponentBlock;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Exact legacy111-cell component bill, not a recipe for an already assembled reactor. */
public final class WatzAssembly {
    public enum Kind { CORE,ELEMENT,COOLER,END }
    public record Cell(BlockPos offset,Kind kind){}
    private static final List<Cell> CELLS=makeLayout();
    private static final ThreadLocal<Integer> MUTATING=ThreadLocal.withInitial(()->0);
    private WatzAssembly(){}
    private static List<Cell> makeLayout(){
        var cells=new ArrayList<Cell>();
        for(int y=0;y<3;y++)for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            int ax=Math.abs(x),az=Math.abs(z);Kind kind;
            if(ax==0&&az==0)kind=y==0?Kind.CORE:Kind.COOLER;
            else if(ax+az<=2||ax==1&&az==1)kind=Kind.ELEMENT;
            else if(ax==2&&az==1||ax==1&&az==2)kind=Kind.COOLER;
            else if(ax==3&&az<=1||az==3&&ax<=1||ax==2&&az==2)kind=Kind.END;
            else continue;
            cells.add(new Cell(new BlockPos(x,y,z),kind));
        }
        if(cells.size()!=111)throw new IllegalStateException("Incorrect original WATZ component layout");
        return List.copyOf(cells);
    }
    public static List<Cell> layout(){return CELLS;}
    public static List<BlockPos> positions(BlockPos core){return CELLS.stream().map(cell->core.offset(cell.offset())).toList();}
    public static boolean isMutating(){return MUTATING.get()>0;}
    public static void mutate(Runnable action){int previous=MUTATING.get();MUTATING.set(previous+1);try{action.run();}finally{MUTATING.set(previous);}}
    public static Block component(Kind kind){return switch(kind){case CORE->ModBlocks.STRUCT_WATZ_CORE.get();case ELEMENT->ModBlocks.WATZ_ELEMENT.get();case COOLER->ModBlocks.WATZ_COOLER.get();case END->ModBlocks.WATZ_END.get();};}
    public static boolean allLoaded(ServerLevel level,BlockPos core){for(var cell:CELLS){var at=core.offset(cell.offset());if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;}return true;}
    public static boolean assemble(ServerLevel level,BlockPos core){
        if(WatzFailureService.hasPendingController(level,core)||!allLoaded(level,core)||!(level.getBlockEntity(core) instanceof WatzCoreBlockEntity source))return false;
        for(var cell:CELLS){
            var at=core.offset(cell.offset());var state=level.getBlockState(at);
            if(!state.is(component(cell.kind())))return false;
            if(cell.kind()==Kind.CORE)continue;
            if(!(level.getBlockEntity(at) instanceof WatzComponentBlockEntity part)||part.getControllerPos()!=null
                    ||state.getValue(WatzComponentBlock.ASSEMBLED)||cell.kind()==Kind.END&&!state.getValue(WatzComponentBlock.BOLTED))return false;
        }
        var retained=source.getRetainedState();if(retained.hasUUID("failureId"))return false;
        mutate(()->{
            level.setBlock(core,ModBlocks.WATZ_POWERPLANT.get().defaultBlockState(),3);
            if(!(level.getBlockEntity(core) instanceof MachineWatzPowerplantBlockEntity reactor))throw new IllegalStateException("WATZ controller registration missing");
            if(!retained.isEmpty())reactor.load(retained.copy());
            for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=core.offset(cell.offset());
                var part=(WatzComponentBlockEntity)level.getBlockEntity(at);part.setControllerPos(core);
                level.setBlock(at,level.getBlockState(at).setValue(WatzComponentBlock.ASSEMBLED,true),3);
            }
            reactor.setAssembled(true);reactor.setChanged();
        });
        WatzStackSimulation.invalidate(level,core);return true;
    }
    public static boolean formed(ServerLevel level,MachineWatzPowerplantBlockEntity reactor){
        var core=reactor.getBlockPos();if(!allLoaded(level,core)||!level.getBlockState(core).is(ModBlocks.WATZ_POWERPLANT.get()))return false;
        for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=core.offset(cell.offset());var state=level.getBlockState(at);
            if(!state.is(component(cell.kind()))||!state.getValue(WatzComponentBlock.ASSEMBLED)
                    ||cell.kind()==Kind.END&&!state.getValue(WatzComponentBlock.BOLTED)
                    ||!(level.getBlockEntity(at) instanceof WatzComponentBlockEntity part)||!core.equals(part.getControllerPos()))return false;
        }
        return reactor.isAssembled();
    }
    /** A broken component is returned only here; assembled block loot is deliberately empty. */
    public static void dismantle(ServerLevel level,MachineWatzPowerplantBlockEntity reactor,BlockPos broken){
        if(isMutating()||reactor.getFailureId()!=null)return;
        if(!WatzStackSimulation.canDismantle(reactor)){
            WatzFailureService.queue(level,List.of(reactor),"unsafe_dismantle");return;
        }
        var core=reactor.getBlockPos();
        // A missing footprint chunk pauses deconstruction rather than destroying
        // unloaded ownership or dropping an unverifiable material refund.
        if(!allLoaded(level,core))return;
        var retained=reactor.saveWithoutMetadata().copy();
        reactor.dropFuelForDismantle();retained.put("inventory",reactor.getInventory().serializeNBT().copy());
        int[] paid={0};Kind[] brokenKind={Kind.CORE};
        mutate(()->{
            for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=core.offset(cell.offset());
                if(at.equals(broken))brokenKind[0]=cell.kind();
                if(!(level.getBlockEntity(at) instanceof WatzComponentBlockEntity part)||!core.equals(part.getControllerPos()))continue;
                paid[0]+=part.takePaidBolts();part.setControllerPos(null);
                if(!at.equals(broken)){
                    var state=level.getBlockState(at).setValue(WatzComponentBlock.ASSEMBLED,false);
                    if(cell.kind()==Kind.END)state=state.setValue(WatzComponentBlock.BOLTED,false);
                    level.setBlock(at,state,3);
                }
            }
            reactor.setAssembled(false);
            if(core.equals(broken)){
                var item=new ItemStack(ModBlocks.STRUCT_WATZ_CORE.get());var data=new net.minecraft.nbt.CompoundTag();
                data.put("RetainedWatz",retained.copy());item.getOrCreateTag().put("BlockEntityTag",data);
                Containers.dropItemStack(level,core.getX()+.5,core.getY()+.5,core.getZ()+.5,item);
            }else{
                level.setBlock(core,ModBlocks.STRUCT_WATZ_CORE.get().defaultBlockState(),3);
                if(level.getBlockEntity(core) instanceof WatzCoreBlockEntity recovered)recovered.setRetainedState(retained);
                Containers.dropItemStack(level,broken.getX()+.5,broken.getY()+.5,broken.getZ()+.5,new ItemStack(component(brokenKind[0])));
            }
        });
        while(paid[0]>0){int amount=Math.min(64,paid[0]);paid[0]-=amount;Containers.dropItemStack(level,core.getX()+.5,core.getY()+.5,core.getZ()+.5,new ItemStack(ModItems.BOLT_DURA.get(),amount));}
        WatzStackSimulation.invalidate(level,core);
    }
}
