package com.hbm_m.api.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** Exercises the real distributor, including endpoints changing after demand simulation. */
class EnergyNetworkConservationTest {
    private static long distribute(Storage source, Storage target, long advertised) throws Exception {
        var network = new EnergyNetwork(null);
        Method transfer = EnergyNetwork.class.getDeclaredMethod("distributeProportionally",
                long.class, Set.class, Map.class, Map.class);
        transfer.setAccessible(true);
        Map<IEnergyReceiver, Long> demand = new IdentityHashMap<>();
        demand.put(target, advertised);
        Map<IEnergyProvider, Long> providers = new IdentityHashMap<>();
        providers.put(source, advertised);
        return (long) transfer.invoke(network, advertised, Set.of(target), demand, providers);
    }

    @Test void staleProviderPromiseCannotCreditUnwithdrawnEnergy() throws Exception {
        var source = new Storage(17, 100);
        var target = new Storage(0, 100);
        assertEquals(17, distribute(source, target, 100));
        assertEquals(0, source.energy);
        assertEquals(17, target.energy);
    }

    @Test void vanishedProviderCannotCreditEnergy() throws Exception {
        var source = new Storage(0, 100);
        var target = new Storage(0, 100);
        assertEquals(0, distribute(source, target, 100));
        assertEquals(0, target.energy);
    }

    @Test void rejectedCommitRefundsOnlyActualWithdrawal() throws Exception {
        var source = new Storage(100, 100);
        var target = new Storage(0, 100);
        target.commitLimit = 0;
        assertEquals(0, distribute(source, target, 100));
        assertEquals(100, source.energy);
        assertEquals(0, target.energy);
    }

    @Test void partialCommitConservesBothStores() throws Exception {
        var source = new Storage(100, 100);
        var target = new Storage(0, 100);
        target.commitLimit = 23;
        assertEquals(23, distribute(source, target, 100));
        assertEquals(77, source.energy);
        assertEquals(23, target.energy);
    }

    private static final class Storage implements IEnergyProvider, IEnergyReceiver {
        long energy;
        final long capacity;
        long commitLimit = Long.MAX_VALUE;
        Storage(long energy, long capacity) { this.energy = energy; this.capacity = capacity; }
        @Override public long getEnergyStored() { return energy; }
        @Override public long getMaxEnergyStored() { return capacity; }
        @Override public void setEnergyStored(long value) { energy = Math.max(0, Math.min(value, capacity)); }
        @Override public boolean canConnectEnergy(Direction side) { return true; }
        @Override public boolean canExtract() { return true; }
        @Override public boolean canReceive() { return true; }
        @Override public long getProvideSpeed() { return capacity; }
        @Override public long getReceiveSpeed() { return capacity; }
        @Override public Priority getPriority() { return Priority.NORMAL; }
        @Override public long extractEnergy(long request, boolean simulate) {
            long moved = Math.max(0, Math.min(request, energy));
            if (!simulate) energy -= moved;
            return moved;
        }
        @Override public long receiveEnergy(long request, boolean simulate) {
            long moved = Math.max(0, Math.min(request, capacity - energy));
            if (!simulate) { moved = Math.min(moved, commitLimit); energy += moved; }
            return moved;
        }
    }
}
