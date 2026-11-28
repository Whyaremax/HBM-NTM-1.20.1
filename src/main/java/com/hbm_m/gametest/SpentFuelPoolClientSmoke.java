package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.SpentFuelPoolBlockEntity;
import com.hbm_m.inventory.gui.GUISpentFuelPool;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKFuelCycle;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.main.MainRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.concurrent.atomic.AtomicBoolean;

final class SpentFuelPoolClientSmoke {
    private static int phase, ticks;
    private static BlockPos drum;
    private static volatile boolean capture;
    private static final AtomicBoolean screenshot = new AtomicBoolean();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !capture) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, "hbm-spent-fuel-pool.png", client.getMainRenderTarget(),
                    result -> screenshot.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 5) return true;
        if (++ticks > 300) throw new AssertionError("Spent Fuel Pool client did not finish at phase " + phase);
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        if (phase == 0) {
            drum = client.player.blockPosition().east(2).south(2).atY(163);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                player.closeContainer();
                // Taking a DRX rod emits inventory dose immediately. Keep this
                // GUI transport fixture in creative until the next fixture has
                // cleared both the rod and carried dose.
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                for (var cell : BlockPos.betweenClosed(drum.offset(-2, -1, -2), drum.offset(2, -1, 2))) {
                    level.setBlockAndUpdate(cell, Blocks.STONE.defaultBlockState());
                }
                for (var cell : BlockPos.betweenClosed(drum.offset(-2, 0, -2), drum.offset(2, 2, 2))) {
                    level.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
                }
                level.setBlockAndUpdate(drum, ModBlocks.MACHINE_WASTE_DRUM.get().defaultBlockState());
                var sample = RBMKFuelCycle.fresh(RBMKFuelCycle.Kind.DRX);
                RBMKRodItem.setCoreHeat(sample, 50.04);
                RBMKRodItem.setHullHeat(sample, 50.04);
                ((SpentFuelPoolBlockEntity) level.getBlockEntity(drum)).inventory().insertItem(0, sample, false);
                player.teleportTo(level, drum.getX() + .5, drum.getY(), drum.getZ() - 1.5, 0, 20);
            });
            phase++;
        } else if (phase == 1 && client.level.getBlockState(drum).is(ModBlocks.MACHINE_WASTE_DRUM.get())
                && client.player.distanceToSqr(Vec3.atCenterOf(drum)) < 10) {
            client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(drum).add(0, 0, -.5), Direction.NORTH, drum, false));
            phase++;
        } else if (phase == 2 && client.screen instanceof GUISpentFuelPool screen
                && screen.getMenu().getSlot(0).getItem().is(ModItems.RBMK_FUEL_DRX.get())) {
            if (screen.getMenu().waterSides() != 0 || screen.getMenu().getSlot(0).mayPickup(client.player)) {
                throw new AssertionError("Dry spent-fuel pool preview does not lock a hot rod");
            }
            server.execute(() -> server.getPlayerList().getPlayer(uuid).serverLevel()
                    .setBlockAndUpdate(drum.east(), Blocks.WATER.defaultBlockState()));
            phase++;
        } else if (phase == 3 && client.screen instanceof GUISpentFuelPool screen
                && screen.getMenu().waterSides() > 0 && screen.getMenu().getSlot(0).mayPickup(client.player)) {
            capture = true;
            phase++;
        } else if (phase == 4 && screenshot.get() && client.screen instanceof GUISpentFuelPool screen) {
            if (screen.getMenu().getSlot(0).hasItem()) {
                client.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, 0, 0, ClickType.QUICK_MOVE, client.player);
            } else if (client.player.getInventory().countItem(ModItems.RBMK_FUEL_DRX.get()) == 1) {
                client.player.closeContainer();
                MainRegistry.LOGGER.info("HBM_SPENT_FUEL_POOL_CLIENT_PASS opened=true dryLocked=true wetSynced=true recovered=true");
                phase++;
            }
        }
        return phase == 5;
    }
}
