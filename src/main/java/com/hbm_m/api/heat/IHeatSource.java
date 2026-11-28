package com.hbm_m.api.heat;

/** Server-side thermal buffer. Extraction is transactional and never creates FE. */
public interface IHeatSource {
    long getHeatStored();
    /** Returns the actual heat removed (or available when simulating), bounded by request. */
    long extractHeat(long requested, boolean simulate);
}
