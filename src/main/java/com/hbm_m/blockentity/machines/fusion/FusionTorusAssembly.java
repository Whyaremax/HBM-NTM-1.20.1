package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.FusionComponentBlock;
import com.hbm_m.multiblock.PartRole;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Literal original3-layer mirrored source layout:484welded+160blanket+280motor+core. */
public final class FusionTorusAssembly {
    public enum Kind { CORE,BSCCO,BLANKET,MOTOR }
    public record Cell(BlockPos offset,Kind kind){}
    private static final String[][] SOURCE={
        {"000033333330000","000311111113000","003111111111300","031111111111130","311113333311113","311133333331113","311133333331113","311133333331113","311133333331113","311133333331113","311113333311113","031111111111130","003111111111300","000311111113000","000033333330000"},
        {"000011333110000","000111111111000","001122222221100","011211111112110","112111111111211","112113333311211","312113333311213","312113333311213","312113333311213","112113333311211","112111111111211","011211111112110","001122222221100","000111111111000","000011333110000"},
        {"000011333110000","000122222221000","001222222222100","012222222222210","122211111112221","122213333312221","322213333312223","322213333312223","322213333312223","122213333312221","122211111112221","012222222222210","001222222222100","000122222221000","000011333110000"}
    };
    private static final List<Cell> CELLS=makeLayout();
    private static final ThreadLocal<Integer> MUTATING=ThreadLocal.withInitial(()->0);
    private FusionTorusAssembly(){}
    private static List<Cell> makeLayout(){var cells=new ArrayList<Cell>();for(int y=0;y<5;y++){var layer=SOURCE[y>2?4-y:y];for(int x=0;x<15;x++)for(int z=0;z<15;z++){int kind=layer[x].charAt(z)-'0';if(kind==0)continue;cells.add(new Cell(new BlockPos(x-7,y,z-7),x==7&&y==0&&z==7?Kind.CORE:Kind.values()[kind]));}}if(cells.size()!=925)throw new IllegalStateException("Incorrect source torus925-cell layout");return List.copyOf(cells);}
    public static List<Cell> layout(){return CELLS;}
    public static List<BlockPos> positions(BlockPos core){return CELLS.stream().map(c->core.offset(c.offset())).toList();}
    public static Block component(Kind kind){return switch(kind){case CORE->ModBlocks.STRUCT_TORUS_CORE.get();case BSCCO->ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get();case BLANKET->ModBlocks.FUSION_COMPONENT_BLANKET.get();case MOTOR->ModBlocks.FUSION_COMPONENT_MOTOR.get();};}
    public static boolean isMutating(){return MUTATING.get()>0;}
    public static void mutate(Runnable action){int previous=MUTATING.get();MUTATING.set(previous+1);try{action.run();}finally{MUTATING.set(previous);}}
    public static net.minecraft.nbt.CompoundTag portableRetainedState(net.minecraft.nbt.CompoundTag source){var tag=source.copy();tag.remove("fusionLastTick");tag.putLong("klystronEnergy",0);tag.putLong("plasmaEnergy",0);tag.putDouble("fuelConsumption",0);tag.putBoolean("active",false);return tag;}
    public static boolean allLoaded(ServerLevel level,BlockPos core){if(level.isOutsideBuildHeight(core)||level.isOutsideBuildHeight(core.above(4)))return false;for(int x=(core.getX()-7)>>4;x<=((core.getX()+7)>>4);x++)for(int z=(core.getZ()-7)>>4;z<=((core.getZ()+7)>>4);z++)if(!level.hasChunk(x,z))return false;return true;}
    public static Set<Direction> automationFaces(BlockPos offset){int x=offset.getX(),z=offset.getZ();if((offset.getY()==0||offset.getY()==4)&&(x==0&&z==0||Math.abs(x)==6&&(z==0||Math.abs(z)==2)||Math.abs(z)==6&&(x==0||Math.abs(x)==2)))return Set.of(offset.getY()==0?Direction.DOWN:Direction.UP);return Set.of();}
    public static boolean assemble(ServerLevel level,BlockPos core){
        if(!allLoaded(level,core)||!(level.getBlockEntity(core) instanceof FusionTorusCoreBlockEntity source))return false;
        for(var cell:CELLS){var at=core.offset(cell.offset());if(!level.getBlockState(at).is(component(cell.kind())))return false;if(cell.kind()!=Kind.CORE&&(!(level.getBlockEntity(at) instanceof FusionComponentBlockEntity part)||part.getControllerPos()!=null||level.getBlockState(at).getValue(FusionComponentBlock.ASSEMBLED)))return false;}
        var retained=source.getRetainedState();mutate(()->{level.setBlock(core,ModBlocks.TORUS.get().defaultBlockState(),3);if(!(level.getBlockEntity(core) instanceof MachineFusionTorusBlockEntity reactor))throw new IllegalStateException("Fusion torus registration absent");if(!retained.isEmpty())reactor.load(retained);for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=core.offset(cell.offset());var part=(FusionComponentBlockEntity)level.getBlockEntity(at);part.setControllerPos(core);var sides=automationFaces(cell.offset());part.setPartRole(sides.isEmpty()?PartRole.DEFAULT:PartRole.UNIVERSAL_CONNECTOR);part.setAllowedEnergySides(sides);part.setAllowedFluidSides(sides);level.setBlock(at,level.getBlockState(at).setValue(FusionComponentBlock.ASSEMBLED,true),3);}reactor.markAssembled();reactor.setChanged();});FusionNetworkCoordinator.invalidate(level);return true;
    }
    public static boolean formed(ServerLevel level,MachineFusionTorusBlockEntity reactor){var core=reactor.getBlockPos();if(!allLoaded(level,core)||!level.getBlockState(core).is(ModBlocks.TORUS.get()))return false;for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=core.offset(cell.offset());var state=level.getBlockState(at);if(!state.is(component(cell.kind()))||!state.getValue(FusionComponentBlock.ASSEMBLED)||!(level.getBlockEntity(at) instanceof FusionComponentBlockEntity part)||!core.equals(part.getControllerPos()))return false;}return true;}
    /** Dismantling retains the one core's paid state; component items are never manufactured by the controller. */
    public static void dismantle(ServerLevel level,MachineFusionTorusBlockEntity reactor,BlockPos broken){
        if(isMutating())return;var core=reactor.getBlockPos();var retained=reactor.saveWithoutMetadata();reactor.dropInventoryContents();retained.put("inventory",reactor.getInventory().serializeNBT());
        Kind[] brokenKind={Kind.CORE};mutate(()->{for(var cell:CELLS){if(cell.kind()==Kind.CORE)continue;var at=core.offset(cell.offset());if(at.equals(broken))brokenKind[0]=cell.kind();if(!level.hasChunkAt(at)||!(level.getBlockEntity(at) instanceof FusionComponentBlockEntity part)||!core.equals(part.getControllerPos()))continue;part.detach();if(!at.equals(broken))level.setBlock(at,level.getBlockState(at).setValue(FusionComponentBlock.ASSEMBLED,false),3);}
            if(core.equals(broken)){var item=new ItemStack(ModBlocks.STRUCT_TORUS_CORE.get());var data=new net.minecraft.nbt.CompoundTag();data.put("RetainedFusion",portableRetainedState(retained));item.getOrCreateTag().put("BlockEntityTag",data);Containers.dropItemStack(level,core.getX()+.5,core.getY()+.5,core.getZ()+.5,item);}else{level.setBlock(core,ModBlocks.STRUCT_TORUS_CORE.get().defaultBlockState(),3);if(level.getBlockEntity(core) instanceof FusionTorusCoreBlockEntity recovered)recovered.setRetainedState(retained);if(broken!=null)Containers.dropItemStack(level,broken.getX()+.5,broken.getY()+.5,broken.getZ()+.5,new ItemStack(component(brokenKind[0])));}});FusionNetworkCoordinator.invalidate(level);
    }
}
