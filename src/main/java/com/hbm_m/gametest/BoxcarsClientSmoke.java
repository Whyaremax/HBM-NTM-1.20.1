package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.inventory.gui.GUIBoxcars;
import com.hbm_m.inventory.menu.BoxcarsMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.util.concurrent.atomic.AtomicInteger;

final class BoxcarsClientSmoke {
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static int phase, ticks, entered;
    private static String capture;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || capture == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), text -> IMAGES.incrementAndGet());
            capture = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 7) return true;
        if (++ticks > 300) throw new AssertionError("Book of Boxcars client timed out at " + phase + ", entered=" + entered);
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        var book = ModItems.BOOK_OF_.get();
        var electronium = ModItems.getIngot(ModIngots.ELECTRONIUM).get();
        var dineutronium = ModItems.getIngot(ModIngots.DINEUTRONIUM).get();
        var pellets = ModItems.PELLET_CHARGED.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            client.player.getInventory().selected = 0;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.closeContainer();
                player.getInventory().clearContent();
                player.getInventory().selected = 0;
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(book));
                for (int i = 0; i < 4; i++) player.getInventory().setItem(9 + i, new ItemStack(i < 2 ? pellets : dineutronium));
                player.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 1 && client.player.getMainHandItem().is(book)) {
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
            phase++;
        } else if (phase == 2 && client.screen instanceof GUIBoxcars screen) {
            var menu = screen.getMenu();
            if (entered < 4) {
                var expected = entered < 2 ? pellets : dineutronium;
                if (!menu.getSlot(5 + entered).getItem().is(expected) || !menu.getCarried().isEmpty()) return false;
                click(client, menu, 5 + entered, ClickType.PICKUP);
                click(client, menu, 1 + entered, ClickType.PICKUP);
                entered++;
            } else if (menu.getSlot(0).getItem().is(electronium)) {
                capture = "hbm-boxcars-menu.png";
                phase++;
            }
        } else if (phase == 3 && IMAGES.get() == 1 && client.screen instanceof GUIBoxcars screen) {
            click(client, screen.getMenu(), 0, ClickType.QUICK_MOVE);
            phase++;
        } else if (phase == 4 && client.screen instanceof GUIBoxcars screen
                && client.player.getInventory().countItem(electronium) == 1 && screen.getMenu().getSlot(0).getItem().isEmpty()) {
            for (int i = 1; i <= 4; i++) if (!screen.getMenu().getSlot(i).getItem().isEmpty()) return false;
            if (jei && !HbmJeiPlugin.openBoxcarsClientSmoke()) return false;
            phase++;
        } else if (phase == 5) {
            if (jei && client.screen instanceof GUIBoxcars) return false;
            if (jei) capture = "hbm-boxcars-jei.png";
            phase++;
        } else if (phase == 6 && IMAGES.get() == (jei ? 2 : 1)) {
            client.player.closeContainer();
            client.setScreen(null);
            MainRegistry.LOGGER.info("HBM_BOXCARS_CLIENT_PASS rightClick=true slotSync=true crafted=true jei={}", jei);
            phase++;
        }
        return phase == 7;
    }

    private static void click(Minecraft client, BoxcarsMenu menu, int slot, ClickType type) {
        client.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, type, client.player);
    }
}
