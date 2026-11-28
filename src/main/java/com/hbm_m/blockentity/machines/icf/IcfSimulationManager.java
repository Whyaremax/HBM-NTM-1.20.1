package com.hbm_m.blockentity.machines.icf;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** One loaded-only epoch: clear reactor pulses, spend physical lasers, then commit reactor work. */
@Mod.EventBusSubscriber(modid="hbm_m")
public final class IcfSimulationManager {
    private static final class State {
        final Map<BlockPos,WeakReference<BlockEntity>> members=new HashMap<>();
        long lastTick=Long.MIN_VALUE;
    }
    private static final Map<ServerLevel,State> STATES=new WeakHashMap<>();
    private IcfSimulationManager(){}
    public static void register(BlockEntity be){
        if(be.getLevel() instanceof ServerLevel level&&(be instanceof MachineIcfBlockEntity||be instanceof MachineIcfControllerBlockEntity))
            STATES.computeIfAbsent(level,key->new State()).members.put(be.getBlockPos(),new WeakReference<>(be));
    }
    public static void unregister(BlockEntity be){
        if(!(be.getLevel() instanceof ServerLevel level))return;var state=STATES.get(level);if(state==null)return;
        var old=state.members.get(be.getBlockPos());if(old!=null&&old.get()==be)state.members.remove(be.getBlockPos());
    }
    @SubscribeEvent public static void onLevelTick(TickEvent.LevelTickEvent event){
        if(event.phase==TickEvent.Phase.END&&event.level instanceof ServerLevel level)tick(level);
    }
    @SubscribeEvent public static void onStopped(ServerStoppedEvent event){STATES.clear();}
    public static void tick(ServerLevel level){
        var state=STATES.get(level);if(state==null)return;long now=level.getGameTime();if(now<=state.lastTick)return;state.lastTick=now;
        var live=new ArrayList<BlockEntity>();
        state.members.entrySet().removeIf(entry->{var be=entry.getValue().get();return be==null||be.isRemoved()||be.getLevel()!=level;});
        for(var weak:state.members.values()){
            var be=weak.get();if(be==null||!level.hasChunkAt(be.getBlockPos())||level.getBlockEntity(be.getBlockPos())!=be)continue;
            live.add(be);
        }
        live.sort(Comparator.comparingLong(be->be.getBlockPos().asLong()));
        for(var be:live)if(be instanceof MachineIcfBlockEntity reactor&&reactor.isFacilityReady())reactor.beginIcfTick(now);
        for(var be:live)if(be instanceof MachineIcfControllerBlockEntity laser)laser.fireIcfLaser(now);
        for(var be:live)if(be instanceof MachineIcfBlockEntity reactor&&reactor.isFacilityReady())reactor.finishIcfTick(now);
    }
}
