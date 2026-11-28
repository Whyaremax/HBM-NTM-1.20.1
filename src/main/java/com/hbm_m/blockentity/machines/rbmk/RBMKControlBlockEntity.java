package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.handler.rbmk.RBMKDials;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler.RBMKType;
import com.hbm_m.inventory.menu.RBMKControlMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class RBMKControlBlockEntity extends RBMKColumnBlockEntity implements MenuProvider {

    public double level       = 0.0;
    public double targetLevel = 0.0;
    public double lastLevel   = 0.0;
    public static final double SPEED = 0.00277;

    /** Color group for console control (-1 = ungrouped, 0-4 = groups). */
    public short color = -1;

    protected RBMKControlBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override public boolean   isLidRemovable()  { return false; }
    @Override public RBMKType  getRBMKType()      { return RBMKType.CONTROL_ROD; }
    @Override public ColumnType getConsoleType()  { return ColumnType.CONTROL; }

    public double getMult() { return level; }

    public void setTarget(double target) {
        if (!Double.isFinite(target)) return;
        this.targetLevel = Math.max(0, Math.min(1, target));
        setChanged();
    }

    protected void moveLevelToTarget(Level level) {
        if (hasControlSignal()) {
            this.level = targetLevel = 0;
            setChanged();
            return;
        }
        double speed = SPEED * RBMKDials.getControlSpeed(level);
        if (this.level < targetLevel)      this.level = Math.min(this.level + speed, targetLevel);
        else if (this.level > targetLevel) this.level = Math.max(this.level - speed, targetLevel);
        if (this.level != lastLevel) setChanged();
    }

    /** Emergency probes must never turn a control tick into a neighboring chunk load. */
    protected boolean hasControlSignal() {
        return hasControlSignalAt(0) || hasControlSignalAt(3);
    }

    protected final boolean hasControlSignalAt(int height) {
        if (getLevel() == null) return false;
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = worldPosition.above(height).relative(direction);
            if (getLevel().hasChunkAt(neighbor) && getLevel().getSignal(neighbor, direction) > 0) return true;
        }
        return false;
    }

    public void setColorGroup(int group) {
        if (group < -1 || group > 4 || color == group) return;
        color = (short) group;
        setChanged();
        if (getLevel() != null && !getLevel().isClientSide)
            getLevel().sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new RBMKControlMenu(id, inv, this); }

    @Override
    public CompoundTag getNBTForConsole() {
        CompoundTag d = new CompoundTag();
        d.putDouble("level", level);
        d.putShort("color", color);
        return d;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("level", level);
        tag.putDouble("targetLevel", targetLevel);
        tag.putShort("color", color);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        level       = tag.getDouble("level");
        targetLevel = tag.getDouble("targetLevel");
        short savedColor = tag.contains("color") ? tag.getShort("color") : -1;
        color = savedColor >= 0 && savedColor < 5 ? savedColor : -1;
    }
}
