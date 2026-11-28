package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.rbmk.RBMKControlBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class RBMKControlMenu extends AbstractContainerMenu {
    public static final int FIRST_PRESET = 20, FIRST_COLOR = 30, CLEAR_COLOR = 35;

    private final RBMKControlBlockEntity blockEntity;

    public RBMKControlMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, getBlockEntity(inv, buf));
    }

    public RBMKControlMenu(int id, Inventory inv, RBMKControlBlockEntity be) {
        super(ModMenuTypes.RBMK_CONTROL_MENU.get(), id);
        this.blockEntity = be;

    }

    private static RBMKControlBlockEntity getBlockEntity(Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        if (be instanceof RBMKControlBlockEntity c) return c;
        throw new IllegalStateException("No RBMKControlBlockEntity at " + pos);
    }

    public RBMKControlBlockEntity getBlockEntity() { return blockEntity; }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!stillValid(player) || player.level().isClientSide) return false;
        if (blockEntity instanceof RBMKControlAutoBlockEntity automatic) return automatic.handleSettingButton(id);
        if (id >= FIRST_PRESET && id < FIRST_PRESET + 5) blockEntity.setTarget((id - FIRST_PRESET) * 0.25);
        else if (id >= FIRST_COLOR && id < CLEAR_COLOR) blockEntity.setColorGroup(id - FIRST_COLOR);
        else if (id == CLEAR_COLOR) blockEntity.setColorGroup(-1);
        else if (id >= 0 && id <= 2) blockEntity.setTarget(id * 0.5);
        else return false;
        return true;
    }

    public boolean applyCurve(Player player, int curve, int coldRod, int hotRod, int coldHeat, int hotHeat) {
        if (player.level().isClientSide || player.containerMenu != this || !stillValid(player)
                || !(blockEntity instanceof RBMKControlAutoBlockEntity automatic)) return false;
        var functions = RBMKControlAutoBlockEntity.RBMKFunction.values();
        return curve >= 0 && curve < functions.length && automatic.configure(functions[curve], coldRod, hotRod, coldHeat, hotHeat);
    }

    @Override
    public boolean stillValid(Player player) {
        return !player.isSpectator() && !blockEntity.isRemoved() && blockEntity.getLevel() == player.level()
            && player.distanceToSqr(blockEntity.getBlockPos().getCenter()) <= 64
            && player.level().hasChunkAt(blockEntity.getBlockPos())
            && player.level().getBlockEntity(blockEntity.getBlockPos()) == blockEntity;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
