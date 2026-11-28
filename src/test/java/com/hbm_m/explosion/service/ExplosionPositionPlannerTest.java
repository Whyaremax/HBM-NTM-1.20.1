package com.hbm_m.explosion.service;

import com.hbm_m.bomb.BombEffectProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExplosionPositionPlannerTest {
    @Test
    void layeredShellsVisitEachCellOnceAndRetainSpentResistance() {
        BlastLayers layers = new BlastLayers();
        var positions = new HashSet<BlockPos>();
        for (long cursor = 0; cursor < BlastLayers.cube(13); cursor++) {
            BlockPos offset = layers.offset(cursor);
            int r = BlastLayers.radius(offset);
            assertTrue(cursor >= BlastLayers.start(r) && cursor < BlastLayers.start(r + 1));
            assertTrue(positions.add(offset));
            int incoming = layers.incoming(offset);
            boolean axis = offset.getX() > 0 && offset.getY() == 0 && offset.getZ() == 0;
            if (axis) assertEquals(r == 1 ? 0 : r == 2 ? 1200 : 1700, incoming);
            int cover = axis && r == 1 ? 1200 : axis && r == 2 ? 500 : 0;
            layers.record(offset, incoming, cover, axis && r == 1);
            if (cursor == 19 || cursor == 42) layers = BlastLayers.load(layers.save(), 6);
        }
        assertEquals(2197, positions.size());
        assertEquals(1200, layers.save().getIntArray("resistance")[0]);
    }
    @Test
    void plansOnlySphereOffsetsAndRetainsRawCursorProgress() {
        ExplosionPositionPlanner.Batch batch = ExplosionPositionPlanner.plan(
                2, BombEffectProfile.STANDARD, 0L, Integer.MAX_VALUE);

        assertEquals(125L, batch.endCursor());
        assertEquals(33, batch.size());
        long previous = 0L;
        for (int index = 0; index < batch.size(); index++) {
            BlockPos offset = batch.offset(index);
            long distance = (long) offset.getX() * offset.getX()
                    + (long) offset.getY() * offset.getY()
                    + (long) offset.getZ() * offset.getZ();
            assertTrue(distance <= 4L);
            assertTrue(batch.cursorAfter()[index] > previous);
            previous = batch.cursorAfter()[index];
        }
    }

    @Test
    void horizonsPlannerUsesTwoDimensionalCircle() {
        ExplosionPositionPlanner.Batch batch = ExplosionPositionPlanner.plan(
                2, BombEffectProfile.HORIZONS, 0L, Integer.MAX_VALUE);
        assertEquals(25L, batch.endCursor());
        assertEquals(13, batch.size());
        for (int index = 0; index < batch.size(); index++) {
            assertEquals(0, batch.offset(index).getY());
        }
    }

    @Test
    void entityDamageCatchUpRunsOnlyAtCompletionAndOnlyOnce() {
        ExplosionJob job = new ExplosionJob(
                UUID.randomUUID(),
                ResourceLocation.fromNamespaceAndPath("hbm_m", "sphere_sweep_test"),
                ResourceLocation.fromNamespaceAndPath("minecraft", "overworld"),
                BlockPos.ZERO,
                2,
                false,
                false,
                false,
                -1,
                true,
                true,
                BombEffectProfile.STANDARD,
                true,
                0);

        assertFalse(job.entityDamageSweepDue());
        job.advanceCursor(job.totalCandidates() - 1L);
        assertFalse(job.entityDamageSweepDue(),
                "Terrain progress must not trigger intermediate entity scans");

        job.advanceCursor(job.totalCandidates());
        assertTrue(job.entityDamageSweepDue());
        job.recordEntityDamageSweep();
        assertFalse(job.entityDamageSweepDue(),
                "Completed jobs must not run the catch-up scan twice");

        ExplosionJob restored = ExplosionJob.load(job.save());
        assertFalse(restored.entityDamageSweepDue(),
                "A completed persisted sweep must remain complete after reload");
    }
}
