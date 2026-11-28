package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineChungusBlock;
import com.hbm_m.blockentity.machines.MachineChungusBlockEntity;
import com.hbm_m.blockentity.machines.MachineChungusBlockEntity.SteamGrade;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.client.overlay.SteamFacilityLookOverlay;
import com.hbm_m.client.render.FacilityMeshBatch;
import com.hbm_m.client.render.implementations.LeviathanRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ModSounds;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/** Real linked-part input, lever audio, resource bakes, and rotor drawing in the disposable client world. */
final class LeviathanClientSmoke {
    private static final Set<String> PARTS = Set.of("Body", "Lever", "Blades");
    private static int phase, ticks, after, leverSounds, exteriorSky;
    private static volatile BlockPos origin;
    private static final AtomicBoolean captured = new AtomicBoolean(), buffered = new AtomicBoolean(), hud = new AtomicBoolean();

    static boolean verify(Minecraft client) {
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        client.getToasts().clear();
        var machine = origin != null && client.level.getBlockEntity(origin) instanceof MachineChungusBlockEntity be ? be : null;
        if (++ticks > 600) throw new AssertionError("Leviathan smoke timed out at phase " + phase
                + " grade=" + (machine == null ? null : machine.getSelectedGrade()) + " hit=" + client.hitResult
                + " parts=" + LeviathanRenderer.smokeParts + " angle=" + LeviathanRenderer.smokeLeverAngle + " sounds=" + leverSounds
                + " sky=" + LightTexture.sky(LeviathanRenderer.smokeExteriorLight));
        if (phase == 0) {
            var block = ModBlocks.MACHINE_CHUNGUS.get();
            var baked = client.getBlockRenderer().getBlockModel(block.defaultBlockState());
            if (!(baked instanceof SteamFacilityBakedModel model) || !PARTS.stream().allMatch(part ->
                    !model.part(part).isEmpty() && model.part(part).stream().allMatch(q ->
                            q.getSprite().contents().name().toString().equals("hbm_m:block/machine/chungus")))) {
                throw new AssertionError("Missing one of the three original Leviathan groups or its texture");
            }
            MinecraftForge.EVENT_BUS.addListener(LeviathanClientSmoke::listenForLever);
            int x = client.player.blockPosition().getX() + 28, z = client.player.blockPosition().getZ() + 40;
            LeviathanRenderer.resetSmoke(); FacilityMeshBatch.resetSmoke();
            SteamFacilityLookOverlay.smokeRendered = false;
            client.setScreen(null);
            client.options.hideGui = false;
            client.gui.getChat().clearMessages(false);
            phase = 7;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                // Use the existing ground section. First-ever floating
                // blocks create transient zero sky in this flat test world.
                origin = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                level.setDayTime(6000);
                level.setWeatherParameters(6000, 0, false, false);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                player.getInventory().setItem(player.getInventory().selected, net.minecraft.world.item.ItemStack.EMPTY);
                player.setNoGravity(true);
                player.teleportTo(level, origin.getX() + 5.65, origin.getY(), origin.getZ() + 1.5, 90, 0);
            });
        } else if (phase == 7 && origin != null && client.player.getX() > origin.getX() + 5
                && client.level.getBrightness(LightLayer.SKY, origin.above(6)) == 15) {
            phase = 1; after = ticks + 30;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                for (int x = -4; x < 15; x++) for (int z = -12; z < 13; z++)
                    level.setBlockAndUpdate(origin.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(origin, ModBlocks.MACHINE_CHUNGUS.get().defaultBlockState());
            });
        } else if (phase == 1 && ticks >= after && machine != null && client.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK
                && MachineChungusBlock.isPressureLever(origin, hit.getBlockPos(), client.level.getBlockState(origin).getValue(MachineChungusBlock.FACING))) {
            if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
                throw new AssertionError("Physical lever did not accept the first player click");
            phase = 2;
        } else if (phase == 2 && machine != null && machine.getSelectedGrade() == SteamGrade.STEAM
                && client.hitResult instanceof BlockHitResult hit) {
            if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
                throw new AssertionError("Physical lever did not accept the second player click");
            phase = 3;
        } else if (phase == 3 && machine != null && machine.getSelectedGrade() == SteamGrade.HOT
                && LeviathanRenderer.smokeLeverAngle == 5 && leverSounds >= 2 && SteamFacilityLookOverlay.smokeRendered) {
            if (machine.isOperational()) throw new AssertionError("Pressure lever changed the turbine run switch");
            Screenshot.grab(client.gameDirectory, "hbm-leviathan-selector.png", client.getMainRenderTarget(), ignored -> hud.set(true));
            phase = 4;
            client.options.hideGui = true;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var actual = (MachineChungusBlockEntity) player.serverLevel().getBlockEntity(origin);
                var input = actual.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                if (input.fill(new FluidStack(ModFluids.STEAM.getSource(), 1000), FluidAction.EXECUTE) != 0
                        || input.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(), 100_000), FluidAction.EXECUTE) != 100_000)
                    throw new AssertionError("Real client grade did not constrain server steam intake");
                actual.toggleOperational();
                player.setNoGravity(true);
                player.teleportTo(player.serverLevel(), origin.getX() + 12, origin.getY() + 5.75, origin.getZ() + 10, 132, 21);
            });
        } else if (phase == 4 && machine != null && machine.getEnergyStored() > 0 && hud.get()
                && LeviathanRenderer.smokeRotorMoved && LeviathanRenderer.smokeParts.containsAll(PARTS)
                && client.player.getX() > origin.getX() + 10) {
            exteriorSky = LightTexture.sky(LeviathanRenderer.smokeExteriorLight);
            if (exteriorSky < 12) {
                var values = java.util.List.of(origin.above(6), origin.offset(-4, 2, -3), origin.offset(4, 2, -3),
                        origin.offset(0, 2, -12), origin.offset(0, 2, 6), origin.below(2)).stream()
                        .map(pos -> pos.toShortString() + "=" + client.level.getBrightness(LightLayer.SKY, pos)).toList();
                throw new AssertionError("Open-air Leviathan does not sample daylight: " + exteriorSky + ", local probes=" + values);
            }
            Screenshot.grab(client.gameDirectory, "hbm-leviathan-turbine.png", client.getMainRenderTarget(), ignored -> captured.set(true));
            phase = 5; after = ticks + 4;
            FacilityMeshBatch.smokeForceBuffered = true;
        } else if (phase == 5 && ticks >= after && captured.get() && FacilityMeshBatch.LEVIATHAN.smokeBufferedQuads > 0) {
            Screenshot.grab(client.gameDirectory, "hbm-leviathan-buffered.png", client.getMainRenderTarget(), ignored -> buffered.set(true));
            phase = 6;
        } else if (phase == 6 && buffered.get()) {
            FacilityMeshBatch.smokeForceBuffered = false;
            client.options.hideGui = false;
            MainRegistry.LOGGER.info("HBM_LEVIATHAN_CLIENT_PASS physicalLever=true originalParts=3 leverSounds={} hud=true rotorMoved=true paidSteam=true gpuInstances={} bufferedQuads={} exteriorSky={}",
                    leverSounds, FacilityMeshBatch.LEVIATHAN.smokePeakInstances, FacilityMeshBatch.LEVIATHAN.smokeBufferedQuads, exteriorSky);
            return true;
        }
        return false;
    }

    private static void listenForLever(PlaySoundEvent event) {
        if (event.getSound() != null && event.getSound().getLocation().equals(ModSounds.CHUNGUS_LEVER.getId())) leverSounds++;
    }
}
