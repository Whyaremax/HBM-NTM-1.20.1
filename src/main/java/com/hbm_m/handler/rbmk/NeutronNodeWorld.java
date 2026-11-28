package com.hbm_m.handler.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.*;

import com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity;

public class NeutronNodeWorld {

    private static final Map<Level, StreamWorld> streamWorlds = new WeakHashMap<>();

    public static RBMKNeutronHandler.RBMKNeutronNode getNode(Level level, BlockPos pos) {
        StreamWorld sw = streamWorlds.get(level);
        return sw != null ? sw.nodeCache.get(pos) : null;
    }

    public static void removeNode(Level level, BlockPos pos) {
        StreamWorld sw = streamWorlds.get(level);
        if (sw != null) { sw.nodeCache.remove(pos); sw.thermalColumns.remove(pos); }
    }

    /** Stopped/spent fuel still owns physical residual heat; remove only its neutron-path cache. */
    public static void removeFluxNode(Level level, BlockPos pos) {
        StreamWorld sw = streamWorlds.get(level);
        if (sw != null) sw.nodeCache.remove(pos);
    }

    public static boolean isLiveColumn(Level level, BlockPos pos, RBMKColumnBlockEntity column) {
        return column != null && column.getLevel() == level && !column.isRemoved()
                && level.hasChunkAt(pos) && level.getBlockEntity(pos) == column
                && Double.isFinite(column.heat) && column.heat >= 0;
    }

    public static StreamWorld getOrAddWorld(Level level) {
        return streamWorlds.computeIfAbsent(level, k -> new StreamWorld());
    }

    public static void removeAllWorlds() {
        streamWorlds.clear();
    }

    public static void removeWorld(Level level) { streamWorlds.remove(level); }

    /** Called from server post-tick to process all pending neutron streams for a given level. */
    public static void tick(Level level) {
        StreamWorld sw = streamWorlds.get(level);
        if (sw == null) return;
        sw.exchangeHeat(level);
        sw.runStreamInteractions(level);
        sw.cleanNodes(level);
        sw.streams.clear();
    }

    public static class StreamWorld {

        final List<RBMKNeutronHandler.RBMKNeutronStream> streams = new ArrayList<>();
        final Map<BlockPos, RBMKNeutronHandler.RBMKNeutronNode> nodeCache = new HashMap<>();
        final Map<BlockPos, RBMKColumnBlockEntity> thermalColumns = new HashMap<>();

        public void addThermalColumn(RBMKColumnBlockEntity column) { thermalColumns.put(column.getBlockPos(), column); }

        /** One conservative, order-independent heat step over loaded columns; no per-column world scans. */
        private void exchangeHeat(Level level) {
            thermalColumns.entrySet().removeIf(entry -> !isLiveColumn(level, entry.getKey(), entry.getValue()));
            Map<BlockPos, Double> changes = new HashMap<>();
            double requestedFlow = RBMKDials.getColumnHeatFlow(level);
            double flow = Double.isFinite(requestedFlow) ? Math.max(0, Math.min(0.25, requestedFlow * 0.5)) : 0;
            for (var entry : thermalColumns.entrySet()) {
                BlockPos pos = entry.getKey();
                RBMKColumnBlockEntity column = entry.getValue();
                int neighbors = 0;
                for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    BlockPos adjacent = pos.relative(direction);
                    RBMKColumnBlockEntity other = thermalColumns.get(adjacent);
                    if (other == null) continue;
                    neighbors++;
                    if (direction != net.minecraft.core.Direction.EAST && direction != net.minecraft.core.Direction.SOUTH) continue;
                    double transfer = (column.heat - other.heat) * flow;
                    changes.merge(pos, -transfer, Double::sum);
                    changes.merge(adjacent, transfer, Double::sum);
                }
                double cooling = RBMKDials.getPassiveCoolingInner(level) +
                        (RBMKDials.getPassiveCooling(level) - RBMKDials.getPassiveCoolingInner(level)) * ((4 - neighbors) / 4.0);
                if (!Double.isFinite(cooling) || cooling < 0) cooling = 0;
                changes.merge(pos, -cooling, Double::sum);
            }
            for (var entry : thermalColumns.entrySet()) {
                RBMKColumnBlockEntity column = entry.getValue();
                if (!isLiveColumn(level, entry.getKey(), column)) continue;
                double next = column.heat + changes.getOrDefault(entry.getKey(), 0D);
                if (!Double.isFinite(next)) continue;
                column.heat = Math.max(20, next);
                column.setChanged();
            }
        }

        public void runStreamInteractions(Level level) {
            for (RBMKNeutronHandler.RBMKNeutronStream stream : streams) {
                if (isLiveColumn(level, stream.origin.pos, stream.origin.tile)) stream.runStreamInteraction(level, this);
            }
        }

        public void addStream(RBMKNeutronHandler.RBMKNeutronStream stream) {
            streams.add(stream);
        }

        public void cleanNodes(Level level) {
            List<BlockPos> toRemove = new ArrayList<>();
            for (RBMKNeutronHandler.RBMKNeutronNode node : nodeCache.values()) {
                toRemove.addAll(node.checkNode(this, level));
            }
            for (BlockPos pos : toRemove) nodeCache.remove(pos);
        }

        public RBMKNeutronHandler.RBMKNeutronNode getNode(BlockPos pos) {
            return nodeCache.get(pos.immutable());
        }

        public void addNode(RBMKNeutronHandler.RBMKNeutronNode node) {
            nodeCache.put(node.pos.immutable(), node);
        }

        public void removeNode(BlockPos pos) {
            nodeCache.remove(pos);
        }
    }
}
