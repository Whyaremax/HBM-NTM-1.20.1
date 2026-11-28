package com.hbm_m.gametest;

import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.client.model.WornWingsLayer;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class WingsClientSmoke {
    private static final AtomicBoolean LIMP_IMAGE = new AtomicBoolean(), MURKY_IMAGE = new AtomicBoolean();
    private static int phase, ticks, started, renderStart;
    private static BlockPos pad;
    private static double hoverHeight;
    private static float standingHealth;
    private static CompletableFuture<Double> serverHeight;

    private WingsClientSmoke() {}

    static boolean verify(Minecraft client) {
        if (phase == 8) return true;
        var p = client.player;
        var server = client.getSingleplayerServer();
        var uuid = p.getUUID();
        if (++ticks > 520) {
            client.options.keyJump.setDown(false);
            throw new AssertionError("Wings smoke stalled phase=" + phase + " y=" + p.getY()
                    + " renderFrames=" + WornWingsLayer.renderedFrames + " murky=" + WornWingsLayer.lastMurky);
        }
        if (phase == 0) {
            var baked = client.getModelManager().getModel(WornWingsLayer.MODEL);
            if (!(baked instanceof SteamFacilityBakedModel model) || model.partNames().size() != 4)
                throw new AssertionError("The original four wing meshes failed to bake");
            for (var part : model.partNames()) {
                if (model.part(part).isEmpty() || model.part(part).stream().anyMatch(quad ->
                        !quad.getSprite().contents().name().equals(RefStrings.resourceLocation("block/armor/wings_murk"))))
                    throw new AssertionError("Missing geometry or texture on wing part " + part);
            }
            client.setScreen(null);
            pad = p.blockPosition().offset(6, 0, 5).atY(245);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            renderStart = WornWingsLayer.renderedFrames;
            server.execute(() -> {
                var pilot = server.getPlayerList().getPlayer(uuid);
                var level = pilot.serverLevel();
                for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++)
                    level.setBlockAndUpdate(pad.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState());
                pilot.setGameMode(GameType.SURVIVAL);
                pilot.removeAllEffects();
                pilot.setHealth(pilot.getMaxHealth());
                pilot.teleportTo(level, pad.getX() + .5, pad.getY() + 1, pad.getZ() + .5, 0F, 0F);
                pilot.setDeltaMovement(Vec3.ZERO);
                pilot.getInventory().clearContent();
                pilot.getInventory().setItem(0, new ItemStack(ModItems.WINGS_LIMP.get()));
                pilot.getInventory().setItem(1, new ItemStack(ModItems.WINGS_MURK.get()));
                pilot.inventoryMenu.broadcastFullState();
            });
        } else if (phase == 1) {
            if (!p.onGround() || p.distanceToSqr(Vec3.atCenterOf(pad.above())) > 1D
                    || !p.getInventory().getItem(0).is(ModItems.WINGS_LIMP.get())) return false;
            p.getInventory().selected = 0;
            client.gameMode.useItem(p, InteractionHand.MAIN_HAND);
        } else if (phase == 2) {
            if (!p.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.WINGS_LIMP.get()) || WornWingsLayer.lastMurky
                    || WornWingsLayer.renderedFrames < renderStart + 3) return false;
            Screenshot.grab(client.gameDirectory, "hbm-wings-limp.png", client.getMainRenderTarget(), result -> LIMP_IMAGE.set(true));
            p.getInventory().selected = 1;
            client.gameMode.useItem(p, InteractionHand.MAIN_HAND);
        } else if (phase == 3) {
            if (!p.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.WINGS_MURK.get()) || !WornWingsLayer.lastMurky) return false;
            standingHealth = p.getHealth();
            started = ticks;
            client.options.keyJump.setDown(true);
        } else if (phase == 4) {
            client.options.keyJump.setDown(true);
            if (ticks - started < 12 || p.getY() < pad.getY() + 5D) return false;
            serverHeight = CompletableFuture.supplyAsync(() -> server.getPlayerList().getPlayer(uuid).getY(), server);
            Screenshot.grab(client.gameDirectory, "hbm-wings-murky.png", client.getMainRenderTarget(), result -> MURKY_IMAGE.set(true));
            client.options.keyJump.setDown(false);
            hoverHeight = p.getY();
            started = ticks;
        } else if (phase == 5) {
            if (!serverHeight.isDone() || !LIMP_IMAGE.get() || !MURKY_IMAGE.get() || ticks - started < 22) return false;
            if (serverHeight.join() < pad.getY() + 4D || p.getY() < hoverHeight - 1D)
                throw new AssertionError("Wearer did not ascend on the server and hover on release");
            hoverHeight = p.getY();
            KeyMapping.click(ModConfigKeybindHandler.TOGGLE_LUNAR_JETPACK.getKey());
        } else if (phase == 6) {
            if (p.getY() > hoverHeight - 2D) return false;
            client.options.setCameraType(CameraType.FIRST_PERSON);
        } else if (phase == 7) {
            if (!p.onGround()) return false;
            if (p.getHealth() < standingHealth) throw new AssertionError("Disabled flight lost passive fall protection");
            MainRegistry.LOGGER.info("HBM_WINGS_CLIENT_PASS originalParts=4 trueEquip=true renderBoth=true realKeys=true serverAscent=true hover=true toggle=true");
        }
        return ++phase == 8;
    }
}
