package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.gui.GUIMachineChemicalPlant;
import com.hbm_m.inventory.gui.GUIScreenRecipeSelector;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Exercises actual item rendering, the machine/selector screens, JEI and oil processing. */
public final class ChemicalPlantClientSmoke {
    private static int phase, ticks, after;
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float returnYaw, returnPitch;
    private static ItemStack previousItem;
    private static final AtomicBoolean ready = new AtomicBoolean();
    private static final AtomicBoolean guiSaved = new AtomicBoolean();
    private static final AtomicBoolean selectorSaved = new AtomicBoolean();

    private ChemicalPlantClientSmoke() {}

    public static boolean verify(Minecraft client) {
        if (phase == 8) return true;
        if (++ticks > 600) throw new AssertionError("Chemical plant client smoke timed out at phase " + phase
                + " screen=" + client.screen + " menu=" + (client.player == null ? null : client.player.containerMenu));
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 20;
            client.setScreen(null);
            returnPos = client.player.position(); returnYaw = client.player.getYRot(); returnPitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(64, 12, -64);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                player.closeContainer();
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = -1; y < 5; y++)
                    level.setBlockAndUpdate(pos.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(pos, ModBlocks.CHEMICAL_PLANT.get().defaultBlockState());
                var plant = (MachineChemicalPlantBlockEntity) level.getBlockEntity(pos);
                plant.getInventory().setStackInSlot(0, new ItemStack(ModItems.CREATIVE_BATTERY.get()));
                plant.setSelectedRecipe(ResourceLocation.fromNamespaceAndPath("hbm_m", "chemplant/bomb_crude_oil_fractionation"));
                plant.getInputTanks()[0].fillMb(ModFluids.CRUDE_OIL.getSource(), 1000);
                previousItem = player.getInventory().getItem(9).copy();
                player.getInventory().setItem(9, new ItemStack(ModBlocks.CHEMICAL_PLANT.get()));
                player.teleportTo(level, pos.getX() + 2.5, pos.getY() + 1, pos.getZ() + 3.5, 145, 15);
                ready.set(true);
            });
        } else if (phase == 1 && ready.get() && ticks >= after
                && client.level.getBlockEntity(pos) instanceof MachineChemicalPlantBlockEntity) {
            phase = 9;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (MachineChemicalPlantBlockEntity) player.serverLevel().getBlockEntity(pos);
                MainRegistry.LOGGER.info("HBM_CHEMICAL_SERVER_OPEN selected={} input={} output={}",
                        be.getSelectedRecipeId(), be.getInputTanks()[0].getFluidAmountMb(), be.getOutputTanks()[0].getFluidAmountMb());
                MenuRegistry.openExtendedMenu(player, be, b -> b.writeBlockPos(pos));
            });
        } else if (phase == 9 && client.screen instanceof GUIMachineChemicalPlant screen
                && client.player.containerMenu.slots.size() == 58
                && client.player.containerMenu.getSlot(22).getItem().is(ModBlocks.CHEMICAL_PLANT.get().asItem())) {
            if (!screen.fitsViewport()) throw new AssertionError("Chemical plant GUI or slots clip the viewport");
            var bounds = com.hbm_m.client.model.ChemicalPlantItemBounds.verify(client);
            MainRegistry.LOGGER.info("HBM_CHEMICAL_ICON_BOUNDS {}", bounds);
            phase = 2; after = ticks + 12;
        } else if (phase == 2 && ticks >= after && client.screen instanceof GUIMachineChemicalPlant screen) {
            Screenshot.grab(client.gameDirectory, "hbm-chemical-plant-gui.png", client.getMainRenderTarget(), m -> guiSaved.set(true));
            if (!screen.mouseClicked(screen.getGuiLeft() + 15, screen.getGuiTop() + 134, 0))
                throw new AssertionError("Chemical plant recipe selector button was not clickable");
            phase = 3; after = ticks + 10;
        } else if (phase == 3 && ticks >= after && client.screen instanceof GUIScreenRecipeSelector selector) {
            Screenshot.grab(client.gameDirectory, "hbm-chemical-plant-selector.png", client.getMainRenderTarget(), m -> selectorSaved.set(true));
            selector.onClose(); phase = 4;
        } else if (phase == 4 && client.screen instanceof GUIMachineChemicalPlant
                && client.level.getBlockEntity(pos) instanceof MachineChemicalPlantBlockEntity plant
                && plant.getOutputTanks()[0].getFluidAmountMb() == 150
                && plant.getOutputTanks()[1].getFluidAmountMb() == 100
                && plant.getOutputTanks()[2].getFluidAmountMb() == 250) {
            if (!plant.getInputTanks()[0].isEmpty()
                    || plant.getOutputTanks()[0].getStoredFluid() != ModFluids.LIGHTOIL.getSource()
                    || plant.getOutputTanks()[1].getStoredFluid() != ModFluids.PETROLEUM.getSource()
                    || plant.getOutputTanks()[2].getStoredFluid() != ModFluids.NAPHTHA.getSource())
                throw new AssertionError("Chemical GUI displayed incorrect or unconsumed oil fractions");
            if (!guiSaved.get() || !selectorSaved.get()) return false;
            client.player.closeContainer(); client.setScreen(null); phase = 5;
        } else if (phase == 5) {
            if (net.minecraftforge.fml.ModList.get().isLoaded("jei")
                    && !com.hbm_m.compat.jei.HbmJeiPlugin.verifyChemicalClientSmoke()) return false;
            phase = 6; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.getInventory().setItem(9, previousItem);
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, returnYaw, returnPitch);
                ready.set(true);
            });
        } else if (phase == 6 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 8;
            MainRegistry.LOGGER.info("HBM_CHEMICAL_CLIENT_SMOKE_PASS slots=58 viewport=true selector=true fractions=true screenshots=true");
            return true;
        }
        if (ticks == 90) {
            var be = client.level.getBlockEntity(pos);
            MainRegistry.LOGGER.info("HBM_CHEMICAL_CLIENT_DIAGNOSTIC phase={} screen={} menu={} blockEntity={} selected={}",
                    phase, client.screen, client.player.containerMenu, be,
                    be instanceof MachineChemicalPlantBlockEntity plant ? plant.getSelectedRecipeId() : null);
        }
        return false;
    }
}
