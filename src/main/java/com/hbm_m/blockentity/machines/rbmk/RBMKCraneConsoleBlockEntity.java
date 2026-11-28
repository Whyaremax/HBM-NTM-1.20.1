package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.block.machines.rbmk.RBMKCraneConsoleBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.RBMKCraneMenu;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Server owns the single cargo slot and commits exactly one transfer at the bottom of a stroke. */
public class RBMKCraneConsoleBlockEntity extends RBMKColumnBlockEntity implements MenuProvider {
    public static final int RADIUS = 7, SIZE = 2 * RADIUS + 1, CELLS = SIZE * SIZE;
    public static final int HOME = cell(0, 0), STROKE_TICKS = 25, TRAVEL_TICKS = 20;
    public static final int LINK_RANGE = 48;
    public static final double HANDLING_LIMIT = 200;

    public enum Stage { IDLE, TRAVEL, LOWER, RAISE }
    public enum Target { UNLINKED, UNLOADED, NOT_COLUMN, LID_CLOSED, OBSTRUCTED, TOO_HOT, EMPTY, REJECTED, PICK_UP, DEPOSIT }

    private BlockPos center;
    private int cell = HOME, destination = HOME, elapsed;
    private Stage stage = Stage.IDLE;
    private ItemStack cargo = ItemStack.EMPTY;
    // Presentation only: clients never receive the actual transferable stack.
    private boolean displayCargo;
    private double displayHeat, displayEnrichment;
    private int visualTick;
    public RBMKCraneConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_CRANE_CONSOLE_BE.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, RBMKCraneConsoleBlockEntity be) {
        if (be.stage == Stage.IDLE) return;
        if (level.isClientSide) { be.visualTick = Math.min(be.duration(), be.visualTick + 1); return; }
        be.elapsed++;
        be.setChanged();
        if (be.elapsed < be.duration()) return;
        switch (be.stage) {
            case TRAVEL -> { be.cell = be.destination; be.transition(Stage.IDLE); }
            case LOWER -> { be.completeTransfer(); be.transition(Stage.RAISE); }
            case RAISE -> be.transition(Stage.IDLE);
            default -> {}
        }
    }

    public boolean link(BlockPos next) {
        if (!serverSide() || stage != Stage.IDLE || !cargo.isEmpty() || !linkInRange(next)
                || !level.hasChunkAt(next) || !(level.getBlockEntity(next) instanceof RBMKColumnBlockEntity column)
                || column instanceof RBMKCraneConsoleBlockEntity) return false;
        if (!next.equals(center)) {
            center = next.immutable();
            cell = destination = HOME;
            changed();
        }
        return true;
    }

    public boolean requestTravel(int target) {
        if (!serverSide() || center == null || stage != Stage.IDLE || !validCell(target) || target == cell
                || !level.hasChunkAt(position(target))) return false;
        destination = target;
        transition(Stage.TRAVEL);
        return true;
    }

    public boolean requestStep(int dx, int dz) {
        if (Math.abs(dx) + Math.abs(dz) != 1) return false;
        int x = x(cell) + dx, z = z(cell) + dz;
        return Math.abs(x) <= RADIUS && Math.abs(z) <= RADIUS && requestTravel(cell(x, z));
    }

    public boolean requestStroke() {
        if (!serverSide() || stage != Stage.IDLE || !transferable(target())) return false;
        transition(Stage.LOWER);
        return true;
    }

    private void completeTransfer() {
        // Recheck live occupancy, lid, temperature and type on the same server tick
        // as the move. No reservation or copied ghost inventory survives the stroke.
        var column = targetColumn();
        var action = inspect(column);
        if (!transferable(action) || !(column instanceof IRBMKLoadable port)) return;
        if (action == Target.PICK_UP) {
            var moved = port.provideNext().copy();
            port.unload();
            cargo = moved;
        } else {
            port.load(cargo);
            cargo = ItemStack.EMPTY;
        }
    }

    public Target target() { return inspect(targetColumn()); }
    private Target inspect(RBMKColumnBlockEntity column) {
        if (center == null || level == null) return Target.UNLINKED;
        if (column == null && !level.hasChunkAt(position(cell))) return Target.UNLOADED;
        if (!(column instanceof IRBMKLoadable port)) return Target.NOT_COLUMN;
        if (column.hasLid()) return Target.LID_CLOSED;
        for (int y = 4; y <= 8; y++) {
            BlockPos above = column.getBlockPos().above(y);
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) return Target.OBSTRUCTED;
        }
        var rod = cargo.isEmpty() ? port.provideNext() : cargo;
        if (rod.isEmpty()) return Target.EMPTY;
        if (!(rod.getItem() instanceof RBMKRodItem) || rod.getCount() != 1) return Target.REJECTED;
        double hull = RBMKRodItem.getHullHeat(rod), core = RBMKRodItem.getCoreHeat(rod);
        if (!Double.isFinite(hull) || !Double.isFinite(core) || Math.max(hull, core) > HANDLING_LIMIT) return Target.TOO_HOT;
        if (cargo.isEmpty()) return port.canUnload() ? Target.PICK_UP : Target.EMPTY;
        return port.canLoad(cargo) ? Target.DEPOSIT : Target.REJECTED;
    }

    private RBMKColumnBlockEntity targetColumn() {
        if (center == null || level == null) return null;
        BlockPos target = position(cell);
        if (!level.hasChunkAt(target)) return null;
        return level.getBlockEntity(target) instanceof RBMKColumnBlockEntity column && !column.isRemoved() ? column : null;
    }
    public static boolean transferable(Target target) { return target == Target.PICK_UP || target == Target.DEPOSIT; }
    public BlockPos position(int i) {
        if (center == null) return worldPosition;
        return center.offset(MultiblockStructureHelper.rotate(new BlockPos(x(i), 0, z(i)),
                getBlockState().getValue(RBMKCraneConsoleBlock.FACING)));
    }

    private boolean linkInRange(BlockPos next) {
        return Math.abs((long) next.getY() - worldPosition.getY()) <= 8
                && next.distSqr(worldPosition) <= LINK_RANGE * LINK_RANGE;
    }
    private boolean serverSide() { return level != null && !level.isClientSide && !isRemoved(); }
    private void transition(Stage next) { stage = next; elapsed = 0; changed(); }
    private void changed() {
        setChanged();
        if (serverSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }
    private int duration() {
        return switch (stage) {
            case TRAVEL -> TRAVEL_TICKS * Math.max(Math.abs(x(destination) - x(cell)), Math.abs(z(destination) - z(cell)));
            case LOWER, RAISE -> STROKE_TICKS;
            case IDLE -> 0;
        };
    }

    public ItemStack releaseCargo() {
        if (!serverSide()) return ItemStack.EMPTY;
        ItemStack released = cargo;
        cargo = ItemStack.EMPTY;
        setChanged();
        return released;
    }
    public static int cell(int x, int z) { return (z + RADIUS) * SIZE + x + RADIUS; }
    public static int x(int cell) { return cell % SIZE - RADIUS; }
    public static int z(int cell) { return cell / SIZE - RADIUS; }
    private static boolean validCell(int cell) { return cell >= 0 && cell < CELLS; }
    public BlockPos center() { return center; }
    public Stage stage() { return stage; }
    public int cell() { return cell; }
    public int destination() { return destination; }
    public boolean hasCargo() { return level != null && level.isClientSide ? displayCargo : !cargo.isEmpty(); }
    public ItemStack cargoSnapshot() { return cargo.copy(); }
    public double displayHeat() { return displayHeat; }
    public double displayEnrichment() { return displayEnrichment; }
    private float fraction(float partial) { return duration() == 0 ? 0 : Mth.clamp((visualTick - 1 + partial) / duration(), 0, 1); }
    public float visualX(float partial) { return stage == Stage.TRAVEL ? Mth.lerp(fraction(partial), x(cell), x(destination)) : x(cell); }
    public float visualZ(float partial) { return stage == Stage.TRAVEL ? Mth.lerp(fraction(partial), z(cell), z(destination)) : z(cell); }
    public float hoist(float partial) {
        return stage == Stage.LOWER ? fraction(partial) : stage == Stage.RAISE ? 1 - fraction(partial) : 0;
    }
    @Override public boolean isLidRemovable() { return false; }
    @Override public ColumnType getConsoleType() { return ColumnType.BLANK; }
    @Override public Component getDisplayName() { return Component.translatable("block.hbm_m.rbmk_crane_console"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new RBMKCraneMenu(id, this); }

    @Override public AABB getRenderBoundingBox() {
        AABB console = new AABB(worldPosition).inflate(2, 0, 2).expandTowards(0, 1, 0);
        return center == null ? console : console.minmax(new AABB(center).inflate(8, 0, 8).expandTowards(0, 11, 0));
    }

    private CompoundTag writeControls() {
        var tag = new CompoundTag();
        tag.putInt("version", 1);
        if (center != null) tag.putLong("center", center.asLong());
        tag.putInt("cell", cell);
        tag.putInt("destination", destination);
        tag.putString("stage", stage.name());
        tag.putInt("elapsed", elapsed);
        return tag;
    }
    private void readControls(CompoundTag tag) {
        center = tag.getInt("version") == 1 && tag.contains("center", Tag.TAG_LONG) ? BlockPos.of(tag.getLong("center")) : null;
        if (center != null && !linkInRange(center)) center = null;
        cell = validCell(tag.getInt("cell")) && tag.contains("cell", Tag.TAG_INT) ? tag.getInt("cell") : HOME;
        destination = validCell(tag.getInt("destination")) && tag.contains("destination", Tag.TAG_INT) ? tag.getInt("destination") : cell;
        try { stage = Stage.valueOf(tag.getString("stage")); } catch (IllegalArgumentException bad) { stage = Stage.IDLE; }
        if (center == null || duration() == 0) stage = Stage.IDLE;
        elapsed = Mth.clamp(tag.getInt("elapsed"), 0, Math.max(0, duration() - 1));
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("crane", writeControls());
        if (!cargo.isEmpty()) tag.put("cargo", cargo.save(new CompoundTag()));
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        readControls(tag.getCompound("crane"));
        cargo = tag.contains("cargo", Tag.TAG_COMPOUND) ? ItemStack.of(tag.getCompound("cargo")) : ItemStack.EMPTY;
    }
    @Override public CompoundTag getUpdateTag() {
        var tag = writeControls();
        tag.putBoolean("loaded", !cargo.isEmpty());
        if (cargo.getItem() instanceof RBMKRodItem) {
            tag.putDouble("hull", RBMKRodItem.getHullHeat(cargo));
            tag.putDouble("remaining", RBMKRodItem.getEnrichment(cargo));
        }
        return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag) {
        readControls(tag);
        visualTick = elapsed;
        displayCargo = tag.getBoolean("loaded");
        displayHeat = Double.isFinite(tag.getDouble("hull")) ? Math.max(0, tag.getDouble("hull")) : 0;
        displayEnrichment = Double.isFinite(tag.getDouble("remaining")) ? Mth.clamp(tag.getDouble("remaining"), 0, 1) : 0;
    }
    @Override public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }
}

