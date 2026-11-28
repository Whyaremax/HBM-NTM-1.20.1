package com.hbm_m.client.render.implementations;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RBMKControlCapMotionTest {
    @Test void joinsAtTheReceivedPositionAndInterpolatesBetweenActualSamples() {
        var motion = new RBMKControlCapMotion(5);
        assertEquals(.25, motion.sample(.25, 100));
        assertEquals(.25, motion.sample(.5, 105));
        assertEquals(.375, motion.sample(.5, 107.5));
        assertEquals(.5, motion.sample(.5, 110));
        assertEquals(.5, motion.sample(.5, 120));
    }

    @Test void aNewSampleContinuesFromTheVisiblePositionAndEmergencyInsertionIsQuick() {
        var motion = new RBMKControlCapMotion(5);
        motion.sample(.25, 10);
        motion.sample(.5, 15);
        assertEquals(.375, motion.sample(.75, 17.5));
        assertEquals(.5625, motion.sample(.75, 20));
        assertEquals(.5625, motion.sample(0, 20));
        assertEquals(.28125, motion.sample(0, 20.5));
        assertEquals(0, motion.sample(0, 21));
    }

    @Test void handlesAChangedWorldClockAndCorruptPositionsWithoutExtrapolating() {
        var motion = new RBMKControlCapMotion(5);
        assertEquals(1, motion.sample(2, 100));
        assertEquals(0, motion.sample(Double.NaN, 1));
        assertEquals(0, motion.sample(-4, 2));
    }
}
