//? if forge {
package com.hbm_m.api.energy;

import com.hbm_m.interfaces.IEnergyConnector;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.config.ModClothConfig;
import net.minecraft.core.Direction;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Standards-compliant Forge Energy view of HBM's long-backed energy storage.
 *
 * <p>Forge Energy is an {@code int}-based API. The exposed window is therefore
 * capped at {@link Integer#MAX_VALUE}; callers can repeat extraction calls to
 * drain a larger HBM buffer. Values are never encoded into particular faces.
 */
public final class LongEnergyWrapper implements IEnergyStorage {

    private final IEnergyConnector handler;
    @Nullable
    private final Direction side;

    public LongEnergyWrapper(IEnergyConnector handler, @Nullable Direction side) {
        this.handler = handler;
        this.side = side;
    }

    private boolean sideAllowed() {
        return ModClothConfig.get().enableExternalEnergy && (side == null || handler.canConnectEnergy(side));
    }

    private static long configuredLimit() {
        return Math.max(1L, Math.min(Integer.MAX_VALUE, ModClothConfig.get().externalEnergyTransferLimit));
    }

    private static int clampToForge(long value) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, value));
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (maxReceive <= 0 || !sideAllowed() || !(handler instanceof IEnergyReceiver receiver)
                || !receiver.canReceive()) {
            return 0;
        }

        // Keep the observable FE storage contract internally consistent: FE may
        // fill at most its int-sized view even if HBM can fill the rest itself.
        long externalCapacity = Math.min(Integer.MAX_VALUE, Math.max(0L, receiver.getMaxEnergyStored()));
        long externalStored = Math.min(externalCapacity, Math.max(0L, receiver.getEnergyStored()));
        long request = Math.min((long) maxReceive, externalCapacity - externalStored);
        request = Math.min(request, Math.max(0L, receiver.getReceiveSpeed()));
        request = Math.min(request, configuredLimit());
        if (request <= 0) return 0;

        return clampToForge(Math.min(request, Math.max(0L, receiver.receiveEnergy(request, simulate))));
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (maxExtract <= 0 || !sideAllowed() || !(handler instanceof IEnergyProvider provider)
                || !provider.canExtract()) {
            return 0;
        }

        long request = Math.min((long) maxExtract, Math.max(0L, provider.getEnergyStored()));
        request = Math.min(request, Math.max(0L, provider.getProvideSpeed()));
        request = Math.min(request, configuredLimit());
        if (request <= 0) return 0;

        return clampToForge(Math.min(request, Math.max(0L, provider.extractEnergy(request, simulate))));
    }

    @Override
    public int getEnergyStored() {
        if (handler instanceof IEnergyProvider provider) {
            return clampToForge(provider.getEnergyStored());
        }
        if (handler instanceof IEnergyReceiver receiver) {
            return clampToForge(receiver.getEnergyStored());
        }
        return 0;
    }

    @Override
    public int getMaxEnergyStored() {
        if (handler instanceof IEnergyProvider provider) {
            return clampToForge(provider.getMaxEnergyStored());
        }
        if (handler instanceof IEnergyReceiver receiver) {
            return clampToForge(receiver.getMaxEnergyStored());
        }
        return 0;
    }

    @Override
    public boolean canExtract() {
        return sideAllowed() && handler instanceof IEnergyProvider provider && provider.canExtract();
    }

    @Override
    public boolean canReceive() {
        return sideAllowed() && handler instanceof IEnergyReceiver receiver && receiver.canReceive()
                && receiver.getEnergyStored() < Math.min(Integer.MAX_VALUE, receiver.getMaxEnergyStored());
    }
}
//?}

//? if fabric {
/*package com.hbm_m.api.energy;

import com.hbm_m.interfaces.IEnergyConnector;
import net.minecraft.core.Direction;

public final class LongEnergyWrapper {
    public LongEnergyWrapper(IEnergyConnector handler, Direction side) {}
}
*///?}
