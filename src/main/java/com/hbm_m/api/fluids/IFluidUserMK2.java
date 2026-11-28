package com.hbm_m.api.fluids;

import com.hbm_m.api.network.NodeNet;
import com.hbm_m.inventory.fluid.tank.FluidTank;

/**
 * IFluidConnectorMK2 + доступ к бакам + константы давления.
 * Аналог IFluidUserMK2 из 1.7.10.
 * Также является ILoadedEntry для проверки валидности ссылки в сети.
 */
public interface IFluidUserMK2 extends IFluidConnectorMK2, NodeNet.ILoadedEntry, FluidStorageIdentity {

    int HIGHEST_VALID_PRESSURE = 5;
    int[] DEFAULT_PRESSURE_RANGE = { 0, 0 };

    /** Все баки этой машины. Используется для display/debug. */
    FluidTank[] getAllTanks();

    /** Shared backing-store identity, compared by reference, not by a mutable tank state.
     * Multiple views of one machine should return the same owner. Networks must
     * never pump a machine's own output into its own input through those views. */
    default Object fluidStorageIdentity() { return this; }
}
