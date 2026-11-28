package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.blockentity.crates.TungstenCrateBlockEntity;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.inventory.gui.GUITungstenCrate;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SilexWavelength;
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

import java.util.concurrent.atomic.AtomicInteger;

final class TungstenBeamClientSmoke {
    private static final int RATE = (int) SilexWavelength.GAMMA.energyPerTick();
    private static final int HALF = 50 * RATE;
    private static final int TOTAL = ((TungstenCrateBlockEntity.YHARONITE_EXPOSURE + RATE - 1) / RATE) * RATE;
    private static final AtomicInteger SAVED = new AtomicInteger();
    private static int stage, ticks;
    private static BlockPos emitter, target;
    private static String capture;

    private TungstenBeamClientSmoke() {}

    static void init() { MinecraftForge.EVENT_BUS.addListener(TungstenBeamClientSmoke::afterRender); }

    static boolean verify(Minecraft client) {
        if (stage == 8) return true;
        if (++ticks > 450) throw new AssertionError("Tungsten beam client stuck at stage " + stage + " with " + client.screen);
        switch (stage) {
            case 0 -> {
                emitter = new BlockPos(client.player.getBlockX(), 165, client.player.getBlockZ());
                target = emitter.east(4).above();
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) throw new AssertionError("Missing tungsten client fixture wearer");
                    var level = player.serverLevel();
                    for (var pos : BlockPos.betweenClosed(target.offset(-1, -1, -3), target.offset(1, -1, 1)))
                        level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
                    level.setBlockAndUpdate(emitter, ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING, Direction.EAST));
                    level.setBlockAndUpdate(target, ModBlocks.CRATE_TUNGSTEN.get().defaultBlockState());
                    var fel = (MachineFelBlockEntity) level.getBlockEntity(emitter);
                    var crate = (TungstenCrateBlockEntity) level.getBlockEntity(target);
                    fel.getInventory().setStackInSlot(1, new ItemStack(ModItems.LASER_CRYSTAL_DNT.get()));
                    crate.getItemHandler().setStackInSlot(0, new ItemStack(ModItems.BILLET_POLONIUM.get(), 3));
                    supply(fel, HALF);
                    fel.setOn(true);
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.teleportTo(level, target.getX() + .5, target.getY(), target.getZ() - 1.6, 0, 16);
                });
                stage++;
            }
            case 1 -> {
                if (client.player.distanceToSqr(Vec3.atCenterOf(target)) > 10
                        || !client.level.getBlockState(target).is(ModBlocks.CRATE_TUNGSTEN.get())) return false;
                var hit = new BlockHitResult(Vec3.atLowerCornerWithOffset(target, .5, .6, .05), Direction.NORTH, target, false);
                if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
                    throw new AssertionError("Could not open the Tungsten Crate through world interaction");
                stage++;
            }
            case 2 -> {
                if (!(client.screen instanceof GUITungstenCrate screen) || screen.getMenu().getBeamExposure() != HALF) return false;
                if (!ItemStack.matches(screen.getMenu().getSlot(0).getItem(), new ItemStack(ModItems.BILLET_POLONIUM.get(), 3)))
                    throw new AssertionError("A partial beam invoice changed the synced inventory");
                capture = "hbm-tungsten-beam.png";
            }
            case 3 -> {
                var server = client.getSingleplayerServer();
                server.execute(() -> supply((MachineFelBlockEntity) server.overworld().getBlockEntity(emitter), TOTAL - HALF));
                stage++;
            }
            case 4 -> {
                if (!(client.screen instanceof GUITungstenCrate screen) || screen.getMenu().getBeamExposure() != 0
                        || !ItemStack.matches(screen.getMenu().getSlot(0).getItem(), new ItemStack(ModItems.BILLET_YHARONITE.get(), 3))) return false;
                client.player.closeContainer();
                client.setScreen(null);
                stage++;
            }
            case 5 -> {
                if (SAVED.get() == 0) return false;
                if (ModList.get().isLoaded("jei")) {
                    if (!HbmJeiPlugin.openTungstenBeamClientSmoke()) return false;
                    stage++;
                } else {
                    stage = 7;
                }
            }
            case 6 -> {
                if (!HbmJeiPlugin.hasDrawnTungstenBeamClientSmoke()) return false;
                capture = "hbm-tungsten-beam-jei.png";
            }
            default -> {
                boolean jei = ModList.get().isLoaded("jei");
                if (SAVED.get() < (jei ? 2 : 1)) return false;
                MainRegistry.LOGGER.info("HBM_TUNGSTEN_BEAM_CLIENT_PASS chargedProgressSynced=true outputSynced=true jeiRendered={}", jei);
                stage = 8;
                return true;
            }
        }
        return false;
    }

    private static void supply(MachineFelBlockEntity fel, int amount) {
        int paid = fel.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(amount, false);
        if (paid != amount) throw new AssertionError("Tungsten beam could not receive finite Forge Energy");
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || capture == null) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), message -> SAVED.incrementAndGet());
        capture = null;
        stage++;
    }
}
