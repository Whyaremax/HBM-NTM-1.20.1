package com.hbm_m.gametest;

import com.hbm_m.armormod.item.NightVisionModItem;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.HelmetNightVisionOptics;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import com.hbm_m.powerarmor.PowerArmorClientState;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class HelmetEquipmentClientSmoke {
    private static final BlockPos ROOM = new BlockPos(32, 261, -117);
    private static final BlockPos FIXTURE_GAS = ROOM.offset(3, 1, 1);
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static final AtomicInteger ALERTS = new AtomicInteger();
    private static int phase, elapsed, renderStart, deadline;
    private static String pendingPicture;
    private static CameraType camera;
    private static double gamma;
    private static Vec3 returnPos;
    private static float yaw, pitch;

    private HelmetEquipmentClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || pendingPicture == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, pendingPicture, client.getMainRenderTarget(), message -> IMAGES.incrementAndGet());
            pendingPicture = null;
        });
        MinecraftForge.EVENT_BUS.addListener((PlaySoundEvent event) -> {
            var sound = event.getSound();
            if (sound != null && sound.getLocation().equals(RefStrings.resourceLocation("gas_sensor_alert")))
                ALERTS.incrementAndGet();
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 10) return true;
        if (++elapsed > 500) throw new AssertionError("Helmet equipment client timed out at phase=" + phase + " sounds=" + ALERTS.get());
        var player = client.player;
        var server = client.getSingleplayerServer();
        var uuid = player.getUUID();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyArmorRecipes(List.of(ModItems.GAS_TESTER.get(), ModItems.NIGHT_VISION.get()), "armor"))
                return false;
            var optics = new ItemStack(ModItems.NIGHT_VISION.get());
            if (optics.getTooltipLines(player, TooltipFlag.NORMAL).stream().noneMatch(line -> line.getString().contains("Toggle: O")))
                throw new AssertionError("Optic tooltip doesn't resolve the bound key");
            if (new ItemStack(ModItems.GAS_TESTER.get()).getTooltipLines(player, TooltipFlag.NORMAL).stream()
                    .noneMatch(line -> line.getString().contains("nearby HBM gas and dust")))
                throw new AssertionError("Sensor tooltip did not resolve");
            camera = client.options.getCameraType();
            gamma = client.options.gamma().get();
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.options.gamma().set(0D);
            client.setScreen(null);
            PowerArmorClientState.deactivateVATS();
            returnPos = player.position();
            yaw = player.getYRot(); pitch = player.getXRot();
            renderStart = HelmetNightVisionOptics.smokeActiveUpdates;
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                var level = wearer.serverLevel();
                for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = -1; y <= 4; y++) {
                    boolean wall = y == -1 || y == 4 || Math.abs(x) == 4 || Math.abs(z) == 4;
                    level.setBlockAndUpdate(ROOM.offset(x, y, z), wall
                            ? ((x + y + z) % 2 == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState())
                            : Blocks.AIR.defaultBlockState());
                }
                wearer.removeAllEffects();
                wearer.getInventory().clearContent();
                var set = ClassicArmorGameTests.pieces("t51");
                for (int i = 0; i < set.size(); i++) {
                    var stack = new ItemStack(set.get(i));
                    ((ModArmorFSBPowered) stack.getItem()).setCharge(stack, 250_000);
                    if (i == 0) ArmorModificationHelper.applyMod(stack, new ItemStack(ModItems.NIGHT_VISION.get()));
                    wearer.setItemSlot(ClassicArmorGameTests.SLOTS[i], stack);
                }
                wearer.teleportTo(level, ROOM.getX() + .5, ROOM.getY(), ROOM.getZ() + .5, 0F, 0F);
                wearer.setDeltaMovement(Vec3.ZERO);
                wearer.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 1 && player.distanceToSqr(Vec3.atCenterOf(ROOM)) < .6
                && client.level.getBlockState(ROOM.above(4)).is(Blocks.STONE_BRICKS)
                && client.level.getBrightness(LightLayer.SKY, ROOM.above()) == 0
                && NightVisionModItem.active(player) && HelmetNightVisionOptics.smokeActiveUpdates > renderStart) {
            if (player.hasEffect(MobEffects.NIGHT_VISION)) throw new AssertionError("Optics granted a vanilla potion effect");
            pendingPicture = "hbm-helmet-optics-on.png";
            phase++;
        } else if (phase == 2 && IMAGES.get() == 1) {
            KeyMapping.click(ModConfigKeybindHandler.TOGGLE_HELMET_OPTICS.getKey());
            phase++;
        } else if (phase == 3 && !NightVisionModItem.isEnabled(player)) {
            renderStart = HelmetNightVisionOptics.smokeActiveUpdates;
            deadline = elapsed + 12; // Allow the status toast and lightmap to advance.
            phase++;
        } else if (phase == 4 && elapsed >= deadline) {
            if (NightVisionModItem.active(player) || HelmetNightVisionOptics.smokeActiveUpdates != renderStart)
                throw new AssertionError("Disabled optics continued brightening the lightmap");
            pendingPicture = "hbm-helmet-optics-off.png";
            phase++;
        } else if (phase == 5 && IMAGES.get() == 2) {
            server.execute(() -> server.getPlayerList().getPlayer(uuid).addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0)));
            KeyMapping.click(ModConfigKeybindHandler.TOGGLE_HELMET_OPTICS.getKey());
            phase++;
        } else if (phase == 6 && NightVisionModItem.active(player) && player.hasEffect(MobEffects.NIGHT_VISION)) {
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.T51_BOOTS.get()));
                var chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
                ArmorModificationHelper.applyMod(chest, new ItemStack(ModItems.GAS_TESTER.get()));
                wearer.serverLevel().setBlockAndUpdate(FIXTURE_GAS, ModBlocks.GAS_RADON_TOMB.get().defaultBlockState());
                wearer.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 7 && !NightVisionModItem.active(player) && ALERTS.get() > 0
                && client.level.getBlockState(FIXTURE_GAS).is(ModBlocks.GAS_RADON_TOMB.get())) {
            if (!NightVisionModItem.isEnabled(player) || !player.hasEffect(MobEffects.NIGHT_VISION))
                throw new AssertionError("Power loss changed the switch or erased an independent potion");
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                wearer.serverLevel().removeBlock(FIXTURE_GAS, false);
                wearer.getInventory().clearContent();
                wearer.removeEffect(MobEffects.NIGHT_VISION);
                wearer.teleportTo(wearer.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch);
                wearer.setDeltaMovement(Vec3.ZERO);
                wearer.inventoryMenu.broadcastFullState();
            });
            client.options.setCameraType(camera);
            client.options.gamma().set(gamma);
            phase = 10;
            MainRegistry.LOGGER.info("HBM_HELMET_EQUIPMENT_CLIENT_PASS realOpticsKey=true renderedLightmap=true zeroChargeOff=true vanillaPotionPreserved=true personalSensorSound=true jei={}", jei);
        }
        return phase == 10;
    }
}
