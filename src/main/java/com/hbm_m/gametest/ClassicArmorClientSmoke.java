package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ClassicPowerArmor;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

/** Prove render and effect sync for all three real player loadouts, plus the normal VATS input. */
final class ClassicArmorClientSmoke {
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static int stage, ticks;
    private static boolean requested, captureScheduled, pressed, depowered, recipesChecked, complete;
    private static String screenshot;

    private ClassicArmorClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || screenshot == null) return;
            var client = Minecraft.getInstance();
            if (!(client.screen instanceof InventoryScreen)) return;
            Screenshot.grab(client.gameDirectory, screenshot, client.getMainRenderTarget(), message -> IMAGES.incrementAndGet());
            screenshot = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (complete) return true;
        if (++ticks > 500) throw new AssertionError("Classic armor client timed out, stage=" + stage + " images=" + IMAGES.get());
        var player = client.player;
        var server = client.getSingleplayerServer();
        var uuid = player.getUUID();
        var sets = ClassicArmorGameTests.SETS;
        var slots = ClassicArmorGameTests.SLOTS;
        boolean jei = ModList.get().isLoaded("jei");
        if (!recipesChecked) {
            if (jei && !HbmJeiPlugin.verifyClassicArmorRecipes(sets.stream().flatMap(
                    set -> ClassicArmorGameTests.pieces(set).stream()).toList())) return false;
            recipesChecked = true;
        }
        if (stage < sets.size()) {
            var set = sets.get(stage);
            var pieces = ClassicArmorGameTests.pieces(set);
            if (!requested) {
                AbstractObjArmorLayer.smokeRenderedItems.clear();
                server.execute(() -> {
                    var wearer = server.getPlayerList().getPlayer(uuid);
                    for (int i = 0; i < slots.length; i++) {
                        var stack = new ItemStack(pieces.get(i));
                        ((ClassicPowerArmor) stack.getItem()).setCharge(stack, 100_000);
                        wearer.setItemSlot(slots[i], stack);
                    }
                    wearer.inventoryMenu.broadcastFullState();
                });
                requested = true;
                if (!(client.screen instanceof InventoryScreen)) client.setScreen(new InventoryScreen(player));
                return false;
            }
            for (int i = 0; i < slots.length; i++) {
                if (!player.getItemBySlot(slots[i]).is(pieces.get(i))) return false;
                if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(pieces.get(i)))) return false;
            }
            if (!PowerArmorClientState.canUseVats(player) || !player.hasEffect(MobEffects.DAMAGE_BOOST)
                    || (stage > 0) != player.hasEffect(MobEffects.JUMP)) return false;
            if (!captureScheduled) {
                String key = "tooltip.hbm_m.classic_power." + (stage == 0 ? "filter" : "visor");
                if (new ItemStack(pieces.get(0)).getTooltipLines(player, TooltipFlag.NORMAL).stream()
                        .noneMatch(line -> line.getContents() instanceof TranslatableContents value
                                && value.getKey().equals(key) && !line.getString().equals(key)))
                    throw new AssertionError("Missing localized filtration tooltip for " + set);
                screenshot = "hbm-classic-" + set + ".png";
                captureScheduled = true;
                return false;
            }
            if (IMAGES.get() != stage + 1) return false;
            captureScheduled = false;
            requested = false;
            stage++;
            return false;
        }
        if (!pressed) {
            client.setScreen(null);
            PowerArmorClientState.deactivateVATS();
            KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_VATS.getKey());
            pressed = true;
            return false;
        }
        if (!depowered) {
            if (!PowerArmorClientState.isVATSActive()) return false;
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(ClassicArmorGameTests.pieces("ajro").get(3)));
                wearer.inventoryMenu.broadcastFullState();
            });
            depowered = true;
            return false;
        }
        if (PowerArmorClientState.isVATSActive() || PowerArmorClientState.canUseVats(player)) return false;
        MainRegistry.LOGGER.info("HBM_CLASSIC_ARMOR_CLIENT_PASS wornPieces=12 originalMeshes=true syncedBuffs=true realVatsKey=true chargeLoss=true jei={}", jei);
        complete = true;
        return true;
    }
}
