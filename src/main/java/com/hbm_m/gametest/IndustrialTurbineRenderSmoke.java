package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.client.model.SteamFacilityModelChecks;
import com.hbm_m.client.render.implementations.IndustrialTurbineRenderer;
import com.hbm_m.client.render.shader.ShaderCompatibilityDetector;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ClientSoundManager;
import com.hbm_m.sound.ModSounds;
import com.hbm_m.block.machines.MachineIndustrialTurbineBlock;
import com.hbm_m.multiblock.MultiblockPlacement;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fml.ModList;

/** Replays the same farm through the old and new submission paths on a real client. */
final class IndustrialTurbineRenderSmoke {
    private static final BlockPos ORIGIN = new BlockPos(8, 200, 8);
    private static final boolean EXPECT_SHADER = Boolean.getBoolean("hbm_m.expectTurbineShader");
    private static final AtomicBoolean ready = new AtomicBoolean(), captured = new AtomicBoolean();
    private static final AtomicBoolean baselineCaptured = new AtomicBoolean();
    private static final BlockPos AUDIO_TURBINE = ORIGIN.west(2);
    private static int audioRequests, requestsBeforeLeaving;
    private static final BlockPos PIPE_TURBINE = ORIGIN;
    private static final BlockPos PIPE = PIPE_TURBINE.offset(2, 0, -3);
    private static int pipePhase, pipeStart, clientExhaust;
    private static volatile Throwable pipeFailure;
    private static int ticks, phase, started, oldQuads, peak, irisBatches;

    static boolean verify(Minecraft client) {
        if (ModList.get().isLoaded("mekanism")) return verifyPipe(client);
        if (++ticks > 900) throw new AssertionError("Turbine render smoke stalled phase=" + phase
                + " activeShader=" + ShaderCompatibilityDetector.isExternalShaderActive()
                + " instances=" + IndustrialTurbineRenderer.smokePeakInstances
                + " fallback=" + IndustrialTurbineRenderer.smokeFallbackQuads);
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        if (phase == 0) {
            if (EXPECT_SHADER && (!ModList.get().isLoaded("embeddium") || !ModList.get().isLoaded("oculus")
                    || !ShaderCompatibilityDetector.isExternalShaderActive())) return false;
            MinecraftForge.EVENT_BUS.addListener(IndustrialTurbineRenderSmoke::countAudioRequest);
            client.setScreen(null);
            client.options.hideGui = true;
            client.options.renderDistance().set(8);
            SteamFacilityModelChecks.verify(client, ModBlocks.INDUSTRIAL_TURBINE.get(), Set.of("Turbine", "Gauge", "Flywheel"));
            IndustrialTurbineRenderer.resetSmoke();
            IndustrialTurbineRenderer.smokeForceFallback = true;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                level.setDayTime(6000L);
                level.setWeatherParameters(6000, 0, false, false);
                for (int x = -27; x <= 27; x++) for (int z = -6; z <= 43; z++)
                    level.setBlock(ORIGIN.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                int placed = 0;
                for (int row = 0; row < 6; row++) for (int col = 0; col < 10; col++) {
                    var pos = ORIGIN.offset(5 * col - 22, 0, 7 * row);
                    level.setBlockAndUpdate(pos, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState());
                    if (!(level.getBlockEntity(pos) instanceof MachineIndustrialTurbineBlockEntity turbine))
                        throw new AssertionError("Farm turbine did not place: " + pos);
                    var steam = switch (col & 3) {
                        case 1 -> ModFluids.HOTSTEAM;
                        case 2 -> ModFluids.SUPERHOTSTEAM;
                        case 3 -> ModFluids.ULTRAHOTSTEAM;
                        default -> ModFluids.STEAM;
                    };
                    turbine.getInputTanks()[0].setFluid(steam.getSource(), 16_000);
                    // Backpressure keeps the paid flywheel energy available through both range crossings.
                    turbine.setEnergyStored(turbine.getMaxEnergyStored());
                    placed++;
                }
                if (placed != 60) throw new AssertionError("Expected sixty turbines");
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(level, ORIGIN.getX() + .5, ORIGIN.getY() + 32, ORIGIN.getZ() - 23.5, 0, 43);
                ready.set(true);
            });
            started = ticks;
            phase = 1;
        } else if (phase == 1) {
            if (!ready.get() || Math.abs(client.player.getY() - ORIGIN.getY() - 32) > .3
                    || ticks - started < 45 || IndustrialTurbineRenderer.smokeFallbackQuads < 40_000) return false;
            if (audioRequests != 0) throw new AssertionError("Inaudible turbine farm requested " + audioRequests + " sound channels");
            Screenshot.grab(client.gameDirectory, "hbm-industrial-turbine-farm-baseline.png", client.getMainRenderTarget(),
                    ignored -> baselineCaptured.set(true));
            oldQuads = IndustrialTurbineRenderer.smokeFallbackQuads;
            IndustrialTurbineRenderer.resetSmoke();
            IndustrialTurbineRenderer.smokeForceFallback = false;
            started = ticks;
            phase = 2;
        } else if (phase == 2) {
            if (ticks - started < 12 || IndustrialTurbineRenderer.smokePeakInstances < 40
                    || !IndustrialTurbineRenderer.smokeMoved) return false;
            peak = IndustrialTurbineRenderer.smokePeakInstances;
            irisBatches = IndustrialTurbineRenderer.smokeIrisBatches;
            if (IndustrialTurbineRenderer.smokeFallbackQuads != 0 || EXPECT_SHADER && irisBatches == 0)
                throw new AssertionError("The workload still used the old immediate path");
            Screenshot.grab(client.gameDirectory, "hbm-industrial-turbine-farm.png", client.getMainRenderTarget(),
                    ignored -> captured.set(true));
            phase = 3;
        } else if (phase == 3) {
            if (!captured.get() || !baselineCaptured.get()) return false;
            client.player.setYRot(180);
            client.player.yRotO = 180;
            IndustrialTurbineRenderer.resetSmoke();
            started = ticks;
            phase = 4;
        } else if (phase == 4) {
            if (ticks - started < 12) return false;
            if (IndustrialTurbineRenderer.smokePeakInstances != 0)
                throw new AssertionError("A farm behind the camera still submits camera-pass instances");
            MainRegistry.LOGGER.info("HBM_INDUSTRIAL_TURBINE_FARM_PASS farm=60 visibleInstances={} oldImmediateQuads={} optimizedImmediateQuads=0 shader={} irisBatches={} animated=true behindCameraCulled=true",
                    peak, oldQuads, EXPECT_SHADER, irisBatches);
            phase = 5;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.teleportTo(p.serverLevel(), AUDIO_TURBINE.getX() + .5, AUDIO_TURBINE.getY() + 3,
                        AUDIO_TURBINE.getZ() - 5.5, 0, 35);
            });
        } else if (phase == 5 && ClientSoundManager.isSoundActive(AUDIO_TURBINE, "machine")) {
            phase = 6;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.teleportTo(p.serverLevel(), ORIGIN.getX() + .5, ORIGIN.getY() + 32,
                        ORIGIN.getZ() - 23.5, 0, 43);
            });
        } else if (phase == 6 && Math.abs(client.player.getY() - ORIGIN.getY() - 32) < .3) {
            requestsBeforeLeaving = audioRequests;
            started = ticks;
            phase = 7;
        } else if (phase == 7 && ticks - started >= 15) {
            if (!(client.level.getBlockEntity(AUDIO_TURBINE) instanceof MachineIndustrialTurbineBlockEntity turbine)
                    || turbine.getSpin() <= 0 || audioRequests != requestsBeforeLeaving
                    || ClientSoundManager.isSoundActive(AUDIO_TURBINE, "machine")) {
                throw new AssertionError("A loaded, spinning turbine kept requesting audio channels after leaving range");
            }
            phase = 8;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.teleportTo(p.serverLevel(), AUDIO_TURBINE.getX() + .5, AUDIO_TURBINE.getY() + 3,
                        AUDIO_TURBINE.getZ() - 5.5, 0, 35);
            });
        } else if (phase == 8 && ClientSoundManager.isSoundActive(AUDIO_TURBINE, "machine")) {
            MainRegistry.LOGGER.info("HBM_TURBINE_AUDIO_RANGE_PASS farm=60 outOfRangeStarts=0 startsInsideRange={} resumed=true soundPhysics={}",
                    audioRequests, ModList.get().isLoaded("sound_physics_remastered"));
            return true;
        }
        return false;
    }

    private static void countAudioRequest(PlaySoundEvent event) {
        var sound = event.getSound();
        if (sound != null && sound.getLocation().equals(ModSounds.LARGE_TURBINE.getId())
                && Math.abs(sound.getY() - (ORIGIN.getY() + .5)) < .1
                && Math.abs(sound.getX() - ORIGIN.getX()) < 25
                && sound.getZ() >= ORIGIN.getZ() && sound.getZ() < ORIGIN.getZ() + 36) {
            audioRequests++;
        }
    }

    private static boolean verifyPipe(Minecraft client) {
        if (++ticks > 900 || pipeFailure != null)
            throw new AssertionError("Mechanical Pipe smoke stalled/failed in phase " + pipePhase
                    + " (client exhaust=" + clientExhaust + ", buffered quads="
                    + IndustrialTurbineRenderer.smokeFallbackQuads + ")", pipeFailure);
        if (EXPECT_SHADER && !ShaderCompatibilityDetector.isExternalShaderActive()) return false;
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        if (pipePhase == 0) {
            client.setScreen(null);
            client.options.hideGui = true;
            IndustrialTurbineRenderer.smokeForceFallback = true;
            IndustrialTurbineRenderer.resetSmoke();
            server.execute(() -> {
                try {
                    var player = server.getPlayerList().getPlayer(uuid);
                    var level = player.serverLevel();
                    level.setDayTime(6000);
                    level.setWeatherParameters(6000, 0, false, false);
                    player.teleportTo(level, ORIGIN.getX() + 7.5, ORIGIN.getY() + 3,
                            ORIGIN.getZ() - 7.5, 0, 0);
                    for (int x = -10; x <= 12; x++) for (int z = -12; z <= 9; z++)
                        level.setBlock(ORIGIN.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                    var pipe = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mekanism", "basic_mechanical_pipe"));
                    level.setBlockAndUpdate(PIPE, pipe.defaultBlockState());
                    level.setBlockAndUpdate(PIPE.east(), pipe.defaultBlockState());
                    level.setBlockAndUpdate(PIPE.east(2), ModBlocks.STEAM_TURBINE.get().defaultBlockState());
                    var source = level.getBlockEntity(PIPE.east(2)).getCapability(ForgeCapabilities.FLUID_HANDLER)
                            .orElseThrow(() -> new AssertionError("Upstream steam turbine has no fluid port"));
                    if (source.fill(new FluidStack(ModFluids.SUPERHOTSTEAM.getSource(), 8_000), FluidAction.EXECUTE) != 8_000)
                        throw new AssertionError("Could not charge the upstream steam turbine");
                    CompatibilityGameTests.configureMekanismTransmitterToPull(level.getBlockEntity(PIPE.east()), Direction.EAST);
                    var block = (MachineIndustrialTurbineBlock) ModBlocks.INDUSTRIAL_TURBINE.get();
                    var support = MultiblockPlacement.getFacadePos(PIPE_TURBINE, Direction.NORTH,
                            block.getStructureHelper().getPlacementOffset()).below();
                    player.setGameMode(GameType.CREATIVE);
                    var item = new ItemStack(ModItems.INDUSTRIAL_TURBINE.get());
                    player.setItemInHand(InteractionHand.MAIN_HAND, item);
                    var hit = new BlockHitResult(Vec3.atCenterOf(support).add(0, .5, 0), Direction.UP, support, false);
                    if (!item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()
                            || !(level.getBlockEntity(PIPE_TURBINE) instanceof MachineIndustrialTurbineBlockEntity))
                        throw new AssertionError("Industrial Turbine item could not place beside the existing pipe");
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.setGameMode(GameType.SPECTATOR);
                    player.setYRot(41);
                    player.setXRot(19);
                    player.connection.teleport(player.getX(), player.getY(), player.getZ(), 41, 19);
                    ready.set(true);
                } catch (RuntimeException | AssertionError error) {
                    pipeFailure = error;
                }
            });
            pipePhase = 1;
            return false;
        }
        if (!ready.get() || !(client.level.getBlockEntity(PIPE_TURBINE) instanceof MachineIndustrialTurbineBlockEntity turbine)) return false;
        clientExhaust = turbine.getSpentSteamTank().getFill();
        if (pipePhase == 1 && clientExhaust >= 2_000
                && IndustrialTurbineRenderer.smokeFallbackQuads > 0) {
            Screenshot.grab(client.gameDirectory, "hbm-turbine-pipe-buffered.png", client.getMainRenderTarget(),
                    ignored -> baselineCaptured.set(true));
            client.player.setYRot(10);
            client.player.yRotO = 10;
            pipeStart = ticks;
            pipePhase = 2;
        } else if (pipePhase == 2 && ticks - pipeStart >= 8 && baselineCaptured.get()) {
            Screenshot.grab(client.gameDirectory, "hbm-turbine-pipe-off-center.png", client.getMainRenderTarget(), ignored -> {});
            client.player.setYRot(41);
            client.player.yRotO = 41;
            IndustrialTurbineRenderer.smokeForceFallback = false;
            IndustrialTurbineRenderer.resetSmoke();
            pipePhase = 3;
        } else if (pipePhase == 3 && IndustrialTurbineRenderer.smokePeakInstances >= 1
                && (!EXPECT_SHADER || IndustrialTurbineRenderer.smokeIrisBatches > 0)) {
            Screenshot.grab(client.gameDirectory, "hbm-turbine-pipe-batched.png", client.getMainRenderTarget(),
                    ignored -> captured.set(true));
            pipePhase = 4;
        } else if (pipePhase == 4 && captured.get()) {
            MainRegistry.LOGGER.info("HBM_INDUSTRIAL_TURBINE_MECHANICAL_PIPE_PASS pipeFirst=true itemPlacement=true spentSteam={} shader={} bufferedAndBatched=true",
                    turbine.getSpentSteamTank().getFill(), EXPECT_SHADER);
            return true;
        }
        return false;
    }
}
