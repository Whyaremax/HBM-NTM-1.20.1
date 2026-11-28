package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ArmorTooltipHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

final class StandaloneArmorClientSmoke {
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static final String[] SCENES = {"ballistic-jacket", "ballistic-jacket-drift", "steel-armor"};
    private static String pending;
    private static int phase, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || pending == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, pending, client.getMainRenderTarget(), result -> IMAGES.incrementAndGet());
            pending = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 10) return true;
        if (++ticks > 500) throw new AssertionError("Standalone armor client timed out at phase=" + phase);
        var kits = StandaloneArmorGameTests.sets();
        var pieces = StandaloneArmorGameTests.standalone();
        var player = client.player;
        var uuid = player.getUUID();
        var server = client.getSingleplayerServer();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && (!HbmJeiPlugin.verifyArmorRecipes(pieces, "armor")
                    || !HbmJeiPlugin.verifyArmorRecipes(kits.stream().flatMap(List::stream).toList(), "crafting"))) return false;
            for (var asset : new String[]{"jackt_layer_1", "jackt2_layer_1", "zirconium_layer_2", "steel_layer_1"}) {
                if (client.getResourceManager().getResource(RefStrings.resourceLocation("textures/models/armor/" + asset + ".png")).isEmpty())
                    throw new AssertionError("Missing worn armor texture: " + asset);
            }
            player.getInventory().selected = 0;
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                sp.removeAllEffects();
                sp.getInventory().clearContent();
                sp.getInventory().selected = 0;
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(pieces.get(2)));
                sp.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 1 && player.getMainHandItem().is(pieces.get(2))) {
            client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            phase++;
        } else if (phase == 2 && player.getItemBySlot(EquipmentSlot.LEGS).is(pieces.get(2))) {
            setHand(server, uuid, new ItemStack(pieces.get(0)));
            phase++;
        } else if (phase == 3 && player.getMainHandItem().is(pieces.get(0))) {
            client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            phase++;
        } else if (phase == 4 && player.getItemBySlot(EquipmentSlot.CHEST).is(pieces.get(0))) {
            capture(client, 0);
            phase++;
        } else if (phase == 5 && IMAGES.get() == 1) {
            client.setScreen(null);
            setHand(server, uuid, new ItemStack(pieces.get(1)));
            phase++;
        } else if (phase == 6 && player.getMainHandItem().is(pieces.get(1))) {
            client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            phase++;
        } else if (phase == 7 && player.getItemBySlot(EquipmentSlot.CHEST).is(pieces.get(1))
                && player.getMainHandItem().is(pieces.get(0)) && player.getItemBySlot(EquipmentSlot.LEGS).is(pieces.get(2))) {
            capture(client, 1);
            phase++;
        } else if (phase == 8 && IMAGES.get() == 2) {
            client.setScreen(null);
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                LegacyMetalPpeGameTests.wear(sp, kits.get(0));
                sp.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 9 && player.getItemBySlot(EquipmentSlot.CHEST).is(kits.get(0).get(1))) {
            for (int i = 0; i < 4; i++) if (!player.getItemBySlot(LegacyMetalPpeGameTests.SLOTS[i]).is(kits.get(0).get(i))) return false;
            if (ArmorTooltipHandler.getContextualHelpTooltip(player.getItemBySlot(EquipmentSlot.CHEST), false).isEmpty())
                throw new AssertionError("A passive Steel set is missing its Shift-for-resistance hint");
            if (IMAGES.get() == 2 && pending == null) capture(client, 2);
            if (IMAGES.get() != 3) return false;
            client.setScreen(null);
            MainRegistry.LOGGER.info("HBM_STANDALONE_ARMOR_CLIENT_PASS realEquip=true swapReturned=true originalWorn=true matchedTooltip=true jei={}", jei);
            phase++;
        }
        return phase == 10;
    }

    private static void setHand(net.minecraft.client.server.IntegratedServer server, java.util.UUID id, ItemStack stack) {
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.inventoryMenu.broadcastChanges();
        });
    }

    private static void capture(Minecraft client, int scene) {
        client.setScreen(new InventoryScreen(client.player));
        pending = "hbm-" + SCENES[scene] + ".png";
    }
}
