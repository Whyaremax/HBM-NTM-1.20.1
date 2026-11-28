package com.hbm_m.blockentity.machines.watz;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.WatzComponentBlock;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Captures an irreversible top-head ejection before a controller or pump can disappear. */
public final class WatzFailureService {
    private WatzFailureService(){}
    public static boolean hasPendingController(ServerLevel level,BlockPos controller){
        var data=WatzIncidentSavedData.getIfPresent(level);return data!=null&&data.hasPendingController(controller);
    }
    public static UUID queue(ServerLevel level,List<MachineWatzPowerplantBlockEntity> stack){return queue(level,stack,"waste_overflow");}
    public static UUID queue(ServerLevel level,List<MachineWatzPowerplantBlockEntity> stack,String cause){
        if(!level.getServer().isSameThread())throw new IllegalStateException("WATZ incidents must be committed on the server thread");
        if(stack==null||stack.isEmpty())throw new IllegalArgumentException("No WATZ segment captured");
        if(!cause.equals("waste_overflow")&&!cause.equals("unsafe_dismantle"))throw new IllegalArgumentException("Unknown WATZ incident cause");
        // The original pooled-waste failure ejects the top head, not every
        // reactor below it. Lower fuel/tanks remain for recovery without a pump.
        var reactor=stack.stream().max(Comparator.comparingInt(be->be.getBlockPos().getY())).orElseThrow();
        BlockPos core=reactor.getBlockPos();var data=WatzIncidentSavedData.get(level);
        var existing=data.forController(core);
        if(existing!=null){reactor.markFailureQueued(existing);return existing;}
        UUID id=reactor.getFailureId();
        if(id!=null&&data.isTerminal(id))return id;
        if(id==null)id=UUID.randomUUID();
        var cells=new ArrayList<WatzIncidentSavedData.Cell>();var seen=new HashSet<BlockPos>();
        // Snapshot the original 7x7x3 clearance above the ejected head. A later
        // unrelated reconstruction is not overwritten if its state changed.
        for(int y=3;y<6;y++)for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            BlockPos at=core.offset(x,y,z);seen.add(at);
            var expected=level.hasChunkAt(at)?level.getBlockState(at):null;
            cells.add(new WatzIncidentSavedData.Cell(at,WatzIncidentSavedData.Product.AIR,expected));
        }
        long seed=id.getMostSignificantBits()^id.getLeastSignificantBits();
        for(var cell:WatzAssembly.layout()){
            BlockPos at=core.offset(cell.offset());if(!seen.add(at))throw new IllegalStateException("Duplicate WATZ aftermath cell");
            int x=cell.offset().getX(),z=cell.offset().getZ(),y=cell.offset().getY();
            int minimum=cell.kind()==WatzAssembly.Kind.END?1:0;
            int height=minimum+Math.floorMod(seed^(x*341873128712L)^(z*132897987541L),3-minimum);
            boolean center=x==0&&z==0;
            var product=center||y>height?WatzIncidentSavedData.Product.MUD:WatzIncidentSavedData.Product.DETACH;
            var expected=level.hasChunkAt(at)?level.getBlockState(at):null;
            cells.add(new WatzIncidentSavedData.Cell(at,product,expected));
        }
        var incident=new WatzIncidentSavedData.Incident(id,core,core.above(2),List.copyOf(cells),cause);
        if(!data.register(incident))throw new IllegalStateException("Conflicting WATZ incident identity");
        reactor.markFailureQueued(id);
        // Processing is deferred to the globally budgeted, fair server worker.
        return id;
    }
}
