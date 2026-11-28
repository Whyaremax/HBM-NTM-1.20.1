package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.protection.EuphemiumArmorItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class EuphemiumArmorClientSmoke {
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static String capture;
    private static int phase, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || capture == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), text -> IMAGES.incrementAndGet());
            capture = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 4) return true;
        if (++ticks > 200) throw new AssertionError("Euphemium armor client timed out at phase " + phase);
        if (phase == 0) {
            for (int i = 1; i <= 2; i++) if (client.getResourceManager()
                    .getResource(RefStrings.resourceLocation("textures/models/armor/euphemium_layer_" + i + ".png")).isEmpty())
                throw new AssertionError("Missing original Euphemium armor layer " + i);
            var uuid = client.player.getUUID();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                player.closeContainer();
                for (int i = 0; i < 4; i++) player.setItemSlot(EuphemiumArmorGameTests.SLOTS[i], new ItemStack(EuphemiumArmorGameTests.pieces().get(i)));
                player.getFoodData().setFoodLevel(5);
                player.getFoodData().setSaturation(0);
                player.inventoryMenu.broadcastChanges();
            });
            phase = 1;
        } else if (phase == 1 && EuphemiumArmorItem.wearsSet(client.player) && client.player.getFoodData().getFoodLevel() == 20
                && client.player.hasEffect(MobEffects.FIRE_RESISTANCE)) {
            client.setScreen(new InventoryScreen(client.player));
            capture = "hbm-euphemium-armor.png";
            phase = 2;
        } else if (phase == 2 && IMAGES.get() == 1) {
            if (ModList.get().isLoaded("jei")) {
                if (!HbmJeiPlugin.openEuphemiumArmorClientSmoke()) return false;
                capture = "hbm-euphemium-armor-jei.png";
            }
            phase = 3;
        } else if (phase == 3 && IMAGES.get() == (ModList.get().isLoaded("jei") ? 2 : 1)) {
            client.setScreen(null);
            MainRegistry.LOGGER.info("HBM_EUPHEMIUM_CLIENT_PASS fourWornPieces=true legacyTextures=true foodAndEffectsSynced=true craftingJei={}", ModList.get().isLoaded("jei"));
            phase = 4;
            return true;
        }
        return false;
    }
}
