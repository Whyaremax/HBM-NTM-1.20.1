package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnPartBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.item.rbmk.RBMKRodItem;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Shared block entity for the wall map and radio panel instruments. */
public class RBMKPanelBlockEntity extends BlockEntity {
    public static final int SIDE = 7, CELLS = SIDE * SIDE, MAX_LINK_DISTANCE = 64;
    private static final int VERSION = 1;
    public static final int BLANK = 1, FUEL = 2, MANUAL = 3, AUTOMATIC = 4;
    private final int[] readout = new int[CELLS];
    private final @Nullable RadioGaugeState gauges;
    private final @Nullable RadioControlState controls;
    private final @Nullable RadioReadoutState readouts;
    private @Nullable BlockPos origin;
    private int rotation;
    private boolean legacyParts;

    public RBMKPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_PANEL_BE.get(), pos, state);
        gauges = state.is(ModBlocks.RBMK_GAUGE.get()) ? new RadioGaugeState() : null;
        controls = state.is(ModBlocks.RBMK_LEVER.get()) ? new RadioControlState(true)
                : state.is(ModBlocks.RBMK_KEYPAD.get()) ? new RadioControlState(false) : null;
        readouts = state.is(ModBlocks.RBMK_INDICATOR.get()) ? new RadioReadoutState(RadioReadoutState.Kind.INDICATOR)
                : state.is(ModBlocks.RBMK_NUMITRON.get()) ? new RadioReadoutState(RadioReadoutState.Kind.NUMITRON)
                : state.is(ModBlocks.RBMK_GRAPH.get()) ? new RadioReadoutState(RadioReadoutState.Kind.GRAPH) : null;
    }

    public boolean isDisplay() { return getBlockState().is(ModBlocks.RBMK_DISPLAY.get()); }
    public @Nullable RadioGaugeState gauges() { return gauges; }
    public @Nullable RadioControlState controls() { return controls; }
    public @Nullable RadioReadoutState readouts() { return readouts; }

    public boolean configureReadout(int row, String channel, String label, String a, String b, String color, int flags) {
        if (!(level instanceof ServerLevel) || readouts == null || !readouts.configure(row, channel, label, a, b, color, flags))
            return false;
        setChanged();
        sync();
        return true;
    }

    public boolean operateRadioControl(int index) {
        if (!(level instanceof ServerLevel world) || controls == null || !controls.press(world, worldPosition, index)) return false;
        setChanged();
        sync();
        return true;
    }

    public boolean configureControl(int row, String channel, String label, String on, String off, String color, int flags) {
        if (!(level instanceof ServerLevel) || controls == null || !controls.configure(row, channel, label, on, off, color, flags))
            return false;
        setChanged();
        sync();
        return true;
    }
    public boolean configureGauge(int row, String channel, String label, String min, String max, String color, int flags) {
        if (!(level instanceof ServerLevel) || gauges == null || !gauges.configure(row, channel, label, min, max, color, flags))
            return false;
        setChanged();
        sync();
        return true;
    }
    public @Nullable BlockPos origin() { return origin; }
    public int rotation() { return rotation; }
    public int cell(int index) { return readout[index]; }
    public static int type(int sample) { return sample & 7; }
    public static int heat(int sample) { return (sample >>> 3) & 255; }
    public static int group(int sample) { return ((sample >>> 11) & 7) - 1; }
    public static int meter(int sample) { return (sample >>> 14) & 255; }
    public static boolean marked(int sample) { return (sample & (1 << 22)) != 0; }

    public boolean link(@Nullable BlockPos target) {
        if (level == null || level.isClientSide || !isDisplay() || target == null || !inRange(target)
                || !level.hasChunkAt(target) || !(level.getBlockEntity(target) instanceof RBMKColumnBlockEntity)) return false;
        origin = target.immutable();
        rescan();
        setChanged();
        sync();
        return true;
    }

    private boolean inRange(BlockPos center) {
        return getBlockPos().distSqr(center) <= MAX_LINK_DISTANCE * MAX_LINK_DISTANCE;
    }

    public void rotateMap() {
        if (level == null || level.isClientSide || !isDisplay()) return;
        rotation = (rotation + 1) % 4;
        rescan();
        setChanged();
        sync();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RBMKPanelBlockEntity panel) {
        if (panel.legacyParts) panel.removeLegacyColumnParts(level, pos);
        if (panel.gauges != null && level instanceof ServerLevel server && panel.gauges.read(server)) {
            panel.setChanged();
            panel.sync();
        }
        if (panel.controls != null && level instanceof ServerLevel server && panel.controls.tick(server, pos)) {
            panel.setChanged();
            panel.sync();
        }
        if (panel.readouts != null && level instanceof ServerLevel server && panel.readouts.read(server)) {
            panel.setChanged();
            panel.sync();
        }
        if (panel.isDisplay() && panel.origin != null && Math.floorMod(level.getGameTime() + pos.asLong(), 10) == 0
                && panel.rescan()) panel.sync();
    }

    private void removeLegacyColumnParts(Level world, BlockPos pos) {
        legacyParts = false;
        for (int y = 1; y <= 3; y++) {
            BlockPos upper = pos.above(y);
            BlockState state = world.getBlockState(upper);
            if (state.is(ModBlocks.RBMK_COLUMN_PART.get()) && state.getValue(RBMKColumnPartBlock.OFFSET) == y)
                world.removeBlock(upper, false);
        }
        setChanged();
    }

    private boolean rescan() {
        if (level == null || origin == null) return false;
        boolean changed = false;
        for (int i = 0; i < CELLS; i++) {
            int x = i % SIDE - 3, z = i / SIDE - 3;
            BlockPos pos = switch (rotation) {
                case 1 -> origin.offset(-z, 0, x);
                case 2 -> origin.offset(-x, 0, -z);
                case 3 -> origin.offset(z, 0, -x);
                default -> origin.offset(x, 0, z);
            };
            int sample = 0;
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof RBMKColumnBlockEntity column)
                sample = pack(column);
            if (readout[i] != sample) { changed = true; readout[i] = sample; }
        }
        return changed;
    }

    private static int pack(RBMKColumnBlockEntity column) {
        int type = BLANK, group = -1, meter = 0;
        if (column instanceof RBMKControlBlockEntity rod) {
            type = rod instanceof RBMKControlAutoBlockEntity ? AUTOMATIC : MANUAL;
            group = Mth.clamp(rod.color, -1, 4);
            meter = normalized(rod.level);
        } else if (column instanceof RBMKRodBlockEntity rod) {
            type = FUEL;
            var fuel = rod.fuelSlot;
            if (fuel.getItem() instanceof RBMKRodItem) meter = normalized(RBMKRodItem.getEnrichment(fuel));
        }
        return type | (normalized(column.heat / column.maxHeat()) << 3) | ((group + 1) << 11)
                | (meter << 14) | (column.craneIndicator > 0 ? 1 << 22 : 0);
    }

    private static int normalized(double value) {
        return Double.isFinite(value) ? (int) Math.round(Mth.clamp(value, 0, 1) * 255) : 0;
    }

    private void sync() { level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("panelVersion", legacyParts ? 0 : VERSION);
        if (legacyParts) tag.putDouble("displayValue", 0);
        if (origin != null) tag.putLong("displayOrigin", origin.asLong());
        tag.putByte("mapRotation", (byte) rotation);
        if (gauges != null) tag.put("radioDials", gauges.save());
        if (controls != null) tag.put("radioControls", controls.save(false));
        if (readouts != null) tag.put("radioReadouts", readouts.save());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        legacyParts = tag.getInt("panelVersion") == 0 && tag.contains("displayValue");
        BlockPos saved = tag.contains("displayOrigin", Tag.TAG_LONG) ? BlockPos.of(tag.getLong("displayOrigin")) : null;
        origin = saved != null && inRange(saved) ? saved : null;
        rotation = Mth.clamp(tag.getByte("mapRotation"), 0, 3);
        Arrays.fill(readout, 0);
        if (gauges != null) gauges.load(tag.getCompound("radioDials"));
        if (controls != null) controls.load(tag.getCompound("radioControls"));
        if (readouts != null) readouts.load(tag.getCompound("radioReadouts"));
    }

    @Override public CompoundTag getUpdateTag() {
        var tag = new CompoundTag();
        if (origin != null) tag.putLong("displayOrigin", origin.asLong());
        tag.putByte("mapRotation", (byte) rotation);
        tag.putIntArray("displayReadout", readout);
        if (gauges != null) tag.put("radioDials", gauges.save());
        if (controls != null) tag.put("radioControls", controls.save(true));
        if (readouts != null) tag.put("radioReadouts", readouts.save());
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        origin = tag.contains("displayOrigin", Tag.TAG_LONG) ? BlockPos.of(tag.getLong("displayOrigin")) : null;
        rotation = Mth.clamp(tag.getByte("mapRotation"), 0, 3);
        int[] data = tag.getIntArray("displayReadout");
        if (data.length == CELLS) System.arraycopy(data, 0, readout, 0, CELLS);
        else Arrays.fill(readout, 0);
        if (gauges != null) gauges.load(tag.getCompound("radioDials"));
        if (controls != null) controls.load(tag.getCompound("radioControls"));
        if (readouts != null) readouts.load(tag.getCompound("radioReadouts"));
    }

    @Override public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
