package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.MachineRbmkConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.*;
import com.hbm_m.blockentity.machines.rbmk.RBMKConsoleTelemetry.Metric;
import com.hbm_m.inventory.gui.*;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import dev.architectury.registry.menu.MenuRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import java.util.concurrent.atomic.AtomicBoolean;

/** Runs only inside the disposable headed client smoke world. */
public final class RBMKClientSmoke {
    private static int phase, ticks, captureAfter, initialReading;
    private static BlockPos origin, consolePos;
    private static Vec3 returnPos;
    private static float returnYaw, returnPitch;
    private static final AtomicBoolean ready = new AtomicBoolean();

    public static boolean verify(Minecraft client) {
        if (phase == 8) return true;
        if (++ticks > 500) {
            String details = "";
            if (consolePos != null && client.level != null
                    && client.level.getBlockEntity(consolePos) instanceof MachineRbmkConsoleBlockEntity console) {
                var stats = console.telemetry;
                details = " (screen=" + (client.screen == null ? "closed" : client.screen.getClass().getSimpleName())
                        + ", metric=" + stats.graphMetric() + ", graph=" + stats.graphColumnCount()
                        + ", panel=" + stats.panelColumnCount(0) + ", reading=" + stats.panelReading(0)
                        + ", sample=" + stats.historyAt(RBMKConsoleTelemetry.WINDOW - 1) + ")";
            }
            throw new AssertionError("RBMK client smoke timed out at phase " + phase + details);
        }
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            verifyRodPresentation(client);
            phase = 1;
            client.setScreen(null);
            returnPos = client.player.position(); returnYaw = client.player.getYRot(); returnPitch = client.player.getXRot();
            origin = client.player.blockPosition().offset(16, 0, 16);
            consolePos = origin.offset(4, 0, 2);
            com.hbm_m.client.render.implementations.RBMKColumnRenderer.smokeRenderedTypes.clear();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                for (int x = -1; x <= 6; x++) for (int z = -1; z <= 6; z++) {
                    level.setBlockAndUpdate(origin.offset(x, -1, z), Blocks.STONE_BRICKS.defaultBlockState());
                    for (int y = 0; y <= 6; y++) level.removeBlock(origin.offset(x, y, z), false);
                }
                Block[] parts = {ModBlocks.RBMK_ROD_MOD.get(), ModBlocks.RBMK_CONTROL.get(), ModBlocks.RBMK_BOILER.get(), ModBlocks.RBMK_OUTGASSER.get()};
                for (int i = 0; i < parts.length; i++) {
                    BlockPos p = origin.offset(i, 0, 0); var block = (RBMKColumnBlock) parts[i];
                    level.setBlockAndUpdate(p, block.defaultBlockState());
                    block.setPlacedBy(level, p, block.defaultBlockState(), player, new ItemStack(block));
                }
                ((RBMKRodBlockEntity) level.getBlockEntity(origin)).load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
                level.setBlockAndUpdate(consolePos, ModBlocks.RBMK_CONSOLE.get().defaultBlockState());
                ((MachineRbmkConsoleBlockEntity) level.getBlockEntity(consolePos)).setReactorOrigin(origin);
                player.teleportTo(level, origin.getX() + 2, origin.getY() + 3.5, origin.getZ() + 6, 180, 24);
                ready.set(true);
            });
            return false;
        }
        if (!ready.get()) return false;
        if (phase == 1 && ticks >= 65 && client.screen == null) {
            if (com.hbm_m.client.render.implementations.RBMKColumnRenderer.smokeRenderedTypes.size() < 4) return false;
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-columns.png", client.getMainRenderTarget(), m -> {});
            phase = 2;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (RBMKControlManualBlockEntity) player.serverLevel().getBlockEntity(origin.east());
                MenuRegistry.openExtendedMenu(player, be, b -> b.writeBlockPos(be.getBlockPos()));
            });
        } else if (phase == 2 && client.screen instanceof GUIRBMKControl screen) {
            if (!screen.fitsViewport() || !client.player.containerMenu.slots.isEmpty())
                throw new AssertionError("Manual rod screen is clipped or has inventory slots");
            if (!screen.mouseClicked(screen.getGuiLeft() + 130, screen.getGuiTop() + 63, 0)
                    || !screen.mouseClicked(screen.getGuiLeft() + 33, screen.getGuiTop() + 50, 0))
                throw new AssertionError("Manual rod faceplate did not accept the 25% preset and green group");
            phase = 3;
            captureAfter = ticks + 12;
        } else if (phase == 3 && ticks >= captureAfter && client.level.getBlockEntity(origin.east()) instanceof RBMKControlManualBlockEntity control && control.targetLevel == 0.25 && control.color == 2) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-control.png", client.getMainRenderTarget(), m -> {});
            phase = 4;
            captureAfter = ticks + 12;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (RBMKRodBlockEntity) player.serverLevel().getBlockEntity(origin);
                MenuRegistry.openExtendedMenu(player, be, b -> b.writeBlockPos(be.getBlockPos()));
            });
        } else if (phase == 4 && ticks >= captureAfter && client.screen instanceof GUIRBMKRod) {
            if (client.player.containerMenu.slots.size() != 37 || client.player.containerMenu.getSlot(0).getItem().isEmpty())
                throw new AssertionError("RBMK fuel GUI did not synchronize the loaded rod and player inventory");
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-fuel.png", client.getMainRenderTarget(), m -> {});
            phase = 5;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (RBMKBoilerBlockEntity) player.serverLevel().getBlockEntity(origin.east(2));
                MenuRegistry.openExtendedMenu(player, be, b -> b.writeBlockPos(be.getBlockPos()));
            });
        } else if (phase == 5 && client.screen instanceof GUIRBMKBoiler) {
            client.gameMode.handleInventoryButtonClick(client.player.containerMenu.containerId, 0);
            phase = 6;
            captureAfter = ticks + 12;
        } else if (phase == 6 && ticks >= captureAfter && client.level.getBlockEntity(origin.east(2)) instanceof RBMKBoilerBlockEntity boiler && boiler.steamGrade == 1) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-boiler.png", client.getMainRenderTarget(), m -> {});
            phase = 9;
            if (net.minecraftforge.fml.ModList.get().isLoaded("jei")) com.hbm_m.compat.jei.HbmJeiPlugin.verifyRbmkJeiRecipes();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var console = (MachineRbmkConsoleBlockEntity) player.serverLevel().getBlockEntity(consolePos);
                MenuRegistry.openExtendedMenu(player, console, b -> b.writeBlockPos(consolePos));
            });
        } else if (phase == 9 && client.screen instanceof GUIMachineRbmkConsole screen && clientConsole(client).columns[0] != null) {
            if (!client.player.containerMenu.slots.isEmpty()) throw new AssertionError("Inventory obstructs the reactor console");
            int left = screen.getGuiLeft(), top = screen.getGuiTop();
            if (!screen.mouseClicked(left + 88, top + 13, 0)
                    || !screen.mouseClicked(left + 26, top + 16, 0)
                    || !screen.mouseClicked(left + 64, top + 87, 0)
                    || !screen.mouseClicked(left + 64, top + 87, 1)) {
                throw new AssertionError("A console telemetry control missed its click region");
            }
            phase = 10;
        } else if (phase == 10 && client.screen instanceof GUIMachineRbmkConsole) {
            var stats = clientConsole(client).telemetry;
            int sample = stats.historyAt(RBMKConsoleTelemetry.WINDOW - 1);
            if (stats.graphMetric() != Metric.COLUMN_HEAT || stats.graphColumnCount() != 1
                    || stats.panelColumnCount(0) != 1 || sample < 0 || stats.panelReading(0) != sample) return false;
            initialReading = sample;
            phase = 11;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                ((RBMKColumnBlockEntity) player.serverLevel().getBlockEntity(origin)).heat = 280;
            });
        } else if (phase == 11 && client.screen instanceof GUIMachineRbmkConsole) {
            var stats = clientConsole(client).telemetry;
            int sample = stats.historyAt(RBMKConsoleTelemetry.WINDOW - 1);
            if (sample < initialReading + 200 || stats.panelReading(0) != sample) return false;
            phase = 12;
            captureAfter = ticks + 6;
            MainRegistry.LOGGER.info("HBM_RBMK_CONSOLE_TELEMETRY_CLIENT_PASS beforeTenths={} afterTenths={} slotless=true", initialReading, sample);
        } else if (phase == 12 && ticks >= captureAfter) {
            if (!(client.screen instanceof GUIMachineRbmkConsole)) throw new AssertionError("Reactor console closed before capture");
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-console-telemetry.png", client.getMainRenderTarget(), m -> {});
            client.player.closeContainer();
            phase = 7;
            ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, returnYaw, returnPitch);
                ready.set(true);
            });
        } else if (phase == 7 && client.player.position().distanceTo(returnPos) < 2) {
            phase = 8;
            MainRegistry.LOGGER.info("HBM_RBMK_CLIENT_SMOKE_PASS rendered=4 fuelSlots=37 controlButton=true boilerButton=true");
            return true;
        }
        return false;
    }

    private static MachineRbmkConsoleBlockEntity clientConsole(Minecraft client) {
        return (MachineRbmkConsoleBlockEntity) client.level.getBlockEntity(consolePos);
    }

    private static void verifyRodPresentation(Minecraft client) {
        var variants = java.util.Map.of(ModItems.RBMK_FUEL_HEP.get(), "hep", ModItems.RBMK_FUEL_MOX.get(), "mox",
                ModItems.RBMK_FUEL_LEP.get(), "lep", ModItems.RBMK_FUEL_HEU235.get(), "heu235",
                ModItems.RBMK_FUEL_LEU235.get(), "meu");
        for (var variant : variants.entrySet()) {
            var stack = new ItemStack(variant.getKey());
            var model = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
            var expected = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("hbm_m", "item/rbmk_fuel_" + variant.getValue());
            if (!model.getParticleIcon().contents().name().equals(expected))
                throw new AssertionError("Rod inventory model did not bake the expected sprite " + expected + ": " + model.getParticleIcon().contents().name());
            var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>();
            ((com.hbm_m.item.rbmk.RBMKRodItem) stack.getItem()).appendHoverText(stack, client.level, lines, net.minecraft.world.item.TooltipFlag.NORMAL);
            if (stack.hasTag() || lines.stream().anyMatch(line -> line.getString().contains("trait.rbmk.")))
                throw new AssertionError("Rod tooltip exposed a raw key or mutated its stack: " + lines);
            if (variant.getKey() == ModItems.RBMK_FUEL_HEP.get() && lines.stream().noneMatch(line ->
                    line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents contents && contents.getKey().equals("trait.rbmk.source")))
                throw new AssertionError("Missing self-ignition line on HEP-239");
        }
        MainRegistry.LOGGER.info("HBM_RBMK_ROD_PRESENTATION_PASS distinctSprites=5 knownTooltipKeys=true readOnly=true");
    }
}
