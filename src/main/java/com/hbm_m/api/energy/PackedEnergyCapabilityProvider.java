//? if forge {
package com.hbm_m.api.energy;

import com.hbm_m.interfaces.IEnergyConnector;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Forge Energy capability provider for a long-backed HBM connector.
 *
 * <p>The historical class name is retained for source/save compatibility. It
 * no longer packs high and low bits into different faces.</p>
 */
public final class PackedEnergyCapabilityProvider {
    private final IEnergyConnector handler;
    private final Map<Direction, LazyOptional<IEnergyStorage>> sided = new EnumMap<>(Direction.class);
    private LazyOptional<IEnergyStorage> unsided = LazyOptional.empty();
    private boolean valid;

    public PackedEnergyCapabilityProvider(IEnergyConnector handler) {
        this.handler = handler;
        revive();
    }

    public void revive() {
        if (valid) return;
        sided.clear();
        for (Direction direction : Direction.values()) {
            sided.put(direction, LazyOptional.of(() -> new LongEnergyWrapper(handler, direction)));
        }
        unsided = LazyOptional.of(() -> new LongEnergyWrapper(handler, null));
        valid = true;
    }

    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!valid || capability != ForgeCapabilities.ENERGY) return LazyOptional.empty();
        if (side == null) return unsided.cast();
        if (!handler.canConnectEnergy(side)) return LazyOptional.empty();
        return sided.get(side).cast();
    }

    public void invalidate() {
        if (!valid) return;
        unsided.invalidate();
        sided.values().forEach(LazyOptional::invalidate);
        sided.clear();
        valid = false;
    }
}
//?}

//? if fabric {
/*package com.hbm_m.api.energy;

import com.hbm_m.interfaces.IEnergyConnector;

public final class PackedEnergyCapabilityProvider {
    public PackedEnergyCapabilityProvider(IEnergyConnector handler) {}
    public void revive() {}
    public void invalidate() {}
}
*///?}
