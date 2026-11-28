package com.hbm_m.api.fluids;

/** A native endpoint or Forge-only proxy may expose the same finite backing store.
 * Identity is compared by reference: additional faces must not multiply its fluid credit.
 * This deliberately does not make a Forge-only proxy a native pipe connector.
 */
public interface FluidStorageIdentity {
    default Object fluidStorageIdentity() { return this; }
}
