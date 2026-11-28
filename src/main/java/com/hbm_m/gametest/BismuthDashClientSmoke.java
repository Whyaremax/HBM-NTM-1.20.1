package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.client.overlay.SuitDashOverlay;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.BismuthArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class BismuthDashClientSmoke {
    private static final BlockPos STAGE = new BlockPos(41, 244, -118);
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static int phase, ticks;
    private static String screenshot;
    private static Vec3 returnPos;
    private static float returnYaw, returnPitch;
    private static CameraType camera;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || screenshot == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, screenshot, client.getMainRenderTarget(), ignored -> IMAGES.incrementAndGet());
            screenshot = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 7) return true;
        if (++ticks > 500) throw new AssertionError("Bismuth dash client stalled at phase " + phase
                + "; charges=" + SuitDashOverlay.activeCharges() + "; stamina=" + SuitDashOverlay.stamina()
                + "; position=" + client.player.position());
        var player = client.player;
        var server = client.getSingleplayerServer();
        var id = player.getUUID();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyBismuthArmorRecipes()) return false;
            returnPos = player.position(); returnYaw = player.getYRot(); returnPitch = player.getXRot();
            camera = client.options.getCameraType();
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            client.setScreen(null);
            AbstractObjArmorLayer.smokeRenderedItems.clear();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = p.serverLevel();
                for (int x = -6; x <= 6; x++) for (int z = -6; z <= 20; z++)
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                var origin = Vec3.atBottomCenterOf(STAGE);
                p.teleportTo(level, origin.x, origin.y, origin.z, 0, 0);
                p.setDeltaMovement(Vec3.ZERO);
                BismuthArmorGameTests.equip(p);
                p.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 1 && BismuthArmor.wearsSet(player) && SuitDashOverlay.activeCharges() == 3
                && SuitDashOverlay.stamina() == 90 && player.hasEffect(MobEffects.NIGHT_VISION)) {
            for (var piece : BismuthArmorGameTests.pieces())
                if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(piece)))
                    throw new AssertionError("Bismuth mesh not rendered: " + piece);
            KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_DASH.getKey());
            phase++;
        } else if (phase == 2 && SuitDashOverlay.stamina() < 76 && player.getZ() > STAGE.getZ() + 1.35) {
            screenshot = "hbm-bismuth-dash.png";
            phase++;
        } else if (phase == 3 && IMAGES.get() == 1) {
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var menu = new ArmorTableMenu(1, p.getInventory(), STAGE.east(5));
                menu.getSlot(9).set(p.getItemBySlot(EquipmentSlot.CHEST).copy());
                menu.getSlot(1).set(new ItemStack(ModItems.BOTTLED_CLOUD.get()));
                p.setItemSlot(EquipmentSlot.CHEST, menu.getSlot(9).remove(1));
                p.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 4 && SuitDashOverlay.activeCharges() == 6 && SuitDashOverlay.stamina() > 135) {
            screenshot = "hbm-bismuth-cloud.png";
            phase++;
        } else if (phase == 5 && IMAGES.get() == 2) {
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                for (var slot : EquipmentSlot.values())
                    if (slot.getType() == EquipmentSlot.Type.ARMOR) p.setItemSlot(slot, ItemStack.EMPTY);
                p.inventoryMenu.broadcastFullState();
                p.teleportTo(p.serverLevel(), returnPos.x, returnPos.y, returnPos.z, returnYaw, returnPitch);
                p.setDeltaMovement(Vec3.ZERO);
                for (var effect : ListEffects.GRANTED) p.removeEffect(effect);
            });
            client.options.setCameraType(camera);
            phase++;
        } else if (phase == 6 && player.distanceToSqr(returnPos) < 2 && SuitDashOverlay.activeCharges() == 0
                && player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            MainRegistry.LOGGER.info("HBM_BISMUTH_CLIENT_PASS realDashKey=true authoritativeImpulse=true syncedHud=true originalMesh=true cloudSix=true jei={}", jei);
            phase++;
        }
        return phase == 7;
    }

    private static final class ListEffects {
        private static final net.minecraft.world.effect.MobEffect[] GRANTED = {
                MobEffects.JUMP, MobEffects.MOVEMENT_SPEED, MobEffects.REGENERATION, MobEffects.NIGHT_VISION
        };
    }
}
