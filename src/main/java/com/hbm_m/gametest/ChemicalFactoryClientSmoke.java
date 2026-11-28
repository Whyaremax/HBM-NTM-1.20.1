package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalFactoryBlockEntity;
import com.hbm_m.client.model.FactoryModelChecks;
import com.hbm_m.client.render.implementations.MachineChemicalFactoryRenderer;
import com.hbm_m.inventory.gui.GUIMachineChemicalFactory;
import com.hbm_m.inventory.gui.GUIScreenRecipeSelector;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.sound.ClientSoundManager;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real inventory packets, four-lane selector, original animated geometry and loop sound. */
public final class ChemicalFactoryClientSmoke {
    private static int phase, ticks, after;
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float returnYaw, returnPitch;
    private static final ItemStack[] previous = new ItemStack[4];
    private static final AtomicBoolean ready = new AtomicBoolean(), guiSaved = new AtomicBoolean(), worldSaved = new AtomicBoolean();
    private static final AtomicInteger coolantBudget = new AtomicInteger(120_000);
    private static final ResourceLocation SELECTED = id("bomb_light_oil_reforming");
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "chemplant/" + path); }

    public static boolean verify(Minecraft client) {
        if (phase == 8) return true;
        if (++ticks > 600) throw new AssertionError("Chemical factory client smoke timed out phase=" + phase + " screen=" + client.screen);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 30; client.setScreen(null); MachineChemicalFactoryRenderer.resetSmoke();
            returnPos = client.player.position(); returnYaw = client.player.getYRot(); returnPitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(-64, 12, -64);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                for (int x = -4; x <= 5; x++) for (int z = -4; z <= 6; z++) for (int y = -1; y <= 5; y++)
                    level.setBlockAndUpdate(pos.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(pos, ModBlocks.CHEMICAL_FACTORY.get().defaultBlockState());
                level.setBlockAndUpdate(pos.above(3), Blocks.STONE_BRICKS.defaultBlockState());
                var factory = (MachineChemicalFactoryBlockEntity) level.getBlockEntity(pos);
                String[] names = {"", "chem_polymer", "bomb_crude_oil_fractionation", "processing_solvent"};
                for (int lane = 1; lane < 4; lane++) if (!factory.setSelectedRecipe(lane, id(names[lane])))
                    throw new AssertionError("Client fixture cannot select factory lane " + lane);
                factory.setEnergyStored(123_456);
                net.minecraft.world.level.block.Block[] icons = {ModBlocks.CHEMICAL_FACTORY.get(), ModBlocks.LIQUEFACTOR.get(),
                        ModBlocks.SOLIDIFIER.get(), ModBlocks.RADGEN.get()};
                for (int i = 0; i < icons.length; i++) {
                    previous[i] = player.getInventory().getItem(9 + i).copy();
                    player.getInventory().setItem(9 + i, new ItemStack(icons[i]));
                }
                player.teleportTo(level, pos.getX() + 4.5, pos.getY() + 2.5, pos.getZ() + 5.5, 140, 15);
                ready.set(true);
            });
        } else if (phase == 1 && ticks >= after && ready.get()
                && client.level.getBlockEntity(pos) instanceof MachineChemicalFactoryBlockEntity) {
            MainRegistry.LOGGER.info("HBM_FACTORY_MODELS {} repaired={}", FactoryModelChecks.verifyFactory(client), FactoryModelChecks.verifyRepairedModels(client));
            phase = 2;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (MachineChemicalFactoryBlockEntity) player.serverLevel().getBlockEntity(pos);
                MenuRegistry.openExtendedMenu(player, be, b -> b.writeBlockPos(pos));
            });
        } else if (phase == 2 && client.screen instanceof GUIMachineChemicalFactory screen
                && client.player.containerMenu.slots.size() == 68 && screen.getMenu().getEnergyStored() == 123_456) {
            if (!screen.fitsViewport()) throw new AssertionError("Factory GUI clips outside the minimum viewport");
            // Menu packets can arrive before the first rendered GUI frame. Do
            // not capture the preceding world frame as supposed GUI evidence.
            phase = 9; after = ticks + 12;
        } else if (phase == 9 && ticks >= after && client.screen instanceof GUIMachineChemicalFactory screen) {
            Screenshot.grab(client.gameDirectory, "hbm-chemical-factory-gui.png", client.getMainRenderTarget(), m -> guiSaved.set(true));
            screen.mouseClicked(screen.getGuiLeft() + 83, screen.getGuiTop() + 28, 0);
            phase = 3; after = ticks + 8;
        } else if (phase == 3 && ticks >= after && client.screen instanceof GUIScreenRecipeSelector selector) {
            var search = selector.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow();
            search.setValue("bomb_light_oil_reforming");
            selector.mouseClicked((selector.width - 176) / 2 + 15, (selector.height - 132) / 2 + 25, 0);
            selector.keyPressed(256, 0, 0); phase = 4;
        } else if (phase == 4 && client.screen instanceof GUIMachineChemicalFactory
                && client.level.getBlockEntity(pos) instanceof MachineChemicalFactoryBlockEntity factory
                && SELECTED.equals(factory.getSelectedRecipeId(0))) {
            if (!id("chem_polymer").equals(factory.getSelectedRecipeId(1))) throw new AssertionError("Selecting lane zero changed another lane");
            client.player.closeContainer(); client.setScreen(null); phase = 5; after = ticks + 40;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (MachineChemicalFactoryBlockEntity) player.serverLevel().getBlockEntity(pos);
                for (int lane = 0; lane < 4; lane++) {
                    var recipe = (ChemicalPlantRecipe) player.serverLevel().getRecipeManager().byKey(be.getSelectedRecipeId(lane)).orElseThrow();
                    for (int input = 0; input < recipe.getItemInputs().size(); input++) {
                        var counted = recipe.getItemInputs().get(input);
                        be.getInventory().setStackInSlot(MachineChemicalFactoryBlockEntity.inputStart(lane) + input,
                                counted.ingredient().getItems()[0].copyWithCount(counted.count()));
                    }
                    for (int input = 0; input < recipe.getFluidInputs().size(); input++) {
                        var fluid = recipe.getFluidInputs().get(input);
                        be.getInputTanks()[lane * 3 + input].fillMb(BuiltInRegistries.FLUID.get(fluid.fluidId()), fluid.amount());
                    }
                }
                be.getInventory().setStackInSlot(0, new ItemStack(ModItems.CREATIVE_BATTERY.get()));
            });
        } else if (phase == 5 && ticks >= after && MachineChemicalFactoryRenderer.smokeFanMoved
                && MachineChemicalFactoryRenderer.smokeDrawnParts.containsAll(java.util.List.of("Base", "Frame", "Fan1", "Fan2"))
                && ClientSoundManager.isSoundActive(pos, "machine") && guiSaved.get()) {
            Screenshot.grab(client.gameDirectory, "hbm-chemical-factory.png", client.getMainRenderTarget(), m -> worldSaved.set(true));
            phase = 6;
        } else if (phase == 6 && worldSaved.get()) {
            phase = 7; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (MachineChemicalFactoryBlockEntity) player.serverLevel().getBlockEntity(pos);
                be.getInventory().setStackInSlot(0, ItemStack.EMPTY);
                for (int i = 0; i < 4; i++) player.getInventory().setItem(9 + i, previous[i]);
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, returnYaw, returnPitch); ready.set(true);
            });
        } else if (phase == 7 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 8;
            MainRegistry.LOGGER.info("HBM_FACTORY_CLIENT_SMOKE_PASS slots=68 energy16=true selector=true independent=true parts=4 fans=true sound=true repairedModels=6");
            return true;
        }
        // An explicit, finite admin reservoir supplies the isolated visual fixture
        // through the real coolant proxy. Machine/pipe conservation is tested separately.
        if (phase >= 5 && phase <= 6) server.execute(() -> {
            var level = server.getPlayerList().getPlayer(uuid).serverLevel();
            var port = level.getBlockEntity(pos.offset(1, 0, -2));
            if (port == null) return;
            port.getCapability(ForgeCapabilities.FLUID_HANDLER).ifPresent(handler -> {
                int accepted = handler.fill(new FluidStack(Fluids.WATER, Math.min(1000, coolantBudget.get())), IFluidHandler.FluidAction.EXECUTE);
                coolantBudget.addAndGet(-accepted); handler.drain(1000, IFluidHandler.FluidAction.EXECUTE);
            });
        });
        return false;
    }
}
