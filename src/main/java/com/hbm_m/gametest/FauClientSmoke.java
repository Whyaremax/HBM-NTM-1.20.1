package com.hbm_m.gametest;

import java.util.concurrent.atomic.AtomicInteger;

import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.FauArmor;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.hbm_m.powerarmor.overlay.HbmThermalHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

final class FauClientSmoke {
    private static final AtomicInteger SCREENSHOTS = new AtomicInteger();
    private static int stage, tick, clickedAt, thermalBefore;
    private static String capture;

    static void init() { MinecraftForge.EVENT_BUS.addListener(FauClientSmoke::afterRender); }

    static boolean verify(Minecraft client) {
        if (stage == 8) return true;
        if (++tick > 600) {
            throw new AssertionError("FAU client timed out at stage " + stage + ", thermal frames="
                    + HbmThermalHandler.smokeThermalFrames + ", active=" + PowerArmorClientState.isThermalActive()
                    + ", funded=" + PowerArmorClientState.canUseThermal(client.player));
        }
        switch (stage) {
            case 0 -> {
                client.player.closeContainer();
                client.setScreen(null);
                ModClothConfig.get().thermalRenderMode = ModClothConfig.ThermalRenderMode.FULL_SHADER;
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) return;
                    FauGameTests.equip(player, 8_000_000);
                    var cow = EntityType.COW.create(player.serverLevel());
                    if (cow == null) throw new AssertionError("Missing thermal target");
                    cow.setPos(player.position().add(.85, 0, 3.8));
                    cow.setNoAi(true);
                    player.serverLevel().addFreshEntity(cow);
                    player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), 0, 8);
                    player.inventoryMenu.broadcastChanges();
                });
                stage = 1;
            }
            case 1 -> {
                var jump = client.player.getEffect(MobEffects.JUMP);
                if (!PowerArmorClientState.canUseThermal(client.player) || jump == null || jump.getAmplifier() != 1
                        || client.player.hasEffect(MobEffects.DIG_SPEED)) return false;
                client.setScreen(new InventoryScreen(client.player));
                stage = 2;
            }
            case 2 -> {
                for (var item : FauGameTests.pieces()) {
                    if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(item))) return false;
                    var baked = client.getItemRenderer().getModel(new ItemStack(item), client.level, client.player, 0);
                    if (!(baked instanceof AbstractMultipartBakedModel model) || !hasGeometry(model)) {
                        throw new AssertionError("FAU inventory model missing: " + item);
                    }
                    if (item == FauGameTests.pieces().get(1) && !hasGeometry(model.getPart("Cassette"))) {
                        throw new AssertionError("FAU chest cassette did not bake");
                    }
                }
                capture = "hbm-fau-equipped.png";
            }
            case 3 -> {
                client.setScreen(null);
                thermalBefore = HbmThermalHandler.smokeThermalFrames;
                clickedAt = tick;
                clickThermal();
                stage = 4;
            }
            case 4 -> {
                // A fresh world may first require the built-in warning.
                if (!PowerArmorClientState.isThermalActive()) {
                    if (tick == clickedAt + 5) clickThermal();
                    return false;
                }
                if (HbmThermalHandler.smokeThermalFrames <= thermalBefore) return false;
                capture = "hbm-fau-thermal.png";
            }
            case 5 -> {
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) return;
                    var boots = player.getItemBySlot(EquipmentSlot.FEET);
                    ((FauArmor) boots.getItem()).setCharge(boots, 0);
                    player.inventoryMenu.broadcastChanges();
                });
                stage = 6;
            }
            case 6 -> {
                if (PowerArmorClientState.canUseThermal(client.player) || PowerArmorClientState.isThermalActive()
                        || client.player.hasEffect(MobEffects.JUMP)) return false;
                thermalBefore = HbmThermalHandler.smokeThermalFrames;
                clickedAt = tick;
                clickThermal();
                stage = 7;
            }
            default -> {
                if (tick <= clickedAt + 5 || SCREENSHOTS.get() != 2) return false;
                if (HbmThermalHandler.smokeThermalFrames != thermalBefore || PowerArmorClientState.isThermalActive()) {
                    throw new AssertionError("Flat FAU cell still permits thermal vision");
                }
                MainRegistry.LOGGER.info("HBM_FAU_CLIENT_PASS fourWornModels=true cassette=true realThermalFrames=true powerLossClearsMode=true");
                stage = 8;
                return true;
            }
        }
        return false;
    }

    private static boolean hasGeometry(net.minecraft.client.resources.model.BakedModel model) {
        return model != null && !model.getQuads(null, null, RandomSource.create(17), ModelData.EMPTY, null).isEmpty();
    }

    private static void clickThermal() {
        KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_THERMAL.getKey());
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || capture == null) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), message -> SCREENSHOTS.incrementAndGet());
        capture = null;
        stage++;
    }
}
