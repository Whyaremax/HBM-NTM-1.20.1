package com.hbm_m.gametest;

import com.hbm_m.item.ModItems;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.LunarArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.hbm_m.powerarmor.render.AbstractArmorBakedModel;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/** The real Jump mapping sends input to the server; this fixture never calls the packet handler. */
final class LunarJetpackClientSmoke {
    private static final AtomicBoolean SCREENSHOT = new AtomicBoolean();
    private static int stage, ticks, heldAt, releasedAt;
    private static double groundY, releaseY;
    private static boolean capture, completed;
    private static CompletableFuture<Double> serverHeight;

    private LunarJetpackClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(LunarJetpackClientSmoke::afterRender);
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !capture) return;
        var client = Minecraft.getInstance();
        capture = false;
        Screenshot.grab(client.gameDirectory, "hbm-lunar-jetpack.png", client.getMainRenderTarget(),
                message -> SCREENSHOT.set(true));
    }

    static boolean verify(Minecraft client) {
        // Later fixtures are allowed to move this player; do not re-evaluate
        // a completed flight against another fixture's coordinates.
        if (completed) return true;
        if (++ticks > 320) {
            client.options.keyJump.setDown(false);
            throw new AssertionError("Lunar jetpack client timed out at " + stage + " at height " + client.player.getY());
        }
        switch (stage) {
            case 0 -> {
                if (ModList.get().isLoaded("jei") && !HbmJeiPlugin.verifyWingedLunarRecipes()) return false;
                groundY = client.player.getY();
                var server = client.getSingleplayerServer();
                var id = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(id);
                    if (player == null) throw new AssertionError("Missing winged Lunar wearer");
                    LunarArmorGameTests.equip(player, 8_250_000);
                    var chest = new ItemStack(ModItems.BJ_PLATE_JETPACK.get());
                    ((LunarArmor) chest.getItem()).setCharge(chest, 8_250_000);
                    player.setItemSlot(EquipmentSlot.CHEST, chest);
                    player.inventoryMenu.broadcastChanges();
                });
                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                stage++;
            }
            case 1 -> {
                if (!LunarArmor.hasPoweredWingedSet(client.player) || !client.player.onGround()
                        || !AbstractObjArmorLayer.smokeRenderedItems.contains(ModItems.BJ_PLATE_JETPACK.getId())) return false;
                var model = client.getItemRenderer().getModel(new ItemStack(ModItems.BJ_PLATE_JETPACK.get()), client.level, client.player, 0);
                if (!(model instanceof AbstractArmorBakedModel armor) || armor.getPart("Jetpack") == null
                        || model.getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, null).stream()
                                .noneMatch(quad -> quad.getSprite().contents().name().getPath().equals("block/armor/bj_jetpack"))) {
                    throw new AssertionError("Winged Lunar item lacks its original jetpack material and quads");
                }
                groundY = client.player.getY();
                client.options.keyJump.setDown(true);
                heldAt = ticks;
                stage++;
            }
            case 2 -> {
                // This fixture models a physically held key; input focus and
                // slow-frame polling can reset a one-off synthetic setDown.
                client.options.keyJump.setDown(true);
                if (ticks >= heldAt + 65 && !SCREENSHOT.get() && !capture) capture = true;
                // Keep the original ascent requirement, but do not release at
                // a fixed render-side tick while the integrated server catches up.
                if (ticks < heldAt + 100 || client.player.getY() < groundY + 10) return false;
                client.options.keyJump.setDown(false);
                releaseY = client.player.getY();
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                serverHeight = CompletableFuture.supplyAsync(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    return player == null ? Double.NaN : player.getY();
                }, server);
                releasedAt = ticks;
                stage++;
            }
            default -> {
                if (!serverHeight.isDone() || ticks < releasedAt + 35 || !SCREENSHOT.get()) return false;
                double actualHeight = serverHeight.join();
                if (!(actualHeight > groundY + 9) || !(client.player.getY() < releaseY - 4)) {
                    throw new AssertionError("Jetpack ascent or release failed: client ascent " + releaseY
                            + ", server ascent " + actualHeight + ", after release " + client.player.getY());
                }
                client.options.setCameraType(CameraType.FIRST_PERSON);
                MainRegistry.LOGGER.info("HBM_LUNAR_WINGED_CLIENT_PASS realJumpKey=true wornObj=true serverHeight={} ascent={} releases=true",
                        actualHeight, releaseY - groundY);
                completed = true;
                return true;
            }
        }
        return false;
    }
}
