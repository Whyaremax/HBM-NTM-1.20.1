package com.hbm_m.blockentity.machines.fusion;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Uses the real coordinator's enqueue guard; actual physical chains have separate server tests. */
class FusionRelayDispatchTest {
    private static Set<FusionEndpoint> identities(){return Collections.newSetFromMap(new IdentityHashMap<>());}
    private static void enqueue(ArrayDeque<Object> queue,Set<FusionEndpoint> claimed,Set<FusionEndpoint> delivered,FusionEndpoint target)throws Exception{
        Method method=FusionNetworkCoordinator.class.getDeclaredMethod("enqueue",ArrayDeque.class,Set.class,Set.class,FusionEndpoint.class,FusionPlasmaPulse.class);
        method.setAccessible(true);
        method.invoke(null,queue,claimed,delivered,target,new FusionPlasmaPulse(1,50,1,.2F,.6F));
    }
    @Test void loopsAndDuplicateFacesCannotRequeueEvenARoundedOneUnitPulse()throws Exception{
        var first=new Endpoint(true,false);var second=new Endpoint(true,false);
        var claimed=identities();claimed.add(first);claimed.add(second);
        var delivered=identities();var queue=new ArrayDeque<Object>();
        enqueue(queue,claimed,delivered,first);enqueue(queue,claimed,delivered,second);
        enqueue(queue,claimed,delivered,first);
        assertEquals(2,queue.size(),"Two physical identities must remain distinct even if their equals methods agree");
        queue.clear(); // Both were drained; a relay cycle tries to send to its first target again.
        enqueue(queue,claimed,delivered,first);enqueue(queue,claimed,delivered,second);
        assertEquals(0,queue.size(),"One-unit ceiling must not allow infinite same-epoch relaying");
        delivered.clear();enqueue(queue,claimed,delivered,first);
        assertEquals(1,queue.size(),"The next actual world epoch can accept a fresh paid pulse");
    }
    @Test void unclaimedAndNonreceivingCollectorsAreNeverPlasmaDeliveries()throws Exception{
        var observer=new Endpoint(false,true);var collector=new Endpoint(false,false);var absent=new Endpoint(true,false);
        var claimed=identities();claimed.add(observer);claimed.add(collector);
        var delivered=identities();var queue=new ArrayDeque<Object>();
        enqueue(queue,claimed,delivered,collector);enqueue(queue,claimed,delivered,absent);
        assertEquals(0,queue.size());enqueue(queue,claimed,delivered,observer);enqueue(queue,claimed,delivered,observer);
        assertEquals(1,queue.size(),"A neutron-only observer receives one full-flux delivery without being a thermal consumer");
    }
    private static final class Endpoint implements FusionEndpoint{
        private final boolean thermal,neutrons;
        Endpoint(boolean thermal,boolean neutrons){this.thermal=thermal;this.neutrons=neutrons;}
        @Override public List<FusionPort> getFusionPorts(){return List.of();}
        @Override public boolean isFacilityReady(){return true;}
        @Override public boolean receivesFusionPower(){return thermal;}
        @Override public boolean receivesFusionNeutrons(){return neutrons;}
        @Override public boolean equals(Object other){return other instanceof Endpoint;}
        @Override public int hashCode(){return 0;}
    }
}
