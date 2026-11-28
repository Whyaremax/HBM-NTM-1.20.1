package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.client.model.FusionConversionAssetChecks;
import com.hbm_m.client.render.FacilityMeshBatch;
import com.hbm_m.client.render.implementations.FusionBreederRenderer;
import com.hbm_m.client.render.implementations.LargeTurbineRenderer;
import com.hbm_m.client.render.implementations.PoweredCondenserRenderer;
import com.hbm_m.client.render.shader.ShaderCompatibilityDetector;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.fml.ModList;

final class FacilityMeshRenderSmoke {
    private static final List<FacilityMeshBatch> MIXED_BANK_MESHES = List.of(
            FacilityMeshBatch.POWERED_CONDENSER, FacilityMeshBatch.LARGE_TURBINE, FacilityMeshBatch.COKER,
            FacilityMeshBatch.CRACKING_TOWER, FacilityMeshBatch.CATALYTIC_REFORMER,
            FacilityMeshBatch.VACUUM_DISTILL, FacilityMeshBatch.HYDROTREATER);
    private static final BlockPos ORIGIN = new BlockPos(8, 220, 8);
    private static final BlockPos BREEDER = ORIGIN.offset(-6, 0, -26);
    private static final BlockPos TORUS = BREEDER.east(11);
    private static final boolean SHADER = Boolean.getBoolean("hbm_m.expectTurbineShader");
    private static final AtomicBoolean ready = new AtomicBoolean(), baseline = new AtomicBoolean(), captured = new AtomicBoolean();
    private static final EnumMap<FacilityMeshBatch, Integer> oldQuads = new EnumMap<>(FacilityMeshBatch.class);
    private static final EnumMap<FacilityMeshBatch, Integer> instances = new EnumMap<>(FacilityMeshBatch.class);
    private static int ticks, start, phase;

    static boolean verify(Minecraft client) {
        if (++ticks > 900) throw new AssertionError("Mixed facility render smoke stalled in phase " + phase + " old=" + oldQuads
                + " activeShader=" + ShaderCompatibilityDetector.isExternalShaderActive() + " observed="
                + java.util.Arrays.stream(FacilityMeshBatch.values()).map(m -> m.name() + ":" + m.smokePeakInstances + "/" + m.smokeBufferedQuads).toList()
                + " rotor=" + LargeTurbineRenderer.smokeMoved + " fans=" + PoweredCondenserRenderer.smokeMoved);
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        if (ready.get() && phase >= 1 && phase <= 2 && (ticks & 7) == 0) server.execute(() -> feed(server.overworld()));
        if (phase == 0) {
            if (SHADER && (!ModList.get().isLoaded("oculus") || !ModList.get().isLoaded("embeddium")
                    || !ShaderCompatibilityDetector.isExternalShaderActive())) return false;
            client.setScreen(null);
            client.options.hideGui = true;
            client.options.renderDistance().set(8);
            FacilityMeshBatch.resetSmoke();
            FacilityMeshBatch.smokeForceBuffered = true;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                level.setDayTime(6000);
                level.setWeatherParameters(6000, 0, false, false);
                for (int x = -34; x <= 34; x++) for (int z = -6; z <= 45; z++)
                    level.setBlock(ORIGIN.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int row = 0; row < 4; row++) for (int col = 0; col < 8; col++)
                    place(level, bankPos(row, col), bankBlock(col));
                var refinery = List.of(ModBlocks.COKER.get(), ModBlocks.CRACKING_TOWER.get(),
                        ModBlocks.CATALYTIC_REFORMER.get(), ModBlocks.VACUUM_DISTILL.get(), ModBlocks.HYDROTREATER.get());
                for (int i = 0; i < refinery.size(); i++) place(level, ORIGIN.offset(13 * i - 26, 0, 37), refinery.get(i));
                feed(level);
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(level, ORIGIN.getX() + .5, ORIGIN.getY() + 31, ORIGIN.getZ() - 26, 0, 36);
                ready.set(true);
            });
            start = ticks;
            phase = 1;
        } else if (phase == 1) {
            if (!ready.get() || Math.abs(client.player.getY() - ORIGIN.getY() - 31) > .3 || ticks - start < 50) return false;
            for (var mesh : MIXED_BANK_MESHES) {
                if (mesh.smokeBufferedQuads == 0) return false;
                oldQuads.put(mesh, mesh.smokeBufferedQuads);
            }
            Screenshot.grab(client.gameDirectory, "hbm-facility-meshes-baseline.png", client.getMainRenderTarget(), ignored -> baseline.set(true));
            FacilityMeshBatch.resetSmoke();
            LargeTurbineRenderer.resetSmoke();
            PoweredCondenserRenderer.resetSmoke();
            FacilityMeshBatch.smokeForceBuffered = false;
            start = ticks;
            phase = 2;
        } else if (phase == 2) {
            if (ticks - start < 14 || !LargeTurbineRenderer.smokeMoved || !PoweredCondenserRenderer.smokeMoved
                    || !LargeTurbineRenderer.smokeParts.containsAll(Set.of("Body", "Blades"))
                    || !PoweredCondenserRenderer.smokeParts.containsAll(Set.of("Condenser", "Fan1", "Fan2"))) return false;
            for (var mesh : MIXED_BANK_MESHES) {
                int minimum = mesh == FacilityMeshBatch.POWERED_CONDENSER || mesh == FacilityMeshBatch.LARGE_TURBINE ? 12 : 1;
                if (mesh.smokePeakInstances < minimum) return false;
                if (mesh.smokeBufferedQuads != 0 || SHADER && mesh.smokeShaderBatches == 0)
                    throw new AssertionError("Unexpected fallback after GPU batches enabled for " + mesh);
                instances.put(mesh, mesh.smokePeakInstances);
            }
            Screenshot.grab(client.gameDirectory, "hbm-facility-meshes.png", client.getMainRenderTarget(), ignored -> captured.set(true));
            phase = 3;
        } else if (phase == 3) {
            if (!captured.get() || !baseline.get()) return false;
            client.player.setYRot(180);
            client.player.yRotO = 180;
            FacilityMeshBatch.resetSmoke();
            start = ticks;
            phase = 4;
        } else if (phase == 4 && ticks - start >= 14) {
            for (var mesh : MIXED_BANK_MESHES) if (mesh.smokePeakInstances != 0)
                throw new AssertionError("Off-camera facility still submits batches: " + mesh);
            MainRegistry.LOGGER.info("HBM_FACILITY_MESH_PASS machines=37 models=7 shader={} instances={} oldBufferedQuads={} newBufferedQuads=0 animated=true originalFullbright=true culled=true",
                    SHADER, instances, oldQuads);
            FusionConversionAssetChecks.verifyBreederLighting(client);
            FusionBreederRenderer.smokeBody = false;
            captured.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                for (int x = -6; x <= 21; x++) for (int z = -10; z <= 14; z++) {
                    level.setBlock(BREEDER.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                    level.setBlock(BREEDER.offset(x, 9, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                }
                level.setBlockAndUpdate(BREEDER.offset(-2, -1, 2), Blocks.SEA_LANTERN.defaultBlockState());
                level.setBlockAndUpdate(TORUS.offset(-2, -1, 2), Blocks.SEA_LANTERN.defaultBlockState());
                level.setBlockAndUpdate(BREEDER, ModBlocks.BREEDER_FUSION.get().defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
                place(level, TORUS, ModBlocks.TORUS.get());
                player.teleportTo(level, BREEDER.getX() + 6.5, BREEDER.getY() + 3.9, BREEDER.getZ() + 13.5, 180, 10);
            });
            start = ticks;
            phase = 5;
        } else if (phase == 5) {
            if (!FusionBreederRenderer.smokeBody || ticks - start < 25 || Math.abs(client.player.getY() - BREEDER.getY() - 3.9) > .25) return false;
            Screenshot.grab(client.gameDirectory, "hbm-fusion-breeder-lighting.png", client.getMainRenderTarget(), ignored -> captured.set(true));
            phase = 6;
        } else if (phase == 6 && captured.get()) {
            return true;
        }
        return false;
    }

    private static BlockPos bankPos(int row, int col) { return ORIGIN.offset(8 * col - 28, 0, 8 * row); }
    private static Block bankBlock(int col) { return (col & 1) == 0 ? ModBlocks.CONDENSER_POWERED.get() : ModBlocks.MACHINE_LARGE_TURBINE.get(); }

    private static void place(ServerLevel level, BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        if (level.getBlockEntity(pos) == null) throw new AssertionError("Did not place " + block + " at " + pos);
    }

    private static void feed(ServerLevel level) {
        for (int row = 0; row < 4; row++) for (int col = 0; col < 8; col++) {
            var be = level.getBlockEntity(bankPos(row, col));
            if (be instanceof MachinePoweredCondenserBlockEntity condenser) {
                condenser.setEnergyStored(100000);
                condenser.getTanks()[0].setFluid(ModFluids.SPENTSTEAM.getSource(), 1000);
            } else if (be instanceof MachineLargeTurbineBlockEntity turbine) {
                turbine.getInputTanks()[0].setFluid(ModFluids.STEAM.getSource(), 16000);
            }
        }
    }
}
