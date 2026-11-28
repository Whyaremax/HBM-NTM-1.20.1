package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class LegacyMetalPpeClientSmoke {
    private static final AtomicInteger SAVED = new AtomicInteger();
    private static String pendingImage;
    private static int tier, phase, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || pendingImage == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, pendingImage, client.getMainRenderTarget(), text -> SAVED.incrementAndGet());
            pendingImage = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 4) return true;
        if (++ticks > 300) throw new AssertionError("Legacy metal armor client timed out at tier " + tier + ", phase " + phase);
        var tiers = LegacyMetalPpeGameTests.sets();
        var pieces = tiers.get(tier);
        var slots = LegacyMetalPpeGameTests.SLOTS;
        boolean jei = ModList.get().isLoaded("jei");
        var uuid = client.player.getUUID();
        var server = client.getSingleplayerServer();
        if (phase == 0) {
            if (tier == 0 && jei && !HbmJeiPlugin.verifyLegacyMetalPpeRecipes(tiers)) return false;
            String material = LegacyMetalPpeGameTests.MATERIALS[tier];
            for (int layer = 1; layer <= 2; layer++) {
                if (client.getResourceManager().getResource(RefStrings.resourceLocation(
                        "textures/models/armor/" + material + "_layer_" + layer + ".png")).isEmpty())
                    throw new AssertionError("Missing legacy worn texture: " + material + " layer " + layer);
            }
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                player.removeAllEffects(); // Clean up the preceding fixture, not a suit mechanic.
                for (int i = 0; i < slots.length; i++) player.setItemSlot(slots[i], new ItemStack(pieces.get(i)));
                player.inventoryMenu.broadcastChanges();
            });
            phase = 1;
        } else if (phase == 1) {
            for (int i = 0; i < slots.length; i++) if (!client.player.getItemBySlot(slots[i]).is(pieces.get(i))) return false;
            if (tier == 2 && !(client.player.getEffect(MobEffects.DIG_SPEED) != null
                    && client.player.getEffect(MobEffects.DIG_SPEED).getAmplifier() == 2
                    && client.player.getEffect(MobEffects.DAMAGE_BOOST) != null
                    && client.player.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier() == 2
                    && client.player.getEffect(MobEffects.MOVEMENT_SPEED) != null
                    && client.player.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 2
                    && client.player.getEffect(MobEffects.JUMP) != null
                    && client.player.getEffect(MobEffects.JUMP).getAmplifier() == 1)) return false;
            client.setScreen(new InventoryScreen(client.player));
            pendingImage = "hbm-" + LegacyMetalPpeGameTests.MATERIALS[tier] + "-armor.png";
            phase = 2;
        } else if (phase == 2 && SAVED.get() > tier) {
            client.setScreen(null);
            if (tier < 2) {
                tier++;
                phase = 0;
            } else {
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) return;
                    player.setItemSlot(EquipmentSlot.FEET, new ItemStack(tiers.get(1).get(3)));
                    player.inventoryMenu.broadcastChanges();
                });
                phase = 3;
            }
        } else if (phase == 3 && client.player.getItemBySlot(EquipmentSlot.FEET).is(tiers.get(1).get(3))
                && !client.player.hasEffect(MobEffects.DIG_SPEED) && !client.player.hasEffect(MobEffects.MOVEMENT_SPEED)
                && !client.player.hasEffect(MobEffects.DAMAGE_BOOST) && !client.player.hasEffect(MobEffects.JUMP)) {
            MainRegistry.LOGGER.info("HBM_LEGACY_METAL_PPE_CLIENT_PASS wornSets=3 syncedBuffs=true mixedExpiry=true jei={}", jei);
            phase = 4;
            return true;
        }
        return false;
    }
}
