package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.ExposureChamberBlock;
import com.hbm_m.blockentity.machines.ExposureChamberBlockEntity;
import com.hbm_m.blockentity.machines.ExposureChamberBlockEntity.Status;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.inventory.gui.ExposureChamberScreen;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class ExposureChamberClientSmoke {
    private static final AtomicReference<Throwable> ERROR = new AtomicReference<>();
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static BlockPos controller, port;
    private static int ticks, phase;
    private static String capture;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || capture == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), text -> IMAGES.incrementAndGet());
            capture = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 6) return true;
        if (ERROR.get() != null) throw new AssertionError("Exposure Chamber client fixture failed", ERROR.get());
        if (++ticks > 260) throw new AssertionError("Exposure Chamber client timed out at phase " + phase);
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        if (phase == 0) {
            client.setScreen(null);
            controller = client.player.blockPosition().offset(8, 23, 8);
            port = controller.north(8);
            server.execute(() -> {
                try {
                    var player = server.getPlayerList().getPlayer(uuid);
                    var level = player.serverLevel();
                    player.closeContainer();
                    var block = (ExposureChamberBlock) ModBlocks.EXPOSURE_CHAMBER.get();
                    for (var pos : block.getStructureHelper().getAllPartPositions(controller, Direction.NORTH)) {
                        level.getChunkAt(pos);
                        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    }
                    level.setBlockAndUpdate(port.north(2).below(), Blocks.SMOOTH_STONE.defaultBlockState());
                    level.setBlockAndUpdate(controller, block.defaultBlockState());
                    var endpoint = level.getBlockEntity(port);
                    var power = endpoint.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).orElseThrow(AssertionError::new);
                    if (power.receiveEnergy(247_321, false) != 247_321) throw new AssertionError("Live port rejected FE");
                    // The preceding rocket test can leave a real downward velocity and accumulated fall damage.
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = 0;
                    player.teleportTo(level, port.getX() + .5, port.getY(), port.getZ() - 1.5, 0, 0);
                } catch (Throwable ex) { ERROR.set(ex); }
            });
            phase = 1;
        } else if (phase == 1 && client.level.getBlockEntity(controller) instanceof ExposureChamberBlockEntity machine
                && client.level.getBlockEntity(port) != null && client.player.position().distanceTo(Vec3.atCenterOf(port).add(0, -.5, -2)) < .75) {
            client.player.setDeltaMovement(Vec3.ZERO);
            client.player.fallDistance = 0;
            if (client.getBlockEntityRenderDispatcher().getRenderer(machine) == null) throw new AssertionError("Missing chamber renderer");
            if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(port).add(0, 0, -.5), Direction.NORTH, port, false)).consumesAction())
                throw new AssertionError("Right-clicking the rear port did not open the chamber");
            phase = 2;
        } else if (phase == 2 && client.screen instanceof ExposureChamberScreen screen && screen.getMenu().energy() == 247_321) {
            server.execute(() -> {
                try {
                    var level = server.getPlayerList().getPlayer(uuid).serverLevel();
                    var endpoint = level.getBlockEntity(port);
                    var items = endpoint.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
                    if (!items.insertItem(ExposureChamberBlockEntity.CAPSULE, new ItemStack(ModItems.PARTICLE_SPARKTICLE.get()), false).isEmpty()
                            || !items.insertItem(ExposureChamberBlockEntity.FEED,
                                    new ItemStack(ModItems.getIngot(ModIngots.SCHRABIDATE).get()), false).isEmpty())
                        throw new AssertionError("Live chamber refused the recipe");
                } catch (Throwable ex) { ERROR.set(ex); }
            });
            phase = 3;
        } else if (phase == 3 && client.screen instanceof ExposureChamberScreen screen && screen.getMenu().status() == Status.RUNNING
                && screen.getMenu().progress() > 0 && screen.getMenu().doses() == 8
                && client.level.getBlockState(controller).getValue(ExposureChamberBlock.ACTIVE)) {
            capture = "hbm-exposure-chamber-menu.png";
            phase = 4;
        } else if (phase == 4 && IMAGES.get() == 1) {
            if (!ModList.get().isLoaded("jei")) phase = 5;
            else if (HbmJeiPlugin.openExposureChamberClientSmoke()) phase = 5;
        } else if (phase == 5) {
            if (ModList.get().isLoaded("jei")) {
                if (!HbmJeiPlugin.hasDrawnExposureChamberClientSmoke()) return false;
                if (IMAGES.get() == 1) { capture = "hbm-exposure-chamber-jei.png"; return false; }
            }
            client.setScreen(null);
            MainRegistry.LOGGER.info("HBM_EXPOSURE_CLIENT_PASS rearPort=true powerSynced=true dosesSynced=true activeModel=true jei={}", ModList.get().isLoaded("jei"));
            phase = 6;
            return true;
        }
        return false;
    }
}
