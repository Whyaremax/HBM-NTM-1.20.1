package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.model.RespiratorModels;
import com.hbm_m.client.overlay.AshHazeOverlay;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorItem.Style;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class AshGogglesClientSmoke {
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static String capture;
    private static int phase, ticks, initialRenders;
    private static BlockPos ash;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || capture == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), text -> IMAGES.incrementAndGet());
            capture = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 6) return true;
        if (++ticks > 280) throw new AssertionError("Ash Goggles client timed out at " + phase + ", haze=" + AshHazeOverlay.smokeOpacity);
        var id = client.player.getUUID();
        var server = client.getSingleplayerServer();
        var worn = client.player.getItemBySlot(EquipmentSlot.HEAD);
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyAshGogglesRecipes()) return false;
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.setScreen(null);
            ash = client.player.blockPosition().offset(0, 0, 32).atY(163);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                var level = player.serverLevel();
                player.closeContainer();
                for (var pos : BlockPos.betweenClosed(ash.offset(-2, -1, -2), ash.offset(2, -1, 2))) {
                    level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(pos, ModBlocks.ASH_DIGAMMA.get().defaultBlockState());
                }
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0;
                player.teleportTo(level, ash.getX() + .5, ash.getY(), ash.getZ() + .5, 0, 30);
                player.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 1 && worn.isEmpty() && AshHazeOverlay.smokeOpacity >= .94F) {
            capture = "hbm-ash-goggles-bare.png";
            phase++;
        } else if (phase == 2 && IMAGES.get() == 1) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.GOGGLES.get()));
                player.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 3 && worn.is(ModItems.GOGGLES.get()) && AshHazeOverlay.smokeOpacity == .75F) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.ASHGLASSES.get()));
                player.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 4 && worn.is(ModItems.ASHGLASSES.get()) && AshHazeOverlay.smokeOpacity == .25F) {
            capture = "hbm-ash-goggles-filtered.png";
            phase++;
        } else if (phase == 5 && IMAGES.get() >= 2) {
            if (IMAGES.get() == 2 && !(client.screen instanceof InventoryScreen)) {
                initialRenders = RespiratorModels.smokeRenders;
                client.setScreen(new InventoryScreen(client.player));
                capture = "hbm-ash-goggles-worn.png";
                return false;
            }
            if (IMAGES.get() != 3 || RespiratorModels.smokeRenders <= initialRenders
                    || RespiratorModels.smokeStyle != Style.ASH_GOGGLES) return false;
            client.setScreen(null);
            MainRegistry.LOGGER.info("HBM_ASH_GOGGLES_CLIENT_PASS localHaze=true caps=.95/.75/.25 wornModel=true jei={}", jei);
            phase++;
            return true;
        }
        return false;
    }
}
