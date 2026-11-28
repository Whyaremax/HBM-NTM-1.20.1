package com.hbm_m.interfaces;

import net.minecraft.core.Direction;

/**
 * Базовый интерфейс для всех энергетических объектов.
 * Позволяет проводам и машинам понять, можно ли подключиться.
 */
public interface IEnergyConnector {
    /** Stable identity of the backing store; capability views keep their own lifetime guards. */
    default Object energyStorageIdentity(){return this;}
    /**
     * Может ли этот блок подключаться к энергосети с указанной стороны
     * @param side Сторона подключения (null = любая)
     */
    boolean canConnectEnergy(Direction side);
}
