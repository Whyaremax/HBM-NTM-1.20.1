package com.hbm_m.advancement;

import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzStackSimulation;
import com.hbm_m.api.fluids.IFluidProviderMK2;
import com.hbm_m.api.fluids.IFluidReceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardSenderMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Tracks unambiguous native HBM coolant and steam from generation to the turbine. */
public record ReactorPowerCredit(Family family, UUID operator) {
    public enum Family { PWR, RBMK, ZIRNOX, WATZ }

    public static final long RBMK_THRESHOLD = 500_000;
    private static final long OVERCLOCK_THRESHOLD = 1_000_000;
    private static final int TICKS_PER_SECOND = 20;
    private static final ThreadLocal<ReactorPowerCredit> TRANSFER_CREDIT = new ThreadLocal<>();
    private static final Map<ServerLevel, Map<UUID, OutputWindow>> RBMK_OUTPUT = new WeakHashMap<>();
    private static final Map<ServerLevel, OutputTick> FISSION_OUTPUT = new WeakHashMap<>();

    private static final class OutputTick {
        long tick = Long.MIN_VALUE;
        final Map<UUID, Long> amounts = new HashMap<>();

        long add(long now, UUID operator, long energy) {
            if (tick != now) {
                tick = now;
                amounts.clear();
            }
            return amounts.merge(operator, Math.min(energy, OVERCLOCK_THRESHOLD),
                    (prior, added) -> Math.min(OVERCLOCK_THRESHOLD, prior + added));
        }
    }

    public static @Nullable ReactorPowerCredit fromReactor(BlockEntity reactor, Family family) {
        var operator = Milestones.operator(reactor);
        return operator == null ? null : new ReactorPowerCredit(family, operator);
    }

    public static @Nullable ReactorPowerCredit fromProvider(IFluidProviderMK2 provider, Fluid fluid, int pressure) {
        var store = provider.fluidStorageIdentity();
        FluidTank[] sending;
        if (store instanceof RBMKBoilerBlockEntity boiler) sending = boiler.steamCreditTanks();
        else if (store instanceof PWRControllerBlockEntity pwr) sending = pwr.getDrainableTanks();
        else if (store instanceof MachineWatzPowerplantBlockEntity watz) sending = WatzStackSimulation.portTanks(watz);
        else if (store instanceof IFluidStandardSenderMK2 sender) sending = sender.getSendingTanks();
        else return null;
        ReactorPowerCredit credit = null;
        for (var tank : sending) {
            if (tank.isEmpty() || tank.getPressure() != pressure
                    || !VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(), fluid)) continue;
            var source = tank.reactorPowerCredit();
            if (source == null || credit != null && !credit.equals(source)) return null;
            credit = source;
        }
        return credit;
    }

    public static @Nullable ReactorPowerCredit currentTransfer() {
        return TRANSFER_CREDIT.get();
    }

    public static int fill(@Nullable ReactorPowerCredit credit, IntSupplier fill) {
        return (int) withCredit(credit, fill::getAsInt);
    }

    public static long transfer(@Nullable ReactorPowerCredit credit, IFluidReceiverMK2 receiver,
                                Fluid fluid, int pressure, long amount) {
        return withCredit(credit, () -> receiver.transferFluid(fluid, pressure, amount));
    }

    private static long withCredit(@Nullable ReactorPowerCredit credit, LongSupplier operation) {
        var previous = TRANSFER_CREDIT.get();
        if (credit == null && previous == null) return operation.getAsLong();
        TRANSFER_CREDIT.set(credit);
        try {
            return operation.getAsLong();
        } finally {
            if (previous == null) TRANSFER_CREDIT.remove();
            else TRANSFER_CREDIT.set(previous);
        }
    }

    public void generated(Level level, long energy) {
        if (!(level instanceof ServerLevel server) || energy <= 0) return;
        var tick = FISSION_OUTPUT.computeIfAbsent(server, ignored -> new OutputTick());
        if (tick.add(server.getGameTime(), operator, energy) >= OVERCLOCK_THRESHOLD) {
            Milestones.award(server, operator, "overclock");
        }
        if (family == Family.PWR) {
            Milestones.award(server, operator, "pwr");
            return;
        }
        if (family != Family.RBMK) return;
        var windows = RBMK_OUTPUT.computeIfAbsent(server, ignored -> new HashMap<>());
        var window = windows.computeIfAbsent(operator, ignored -> new OutputWindow());
        if (window.add(server.getGameTime(), energy) > RBMK_THRESHOLD) {
            Milestones.award(server, operator, "rbmk");
        }
    }

    /** Tracks one source conservatively. Unattributed stock is consumed before credited stock. */
    public static final class Buffer {
        private @Nullable ReactorPowerCredit credit;
        private long creditedAmount;

        private void retain(long remaining) {
            creditedAmount = Math.min(creditedAmount, remaining);
            if (creditedAmount == 0) credit = null;
        }

        public void added(long before, long amount, @Nullable ReactorPowerCredit incoming) {
            retain(before);
            if (incoming == null || !incoming.equals(credit)) creditedAmount = 0;
            credit = incoming;
            if (incoming != null) creditedAmount += amount;
        }

        public @Nullable ReactorPowerCredit source(long amount) {
            retain(amount);
            return creditedAmount == amount ? credit : null;
        }

        public void clear() {
            credit = null;
            creditedAmount = 0;
        }
    }

    static final class OutputWindow {
        private final long[] epochs = new long[TICKS_PER_SECOND];
        private final long[] amounts = new long[TICKS_PER_SECOND];

        long add(long now, long energy) {
            int slot = Math.floorMod(now, TICKS_PER_SECOND);
            if (epochs[slot] != now) {
                epochs[slot] = now;
                amounts[slot] = 0;
            }
            amounts[slot] = Math.min(RBMK_THRESHOLD + 1, amounts[slot] + Math.min(RBMK_THRESHOLD + 1, energy));
            long total = 0;
            for (int i = 0; i < epochs.length; i++) {
                if (epochs[i] <= now && now - epochs[i] < TICKS_PER_SECOND) total += amounts[i];
            }
            return total;
        }
    }
}
