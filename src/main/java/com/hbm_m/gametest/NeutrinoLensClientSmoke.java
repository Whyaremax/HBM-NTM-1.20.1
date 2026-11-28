package com.hbm_m.gametest;

import com.hbm_m.armormod.item.NeutrinoLensItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.NeutrinoMarkerRenderer;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ISatChip;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.satellite.NeutrinoTarget;
import com.hbm_m.satellite.SatelliteManager;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class NeutrinoLensClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -22);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final BlockPos WALL = BENCH.south(2).above();
    private static final BlockPos TARGET = BENCH.south(4).above();
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static int stage, ticks, fittedTicks;
    private static volatile int frequency = -1;
    private static boolean capture;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!capture || event.phase != TickEvent.Phase.END) return;
            var mc = Minecraft.getInstance();
            if (mc.screen != null || !hasMarker() || !NeutrinoMarkerRenderer.drewMarker(TARGET)) return;
            capture = false;
            // Require actual marker-colored pixels in the center of the wall scene,
            // not just a packet, a draw call, or a screenshot of the unchanged wall.
            try (var frame = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                if (!markerPixels(frame)) throw new AssertionError("Alexandrite marker drew no cyan pixels through the wall");
            }
            Screenshot.grab(mc.gameDirectory, "hbm-neutrino-lens.png", mc.getMainRenderTarget(), m -> IMAGE.set(true));
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 11) return true;
        if (++ticks > 640) throw new AssertionError("Neutrino Lens client stalled at stage " + stage);
        var player = mc.player;
        var uuid = player.getUUID();
        var server = mc.getSingleplayerServer();
        var item = ModItems.NEUTRINO_LENS.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && !HbmJeiPlugin.verifyArmorRecipes(List.of(item), "armor")) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                frequency = NeutrinoLensGameTests.free(SatelliteManager.get(level));
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) level.setBlockAndUpdate(WALL.offset(dx, dy, 0), Blocks.STONE_BRICKS.defaultBlockState());
                }
                level.setBlockAndUpdate(TARGET, ModBlocks.ORE_ALEXANDRITE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 1.75f);
                p.removeAllEffects();
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                var lens = new ItemStack(item);
                ISatChip.setFreqS(lens, frequency);
                p.getInventory().setItem(1, lens);
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 1) {
            if (frequency < 0 || !player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)
                    || player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6) return false;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(
                    Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (stage >= 2 && stage <= 4) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (stage == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET).getItem().is(Items.IRON_HELMET)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET);
            } else if (stage == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_HELMET)) return false;
                var lens = menu.slots.stream().filter(slot -> slot.container == player.getInventory() && slot.getItem().is(item)).findFirst();
                if (lens.isEmpty()) return false;
                quick(mc, menu, lens.get().index);
            } else {
                if (ISatChip.getFreqS(menu.getSlot(ArmorModificationHelper.extra).getItem()) != frequency) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (stage == 5) {
            if (NeutrinoLensItem.fittedFrequency(player) != frequency) return false;
            player.closeContainer();
            mc.setScreen(null);
        } else if (stage == 6) {
            if (hasMarker()) throw new AssertionError("Lens markers appeared without an orbiting satellite");
            if (++fittedTicks < 20) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                if (SatelliteManager.get(level).orbit(level, frequency, ModItems.SAT_DEPTH_SCANNER.get(),
                        p.getX(), p.getY(), p.getZ()) != SatelliteManager.OrbitResult.SUCCESS)
                    throw new AssertionError("Could not deploy the smoke test's Depth Scanning Satellite");
            });
        } else if (stage == 7) {
            if (!hasMarker()) return false;
            var result = mc.level.clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(TARGET),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (!result.getBlockPos().equals(WALL)) throw new AssertionError("Fixture did not put an opaque block between the player and the marker");
            capture = true;
        } else if (stage == 8) {
            if (!IMAGE.get()) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 9) {
            if (NeutrinoLensItem.fittedFrequency(player) >= 0 || hasMarker()) return false;
            server.execute(() -> SatelliteManager.get(server).remove(frequency));
        } else if (stage == 10) {
            MainRegistry.LOGGER.info("HBM_NEUTRINO_CLIENT_PASS realTable=true frequencySynced=true liveScanner=true throughWall=true framePixels=true unfitCleared=true jei={}", jei);
        }
        return ++stage == 11;
    }

    private static boolean hasMarker() { return NeutrinoMarkerRenderer.hasMarker(TARGET, NeutrinoTarget.ALEXANDRITE); }

    private static boolean markerPixels(com.mojang.blaze3d.platform.NativeImage frame) {
        int cyan = 0;
        for (int x = frame.getWidth() * 3 / 8; x < frame.getWidth() * 5 / 8; x++) {
            for (int y = frame.getHeight() * 3 / 8; y < frame.getHeight() * 5 / 8; y++) {
                int pixel = frame.getPixelRGBA(x, y);
                if ((pixel & 255) < 20 && (pixel >> 8 & 255) > 200 && (pixel >> 16 & 255) > 200 && ++cyan > 28)
                    return true;
            }
        }
        return false;
    }
    private static void quick(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
