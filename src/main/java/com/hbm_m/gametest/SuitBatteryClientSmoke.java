package com.hbm_m.gametest;

import java.util.concurrent.atomic.AtomicInteger;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Sends actual client right-clicks; verifies inventory, armor charge, block removal and sound. */
final class SuitBatteryClientSmoke {
    private static final AtomicInteger SOUND_EVENTS = new AtomicInteger(), SCREENSHOTS = new AtomicInteger();
    private static int ticks, stage;
    private static BlockPos pickup;
    private static boolean captureRequested;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(SuitBatteryClientSmoke::afterRender);
        MinecraftForge.EVENT_BUS.addListener(SuitBatteryClientSmoke::onSound);
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !captureRequested) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, "hbm-suit-battery-pickup.png", client.getMainRenderTarget(),
                message -> SCREENSHOTS.incrementAndGet());
        captureRequested = false;
        stage = 4;
    }

    private static void onSound(PlaySoundEvent event) {
        if (event.getSound() != null && event.getSound().getLocation().equals(ModSounds.SUIT_BATTERY.getId()))
            SOUND_EVENTS.incrementAndGet();
    }

    static boolean verify(Minecraft client) {
        if (stage == 6) return true;
        if (++ticks > 400) throw new AssertionError("Suit Battery client timed out at stage " + stage + ", sounds=" + SOUND_EVENTS.get());
        if (stage == 0) {
            pickup = new BlockPos(client.player.getBlockX(), 106, client.player.getBlockZ());
            var uuid = client.player.getUUID();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                var world = player.serverLevel();
                for (var floor : BlockPos.betweenClosed(pickup.offset(-3, -1, -4), pickup.offset(3, -1, 3)))
                    world.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
                world.setBlockAndUpdate(pickup, ModBlocks.HEV_BATTERY.get().defaultBlockState());
                player.teleportTo(world, pickup.getX() + .5, pickup.getY(), pickup.getZ() - 2.4, 0, 28);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SUIT_BATTERY.get()));
                player.inventoryMenu.broadcastChanges();
            });
            stage = 1;
        } else if (stage == 1) {
            if (!client.player.getMainHandItem().is(ModItems.SUIT_BATTERY.get()) || !charged(client, 750_000)) return false;
            if (!client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND).consumesAction())
                throw new AssertionError("Actual client portable cell use was rejected");
            stage = 2;
        } else if (stage == 2) {
            if (!client.player.getMainHandItem().isEmpty() || !charged(client, 900_000)
                    || !client.level.getBlockState(pickup).is(ModBlocks.HEV_BATTERY.get())) return false;
            verifyPickupModel(client);
            captureRequested = true;
            stage = 3;
        } else if (stage == 4) {
            var hit = new BlockHitResult(Vec3.atLowerCornerWithOffset(pickup, .5, .375, .5), Direction.UP, pickup, false);
            if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
                throw new AssertionError("Actual client placed cell use was rejected");
            stage = 5;
        } else if (stage == 5 && charged(client, 1_000_000) && client.level.getBlockState(pickup).isAir()
                && SCREENSHOTS.get() == 1 && SOUND_EVENTS.get() >= 2) {
            MainRegistry.LOGGER.info("HBM_SUIT_BATTERY_CLIENT_PASS realItemUse=true realBlockUse=true originalPickupModel=true soundEvents={}",
                    SOUND_EVENTS.get());
            stage = 6;
            return true;
        }
        return false;
    }

    private static boolean charged(Minecraft client, long charge) {
        for (var stack : client.player.getArmorSlots()) {
            if (SuitBatteryGameTests.charge(stack) != charge) return false;
        }
        return true;
    }

    private static void verifyPickupModel(Minecraft client) {
        var state = client.level.getBlockState(pickup);
        var model = client.getBlockRenderer().getBlockModel(state);
        var quads = model.getQuads(state, null, RandomSource.create(42), ModelData.EMPTY, null);
        if (quads.isEmpty()) throw new AssertionError("Suit Battery pickup mesh did not bake");
        double minX = 1, minY = 1, minZ = 1, maxX = 0, maxY = 0, maxZ = 0;
        for (var quad : quads) {
            var data = quad.getVertices();
            for (int i = 0; i < data.length; i += data.length / 4) {
                double x = Float.intBitsToFloat(data[i]), y = Float.intBitsToFloat(data[i + 1]), z = Float.intBitsToFloat(data[i + 2]);
                minX = Math.min(minX, x); minY = Math.min(minY, y); minZ = Math.min(minZ, z);
                maxX = Math.max(maxX, x); maxY = Math.max(maxY, y); maxZ = Math.max(maxZ, z);
            }
        }
        var shape = state.getShape(client.level, pickup).bounds();
        if (Math.abs(minX - shape.minX) > .01 || Math.abs(minY - shape.minY) > .01 || Math.abs(minZ - shape.minZ) > .01
                || Math.abs(maxX - shape.maxX) > .01 || Math.abs(maxY - shape.maxY) > .01 || Math.abs(maxZ - shape.maxZ) > .01)
            throw new AssertionError("Suit Battery model doesn't match its hitbox: " + minX + ", " + minY + ", " + minZ
                    + " through " + maxX + ", " + maxY + ", " + maxZ);
    }
}
