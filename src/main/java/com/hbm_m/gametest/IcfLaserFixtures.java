package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock.Kind;
import com.hbm_m.block.machines.icf.MachineIcfControllerBlock;
import com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Disposable raw source assembly, not a virtual charged laser. Also reused by the real-input client fixture. */
public final class IcfLaserFixtures {
    private IcfLaserFixtures(){}
    public static Map<BlockPos,Kind> simpleLayout(BlockPos core,Direction facing){
        return simpleLayout(core,facing,true);
    }
    /** The original capacitor-only bootstrap is real; turbochargers are an optional later upgrade. */
    public static Map<BlockPos,Kind> simpleLayout(BlockPos core,Direction facing,boolean turbochargers){
        var layout=new LinkedHashMap<BlockPos,Kind>();var cell=core.relative(facing.getOpposite());var emitter=cell.above();
        layout.put(cell,Kind.CELL);layout.put(emitter,Kind.EMITTER);
        for(var side:new Direction[]{Direction.UP,facing.getOpposite(),facing.getClockWise(),facing.getCounterClockWise()}){
            layout.put(emitter.relative(side),Kind.CAPACITOR);if(turbochargers)layout.put(emitter.relative(side,2),Kind.TURBO);
        }
        for(var at:java.util.List.copyOf(layout.keySet()))for(var side:Direction.values()){
            var neighbor=at.relative(side);if(!neighbor.equals(core))layout.putIfAbsent(neighbor,Kind.CASING);
        }
        layout.put(cell.below(),Kind.PORT);return Map.copyOf(layout);
    }
    public static MachineIcfControllerBlockEntity build(ServerLevel level,BlockPos core,Direction facing){
        return build(level,core,facing,true);
    }
    public static MachineIcfControllerBlockEntity build(ServerLevel level,BlockPos core,Direction facing,boolean turbochargers){
        level.setBlock(core,ModBlocks.ICF_CONTROLLER.get().defaultBlockState().setValue(MachineIcfControllerBlock.FACING,facing),3);
        for(var entry:simpleLayout(core,facing,turbochargers).entrySet())level.setBlock(entry.getKey(),IcfLaserComponentBlock.block(entry.getValue()).defaultBlockState(),3);
        var controller=(MachineIcfControllerBlockEntity)level.getBlockEntity(core);
        if(!controller.assemble()||!controller.isFacilityReady()||controller.getCellCount()!=1||controller.getEmitterCount()!=1
                ||controller.getCapacitorCount()!=4||controller.getTurbochargerCount()!=(turbochargers?4:0))throw new AssertionError("Actual sealed source laser failed its1cell/1emitter/4cap/"+(turbochargers?4:0)+"turbo bill");
        return controller;
    }
    public static BlockPos port(MachineIcfControllerBlockEntity laser){return laser.members().entrySet().stream().filter(e->e.getValue()==Kind.PORT).map(Map.Entry::getKey).findFirst().orElseThrow();}
}
