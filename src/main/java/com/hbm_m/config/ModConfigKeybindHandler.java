package com.hbm_m.config;
// Обработчик привязки клавиш для открытия экрана конфигурации мода.
// Использует AutoConfig для получения экрана настроек и регистрирует сочетание клавиш

import org.lwjgl.glfw.GLFW;

import com.hbm_m.client.overlay.OverlayInfoToast;
import com.hbm_m.inventory.gui.GUIMultiDetonator;
import com.hbm_m.item.grenades_and_activators.MultiDetonatorItem;
import com.hbm_m.network.DntRocketInputPacket;
import com.hbm_m.network.LunarJetpackInputPacket;
import com.hbm_m.network.PortableJetpackInputPacket;
import com.hbm_m.network.WingInputPacket;
import com.hbm_m.powerarmor.PortableJetpackFlight;
import com.hbm_m.powerarmor.WingFlight;
import com.hbm_m.network.MiningLampC2SPacket;
import com.hbm_m.network.HelmetOpticsC2SPacket;
import com.hbm_m.network.ArmorMagnetC2SPacket;
import com.hbm_m.armormod.item.ArmorMagnetItem;
import com.hbm_m.armormod.item.NightVisionModItem;
import com.hbm_m.item.protection.MiningHelmetItem;
import com.hbm_m.item.ModItems;
import com.hbm_m.powerarmor.DntRocketFlight;
import com.hbm_m.powerarmor.LunarJetpackFlight;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.mojang.blaze3d.platform.InputConstants;

import dev.architectury.event.events.client.ClientTickEvent;
import com.hbm_m.client.gui.ConfigScreen;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if forge || neoforge {
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
//?}

public class ModConfigKeybindHandler {
    public static final String CATEGORY = "key.categories.hbm_m";
    private static boolean INITIALIZED = false;

    public static final KeyMapping OPEN_CONFIG =
    //? if forge || neoforge {
            new KeyMapping(
                    "key.hbm_m.open_config",
                    KeyConflictContext.UNIVERSAL,
                    KeyModifier.ALT,
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_0,
                    CATEGORY
            );
    //?} else {
    /*        new KeyMapping(
                    "key.hbm_m.open_config",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_0,
                    CATEGORY
            );*///?}

    public static final KeyMapping POWER_ARMOR_DASH = new KeyMapping(
            "key.hbm_m.power_armor_dash",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V, // V key for dash
            CATEGORY
    );

    public static final KeyMapping POWER_ARMOR_VATS = new KeyMapping(
            "key.hbm_m.power_armor_vats",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C, // C key for VATS
            CATEGORY
    );

    public static final KeyMapping POWER_ARMOR_THERMAL = new KeyMapping(
            "key.hbm_m.power_armor_thermal",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X, // X key for thermal vision
            CATEGORY
    );

    public static final KeyMapping OPEN_MULTI_DETONATOR = new KeyMapping(
            "key.hbm_m.multi_detonator_open",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY
    );

    public static final KeyMapping TOGGLE_LUNAR_JETPACK = new KeyMapping(
            "key.hbm_m.lunar_jetpack", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);
    public static final KeyMapping TOGGLE_MINING_LAMP = new KeyMapping(
            "key.hbm_m.mining_lamp", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);
    public static final KeyMapping TOGGLE_HELMET_OPTICS = new KeyMapping(
            "key.hbm_m.helmet_optics", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);
    public static final KeyMapping TOGGLE_ARMOR_MAGNET = new KeyMapping(
            "key.hbm_m.armor_magnet", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    private static LocalPlayer lastJetpackPlayer;
    private static boolean lunarJetpackEnabled = true, lunarThrustSent;
    private static int lunarIntentAge;
    private static boolean portableEnabled = true;
    private static PortableJetpackInputPacket portableLast;
    private static int portableIntentAge;
    private static boolean wingsEnabled = true;
    private static WingInputPacket wingsLast;
    private static int wingsIntentAge;
    private static boolean dntRocketsEnabled = true;
    private static DntRocketInputPacket dntLast;
    private static int dntIntentAge;

    public static void init() {
        if (INITIALIZED) return;
        INITIALIZED = true;

        //? if fabric {
        /*KeyMappingRegistry.register(OPEN_CONFIG);
        KeyMappingRegistry.register(POWER_ARMOR_DASH);
        KeyMappingRegistry.register(POWER_ARMOR_VATS);
        KeyMappingRegistry.register(POWER_ARMOR_THERMAL);
        KeyMappingRegistry.register(OPEN_MULTI_DETONATOR);
        KeyMappingRegistry.register(TOGGLE_LUNAR_JETPACK);
        *///?}

        // Аналог END-фазы ClientTickEvent на Forge: выполняем после стандартного тика клиента.
        ClientTickEvent.CLIENT_POST.register(client -> onClientPostTick());
    }

    private static void onClientPostTick() {
        Minecraft mc = Minecraft.getInstance();
        updateSuitFlight(mc);
        if (PowerArmorClientState.isThermalActive() && !PowerArmorClientState.canUseThermal(mc.player)) {
            PowerArmorClientState.deactivateThermal();
            if (mc.player != null) OverlayInfoToast.show(Component.translatable("hud.hbm_m.thermal.off"), 60, OverlayInfoToast.ID_THERMAL, 0xFF0000);
        }
        if (PowerArmorClientState.isVATSActive() && !PowerArmorClientState.canUseVats(mc.player)) {
            PowerArmorClientState.deactivateVATS();
            if (mc.player != null) OverlayInfoToast.show(Component.translatable("hud.hbm_m.vats.off"), 60, OverlayInfoToast.ID_VATS, 0xFF0000);
        }
        if (mc.isPaused()) return;

        while (TOGGLE_MINING_LAMP.consumeClick()) {
            if (mc.player == null || mc.screen != null || mc.player.isSpectator()) continue;
            var helmet = mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
            if (helmet.is(ModItems.NO9.get())) new MiningLampC2SPacket(!MiningHelmetItem.isLampOn(helmet)).send();
        }
        while (TOGGLE_HELMET_OPTICS.consumeClick()) {
            if (mc.player != null && mc.screen == null && NightVisionModItem.hasOptic(mc.player))
                new HelmetOpticsC2SPacket(!NightVisionModItem.isEnabled(mc.player)).send();
        }
        while (TOGGLE_ARMOR_MAGNET.consumeClick()) {
            if (mc.player != null && mc.screen == null && !mc.player.isSpectator() && ArmorMagnetItem.wearsMagnet(mc.player))
                new ArmorMagnetC2SPacket().send();
        }

        // Обработка открытия конфига
        if (OPEN_CONFIG.consumeClick()
        //? if fabric {
                /*&& Screen.hasAltDown()
        *///?}
        ) {
            if (mc.screen == null) {
                mc.setScreen(new ConfigScreen());
            }
        }

        while (POWER_ARMOR_DASH.consumeClick()) {
            if (mc.screen != null || com.hbm_m.powerarmor.SuitDash.charges(mc.player) == 0) continue;
            int forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
            int strafe = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
            new com.hbm_m.network.SuitDashInputPacket(forward, strafe).send();
        }

        // Обработка VATS
        if (POWER_ARMOR_VATS.consumeClick() && PowerArmorClientState.canUseVats(mc.player)) {
            if (PowerArmorClientState.isVATSActive()) {
                PowerArmorClientState.deactivateVATS();
                OverlayInfoToast.show(Component.translatable("hud.hbm_m.vats.off"), 60, OverlayInfoToast.ID_VATS, 0xFF0000);
            } else {
                PowerArmorClientState.activateVATS();
                OverlayInfoToast.show(Component.translatable("hud.hbm_m.vats.on"), 60, OverlayInfoToast.ID_VATS, 0x00FF00);
            }
        }

        // Обработка thermal vision
        if (POWER_ARMOR_THERMAL.consumeClick() && PowerArmorClientState.canUseThermal(mc.player)) {
            if (PowerArmorClientState.isThermalActive()) {
                PowerArmorClientState.deactivateThermal();
                OverlayInfoToast.show(Component.translatable("hud.hbm_m.thermal.off"), 60, OverlayInfoToast.ID_THERMAL, 0xFF0000);
            } else if (!com.hbm_m.powerarmor.overlay.ThermalVisionWarningStore.shouldBlockFirstActivation(mc)) {
                PowerArmorClientState.activateThermal();
            }
        }

        // Multi-detonator GUI (R)
        if (OPEN_MULTI_DETONATOR.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                var player = mc.player;
                var main = player.getMainHandItem();
                var off = player.getOffhandItem();
                if (main.getItem() instanceof MultiDetonatorItem) {
                    mc.setScreen(new GUIMultiDetonator(main));
                } else if (off.getItem() instanceof MultiDetonatorItem) {
                    mc.setScreen(new GUIMultiDetonator(off));
                }
            }
        }
    }

    private static void updateSuitFlight(Minecraft mc) {
        var player = mc.player;
        if (lastJetpackPlayer != player) {
            lastJetpackPlayer = player;
            lunarThrustSent = false;
            lunarIntentAge = 0;
            portableLast = null;
            portableIntentAge = 0;
            wingsLast = null;
            wingsIntentAge = 0;
            dntLast = null;
            dntIntentAge = 0;
        }
        boolean canRead = player != null && mc.screen == null && !mc.isPaused() && mc.isWindowActive();
        boolean dnt = canRead && DntRocketFlight.eligible(player);
        boolean lunar = canRead && LunarJetpackFlight.eligible(player);
        boolean portable = canRead && PortableJetpackFlight.hasPack(player);
        boolean wings = canRead && WingFlight.hasMurkyWings(player);
        if (TOGGLE_LUNAR_JETPACK.consumeClick() && canRead) {
            if (portable) {
                portableEnabled = !portableEnabled;
                player.displayClientMessage(Component.translatable(portableEnabled
                        ? "message.hbm_m.jetpack.on" : "message.hbm_m.jetpack.off"), true);
            } else if (wings) {
                wingsEnabled = !wingsEnabled;
                player.displayClientMessage(Component.translatable(wingsEnabled
                        ? "message.hbm_m.wings.on" : "message.hbm_m.wings.off"), true);
            } else if (dnt) {
                dntRocketsEnabled = !dntRocketsEnabled;
                player.displayClientMessage(Component.translatable(dntRocketsEnabled
                        ? "message.hbm_m.dnt.rocket_on" : "message.hbm_m.dnt.rocket_off"), true);
            } else if (lunar) {
                lunarJetpackEnabled = !lunarJetpackEnabled;
                player.displayClientMessage(Component.translatable(lunarJetpackEnabled
                        ? "message.hbm_m.lunar.jetpack_on" : "message.hbm_m.lunar.jetpack_off"), true);
            }
        }
        if (player == null) return;
        boolean jump = mc.options.keyJump.isDown();
        if (portable) {
            var control = new PortableJetpackInputPacket(portableEnabled, portableEnabled && jump);
            if (!control.equals(portableLast) || (portableEnabled && ++portableIntentAge >= 5)) {
                control.send();
                portableLast = control;
                portableIntentAge = 0;
            }
        } else if (portableLast != null) {
            new PortableJetpackInputPacket(false, false).send();
            portableLast = null;
        }
        if (wings) {
            int forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
            int strafe = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
            var control = new WingInputPacket(wingsEnabled, wingsEnabled && jump, forward, strafe);
            if (!control.equals(wingsLast) || (wingsEnabled && ++wingsIntentAge >= 5)) {
                control.send();
                wingsLast = control;
                wingsIntentAge = 0;
            }
        } else if (wingsLast != null) {
            new WingInputPacket(false, false, 0, 0).send();
            wingsLast = null;
        }
        boolean held = lunar && lunarJetpackEnabled && jump;
        if (held != lunarThrustSent || (held && ++lunarIntentAge >= 5)) {
            LunarJetpackInputPacket.send(held);
            lunarThrustSent = held;
            lunarIntentAge = 0;
        }
        if (dnt) {
            int drive = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
            var control = new DntRocketInputPacket(true, dntRocketsEnabled, dntRocketsEnabled && jump, drive);
            if (!control.equals(dntLast) || ++dntIntentAge >= 5) {
                control.send();
                dntLast = control;
                dntIntentAge = 0;
            }
        } else if (dntLast != null) {
            new DntRocketInputPacket(false, false, false, 0).send();
            dntLast = null;
        }
    }
}
        
    
