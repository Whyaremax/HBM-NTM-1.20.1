package com.hbm_m.gametest;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import com.hbm_m.client.overlay.RespiratorOverlay;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Checks fresh rendered frames and server-synchronized Liquidator attributes. */
final class RespiratorVisorClientSmoke {
    private record Fixture(String item, int wear, int opacity, CameraType camera, String texture, String screenshot) {
        Fixture(String item, int wear, String texture, String screenshot) {
            this(item, wear, 100, CameraType.FIRST_PERSON, texture, screenshot);
        }
    }

    private static final List<Fixture> FIXTURES = List.of(
            new Fixture("gas_mask", 0, "gasmask_0", "standard"),
            new Fixture("gas_mask", 99, "gasmask_5", "worn"),
            new Fixture("gas_mask_m65", 51, "goggles_3", "m65"),
            new Fixture("goggles", 0, "goggles_0", "goggles"),
            new Fixture("hazmat_helmet", 0, "hazmat", "hazmat"),
            new Fixture("paa_helmet", 0, "hazmat", null),
            new Fixture("liquidator_helmet", 0, "dark", "liquidator"),
            new Fixture("asbestos_helmet", 0, "asbestos", "asbestos"),
            new Fixture("gas_mask_mono", 0, null, null),
            new Fixture("hazmat_helmet_red", 0, null, null),
            new Fixture("goggles", 0, 100, CameraType.THIRD_PERSON_BACK, null, null),
            new Fixture("goggles", 0, 0, CameraType.FIRST_PERSON, null, "disabled"));
    private static final int EXPECTED_SHOTS = (int) FIXTURES.stream().filter(f -> f.screenshot() != null).count();
    private static final AtomicInteger SCREENSHOTS = new AtomicInteger();
    private static int index, ticks, requestedAfterPass, previousOpacity;
    private static CameraType previousCamera;
    private static boolean requesting, reported;
    private static boolean askedForBracing;
    private static volatile double serverKnockback = Double.NaN;

    private RespiratorVisorClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(RespiratorVisorClientSmoke::afterRender);
    }

    static boolean verify(Minecraft client) {
        if (reported) return true;
        if (++ticks > 420) throw new AssertionError("Visor test timed out at fixture " + index);
        if (index == FIXTURES.size()) {
            if (SCREENSHOTS.get() != EXPECTED_SHOTS) return false;
            ModClothConfig.get().respiratorOverlayOpacity = previousOpacity;
            client.options.setCameraType(previousCamera);
            MainRegistry.LOGGER.info("HBM_RESPIRATOR_VISOR_PASS fixtures={} wornVariants=true firstPersonOnly=true opacityOff=true liquidatorSpeedSynced=true liquidatorServerBracing=true", index);
            reported = true;
            return true;
        }
        if (!requesting) {
            var fixture = FIXTURES.get(index);
            boolean placeScene = index == 0;
            if (placeScene) {
                previousOpacity = ModClothConfig.get().respiratorOverlayOpacity;
                previousCamera = client.options.getCameraType();
            }
            client.setScreen(null);
            ModClothConfig.get().respiratorOverlayOpacity = fixture.opacity();
            client.options.setCameraType(fixture.camera());
            var uuid = client.player.getUUID();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                if (placeScene) {
                    var world = player.serverLevel();
                    var platform = new BlockPos(player.getBlockX(), 109, player.getBlockZ());
                    for (var floor : BlockPos.betweenClosed(platform.offset(-3, 0, -3), platform.offset(3, 0, 3))) {
                        world.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
                    }
                    world.setDayTime(6000);
                    player.teleportTo(world, platform.getX() + .5, platform.getY() + 1, platform.getZ() + .5, 25, 4);
                }
                boolean liquidator = fixture.item().equals("liquidator_helmet");
                var helmet = new ItemStack(BuiltInRegistries.ITEM.get(RefStrings.resourceLocation(fixture.item())));
                helmet.setDamageValue(helmet.getMaxDamage() * fixture.wear() / 100);
                player.setItemSlot(EquipmentSlot.HEAD, helmet);
                player.setItemSlot(EquipmentSlot.CHEST, liquidator ? new ItemStack(ModItems.LIQUIDATOR_CHESTPLATE.get()) : ItemStack.EMPTY);
                player.setItemSlot(EquipmentSlot.LEGS, liquidator ? new ItemStack(ModItems.LIQUIDATOR_LEGGINGS.get()) : ItemStack.EMPTY);
                player.setItemSlot(EquipmentSlot.FEET, liquidator ? new ItemStack(ModItems.LIQUIDATOR_BOOTS.get()) : ItemStack.EMPTY);
                player.inventoryMenu.broadcastChanges();
            });
            requesting = true;
            requestedAfterPass = RespiratorOverlay.smokePasses;
        }
        return false;
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !requesting || RespiratorOverlay.smokePasses <= requestedAfterPass) return;
        var client = Minecraft.getInstance();
        var fixture = FIXTURES.get(index);
        if (client.player == null || client.player.getY() < 109) return;
        var worn = client.player.getItemBySlot(EquipmentSlot.HEAD);
        if (!worn.is(BuiltInRegistries.ITEM.get(RefStrings.resourceLocation(fixture.item())))
                || worn.getDamageValue() != worn.getMaxDamage() * fixture.wear() / 100) return;
        var expected = fixture.texture() == null ? null : RefStrings.resourceLocation("textures/misc/overlay_" + fixture.texture() + ".png");
        if (!Objects.equals(RespiratorOverlay.smokeTexture, expected)) return;
        if (fixture.item().equals("liquidator_helmet")) {
            var speed = client.player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed == null || Math.abs(speed.getValue() - speed.getBaseValue() * .6) > 0.0001) return;
            if (!askedForBracing) {
                // Knockback resistance is a server attribute, unlike movement speed.
                var uuid = client.player.getUUID();
                var server = client.getSingleplayerServer();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player != null) serverKnockback = player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                });
                askedForBracing = true;
                return;
            }
            if (Double.isNaN(serverKnockback)) return;
            if (serverKnockback != 1.0) throw new AssertionError("Worn Liquidator did not apply server knockback resistance: " + serverKnockback);
        }
        if (expected != null && client.getResourceManager().getResource(expected).isEmpty()) {
            throw new AssertionError("Missing legacy visor overlay: " + expected);
        }
        if (fixture.screenshot() != null) {
            Screenshot.grab(client.gameDirectory, "hbm-visor-" + fixture.screenshot() + ".png",
                    client.getMainRenderTarget(), message -> SCREENSHOTS.incrementAndGet());
        }
        index++;
        requesting = false;
    }
}
