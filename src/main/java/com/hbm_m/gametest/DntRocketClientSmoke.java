package com.hbm_m.gametest;

import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.DNTArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Normal key mappings, integrated server motion and the original worn meshes in an actual Forge client. */
final class DntRocketClientSmoke {
    private static final AtomicBoolean SCREENSHOT = new AtomicBoolean();
    private static boolean capture;
    private static int phase, ticks, stageAt;
    private static double floor, hoverStart, crouchStart, toggleStart;
    private static CompletableFuture<Double> serverHeight;
    private DntRocketClientSmoke() { }

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(DntRocketClientSmoke::afterRender);
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !capture) return;
        var client = Minecraft.getInstance();
        capture = false;
        Screenshot.grab(client.gameDirectory, "hbm-dnt-rocket-boots.png", client.getMainRenderTarget(), ignored -> SCREENSHOT.set(true));
    }

    static boolean verify(Minecraft client) {
        if (phase == 8) return true;
        if (++ticks > 360) {
            client.options.keyJump.setDown(false);
            client.options.keyShift.setDown(false);
            throw new AssertionError("DNT client timed out in step " + phase + " at y=" + client.player.getY() + ", floor=" + floor
                    + ", ground=" + client.player.onGround() + ", powered=" + DNTArmor.hasPoweredDntSet(client.player)
                    + ", haste=" + client.player.getEffect(MobEffects.DIG_SPEED)
                    + ", rendered=" + AbstractObjArmorLayer.smokeRenderedItems.stream().filter(id -> id.getPath().startsWith("dnt_")).toList());
        }
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        switch (phase) {
            case 0 -> {
                client.setScreen(null);
                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                BlockPos pad = client.player.blockPosition().offset(8, 4, 5).atY(Math.min(255, client.player.getBlockY() + 4));
                floor = pad.getY() + 1;
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    var level = player.serverLevel();
                    for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++)
                        level.setBlockAndUpdate(pad.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    player.setGameMode(GameType.SURVIVAL);
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                    player.teleportTo(level, pad.getX() + .5, floor, pad.getZ() + .5, 0F, 8F);
                    player.setDeltaMovement(Vec3.ZERO);
                    DntPoweredGameTests.equip(player, 800_000_000L);
                    player.inventoryMenu.broadcastChanges();
                });
                phase++;
            }
            case 1 -> {
                if (!DNTArmor.hasPoweredDntSet(client.player) || !client.player.onGround() || Math.abs(client.player.getY() - floor) > .2
                        || client.player.getEffect(MobEffects.DIG_SPEED) == null || client.player.getEffect(MobEffects.DIG_SPEED).getAmplifier() != 7
                        || List.of(ModItems.DNT_HELMET, ModItems.DNT_CHESTPLATE, ModItems.DNT_LEGGINGS, ModItems.DNT_BOOTS).stream()
                           .anyMatch(piece -> !AbstractObjArmorLayer.smokeRenderedItems.contains(piece.getId()))) return false;
                client.options.keyJump.setDown(true);
                stageAt = ticks;
                phase++;
            }
            case 2 -> {
                client.options.keyJump.setDown(true);
                if (client.player.getY() > floor + 7 && !SCREENSHOT.get() && !capture) capture = true;
                if (ticks - stageAt < 65 || client.player.getY() < floor + 13 || !SCREENSHOT.get()) return false;
                client.options.keyJump.setDown(false);
                hoverStart = client.player.getY();
                serverHeight = CompletableFuture.supplyAsync(() -> server.getPlayerList().getPlayer(uuid).getY(), server);
                stageAt = ticks;
                phase++;
            }
            case 3 -> {
                if (ticks - stageAt < 25 || !serverHeight.isDone()) return false;
                if (serverHeight.join() < floor + 10 || client.player.getY() < hoverStart - 2)
                    throw new AssertionError("Boots rose only on the client or lost their automatic hover: server " + serverHeight.join()
                            + ", released at " + hoverStart + ", now " + client.player.getY());
                crouchStart = client.player.getY();
                client.options.keyShift.setDown(true);
                stageAt = ticks;
                phase++;
            }
            case 4 -> {
                client.options.keyShift.setDown(true);
                if (ticks - stageAt < 5 || client.player.getY() >= crouchStart - 3) return false;
                client.options.keyShift.setDown(false);
                KeyMapping.click(ModConfigKeybindHandler.TOGGLE_LUNAR_JETPACK.getKey());
                toggleStart = client.player.getY();
                stageAt = ticks;
                phase++;
            }
            case 5 -> {
                // The old toggle should really switch off both automatic hover and jump thrust.
                client.options.keyJump.setDown(true);
                if (ticks - stageAt < 5) return false;
                if (client.player.getY() > toggleStart - 3 && !client.player.onGround()) return false;
                client.options.keyJump.setDown(false);
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    var boots = player.getItemBySlot(EquipmentSlot.FEET);
                    ((DNTArmor) boots.getItem()).setCharge(boots, 0);
                    player.inventoryMenu.broadcastChanges();
                });
                phase++;
            }
            case 6 -> {
                if (DNTArmor.hasPoweredDntSet(client.player)) return false;
                if (com.hbm_m.powerarmor.PowerArmorClientState.canUseThermal(client.player))
                    throw new AssertionError("Client retained powered optics after a boot battery drained");
                client.options.setCameraType(CameraType.FIRST_PERSON);
                MainRegistry.LOGGER.info("HBM_DNT_ROCKET_CLIENT_PASS realKeys=true fourWornModels=true serverAscent={} hover=true crouch=true toggle=true chargeCutoff=true",
                        serverHeight.join() - floor);
                phase = 8;
                return true;
            }
            default -> throw new AssertionError("Unknown DNT test phase");
        }
        return false;
    }
}
