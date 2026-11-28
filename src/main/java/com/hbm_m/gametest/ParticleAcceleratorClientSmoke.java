package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.ParticleAcceleratorScreen;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real baked models, an ordinary block interaction and the authoritative menu button. */
public final class ParticleAcceleratorClientSmoke {
    private static final AtomicBoolean ready = new AtomicBoolean(), screenshot = new AtomicBoolean();
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();
    private static BlockPos source;
    private static int phase, ticks, captureAt;

    private ParticleAcceleratorClientSmoke() {}

    static boolean verify(Minecraft client) {
        if (phase == 4) return true;
        if (failure.get() != null) throw new AssertionError("Accelerator client fixture failed", failure.get());
        if (++ticks > 250) throw new AssertionError("Accelerator client timed out at phase " + phase);
        if (phase == 0) {
            for (var supplier : List.of(ModBlocks.SOURCE, ModBlocks.BEAMLINE, ModBlocks.RFC,
                    ModBlocks.QUADRUPOLE, ModBlocks.DIPOLE, ModBlocks.DETECTOR)) {
                var block = supplier.get();
                var model = client.getBlockRenderer().getBlockModel(block.defaultBlockState());
                var itemModel = client.getItemRenderer().getModel(new ItemStack(block), client.level, client.player, 0);
                var quads = model.getQuads(block.defaultBlockState(), null, RandomSource.create(0));
                if (model == client.getModelManager().getMissingModel() || itemModel == client.getModelManager().getMissingModel()
                        || quads.isEmpty() || quads.stream().anyMatch(q -> q.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation()))) {
                    throw new AssertionError("Accelerator renderer is missing geometry or a texture: " + supplier.getId());
                }
            }
            client.setScreen(null);
            var uuid = client.player.getUUID();
            source = client.player.blockPosition().offset(10, 26, 10);
            client.getSingleplayerServer().execute(() -> {
                try {
                    var player = client.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                    var level = player.serverLevel();
                    player.closeContainer();
                    for (int x = -2; x <= 4; x++) for (int z = -5; z <= 5; z++) {
                        for (int y = -1; y <= 2; y++) level.setBlockAndUpdate(source.offset(x, y, z), Blocks.AIR.defaultBlockState());
                        level.setBlockAndUpdate(source.offset(x, -2, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    }
                    level.setBlockAndUpdate(source.east(2).below(), Blocks.SMOOTH_STONE.defaultBlockState());
                    level.setBlockAndUpdate(source, ModBlocks.SOURCE.get().defaultBlockState());
                    var port = level.getBlockEntity(source.east());
                    if (port.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new)
                            .fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE) != 1000
                            || port.getCapability(ForgeCapabilities.ENERGY, Direction.EAST).orElseThrow(AssertionError::new)
                            .receiveEnergy(125_345, false) != 125_345) throw new AssertionError("Actual source ports rejected supplies");
                    player.teleportTo(level, source.getX() + 2.5, source.getY(), source.getZ() + .5, 90, 0);
                    ready.set(true);
                } catch (Throwable ex) { failure.set(ex); }
            });
            phase = 1;
            return false;
        }
        if (phase == 1 && ready.get() && client.level.getBlockEntity(source) instanceof ParticleAcceleratorBlockEntity
                && client.player.position().distanceTo(new Vec3(source.getX() + 2.5, source.getY(), source.getZ() + .5)) < .65) {
            var port = source.east();
            if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(port).add(.5, 0, 0), Direction.EAST, port, false)).consumesAction()) {
                throw new AssertionError("Right-clicking a real accelerator part did not open the source menu");
            }
            phase = 2;
        } else if (phase == 2 && client.screen instanceof ParticleAcceleratorScreen screen) {
            var menu = screen.getMenu();
            if (menu.energy() != 125_345 || menu.warm() <= 0) return false;
            if (!menu.enabled() || menu.cold() + menu.warm() != 1000) throw new AssertionError("Source telemetry was not synchronized");
            client.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            phase = 3;
        } else if (phase == 3 && client.screen instanceof ParticleAcceleratorScreen screen && !screen.getMenu().enabled()
                && screen.getMenu().state() == ParticleAcceleratorBlockEntity.State.DISABLED) {
            if (captureAt == 0) captureAt = ticks + 3;
            if (ticks == captureAt) Screenshot.grab(client.gameDirectory, "hbm-albion-source.png", client.getMainRenderTarget(), text -> screenshot.set(true));
            if (!screenshot.get()) return false;
            MainRegistry.LOGGER.info("HBM_ALBION_CLIENT_PASS bakedModels=6 realPortInteraction=true synchronizedPower=125345 sourceDisabled=true");
            phase = 4;
            return true;
        }
        return false;
    }
}
