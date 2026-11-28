package com.hbm_m.gametest;

import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.LunarArmor;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.hbm_m.powerarmor.overlay.HbmThermalHandler;
import com.hbm_m.powerarmor.overlay.VATSRenderHandler;
import com.hbm_m.powerarmor.render.AbstractArmorBakedModel;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

final class LunarArmorClientSmoke {
    private static final AtomicInteger SCREENSHOTS = new AtomicInteger();
    private static final AtomicBoolean REMOVED_ON_SERVER = new AtomicBoolean();
    private static int stage, ticks, opticalClick, heatFrames, vatsFrames, removedAt;
    private static String capture;

    private LunarArmorClientSmoke() {}
    static void init() {
        MinecraftForge.EVENT_BUS.addListener(LunarArmorClientSmoke::afterRender);
        LunarJetpackClientSmoke.init();
    }

    static boolean verify(Minecraft client) {
        if (stage == 10) return LunarJetpackClientSmoke.verify(client);
        if (++ticks > 450) throw new AssertionError("Lunar Armor client timed out at " + stage + " with " + client.screen);
        switch (stage) {
            case 0 -> {
                client.player.closeContainer();
                client.setScreen(null);
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                var at = new BlockPos(client.player.getBlockX(), 207, client.player.getBlockZ());
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) throw new AssertionError("Missing Lunar Armor fixture wearer");
                    var level = player.serverLevel();
                    for (var pos : BlockPos.betweenClosed(at.offset(-3, -1, -3), at.offset(3, -1, 6))) {
                        level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
                    }
                    LunarArmorGameTests.equip(player, 8_250_000);
                    var cow = EntityType.COW.create(level);
                    if (cow == null) throw new AssertionError("Missing optics target for Lunar suit");
                    cow.setNoAi(true);
                    cow.setPos(Vec3.atBottomCenterOf(at.south(4)));
                    level.addFreshEntity(cow);
                    player.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 7);
                    player.inventoryMenu.broadcastChanges();
                });
                stage++;
            }
            case 1 -> {
                var speed = client.player.getEffect(MobEffects.MOVEMENT_SPEED);
                var jump = client.player.getEffect(MobEffects.JUMP);
                if (!PowerArmorClientState.canUseVats(client.player) || !PowerArmorClientState.canUseThermal(client.player)
                        || speed == null || speed.getAmplifier() != 1 || jump == null || jump.getAmplifier() != 0) return false;
                client.setScreen(new InventoryScreen(client.player));
                stage++;
            }
            case 2 -> {
                for (var item : LunarArmorGameTests.pieces()) {
                    if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(item))) return false;
                    var model = client.getItemRenderer().getModel(new ItemStack(item), client.level, client.player, 0);
                    if (!(model instanceof AbstractArmorBakedModel armor) || armor.getPart("Jetpack") != null
                            || model.getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, null).stream()
                                    .noneMatch(quad -> quad.getSprite().contents().name().getPath().startsWith("block/armor/bj_"))) {
                        throw new AssertionError("Base Lunar wearable is missing original geometry or contains the separate jetpack: " + item);
                    }
                }
                capture = "hbm-lunar-equipped.png";
            }
            case 3 -> {
                client.setScreen(null);
                heatFrames = HbmThermalHandler.smokeThermalFrames;
                vatsFrames = VATSRenderHandler.smokeVatsFrames;
                opticalClick = ticks;
                KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_VATS.getKey());
                KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_THERMAL.getKey());
                stage++;
            }
            case 4 -> {
                if (ticks == opticalClick + 5 && !PowerArmorClientState.isThermalActive()) {
                    KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_THERMAL.getKey());
                }
                if (!PowerArmorClientState.isVATSActive() || !PowerArmorClientState.isThermalActive()
                        || HbmThermalHandler.smokeThermalFrames <= heatFrames || VATSRenderHandler.smokeVatsFrames <= vatsFrames) return false;
                capture = "hbm-lunar-optics.png";
            }
            case 5 -> {
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) throw new AssertionError("Missing Lunar Armor wearer during shutdown");
                    var boots = player.getItemBySlot(EquipmentSlot.FEET);
                    ((LunarArmor) boots.getItem()).setCharge(boots, 0);
                    player.inventoryMenu.broadcastChanges();
                });
                stage++;
            }
            case 6 -> {
                if (PowerArmorClientState.isVATSActive() || PowerArmorClientState.isThermalActive()
                        || PowerArmorClientState.canUseVats(client.player) || PowerArmorClientState.canUseThermal(client.player)) return false;
                if (!client.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.BJ_HELMET.get())) {
                    throw new AssertionError("The warning ejected the eyepatch before the grace period");
                }
                var tag = client.player.getItemBySlot(EquipmentSlot.HEAD).getTag();
                if (tag == null || !tag.contains("hbm_lunar_shutdown_due")) return false;
                capture = "hbm-lunar-warning.png";
            }
            case 7 -> {
                client.setScreen(new InventoryScreen(client.player));
                client.gameMode.handleInventoryMouseClick(client.player.inventoryMenu.containerId, 5, 0, ClickType.QUICK_MOVE, client.player);
                client.setScreen(null);
                removedAt = ticks;
                stage++;
            }
            case 8 -> {
                if (ticks < removedAt + 5 || SCREENSHOTS.get() != 3) return false;
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    REMOVED_ON_SERVER.set(player != null && player.isAlive() && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                            && player.getInventory().items.stream().anyMatch(s -> s.is(ModItems.BJ_HELMET.get())
                            && (s.getTag() == null || !s.getTag().contains("hbm_lunar_shutdown_due"))));
                });
                stage++;
            }
            default -> {
                if (!REMOVED_ON_SERVER.get()) return false;
                MainRegistry.LOGGER.info("HBM_LUNAR_CLIENT_PASS sourceModels=true thermal=true vats=true syncedPowerLoss=true removedEyepatchThroughInventory=true");
                stage = 10;
            }
        }
        return false;
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || capture == null) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), message -> SCREENSHOTS.incrementAndGet());
        capture = null;
        stage++;
    }
}
