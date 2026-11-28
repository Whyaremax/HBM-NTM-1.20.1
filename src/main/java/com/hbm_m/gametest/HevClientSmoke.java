package com.hbm_m.gametest;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.HEVArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.hbm_m.powerarmor.overlay.OverlayHev;
import com.hbm_m.powerarmor.render.AbstractArmorBakedModel;
import com.hbm_m.radiation.PlayerHandler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Worn OBJ segments, visible items, real server effects, and the built-in radiometer. */
final class HevClientSmoke {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final AtomicInteger SCREENSHOTS = new AtomicInteger();
    private static int ticks, stage, initialHudFrames;
    private static String capture;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(HevClientSmoke::afterRender);
        SuitBatteryClientSmoke.init();
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || capture == null) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), message -> SCREENSHOTS.incrementAndGet());
        capture = null;
        stage++;
    }

    static boolean verify(Minecraft client) {
        if (stage == 5) return SuitBatteryClientSmoke.verify(client);
        if (++ticks > 450) throw new AssertionError("HEV client timed out at stage " + stage);
        var set = List.of(ModItems.HEV_HELMET.get(), ModItems.HEV_PLATE.get(), ModItems.HEV_LEGS.get(), ModItems.HEV_BOOTS.get());
        if (stage == 0) {
            var uuid = client.player.getUUID();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                for (int i = 0; i < SLOTS.length; i++) {
                    var stack = new ItemStack(set.get(i));
                    ((HEVArmor) stack.getItem()).setCharge(stack, 750_000);
                    player.setItemSlot(SLOTS[i], stack);
                }
                PlayerHandler.setPlayerRads(player, 123);
                player.inventoryMenu.broadcastChanges();
            });
            client.setScreen(new InventoryScreen(client.player));
            stage = 1;
        } else if (stage == 1) {
            if (!HEVArmor.hasPoweredSeal(client.player) || !client.player.hasEffect(MobEffects.MOVEMENT_SPEED)) return false;
            for (Item item : set) {
                if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(item))) return false;
                var model = client.getItemRenderer().getModel(new ItemStack(item), client.level, client.player, 0);
                if (!(model instanceof AbstractArmorBakedModel) || model.getQuads(null, null,
                        net.minecraft.util.RandomSource.create(42),
                        net.minecraftforge.client.model.data.ModelData.EMPTY, null).isEmpty())
                    throw new AssertionError("HEV item model is empty: " + item);
            }
            capture = "hbm-hev-equipped.png";
        } else if (stage == 2) {
            initialHudFrames = OverlayHev.smokeFrames;
            client.setScreen(null);
            stage = 3;
        } else if (stage == 3) {
            if (OverlayHev.smokeFrames <= initialHudFrames
                    || com.hbm_m.client.overlay.OverlayGeiger.clientPlayerRadiation < 100) return false;
            capture = "hbm-hev-hud.png";
        } else if (SCREENSHOTS.get() == 2) {
            MainRegistry.LOGGER.info("HBM_HEV_CLIENT_PASS animatedPieces=4 powerSynced=true radiationHud=true");
            stage = 5;
        }
        return false;
    }
}
