package com.hbm_m.blockentity.machines.fusion;

import java.util.List;

/** Loaded real facilities participate in one authoritative end-of-world-tick transaction. */
public interface FusionEndpoint {
    List<FusionPort> getFusionPorts();
    boolean isFacilityReady();
    default boolean receivesFusionPower(){return false;}
    default boolean isFusionCollector(){return false;}
    /** Receives flux without participating in the source's thermal-power split. */
    default boolean receivesFusionNeutrons(){return false;}
    default void receiveFusionPower(long plasma,double neutronFlux,float red,float green,float blue){}
    default void receiveFusionPulse(FusionPlasmaPulse pulse) {
        receiveFusionPower(pulse.plasma(), pulse.neutronFlux(), pulse.red(), pulse.green(), pulse.blue());
    }
    /** Drained immediately after a fresh delivery, once per epoch. Never serialize this pulse. */
    default @org.jetbrains.annotations.Nullable FusionPlasmaPulse drainPlasmaOutput(){return null;}
    /** Consumed before this epoch's plasma delivery; couplers therefore forward the previous tick only. */
    default long drainIgnitionOutput(){return 0;}
    default void beginFusionTick(long gameTime){}
    default boolean claimFusionTick(long gameTime){return true;}
}
