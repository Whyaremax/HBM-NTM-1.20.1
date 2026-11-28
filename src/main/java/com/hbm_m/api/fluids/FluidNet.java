package com.hbm_m.api.fluids;

import com.hbm_m.advancement.ReactorPowerCredit;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.hbm_m.api.network.NodeNet;
import com.mojang.datafixers.util.Pair;

import net.minecraft.world.level.material.Fluid;

/**
 * Жидкостная сеть — порт FluidNetMK2 из 1.7.10.
 *
 * Алгоритм передачи (per tick):
 *   1. setupFluidProviders: собрать доступные объёмы с учётом pressure/speed, убрать устаревшие.
 *   2. setupFluidReceivers: собрать спрос с учётом pressure/priority/speed, убрать устаревшие.
 *   3. transferFluid: пропорциональное распределение по приоритетам, 100-итерационный добор остатка.
 *   4. cleanUp: сброс временных массивов.
 */
public class FluidNet extends NodeNet<IFluidReceiverMK2, IFluidProviderMK2, FluidNode> {

    /** Суммарный объём, переданный за последний тик (для gauge/debug). */
    public long fluidTracker = 0L;

    protected static final int TIMEOUT = 3_000; // мс
    protected static long currentTime = 0;

    protected final Fluid type;
    private static final int MAX_IDENTITY_ROUTE_ATTEMPTS = 4096;
    private int routedReceiverCursor, routedProviderCursor, routedPressureCursor;
    private static final class StoreBudget {
        long remaining;
        StoreBudget(long remaining) { this.remaining = remaining; }
    }

    // --- Временные структуры (пересоздаются каждый тик) ---

    private final int PRESSURE_LEVELS = IFluidUserMK2.HIGHEST_VALID_PRESSURE + 1;
    private final int PRIORITY_LEVELS = ConnectionPriority.values().length;

    public long[] fluidAvailable      = new long[PRESSURE_LEVELS];
    @SuppressWarnings("unchecked")
    public List<Pair<IFluidProviderMK2, Long>>[] providers =
            (List<Pair<IFluidProviderMK2, Long>>[]) new ArrayList[PRESSURE_LEVELS];

    public long[][] fluidDemand        = new long[PRESSURE_LEVELS][PRIORITY_LEVELS];
    @SuppressWarnings("unchecked")
    public List<Pair<IFluidReceiverMK2, Long>>[][] receivers =
            (List<Pair<IFluidReceiverMK2, Long>>[][]) new ArrayList[PRESSURE_LEVELS][PRIORITY_LEVELS];

    public FluidNet(Fluid type) {
        super();
        this.type = type;
        for (int p = 0; p < PRESSURE_LEVELS; p++) {
            providers[p] = new ArrayList<>();
            for (int pr = 0; pr < PRIORITY_LEVELS; pr++) {
                receivers[p][pr] = new ArrayList<>();
            }
        }
    }

    @Override
    public void resetTrackers() {
        this.fluidTracker = 0L;
    }

    @Override
    public void update() {
        if (providerEntries.isEmpty() || receiverEntries.isEmpty()) {
            return;
        }
        currentTime = System.currentTimeMillis();

        setupFluidProviders();
        setupFluidReceivers();

        // --- Infinite bypass mode ---
        // Если в сети есть участник, который одновременно provider+receiver и помечен как "infinite",
        // то балансировка должна быть обойдена: за один тик заполняем/осушаем ВСЮ сеть.
        // При этом требуем, чтобы участник реально мог отдавать/принимать сейчас:
        // - для source: available > 0 (если машина не может отдавать в сеть — трогаем только её саму)
        // - для sink: demand > 0
        boolean infiniteSource = false;
        for (IFluidProviderMK2 p : providerEntries.keySet()) {
            if (!receiverEntries.containsKey(p)) continue; // интересуют только трансиверы (например цистерна)
            if (!p.isInfiniteNetworkSource(type)) continue;
            if (p.getFluidAvailable(type, 0) <= 0) continue;
            infiniteSource = true;
            break;
        }
        if (infiniteSource) {
            forceFillAllReceivers();
            cleanUp();
            return;
        }

        boolean infiniteSink = false;
        for (IFluidReceiverMK2 r : receiverEntries.keySet()) {
            if (!(r instanceof IFluidProviderMK2)) continue;
            if (!r.isInfiniteNetworkSink(type)) continue;
            if (r.getDemand(type, 0) <= 0) continue;
            infiniteSink = true;
            break;
        }
        if (infiniteSink) {
            forceDrainAllProviders();
            cleanUp();
            return;
        }

        transferFluid();
        cleanUp();
    }

    // --- Setup phases ---

    /** Invalid saved endpoint pressure must not index outside the network. */
    private static int[] boundedPressureRange(int[] range) {
        if (range == null || range.length < 2) return new int[]{1, 0};
        return new int[]{Math.max(0, range[0]), Math.min(IFluidUserMK2.HIGHEST_VALID_PRESSURE, range[1])};
    }

    public void setupFluidProviders() {
        Iterator<Map.Entry<IFluidProviderMK2, Long>> it = providerEntries.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<IFluidProviderMK2, Long> entry = it.next();
            if (currentTime - entry.getValue() > TIMEOUT || isBadLink(entry.getKey())) {
                it.remove();
                continue;
            }
            IFluidProviderMK2 provider = entry.getKey();
            int[] range = boundedPressureRange(provider.getProvidingPressureRange(type));
            for (int p = range[0]; p <= range[1]; p++) {
                long avail = Math.max(0L, Math.min(provider.getFluidAvailable(type, p), provider.getProviderSpeed(type, p)));
                providers[p].add(Pair.of(provider, avail));
                fluidAvailable[p] += avail;
            }
        }
    }

    public void setupFluidReceivers() {
        // Совпадает с 1.7.10 FluidNetMK2.setupFluidReceivers(): полный необрезанный спрос ресивера.
        Iterator<Map.Entry<IFluidReceiverMK2, Long>> it = receiverEntries.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<IFluidReceiverMK2, Long> entry = it.next();
            if (currentTime - entry.getValue() > TIMEOUT || isBadLink(entry.getKey())) {
                it.remove();
                continue;
            }
            IFluidReceiverMK2 receiver = entry.getKey();
            int[] range = boundedPressureRange(receiver.getReceivingPressureRange(type));
            for (int p = range[0]; p <= range[1]; p++) {
                long required = Math.max(0L, Math.min(receiver.getDemand(type, p), receiver.getReceiverSpeed(type, p)));
                int priority = receiver.getFluidPriority().ordinal();
                receivers[p][priority].add(Pair.of(receiver, required));
                fluidDemand[p][priority] += required;
            }
        }
    }

    // --- Transfer (parity port of FluidNetMK2.transferFluid) ---

    public void transferFluid() {
        // Preserve the existing linear proportional fast path for disjoint
        // stores. A pooled credit/debit cannot represent a forbidden A->A edge:
        // use explicit eligible edges only when a store occurs in both roles.
        if (requiresIdentityRouting()) {
            transferBetweenDistinctStores();
            return;
        }
        // Порт FluidNetMK2.transferFluid (1.7.10): ресиверы — долями от общего объёма;
        // списание с провайдеров — строго пропорционально доле в суммарном available + добор случайными итерациями.
        long[] received           = new long[PRESSURE_LEVELS];
        long[] notAccountedFor    = new long[PRESSURE_LEVELS];

        for (int p = 0; p < PRESSURE_LEVELS; p++) {
            long totalAvailable = fluidAvailable[p];
            if (totalAvailable <= 0) continue;
            var credit = pooledCredit(p);

            for (int i = PRIORITY_LEVELS - 1; i >= 0; i--) {
                long toTransfer = Math.min(fluidDemand[p][i], totalAvailable);
                if (toTransfer <= 0) continue;

                long priorityDemand = fluidDemand[p][i];

                for (Pair<IFluidReceiverMK2, Long> entry : receivers[p][i]) {
                    double weight = (double) entry.getSecond() / (double) priorityDemand;
                    long toSend   = (long) Math.max(toTransfer * weight, 0D);
                    toSend -= ReactorPowerCredit.transfer(credit, entry.getFirst(), type, p, toSend);
                    received[p] += toSend;
                    fluidTracker += toSend;
                }

                totalAvailable -= received[p];
            }

            notAccountedFor[p] = received[p];
        }

        for (int p = 0; p < PRESSURE_LEVELS; p++) {
            if (fluidAvailable[p] <= 0) continue;

            for (Pair<IFluidProviderMK2, Long> entry : providers[p]) {
                double weight = (double) entry.getSecond() / (double) fluidAvailable[p];
                long toUse      = (long) Math.max(received[p] * weight, 0D);
                entry.getFirst().useUpFluid(type, p, toUse);
                notAccountedFor[p] -= toUse;
            }
        }

        for (int p = 0; p < PRESSURE_LEVELS; p++) {
            int iterationsLeft = 100;
            while (iterationsLeft > 0 && notAccountedFor[p] > 0 && !providers[p].isEmpty()) {
                iterationsLeft--;
                Pair<IFluidProviderMK2, Long> selected = providers[p].get(RAND.nextInt(providers[p].size()));
                long toUse = Math.min(notAccountedFor[p], selected.getFirst().getFluidAvailable(type, p));
                selected.getFirst().useUpFluid(type, p, toUse);
                notAccountedFor[p] -= toUse;
            }
        }
    }

    private ReactorPowerCredit pooledCredit(int pressure) {
        ReactorPowerCredit credit = null;
        for (var source : providers[pressure]) {
            if (source.getSecond() <= 0) continue;
            var next = ReactorPowerCredit.fromProvider(source.getFirst(), type, pressure);
            if (next == null || credit != null && !credit.equals(next)) return null;
            credit = next;
        }
        return credit;
    }

    private static Object store(IFluidUserMK2 endpoint) {
        Object identity = endpoint.fluidStorageIdentity();
        return identity == null ? endpoint : identity;
    }

    private boolean requiresIdentityRouting() {
        for (int pressure = 0; pressure < PRESSURE_LEVELS; pressure++) {
            var sourceStores = new IdentityHashMap<Object, Boolean>();
            for (var source : providers[pressure]) if (source.getSecond() > 0)
                if (sourceStores.put(store(source.getFirst()), Boolean.TRUE) != null) return true;
            var targetStores = new IdentityHashMap<Object, Boolean>();
            for (int priority = 0; priority < PRIORITY_LEVELS; priority++)
                for (var target : receivers[pressure][priority])
                    if (target.getSecond() > 0 && (sourceStores.containsKey(store(target.getFirst()))
                            || targetStores.put(store(target.getFirst()), Boolean.TRUE) != null)) return true;
        }
        return false;
    }

    /**
     * Snapshot-bounded supply and demand per backing store/pressure, strict priorities,
     * proportional first shares followed by bounded residual matching. Newly
     * received fluid cannot become fresh supply in this update. A/B transceivers
     * can exchange with one another, but aliases of A can never feed A itself.
     * Alias snapshots use the maximum advertised stock/rate, never their sum.
     * The void provider API promises to remove its advertised available amount;
     * as in the original network, providers must honor that exact debit contract.
     */
    private void transferBetweenDistinctStores() {
        int[] attempts = {MAX_IDENTITY_ROUTE_ATTEMPTS};
        for (int pressureOffset = 0; pressureOffset < PRESSURE_LEVELS && attempts[0] > 0; pressureOffset++) {
            int pressure = (routedPressureCursor + pressureOffset) % PRESSURE_LEVELS;
            var sources = providers[pressure];
            long[] supply = new long[sources.size()];
            Object[] sourceStores = new Object[sources.size()];
            var sourceBudgets = new IdentityHashMap<Object, StoreBudget>();
            var targetBudgets = new IdentityHashMap<Object, StoreBudget>();
            for (int index = 0; index < sources.size(); index++) {
                supply[index] = sources.get(index).getSecond();
                sourceStores[index] = store(sources.get(index).getFirst());
                maxBudget(sourceBudgets, sourceStores[index], supply[index]);
            }
            for (int priority = 0; priority < PRIORITY_LEVELS; priority++)
                for (var target : receivers[pressure][priority])
                    maxBudget(targetBudgets, store(target.getFirst()), target.getSecond());
            for (int priority = PRIORITY_LEVELS - 1; priority >= 0 && attempts[0] > 0; priority--) {
                var targets = receivers[pressure][priority];
                if (targets.isEmpty()) continue;
                long[] demand = new long[targets.size()];
                long totalDemand = 0, totalSupply = 0;
                for (var value : sourceBudgets.values()) totalSupply = saturatedAdd(totalSupply, value.remaining);
                var priorityDemand = new IdentityHashMap<Object, StoreBudget>();
                for (int index = 0; index < targets.size(); index++) {
                    Object identity = store(targets.get(index).getFirst());
                    demand[index] = Math.min(targets.get(index).getSecond(), targetBudgets.get(identity).remaining);
                    maxBudget(priorityDemand, identity, demand[index]);
                }
                for (var value : priorityDemand.values()) totalDemand = saturatedAdd(totalDemand, value.remaining);
                if (totalSupply <= 0 || totalDemand <= 0) continue;
                long budget = Math.min(totalSupply, totalDemand);
                int first = Math.floorMod(routedReceiverCursor, targets.size());
                // The residual pass recovers shares that could not cross a
                // self-edge, without donating high-priority supply to low ones.
                for (int pass = 0; pass < 2 && attempts[0] > 0; pass++) {
                    var seen = new IdentityHashMap<Object, Boolean>();
                    for (int offset = 0; offset < targets.size() && attempts[0] > 0; offset++) {
                        int index = (first + offset) % targets.size();
                        Object identity = store(targets.get(index).getFirst());
                        long eligibleDemand = Math.min(demand[index], targetBudgets.get(identity).remaining);
                        if (eligibleDemand <= 0 || seen.put(identity, Boolean.TRUE) != null) continue;
                        long requested = pass == 0 ? Math.min(eligibleDemand, (long) (budget * ((double) eligibleDemand / totalDemand))) : eligibleDemand;
                        if (requested <= 0) continue;
                        long moved = routeDistinct(targets.get(index).getFirst(), pressure, requested, supply, sourceStores, sourceBudgets, attempts);
                        demand[index] -= moved;
                        targetBudgets.get(identity).remaining -= moved;
                    }
                }
            }
        }
        // Rotating bounded work prevents one large network's first receiver
        // from owning every deferred update. No world/chunk scans are added.
        routedReceiverCursor = routedReceiverCursor == Integer.MAX_VALUE ? 0 : routedReceiverCursor + 1;
        routedPressureCursor = (routedPressureCursor + 1) % PRESSURE_LEVELS;
    }

    private static void maxBudget(IdentityHashMap<Object, StoreBudget> budgets, Object identity, long amount) {
        var budget = budgets.get(identity);
        if (budget == null) budgets.put(identity, new StoreBudget(amount));
        else budget.remaining = Math.max(budget.remaining, amount);
    }

    private long routeDistinct(IFluidReceiverMK2 receiver, int pressure, long requested,
                               long[] supply, Object[] sourceStores,
                               IdentityHashMap<Object, StoreBudget> sourceBudgets, int[] attempts) {
        var sources = providers[pressure];
        if (sources.isEmpty()) return 0;
        Object targetStore = store(receiver);
        long sent = 0;
        int first = Math.floorMod(routedProviderCursor, sources.size());
        for (int offset = 0; offset < sources.size() && sent < requested && attempts[0] > 0; offset++) {
            int index = (first + offset) % sources.size();
            attempts[0]--;
            var shared = sourceBudgets.get(sourceStores[index]);
            if (supply[index] <= 0 || shared.remaining <= 0 || sourceStores[index] == targetStore) continue;
            IFluidProviderMK2 provider = sources.get(index).getFirst();
            long available = Math.max(0, Math.min(shared.remaining, Math.min(supply[index], provider.getFluidAvailable(type, pressure))));
            long offered = Math.min(requested - sent, available);
            if (offered <= 0) continue;
            var credit = ReactorPowerCredit.fromProvider(provider, type, pressure);
            long remainder = Math.max(0, Math.min(offered,
                    ReactorPowerCredit.transfer(credit, receiver, type, pressure, offered)));
            long accepted = offered - remainder;
            if (accepted <= 0) continue;
            provider.useUpFluid(type, pressure, accepted);
            supply[index] -= accepted;
            shared.remaining -= accepted;
            sent += accepted;
            fluidTracker += accepted;
        }
        routedProviderCursor = routedProviderCursor == Integer.MAX_VALUE ? 0 : routedProviderCursor + 1;
        return sent;
    }

    private static long saturatedAdd(long first, long second) {
        return first > Long.MAX_VALUE - second ? Long.MAX_VALUE : first + second;
    }

    // --- Clean up temporary arrays ---

    public void cleanUp() {
        for (int p = 0; p < PRESSURE_LEVELS; p++) {
            fluidAvailable[p] = 0;
            providers[p].clear();
            for (int pr = 0; pr < PRIORITY_LEVELS; pr++) {
                fluidDemand[p][pr] = 0;
                receivers[p][pr].clear();
            }
        }
    }

    /**
     * "Мгновенная" заливка: за один тик заполнить всех получателей, которые вообще могут принять жидкость.
     * Используется для бесконечных бочек/источников, чтобы не зависеть от балансировщика/анти-осцилляции.
     *
     * Важно: намеренно игнорирует provider/receiver speed и приоритеты — работает как "infinite source".
     */
    public void forceFillAllReceivers() {
        if (receiverEntries.isEmpty()) return;
        for (IFluidReceiverMK2 receiver : new ArrayList<>(receiverEntries.keySet())) {
            if (isBadLink(receiver)) continue;
            int[] range = boundedPressureRange(receiver.getReceivingPressureRange(type));
            for (int p = range[0]; p <= range[1]; p++) {
                long demand = receiver.getDemand(type, p);
                if (demand <= 0) continue;
                receiver.transferFluid(type, p, demand);
            }
        }
    }

    /**
     * "Мгновенный" слив: за один тик опустошить всех провайдеров, которые вообще могут отдавать жидкость.
     * Используется для бесконечных бочек-утилизаторов (void sink), чтобы не зависеть от балансировщика.
     *
     * Важно: намеренно игнорирует speed и приоритеты — работает как "void".
     */
    public void forceDrainAllProviders() {
        if (providerEntries.isEmpty()) return;
        for (IFluidProviderMK2 provider : new ArrayList<>(providerEntries.keySet())) {
            if (isBadLink(provider)) continue;
            int[] range = boundedPressureRange(provider.getProvidingPressureRange(type));
            for (int p = range[0]; p <= range[1]; p++) {
                long avail = provider.getFluidAvailable(type, p);
                if (avail <= 0) continue;
                provider.useUpFluid(type, p, avail);
            }
        }
    }

    public Fluid getType() { return type; }
}
