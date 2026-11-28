package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class FireProximityClientSmoke {
    private static final AtomicBoolean SAVED = new AtomicBoolean();
    private static boolean capture;
    private static int phase, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !capture) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, "hbm-fire-proximity-armor.png", client.getMainRenderTarget(), text -> SAVED.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 3) return true;
        if (++ticks > 200) throw new AssertionError("Fire Proximity client timed out at phase " + phase);
        var pieces = FireProximityGameTests.pieces();
        var slots = FireProximityGameTests.SLOTS;
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyFireProximityRecipes()) return false;
            for (int layer = 1; layer <= 2; layer++) {
                if (client.getResourceManager().getResource(RefStrings.resourceLocation(
                        "textures/models/armor/asbestos_layer_" + layer + ".png")).isEmpty())
                    throw new AssertionError("Missing original Fire Proximity worn layer " + layer);
            }
            var uuid = client.player.getUUID();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                for (int i = 0; i < slots.length; i++) player.setItemSlot(slots[i], new ItemStack(pieces.get(i)));
                player.inventoryMenu.broadcastChanges();
            });
            phase = 1;
        } else if (phase == 1) {
            for (int i = 0; i < slots.length; i++) if (!client.player.getItemBySlot(slots[i]).is(pieces.get(i))) return false;
            client.setScreen(new InventoryScreen(client.player));
            capture = true;
            phase = 2;
        } else if (phase == 2 && SAVED.get()) {
            client.setScreen(null);
            MainRegistry.LOGGER.info("HBM_FIRE_PROXIMITY_CLIENT_PASS fourWornPieces=true legacyLayers=true jei={}", jei);
            phase = 3;
            return true;
        }
        return false;
    }
}
