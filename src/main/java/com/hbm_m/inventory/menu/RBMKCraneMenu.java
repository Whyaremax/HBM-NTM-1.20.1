package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity.Target;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

/** Slotless; vanilla menu-button packets carry only an action, never a world position. */
public final class RBMKCraneMenu extends AbstractContainerMenu {
    public static final int HOIST = 225, UP = 226, DOWN = 227, LEFT = 228, RIGHT = 229;
    private final RBMKCraneConsoleBlockEntity crane;
    private Target shownTarget = Target.UNLINKED;

    public RBMKCraneMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, getCrane(inv, buf));
    }
    public RBMKCraneMenu(int id, RBMKCraneConsoleBlockEntity crane) {
        super(ModMenuTypes.RBMK_CRANE_MENU.get(), id);
        this.crane = crane;
        addDataSlot(new DataSlot() {
            @Override public int get() { return crane.getLevel() != null && !crane.getLevel().isClientSide ? crane.target().ordinal() : shownTarget.ordinal(); }
            @Override public void set(int value) {
                var statuses = Target.values();
                shownTarget = value >= 0 && value < statuses.length ? statuses[value] : Target.UNLINKED;
            }
        });
    }
    private static RBMKCraneConsoleBlockEntity getCrane(Inventory inv, FriendlyByteBuf buf) {
        var pos = buf.readBlockPos();
        if (inv.player.level().getBlockEntity(pos) instanceof RBMKCraneConsoleBlockEntity crane) return crane;
        throw new IllegalStateException("Missing RBMK crane console at " + pos);
    }
    public RBMKCraneConsoleBlockEntity crane() { return crane; }
    public Target target() { return shownTarget; }

    @Override public boolean clickMenuButton(Player player, int action) {
        if (!stillValid(player) || player.level().isClientSide) return false;
        // 1.20.1 reads the button ID as a signed byte. The 225 cells and
        // five controls fit in its unsigned representation.
        if (action < Byte.MIN_VALUE || action > 0xff) return false;
        return switch (action & 0xff) {
            case HOIST -> crane.requestStroke();
            case UP -> crane.requestStep(0, -1);
            case DOWN -> crane.requestStep(0, 1);
            case LEFT -> crane.requestStep(-1, 0);
            case RIGHT -> crane.requestStep(1, 0);
            default -> crane.requestTravel(action & 0xff);
        };
    }
    @Override public boolean stillValid(Player player) {
        var level = player.level();
        var pos = crane.getBlockPos();
        return !player.isSpectator() && !crane.isRemoved() && crane.getLevel() == level && level.hasChunkAt(pos)
                && player.distanceToSqr(pos.getCenter()) <= 64 && level.getBlockEntity(pos) == crane;
    }
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
