package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.blockentity.machines.MachineRbmkConsoleBlockEntity.RBMKColumnData;
import java.util.Arrays;
import java.util.BitSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Read-only reactor telemetry and the console's saved display configuration. */
public final class RBMKConsoleTelemetry {
    public static final int WINDOW = 40;
    public static final int MISSING = -1;
    public static final int PANEL_COUNT = 6;
    private static final int MAX_TENTHS = 1_000_000_000;

    public enum Metric {
        TOTAL_FLUX("total_flux", "", 6),
        COLUMN_HEAT("column_heat", "°C", 1),
        FUEL_HEAT("fuel_heat", "°C", 5),
        DEPLETION("depletion", "%", 3),
        XENON("xenon", "%", 4),
        FLUX("flux", "", 6),
        ROD_LEVEL("rod_level", "%", 2);

        public final String id, unit;
        public final int icon;

        Metric(String id, String unit, int icon) {
            this.id = id;
            this.unit = unit;
            this.icon = icon;
        }

        public Metric next() { return values()[(ordinal() + 1) % values().length]; }

        private double read(CompoundTag tag) {
            return switch (this) {
                case COLUMN_HEAT -> number(tag, "heat");
                case FUEL_HEAT -> number(tag, "c_heat");
                case DEPLETION -> 100 * (1 - number(tag, "enrichment"));
                case XENON -> number(tag, "xenon");
                case TOTAL_FLUX, FLUX -> number(tag, "flux");
                case ROD_LEVEL -> 100 * number(tag, "level");
            };
        }

        private static double number(CompoundTag tag, String key) {
            return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getDouble(key) : Double.NaN;
        }

        private static Metric byId(String id, Metric fallback) {
            for (var metric : values()) if (metric.id.equals(id)) return metric;
            return fallback;
        }
    }

    private static final Metric[] DEFAULT_PANELS = { Metric.COLUMN_HEAT, Metric.FUEL_HEAT, Metric.DEPLETION,
            Metric.XENON, Metric.FLUX, Metric.ROD_LEVEL };
    private final int area;
    private final Metric[] panels = DEFAULT_PANELS.clone();
    private final BitSet[] panelColumns = new BitSet[PANEL_COUNT];
    private final int[] panelReadings = new int[PANEL_COUNT];
    private final int[] history = new int[WINDOW];
    private BitSet graphColumns;
    private Metric graph = Metric.TOTAL_FLUX;

    public RBMKConsoleTelemetry(int area) {
        this.area = area;
        clearAssignments();
    }

    public Metric graphMetric() { return graph; }
    public Metric panelMetric(int panel) { return panels[panel]; }
    public int graphColumnCount() { return graphColumns.cardinality(); }
    public int panelColumnCount(int panel) { return panelColumns[panel].cardinality(); }
    public int panelReading(int panel) { return panelReadings[panel]; }
    public int historyAt(int i) { return history[i]; }

    public void cyclePanel(int panel) { panels[panel] = panels[panel].next(); }
    public void assignPanel(int panel, int[] indices) { panelColumns[panel] = selection(indices); }
    public void cycleGraph() {
        graph = graph.next();
        Arrays.fill(history, MISSING);
    }
    public void assignGraph(int[] indices) {
        var next = selection(indices);
        if (!next.equals(graphColumns)) {
            graphColumns = next;
            Arrays.fill(history, MISSING);
        }
    }

    public void clearAssignments() {
        graphColumns = new BitSet(area);
        Arrays.setAll(panelColumns, ignored -> new BitSet(area));
        Arrays.fill(panelReadings, MISSING);
        Arrays.fill(history, MISSING);
    }

    public void sample(RBMKColumnData[] columns) {
        refreshReadings(columns);
        int value = measure(graph, graphColumns, columns, true);
        System.arraycopy(history, 1, history, 0, WINDOW - 1);
        history[WINDOW - 1] = value;
    }

    public void refreshReadings(RBMKColumnData[] columns) {
        for (int panel = 0; panel < PANEL_COUNT; panel++) {
            panelReadings[panel] = measure(panels[panel], panelColumns[panel], columns, false);
        }
    }

    private static int measure(Metric metric, BitSet assigned, RBMKColumnData[] columns, boolean allByDefault) {
        boolean all = assigned.isEmpty() && allByDefault;
        double total = 0;
        int count = 0;
        for (int i = all ? 0 : assigned.nextSetBit(0); i >= 0 && i < columns.length;
                i = all ? i + 1 : assigned.nextSetBit(i + 1)) {
            var column = columns[i];
            if (column == null) continue;
            double value = metric.read(column.data);
            if (!Double.isFinite(value) || value < 0) continue;
            total += Math.min(value, MAX_TENTHS / 10.0);
            count++;
        }
        if (count == 0) return MISSING;
        return tenths(metric == Metric.TOTAL_FLUX ? total : total / count);
    }

    private static int tenths(double value) {
        return (int) Math.min(MAX_TENTHS, Math.round(value * 10));
    }

    private BitSet selection(int[] indices) {
        var mask = new BitSet(area);
        for (int index : indices) if (index >= 0 && index < area) mask.set(index);
        return mask;
    }

    public CompoundTag save() {
        var tag = new CompoundTag();
        tag.putInt("version", 1);
        tag.putString("graphMetric", graph.id);
        tag.putIntArray("graphColumns", graphColumns.stream().toArray());
        tag.putIntArray("history", history.clone());
        var config = new ListTag();
        for (int i = 0; i < PANEL_COUNT; i++) {
            var panel = new CompoundTag();
            panel.putString("metric", panels[i].id);
            panel.putIntArray("columns", panelColumns[i].stream().toArray());
            config.add(panel);
        }
        tag.put("panels", config);
        return tag;
    }

    public void load(CompoundTag root, boolean hasOrigin) {
        clearAssignments();
        graph = Metric.TOTAL_FLUX;
        System.arraycopy(DEFAULT_PANELS, 0, panels, 0, PANEL_COUNT);
        if (!root.contains("telemetry", Tag.TAG_COMPOUND)) {
            // Old consoles only stored 20 integer total-flux samples.
            int[] legacy = root.getIntArray("flux");
            if (hasOrigin && legacy.length == 20) for (int i = 0; i < legacy.length; i++) {
                if (legacy[i] >= 0) history[WINDOW - legacy.length + i] = tenths(legacy[i]);
            }
            return;
        }
        var config = root.getCompound("telemetry");
        if (config.getInt("version") != 1) return;
        var loadedGraph = Metric.byId(config.getString("graphMetric"), null);
        if (loadedGraph != null) graph = loadedGraph;
        graphColumns = selection(config.getIntArray("graphColumns"));
        int[] savedHistory = config.getIntArray("history");
        if (hasOrigin && loadedGraph != null && savedHistory.length == WINDOW) {
            for (int i = 0; i < WINDOW; i++) {
                int value = savedHistory[i];
                if (value >= 0 && value <= MAX_TENTHS) history[i] = value;
            }
        }
        var savedPanels = config.getList("panels", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(savedPanels.size(), PANEL_COUNT); i++) {
            var panel = savedPanels.getCompound(i);
            panels[i] = Metric.byId(panel.getString("metric"), panels[i]);
            panelColumns[i] = selection(panel.getIntArray("columns"));
        }
    }
}
