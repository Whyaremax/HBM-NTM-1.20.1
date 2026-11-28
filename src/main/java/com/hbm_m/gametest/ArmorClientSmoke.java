package com.hbm_m.gametest;

import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModPowerArmorItem;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Exercises actual OBJ layers and synced equipment in the disposable client. */
public final class ArmorClientSmoke {
    private static final List<String> SETS = List.of("t51", "ajr", "ajro", "bismuth", "dnt");
    private static final String[] PARTS = {"helmet", "chestplate", "leggings", "boots"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static int index, ticks, rendered;
    private static boolean requested, done;

    public static boolean verify(Minecraft client) {
        if (done) return true;
        if (++ticks > 400) throw new AssertionError("Power armor client timed out at set " + index);
        var server = client.getSingleplayerServer();
        if (client.player == null || server == null) return false;
        if (index == SETS.size()) {
            done = true;
            client.setScreen(null);
            var uuid = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player != null) for (EquipmentSlot slot : SLOTS) player.setItemSlot(slot, ItemStack.EMPTY);
            });
            MainRegistry.LOGGER.info("HBM_ARMOR_CLIENT_SMOKE_PASS sets=5 slots=20");
            return true;
        }
        String set = SETS.get(index);
        if (!requested) {
            requested = true;
            rendered = 0;
            AbstractObjArmorLayer.smokeRenderedItems.clear();
            var uuid = client.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                for (int i = 0; i < PARTS.length; i++) {
                    var stack = new ItemStack(BuiltInRegistries.ITEM.get(id(set + "_" + PARTS[i])));
                    if (stack.getItem() instanceof ModPowerArmorItem armor) armor.setCharge(stack, 100_000);
                    player.setItemSlot(SLOTS[i], stack);
                }
                player.inventoryMenu.broadcastChanges();
            });
            return false;
        }
        for (int i = 0; i < PARTS.length; i++) {
            if (!client.player.getItemBySlot(SLOTS[i]).is(BuiltInRegistries.ITEM.get(id(set + "_" + PARTS[i])))) return false;
        }
        if (!(client.screen instanceof InventoryScreen)) client.setScreen(new InventoryScreen(client.player));
        if (++rendered < 12) return false;
        for (String part : PARTS) {
            if (!AbstractObjArmorLayer.smokeRenderedItems.contains(id(set + "_" + part)))
                throw new AssertionError("OBJ armor layer did not render " + set + "_" + part);
        }
        Screenshot.grab(client.gameDirectory, "hbm-armor-" + set + ".png", client.getMainRenderTarget(), message -> {});
        client.setScreen(null);
        index++;
        requested = false;
        return false;
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", path); }
}
