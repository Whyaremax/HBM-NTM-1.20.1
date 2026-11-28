package com.hbm_m.blockentity.machines.fusion;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Cached physical adjacency and a two-phase once-per-world-tick KyU/plasma transaction. */
@Mod.EventBusSubscriber(modid="hbm_m")
public final class FusionNetworkCoordinator {
    private static final Map<ServerLevel,State> STATES=new WeakHashMap<>();
    private static final class State {
        final Map<BlockPos,WeakReference<BlockEntity>> endpoints=new HashMap<>();
        List<Link> links=List.of();long topologyTime=Long.MIN_VALUE,lastTick=Long.MIN_VALUE;boolean dirty=true;
    }
    private record PortOwner(FusionEndpoint endpoint,FusionPort port){}
    private record Link(WeakReference<FusionEndpoint> source,FusionPort sourcePort,WeakReference<FusionEndpoint> target,FusionPort targetPort){}
    private record Delivery(FusionEndpoint target,FusionPlasmaPulse pulse){}
    private FusionNetworkCoordinator(){}
    public static void register(BlockEntity be){if(!(be.getLevel() instanceof ServerLevel level)||!(be instanceof FusionEndpoint))return;var state=STATES.computeIfAbsent(level,l->new State());var previous=state.endpoints.put(be.getBlockPos(),new WeakReference<>(be));if(previous==null||previous.get()!=be)state.dirty=true;}
    public static void unregister(BlockEntity be){if(!(be.getLevel() instanceof ServerLevel level))return;var state=STATES.get(level);if(state==null)return;var previous=state.endpoints.get(be.getBlockPos());if(previous!=null&&previous.get()==be){state.endpoints.remove(be.getBlockPos());state.dirty=true;}}
    public static void invalidate(ServerLevel level){var state=STATES.get(level);if(state!=null)state.dirty=true;}
    public static boolean isConnected(BlockEntity endpoint){if(!(endpoint.getLevel() instanceof ServerLevel level))return false;var state=STATES.get(level);if(state==null)return false;for(var link:state.links)if((link.source().get()==endpoint||link.target().get()==endpoint)&&validLink(level,link))return true;return false;}
    public static boolean hasOutputConnection(BlockEntity endpoint,FusionPort.Kind kind){
        if(!(endpoint.getLevel() instanceof ServerLevel level))return false;
        var state=STATES.get(level);if(state==null)return false;
        for(var link:state.links)if(link.source().get()==endpoint&&link.sourcePort().kind()==kind&&validLink(level,link))return true;
        return false;
    }
    private static boolean live(ServerLevel level,FusionEndpoint endpoint){return endpoint instanceof BlockEntity be&&!be.isRemoved()&&be.getLevel()==level&&level.hasChunkAt(be.getBlockPos())&&level.getBlockEntity(be.getBlockPos())==be&&endpoint.isFacilityReady();}
    private static boolean compatible(FusionPort.Kind output,FusionPort.Kind input){return output==FusionPort.Kind.IGNITION_OUTPUT&&input==FusionPort.Kind.IGNITION_INPUT||output==FusionPort.Kind.PLASMA_OUTPUT&&input==FusionPort.Kind.PLASMA_INPUT;}
    private static List<Link> buildLinks(ServerLevel level,List<FusionEndpoint> endpoints){
        var byPosition=new HashMap<BlockPos,List<PortOwner>>();for(var endpoint:endpoints)for(var port:endpoint.getFusionPorts())if(level.hasChunkAt(port.position()))byPosition.computeIfAbsent(port.position(),p->new ArrayList<>()).add(new PortOwner(endpoint,port));
        var links=new ArrayList<Link>();for(var endpoint:endpoints)for(var port:endpoint.getFusionPorts()){
            if(port.kind()!=FusionPort.Kind.IGNITION_OUTPUT&&port.kind()!=FusionPort.Kind.PLASMA_OUTPUT)continue;var adjacent=port.position().relative(port.outward());if(!level.hasChunkAt(port.position())||!level.hasChunkAt(adjacent))continue;
            for(var other:byPosition.getOrDefault(adjacent,List.of()))if(other.endpoint()!=endpoint&&other.port().outward()==port.outward().getOpposite()&&compatible(port.kind(),other.port().kind()))links.add(new Link(new WeakReference<>(endpoint),port,new WeakReference<>(other.endpoint()),other.port()));
        }return List.copyOf(links);
    }
    private static boolean validLink(ServerLevel level,Link link){var source=link.source().get();var target=link.target().get();return source!=null&&target!=null&&live(level,source)&&live(level,target)&&level.hasChunkAt(link.sourcePort().position())&&level.hasChunkAt(link.targetPort().position())&&source.getFusionPorts().contains(link.sourcePort())&&target.getFusionPorts().contains(link.targetPort());}
    public static double outputIntensity(int count){return count==1?1:count==2?.625:count==3?.5:.4375;}
    @SubscribeEvent public static void onLevelTick(TickEvent.LevelTickEvent event){if(event.phase==TickEvent.Phase.END&&event.level instanceof ServerLevel level)tick(level);}
    @SubscribeEvent public static void onStopped(ServerStoppedEvent event){STATES.clear();}
    public static void tick(ServerLevel level){
        var state=STATES.get(level);if(state==null)return;long now=level.getGameTime();if(now<=state.lastTick)return;state.lastTick=now;
        var endpoints=new ArrayList<FusionEndpoint>();state.endpoints.entrySet().removeIf(entry->{var be=entry.getValue().get();boolean gone=be==null||be.isRemoved()||be.getLevel()!=level;if(gone)state.dirty=true;return gone;});
        for(var reference:state.endpoints.values()){var be=reference.get();if(be instanceof FusionEndpoint endpoint&&live(level,endpoint))endpoints.add(endpoint);}
        endpoints.sort(Comparator.comparingLong(e->((BlockEntity)e).getBlockPos().asLong()));
        if(state.dirty||state.topologyTime==Long.MIN_VALUE||now-state.topologyTime>=20){state.links=buildLinks(level,endpoints);state.topologyTime=now;state.dirty=false;}
        Set<FusionEndpoint> claimed=Collections.newSetFromMap(new IdentityHashMap<>());for(var endpoint:endpoints)if(endpoint.claimFusionTick(now)){claimed.add(endpoint);endpoint.beginFusionTick(now);}
        // Drain every previous coupler pulse BEFORE any torus generates a new
        // pulse. Cycles cannot amplify themselves in one epoch or depend on BE
        // iteration order. Klystron beginFusionTick has already paid its source.
        for(var endpoint:endpoints){if(!claimed.contains(endpoint))continue;long ignition=endpoint.drainIgnitionOutput();if(ignition<=0)continue;for(var link:state.links)if(link.source().get()==endpoint&&link.sourcePort().kind()==FusionPort.Kind.IGNITION_OUTPUT&&validLink(level,link)&&link.target().get() instanceof MachineFusionTorusBlockEntity torus&&claimed.contains(torus)){torus.receiveIgnition(ignition);break;}}
        Set<FusionEndpoint> delivered=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var endpoint:endpoints){if(!(endpoint instanceof MachineFusionTorusBlockEntity torus)||!claimed.contains(torus))continue;var receivers=new ArrayList<FusionEndpoint>();int mask=0;
            for(var link:state.links){if(!validLink(level,link))continue;if(link.target().get()==torus&&link.targetPort().kind()==FusionPort.Kind.IGNITION_INPUT)mask|=torus.connectionBit(link.targetPort());if(link.source().get()==torus&&link.sourcePort().kind()==FusionPort.Kind.PLASMA_OUTPUT){mask|=torus.connectionBit(link.sourcePort());var target=link.target().get();if(claimed.contains(target)&&!receivers.contains(target))receivers.add(target);}}
            int consumers=(int)receivers.stream().filter(FusionEndpoint::receivesFusionPower).count();int collectors=(int)receivers.stream().filter(FusionEndpoint::isFusionCollector).count();torus.runFusionTick(collectors,mask);
            if(torus.getPlasmaEnergy()<=0)continue;
            long power=(long)Math.ceil(torus.getPlasmaEnergy()*outputIntensity(consumers));
            // Keep the original thermal split while sharing the Torus electrical rating.
            long electricalLimit = (long) (FusionMhdtPower.MAX_OUTPUT * torus.getFuelConsumption()) / Math.max(1, consumers);
            var pulse=new FusionPlasmaPulse(power,torus.getNeutronFlux(),torus.getRed(),torus.getGreen(),torus.getBlue(),electricalLimit);
            long generated = deliverPlasma(level,state,claimed,delivered,receivers,pulse);
            torus.recordElectricalOutput(now, generated);
        }
    }

    /** Iterative physical relay traversal. One identity can be queued only once
     * per world epoch, so a loop, duplicate nozzle or one-unit rounded pulse
     * cannot recurse, replay work or multiply output. Couplers have already
     * drained ignition above and still cannot feed a torus until the next tick. */
    private static long deliverPlasma(ServerLevel level,State state,Set<FusionEndpoint> claimed,
                                      Set<FusionEndpoint> delivered,List<FusionEndpoint> receivers,FusionPlasmaPulse pulse){
        var queue=new ArrayDeque<Delivery>();
        long generated = 0;
        for(var receiver:receivers)enqueue(queue,claimed,delivered,receiver,pulse);
        while(!queue.isEmpty()){
            var delivery=queue.removeFirst();var target=delivery.target();
            if(!live(level,target))continue;
            target.receiveFusionPulse(delivery.pulse());
            if (target instanceof MachineFusionMhdtBlockEntity converter) generated += converter.getLastGeneratedPower();
            var forwarded=target.drainPlasmaOutput();
            if(forwarded==null)continue;
            for(var link:state.links)if(link.source().get()==target&&link.sourcePort().kind()==FusionPort.Kind.PLASMA_OUTPUT
                    &&validLink(level,link))enqueue(queue,claimed,delivered,link.target().get(),forwarded);
        }
        return generated;
    }

    private static void enqueue(ArrayDeque<Delivery> queue,Set<FusionEndpoint> claimed,Set<FusionEndpoint> delivered,
                                FusionEndpoint target,FusionPlasmaPulse pulse){
        if(target!=null&&claimed.contains(target)&&(target.receivesFusionPower()||target.receivesFusionNeutrons())
                &&delivered.add(target))queue.addLast(new Delivery(target,pulse));
    }
}
